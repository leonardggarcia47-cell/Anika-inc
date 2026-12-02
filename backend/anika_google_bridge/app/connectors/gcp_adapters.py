"""Live Google Cloud adapters (Cloud Firestore named DB, Pub/Sub publisher, Workspace OAuth2).

These adapters bind ANIKA Google Bridge cleanly to:
- GCP Project: gen-lang-client-0783264732 (706410201219)
- Named Firestore DB: ai-studio-android-anikainc-7023f7ed-4c77-46a9-b905-cea1d7d483ea
- Pub/Sub Topic: anika-bridge-events
- Server-side Google Workspace OAuth2 token refresh via oauth2.googleapis.com
"""

from __future__ import annotations

import logging
import time
from datetime import datetime, timezone
from threading import Lock
from typing import Any, Optional
from urllib import parse as urlparse_qs
from urllib import request as urlrequest

from ..config import BridgeSettings
from ..security.rbac import validate_identifier, validate_safe_https_url

logger = logging.getLogger("anika.bridge.gcp")


class FirestorePersistenceAdapter:
    """Persists append-only audit logs and Bridge sync metadata to the named Firestore database.

    Document fields match `/firestore.rules` 1:1 (`bridge_sync_records` & `bridge_audit_logs`)
    so Android SDK listeners (`FirestoreCloudSyncRepository`) and Cloud Run backend share one schema.
    """

    def __init__(self, settings: BridgeSettings, firestore_client: Any = None) -> None:
        self.settings = settings
        self._client = firestore_client
        self._init_attempted = firestore_client is not None

    def _get_client(self) -> Any:
        if self._client is not None:
            return self._client
        if self._init_attempted:
            return None
        self._init_attempted = True
        try:
            from google.cloud import firestore  # type: ignore

            self._client = firestore.Client(
                project=self.settings.gcp_project_id,
                database=self.settings.firestore_database_id,
            )
            return self._client
        except Exception as exc:  # pragma: no cover - local offline fallback
            logger.info("Firestore Admin client unavailable (using in-memory fallback): %s", exc)
            return None

    def is_connected(self) -> bool:
        return self._get_client() is not None

    def write_audit_entry(self, entry: dict[str, Any]) -> bool:
        client = self._get_client()
        if client is None:
            return False
        uid = str(entry.get("actor_uid") or "").strip()
        if not uid or uid == "anonymous":
            # Audit entries with authenticated UIDs are persisted into user-scoped append-only subcollections.
            uid = "anika_system_bridge"
        doc_id = f"audit-{int(entry.get('seq', 0)):06d}-{str(entry.get('entry_hash', ''))[:10]}"
        now_dt = datetime.now(timezone.utc)
        doc_ref = (
            client.collection("users")
            .document(uid)
            .collection("bridge_audit_logs")
            .document(doc_id)
        )
        doc_ref.set(
            {
                "userId": uid,
                "seq": int(entry.get("seq", 0)),
                "module": str(entry.get("module", "google_bridge"))[:64],
                "action": str(entry.get("action", "event"))[:120],
                "permissionTier": str(entry.get("permission_tier", "READ"))[:48],
                "resourceId": str(entry.get("resource_id", "global"))[:128],
                "outcome": str(entry.get("outcome", "ALLOWED"))[:32],
                "detail": str(entry.get("detail", ""))[:500],
                "entryHash": str(entry.get("entry_hash", ""))[:64],
                "prevHash": str(entry.get("prev_hash", ""))[:64],
                "createdAt": now_dt,
            }
        )
        return True

    def write_sync_record(
        self,
        user_id: str,
        doc_id: str,
        source_platform: str,
        sync_kind: str,
        summary: str,
        payload_hash: str,
        status: str = "VERIFIED",
    ) -> bool:
        client = self._get_client()
        if client is None:
            return False
        uid = validate_identifier(user_id, "user_id")
        clean_doc_id = validate_identifier(doc_id, "doc_id")
        now_dt = datetime.now(timezone.utc)
        doc_ref = (
            client.collection("users")
            .document(uid)
            .collection("bridge_sync_records")
            .document(clean_doc_id)
        )
        doc_ref.set(
            {
                "userId": uid,
                "sourcePlatform": source_platform[:64],
                "syncKind": sync_kind[:64],
                "summary": summary[:500],
                "payloadHash": payload_hash[:64],
                "status": status[:32],
                "createdAt": now_dt,
                "updatedAt": now_dt,
            }
        )
        return True


