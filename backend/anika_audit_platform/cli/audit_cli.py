"""Standalone CLI for deficiency packets, reserve audits, write gates, and full pipeline checks."""

from __future__ import annotations

import argparse
import json
import sys
from decimal import Decimal
from pathlib import Path
from typing import Optional

ROOT_DIR = Path(__file__).resolve().parents[1]
if str(ROOT_DIR) not in sys.path:
    sys.path.insert(0, str(ROOT_DIR))

from app.chain import SettlementReceiptChain
from app.gates import (
    CharterAuditInput,
    DeficiencyPacketInput,
    evaluate_charter_and_reserves,
    evaluate_deficiency_packet,
    evaluate_write_gate,
)


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="audit_cli",
        description="Anika Constitutional Banking & Audit Platform CLI",
    )
    sub = parser.add_subparsers(dest="command", required=True)

    # reserve
    p_res = sub.add_parser("reserve", help="Evaluate charter constitutional compliance and 1:1 reserves")
    p_res.add_argument("--charter-id", required=True)
    p_res.add_argument("--deposits-usd", required=True, type=Decimal)
    p_res.add_argument("--reserves-usd", required=True, type=Decimal)
    p_res.add_argument("--operating-pnl-usd", default=Decimal("0.00"), type=Decimal)
    p_res.add_argument("--hidden-deferred-asset-usd", default=Decimal("0.00"), type=Decimal)
    p_res.add_argument("--custody-proof-uri", required=True)
    p_res.add_argument("--claims-private-coinage", action="store_true")

    # deficiency
    p_def = sub.add_parser("deficiency", help="Emit non-mock DEFICIENCY_NON_PRODUCTION or DEFICIENCY_REDACTION packet")
    p_def.add_argument("--packet-id", required=True)
    p_def.add_argument("--charter-id", required=True)
    p_def.add_argument(
        "--code",
        required=True,
        choices=["DEFICIENCY_NON_PRODUCTION", "DEFICIENCY_REDACTION"],
    )
    p_def.add_argument("--requested-record", action="append", required=True)
    p_def.add_argument("--missing-field", action="append", default=[])
    p_def.add_argument("--issued-to", default="")

    # gate
    p_gate = sub.add_parser("gate", help="Evaluate human-gated WriteApproval proposal")
    p_gate.add_argument("--proposal-id", required=True)
    p_gate.add_argument("--action-type", required=True)
    p_gate.add_argument("--contradicts-constitution", action="store_true")
    p_gate.add_argument("--approved-by-human", default=None)
    p_gate.add_argument("--approval-reason", default=None)

    # pipeline
    p_pipe = sub.add_parser("pipeline", help="Run reserve -> gate -> settlement receipt chain verification")
    p_pipe.add_argument("--charter-id", required=True)
    p_pipe.add_argument("--deposits-usd", required=True, type=Decimal)
    p_pipe.add_argument("--reserves-usd", required=True, type=Decimal)
    p_pipe.add_argument("--operating-pnl-usd", default=Decimal("0.00"), type=Decimal)
    p_pipe.add_argument("--hidden-deferred-asset-usd", default=Decimal("0.00"), type=Decimal)
    p_pipe.add_argument("--custody-proof-uri", required=True)
    p_pipe.add_argument("--claims-private-coinage", action="store_true")
    p_pipe.add_argument("--proposal-id", required=True)
    p_pipe.add_argument("--settlement-amount-usd", default=Decimal("0.00"), type=Decimal)
    p_pipe.add_argument("--approved-by-human", default=None)
    p_pipe.add_argument("--approval-reason", default=None)

    return parser


def run_cli(argv: Optional[list[str]] = None) -> tuple[int, dict]:
    parser = build_parser()
    args = parser.parse_args(argv)

    if args.command == "reserve":
        res = evaluate_charter_and_reserves(
            CharterAuditInput(
                charter_id=args.charter_id,
                claims_private_coinage_or_tender=args.claims_private_coinage,
                deposits_usd=args.deposits_usd,
                reserves_usd=args.reserves_usd,
                operating_pnl_usd=args.operating_pnl_usd,
                hidden_deferred_asset_usd=args.hidden_deferred_asset_usd,
                custody_proof_uri=args.custody_proof_uri,
            )
        )
        code = 0 if res["status"] == "SOLVENT_VERIFIED" else (3 if res["status"] == "VOID_ON_CONFLICT" else 2)
        return code, res

    if args.command == "deficiency":
        res = evaluate_deficiency_packet(
            DeficiencyPacketInput(
                packet_id=args.packet_id,
                charter_id=args.charter_id,
                deficiency_code=args.code,
                requested_records=tuple(args.requested_record),
                missing_or_redacted_fields=tuple(args.missing_field),
                issued_to=args.issued_to or args.charter_id,
            )
        )
        return 2, res

    if args.command == "gate":
        res = evaluate_write_gate(
            proposal_id=args.proposal_id,
            action_type=args.action_type,
            contradicts_constitution=args.contradicts_constitution,
            approved_by_human=args.approved_by_human,
            approval_reason=args.approval_reason,
        )
        code = 0 if res["allow_execute"] else (3 if res["status"] == "VOID_ON_CONFLICT" else 2)
        return code, res

    # pipeline
    reserve_res = evaluate_charter_and_reserves(
        CharterAuditInput(
            charter_id=args.charter_id,
            claims_private_coinage_or_tender=args.claims_private_coinage,
            deposits_usd=args.deposits_usd,
            reserves_usd=args.reserves_usd,
            operating_pnl_usd=args.operating_pnl_usd,
            hidden_deferred_asset_usd=args.hidden_deferred_asset_usd,
            custody_proof_uri=args.custody_proof_uri,
        )
    )
    contradicts = reserve_res["status"] == "VOID_ON_CONFLICT"
    gate_res = evaluate_write_gate(
        proposal_id=args.proposal_id,
        action_type="SETTLEMENT_WRITE",
        contradicts_constitution=contradicts,
        approved_by_human=args.approved_by_human,
        approval_reason=args.approval_reason,
    )

    chain = SettlementReceiptChain()
    appended_receipt = None
    if gate_res["status"] == "APPROVED_FOR_WRITE" and reserve_res["status"] == "SOLVENT_VERIFIED":
        sealed = chain.append_receipt(
            receipt_id=f"REC-{args.proposal_id}",
            charter_id=args.charter_id,
            amount_usd=args.settlement_amount_usd,
            gate_result=gate_res,
        )
        appended_receipt = {
            "receipt_id": sealed.receipt_id,
            "entry_hash": sealed.entry_hash,
            "prev_hash": sealed.prev_hash,
        }

    chain_verify = chain.verify_chain()
    out = {
        "reserve_audit": reserve_res,
        "write_gate": gate_res,
        "settlement_receipt": appended_receipt,
        "chain_verification": chain_verify,
    }
    if contradicts or not chain_verify["valid"]:
        code = 3
    elif appended_receipt is None:
        code = 2
    else:
        code = 0
    return code, out


def main(argv: Optional[list[str]] = None) -> int:
    code, result = run_cli(argv)
    print(json.dumps(result, indent=2, sort_keys=True))
    return code


if __name__ == "__main__":  # pragma: no cover
    sys.exit(main())
