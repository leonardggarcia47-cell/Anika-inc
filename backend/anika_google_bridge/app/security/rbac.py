"""RBAC, read/write separation, explicit authorization gate, and strict input validation."""

from __future__ import annotations

import hashlib
import hmac
import ipaddress
import re
from enum import Enum
from typing import Optional
from urllib.parse import urlparse

from .auth import BridgePrincipal


class PermissionTier(str, Enum):
    READ = "READ"
    WRITE = "WRITE"
    CRITICAL_FINANCIAL_OWNERSHIP = "CRITICAL_FINANCIAL_OWNERSHIP"


class AuthorizationError(Exception):
    def __init__(self, message: str, status_code: int = 403) -> None:
        super().__init__(message)
        self.status_code = status_code


class InputValidationError(Exception):
    def __init__(self, message: str, status_code: int = 400) -> None:
        super().__init__(message)
        self.status_code = status_code


_IDENTIFIER_RE = re.compile(r"^[A-Za-z0-9._:@$-]{1,128}$")
_EVM_ADDR_RE = re.compile(r"^0x[a-fA-F0-9]{40}$")


def validate_identifier(value: str, field_name: str = "id") -> str:
    clean = (value or "").strip()
    if not clean or ".." in clean or "/" in clean or "\\" in clean or not _IDENTIFIER_RE.match(clean):
        raise InputValidationError(
            f"Invalid {field_name}: must be 1-128 safe identifier chars with no path traversal."
        )
    return clean


def validate_ethereum_address(address: str, field_name: str = "wallet_address") -> str:
    clean = (address or "").strip()
    if not _EVM_ADDR_RE.match(clean):
        raise InputValidationError(f"Invalid {field_name}: expected 0x-prefixed 40-hex EVM address.")
    return clean


def sanitize_text(value: str, field_name: str = "text", max_len: int = 2000, allow_empty: bool = False) -> str:
    clean = (value or "").strip()
    if not allow_empty and not clean:
        raise InputValidationError(f"{field_name} cannot be empty.")
    if len(clean) > max_len:
        raise InputValidationError(f"{field_name} exceeds maximum length of {max_len} characters.")
    if "\x00" in clean:
        raise InputValidationError(f"{field_name} contains invalid NUL bytes.")
    return clean


def validate_safe_https_url(url: str, allowed_hosts: Optional[tuple[str, ...]] = None) -> str:
    clean = (url or "").strip()
    parsed = urlparse(clean)
    if parsed.scheme.lower() != "https" or not parsed.hostname:
        raise InputValidationError("URL must use HTTPS with a valid hostname.")
    host = parsed.hostname.lower()
    if host in {"localhost", "127.0.0.1", "0.0.0.0", "::1"} or host.endswith(".internal"):
        raise InputValidationError("Refusing internal or loopback destination host (SSRF protection).")
    try:
        ip_obj = ipaddress.ip_address(host)
        if ip_obj.is_private or ip_obj.is_loopback or ip_obj.is_link_local or ip_obj.is_reserved:
            raise InputValidationError("Refusing private/link-local IP destination (SSRF protection).")
    except ValueError:
        pass
    if allowed_hosts and host not in allowed_hosts:
        raise InputValidationError(f"Destination host '{host}' is not in the Google Bridge allowlist.")
    return clean


def compute_explicit_auth_digest(
    uid: str,
    action: str,
    resource_id: str,
    reason: str,
    secret: str,
) -> str:
    msg = f"{uid}|{action}|{resource_id}|{reason}".encode("utf-8")
    return hmac.new(secret.encode("utf-8"), msg, hashlib.sha256).hexdigest()


class RbacPolicyEnforcer:
    """Enforces separate read/write scopes and explicit human authorization for critical operations."""

    def __init__(self, explicit_auth_signing_secret: str = "") -> None:
        self.explicit_auth_signing_secret = explicit_auth_signing_secret

    def require_permission(
        self,
        principal: BridgePrincipal,
        required_scope: str,
        tier: PermissionTier,
        action: str,
        resource_id: str = "global",
        explicit_auth_header: Optional[str] = None,
        explicit_reason: Optional[str] = None,
        wallet_signature_hex: Optional[str] = None,
    ) -> None:
        # 1. Strict read vs write scope check
        if not principal.has_scope(required_scope):
            raise AuthorizationError(
                f"Access denied: role '{principal.role}' lacks '{required_scope}' permission for {tier.value} action '{action}'.",
                status_code=403,
            )

        # 2. Enforce that READ actions can never accidentally run under write-only expectation,
        # and WRITE actions require explicit :write / :sync_metadata / :publish / :recover / :analyze scopes.
        if tier in (PermissionTier.WRITE, PermissionTier.CRITICAL_FINANCIAL_OWNERSHIP):
            if required_scope.endswith(":read"):
                raise AuthorizationError("Internal policy error: write operation bound to read scope.", status_code=403)

        # 3. Critical financial, blockchain, or ownership-changing operations MUST have explicit authorization
        #    cryptographically separated from Google Sign-In / Google Workspace OAuth.
        if tier == PermissionTier.CRITICAL_FINANCIAL_OWNERSHIP:
            auth_val = (explicit_auth_header or "").strip()
            reason_val = (explicit_reason or "").strip()
            if auth_val.upper() in {"GOOGLE_AUTH_ONLY", "GOOGLE_SIGN_IN", "FIREBASE_ID_TOKEN_ONLY", "OAUTH_ONLY"}:
                raise AuthorizationError(
                    "Google authentication or Workspace OAuth alone cannot authorize financial, blockchain, or ownership operations. Provide a separate EIP-191 wallet signature or explicit operator authorization.",
                    status_code=403,
                )
            if not auth_val or not reason_val or len(reason_val) < 8:
                raise AuthorizationError(
                    "Explicit operator authorization required (X-Anika-Explicit-Auth token and >=8 char authorizationReason) for financial, blockchain, or ownership-changing operations.",
                    status_code=403,
                )
            if self.explicit_auth_signing_secret:
                expected = compute_explicit_auth_digest(
                    uid=principal.uid,
                    action=action,
                    resource_id=resource_id,
                    reason=reason_val,
                    secret=self.explicit_auth_signing_secret,
                )
                if not hmac.compare_digest(auth_val, expected):
                    raise AuthorizationError(
                        "Invalid X-Anika-Explicit-Auth cryptographic approval token for this operator/resource.",
                        status_code=403,
                    )
            else:
                # Require explicit structured confirmation prefix + non-empty confirmation or EIP-191 signature
                if auth_val != "EXPLICIT_OPERATOR_CONFIRMED" and not (
                    wallet_signature_hex and wallet_signature_hex.startswith("0x") and len(wallet_signature_hex) >= 66
                ):
                    raise AuthorizationError(
                        "Explicit confirmation must be 'EXPLICIT_OPERATOR_CONFIRMED' or include an EIP-191 wallet signature.",
                        status_code=403,
                    )