class PubSubPublisherAdapter:
    """Publishes ANIKA Bridge domain events to Google Cloud Pub/Sub."""

    def __init__(self, settings: BridgeSettings, publisher_client: Any = None) -> None:
        self.settings = settings
        self._publisher = publisher_client
        self._init_attempted = publisher_client is not None

    def _get_publisher(self) -> Any:
        if self._publisher is not None:
            return self._publisher
        if self._init_attempted:
            return None
        self._init_attempted = True
        try:
            from google.cloud import pubsub_v1  # type: ignore

            self._publisher = pubsub_v1.PublisherClient()
            return self._publisher
        except Exception as exc:  # pragma: no cover - local offline fallback
            logger.info("Pub/Sub client unavailable (using in-memory queue): %s", exc)
            return None

    def is_configured(self) -> bool:
        return bool(self.settings.gcp_project_id and self.settings.pubsub_topic_events)

    def has_client(self) -> bool:
        return self._get_publisher() is not None

    def publish(self, event_record: Any) -> Optional[str]:
        publisher = self._get_publisher()
        if publisher is None:
            return None
        import json

        topic_path = f"projects/{self.settings.gcp_project_id}/topics/{self.settings.pubsub_topic_events}"
        payload_bytes = json.dumps(event_record.to_dict(), sort_keys=True).encode("utf-8")
        future = publisher.publish(
            topic_path,
            payload_bytes,
            source_platform=str(event_record.source_platform),
            event_type=str(event_record.event_type),
            event_id=str(event_record.event_id),
        )
        msg_id = future.result(timeout=10)
        return str(msg_id)


