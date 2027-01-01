"""Firebase Identity verification and caller principal extraction.

Android clients authenticate with their Firebase Auth ID Token (Bearer <jwt>).
Private Google Workspace or Gemini credentials are never passed to or from Android.
"""

from __future__ import annotations

import base64
import hashlib
import hmac
import json
import time
from dataclasses import dataclass, field
from typing import Callable, Optional

from ..config import BridgeSettings


class AuthenticationError(Exception):
    """Raised when Firebase ID token or caller credentials fail verification."""

    def __init__(self, message: str, status_code: int = 401) -> None:
        super().__init__(message)
        self.status_code = status_code


@dataclass(frozen=True)
class BridgePrincipal:
    uid: str
    email: str
    role: str  # "reader", "operator", "treasury_admin"
    scopes: frozenset[str] = field(default_factory=frozenset)
    auth_provider: str = "firebase_auth"
    token_iat: int = 0
    token_exp: int = 0

    def has_scope(self, scope: str) -> bool:
        return scope in self.scopes or "*" in self.scopes


ROLE_DEFAULT_SCOPES: dict[str, frozenset[str]] = {
    "reader": frozenset(
        {
            "bridge:read",
            "drive:read",
            "gmail:read",
            "sheets:read",
            "docs:read",
            "calendar:read",
            "gcs:read",
            "gemini:read",
            "firebase:read",
            "events:read",
            "ip_liquidator:read",
            "garcia_sounds:read",
            "backend_tools:read",
        }
    ),
    "operator": frozenset(
        {
            "bridge:read",
            "bridge:oauth",
            "drive:read",
            "drive:write",
            "gmail:read",
            "gmail:write",
            "sheets:read",
            "sheets:write",
            "docs:read",
            "docs:write",
            "calendar:read",
            "calendar:write",
            "gcs:read",
            "gcs:write",
            "gemini:read",
            "gemini:analyze",
            "firebase:read",
            "firebase:sync_metadata",
            "events:read",
            "events:publish",
            "events:recover",
            "ip_liquidator:read",
            "ip_liquidator:sync_metadata",
            "garcia_sounds:read",
            "garcia_sounds:sync_metadata",
            "backend_tools:read",
            "backend_tools:write",
        }
    ),
    "treasury_admin": frozenset(
        {
            "bridge:read",
            "bridge:oauth",
            "drive:read",
            "drive:write",
            "gmail:read",
            "gmail:write",
            "sheets:read",
            "sheets:write",
            "docs:read",
            "docs:write",
            "calendar:read",
            "calendar:write",
            "gcs:read",
            "gcs:write",
            "gemini:read",
            "gemini:analyze",
            "firebase:read",
            "firebase:sync_metadata",
            "events:read",
            "events:publish",
            "events:recover",
            "ip_liquidator:read",
            "ip_liquidator:sync_metadata",
            "ip_liquidator:drawdown",
            "garcia_sounds:read",
            "garcia_sounds:sync_metadata",
            "garcia_sounds:ownership_transfer",
            "backend_tools:read",
            "backend_tools:write",
            "backend_tools:critical_write",
        }
    ),
}


def _b64url_decode(segment: str) -> bytes:
    padding = "=" * (-len(segment) % 4)
    return base64.urlsafe_b64decode(segment + padding)


def _b64url_encode(data: bytes) -> str:
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode("ascii")


def create_signed_hs256_token(payload: dict, secret: str) -> str:
    """Helper used in local dev/integration tests to mint verifiable HS256 test tokens."""
    header = {"alg": "HS256", "typ": "JWT"}
    h_b64 = _b64url_encode(json.dumps(header, separators=(",", ":")).encode("utf-8"))
    p_b64 = _b64url_encode(json.dumps(payload, separators=(",", ":")).encode("utf-8"))
    signing_input = f"{h_b64}.{p_b64}".encode("ascii")
    sig = hmac.new(secret.encode("utf-8"), signing_input, hashlib.sha256).digest()
    return f"{h_b64}.{p_b64}.{_b64url_encode(sig)}"


