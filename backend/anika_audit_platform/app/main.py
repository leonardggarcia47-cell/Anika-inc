"""FastAPI service (read-only by default, human-gated writes) with stdlib HTTP fallback."""

from __future__ import annotations

import json
import os
from dataclasses import asdict
from decimal import Decimal, InvalidOperation
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from typing import Any, Optional

from app.chain import SettlementReceiptChain
from app.gates import (
    CharterAuditInput,
    DeficiencyPacketInput,
    evaluate_charter_and_reserves,
    evaluate_deficiency_packet,
    evaluate_write_gate,
)


class AuditPlatformService:
    """Core constitutional audit & human-gated settlement platform coordinator."""

    def __init__(self, database_url: Optional[str] = None) -> None:
        self.database_url = database_url if database_url is not None else os.environ.get("DATABASE_URL")
        self.chain = SettlementReceiptChain()
        self.hold_queue: dict[str, dict[str, Any]] = {}
        self.deficiency_packets: list[dict[str, Any]] = []
        self.reserve_audits: list[dict[str, Any]] = []

    def health(self) -> tuple[int, dict[str, Any]]:
        chain_state = self.chain.verify_chain()
        return 200, {
            "status": "ok",
            "default_mode": "read_only_human_gated",
            "chain_valid": chain_state["valid"],
            "receipt_count": chain_state["checked_count"],
            "hold_queue_count": len(self.hold_queue),
        }

    def audit_charter_reserves(self, payload: dict[str, Any]) -> tuple[int, dict[str, Any]]:
        try:
            charter_id = str(payload["charter_id"]).strip()
            if not charter_id:
                raise ValueError("charter_id is required")
            deposits = Decimal(str(payload["deposits_usd"]))
            reserves = Decimal(str(payload["reserves_usd"]))
            pnl = Decimal(str(payload["operating_pnl_usd"]))
            deferred = Decimal(str(payload.get("hidden_deferred_asset_usd", "0.00")))
            if deposits < 0 or reserves < 0 or deferred < 0:
                raise ValueError("deposits_usd, reserves_usd, and hidden_deferred_asset_usd must be >= 0")
            custody_uri = str(payload["custody_proof_uri"]).strip()
            if not custody_uri:
                raise ValueError("custody_proof_uri is required")
            claims_private = bool(payload.get("claims_private_coinage_or_tender", False))
        except (KeyError, ValueError, InvalidOperation) as exc:
            return 422, {"error": str(exc)}

        result = evaluate_charter_and_reserves(
            CharterAuditInput(
                charter_id=charter_id,
                claims_private_coinage_or_tender=claims_private,
                deposits_usd=deposits,
                reserves_usd=reserves,
                operating_pnl_usd=pnl,
                hidden_deferred_asset_usd=deferred,
                custody_proof_uri=custody_uri,
            )
        )
        self.reserve_audits.append(result)
        return 200, result

    def emit_deficiency_packet(self, payload: dict[str, Any]) -> tuple[int, dict[str, Any]]:
        try:
            packet_id = str(payload["packet_id"]).strip()
            if not packet_id:
                raise ValueError("packet_id is required")
            charter_id = str(payload["charter_id"]).strip()
            code = str(payload["deficiency_code"]).strip()
            requested_raw = payload["requested_records"]
            if not isinstance(requested_raw, list) or not requested_raw:
                raise ValueError("requested_records must be a non-empty list")
            missing_raw = payload.get("missing_or_redacted_fields", [])
            if not isinstance(missing_raw, list):
                raise ValueError("missing_or_redacted_fields must be a list")
            issued_to = str(payload.get("issued_to", charter_id)).strip() or charter_id
            statutory_demand = str(
                payload.get(
                    "statutory_demand",
                    "Produce unredacted primary books, reserve custody attestations, and "
                    "GAAP schedules without synthetic or estimated substitutions.",
                )
            ).strip()

            packet = evaluate_deficiency_packet(
                DeficiencyPacketInput(
                    packet_id=packet_id,
                    charter_id=charter_id,
                    deficiency_code=code,
                    requested_records=tuple(str(r) for r in requested_raw),
                    missing_or_redacted_fields=tuple(str(m) for m in missing_raw),
                    issued_to=issued_to,
                    statutory_demand=statutory_demand,
                )
            )
        except (KeyError, ValueError) as exc:
            return 422, {"error": str(exc)}

        self.deficiency_packets.append(packet)
        return 200, packet

    def propose_settlement(self, payload: dict[str, Any]) -> tuple[int, dict[str, Any]]:
        try:
            proposal_id = str(payload["proposal_id"]).strip()
            action_type = str(payload["action_type"]).strip()
            if not proposal_id or not action_type:
                raise ValueError("proposal_id and action_type are required")
        except (KeyError, ValueError) as exc:
            return 422, {"error": str(exc)}

        gate = evaluate_write_gate(
            proposal_id=proposal_id,
            action_type=action_type,
            contradicts_constitution=bool(payload.get("contradicts_constitution", False)),
            approved_by_human=payload.get("approved_by_human"),
            approval_reason=payload.get("approval_reason"),
        )

        if gate["status"] == "VOID_ON_CONFLICT":
            return 409, {"detail": gate}

        if gate["status"] == "HOLD_FOR_HUMAN_APPROVAL":
            self.hold_queue[proposal_id] = gate
            return 202, gate

        if gate["status"] == "APPROVED_FOR_WRITE":
            self.hold_queue.pop(proposal_id, None)
            if payload.get("record_receipt"):
                try:
                    amount = Decimal(str(payload.get("amount_usd", "0.00")))
                    if amount < 0:
                        raise ValueError("amount_usd must be >= 0")
                    receipt_id = str(payload.get("receipt_id") or f"REC-{proposal_id}")
                    charter_id = str(payload.get("charter_id") or "CHARTER-UNSPECIFIED")
                except (ValueError, InvalidOperation) as exc:
                    return 422, {"error": str(exc)}
                receipt = self.chain.append_receipt(
                    receipt_id=receipt_id,
                    charter_id=charter_id,
                    amount_usd=amount,
                    gate_result=gate,
                )
                return 200, {**gate, "receipt": asdict(receipt)}

        return 200, gate

    def verify_chain(self) -> tuple[int, dict[str, Any]]:
        verification = self.chain.verify_chain()
        code = 200 if verification["valid"] else 409
        return code, verification

    def handle_request(
        self,
        method: str,
        path: str,
        body: Optional[dict[str, Any]] = None,
    ) -> tuple[int, dict[str, Any]]:
        clean_path = path.split("?", 1)[0].rstrip("/") or "/"
        payload = body or {}

        if method == "GET" and clean_path == "/health":
            return self.health()
        if method == "GET" and clean_path == "/v1/chain/verify":
            return self.verify_chain()
        if method == "POST" and clean_path == "/v1/audits/charter-reserves":
            return self.audit_charter_reserves(payload)
        if method == "POST" and clean_path == "/v1/audits/deficiency-packet":
            return self.emit_deficiency_packet(payload)
        if method == "POST" and clean_path == "/v1/settlements/propose":
            return self.propose_settlement(payload)
        return 404, {"error": f"Route {method} {clean_path} not found"}


