"""Deterministic constitutional, reserve, deficiency, and human-gated write evaluators."""

from __future__ import annotations

from dataclasses import dataclass
from decimal import Decimal
from typing import Any, Optional

from app.chain import canonical_sha256

ALLOWED_DEFICIENCY_CODES = frozenset({
    "DEFICIENCY_NON_PRODUCTION",
    "DEFICIENCY_REDACTION",
})


@dataclass(frozen=True)
class CharterAuditInput:
    charter_id: str
    claims_private_coinage_or_tender: bool
    deposits_usd: Decimal
    reserves_usd: Decimal
    operating_pnl_usd: Decimal
    hidden_deferred_asset_usd: Decimal
    custody_proof_uri: str


@dataclass(frozen=True)
class DeficiencyPacketInput:
    packet_id: str
    charter_id: str
    deficiency_code: str
    requested_records: tuple[str, ...]
    missing_or_redacted_fields: tuple[str, ...]
    issued_to: str
    statutory_demand: str = (
        "Produce unredacted primary books, reserve custody attestations, and "
        "GAAP schedules without synthetic or estimated substitutions."
    )


def evaluate_charter_and_reserves(inp: CharterAuditInput) -> dict[str, Any]:
    flags: list[str] = []

    if inp.claims_private_coinage_or_tender:
        flags.append("VOID_ON_CONFLICT")
    if inp.hidden_deferred_asset_usd > Decimal("0"):
        flags.append("DEFICIENCY_NON_GAAP_DEFERRAL")
    if inp.reserves_usd < inp.deposits_usd:
        flags.append("DEFICIENCY_INSOLVENT")

    ratio = (
        Decimal("1.000000")
        if inp.deposits_usd == 0
        else (inp.reserves_usd / inp.deposits_usd)
    )

    status = "VOID_ON_CONFLICT" if "VOID_ON_CONFLICT" in flags else (
        flags[0] if flags else "SOLVENT_VERIFIED"
    )

    body: dict[str, Any] = {
        "charter_id": inp.charter_id,
        "constitutional_basis": "U.S. Constitution Art. I, Sec. 8 & Sec. 10",
        "status": status,
        "flags": flags,
        "gaap_compliant": inp.hidden_deferred_asset_usd == Decimal("0"),
        "solvency_ratio": f"{ratio:.6f}",
        "operating_pnl_usd": f"{inp.operating_pnl_usd:.2f}",
        "custody_proof_uri": inp.custody_proof_uri,
        "mock_data_substituted": False,
    }
    body["payload_sha256"] = canonical_sha256(body)
    return body


def evaluate_deficiency_packet(inp: DeficiencyPacketInput) -> dict[str, Any]:
    if inp.deficiency_code not in ALLOWED_DEFICIENCY_CODES:
        raise ValueError(
            f"Unsupported deficiency_code '{inp.deficiency_code}'. "
            f"Allowed: {sorted(ALLOWED_DEFICIENCY_CODES)}"
        )
    if not inp.charter_id.strip():
        raise ValueError("charter_id must be non-empty")
    if not inp.requested_records:
        raise ValueError("requested_records must list at least one record")

    body: dict[str, Any] = {
        "packet_id": inp.packet_id,
        "charter_id": inp.charter_id,
        "status": inp.deficiency_code,
        "deficiency_code": inp.deficiency_code,
        "requested_records": list(inp.requested_records),
        "missing_or_redacted_fields": list(inp.missing_or_redacted_fields),
        "issued_to": inp.issued_to,
        "statutory_demand": inp.statutory_demand,
        "synthetic_backfill_allowed": False,
        "mock_data_substituted": False,
    }
    body["payload_sha256"] = canonical_sha256(body)
    return body


def evaluate_write_gate(
    *,
    proposal_id: str,
    action_type: str,
    contradicts_constitution: bool,
    approved_by_human: Optional[str],
    approval_reason: Optional[str],
) -> dict[str, Any]:
    human = approved_by_human.strip() if isinstance(approved_by_human, str) else None
    reason = approval_reason.strip() if isinstance(approval_reason, str) else None

    if contradicts_constitution:
        decision = "VOID_ON_CONFLICT"
        allow_execute = False
    elif action_type == "READ_REPORT":
        decision = "APPROVED_READ_ONLY"
        allow_execute = True
    elif not human or not reason:
        decision = "HOLD_FOR_HUMAN_APPROVAL"
        allow_execute = False
    else:
        decision = "APPROVED_FOR_WRITE"
        allow_execute = True

    out: dict[str, Any] = {
        "proposal_id": proposal_id,
        "action_type": action_type,
        "status": decision,
        "allow_execute": allow_execute,
        "approved_by_human": human if allow_execute and decision == "APPROVED_FOR_WRITE" else None,
        "approval_reason": reason if allow_execute and decision == "APPROVED_FOR_WRITE" else None,
    }
    out["gate_sha256"] = canonical_sha256(out)
    return out
