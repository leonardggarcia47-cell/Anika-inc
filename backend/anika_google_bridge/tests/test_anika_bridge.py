"""Unit and integration tests for ANIKA Google Bridge security, connectors, domains, and recovery."""

from __future__ import annotations

import json
import sys
import threading
import time
import unittest
from pathlib import Path
from urllib import error as urlerror
from urllib import request as urlrequest

ROOT_DIR = Path(__file__).resolve().parents[1]
if str(ROOT_DIR) not in sys.path:
    sys.path.insert(0, str(ROOT_DIR))

from app.config import BridgeSettings
from app.main import run_stdlib_server
from app.security.auth import create_signed_hs256_token
from app.security.rbac import compute_explicit_auth_digest, validate_safe_https_url
from app.service import AnikaGoogleBridgeService


class _MockTransport:
    def __init__(self) -> None:
        self.calls: list[tuple[str, str]] = []

    def request_json(self, method, url, headers, body=None, allowed_hosts=None):
        validate_safe_https_url(url, allowed_hosts=allowed_hosts)
        self.calls.append((method, url))
        return {"files": [{"id": "drv-live-1", "name": "GUA-IP-Deed.pdf"}], "threads": []}


class AnikaGoogleBridgeTest(unittest.TestCase):
    DEV_HMAC_SECRET = "unit-test-dev-hmac-secret-987654321"
    EXPLICIT_SECRET = "unit-test-explicit-auth-secret-123456"

    def setUp(self) -> None:
        self.published_events: list[str] = []
        self.fail_pubsub = False

        def pubsub_fn(evt):
            if self.fail_pubsub:
                raise RuntimeError("Pub/Sub transient unavailable")
            self.published_events.append(evt.event_id)

        self.settings = BridgeSettings(
            gcp_project_id="anika-test-project",
            firebase_project_id="anika-test-project",
            firestore_database_id="ai-studio-android",
            secret_manager_enabled=False,
            allow_insecure_dev_tokens=True,
            dev_shared_hmac_secret=self.DEV_HMAC_SECRET,
            explicit_auth_signing_secret=self.EXPLICIT_SECRET,
            gemini_api_key="AIzaTestServerOnlyKeyShouldNeverLeak",
            google_oauth_access_token="ya29.test-server-only-oauth-token",
        )
        self.transport = _MockTransport()
        self.service = AnikaGoogleBridgeService(
            settings=self.settings,
            transport=self.transport,
            event_publisher_fn=pubsub_fn,
        )

    def _token(self, uid: str = "uid-leonard", role: str = "reader", exp_offset: int = 3600) -> str:
        now = int(time.time())
        return create_signed_hs256_token(
            {
                "sub": uid,
                "email": "leonard@anikainc.example",
                "anika_role": role,
                "iat": now,
                "exp": now + exp_offset,
            },
            self.DEV_HMAC_SECRET,
        )

    def test_health_and_registry_never_leak_raw_secrets(self) -> None:
        code, health = self.service.handle_request("GET", "/health")
        self.assertEqual(code, 200)
        serialized_health = json.dumps(health)
        self.assertNotIn("AIzaTestServerOnlyKeyShouldNeverLeak", serialized_health)
        self.assertNotIn("ya29.test-server-only-oauth-token", serialized_health)
        self.assertFalse(health["bridge"]["keys_shipped_to_android"])

        tok = self._token(role="reader")
        code, reg = self.service.handle_request(
            "GET", "/api/v1/bridge/registry", headers={"Authorization": f"Bearer {tok}"}
        )
        self.assertEqual(code, 200)
        serialized_reg = json.dumps(reg)
        self.assertNotIn("AIzaTestServerOnlyKeyShouldNeverLeak", serialized_reg)
        module_ids = {m["module_id"] for m in reg["modules"]}
        self.assertEqual(
            module_ids,
            {"google_identity", "drive", "gmail", "sheets", "docs", "calendar", "gcs", "gemini", "firebase", "events"},
        )

    def test_unauthenticated_and_expired_tokens_are_rejected_and_audited(self) -> None:
        code, _ = self.service.handle_request("GET", "/api/v1/bridge/registry")
        self.assertEqual(code, 401)

        expired = self._token(role="operator", exp_offset=-60)
        code, payload = self.service.handle_request(
            "GET", "/api/v1/bridge/registry", headers={"Authorization": f"Bearer {expired}"}
        )
        self.assertEqual(code, 401)
        self.assertIn("expired", payload["error"].lower())

        admin_tok = self._token(role="reader")
        _, audit = self.service.handle_request(
            "GET", "/api/v1/bridge/audit", headers={"Authorization": f"Bearer {admin_tok}"}
        )
        self.assertTrue(audit["integrity"]["valid"])
        self.assertEqual(audit["entries"][0]["outcome"], "DENIED")

    def test_read_vs_write_permission_separation(self) -> None:
        reader_tok = self._token(role="reader")
        operator_tok = self._token(role="operator")

        # Reader can read Drive assets
        code, res = self.service.handle_request(
            "POST",
            "/api/v1/connectors/drive/execute",
            headers={"Authorization": f"Bearer {reader_tok}"},
            body={"action": "list_assets", "params": {"query": "ANIKA"}},
        )
        self.assertEqual(code, 200)
        self.assertEqual(res["permission_tier"], "READ")

        # Reader CANNOT invoke write actions on Sheets, Drive, Gmail, Docs, Calendar
        code, denied = self.service.handle_request(
            "POST",
            "/api/v1/connectors/sheets/execute",
            headers={"Authorization": f"Bearer {reader_tok}"},
            body={"action": "append_royalty_row", "params": {"asset_id": "revolution", "amount_usd": 500}},
        )
        self.assertEqual(code, 403)
        self.assertIn("sheets:write", denied["error"])

        # Operator CAN invoke append-only Sheets write
        code, allowed = self.service.handle_request(
            "POST",
            "/api/v1/connectors/sheets/execute",
            headers={"Authorization": f"Bearer {operator_tok}"},
            body={"action": "append_royalty_row", "params": {"asset_id": "revolution", "amount_usd": 500}},
        )
        self.assertEqual(code, 200)
        self.assertTrue(allowed["result"]["append_only"])

    def test_ip_liquidator_prevents_overwriting_financial_and_blockchain_records(self) -> None:
        operator_tok = self._token(role="operator")
        before_code, before_summary = self.service.handle_request(
            "GET", "/api/v1/ip-liquidator/summary", headers={"Authorization": f"Bearer {operator_tok}"}
        )
        self.assertEqual(before_code, 200)
        orig_ledger_count = len(before_summary["ledger_entries"])

        # Attempting to overwrite financial valuation or ledger tx during sync -> 409 Conflict
        code, conflict = self.service.handle_request(
            "POST",
            "/api/v1/ip-liquidator/sync",
            headers={"Authorization": f"Bearer {operator_tok}"},
            body={
                "asset_id": "ip_vault",
                "valuation_usd": 1.0,
                "drive_doc_ref": "drv-123",
            },
        )
        self.assertEqual(code, 409)
        self.assertIn("immutable", conflict["error"].lower())

        # Valid metadata-only append sync succeeds without modifying financial records
        code, synced = self.service.handle_request(
            "POST",
            "/api/v1/ip-liquidator/sync",
            headers={"Authorization": f"Bearer {operator_tok}"},
            body={"asset_id": "ip_vault", "drive_doc_ref": "drv-gua-ip-3214", "sheet_export_id": "sh-01"},
        )
        self.assertEqual(code, 200)
        self.assertIn("revision_id", synced["revision"])

        _, after_summary = self.service.handle_request(
            "GET", "/api/v1/ip-liquidator/summary", headers={"Authorization": f"Bearer {operator_tok}"}
        )
        self.assertEqual(len(after_summary["ledger_entries"]), orig_ledger_count)
        self.assertEqual(after_summary["total_valuation_usd"], before_summary["total_valuation_usd"])

    def test_explicit_authorization_required_for_financial_drawdown_and_garcia_licensing(self) -> None:
        admin_tok = self._token(uid="uid-leonard", role="treasury_admin")

        # Drawdown without explicit auth token -> 403
        code, denied = self.service.handle_request(
            "POST",
            "/api/v1/ip-liquidator/drawdown",
            headers={"Authorization": f"Bearer {admin_tok}"},
            body={"asset_id": "ip_vault", "requested_amount_usd": 250000.0, "destination_account": "JPM-Operating"},
        )
        self.assertEqual(code, 403)

        # Drawdown WITH valid explicit HMAC approval -> 200 and appends new immutable ledger row
        reason = "Approved Q4 working capital drawdown on Base L2"
        explicit_tok = compute_explicit_auth_digest(
            uid="uid-leonard",
            action="ip_liquidator_drawdown",
            resource_id="ip_vault",
            reason=reason,
            secret=self.EXPLICIT_SECRET,
        )
        code, approved = self.service.handle_request(
            "POST",
            "/api/v1/ip-liquidator/drawdown",
            headers={
                "Authorization": f"Bearer {admin_tok}",
                "X-Anika-Explicit-Auth": explicit_tok,
            },
            body={
                "asset_id": "ip_vault",
                "requested_amount_usd": 250000.0,
                "destination_account": "JPM-Operating",
                "destination_wallet": "0x2E85106E70B556bc88dd36131A2650b1bd81dF16",
                "authorization_reason": reason,
            },
        )
        self.assertEqual(code, 200)
        self.assertEqual(approved["ledger_entry"]["amount_usd"], 250000.0)

        # Garcia Sounds sync cannot overwrite creator provenance or duplicate royalty ID
        op_tok = self._token(role="operator")
        code, prov_err = self.service.handle_request(
            "POST",
            "/api/v1/garcia-sounds/royalties/sync",
            headers={"Authorization": f"Bearer {op_tok}"},
            body={"track_id": "revolution", "creator_ens": "hijack.eth", "gross_paid_usd": 1000.0},
        )
        self.assertEqual(code, 409)

        # Appending new royalty row works and preserves provenance
        code, roy_ok = self.service.handle_request(
            "POST",
            "/api/v1/garcia-sounds/royalties/sync",
            headers={"Authorization": f"Bearer {op_tok}"},
            body={
                "royalty_id": "GS-ROY-2026-001",
                "track_id": "revolution",
                "partner_name": "Google Cloud Infrastructure",
                "gross_paid_usd": 10000.0,
                "royalty_percent": 12.5,
            },
        )
        self.assertEqual(code, 200)
        self.assertEqual(roy_ok["royalty_record"]["creator_net_usd"], 8750.0)

        # Duplicate royalty_id is blocked as immutable overwrite
        code, dup_err = self.service.handle_request(
            "POST",
            "/api/v1/garcia-sounds/royalties/sync",
            headers={"Authorization": f"Bearer {op_tok}"},
            body={
                "royalty_id": "GS-ROY-2026-001",
                "track_id": "revolution",
                "gross_paid_usd": 999.0,
            },
        )
        self.assertEqual(code, 409)

    def test_pubsub_event_failure_and_dead_letter_recovery_plus_audit_chain(self) -> None:
        op_tok = self._token(role="operator")
        self.fail_pubsub = True

        # Trigger an event while Pub/Sub is failing -> captured in dead letter queue
        code, _ = self.service.handle_request(
            "POST",
            "/api/v1/connectors/events/execute",
            headers={"Authorization": f"Bearer {op_tok}"},
            body={"action": "publish_event", "params": {"source_platform": "GARCIA_SOUNDS", "event_type": "STEM_SYNC"}},
        )
        self.assertEqual(code, 200)
        _, dlq = self.service.handle_request(
            "GET", "/api/v1/events/dead-letter", headers={"Authorization": f"Bearer {op_tok}"}
        )
        self.assertEqual(len(dlq["dead_letters"]), 1)

        # Restore Pub/Sub and run recovery endpoint
        self.fail_pubsub = False
        code, rec = self.service.handle_request(
            "POST", "/api/v1/events/recover", headers={"Authorization": f"Bearer {op_tok}"}
        )
        self.assertEqual(code, 200)
        self.assertEqual(len(rec["recovered_ids"]), 1)
        self.assertEqual(rec["remaining_dead_letter"], 0)

        # Audit hash chain remains 100% valid across publish_event + recover_dead_letters
        _, verify = self.service.handle_request(
            "GET", "/api/v1/bridge/audit/verify", headers={"Authorization": f"Bearer {op_tok}"}
        )
        self.assertTrue(verify["valid"])
        self.assertEqual(verify["checked_count"], 2)

    def test_ssrf_guard_rejects_internal_metadata_or_http_urls(self) -> None:
        with self.assertRaises(Exception):
            validate_safe_https_url("http://169.254.169.254/latest/meta-data/")
        with self.assertRaises(Exception):
            validate_safe_https_url("https://localhost:8080/internal")

    def test_remaining_connectors_gmail_docs_calendar_gemini_firebase(self) -> None:
        op_tok = self._token(role="operator")
        for mod, action, params in [
            ("gmail", "list_licensing_threads", {"query": "Garcia Sounds"}),
            ("docs", "create_versioned_report", {"title": "ANIKA Bridge Audit v1"}),
            ("calendar", "schedule_royalty_review", {"summary": "Q4 Royalty Payout", "start_iso": "2026-12-15T10:00:00Z"}),
            ("gemini", "classify_asset", {"prompt": "432 Hz 92 BPM master stem"}),
            ("firebase", "upsert_sync_metadata", {"doc_id": "anika_sync", "metadata": {"status": "SYNCED"}}),
        ]:
            code, res = self.service.handle_request(
                "POST",
                f"/api/v1/connectors/{mod}/execute",
                headers={"Authorization": f"Bearer {op_tok}"},
                body={"action": action, "params": params},
            )
            self.assertEqual(code, 200, f"{mod}.{action} failed: {res}")
            self.assertEqual(res["module_id"], mod)

    def test_allowlisted_operator_email_and_connection_check_matrix(self) -> None:
        from app.config import (
            DEFAULT_FIRESTORE_DATABASE_ID,
            DEFAULT_GCP_PROJECT_ID,
        )

        # Default settings should bind directly to provisioned Google Cloud / Anika Inc identifiers
        default_settings = BridgeSettings.from_env(secret_fetcher=lambda _k, d="": d)
        self.assertEqual(default_settings.gcp_project_id, DEFAULT_GCP_PROJECT_ID)
        self.assertEqual(default_settings.firestore_database_id, DEFAULT_FIRESTORE_DATABASE_ID)

        # Token with verified allowlisted email and no explicit role claim elevates to treasury_admin
        now = int(time.time())
        verified_operator_tok = create_signed_hs256_token(
            {
                "sub": "firebase-uid-leonard",
                "email": "leonardggarcia47@gmail.com",
                "email_verified": True,
                "iat": now,
                "exp": now + 3600,
            },
            self.DEV_HMAC_SECRET,
        )
        code, matrix = self.service.handle_request(
            "GET",
            "/api/v1/bridge/connection-check",
            headers={"Authorization": f"Bearer {verified_operator_tok}"},
        )
        self.assertEqual(code, 200)
        self.assertTrue(matrix["overall_ready"])
        self.assertEqual(matrix["principal_role"], "treasury_admin")
        self.assertEqual(len(matrix["checks"]), 8)

    def test_gcp_firestore_and_oauth_adapters_with_fake_clients(self) -> None:
        from app.connectors.gcp_adapters import FirestorePersistenceAdapter, GoogleWorkspaceOAuthManager

        written_paths: list[tuple[str, dict]] = []

        class _FakeDoc:
            def __init__(self, path: str) -> None:
                self.path = path

            def set(self, payload: dict) -> None:
                written_paths.append((self.path, payload))

        class _FakeCollection:
            def __init__(self, path: str) -> None:
                self.path = path

            def document(self, doc_id: str) -> "_FakeDocRef":
                return _FakeDocRef(f"{self.path}/{doc_id}")

        class _FakeDocRef(_FakeDoc):
            def collection(self, name: str) -> _FakeCollection:
                return _FakeCollection(f"{self.path}/{name}")

        class _FakeFirestoreClient:
            def collection(self, name: str) -> _FakeCollection:
                return _FakeCollection(name)

        adapter = FirestorePersistenceAdapter(self.settings, firestore_client=_FakeFirestoreClient())
        ok_sync = adapter.write_sync_record(
            user_id="uid-leonard",
            doc_id="sync-001",
            source_platform="ANIKA_ANDROID",
            sync_kind="BRIDGE_METADATA",
            summary="Synced IP-LIQUIDATOR & Garcia Sounds",
            payload_hash="abc123",
        )
        self.assertTrue(ok_sync)
        self.assertEqual(written_paths[0][0], "users/uid-leonard/bridge_sync_records/sync-001")
        self.assertEqual(written_paths[0][1]["status"], "VERIFIED")

        # Test OAuth2 refresh exchange caching
        refresh_settings = BridgeSettings(
            google_workspace_client_id="client-id",
            google_workspace_client_secret="client-secret",
            google_workspace_refresh_token="refresh-tok",
        )
        exchange_calls = 0

        def _fake_exchange(_url: str, _form: bytes) -> dict:
            nonlocal exchange_calls
            exchange_calls += 1
            return {"access_token": "ya29.refreshed", "expires_in": 3600}

        oauth_mgr = GoogleWorkspaceOAuthManager(refresh_settings, clock=lambda: 1000.0, requester=_fake_exchange)
        self.assertTrue(oauth_mgr.has_credentials())
        self.assertEqual(oauth_mgr.get_access_token(), "ya29.refreshed")
        self.assertEqual(oauth_mgr.get_access_token(), "ya29.refreshed")
        self.assertEqual(exchange_calls, 1)

    def test_backend_tools_catalog_banking_build_and_dynamic_tool_generation(self) -> None:
        reader_tok = self._token(role="reader")
        operator_tok = self._token(role="operator")
        admin_tok = self._token(uid="uid-leonard", role="treasury_admin")

        # 1. Catalog exposes built-in banking, build, and intelligent tools
        code, cat = self.service.handle_request(
            "GET",
            "/api/v1/backend-tools/catalog",
            headers={"Authorization": f"Bearer {reader_tok}"},
        )
        self.assertEqual(code, 200)
        self.assertEqual(cat["total_count"], 7)

        # 2. Reader can run READ banking & build tools
        code, tres = self.service.handle_request(
            "POST",
            "/api/v1/backend-tools/execute",
            headers={"Authorization": f"Bearer {reader_tok}"},
            body={
                "tool_id": "inspect_bank_treasury_positions",
                "params": {"operating_cash_usd": 300000.0, "reserve_cash_usd": 50000.0},
            },
        )
        self.assertEqual(code, 200)
        self.assertEqual(tres["permission_tier"], "READ")
        self.assertGreater(tres["result"]["recommended_sweep_usd"], 0.0)

        code, build_res = self.service.handle_request(
            "POST",
            "/api/v1/backend-tools/execute",
            headers={"Authorization": f"Bearer {reader_tok}"},
            body={
                "tool_id": "analyze_android_build_manifest",
                "params": {"compile_sdk": 36, "target_sdk": 36, "is_minify_enabled": False},
            },
        )
        self.assertEqual(code, 200)
        self.assertLess(build_res["result"]["readiness_score"], 100)

        # 3. Reader is DENIED from WRITE dynamic tool generation (403)
        code, denied_gen = self.service.handle_request(
            "POST",
            "/api/v1/backend-tools/execute",
            headers={"Authorization": f"Bearer {reader_tok}"},
            body={"tool_id": "generate_backend_tool_blueprint", "params": {"tool_id": "sofr_rate_watcher"}},
        )
        self.assertEqual(code, 403)
        self.assertIn("backend_tools:write", denied_gen["error"])

        # 4. Operator CAN generate & register a brand-new backend tool, then immediately invoke it
        code, gen_ok = self.service.handle_request(
            "POST",
            "/api/v1/backend-tools/execute",
            headers={"Authorization": f"Bearer {operator_tok}"},
            body={
                "tool_id": "generate_backend_tool_blueprint",
                "params": {
                    "tool_id": "sofr_rate_watcher",
                    "title": "NY Fed SOFR Curve Watcher",
                    "domain": "BANKING",
                    "permission_tier": "READ",
                    "description": "Monitors NY Fed SOFR spread deltas.",
                },
            },
        )
        self.assertEqual(code, 200)
        self.assertEqual(gen_ok["result"]["total_catalog_tools"], 8)
        self.assertIn("sofr_rate_watcher", gen_ok["result"]["kotlin_bridge_stub"].lower())

        code, exec_dyn = self.service.handle_request(
            "POST",
            "/api/v1/backend-tools/execute",
            headers={"Authorization": f"Bearer {reader_tok}"},
            body={"tool_id": "sofr_rate_watcher", "params": {"sofr_bps": 435}},
        )
        self.assertEqual(code, 200)
        self.assertEqual(exec_dyn["result"]["origin"], "DYNAMIC_GENERATED")

        # 5. Critical banking wire clearing requires treasury_admin + explicit authorization + OFAC clear
        code, denied_wire = self.service.handle_request(
            "POST",
            "/api/v1/backend-tools/execute",
            headers={"Authorization": f"Bearer {operator_tok}"},
            body={
                "tool_id": "stage_bank_iso20022_clearing",
                "params": {"creditor_name": "Garcia Sounds", "routing_aba": "021000021", "amount_usd": 1500.0},
            },
        )
        self.assertEqual(code, 403)

        reason = "Approved vendor settlement batch on FedNow"
        explicit_tok = compute_explicit_auth_digest(
            uid="uid-leonard",
            action="backend_tool.stage_bank_iso20022_clearing",
            resource_id="stage_bank_iso20022_clearing",
            reason=reason,
            secret=self.EXPLICIT_SECRET,
        )
        code, ok_wire = self.service.handle_request(
            "POST",
            "/api/v1/backend-tools/execute",
            headers={"Authorization": f"Bearer {admin_tok}", "X-Anika-Explicit-Auth": explicit_tok},
            body={
                "tool_id": "stage_bank_iso20022_clearing",
                "authorization_reason": reason,
                "params": {"creditor_name": "Garcia Sounds LLC", "routing_aba": "021000021", "amount_usd": 4500.0},
            },
        )
        self.assertEqual(code, 200)
        self.assertTrue(ok_wire["result"]["clearing_id"].startswith("CLR-"))

        # Audit chain stays valid across all backend tool calls & denials
        _, verify = self.service.handle_request(
            "GET", "/api/v1/bridge/audit/verify", headers={"Authorization": f"Bearer {admin_tok}"}
        )
        self.assertTrue(verify["valid"])


if __name__ == "__main__":
    unittest.main()
