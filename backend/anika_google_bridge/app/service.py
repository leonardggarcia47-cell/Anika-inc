"""Unified ANIKA Google Bridge service orchestrating auth, RBAC, connectors, domains, and immutable audit."""

from __future__ import annotations

from dataclasses import asdict
from typing import Any, Optional

from .config import BridgeSettings
from .connectors.gcp_adapters import (
    FirestorePersistenceAdapter,
    GoogleWorkspaceOAuthManager,
    PubSubPublisherAdapter,
)
from .connectors.google_services import (
    CalendarBridge,
    CloudStorageBridge,
    ConnectorHttpError,
    DocsBridge,
    DriveBridge,
    EventBridge,
    FirebaseBridge,
    GeminiBridge,
    GmailBridge,
    GoogleHttpTransport,
    SheetsBridge,
)
from .domains.backend_tools import BackendToolsOrchestrator
from .domains.garcia_sounds import GarciaSoundsAdapter, OwnershipProvenanceViolationError
from .domains.ip_liquidator import ImmutableRecordOverwriteError, IpLiquidatorAdapter
from .security.audit import ImmutableAuditLog
from .security.auth import AuthenticationError, BridgePrincipal, FirebaseIdentityVerifier
from .security.rbac import (
    AuthorizationError,
    InputValidationError,
    PermissionTier,
    RbacPolicyEnforcer,
    sanitize_text,
)


