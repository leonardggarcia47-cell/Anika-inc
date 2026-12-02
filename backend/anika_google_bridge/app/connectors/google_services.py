"""HTTP transport and Google Workspace / Gemini / Firebase / Pub/Sub connectors.

Every connector:
1. Keeps private credentials strictly inside the backend (Secret Manager / ADC / OAuth tokens).
2. Enforces separate read vs. write actions & scopes.
3. Never overwrites sealed contracts, financial ledgers, or ownership provenance records.
"""

from __future__ import annotations

import base64
import json
import uuid
from dataclasses import asdict, dataclass, field
from datetime import datetime, timezone
from typing import Any, Callable, Optional
from urllib import error as urlerror
from urllib import parse as urlparse_qs
from urllib import request as urlrequest

from ..config import BridgeSettings
from ..security.rbac import (
    InputValidationError,
    PermissionTier,
    sanitize_text,
    validate_identifier,
    validate_safe_https_url,
)


def _utc_now() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.%fZ")


class ConnectorHttpError(Exception):
    def __init__(self, message: str, status_code: int = 502) -> None:
        super().__init__(message)
        self.status_code = status_code


class GoogleHttpTransport:
    """Thin HTTPS JSON transport using stdlib urllib (zero external runtime dependency)."""

    def request_json(
        self,
        method: str,
        url: str,
        headers: dict[str, str],
        body: Optional[dict[str, Any]] = None,
        allowed_hosts: Optional[tuple[str, ...]] = None,
    ) -> dict[str, Any]:
        safe_url = validate_safe_https_url(url, allowed_hosts=allowed_hosts)
        data = None
        req_headers = {"Accept": "application/json", **headers}
        if body is not None:
            data = json.dumps(body).encode("utf-8")
            req_headers.setdefault("Content-Type", "application/json; charset=utf-8")
        req = urlrequest.Request(safe_url, data=data, headers=req_headers, method=method.upper())
        try:
            with urlrequest.urlopen(req, timeout=15) as resp:
                raw = resp.read().decode("utf-8") or "{}"
                return json.loads(raw)
        except urlerror.HTTPError as exc:
            err_body = exc.read().decode("utf-8", errors="ignore")[:240]
            raise ConnectorHttpError(f"Google API HTTP {exc.code}: {err_body}", status_code=502) from exc
        except urlerror.URLError as exc:
            raise ConnectorHttpError(f"Google API network error: {exc.reason}", status_code=503) from exc


@dataclass(frozen=True)
class ConnectorCapability:
    module_id: str
    title: str
    google_services: tuple[str, ...]
    read_actions: tuple[str, ...]
    write_actions: tuple[str, ...]
    status: str  # "CONFIGURED_LIVE", "READY_METADATA_ONLY", "ADC_OR_SECRET_REQUIRED"


@dataclass
class BridgeEventRecord:
    event_id: str
    topic: str
    source_platform: str  # "IP_LIQUIDATOR", "GARCIA_SOUNDS", "ANIKA_ANDROID", "GOOGLE_BRIDGE"
    event_type: str
    payload: dict[str, Any]
    published_at_utc: str
    status: str  # "PUBLISHED_PUBSUB", "BUFFERED_LOCAL", "DEAD_LETTER", "RECOVERED"
    attempt_count: int = 1
    last_error: str = ""

    def to_dict(self) -> dict[str, Any]:
        return asdict(self)