_service_singleton: Optional[AuditPlatformService] = None


def get_audit_service() -> AuditPlatformService:
    global _service_singleton
    if _service_singleton is None:
        _service_singleton = AuditPlatformService()
    return _service_singleton


def create_fastapi_app(service: Optional[AuditPlatformService] = None):
    """Build FastAPI app when FastAPI & Pydantic are installed."""
    from fastapi import FastAPI, HTTPException
    from fastapi.responses import JSONResponse
    from pydantic import BaseModel, Field

    svc = service or get_audit_service()
    api = FastAPI(title="Anika Constitutional Audit Platform", version="1.0.0")

    class CharterReserveRequest(BaseModel):
        charter_id: str
        claims_private_coinage_or_tender: bool = False
        deposits_usd: Decimal = Field(ge=0)
        reserves_usd: Decimal = Field(ge=0)
        operating_pnl_usd: Decimal
        hidden_deferred_asset_usd: Decimal = Field(default=Decimal("0.00"), ge=0)
        custody_proof_uri: str

    class DeficiencyPacketRequest(BaseModel):
        packet_id: str
        charter_id: str
        deficiency_code: str
        requested_records: list[str]
        missing_or_redacted_fields: list[str] = Field(default_factory=list)
        issued_to: Optional[str] = None
        statutory_demand: Optional[str] = None

    class SettlementProposalRequest(BaseModel):
        proposal_id: str
        action_type: str
        contradicts_constitution: bool = False
        approved_by_human: Optional[str] = None
        approval_reason: Optional[str] = None
        record_receipt: bool = False
        receipt_id: Optional[str] = None
        charter_id: Optional[str] = None
        amount_usd: Decimal = Field(default=Decimal("0.00"), ge=0)

    @api.get("/health")
    def health() -> dict[str, Any]:
        _, data = svc.health()
        return data

    @api.get("/v1/chain/verify")
    def chain_verify():
        code, data = svc.verify_chain()
        return JSONResponse(status_code=code, content=data)

    @api.post("/v1/audits/charter-reserves")
    def audit_charter_reserves(req: CharterReserveRequest):
        code, data = svc.audit_charter_reserves(req.model_dump())
        if code >= 400:
            raise HTTPException(status_code=code, detail=data)
        return data

    @api.post("/v1/audits/deficiency-packet")
    def deficiency_packet(req: DeficiencyPacketRequest):
        payload = req.model_dump(exclude_none=True)
        code, data = svc.emit_deficiency_packet(payload)
        if code >= 400:
            raise HTTPException(status_code=code, detail=data)
        return data

    @api.post("/v1/settlements/propose")
    def propose_settlement(req: SettlementProposalRequest):
        code, data = svc.propose_settlement(req.model_dump())
        if code == 409:
            raise HTTPException(status_code=409, detail=data["detail"])
        if code == 202:
            return JSONResponse(status_code=202, content=data)
        if code >= 400:
            raise HTTPException(status_code=code, detail=data)
        return data

    return api