class AnikaGoogleBridgeService:
    """Shared integration & authorization layer for IP-LIQUIDATOR, Garcia Sounds, and ANIKA Android."""

    def __init__(
        self,
        settings: Optional[BridgeSettings] = None,
        verifier: Optional[FirebaseIdentityVerifier] = None,
        transport: Optional[GoogleHttpTransport] = None,
        event_publisher_fn=None,
        firestore_audit_sink=None,
        firestore_adapter: Optional[FirestorePersistenceAdapter] = None,
        pubsub_adapter: Optional[PubSubPublisherAdapter] = None,
        oauth_manager: Optional[GoogleWorkspaceOAuthManager] = None,
    ) -> None:
        self.settings = settings or BridgeSettings.from_env()
        self.verifier = verifier or FirebaseIdentityVerifier(self.settings)
        self.rbac = RbacPolicyEnforcer(
            explicit_auth_signing_secret=self.settings.explicit_auth_signing_secret
        )
        self.firestore_adapter = firestore_adapter or FirestorePersistenceAdapter(self.settings)
        audit_sink = firestore_audit_sink if firestore_audit_sink is not None else self.firestore_adapter
        self.audit = ImmutableAuditLog(firestore_sink=audit_sink)
        self.transport = transport or GoogleHttpTransport()
        self.oauth_manager = oauth_manager or GoogleWorkspaceOAuthManager(self.settings)
        self.pubsub_adapter = pubsub_adapter or PubSubPublisherAdapter(self.settings)
        effective_publisher = event_publisher_fn or (
            self.pubsub_adapter.publish if self.pubsub_adapter.has_client() else None
        )

        # Connectors
        self.drive = DriveBridge(self.settings, self.transport, oauth_manager=self.oauth_manager)
        self.gmail = GmailBridge(self.settings, self.transport, oauth_manager=self.oauth_manager)
        self.sheets = SheetsBridge(self.settings, self.transport, oauth_manager=self.oauth_manager)
        self.docs = DocsBridge(self.settings, self.transport, oauth_manager=self.oauth_manager)
        self.calendar = CalendarBridge(self.settings, self.transport, oauth_manager=self.oauth_manager)
        self.gcs = CloudStorageBridge(self.settings, self.transport, oauth_manager=self.oauth_manager)
        self.gemini = GeminiBridge(self.settings, self.transport)
        self.firebase = FirebaseBridge(self.settings, firestore_adapter=self.firestore_adapter)
        self.events = EventBridge(self.settings, publisher_fn=effective_publisher)
        self._connectors = {
            self.drive.MODULE_ID: self.drive,
            self.gmail.MODULE_ID: self.gmail,
            self.sheets.MODULE_ID: self.sheets,
            self.docs.MODULE_ID: self.docs,
            self.calendar.MODULE_ID: self.calendar,
            self.gcs.MODULE_ID: self.gcs,
            self.gemini.MODULE_ID: self.gemini,
            self.firebase.MODULE_ID: self.firebase,
            self.events.MODULE_ID: self.events,
        }

        # Domain Adapters
        self.ip_liquidator = IpLiquidatorAdapter()
        self.garcia_sounds = GarciaSoundsAdapter()
        self.backend_tools = BackendToolsOrchestrator()

    def handle_request(
        self,
        method: str,
        path: str,
        headers: Optional[dict[str, str]] = None,
        body: Optional[dict[str, Any]] = None,
    ) -> tuple[int, dict[str, Any]]:
        norm_headers = {k.lower(): v for k, v in (headers or {}).items()}
        payload = body or {}
        m = method.upper()
        clean_path = path.split("?", 1)[0]

        # Public readiness check (contains zero secrets or PII)
        if m == "GET" and clean_path == "/health":
            return 200, {
                "status": "HEALTHY",
                "bridge": self.settings.public_redacted_summary(),
                "audit_entries": self.audit.count(),
            }

        try:
            principal = self.verifier.authenticate_authorization_header(norm_headers.get("authorization"))
        except AuthenticationError as exc:
            self.audit.record(
                actor_uid="anonymous",
                actor_email="",
                actor_role="unauthenticated",
                module="google_identity",
                action=f"{m} {clean_path}",
                permission_tier=PermissionTier.READ.value,
                resource_id=clean_path,
                outcome="DENIED",
                detail=str(exc),
            )
            return exc.status_code, {"error": str(exc)}

        try:
            if m == "GET" and clean_path == "/api/v1/bridge/registry":
                return self._get_registry(principal)

            if m == "GET" and clean_path == "/api/v1/bridge/connection-check":
                return self._get_connection_check(principal)

            if m == "GET" and clean_path == "/api/v1/bridge/audit":
                return self._get_audit(principal)

            if m == "GET" and clean_path == "/api/v1/bridge/audit/verify":
                return self._verify_audit(principal)

            if m == "GET" and clean_path == "/api/v1/ip-liquidator/summary":
                return self._get_ip_liquidator_summary(principal)

            if m == "POST" and clean_path == "/api/v1/ip-liquidator/sync":
                return self._sync_ip_liquidator(principal, payload)

            if m == "POST" and clean_path == "/api/v1/ip-liquidator/drawdown":
                return self._drawdown_ip_liquidator(principal, norm_headers, payload)

            if m == "GET" and clean_path == "/api/v1/garcia-sounds/catalog":
                return self._get_garcia_sounds(principal)

            if m == "POST" and clean_path == "/api/v1/garcia-sounds/royalties/sync":
                return self._sync_garcia_royalty(principal, payload)

            if m == "POST" and clean_path == "/api/v1/garcia-sounds/ownership/transfer":
                return self._transfer_garcia_license(principal, norm_headers, payload)

            if m == "GET" and clean_path == "/api/v1/oauth/authorize-url":
                return self._get_oauth_authorize_url(principal)

            if m == "POST" and clean_path == "/api/v1/oauth/exchange":
                return self._exchange_oauth_code(principal, payload)

            if m == "GET" and clean_path == "/api/v1/events/dead-letter":
                return self._list_dead_letters(principal)

            if m == "POST" and clean_path == "/api/v1/events/recover":
                return self._recover_events(principal)

            if m == "GET" and clean_path == "/api/v1/backend-tools/catalog":
                return self._list_backend_tools(principal)

            if m == "POST" and clean_path == "/api/v1/backend-tools/execute":
                return self._execute_backend_tool(principal, norm_headers, payload)

            if m == "POST" and clean_path.startswith("/api/v1/connectors/") and clean_path.endswith("/execute"):
                parts = clean_path.strip("/").split("/")
                if len(parts) == 5:
                    module_id = parts[3]
                    return self._execute_connector(principal, module_id, payload)

            return 404, {"error": f"Unknown route: {m} {clean_path}"}

        except AuthorizationError as exc:
            self.audit.record(
                actor_uid=principal.uid,
                actor_email=principal.email,
                actor_role=principal.role,
                module="rbac",
                action=f"{m} {clean_path}",
                permission_tier="ENFORCED",
                resource_id=clean_path,
                outcome="DENIED",
                detail=str(exc),
                payload=payload,
            )
            return exc.status_code, {"error": str(exc)}
        except (ImmutableRecordOverwriteError, OwnershipProvenanceViolationError) as exc:
            self.audit.record(
                actor_uid=principal.uid,
                actor_email=principal.email,
                actor_role=principal.role,
                module="immutability_guard",
                action=f"{m} {clean_path}",
                permission_tier="PROTECTED",
                resource_id=str(payload.get("asset_id") or payload.get("track_id") or clean_path),
                outcome="CONFLICT_IMMUTABLE",
                detail=str(exc),
                payload=payload,
            )
            return exc.status_code, {"error": str(exc)}
        except (InputValidationError, ValueError) as exc:
            return 400, {"error": str(exc)}
        except ConnectorHttpError as exc:
            return exc.status_code, {"error": str(exc)}

    def _get_registry(self, principal: BridgePrincipal) -> tuple[int, dict[str, Any]]:
        self.rbac.require_permission(principal, "bridge:read", PermissionTier.READ, "view_registry")
        modules = [
            {
                "module_id": "google_identity",
                "title": "Google Identity",
                "google_services": ["Firebase Auth", "Cloud IAM"],
                "read_actions": ["authenticate_caller"],
                "write_actions": [],
                "status": "ACTIVE",
            }
        ]
        for connector in self._connectors.values():
            modules.append(asdict(connector.capability()))
        self.audit.record(
            principal.uid, principal.email, principal.role, "google_bridge", "view_registry",
            PermissionTier.READ.value, "registry", "ALLOWED", "Returned sanitized module registry"
        )
        return 200, {
            "principal": {"uid": principal.uid, "email": principal.email, "role": principal.role, "scopes": sorted(principal.scopes)},
            "bridge": self.settings.public_redacted_summary(),
            "modules": modules,
            "ecosystems": ["IP-LIQUIDATOR", "Garcia Sounds", "ANIKA Android"],
        }

    def _get_oauth_authorize_url(self, principal: BridgePrincipal) -> tuple[int, dict[str, Any]]:
        self.rbac.require_permission(principal, "bridge:read", PermissionTier.READ, "oauth_authorize_url")
        info = self.oauth_manager.build_authorize_url()
        self.audit.record(
            principal.uid,
            principal.email,
            principal.role,
            "google_workspace_oauth",
            "authorize_url",
            PermissionTier.READ.value,
            self.settings.workspace_project_id,
            "ALLOWED",
            "Generated Google Workspace OAuth consent URL with minimum scopes",
        )
        return 200, info

    def _exchange_oauth_code(self, principal: BridgePrincipal, payload: dict[str, Any]) -> tuple[int, dict[str, Any]]:
        self.rbac.require_permission(
            principal,
            "bridge:oauth",
            PermissionTier.WRITE,
            "oauth_exchange_code",
            resource_id=self.settings.workspace_project_id,
        )
        code = str(payload.get("code") or "")
        code_verifier = str(payload.get("code_verifier") or "")
        result = self.oauth_manager.exchange_authorization_code(code=code, code_verifier=code_verifier)
        self.audit.record(
            principal.uid,
            principal.email,
            principal.role,
            "google_workspace_oauth",
            "exchange_code",
            PermissionTier.WRITE.value,
            self.settings.workspace_project_id,
            "ALLOWED",
            f"Exchanged Workspace OAuth authorization code (refresh_ready={result.get('refresh_token_stored_on_backend')})",
            {"oauth_connected": result.get("oauth_connected")},
        )
        return 200, result

    def _get_connection_check(self, principal: BridgePrincipal) -> tuple[int, dict[str, Any]]:
        self.rbac.require_permission(principal, "bridge:read", PermissionTier.READ, "connection_check")
        checks = [
            {
                "id": "google_identity",
                "title": "Google Identity & Firebase Auth",
                "ready": bool(principal.uid and self.settings.firebase_project_id),
                "detail": f"uid={principal.uid} • role={principal.role} • project={self.settings.firebase_project_id}",
            },
            {
                "id": "google_workspace_oauth",
                "title": "Google Workspace OAuth (Drive, Gmail, Sheets, Docs, Calendar)",
                "ready": bool(self.settings.google_workspace_client_id),
                "detail": f"workspace_project={self.settings.workspace_project_id} • scopes={len(self.settings.workspace_oauth_scopes)} • token_live={self.oauth_manager.has_credentials()}",
            },
            {
                "id": "cloud_firestore",
                "title": "Cloud Firestore Named Database",
                "ready": bool(self.settings.firestore_database_id),
                "detail": f"db={self.settings.firestore_database_id} • live_admin_client={self.firestore_adapter.is_connected()}",
            },
            {
                "id": "cloud_storage",
                "title": "Google Cloud Storage Bucket",
                "ready": bool(self.settings.gcs_bucket_name),
                "detail": f"bucket={self.settings.gcs_bucket_name} • append_only_prefix=ANIKA_IMMUTABLE_BACKUP/",
            },
            {
                "id": "pubsub_events",
                "title": "Cloud Pub/Sub & Audit Logging",
                "ready": bool(self.settings.pubsub_topic_events),
                "detail": f"topic={self.settings.pubsub_topic_events} • pubsub_client={self.pubsub_adapter.has_client()} • audit_valid={self.audit.verify_chain().get('valid')}",
            },
            {
                "id": "ip_liquidator",
                "title": "IP-LIQUIDATOR Collateral Registry",
                "ready": True,
                "detail": f"vault={self.settings.canonical_vault_address} • chain={self.settings.canonical_chain_id}",
            },
            {
                "id": "garcia_sounds_treasury",
                "title": "Garcia Sounds & Anika Coinbase Treasury",
                "ready": True,
                "detail": f"ens={self.settings.canonical_owner_ens} • treasury={self.settings.canonical_treasury_address}",
            },
            {
                "id": "wallet_auth_isolation",
                "title": "Cryptographic Wallet Separation",
                "ready": True,
                "detail": "Google Sign-In/OAuth isolated; financial/blockchain ops require EIP-191 wallet sig or explicit operator approval",
            },
        ]
        self.audit.record(
            principal.uid,
            principal.email,
            principal.role,
            "google_bridge",
            "connection_check",
            PermissionTier.READ.value,
            self.settings.gcp_project_id,
            "ALLOWED",
            "Verified Google x Anika Inc connection matrix",
        )
        return 200, {
            "overall_ready": all(c["ready"] for c in checks),
            "project_id": self.settings.gcp_project_id,
            "project_number": self.settings.gcp_project_number,
            "workspace_project_id": self.settings.workspace_project_id,
            "firestore_database_id": self.settings.firestore_database_id,
            "android_package_name": self.settings.android_package_name,
            "principal_role": principal.role,
            "checks": checks,
        }

    def _get_audit(self, principal: BridgePrincipal) -> tuple[int, dict[str, Any]]:
        self.rbac.require_permission(principal, "bridge:read", PermissionTier.READ, "read_audit_log")
        return 200, {"entries": self.audit.list_entries(limit=100), "integrity": self.audit.verify_chain()}

    def _verify_audit(self, principal: BridgePrincipal) -> tuple[int, dict[str, Any]]:
        self.rbac.require_permission(principal, "bridge:read", PermissionTier.READ, "verify_audit_chain")
        return 200, self.audit.verify_chain()

    def _get_ip_liquidator_summary(self, principal: BridgePrincipal) -> tuple[int, dict[str, Any]]:
        self.rbac.require_permission(principal, "ip_liquidator:read", PermissionTier.READ, "read_ip_liquidator")
        self.audit.record(
            principal.uid, principal.email, principal.role, "ip_liquidator", "summary",
            PermissionTier.READ.value, "ip_liquidator", "ALLOWED", "Read IP-LIQUIDATOR snapshot"
        )
        return 200, self.ip_liquidator.summary()

    def _sync_ip_liquidator(self, principal: BridgePrincipal, payload: dict[str, Any]) -> tuple[int, dict[str, Any]]:
        asset_id = str(payload.get("asset_id") or "ip_liquidator")
        self.rbac.require_permission(
            principal, "ip_liquidator:sync_metadata", PermissionTier.WRITE, "sync_ip_metadata", resource_id=asset_id
        )
        revision = self.ip_liquidator.sync_metadata(payload)
        evt = self.events.publish_event("IP_LIQUIDATOR", "METADATA_SYNC_APPENDED", revision)
        self.audit.record(
            principal.uid, principal.email, principal.role, "ip_liquidator", "sync_metadata",
            PermissionTier.WRITE.value, asset_id, "ALLOWED", "Appended Drive/Sheets metadata revision", revision
        )
        return 200, {"revision": revision, "event": evt.to_dict()}

    def _drawdown_ip_liquidator(
        self, principal: BridgePrincipal, headers: dict[str, str], payload: dict[str, Any]
    ) -> tuple[int, dict[str, Any]]:
        asset_id = str(payload.get("asset_id") or "ip_vault")
        self.rbac.require_permission(
            principal,
            required_scope="ip_liquidator:drawdown",
            tier=PermissionTier.CRITICAL_FINANCIAL_OWNERSHIP,
            action="ip_liquidator_drawdown",
            resource_id=asset_id,
            explicit_auth_header=headers.get("x-anika-explicit-auth"),
            explicit_reason=str(payload.get("authorization_reason", "")),
            wallet_signature_hex=payload.get("wallet_signature_hex"),
        )
        result = self.ip_liquidator.execute_authorized_drawdown(payload)
        evt = self.events.publish_event("IP_LIQUIDATOR", "AUTHORIZED_COLLATERAL_DRAWDOWN", result["ledger_entry"])
        self.audit.record(
            principal.uid, principal.email, principal.role, "ip_liquidator", "authorized_drawdown",
            PermissionTier.CRITICAL_FINANCIAL_OWNERSHIP.value, asset_id, "ALLOWED",
            f"Authorized drawdown tx={result['ledger_entry']['transaction_id']}", result
        )
        return 200, {**result, "event": evt.to_dict()}

    def _get_garcia_sounds(self, principal: BridgePrincipal) -> tuple[int, dict[str, Any]]:
        self.rbac.require_permission(principal, "garcia_sounds:read", PermissionTier.READ, "read_garcia_catalog")
        self.audit.record(
            principal.uid, principal.email, principal.role, "garcia_sounds", "catalog",
            PermissionTier.READ.value, "garcia_sounds", "ALLOWED", "Read Garcia Sounds catalog & provenance"
        )
        return 200, self.garcia_sounds.catalog_summary()

    def _sync_garcia_royalty(self, principal: BridgePrincipal, payload: dict[str, Any]) -> tuple[int, dict[str, Any]]:
        track_id = str(payload.get("track_id") or "garcia_sounds")
        self.rbac.require_permission(
            principal, "garcia_sounds:sync_metadata", PermissionTier.WRITE, "sync_garcia_royalty", resource_id=track_id
        )
        record = self.garcia_sounds.sync_royalty_disclosure(payload)
        evt = self.events.publish_event("GARCIA_SOUNDS", "ROYALTY_DISCLOSURE_APPENDED", record)
        self.audit.record(
            principal.uid, principal.email, principal.role, "garcia_sounds", "sync_royalty",
            PermissionTier.WRITE.value, record["royalty_id"], "ALLOWED", "Appended royalty record without modifying provenance", record
        )
        return 200, {"royalty_record": record, "event": evt.to_dict()}

    def _transfer_garcia_license(
        self, principal: BridgePrincipal, headers: dict[str, str], payload: dict[str, Any]
    ) -> tuple[int, dict[str, Any]]:
        track_id = str(payload.get("track_id") or "revolution")
        self.rbac.require_permission(
            principal,
            required_scope="garcia_sounds:ownership_transfer",
            tier=PermissionTier.CRITICAL_FINANCIAL_OWNERSHIP,
            action="garcia_license_or_ownership",
            resource_id=track_id,
            explicit_auth_header=headers.get("x-anika-explicit-auth"),
            explicit_reason=str(payload.get("authorization_reason", "")),
            wallet_signature_hex=payload.get("wallet_signature_hex"),
        )
        grant = self.garcia_sounds.execute_authorized_license_or_transfer(payload)
        evt = self.events.publish_event("GARCIA_SOUNDS", "AUTHORIZED_LICENSE_GRANT", grant)
        self.audit.record(
            principal.uid, principal.email, principal.role, "garcia_sounds", "authorized_license",
            PermissionTier.CRITICAL_FINANCIAL_OWNERSHIP.value, track_id, "ALLOWED",
            f"Recorded license {grant['grant_id']} preserving creator {grant['preserved_creator_ens']}", grant
        )
        return 200, {"license_grant": grant, "event": evt.to_dict()}

    def _list_dead_letters(self, principal: BridgePrincipal) -> tuple[int, dict[str, Any]]:
        self.rbac.require_permission(principal, "events:read", PermissionTier.READ, "list_dead_letters")
        return 200, {"dead_letters": self.events.list_dead_letters()}

    def _recover_events(self, principal: BridgePrincipal) -> tuple[int, dict[str, Any]]:
        self.rbac.require_permission(principal, "events:recover", PermissionTier.WRITE, "recover_dead_letters")
        res = self.events.recover_dead_letters()
        self.audit.record(
            principal.uid, principal.email, principal.role, "events", "recover_dead_letters",
            PermissionTier.WRITE.value, "dead_letter_queue", "ALLOWED", "Reprocessed dead-letter events", res
        )
        return 200, res

    def _execute_connector(
        self, principal: BridgePrincipal, module_id: str, payload: dict[str, Any]
    ) -> tuple[int, dict[str, Any]]:
        if module_id not in self._connectors:
            return 404, {"error": f"Unknown Google Bridge module '{module_id}'."}
        action = sanitize_text(str(payload.get("action", "")), "action", 80)
        params = payload.get("params") if isinstance(payload.get("params"), dict) else {}
        connector = self._connectors[module_id]

        # Enforce read vs write permission BEFORE dispatching mutating connector execution cleanly
        cap = connector.capability()
        if action in cap.read_actions:
            required_tier = PermissionTier.READ
            required_scope = f"{module_id}:read"
        elif action in cap.write_actions:
            required_tier = PermissionTier.WRITE
            if module_id == "gemini":
                required_scope = "gemini:analyze"
            elif module_id == "firebase":
                required_scope = "firebase:sync_metadata"
            elif module_id == "events":
                required_scope = "events:recover" if action == "recover_dead_letters" else "events:publish"
            else:
                required_scope = f"{module_id}:write"
        else:
            raise InputValidationError(f"Unsupported action '{action}' for module '{module_id}'.")

        self.rbac.require_permission(
            principal=principal,
            required_scope=required_scope,
            tier=required_tier,
            action=f"{module_id}.{action}",
            resource_id=module_id,
        )
        tier, scope, output = connector.execute(action, params)
        self.audit.record(
            principal.uid, principal.email, principal.role, module_id, action,
            tier.value, module_id, "ALLOWED", f"Executed via scope {scope}", {"action": action}
        )
        return 200, {
            "module_id": module_id,
            "action": action,
            "permission_tier": tier.value,
            "scope_enforced": scope,
            "result": output,
        }

    def _list_backend_tools(self, principal: BridgePrincipal) -> tuple[int, dict[str, Any]]:
        self.rbac.require_permission(principal, "backend_tools:read", PermissionTier.READ, "list_backend_tools")
        tools = self.backend_tools.list_catalog()
        self.audit.record(
            principal.uid, principal.email, principal.role, "backend_tools", "catalog",
            PermissionTier.READ.value, "catalog", "ALLOWED", f"Listed {len(tools)} backend tools"
        )
        return 200, {"tools": tools, "total_count": len(tools)}

    def _execute_backend_tool(
        self, principal: BridgePrincipal, headers: dict[str, str], payload: dict[str, Any]
    ) -> tuple[int, dict[str, Any]]:
        tool_id = str(payload.get("tool_id") or "")
        params = payload.get("params") if isinstance(payload.get("params"), dict) else {}
        tool_def = self.backend_tools.resolve_tool(tool_id)
        tier = PermissionTier(tool_def.permission_tier)
        self.rbac.require_permission(
            principal=principal,
            required_scope=tool_def.required_scope,
            tier=tier,
            action=f"backend_tool.{tool_def.tool_id}",
            resource_id=tool_def.tool_id,
            explicit_auth_header=headers.get("x-anika-explicit-auth"),
            explicit_reason=str(payload.get("authorization_reason", "")),
            wallet_signature_hex=payload.get("wallet_signature_hex"),
        )
        result = self.backend_tools.execute_tool(tool_def.tool_id, params, actor_uid=principal.uid)
        evt = None
        if tier in (PermissionTier.WRITE, PermissionTier.CRITICAL_FINANCIAL_OWNERSHIP):
            evt = self.events.publish_event("BACKEND_TOOLS", f"TOOL_{tool_def.tool_id.upper()}", result).to_dict()
        self.audit.record(
            principal.uid,
            principal.email,
            principal.role,
            "backend_tools",
            tool_def.tool_id,
            tier.value,
            tool_def.tool_id,
            "ALLOWED",
            f"Executed backend tool {tool_def.tool_id} ({tool_def.domain})",
            result,
        )
        response_payload: dict[str, Any] = {
            "tool_id": tool_def.tool_id,
            "domain": tool_def.domain,
            "permission_tier": tier.value,
            "scope_enforced": tool_def.required_scope,
            "result": result,
        }
        if evt is not None:
            response_payload["event"] = evt
        return 200, response_payload
