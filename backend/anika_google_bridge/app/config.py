"""Configuration and Secret Manager loader for ANIKA Google Bridge.

Private credentials remain strictly on the backend (Google Cloud Run / Secret Manager).
Nothing in this module ever returns raw API keys, client secrets, or refresh tokens to Android clients.
"""

from __future__ import annotations

import logging
import os
from dataclasses import dataclass
from typing import Callable, Optional

logger = logging.getLogger("anika.bridge.config")

# Canonical provisioned Google Cloud / Firebase project identifiers for Anika Incorporated
DEFAULT_GCP_PROJECT_ID = "gen-lang-client-0783264732"
DEFAULT_GCP_PROJECT_NUMBER = "706410201219"
DEFAULT_FIRESTORE_DATABASE_ID = "ai-studio-android-anikainc-7023f7ed-4c77-46a9-b905-cea1d7d483ea"
DEFAULT_GCS_BUCKET_NAME = "gen-lang-client-0783264732.firebasestorage.app"
DEFAULT_ANDROID_PACKAGE_NAME = "com.aistudio.anikainc.vqrmtx"
DEFAULT_ANDROID_MOBILE_SDK_APP_ID = "1:706410201219:android:9bfa6037bc4ea541af9bb6"
DEFAULT_ANDROID_SHA1_HEX = "55:5A:A1:EE:73:E1:E2:8D:C4:12:28:48:AB:74:08:1C:B9:1A:55:DC"
DEFAULT_OPERATOR_EMAIL = "leonardggarcia47@gmail.com"