try:  # pragma: no cover
    app = create_fastapi_app()
except ImportError:
    app = None


def run_stdlib_server(
    host: str = "0.0.0.0",
    port: int = 8000,
    service: Optional[AuditPlatformService] = None,
) -> ThreadingHTTPServer:
    svc = service or get_audit_service()

    class _Handler(BaseHTTPRequestHandler):
        def _send(self, code: int, payload: dict[str, Any]) -> None:
            raw = json.dumps(payload).encode("utf-8")
            self.send_response(code)
            self.send_header("Content-Type", "application/json; charset=utf-8")
            self.send_header("Content-Length", str(len(raw)))
            self.end_headers()
            self.wfile.write(raw)

        def do_GET(self) -> None:
            code, payload = svc.handle_request("GET", self.path)
            self._send(code, payload)

        def do_POST(self) -> None:
            length = int(self.headers.get("Content-Length", "0"))
            raw = self.rfile.read(length) if length > 0 else b"{}"
            try:
                body = json.loads(raw.decode("utf-8"))
            except Exception:
                self._send(400, {"error": "Malformed JSON payload."})
                return
            code, payload = svc.handle_request("POST", self.path, body=body)
            self._send(code, payload)

        def log_message(self, format: str, *args: Any) -> None:  # noqa: A003
            return

    return ThreadingHTTPServer((host, port), _Handler)


if __name__ == "__main__":  # pragma: no cover
    port = int(os.environ.get("PORT", "8000"))
    if app is not None:
        import uvicorn  # type: ignore

        uvicorn.run(app, host="0.0.0.0", port=port)
    else:
        server = run_stdlib_server(port=port)
        server.serve_forever()