class GoogleWorkspaceOAuthManager:
    """Server-side Google Workspace OAuth2 token provider (consent URL, code exchange & refresh cache)."""

    AUTH_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth"
    TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token"

    def __init__(self, settings: BridgeSettings, clock=lambda: time.time(), requester=None) -> None:
        self.settings = settings
        self._clock = clock
        self._requester = requester
        self._lock = Lock()
        self._cached_token: str = settings.google_oauth_access_token
        self._expires_at: float = float("inf") if settings.google_oauth_access_token else 0.0
        self._runtime_refresh_token: str = settings.google_workspace_refresh_token

    def has_credentials(self) -> bool:
        return bool(
            self._cached_token
            or (
                self.settings.google_workspace_client_id
                and self.settings.google_workspace_client_secret
                and self._runtime_refresh_token
            )
        )

    def build_authorize_url(self, state: str = "anika-bridge-oauth", code_challenge: str = "") -> dict[str, Any]:
        params: dict[str, str] = {
            "client_id": self.settings.google_workspace_client_id,
            "redirect_uri": self.settings.oauth_redirect_uri,
            "response_type": "code",
            "scope": " ".join(self.settings.workspace_oauth_scopes),
            "access_type": "offline",
            "include_granted_scopes": "true",
            "prompt": "consent",
            "state": state,
        }
        if code_challenge:
            params["code_challenge"] = code_challenge
            params["code_challenge_method"] = "S256"
        return {
            "authorize_url": f"{self.AUTH_ENDPOINT}?{urlparse_qs.urlencode(params)}",
            "client_id": self.settings.google_workspace_client_id,
            "redirect_uri": self.settings.oauth_redirect_uri,
            "scopes": list(self.settings.workspace_oauth_scopes),
            "workspace_project_id": self.settings.workspace_project_id,
        }

    def exchange_authorization_code(self, code: str, code_verifier: str = "") -> dict[str, Any]:
        clean_code = (code or "").strip()
        if not clean_code:
            raise ValueError("Authorization code cannot be empty.")
        if not self.settings.google_workspace_client_id or not self.settings.google_workspace_client_secret:
            raise ValueError(
                "Backend OAuth client_id and client_secret must be configured in GCP Secret Manager."
            )
        safe_url = validate_safe_https_url(
            self.TOKEN_ENDPOINT, allowed_hosts=self.settings.allowed_webhook_hosts
        )
        form_map = {
            "code": clean_code,
            "client_id": self.settings.google_workspace_client_id,
            "client_secret": self.settings.google_workspace_client_secret,
            "redirect_uri": self.settings.oauth_redirect_uri,
            "grant_type": "authorization_code",
        }
        if code_verifier:
            form_map["code_verifier"] = code_verifier
        form_data = urlparse_qs.urlencode(form_map).encode("utf-8")
        if self._requester is not None:
            data = self._requester(safe_url, form_data)
        else:  # pragma: no cover
            import json

            req = urlrequest.Request(
                safe_url,
                data=form_data,
                headers={"Content-Type": "application/x-www-form-urlencoded", "Accept": "application/json"},
                method="POST",
            )
            with urlrequest.urlopen(req, timeout=15) as resp:
                data = json.loads(resp.read().decode("utf-8") or "{}")
        access_tok = str(data.get("access_token") or "").strip()
        refresh_tok = str(data.get("refresh_token") or "").strip()
        expires_in = int(data.get("expires_in") or 3600)
        with self._lock:
            if access_tok:
                self._cached_token = access_tok
                self._expires_at = self._clock() + max(120, expires_in)
            if refresh_tok:
                self._runtime_refresh_token = refresh_tok
        # Never return raw tokens or client secrets to Android callers
        return {
            "oauth_connected": bool(access_tok or refresh_tok),
            "refresh_token_stored_on_backend": bool(self._runtime_refresh_token),
            "scopes_granted": str(data.get("scope") or " ".join(self.settings.workspace_oauth_scopes)).split(),
            "expires_in_seconds": expires_in,
        }

    def get_access_token(self) -> str:
        with self._lock:
            now = self._clock()
            if self._cached_token and now < (self._expires_at - 60):
                return self._cached_token
            if self.settings.google_oauth_access_token:
                self._cached_token = self.settings.google_oauth_access_token
                return self._cached_token
            if not (
                self.settings.google_workspace_client_id
                and self.settings.google_workspace_client_secret
                and self._runtime_refresh_token
            ):
                return ""
            safe_url = validate_safe_https_url(
                self.TOKEN_ENDPOINT, allowed_hosts=self.settings.allowed_webhook_hosts
            )
            form_data = urlparse_qs.urlencode(
                {
                    "client_id": self.settings.google_workspace_client_id,
                    "client_secret": self.settings.google_workspace_client_secret,
                    "refresh_token": self._runtime_refresh_token,
                    "grant_type": "refresh_token",
                }
            ).encode("utf-8")
            if self._requester is not None:
                data = self._requester(safe_url, form_data)
            else:  # pragma: no cover - live Google OAuth2 HTTP call
                import json

                req = urlrequest.Request(
                    safe_url,
                    data=form_data,
                    headers={"Content-Type": "application/x-www-form-urlencoded", "Accept": "application/json"},
                    method="POST",
                )
                with urlrequest.urlopen(req, timeout=15) as resp:
                    data = json.loads(resp.read().decode("utf-8") or "{}")
            token = str(data.get("access_token") or "").strip()
            expires_in = int(data.get("expires_in") or 3600)
            if token:
                self._cached_token = token
                self._expires_at = now + max(120, expires_in)
            return token
