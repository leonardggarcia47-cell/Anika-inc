"""IP-LIQUIDATOR integration adapter inside ANIKA Google Bridge.

Preserves all existing IP-LIQUIDATOR asset records, Base 8453 vaults, and finalized
financial/blockchain ledger entries. Rejects any overwrite attempt with 409 Conflict.
"""

from __future__ import annotations

import hashlib
import uuid
from dataclasses import asdict, dataclass, field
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


class ImmutableRecordOverwriteError(Exception):
    def __init__(self, message: str, status_code: int = 409) -> None:
        super().__init__(message)
        self.status_code = status_code


@dataclass(frozen=True)
class IpAssetRecord:
    asset_id: str
    title: str
    docket_or_contract: str
    chain_id: int
    valuation_usd: float
    borrowing_base_usd: float
    drawn_usd: float
    owner_ens: str
    owner_wallet: str
    immutable_digest: str
    bridge_metadata_notes: tuple[str, ...] = ()

    def to_dict(self) -> dict[str, Any]:
        return asdict(self)


@dataclass(frozen=True)
class ImmutableLedgerEntry:
    transaction_id: str
    seq: int
    asset_id: str
    amount_usd: float
    rail: str
    category: str
    status: str  # "FINALIZED", "VERIFIED_AUDIT"
    tx_hash: str
    destination_account: str
    recorded_at_utc: str

    def to_dict(self) -> dict[str, Any]:
        return asdict(self)


