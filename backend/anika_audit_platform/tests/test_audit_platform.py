"""Comprehensive tests for Anika Constitutional Banking & Audit Platform."""

from __future__ import annotations

import json
import sys
import threading
import unittest
from dataclasses import replace
from decimal import Decimal
from pathlib import Path
from urllib import error as urlerror
from urllib import request as urlrequest

ROOT_DIR = Path(__file__).resolve().parents[1]
if str(ROOT_DIR) not in sys.path:
    sys.path.insert(0, str(ROOT_DIR))

from app.chain import GENESIS_PREV_HASH, SettlementReceiptChain
from app.gates import (
    CharterAuditInput,
    DeficiencyPacketInput,
    evaluate_charter_and_reserves,
    evaluate_deficiency_packet,
    evaluate_write_gate,
)
from app.main import AuditPlatformService, run_stdlib_server
from cli.audit_cli import run_cli


class AuditPlatformTests(unittest.TestCase):
    def test_charter_and_reserve_evaluator_determinism(self) -> None:
        solvent = evaluate_charter_and_reserves(
            CharterAuditInput(
                charter_id="WA-CHARTER-001",
                claims_private_coinage_or_tender=False,
                deposits_usd=Decimal("1000000.00"),
                reserves_usd=Decimal("1050000.00"),
                operating_pnl_usd=Decimal("42000.50"),
                hidden_deferred_asset_usd=Decimal("0.00"),
                custody_proof_uri="https://custody.anika-inc.com/proof/wa-001",
            )
        )
        self.assertEqual(solvent["status"], "SOLVENT_VERIFIED")
        self.assertTrue(solvent["gaap_compliant"])
        self.assertFalse(solvent["mock_data_substituted"])
        self.assertEqual(solvent["solvency_ratio"], "1.050000")
        self.assertEqual(len(solvent["payload_sha256"]), 64)

        insolvent = evaluate_charter_and_reserves(
            CharterAuditInput(
                charter_id="WA-CHARTER-002",
                claims_private_coinage_or_tender=False,
                deposits_usd=Decimal("1000000.00"),
                reserves_usd=Decimal("850000.00"),
                operating_pnl_usd=Decimal("-15000.00"),
                hidden_deferred_asset_usd=Decimal("50000.00"),
                custody_proof_uri="https://custody.anika-inc.com/proof/wa-002",
            )
        )
        self.assertEqual(insolvent["status"], "DEFICIENCY_NON_GAAP_DEFERRAL")
        self.assertIn("DEFICIENCY_INSOLVENT", insolvent["flags"])
        self.assertFalse(insolvent["gaap_compliant"])

        voided = evaluate_charter_and_reserves(
            CharterAuditInput(
                charter_id="PRIVATE-COIN-003",
                claims_private_coinage_or_tender=True,
                deposits_usd=Decimal("500000.00"),
                reserves_usd=Decimal("500000.00"),
                operating_pnl_usd=Decimal("0.00"),
                hidden_deferred_asset_usd=Decimal("0.00"),
                custody_proof_uri="https://custody.anika-inc.com/proof/pc-003",
            )
        )
        self.assertEqual(voided["status"], "VOID_ON_CONFLICT")
        self.assertIn("VOID_ON_CONFLICT", voided["flags"])

    def test_deficiency_packet_never_substitutes_mock_data(self) -> None:
        packet = evaluate_deficiency_packet(
            DeficiencyPacketInput(
                packet_id="DEF-2026-01",
                charter_id="CHARTER-901",
                deficiency_code="DEFICIENCY_NON_PRODUCTION",
                requested_records=("Fedwire settlement blotter", "Reserve custody attestation"),
                missing_or_redacted_fields=("custody_proof_uri",),
                issued_to="Pacific Reserve Corp",
            )
        )
        self.assertEqual(packet["status"], "DEFICIENCY_NON_PRODUCTION")
        self.assertFalse(packet["mock_data_substituted"])
        self.assertFalse(packet["synthetic_backfill_allowed"])
        self.assertEqual(len(packet["payload_sha256"]), 64)

        with self.assertRaises(ValueError):
            evaluate_deficiency_packet(
                DeficiencyPacketInput(
                    packet_id="DEF-BAD",
                    charter_id="CHARTER-901",
                    deficiency_code="ESTIMATED_BALANCE",
                    requested_records=("Reserve schedule",),
                    missing_or_redacted_fields=(),
                    issued_to="Pacific Reserve Corp",
                )
            )

    def test_human_gated_write_approval_and_receipt_chain_integrity(self) -> None:
        chain = SettlementReceiptChain()

        read_gate = evaluate_write_gate(
            proposal_id="PROP-READ-1",
            action_type="READ_REPORT",
            contradicts_constitution=False,
            approved_by_human=None,
            approval_reason=None,
        )
        self.assertEqual(read_gate["status"], "APPROVED_READ_ONLY")
        self.assertTrue(read_gate["allow_execute"])

        hold_gate = evaluate_write_gate(
            proposal_id="PROP-WRITE-1",
            action_type="SETTLEMENT_WRITE",
            contradicts_constitution=False,
            approved_by_human="Leonard Garcia",
            approval_reason="",  # Missing approval reason must still hold
        )
        self.assertEqual(hold_gate["status"], "HOLD_FOR_HUMAN_APPROVAL")
        self.assertFalse(hold_gate["allow_execute"])
        self.assertIsNone(hold_gate["approved_by_human"])

        with self.assertRaises(PermissionError):
            chain.append_receipt(
                receipt_id="REC-BLOCKED",
                charter_id="WA-CHARTER-001",
                amount_usd=Decimal("100.00"),
                gate_result=hold_gate,
            )

        approved_1 = evaluate_write_gate(
            proposal_id="PROP-WRITE-1",
            action_type="SETTLEMENT_WRITE",
            contradicts_constitution=False,
            approved_by_human="Leonard Garcia",
            approval_reason="Verified 1:1 custody proof on Base settlement ledger",
        )
        self.assertEqual(approved_1["status"], "APPROVED_FOR_WRITE")
        self.assertTrue(approved_1["allow_execute"])

        r1 = chain.append_receipt(
            receipt_id="REC-001",
            charter_id="WA-CHARTER-001",
            amount_usd=Decimal("25000.00"),
            gate_result=approved_1,
            created_at_utc="2026-12-30T15:00:00Z",
        )
        self.assertEqual(r1.prev_hash, GENESIS_PREV_HASH)

        approved_2 = evaluate_write_gate(
            proposal_id="PROP-WRITE-2",
            action_type="SETTLEMENT_WRITE",
            contradicts_constitution=False,
            approved_by_human="Leonard Garcia",
            approval_reason="Second verified tranche",
        )
        r2 = chain.append_receipt(
            receipt_id="REC-002",
            charter_id="WA-CHARTER-001",
            amount_usd=Decimal("12500.00"),
            gate_result=approved_2,
            created_at_utc="2026-12-30T15:05:00Z",
        )
        self.assertEqual(r2.prev_hash, r1.entry_hash)

        ok_verify = chain.verify_chain()
        self.assertTrue(ok_verify["valid"])
        self.assertEqual(ok_verify["checked_count"], 2)
        self.assertEqual(ok_verify["head_hash"], r2.entry_hash)

        # Tamper detection check
        tampered = replace(r1, amount_usd="999999.00")
        bad_verify = chain.verify_chain([tampered, r2])
        self.assertFalse(bad_verify["valid"])
        self.assertIn("Tampered payload hash", bad_verify["error"])

    def test_service_and_http_endpoints(self) -> None:
        service = AuditPlatformService(database_url="")
        server = run_stdlib_server(host="127.0.0.1", port=0, service=service)
        port = server.server_address[1]
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()

        try:
            def _req(method: str, path: str, body: dict | None = None) -> tuple[int, dict]:
                data = json.dumps(body).encode("utf-8") if body is not None else None
                headers = {"Content-Type": "application/json"} if data is not None else {}
                req = urlrequest.Request(f"http://127.0.0.1:{port}{path}", data=data, headers=headers, method=method)
                try:
                    with urlrequest.urlopen(req, timeout=5) as resp:
                        return resp.status, json.loads(resp.read().decode("utf-8"))
                except urlerror.HTTPError as err:
                    return err.code, json.loads(err.read().decode("utf-8"))

            code, health = _req("GET", "/health")
            self.assertEqual(code, 200)
            self.assertEqual(health["default_mode"], "read_only_human_gated")

            code, audit = _req(
                "POST",
                "/v1/audits/charter-reserves",
                {
                    "charter_id": "WA-BANK-01",
                    "deposits_usd": "100000.00",
                    "reserves_usd": "100000.00",
                    "operating_pnl_usd": "4500.00",
                    "hidden_deferred_asset_usd": "0.00",
                    "custody_proof_uri": "https://custody.example/wa-bank-01",
                },
            )
            self.assertEqual(code, 200)
            self.assertEqual(audit["status"], "SOLVENT_VERIFIED")

            code, def_pkt = _req(
                "POST",
                "/v1/audits/deficiency-packet",
                {
                    "packet_id": "PKT-REDACT-7",
                    "charter_id": "WA-BANK-02",
                    "deficiency_code": "DEFICIENCY_REDACTION",
                    "requested_records": ["General Ledger Trial Balance"],
                    "missing_or_redacted_fields": ["Deferred Asset Footnote"],
                },
            )
            self.assertEqual(code, 200)
            self.assertEqual(def_pkt["status"], "DEFICIENCY_REDACTION")
            self.assertFalse(def_pkt["mock_data_substituted"])

            # Constitutional conflict -> 409
            code, conflict = _req(
                "POST",
                "/v1/settlements/propose",
                {
                    "proposal_id": "PROP-COIN-9",
                    "action_type": "SETTLEMENT_WRITE",
                    "contradicts_constitution": True,
                    "approved_by_human": "Operator",
                    "approval_reason": "Override attempt",
                },
            )
            self.assertEqual(code, 409)
            self.assertEqual(conflict["detail"]["status"], "VOID_ON_CONFLICT")

            # Missing human approver -> 202 HOLD_FOR_HUMAN_APPROVAL
            code, held = _req(
                "POST",
                "/v1/settlements/propose",
                {
                    "proposal_id": "PROP-HOLD-1",
                    "action_type": "SETTLEMENT_WRITE",
                },
            )
            self.assertEqual(code, 202)
            self.assertEqual(held["status"], "HOLD_FOR_HUMAN_APPROVAL")
            self.assertFalse(held["allow_execute"])

            # Valid human approval + receipt append -> 200
            code, approved = _req(
                "POST",
                "/v1/settlements/propose",
                {
                    "proposal_id": "PROP-HOLD-1",
                    "action_type": "SETTLEMENT_WRITE",
                    "approved_by_human": "Leonard Garcia",
                    "approval_reason": "Signed custody verification attached",
                    "record_receipt": True,
                    "charter_id": "WA-BANK-01",
                    "amount_usd": "10000.00",
                },
            )
            self.assertEqual(code, 200)
            self.assertEqual(approved["status"], "APPROVED_FOR_WRITE")
            self.assertEqual(approved["receipt"]["charter_id"], "WA-BANK-01")

            code, verify = _req("GET", "/v1/chain/verify")
            self.assertEqual(code, 200)
            self.assertTrue(verify["valid"])
            self.assertEqual(verify["checked_count"], 1)
        finally:
            server.shutdown()
            server.server_close()

    def test_cli_commands(self) -> None:
        code, res = run_cli([
            "reserve",
            "--charter-id", "WA-1",
            "--deposits-usd", "5000",
            "--reserves-usd", "5000",
            "--custody-proof-uri", "https://custody.example/wa-1",
        ])
        self.assertEqual(code, 0)
        self.assertEqual(res["status"], "SOLVENT_VERIFIED")

        code, pkt = run_cli([
            "deficiency",
            "--packet-id", "PKT-1",
            "--charter-id", "WA-2",
            "--code", "DEFICIENCY_NON_PRODUCTION",
            "--requested-record", "Reserve Custody Log",
        ])
        self.assertEqual(code, 2)
        self.assertEqual(pkt["deficiency_code"], "DEFICIENCY_NON_PRODUCTION")

        code, held = run_cli([
            "gate",
            "--proposal-id", "P-1",
            "--action-type", "SETTLEMENT_WRITE",
        ])
        self.assertEqual(code, 2)
        self.assertEqual(held["status"], "HOLD_FOR_HUMAN_APPROVAL")

        code, pipe = run_cli([
            "pipeline",
            "--charter-id", "WA-1",
            "--deposits-usd", "5000",
            "--reserves-usd", "5000",
            "--custody-proof-uri", "https://custody.example/wa-1",
            "--proposal-id", "P-PIPE-1",
            "--settlement-amount-usd", "500",
            "--approved-by-human", "Leonard Garcia",
            "--approval-reason", "Verified primary ledger",
        ])
        self.assertEqual(code, 0)
        self.assertIsNotNone(pipe["settlement_receipt"])
        self.assertTrue(pipe["chain_verification"]["valid"])


if __name__ == "__main__":
    unittest.main()
