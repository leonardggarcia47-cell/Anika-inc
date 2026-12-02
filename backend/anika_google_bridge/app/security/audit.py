"""Immutable hash-chained audit trail & Cloud Logging structured telemetry."""

from __future__ import annotations

import hashlib
import json
import logging
from dataclasses import asdict, dataclass
from datetime import datetime, timezone
from threading import Lock
from typing import Any, Optional

logger = logging.getLogger("anika.bridge.audit")


def _canonical_sha256(data: Any) -> str:
    raw = json.dumps(data, sort_keys=True, default=str, separators=(",", ":")).encode("utf-8")
    return hashlib.sha256(raw).hexdigest()


@dataclass(frozen=True)
class AuditEntry:
    seq: int
    timestamp_utc: str
    actor_uid: str
    actor_email: str
    actor_role: str
    module: str
    action: str
    permission_tier: str
    resource_id: str
    outcome: str  # "ALLOWED", "DENIED", "CONFLICT_IMMUTABLE", "ERROR"
    detail: str
    payload_sha256: str
    prev_hash: str
    entry_hash: str

    def to_dict(self) -> dict[str, Any]:
        return asdict(self)


class ImmutableAuditLog:
    """Append-only tamper-evident audit ledger with Cloud Logging & optional Firestore sink."""

    GENESIS_HASH = "0" * 64

    def __init__(self, firestore_sink=None) -> None:
        self._lock = Lock()
        self._entries: list[AuditEntry] = []
        self._firestore_sink = firestore_sink

    def record(
        self,
        actor_uid: str,
        actor_email: str,
        actor_role: str,
        module: str,
        action: str,
        permission_tier: str,
        resource_id: str,
        outcome: str,
        detail: str,
        payload: Any = None,
    ) -> AuditEntry:
        with self._lock:
            seq = len(self._entries) + 1
            prev_hash = self._entries[-1].entry_hash if self._entries else self.GENESIS_HASH
            ts = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.%fZ")
            payload_hash = _canonical_sha256(payload if payload is not None else {})
            canonical_material = (
                f"{prev_hash}|{seq}|{ts}|{actor_uid}|{actor_role}|{module}|{action}|"
                f"{permission_tier}|{resource_id}|{outcome}|{payload_hash}"
            )
            entry_hash = hashlib.sha256(canonical_material.encode("utf-8")).hexdigest()
            entry = AuditEntry(
                seq=seq,
                timestamp_utc=ts,
                actor_uid=actor_uid,
                actor_email=actor_email,
                actor_role=actor_role,
                module=module,
                action=action,
                permission_tier=permission_tier,
                resource_id=resource_id,
                outcome=outcome,
                detail=detail[:500],
                payload_sha256=payload_hash,
                prev_hash=prev_hash,
                entry_hash=entry_hash,
            )
            self._entries.append(entry)

        # Structured Cloud Logging output (never prints secrets)
        logger.info(
            json.dumps(
                {
                    "severity": "WARNING" if outcome != "ALLOWED" else "INFO",
                    "log_type": "ANIKA_BRIDGE_AUDIT",
                    "seq": entry.seq,
                    "module": module,
                    "action": action,
                    "tier": permission_tier,
                    "outcome": outcome,
                    "actor_uid": actor_uid,
                    "resource_id": resource_id,
                    "entry_hash": entry.entry_hash,
                }
            )
        )
        if self._firestore_sink is not None:
            try:
                self._firestore_sink.write_audit_entry(entry.to_dict())
            except Exception as exc:  # pragma: no cover
                logger.warning("Firestore audit sink failed cleanly: %s", exc)
        return entry

    def list_entries(self, limit: int = 100) -> list[dict[str, Any]]:
        with self._lock:
            sliced = self._entries[-max(1, min(limit, 500)) :]
            return [e.to_dict() for e in reversed(sliced)]

    def count(self) -> int:
        with self._lock:
            return len(self._entries)

    def verify_chain(self) -> dict[str, Any]:
        """Recomputes every SHA-256 link from genesis to head; returns tamper check result."""
        with self._lock:
            expected_prev = self.GENESIS_HASH
            for entry in self._entries:
                if entry.prev_hash != expected_prev:
                    return {
                        "valid": False,
                        "checked_count": entry.seq,
                        "error": f"Broken prev_hash link at seq={entry.seq}",
                    }
                canonical_material = (
                    f"{entry.prev_hash}|{entry.seq}|{entry.timestamp_utc}|{entry.actor_uid}|"
                    f"{entry.actor_role}|{entry.module}|{entry.action}|{entry.permission_tier}|"
                    f"{entry.resource_id}|{entry.outcome}|{entry.payload_sha256}"
                )
                recomputed = hashlib.sha256(canonical_material.encode("utf-8")).hexdigest()
                if recomputed != entry.entry_hash:
                    return {
                        "valid": False,
                        "checked_count": entry.seq,
                        "error": f"Hash mismatch at seq={entry.seq}",
                    }
                expected_prev = entry.entry_hash
            return {
                "valid": True,
                "checked_count": len(self._entries),
                "head_hash": expected_prev,
            }