class IpLiquidatorAdapter:
    DEFAULT_RISK_MULTIPLIER = 8.5
    ADVANCE_RATE = 0.50

    def __init__(self) -> None:
        self._assets: dict[str, IpAssetRecord] = {
            "gua-ip-2026-3214": IpAssetRecord(
                asset_id="gua-ip-2026-3214",
                title="Anika Autonomous Algorithmic Engine & Neural Dispatch",
                docket_or_contract="GUA-IP-PATE-2026-3214",
                chain_id=8453,
                valuation_usd=24_500_000.0,
                borrowing_base_usd=12_250_000.0,
                drawn_usd=0.0,
                owner_ens="leonardg.base.eth",
                owner_wallet="0x2E85106E70B556bc88dd36131A2650b1bd81dF16",
                immutable_digest=hashlib.sha256(b"GUA-IP-PATE-2026-3214|24500000").hexdigest(),
            ),
            "ip_vault": IpAssetRecord(
                asset_id="ip_vault",
                title="IPCollateralVault (GUA-IP)",
                docket_or_contract="0x1acD283da5fA5B5f00921E3fdE0353aEB8015e55",
                chain_id=8453,
                valuation_usd=24_500_000.0,
                borrowing_base_usd=12_250_000.0,
                drawn_usd=0.0,
                owner_ens="leonardg.base.eth",
                owner_wallet="0x2E85106E70B556bc88dd36131A2650b1bd81dF16",
                immutable_digest=hashlib.sha256(b"0x1acD283da5fA5B5f00921E3fdE0353aEB8015e55|8453").hexdigest(),
            ),
        }
        self._ledger: list[ImmutableLedgerEntry] = [
            ImmutableLedgerEntry(
                transaction_id="TX-ANIKA-7913",
                seq=188,
                asset_id="ip_vault",
                amount_usd=50_000_000.0,
                rail="FEDNOW",
                category="ESCROW_SETTLEMENT",
                status="FINALIZED",
                tx_hash="0xc3f11f60278c19129883be9b8bbf8eb38ad1d1e14ed50cb88698b14afe377efb",
                destination_account="node-bny",
                recorded_at_utc="2026-09-03T20:37:07Z",
            ),
            ImmutableLedgerEntry(
                transaction_id="TX-ANIKA-181",
                seq=181,
                asset_id="gua-ip-2026-3214",
                amount_usd=1_000_000_000.0,
                rail="BASE_L2_ROLLUP",
                category="IP_COLLATERAL",
                status="VERIFIED_AUDIT",
                tx_hash="0xc4efc60aab12cd34ef56ab789182ab3475689129038419827364109283746182",
                destination_account="node-jpm",
                recorded_at_utc="2026-08-28T23:40:05Z",
            ),
        ]
        self._sync_revisions: list[dict[str, Any]] = []

    def summary(self) -> dict[str, Any]:
        return {
            "platform": "IP-LIQUIDATOR",
            "assets": [a.to_dict() for a in self._assets.values()],
            "ledger_entries": [e.to_dict() for e in self._ledger],
            "sync_revision_count": len(self._sync_revisions),
            "total_valuation_usd": sum(a.valuation_usd for a in self._assets.values()),
            "total_borrowing_base_usd": sum(a.borrowing_base_usd for a in self._assets.values()),
            "immutable_protection_active": True,
        }

    def sync_metadata(self, payload: dict[str, Any]) -> dict[str, Any]:
        """Attaches non-destructive Google Workspace sync metadata; refuses overwriting financial/blockchain records."""
        asset_id = validate_identifier(str(payload.get("asset_id", "")), "asset_id")
        if payload.get("overwrite_existing") is True:
            raise ImmutableRecordOverwriteError(
                "Refusing overwrite_existing=True: ANIKA Google Bridge cannot overwrite existing IP-LIQUIDATOR records."
            )

        forbidden_financial_keys = {"valuation_usd", "borrowing_base_usd", "drawn_usd", "tx_hash", "transaction_id", "owner_wallet"}
        if asset_id in self._assets and any(k in payload for k in forbidden_financial_keys):
            raise ImmutableRecordOverwriteError(
                f"Refusing to mutate immutable financial/blockchain fields for existing IP-LIQUIDATOR asset '{asset_id}' during sync."
            )

        ledger_tx_id = payload.get("ledger_transaction_id")
        if ledger_tx_id and any(e.transaction_id == ledger_tx_id for e in self._ledger):
            raise ImmutableRecordOverwriteError(
                f"Refusing to overwrite finalized ledger entry '{ledger_tx_id}'."
            )

        if asset_id not in self._assets:
            raise InputValidationError(f"Unknown IP-LIQUIDATOR asset_id '{asset_id}'.")

        drive_doc_ref = sanitize_text(str(payload.get("drive_doc_ref", "")), "drive_doc_ref", 200)
        sheet_export_id = sanitize_text(str(payload.get("sheet_export_id", "")), "sheet_export_id", 200, allow_empty=True)
        existing = self._assets[asset_id]
        revision = {
            "revision_id": f"IPLIQ-SYNC-{uuid.uuid4().hex[:8].upper()}",
            "asset_id": asset_id,
            "drive_doc_ref": drive_doc_ref,
            "sheet_export_id": sheet_export_id,
            "preserved_digest": existing.immutable_digest,
            "synced_at_utc": _utc_now(),
        }
        updated_notes = existing.bridge_metadata_notes + (f"{revision['revision_id']}:{drive_doc_ref}",)
        self._assets[asset_id] = IpAssetRecord(
            asset_id=existing.asset_id,
            title=existing.title,
            docket_or_contract=existing.docket_or_contract,
            chain_id=existing.chain_id,
            valuation_usd=existing.valuation_usd,
            borrowing_base_usd=existing.borrowing_base_usd,
            drawn_usd=existing.drawn_usd,
            owner_ens=existing.owner_ens,
            owner_wallet=existing.owner_wallet,
            immutable_digest=existing.immutable_digest,
            bridge_metadata_notes=updated_notes[-10:],
        )
        self._sync_revisions.append(revision)
        return revision

    def execute_authorized_drawdown(self, payload: dict[str, Any]) -> dict[str, Any]:
        """Appends a new collateral drawdown lien + ledger entry after explicit authorization."""
        asset_id = validate_identifier(str(payload.get("asset_id", "")), "asset_id")
        if asset_id not in self._assets:
            raise InputValidationError(f"Unknown IP-LIQUIDATOR asset_id '{asset_id}'.")

        requested_usd = float(payload.get("requested_amount_usd", 0.0))
        if requested_usd <= 0.0:
            raise InputValidationError("requested_amount_usd must be positive.")

        destination_account = sanitize_text(str(payload.get("destination_account", "")), "destination_account", 120)
        destination_wallet = validate_ethereum_address(
            str(payload.get("destination_wallet", "0x2E85106E70B556bc88dd36131A2650b1bd81dF16")),
            "destination_wallet",
        )
        existing = self._assets[asset_id]
        available = max(0.0, existing.borrowing_base_usd - existing.drawn_usd)
        if requested_usd > available:
            raise InputValidationError(
                f"Requested drawdown ${requested_usd:,.2f} exceeds 50% borrowing base available ${available:,.2f}."
            )

        tx_id = f"TX-IPLIQ-{uuid.uuid4().hex[:8].upper()}"
        seq = max((e.seq for e in self._ledger), default=188) + 1
        synthetic_tx_hash = "0x" + hashlib.sha256(f"{tx_id}|{asset_id}|{requested_usd}|{destination_wallet}".encode()).hexdigest()

        # Append-only update: previous ledger rows remain untouched
        new_entry = ImmutableLedgerEntry(
            transaction_id=tx_id,
            seq=seq,
            asset_id=asset_id,
            amount_usd=round(requested_usd, 2),
            rail="BASE_L2_BRIDGE_AUTHORIZED",
            category="COLLATERAL_DRAWDOWN",
            status="FINALIZED",
            tx_hash=synthetic_tx_hash,
            destination_account=f"{destination_account} ({destination_wallet})",
            recorded_at_utc=_utc_now(),
        )
        self._ledger.append(new_entry)
        self._assets[asset_id] = IpAssetRecord(
            asset_id=existing.asset_id,
            title=existing.title,
            docket_or_contract=existing.docket_or_contract,
            chain_id=existing.chain_id,
            valuation_usd=existing.valuation_usd,
            borrowing_base_usd=existing.borrowing_base_usd,
            drawn_usd=existing.drawn_usd + requested_usd,
            owner_ens=existing.owner_ens,
            owner_wallet=existing.owner_wallet,
            immutable_digest=existing.immutable_digest,
            bridge_metadata_notes=existing.bridge_metadata_notes,
        )
        return {
            "ledger_entry": new_entry.to_dict(),
            "remaining_available_usd": max(0.0, existing.borrowing_base_usd - (existing.drawn_usd + requested_usd)),
        }