# Google Workspace OAuth project & client provisioned for Drive, Gmail, Sheets, Docs & Calendar
DEFAULT_WORKSPACE_PROJECT_ID = "project-f9da57cd-bc34-4d2a-99c"
DEFAULT_WORKSPACE_PROJECT_NUMBER = "547951550102"
DEFAULT_WORKSPACE_CLIENT_ID = "547951550102-o1o39nb16kdpp81k0kde8iteivc74qvk.apps.googleusercontent.com"
DEFAULT_OAUTH_REDIRECT_URI = "https://anika-google-bridge-706410201219.us-west2.run.app/api/v1/oauth/callback"
DEFAULT_WORKSPACE_SCOPES: tuple[str, ...] = (
    "https://www.googleapis.com/auth/drive.file",
    "https://www.googleapis.com/auth/gmail.readonly",
    "https://www.googleapis.com/auth/gmail.send",
    "https://www.googleapis.com/auth/spreadsheets",
    "https://www.googleapis.com/auth/documents",
    "https://www.googleapis.com/auth/calendar.events",
)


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
    version: str = "1.2.0"
    ecosystem_build_id: str = "Gemini Anika Inc 7.9"
    environment: str = "production"
    cloud_run_region: str = "us-west2"
    gcp_project_id: str = DEFAULT_GCP_PROJECT_ID
    gcp_project_number: str = DEFAULT_GCP_PROJECT_NUMBER
    firebase_project_id: str = DEFAULT_GCP_PROJECT_ID
    firestore_database_id: str = DEFAULT_FIRESTORE_DATABASE_ID
    gcs_bucket_name: str = DEFAULT_GCS_BUCKET_NAME
    android_package_name: str = DEFAULT_ANDROID_PACKAGE_NAME
    android_mobile_sdk_app_id: str = DEFAULT_ANDROID_MOBILE_SDK_APP_ID
    android_sha1_fingerprint: str = DEFAULT_ANDROID_SHA1_HEX
    workspace_project_id: str = DEFAULT_WORKSPACE_PROJECT_ID
    workspace_project_number: str = DEFAULT_WORKSPACE_PROJECT_NUMBER
    workspace_oauth_scopes: tuple[str, ...] = DEFAULT_WORKSPACE_SCOPES
    oauth_redirect_uri: str = DEFAULT_OAUTH_REDIRECT_URI
    pubsub_topic_events: str = "anika-bridge-events"
    gemini_model: str = "gemini-3.8-flash"
    secret_manager_enabled: bool = False
    allow_insecure_dev_tokens: bool = False
    dev_shared_hmac_secret: str = ""
    explicit_auth_signing_secret: str = ""
    gemini_api_key: str = ""
    google_oauth_access_token: str = ""
    google_workspace_client_id: str = DEFAULT_WORKSPACE_CLIENT_ID
    google_workspace_client_secret: str = ""
    google_workspace_refresh_token: str = ""
    operator_email_allowlist: tuple[str, ...] = (DEFAULT_OPERATOR_EMAIL,)
    canonical_owner_ens: str = "leonardg.base.eth"
    canonical_treasury_address: str = "0x2E85106E70B556bc88dd36131A2650b1bd81dF16"
    canonical_vault_address: str = "0x1acD283da5fA5B5f00921E3fdE0353aEB8015e55"
    canonical_chain_id: int = 8453
    allowed_webhook_hosts: tuple[str, ...] = (
        "www.googleapis.com",
        "gmail.googleapis.com",
        "sheets.googleapis.com",
        "docs.googleapis.com",
        "storage.googleapis.com",
        "generativelanguage.googleapis.com",
        "pubsub.googleapis.com",
        "oauth2.googleapis.com",
    )

    @classmethod
    def from_env(
        cls,
        secret_fetcher: Optional[Callable[[str, str], str]] = None,
    ) -> "BridgeSettings":
        gcp_project = os.environ.get("GCP_PROJECT_ID", DEFAULT_GCP_PROJECT_ID).strip() or DEFAULT_GCP_PROJECT_ID
        fb_project = os.environ.get("FIREBASE_PROJECT_ID", gcp_project).strip() or gcp_project
        sm_enabled = os.environ.get("SECRET_MANAGER_ENABLED", "false").lower() == "true"
        resolver = SecretResolver(project_id=gcp_project, enable_secret_manager=sm_enabled)
        fetch = secret_fetcher or resolver.get_secret

        raw_allowlist = os.environ.get("ANIKA_OPERATOR_EMAILS", DEFAULT_OPERATOR_EMAIL).strip()
        allowlist = tuple(e.strip().lower() for e in raw_allowlist.split(",") if e.strip()) or (DEFAULT_OPERATOR_EMAIL,)
        client_id = (
            os.environ.get("GOOGLE_WORKSPACE_CLIENT_ID", "").strip()
            or fetch("GOOGLE_WORKSPACE_CLIENT_ID", DEFAULT_WORKSPACE_CLIENT_ID)
            or DEFAULT_WORKSPACE_CLIENT_ID
        )

        return cls(
            service_name=os.environ.get("BRIDGE_SERVICE_NAME", "anika-google-bridge").strip(),
            version=os.environ.get("BRIDGE_VERSION", "1.2.0").strip(),
            environment=os.environ.get("BRIDGE_ENV", "production").strip(),
            cloud_run_region=os.environ.get("CLOUD_RUN_REGION", "us-west2").strip(),
            gcp_project_id=gcp_project,
            gcp_project_number=os.environ.get("GCP_PROJECT_NUMBER", DEFAULT_GCP_PROJECT_NUMBER).strip(),
            firebase_project_id=fb_project,
            firestore_database_id=os.environ.get(
                "FIRESTORE_DATABASE_ID", DEFAULT_FIRESTORE_DATABASE_ID
            ).strip()
            or DEFAULT_FIRESTORE_DATABASE_ID,
            gcs_bucket_name=os.environ.get("GCS_BUCKET_NAME", DEFAULT_GCS_BUCKET_NAME).strip()
            or DEFAULT_GCS_BUCKET_NAME,
            android_package_name=os.environ.get(
                "ANDROID_PACKAGE_NAME", DEFAULT_ANDROID_PACKAGE_NAME
            ).strip(),
            android_mobile_sdk_app_id=os.environ.get(
                "ANDROID_MOBILE_SDK_APP_ID", DEFAULT_ANDROID_MOBILE_SDK_APP_ID
            ).strip(),
            workspace_project_id=os.environ.get(
                "GOOGLE_WORKSPACE_PROJECT_ID", DEFAULT_WORKSPACE_PROJECT_ID
            ).strip(),
            workspace_project_number=os.environ.get(
                "GOOGLE_WORKSPACE_PROJECT_NUMBER", DEFAULT_WORKSPACE_PROJECT_NUMBER
            ).strip(),
            oauth_redirect_uri=os.environ.get(
                "OAUTH_REDIRECT_URI", DEFAULT_OAUTH_REDIRECT_URI
            ).strip(),
            pubsub_topic_events=os.environ.get("PUBSUB_TOPIC_EVENTS", "anika-bridge-events").strip(),
            gemini_model=os.environ.get("GEMINI_MODEL", "gemini-3.8-flash").strip(),
            secret_manager_enabled=sm_enabled,
            allow_insecure_dev_tokens=os.environ.get("ALLOW_DEV_TOKENS", "false").lower() == "true",
            dev_shared_hmac_secret=fetch("ANIKA_DEV_HMAC_SECRET", ""),
            explicit_auth_signing_secret=fetch("ANIKA_EXPLICIT_AUTH_SECRET", ""),
            gemini_api_key=fetch("GEMINI_API_KEY", ""),
            google_oauth_access_token=fetch("GOOGLE_WORKSPACE_ACCESS_TOKEN", ""),
            google_workspace_client_id=client_id,
            google_workspace_client_secret=fetch("GOOGLE_WORKSPACE_CLIENT_SECRET", ""),
            google_workspace_refresh_token=fetch("GOOGLE_WORKSPACE_REFRESH_TOKEN", ""),
            operator_email_allowlist=allowlist,
        )

    def public_redacted_summary(self) -> dict:
        """Safe diagnostic summary containing zero raw secret values."""
        workspace_live = bool(
            self.google_oauth_access_token
            or (
                self.google_workspace_client_id
                and self.google_workspace_client_secret
                and self.google_workspace_refresh_token
            )
        )
        return {
            "service_name": self.service_name,
            "version": self.version,
            "ecosystem_build_id": self.ecosystem_build_id,
            "environment": self.environment,
            "cloud_run_region": self.cloud_run_region,
            "gcp_project_id": self.gcp_project_id,
            "gcp_project_number": self.gcp_project_number,
            "gcp_project_configured": bool(self.gcp_project_id),
            "firebase_project_id": self.firebase_project_id,
            "firebase_project_configured": bool(self.firebase_project_id),
            "firestore_database_id": self.firestore_database_id,
            "gcs_bucket_name": self.gcs_bucket_name,
            "gcs_bucket_configured": bool(self.gcs_bucket_name),
            "android_package_name": self.android_package_name,
            "workspace_project_id": self.workspace_project_id,
            "workspace_oauth_client_configured": bool(self.google_workspace_client_id),
            "workspace_oauth_scopes_count": len(self.workspace_oauth_scopes),
            "pubsub_topic_events": self.pubsub_topic_events,
            "gemini_model": self.gemini_model,
            "secret_manager_enabled": self.secret_manager_enabled,
            "gemini_credential_status": _mask_secret(self.gemini_api_key),
            "workspace_credential_status": "OAUTH_REFRESH_READY"
            if (self.google_workspace_refresh_token and not self.google_oauth_access_token)
            else _mask_secret(self.google_oauth_access_token),
            "workspace_live_ready": workspace_live,
            "canonical_owner_ens": self.canonical_owner_ens,
            "canonical_treasury_address": self.canonical_treasury_address,
            "canonical_chain_id": self.canonical_chain_id,
            "wallet_auth_separated_from_google": True,
            "keys_shipped_to_android": False,
        }
