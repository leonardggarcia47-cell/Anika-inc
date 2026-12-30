"""Canonical SHA-256 hashing and genesis-to-head hash-chain verifier."""

from __future__ import annotations

import hashlib
import json
from dataclasses import dataclass, field
from datetime import datetime, timezone
from decimal import Decimal
from typing import Any, Optional

GENESIS_PREV_HASH = "0" * 64


def canonical_json(payload: dict[str, Any]) -> str:
    return json.dumps(payload, sort_keys=True, separators=(",", ":"), default=str)


def canonical_sha256(payload: dict[str, Any]) -> str:
    return hashlib.sha256(canonical_json(payload).encode("utf-8")).hexdigest()


def _utc_now_iso() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


@dataclass(frozen=True)
class HashChainReceipt:
    seq: int
    receipt_id: str
    proposal_id: str
    charter_id: str
    amount_usd: str
    approved_by_human: str
    approval_reason: str
    gate_sha256: str
    prev_hash: str
    entry_hash: str
    created_at_utc: str
    metadata: dict[str, Any] = field(default_factory=dict)

    def body_for_hash(self) -> dict[str, Any]:
        return {
            "seq": self.seq,
            "receipt_id": self.receipt_id,
            "proposal_id": self.proposal_id,
            "charter_id": self.charter_id,
            "amount_usd": self.amount_usd,
            "approved_by_human": self.approved_by_human,
            "approval_reason": self.approval_reason,
            "gate_sha256": self.gate_sha256,
            "prev_hash": self.prev_hash,
            "created_at_utc": self.created_at_utc,
            "metadata": self.metadata,
        }


class SettlementReceiptChain:
    """Append-only receipt chain requiring explicit human approval gate verification."""

    def __init__(self) -> None:
        self._entries: list[HashChainReceipt] = []

    @property
    def entries(self) -> list[HashChainReceipt]:
        return list(self._entries)

    def head_hash(self) -> str:
        return self._entries[-1].entry_hash if self._entries else GENESIS_PREV_HASH

    def append_receipt(
        self,
        *,
        receipt_id: str,
        charter_id: str,
        amount_usd: Decimal,
        gate_result: dict[str, Any],
        created_at_utc: Optional[str] = None,
        metadata: Optional[dict[str, Any]] = None,
    ) -> HashChainReceipt:
        if gate_result.get("status") != "APPROVED_FOR_WRITE" or not gate_result.get("allow_execute"):
            raise PermissionError(
                f"Write blocked by human gate ({gate_result.get('status', 'UNKNOWN')})"
            )
        approved_by = gate_result.get("approved_by_human")
        if not approved_by:
            raise PermissionError("approved_by_human is required before appending receipt")

        # Verify chain integrity before appending
        verification = self.verify_chain()
        if not verification["valid"]:
            raise RuntimeError(f"Chain integrity check failed: {verification['error']}")

        seq = len(self._entries) + 1
        prev_hash = self.head_hash()
        ts = created_at_utc or _utc_now_iso()
        meta = dict(metadata or {})
        amount_str = f"{Decimal(amount_usd):.2f}"
        approval_reason = str(gate_result.get("approval_reason") or "Verified human approval")

        draft = HashChainReceipt(
            seq=seq,
            receipt_id=receipt_id,
            proposal_id=str(gate_result["proposal_id"]),
            charter_id=charter_id,
            amount_usd=amount_str,
            approved_by_human=str(approved_by),
            approval_reason=approval_reason,
            gate_sha256=str(gate_result["gate_sha256"]),
            prev_hash=prev_hash,
            entry_hash="",
            created_at_utc=ts,
            metadata=meta,
        )
        computed_hash = canonical_sha256(draft.body_for_hash())
        sealed = HashChainReceipt(
            seq=draft.seq,
            receipt_id=draft.receipt_id,
            proposal_id=draft.proposal_id,
            charter_id=draft.charter_id,
            amount_usd=draft.amount_usd,
            approved_by_human=draft.approved_by_human,
            approval_reason=draft.approval_reason,
            gate_sha256=draft.gate_sha256,
            prev_hash=draft.prev_hash,
            entry_hash=computed_hash,
            created_at_utc=draft.created_at_utc,
            metadata=draft.metadata,
        )
        self._entries.append(sealed)
        return sealed

    def verify_chain(self, entries: Optional[list[HashChainReceipt]] = None) -> dict[str, Any]:
        target = self._entries if entries is None else entries
        expected_prev = GENESIS_PREV_HASH

        for idx, item in enumerate(target, start=1):
            if item.seq != idx:
                return {
                    "valid": False,
                    "checked_count": idx - 1,
                    "head_hash": expected_prev,
                    "error": f"Sequence mismatch at index {idx}: got seq={item.seq}",
                }
            if item.prev_hash != expected_prev:
                return {
                    "valid": False,
                    "checked_count": idx - 1,
                    "head_hash": expected_prev,
                    "error": f"Broken prev_hash link at seq={idx}",
                }
            recomputed = canonical_sha256(item.body_for_hash())
            if item.entry_hash != recomputed:
                return {
                    "valid": False,
                    "checked_count": idx - 1,
                    "head_hash": expected_prev,
                    "error": f"Tampered payload hash detected at seq={idx}",
                }
            expected_prev = item.entry_hash

        return {
            "valid": True,
            "checked_count": len(target),
            "head_hash": expected_prev,
            "error": None,
        }