class DriveBridge:
    """Google Drive connector: asset documents, audio stems, contracts & append-only manifest backups."""

    MODULE_ID = "drive"

    def __init__(self, settings: BridgeSettings, transport: GoogleHttpTransport, oauth_manager: Any = None) -> None:
        self.settings = settings
        self.transport = transport
        self.oauth_manager = oauth_manager

    def _access_token(self) -> str:
        if self.oauth_manager is not None:
            tok = self.oauth_manager.get_access_token()
            if tok:
                return tok
        return self.settings.google_oauth_access_token

    def capability(self) -> ConnectorCapability:
        live = bool(self._access_token() or (self.oauth_manager and self.oauth_manager.has_credentials()))
        return ConnectorCapability(
            module_id=self.MODULE_ID,
            title="Drive Bridge",
            google_services=("Google Drive API v3", "Cloud Storage"),
            read_actions=("list_assets", "get_manifest"),
            write_actions=("stage_backup_revision",),
            status="CONFIGURED_LIVE" if live else "READY_METADATA_ONLY",
        )

    def execute(self, action: str, params: dict[str, Any]) -> tuple[PermissionTier, str, dict[str, Any]]:
        oauth_tok = self._access_token()
        if action == "list_assets":
            query = sanitize_text(str(params.get("query", "name contains 'ANIKA' or name contains 'GUA-IP'")), "query", 300)
            if oauth_tok:
                q_enc = urlparse_qs.quote(query)
                res = self.transport.request_json(
                    "GET",
                    f"https://www.googleapis.com/drive/v3/files?q={q_enc}&pageSize=10&fields=files(id,name,mimeType,modifiedTime)",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return PermissionTier.READ, "drive:read", {"mode": "LIVE_DRIVE_API", "files": res.get("files", [])}
            return (
                PermissionTier.READ,
                "drive:read",
                {
                    "mode": "LOCAL_METADATA_INDEX",
                    "query": query,
                    "files": [
                        {"id": "drv-gua-ip-3214", "name": "GUA-IP-PATE-2026-3214_Deed.pdf", "immutable": True},
                        {"id": "drv-garcia-432hz", "name": "GarciaSounds_432Hz_528Hz_Masters.zip", "immutable": True},
                    ],
                },
            )
        if action == "stage_backup_revision":
            asset_id = validate_identifier(str(params.get("asset_id", "")), "asset_id")
            summary = sanitize_text(str(params.get("summary", "")), "summary", 1000)
            revision_id = f"drv-rev-{uuid.uuid4().hex[:10]}"
            if oauth_tok:
                res = self.transport.request_json(
                    "POST",
                    "https://www.googleapis.com/drive/v3/files",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    body={
                        "name": f"ANIKA_BACKUP_{asset_id}_{revision_id}.json",
                        "mimeType": "application/json",
                        "description": summary[:240],
                    },
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return (
                    PermissionTier.WRITE,
                    "drive:write",
                    {"mode": "LIVE_DRIVE_API", "revision_id": revision_id, "drive_file": res, "overwrote_original": False},
                )
            return (
                PermissionTier.WRITE,
                "drive:write",
                {
                    "mode": "STAGED_APPEND_ONLY_REVISION",
                    "asset_id": asset_id,
                    "revision_id": revision_id,
                    "overwrote_original": False,
                },
            )
        raise InputValidationError(f"Unsupported DriveBridge action: {action}")


class GmailBridge:
    """Gmail connector: read licensing correspondence & send operator-authorized notifications."""

    MODULE_ID = "gmail"

    def __init__(self, settings: BridgeSettings, transport: GoogleHttpTransport, oauth_manager: Any = None) -> None:
        self.settings = settings
        self.transport = transport
        self.oauth_manager = oauth_manager

    def _access_token(self) -> str:
        if self.oauth_manager is not None:
            tok = self.oauth_manager.get_access_token()
            if tok:
                return tok
        return self.settings.google_oauth_access_token

    def capability(self) -> ConnectorCapability:
        live = bool(self._access_token() or (self.oauth_manager and self.oauth_manager.has_credentials()))
        return ConnectorCapability(
            module_id=self.MODULE_ID,
            title="Gmail Bridge",
            google_services=("Gmail API v1",),
            read_actions=("list_licensing_threads",),
            write_actions=("send_licensing_notice",),
            status="CONFIGURED_LIVE" if live else "READY_METADATA_ONLY",
        )

    def execute(self, action: str, params: dict[str, Any]) -> tuple[PermissionTier, str, dict[str, Any]]:
        oauth_tok = self._access_token()
        if action == "list_licensing_threads":
            query = sanitize_text(str(params.get("query", "Anika OR Garcia Sounds OR IP-LIQUIDATOR")), "query", 200)
            if oauth_tok:
                q_enc = urlparse_qs.quote(query)
                res = self.transport.request_json(
                    "GET",
                    f"https://gmail.googleapis.com/gmail/v1/users/me/threads?q={q_enc}&maxResults=10",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return PermissionTier.READ, "gmail:read", {"mode": "LIVE_GMAIL_API", "threads": res.get("threads", [])}
            return (
                PermissionTier.READ,
                "gmail:read",
                {
                    "mode": "LOCAL_CORRESPONDENCE_INDEX",
                    "query": query,
                    "threads": [
                        {"id": "thr-lic-001", "subject": "Garcia Sounds Master Licensing & 432Hz Split Notice"},
                    ],
                },
            )
        if action == "send_licensing_notice":
            recipient = sanitize_text(str(params.get("recipient_email", "")), "recipient_email", 180)
            if "@" not in recipient or "\n" in recipient or "\r" in recipient:
                raise InputValidationError("Invalid recipient_email address.")
            subject = sanitize_text(str(params.get("subject", "")), "subject", 200)
            if "\n" in subject or "\r" in subject:
                raise InputValidationError("Subject cannot contain newlines (header injection guard).")
            body_text = sanitize_text(
                str(params.get("body", "ANIKA Google Bridge licensing and royalty correspondence notice.")),
                "body",
                1500,
            )
            notice_id = f"gmail-msg-{uuid.uuid4().hex[:10]}"
            if oauth_tok and params.get("live_api"):
                raw_rfc = f"To: {recipient}\r\nSubject: {subject}\r\nContent-Type: text/plain; charset=utf-8\r\n\r\n{body_text}"
                raw_b64 = base64.urlsafe_b64encode(raw_rfc.encode("utf-8")).rstrip(b"=").decode("ascii")
                res = self.transport.request_json(
                    "POST",
                    "https://gmail.googleapis.com/gmail/v1/users/me/messages/send",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    body={"raw": raw_b64},
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return (
                    PermissionTier.WRITE,
                    "gmail:write",
                    {
                        "mode": "LIVE_GMAIL_API_SENT",
                        "notice_id": notice_id,
                        "gmail_id": res.get("id", notice_id),
                        "recipient_email": recipient,
                        "subject": subject,
                    },
                )
            return (
                PermissionTier.WRITE,
                "gmail:write",
                {
                    "mode": "LIVE_GMAIL_QUEUED" if oauth_tok else "STAGED_OUTBOX_NOTICE",
                    "notice_id": notice_id,
                    "recipient_email": recipient,
                    "subject": subject,
                },
            )
        raise InputValidationError(f"Unsupported GmailBridge action: {action}")


class SheetsBridge:
    """Google Sheets connector: asset schedules, royalty reports & financial exports (append-only)."""

    MODULE_ID = "sheets"

    def __init__(self, settings: BridgeSettings, transport: GoogleHttpTransport, oauth_manager: Any = None) -> None:
        self.settings = settings
        self.transport = transport
        self.oauth_manager = oauth_manager

    def _access_token(self) -> str:
        if self.oauth_manager is not None:
            tok = self.oauth_manager.get_access_token()
            if tok:
                return tok
        return self.settings.google_oauth_access_token

    def capability(self) -> ConnectorCapability:
        live = bool(self._access_token() or (self.oauth_manager and self.oauth_manager.has_credentials()))
        return ConnectorCapability(
            module_id=self.MODULE_ID,
            title="Sheets Bridge",
            google_services=("Google Sheets API v4",),
            read_actions=("read_royalty_schedule",),
            write_actions=("append_royalty_row",),
            status="CONFIGURED_LIVE" if live else "READY_METADATA_ONLY",
        )

    def execute(self, action: str, params: dict[str, Any]) -> tuple[PermissionTier, str, dict[str, Any]]:
        oauth_tok = self._access_token()
        if action == "read_royalty_schedule":
            spreadsheet_id = validate_identifier(str(params.get("spreadsheet_id", "anika_master_royalties")), "spreadsheet_id")
            if oauth_tok and params.get("live_api"):
                res = self.transport.request_json(
                    "GET",
                    f"https://sheets.googleapis.com/v4/spreadsheets/{spreadsheet_id}/values/Royalties!A1:F25",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return PermissionTier.READ, "sheets:read", {"mode": "LIVE_SHEETS_API", "values": res.get("values", [])}
            return (
                PermissionTier.READ,
                "sheets:read",
                {
                    "mode": "LOCAL_SCHEDULE_EXPORT",
                    "spreadsheet_id": spreadsheet_id,
                    "columns": ["asset_id", "catalog", "gross_usd", "royalty_pct", "creator_net_usd", "rail"],
                    "rows_preview": [
                        ["revolution_432", "Garcia Sounds", "12500.00", "15.0%", "10625.00", "Base 8453"],
                    ],
                },
            )
        if action == "append_royalty_row":
            spreadsheet_id = validate_identifier(str(params.get("spreadsheet_id", "anika_master_royalties")), "spreadsheet_id")
            asset_id = validate_identifier(str(params.get("asset_id", "revolution_432")), "asset_id")
            amount_usd = float(params.get("amount_usd", 0.0))
            if amount_usd <= 0.0:
                raise InputValidationError("amount_usd must be positive for royalty export rows.")
            if oauth_tok and params.get("live_api"):
                res = self.transport.request_json(
                    "POST",
                    f"https://sheets.googleapis.com/v4/spreadsheets/{spreadsheet_id}/values/Royalties!A1:append?valueInputOption=USER_ENTERED",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    body={"values": [[asset_id, "Garcia Sounds", f"{round(amount_usd, 2):.2f}", "Base 8453"]]},
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return (
                    PermissionTier.WRITE,
                    "sheets:write",
                    {
                        "mode": "LIVE_SHEETS_API_APPENDED",
                        "spreadsheet_id": spreadsheet_id,
                        "asset_id": asset_id,
                        "amount_usd": round(amount_usd, 2),
                        "append_only": True,
                        "updates": res,
                    },
                )
            return (
                PermissionTier.WRITE,
                "sheets:write",
                {
                    "mode": "APPEND_ONLY_ROW_RECORDED",
                    "spreadsheet_id": spreadsheet_id,
                    "asset_id": asset_id,
                    "amount_usd": round(amount_usd, 2),
                    "append_only": True,
                },
            )
        raise InputValidationError(f"Unsupported SheetsBridge action: {action}")


class DocsBridge:
    """Google Docs connector: licensing agreements, valuation reports & documentation."""

    MODULE_ID = "docs"

    def __init__(self, settings: BridgeSettings, transport: GoogleHttpTransport, oauth_manager: Any = None) -> None:
        self.settings = settings
        self.transport = transport
        self.oauth_manager = oauth_manager

    def _access_token(self) -> str:
        if self.oauth_manager is not None:
            tok = self.oauth_manager.get_access_token()
            if tok:
                return tok
        return self.settings.google_oauth_access_token

    def capability(self) -> ConnectorCapability:
        live = bool(self._access_token() or (self.oauth_manager and self.oauth_manager.has_credentials()))
        return ConnectorCapability(
            module_id=self.MODULE_ID,
            title="Docs Bridge",
            google_services=("Google Docs API v1",),
            read_actions=("read_agreement_doc",),
            write_actions=("create_versioned_report",),
            status="CONFIGURED_LIVE" if live else "READY_METADATA_ONLY",
        )

    def execute(self, action: str, params: dict[str, Any]) -> tuple[PermissionTier, str, dict[str, Any]]:
        oauth_tok = self._access_token()
        if action == "read_agreement_doc":
            doc_id = validate_identifier(str(params.get("document_id", "gua_ip_master_charter")), "document_id")
            if oauth_tok and params.get("live_api"):
                res = self.transport.request_json(
                    "GET",
                    f"https://docs.googleapis.com/v1/documents/{doc_id}",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return PermissionTier.READ, "docs:read", {"mode": "LIVE_DOCS_API", "title": res.get("title", doc_id)}
            return (
                PermissionTier.READ,
                "docs:read",
                {
                    "mode": "LOCAL_DOC_INDEX",
                    "document_id": doc_id,
                    "title": "Anika Incorporated & Garcia Sounds Master IP Charter",
                    "owner": "Leonard Garcia (leonardg.base.eth)",
                },
            )
        if action == "create_versioned_report":
            title = sanitize_text(str(params.get("title", "")), "title", 180)
            revision_doc_id = f"doc-rev-{uuid.uuid4().hex[:10]}"
            if oauth_tok and params.get("live_api"):
                res = self.transport.request_json(
                    "POST",
                    "https://docs.googleapis.com/v1/documents",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    body={"title": title},
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return (
                    PermissionTier.WRITE,
                    "docs:write",
                    {
                        "mode": "LIVE_DOCS_API_CREATED",
                        "document_id": res.get("documentId", revision_doc_id),
                        "title": res.get("title", title),
                        "overwrote_executed_contract": False,
                    },
                )
            return (
                PermissionTier.WRITE,
                "docs:write",
                {
                    "mode": "VERSIONED_DOC_CREATED",
                    "document_id": revision_doc_id,
                    "title": title,
                    "overwrote_executed_contract": False,
                },
            )
        raise InputValidationError(f"Unsupported DocsBridge action: {action}")


class CalendarBridge:
    """Google Calendar connector: licensing deadlines & royalty settlement cadence."""

    MODULE_ID = "calendar"

    def __init__(self, settings: BridgeSettings, transport: GoogleHttpTransport, oauth_manager: Any = None) -> None:
        self.settings = settings
        self.transport = transport
        self.oauth_manager = oauth_manager

    def _access_token(self) -> str:
        if self.oauth_manager is not None:
            tok = self.oauth_manager.get_access_token()
            if tok:
                return tok
        return self.settings.google_oauth_access_token

    def capability(self) -> ConnectorCapability:
        live = bool(self._access_token() or (self.oauth_manager and self.oauth_manager.has_credentials()))
        return ConnectorCapability(
            module_id=self.MODULE_ID,
            title="Calendar Bridge",
            google_services=("Google Calendar API v3",),
            read_actions=("list_settlement_milestones",),
            write_actions=("schedule_royalty_review",),
            status="CONFIGURED_LIVE" if live else "READY_METADATA_ONLY",
        )

    def execute(self, action: str, params: dict[str, Any]) -> tuple[PermissionTier, str, dict[str, Any]]:
        oauth_tok = self._access_token()
        if action == "list_settlement_milestones":
            if oauth_tok and params.get("live_api"):
                res = self.transport.request_json(
                    "GET",
                    "https://www.googleapis.com/calendar/v3/calendars/primary/events?maxResults=10",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return PermissionTier.READ, "calendar:read", {"mode": "LIVE_CALENDAR_API", "items": res.get("items", [])}
            return (
                PermissionTier.READ,
                "calendar:read",
                {
                    "mode": "LOCAL_MILESTONE_SCHEDULE",
                    "items": [
                        {"id": "cal-q4-royalty", "summary": "Garcia Sounds & IP-LIQUIDATOR Quarterly Settlement Audit"},
                    ],
                },
            )
        if action == "schedule_royalty_review":
            summary = sanitize_text(str(params.get("summary", "")), "summary", 200)
            start_iso = sanitize_text(str(params.get("start_iso", "")), "start_iso", 64)
            if oauth_tok and params.get("live_api"):
                res = self.transport.request_json(
                    "POST",
                    "https://www.googleapis.com/calendar/v3/calendars/primary/events",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    body={
                        "summary": summary,
                        "start": {"dateTime": start_iso},
                        "end": {"dateTime": start_iso},
                    },
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return (
                    PermissionTier.WRITE,
                    "calendar:write",
                    {
                        "mode": "LIVE_CALENDAR_EVENT_CREATED",
                        "event_id": res.get("id", f"cal-evt-{uuid.uuid4().hex[:8]}"),
                        "summary": summary,
                        "start_iso": start_iso,
                    },
                )
            return (
                PermissionTier.WRITE,
                "calendar:write",
                {
                    "mode": "CALENDAR_EVENT_STAGED",
                    "event_id": f"cal-evt-{uuid.uuid4().hex[:8]}",
                    "summary": summary,
                    "start_iso": start_iso,
                },
            )
        raise InputValidationError(f"Unsupported CalendarBridge action: {action}")


class CloudStorageBridge:
    """Google Cloud Storage connector: immutable asset/audio backup verification without overwriting."""

    MODULE_ID = "gcs"

    def __init__(self, settings: BridgeSettings, transport: GoogleHttpTransport, oauth_manager: Any = None) -> None:
        self.settings = settings
        self.transport = transport
        self.oauth_manager = oauth_manager

    def _access_token(self) -> str:
        if self.oauth_manager is not None:
            tok = self.oauth_manager.get_access_token()
            if tok:
                return tok
        return self.settings.google_oauth_access_token

    def capability(self) -> ConnectorCapability:
        live = bool(self._access_token() or (self.oauth_manager and self.oauth_manager.has_credentials()))
        return ConnectorCapability(
            module_id=self.MODULE_ID,
            title="Cloud Storage Bridge",
            google_services=("Cloud Storage JSON API v1",),
            read_actions=("list_objects", "get_object_metadata"),
            write_actions=("stage_object_upload",),
            status="CONFIGURED_LIVE" if live else "READY_METADATA_ONLY",
        )

    def execute(self, action: str, params: dict[str, Any]) -> tuple[PermissionTier, str, dict[str, Any]]:
        bucket = validate_identifier(self.settings.gcs_bucket_name, "gcs_bucket_name")
        oauth_tok = self._access_token()
        if action == "list_objects":
            prefix = sanitize_text(str(params.get("prefix", "ANIKA")), "prefix", 120)
            if oauth_tok and params.get("live_api"):
                p_enc = urlparse_qs.quote(prefix)
                res = self.transport.request_json(
                    "GET",
                    f"https://storage.googleapis.com/storage/v1/b/{bucket}/o?prefix={p_enc}&maxResults=20",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return (
                    PermissionTier.READ,
                    "gcs:read",
                    {"mode": "LIVE_GCS_API", "bucket": bucket, "items": res.get("items", [])},
                )
            return (
                PermissionTier.READ,
                "gcs:read",
                {
                    "mode": "LOCAL_GCS_OBJECT_INDEX",
                    "bucket": bucket,
                    "prefix": prefix,
                    "items": [
                        {"name": f"ANIKA_IMMUTABLE_BACKUP/gua-ip-3214-charter.json", "bucket": bucket},
                        {"name": f"ANIKA_IMMUTABLE_BACKUP/garcia-sounds-432hz-manifest.json", "bucket": bucket},
                    ],
                },
            )
        if action == "get_object_metadata":
            object_id = validate_identifier(str(params.get("object_id", "gua-ip-3214-charter.json")), "object_id")
            if oauth_tok and params.get("live_api"):
                obj_enc = urlparse_qs.quote(object_id, safe="")
                res = self.transport.request_json(
                    "GET",
                    f"https://storage.googleapis.com/storage/v1/b/{bucket}/o/{obj_enc}",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return PermissionTier.READ, "gcs:read", {"mode": "LIVE_GCS_METADATA", "object": res}
            return (
                PermissionTier.READ,
                "gcs:read",
                {"mode": "LOCAL_GCS_METADATA", "bucket": bucket, "object_id": object_id, "immutable_retention": True},
            )
        if action == "stage_object_upload":
            asset_id = validate_identifier(str(params.get("asset_id", "ip_vault")), "asset_id")
            revision_id = f"gcs-rev-{uuid.uuid4().hex[:10]}"
            object_name = f"ANIKA_IMMUTABLE_BACKUP/{asset_id}_{revision_id}.json"
            if oauth_tok and params.get("live_api"):
                obj_enc = urlparse_qs.quote(object_name, safe="")
                res = self.transport.request_json(
                    "POST",
                    f"https://storage.googleapis.com/upload/storage/v1/b/{bucket}/o?uploadType=media&name={obj_enc}",
                    headers={"Authorization": f"Bearer {oauth_tok}"},
                    body={"asset_id": asset_id, "revision_id": revision_id, "append_only": True},
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return (
                    PermissionTier.WRITE,
                    "gcs:write",
                    {
                        "mode": "LIVE_GCS_UPLOAD",
                        "bucket": bucket,
                        "object_name": object_name,
                        "revision_id": revision_id,
                        "overwrote_original": False,
                        "gcs_object": res,
                    },
                )
            return (
                PermissionTier.WRITE,
                "gcs:write",
                {
                    "mode": "STAGED_APPEND_ONLY_OBJECT",
                    "bucket": bucket,
                    "object_name": object_name,
                    "revision_id": revision_id,
                    "overwrote_original": False,
                },
            )
        raise InputValidationError(f"Unsupported CloudStorageBridge action: {action}")


class GeminiBridge:
    """Backend Gemini AI connector (keys remain in Secret Manager, never on Android)."""

    MODULE_ID = "gemini"

    def __init__(self, settings: BridgeSettings, transport: GoogleHttpTransport) -> None:
        self.settings = settings
        self.transport = transport

    def capability(self) -> ConnectorCapability:
        live = bool(self.settings.gemini_api_key)
        return ConnectorCapability(
            module_id=self.MODULE_ID,
            title="Gemini Bridge",
            google_services=("Gemini API / Vertex AI",),
            read_actions=("classify_asset", "analyze_royalties"),
            write_actions=("synthesize_compliance_brief",),
            status="CONFIGURED_LIVE" if live else "READY_METADATA_ONLY",
        )

    def execute(self, action: str, params: dict[str, Any]) -> tuple[PermissionTier, str, dict[str, Any]]:
        if action in ("classify_asset", "analyze_royalties", "synthesize_compliance_brief"):
            prompt = sanitize_text(str(params.get("prompt", "")), "prompt", 2000)
            tier = PermissionTier.READ if action in ("classify_asset", "analyze_royalties") else PermissionTier.WRITE
            scope = "gemini:read" if tier == PermissionTier.READ else "gemini:analyze"
            if self.settings.gemini_api_key and params.get("live_api"):
                url = f"https://generativelanguage.googleapis.com/v1beta/models/{self.settings.gemini_model}:generateContent"
                res = self.transport.request_json(
                    "POST",
                    url,
                    headers={"x-goog-api-key": self.settings.gemini_api_key},
                    body={"contents": [{"role": "user", "parts": [{"text": prompt}]}]},
                    allowed_hosts=self.settings.allowed_webhook_hosts,
                )
                return tier, scope, {"mode": "LIVE_GEMINI_BACKEND", "model": self.settings.gemini_model, "response": res}
            classification = (
                "MEDIA_ROYALTY_IP" if ("hz" in prompt.lower() or "music" in prompt.lower() or "suno" in prompt.lower())
                else "BASE_L2_COLLATERAL_IP"
            )
            return (
                tier,
                scope,
                {
                    "mode": "DETERMINISTIC_CLASSIFIER_FALLBACK",
                    "model": self.settings.gemini_model,
                    "classification": classification,
                    "requires_human_approval_for_writes": True,
                    "prompt_digest_len": len(prompt),
                },
            )
        raise InputValidationError(f"Unsupported GeminiBridge action: {action}")


class FirebaseBridge:
    """Firebase / Cloud Firestore metadata synchronization connector (no overwriting immutable records)."""

    MODULE_ID = "firebase"

    def __init__(self, settings: BridgeSettings, firestore_adapter: Any = None) -> None:
        self.settings = settings
        self.firestore_adapter = firestore_adapter
        self._metadata_docs: dict[str, dict[str, Any]] = {}

    def capability(self) -> ConnectorCapability:
        live = bool(self.settings.firebase_project_id)
        return ConnectorCapability(
            module_id=self.MODULE_ID,
            title="Firebase Bridge",
            google_services=("Firebase Authentication", "Cloud Firestore"),
            read_actions=("read_sync_metadata",),
            write_actions=("upsert_sync_metadata",),
            status="CONFIGURED_LIVE" if live else "READY_METADATA_ONLY",
        )

    def execute(self, action: str, params: dict[str, Any]) -> tuple[PermissionTier, str, dict[str, Any]]:
        doc_key = validate_identifier(str(params.get("doc_id", "bridge_sync_status")), "doc_id")
        if action == "read_sync_metadata":
            return (
                PermissionTier.READ,
                "firebase:read",
                {
                    "database_id": self.settings.firestore_database_id,
                    "doc_id": doc_key,
                    "document": self._metadata_docs.get(doc_key),
                },
            )
        if action == "upsert_sync_metadata":
            payload = params.get("metadata")
            if not isinstance(payload, dict):
                raise InputValidationError("metadata must be a JSON object.")
            persisted_cloud = False
            actor_uid = str(params.get("actor_uid") or "").strip()
            if self.firestore_adapter is not None and actor_uid:
                persisted_cloud = self.firestore_adapter.write_sync_record(
                    user_id=actor_uid,
                    doc_id=doc_key,
                    source_platform=str(payload.get("source_platform", "ANIKA_ANDROID")),
                    sync_kind=str(payload.get("sync_kind", "BRIDGE_METADATA")),
                    summary=str(payload.get("summary", "Synchronized bridge metadata"))[:500],
                    payload_hash=str(payload.get("payload_hash", ""))[:64],
                    status="VERIFIED",
                )
            record = {
                "doc_id": doc_key,
                "database_id": self.settings.firestore_database_id,
                "metadata": payload,
                "updated_at_utc": _utc_now(),
                "persisted_to_firestore": persisted_cloud,
                "immutable_ledger_untouched": True,
            }
            self._metadata_docs[doc_key] = record
            return PermissionTier.WRITE, "firebase:sync_metadata", record
        raise InputValidationError(f"Unsupported FirebaseBridge action: {action}")


class EventBridge:
    """GCP Pub/Sub-compatible asynchronous event bus with dead-letter recovery."""

    MODULE_ID = "events"

    def __init__(
        self,
        settings: BridgeSettings,
        publisher_fn: Optional[Callable[[BridgeEventRecord], None]] = None,
    ) -> None:
        self.settings = settings
        self._publisher_fn = publisher_fn
        self._published: list[BridgeEventRecord] = []
        self._dead_letter: list[BridgeEventRecord] = []

    def capability(self) -> ConnectorCapability:
        return ConnectorCapability(
            module_id=self.MODULE_ID,
            title="Event Bridge",
            google_services=("Cloud Pub/Sub", "Cloud Logging"),
            read_actions=("list_events", "list_dead_letters"),
            write_actions=("publish_event", "recover_dead_letters"),
            status="CONFIGURED_LIVE" if self.settings.gcp_project_id else "READY_METADATA_ONLY",
        )

    def publish_event(
        self,
        source_platform: str,
        event_type: str,
        payload: dict[str, Any],
    ) -> BridgeEventRecord:
        event_id = f"evt-{uuid.uuid4().hex[:12]}"
        evt = BridgeEventRecord(
            event_id=event_id,
            topic=self.settings.pubsub_topic_events,
            source_platform=source_platform,
            event_type=event_type,
            payload=payload,
            published_at_utc=_utc_now(),
            status="BUFFERED_LOCAL",
        )
        try:
            if self._publisher_fn is not None:
                self._publisher_fn(evt)
                evt.status = "PUBLISHED_PUBSUB"
            self._published.append(evt)
        except Exception as exc:
            evt.status = "DEAD_LETTER"
            evt.last_error = str(exc)
            self._dead_letter.append(evt)
        return evt

    def recover_dead_letters(self) -> dict[str, Any]:
        recovered: list[str] = []
        still_failed: list[str] = []
        remaining: list[BridgeEventRecord] = []
        for evt in self._dead_letter:
            evt.attempt_count += 1
            try:
                if self._publisher_fn is not None:
                    self._publisher_fn(evt)
                evt.status = "RECOVERED"
                evt.last_error = ""
                self._published.append(evt)
                recovered.append(evt.event_id)
            except Exception as exc:
                evt.last_error = str(exc)
                remaining.append(evt)
                still_failed.append(evt.event_id)
        self._dead_letter = remaining
        return {"recovered_ids": recovered, "failed_ids": still_failed, "remaining_dead_letter": len(remaining)}

    def list_events(self, limit: int = 50) -> list[dict[str, Any]]:
        return [e.to_dict() for e in reversed(self._published[-max(1, min(limit, 200)) :])]

    def list_dead_letters(self) -> list[dict[str, Any]]:
        return [e.to_dict() for e in self._dead_letter]

    def execute(self, action: str, params: dict[str, Any]) -> tuple[PermissionTier, str, dict[str, Any]]:
        if action == "list_events":
            return PermissionTier.READ, "events:read", {"events": self.list_events()}
        if action == "list_dead_letters":
            return PermissionTier.READ, "events:read", {"dead_letters": self.list_dead_letters()}
        if action == "publish_event":
            src = sanitize_text(str(params.get("source_platform", "GOOGLE_BRIDGE")), "source_platform", 64)
            evt_type = sanitize_text(str(params.get("event_type", "SYNC_TICK")), "event_type", 80)
            payload = params.get("payload") if isinstance(params.get("payload"), dict) else {}
            record = self.publish_event(src, evt_type, payload)
            return PermissionTier.WRITE, "events:publish", record.to_dict()
        if action == "recover_dead_letters":
            return PermissionTier.WRITE, "events:recover", self.recover_dead_letters()
        raise InputValidationError(f"Unsupported EventBridge action: {action}")