class FirebaseIdentityVerifier:
    """Verifies Firebase Auth ID tokens (production Google Auth or injected/HMAC verifier)."""

    def __init__(
        self,
        settings: BridgeSettings,
        custom_verifier: Optional[Callable[[str], dict]] = None,
        clock: Callable[[], int] = lambda: int(time.time()),
    ) -> None:
        self.settings = settings
        self.custom_verifier = custom_verifier
        self.clock = clock

    def authenticate_authorization_header(self, auth_header: Optional[str]) -> BridgePrincipal:
        if not auth_header or not auth_header.strip():
            raise AuthenticationError("Missing Authorization Bearer token.", status_code=401)
        parts = auth_header.strip().split(" ", 1)
        if len(parts) != 2 or parts[0].lower() != "bearer" or not parts[1].strip():
            raise AuthenticationError("Authorization header must use Bearer <firebase_id_token>.", status_code=401)
        return self.verify_token(parts[1].strip())

    def verify_token(self, token: str) -> BridgePrincipal:
        if self.custom_verifier is not None:
            claims = self.custom_verifier(token)
            return self._claims_to_principal(claims)

        # In Cloud Run with google-auth installed, verify Firebase RS256 ID token against Google certs.
        claims = self._try_google_auth_verify(token)
        if claims is None:
            claims = self._verify_hmac_dev_token(token)
        return self._claims_to_principal(claims)

    def _try_google_auth_verify(self, token: str) -> Optional[dict]:
        try:
            from google.oauth2 import id_token  # type: ignore
            from google.auth.transport import requests as grequests  # type: ignore

            project_id = self.settings.firebase_project_id or self.settings.gcp_project_id
            if not project_id:
                return None
            req = grequests.Request()
            decoded = id_token.verify_firebase_token(token, req, audience=project_id)
            if not decoded:
                raise AuthenticationError("Firebase ID token returned empty claims.", status_code=401)
            return dict(decoded)
        except ImportError:
            return None
        except AuthenticationError:
            raise
        except Exception as exc:
            # Do not fall through if RS256 verification explicitly rejected a real Firebase token,
            # unless dev HMAC fallback is explicitly enabled for local testing.
            if not (self.settings.allow_insecure_dev_tokens and self.settings.dev_shared_hmac_secret):
                raise AuthenticationError(f"Invalid Firebase ID token: {exc}", status_code=401) from exc
            return None

    def _verify_hmac_dev_token(self, token: str) -> dict:
        if not (self.settings.allow_insecure_dev_tokens and self.settings.dev_shared_hmac_secret):
            raise AuthenticationError(
                "Firebase ID token verifier unavailable or token rejected.",
                status_code=401,
            )
        segments = token.split(".")
        if len(segments) != 3:
            raise AuthenticationError("Malformed JWT token.", status_code=401)
        try:
            header = json.loads(_b64url_decode(segments[0]))
            payload = json.loads(_b64url_decode(segments[1]))
            signature = _b64url_decode(segments[2])
        except Exception as exc:
            raise AuthenticationError(f"Corrupted JWT encoding: {exc}", status_code=401) from exc

        if header.get("alg") != "HS256":
            raise AuthenticationError("Unsupported dev token algorithm.", status_code=401)

        signing_input = f"{segments[0]}.{segments[1]}".encode("ascii")
        expected_sig = hmac.new(
            self.settings.dev_shared_hmac_secret.encode("utf-8"),
            signing_input,
            hashlib.sha256,
        ).digest()
        if not hmac.compare_digest(signature, expected_sig):
            raise AuthenticationError("Invalid JWT signature.", status_code=401)
        return payload

    def _claims_to_principal(self, claims: dict) -> BridgePrincipal:
        now = self.clock()
        uid = str(claims.get("sub") or claims.get("user_id") or claims.get("uid") or "").strip()
        if not uid:
            raise AuthenticationError("Token claims missing subject uid.", status_code=401)
        exp = int(claims.get("exp") or 0)
        iat = int(claims.get("iat") or 0)
        if exp and exp < now:
            raise AuthenticationError("Firebase ID token has expired.", status_code=401)

        email = str(claims.get("email") or "").strip()
        email_verified = bool(claims.get("email_verified", False))
        explicit_role = str(claims.get("anika_role") or claims.get("role") or "").strip()
        if explicit_role in ROLE_DEFAULT_SCOPES:
            role = explicit_role
        elif email_verified and email.lower() in self.settings.operator_email_allowlist:
            role = "treasury_admin"
        else:
            role = "reader"

        explicit_scopes = claims.get("scopes")
        base_scopes = set(ROLE_DEFAULT_SCOPES[role])
        if isinstance(explicit_scopes, list):
            # Scopes in claims can further constrain or intersect; never escalate above role ceiling
            requested = {str(s) for s in explicit_scopes}
            allowed = base_scopes.intersection(requested) if role != "treasury_admin" else base_scopes.union(requested)
        else:
            allowed = base_scopes

        return BridgePrincipal(
            uid=uid,
            email=email,
            role=role,
            scopes=frozenset(allowed),
            auth_provider=str(claims.get("firebase", {}).get("sign_in_provider", "firebase_auth")),
            token_iat=iat,
            token_exp=exp,
        )
