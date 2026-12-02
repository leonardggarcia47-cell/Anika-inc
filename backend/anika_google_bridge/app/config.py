"""Configuration and Secret Manager loader for ANIKA Google Bridge.

Private credentials remain strictly on the backend (Google Cloud Run / Secret Manager).
Nothing in this module ever returns raw API keys or credentials to Android clients.
"""

from __future__ import annotations

import logging
import os
from dataclasses import dataclass, field
from typing import Callable, Optional

logger = logging.getLogger("anika.bridge.config")


def _mask_secret(value: str) -> str:
    clean = (value or "").strip()
    if not clean:
        return "UNSET"
    if len(clean) <= 8:
        return "***CONFIGURED***"
    return f"{clean[:4]}...{clean[-4:]}"


class SecretResolver:
    """Resolves server-side secrets from GCP Secret Manager with env fallback."""

    def __init__(self, project_id: str, enable_secret_manager: bool = False) -> None:
        self.project_id = project_id
        self.enable_secret_manager = enable_secret_manager
        self._sm_client = None

    def get_secret(self, name: str, default: str = "") -> str:
        env_val = os.environ.get(name, "").strip()
        if env_val:
            return env_val
        if self.enable_secret_manager and self.project_id:
            try:
                if self._sm_client is None:
                    from google.cloud import secretmanager  # type: ignore

                    self._sm_client = secretmanager.SecretManagerServiceClient()
                resource = f"projects/{self.project_id}/secrets/{name}/versions/latest"
                resp = self._sm_client.access_secret_version(request={"name": resource})
                return resp.payload.data.decode("utf-8").strip()
            except Exception as exc:  # pragma: no cover - runtime GCP fallback
                logger.warning("Secret Manager lookup skipped for %s: %s", name, exc)
        return default


@dataclass(frozen=True)
class BridgeSettings:
    service_name: str = "anika-google-bridge"
    version: str = "1.0.0"
    ecosystem_build_id: str = "Gemini Anika Inc 7.9"
    environment: str = "production"
    gcp_project_id: str = ""
    firebase_project_id: str = ""
    firestore_database_id: str = "ai-studio-android"
    gcs_bucket_name: str = ""
    pubsub_topic_events: str = "anika-bridge-events"
    gemini_model: str = "gemini-3.8-flash"
    secret_manager_enabled: bool = False
    allow_insecure_dev_tokens: bool = False
    dev_shared_hmac_secret: str = ""
    explicit_auth_signing_secret: str = ""
    gemini_api_key: str = ""
    google_oauth_access_token: str = ""
    canonical_owner_ens: str = "leonardg.base.eth"
    canonical_treasury_address: str = "0x2E85106E70B556bc88dd36131A2650b1bd81dF16"
    canonical_vault_address: str = "0x1acD283da5fA5B5f00921E3fdE0353aEB8015e55"
    canonical_chain_id: int = 8453
    allowed_webhook_hosts: tuple[str, ...] = (
        "www.googleapis.com",
        "gmail.googleapis.com",
        "sheets.googleapis.com",
        "docs.googleapis.com",
        "generativelanguage.googleapis.com",
        "pubsub.googleapis.com",
    )

    @classmethod
    def from_env(
        cls,
        secret_fetcher: Optional[Callable[[str, str], str]] = None,
    ) -> "BridgeSettings":
        gcp_project = os.environ.get("GCP_PROJECT_ID", "").strip()
        fb_project = os.environ.get("FIREBASE_PROJECT_ID", gcp_project).strip()
        sm_enabled = os.environ.get("SECRET_MANAGER_ENABLED", "false").lower() == "true"
        resolver = SecretResolver(project_id=gcp_project, enable_secret_manager=sm_enabled)
        fetch = secret_fetcher or resolver.get_secret

        return cls(
            service_name=os.environ.get("BRIDGE_SERVICE_NAME", "anika-google-bridge").strip(),
            version=os.environ.get("BRIDGE_VERSION", "1.0.0").strip(),
            environment=os.environ.get("BRIDGE_ENV", "production").strip(),
            gcp_project_id=gcp_project,
            firebase_project_id=fb_project,
            firestore_database_id=os.environ.get("FIRESTORE_DATABASE_ID", "ai-studio-android").strip(),
            gcs_bucket_name=os.environ.get("GCS_BUCKET_NAME", "").strip(),
            pubsub_topic_events=os.environ.get("PUBSUB_TOPIC_EVENTS", "anika-bridge-events").strip(),
            gemini_model=os.environ.get("GEMINI_MODEL", "gemini-3.8-flash").strip(),
            secret_manager_enabled=sm_enabled,
            allow_insecure_dev_tokens=os.environ.get("ALLOW_DEV_TOKENS", "false").lower() == "true",
            dev_shared_hmac_secret=fetch("ANIKA_DEV_HMAC_SECRET", ""),
            explicit_auth_signing_secret=fetch("ANIKA_EXPLICIT_AUTH_SECRET", ""),
            gemini_api_key=fetch("GEMINI_API_KEY", ""),
            google_oauth_access_token=fetch("GOOGLE_WORKSPACE_ACCESS_TOKEN", ""),
        )

    def public_redacted_summary(self) -> dict:
        """Safe diagnostic summary containing zero raw secret values."""
        return {
            "service_name": self.service_name,
            "version": self.version,
            "ecosystem_build_id": self.ecosystem_build_id,
            "environment": self.environment,
            "gcp_project_configured": bool(self.gcp_project_id),
            "firebase_project_configured": bool(self.firebase_project_id),
            "firestore_database_id": self.firestore_database_id,
            "gcs_bucket_configured": bool(self.gcs_bucket_name),
            "pubsub_topic_events": self.pubsub_topic_events,
            "gemini_model": self.gemini_model,
            "secret_manager_enabled": self.secret_manager_enabled,
            "gemini_credential_status": _mask_secret(self.gemini_api_key),
            "workspace_credential_status": _mask_secret(self.google_oauth_access_token),
            "canonical_owner_ens": self.canonical_owner_ens,
            "canonical_chain_id": self.canonical_chain_id,
            "keys_shipped_to_android": False,
        }
