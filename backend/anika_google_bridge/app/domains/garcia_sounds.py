"""Garcia Sounds integration adapter inside ANIKA Google Bridge.

Preserves music catalog, licensing metadata, and creator ownership/provenance records
(Leonard Garcia / leonardg.base.eth / @ANIKA_INC_).
"""

from __future__ import annotations

import hashlib
import uuid
from dataclasses import asdict, dataclass
from datetime import datetime, timezone
from typing import Any

from ..security.rbac import (
    InputValidationError,
    sanitize_text,
    validate_ethereum_address,
    validate_identifier,
)


def _utc_now() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.%fZ")


class OwnershipProvenanceViolationError(Exception):
    def __init__(self, message: str, status_code: int = 409) -> None:
        super().__init__(message)
        self.status_code = status_code


@dataclass(frozen=True)
class SoundMasterRecord:
    track_id: str
    title: str
    bpm: int
    frequency_hz: int
    platform: str
    creator_name: str
    creator_ens: str
    royalty_contract: str
    provenance_hash: str
    license_status: str

    def to_dict(self) -> dict[str, Any]:
        return asdict(self)


@dataclass(frozen=True)
class RoyaltyLedgerRecord:
    royalty_id: str
    track_id: str
    partner_name: str
    gross_paid_usd: float
    royalty_percent: float
    creator_net_usd: float
    settlement_wallet: str
    tx_reference: str
    recorded_at_utc: str

    def to_dict(self) -> dict[str, Any]:
        return asdict(self)


class GarciaSoundsAdapter:
    def __init__(self) -> None:
        self._catalog: dict[str, SoundMasterRecord] = {
            "revolution": SoundMasterRecord(
                track_id="revolution",
                title="Revolution",
                bpm=92,
                frequency_hz=432,
                platform="Spotify",
                creator_name="Leonard Garcia",
                creator_ens="leonardg.base.eth",
                royalty_contract="0x4754cc66d555a6055CeB9D04f7Bb6261518AE0B3",
                provenance_hash=hashlib.sha256(b"revolution|432Hz|92BPM|leonardg.base.eth").hexdigest(),
                license_status="CREATOR_OWNED_ACTIVE",
            ),
            "solstice_528": SoundMasterRecord(
                track_id="solstice_528",
                title="Solstice Resonance (432 / 528 Hz)",
                bpm=92,
                frequency_hz=528,
                platform="Suno @anikainc",
                creator_name="Leonard Garcia",
                creator_ens="leonardg.base.eth",
                royalty_contract="0x4754cc66d555a6055CeB9D04f7Bb6261518AE0B3",
                provenance_hash=hashlib.sha256(b"solstice_528|528Hz|92BPM|leonardg.base.eth").hexdigest(),
                license_status="CREATOR_OWNED_ACTIVE",
            ),
            "unified_pulse": SoundMasterRecord(
                track_id="unified_pulse",
                title="Unified Architecture Dub",
                bpm=92,
                frequency_hz=432,
                platform="Suno @anikaai",
                creator_name="Leonard Garcia",
                creator_ens="leonardg.base.eth",
                royalty_contract="0x4754cc66d555a6055CeB9D04f7Bb6261518AE0B3",
                provenance_hash=hashlib.sha256(b"unified_pulse|432Hz|92BPM|leonardg.base.eth").hexdigest(),
                license_status="CREATOR_OWNED_ACTIVE",
            ),
        }
        self._royalties: list[RoyaltyLedgerRecord] = []
        self._provenance_events: list[dict[str, Any]] = []

    def catalog_summary(self) -> dict[str, Any]:
        return {
            "platform": "Garcia Sounds",
            "tracks": [t.to_dict() for t in self._catalog.values()],
            "royalty_records": [r.to_dict() for r in self._royalties],
            "provenance_events": list(self._provenance_events),
            "total_creator_net_usd": round(sum(r.creator_net_usd for r in self._royalties), 2),
            "provenance_lock_active": True,
        }

    def sync_royalty_disclosure(self, payload: dict[str, Any]) -> dict[str, Any]:
        """Appends a new royalty report row without overwriting existing provenance or disclosures."""
        track_id = validate_identifier(str(payload.get("track_id", "")), "track_id")
        if track_id not in self._catalog:
            raise InputValidationError(f"Unknown Garcia Sounds track_id '{track_id}'.")

        if payload.get("overwrite_provenance") is True or "provenance_hash" in payload or "creator_ens" in payload:
            raise OwnershipProvenanceViolationError(
                "Refusing ownership/provenance modification during routine royalty sync."
            )

        royalty_id = validate_identifier(
            str(payload.get("royalty_id") or f"GS-ROY-{uuid.uuid4().hex[:8].upper()}"),
            "royalty_id",
        )
        if any(r.royalty_id == royalty_id for r in self._royalties):
            raise OwnershipProvenanceViolationError(
                f"Refusing to overwrite existing royalty disclosure '{royalty_id}'."
            )

        partner_name = sanitize_text(str(payload.get("partner_name", "Google LLC")), "partner_name", 120)
        gross_paid_usd = float(payload.get("gross_paid_usd", 0.0))
        royalty_percent = float(payload.get("royalty_percent", 12.5))
        if gross_paid_usd <= 0.0 or not (0.0 <= royalty_percent <= 100.0):
            raise InputValidationError("gross_paid_usd must be > 0 and royalty_percent must be 0..100.")

        settlement_wallet = validate_ethereum_address(
            str(payload.get("settlement_wallet", "0x2E85106E70B556bc88dd36131A2650b1bd81dF16")),
            "settlement_wallet",
        )
        tx_reference = sanitize_text(str(payload.get("tx_reference", "sheets-royalty-export")), "tx_reference", 160)
        creator_net = round(gross_paid_usd * (1.0 - royalty_percent / 100.0), 2)

        record = RoyaltyLedgerRecord(
            royalty_id=royalty_id,
            track_id=track_id,
            partner_name=partner_name,
            gross_paid_usd=round(gross_paid_usd, 2),
            royalty_percent=round(royalty_percent, 2),
            creator_net_usd=creator_net,
            settlement_wallet=settlement_wallet,
            tx_reference=tx_reference,
            recorded_at_utc=_utc_now(),
        )
        self._royalties.append(record)
        return record.to_dict()

    def execute_authorized_license_or_transfer(self, payload: dict[str, Any]) -> dict[str, Any]:
        """Records an explicitly authorized licensing grant while preserving original creator provenance."""
        track_id = validate_identifier(str(payload.get("track_id", "")), "track_id")
        if track_id not in self._catalog:
            raise InputValidationError(f"Unknown Garcia Sounds track_id '{track_id}'.")

        licensee = sanitize_text(str(payload.get("licensee", "")), "licensee", 140)
        license_scope = sanitize_text(str(payload.get("license_scope", "")), "license_scope", 240)
        track = self._catalog[track_id]
        grant_id = f"GS-LIC-{uuid.uuid4().hex[:8].upper()}"

        # Original creator_ens and provenance_hash are NEVER overwritten; provenance event appends chronologically.
        event = {
            "grant_id": grant_id,
            "track_id": track_id,
            "preserved_creator_ens": track.creator_ens,
            "preserved_provenance_hash": track.provenance_hash,
            "licensee": licensee,
            "license_scope": license_scope,
            "recorded_at_utc": _utc_now(),
        }
        self._provenance_events.append(event)
        return event
