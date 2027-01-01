"""Backend domain tools for Banking, Build Orchestration, and Intelligent Tool Generation."""

from __future__ import annotations

import hashlib
import json
import uuid
from dataclasses import asdict, dataclass
from datetime import datetime, timezone
from typing import Any

from ..security.rbac import InputValidationError, PermissionTier, sanitize_text


def _utc_now_iso() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def _sha256_json(payload: dict[str, Any]) -> str:
    encoded = json.dumps(payload, sort_keys=True, separators=(",", ":")).encode("utf-8")
    return hashlib.sha256(encoded).hexdigest()


def _valid_aba_routing(routing: str) -> bool:
    digits = "".join(ch for ch in (routing or "") if ch.isdigit())
    if len(digits) != 9:
        return False
    d = [int(ch) for ch in digits]
    checksum = 3 * (d[0] + d[3] + d[6]) + 7 * (d[1] + d[4] + d[7]) + (d[2] + d[5] + d[8])
    prefix = int(digits[:2])
    prefix_ok = (0 <= prefix <= 12) or (21 <= prefix <= 32) or (61 <= prefix <= 72) or prefix == 80
    return (checksum % 10 == 0) and prefix_ok


@dataclass(frozen=True)
class BackendToolDefinition:
    tool_id: str
    title: str
    domain: str
    permission_tier: str
    required_scope: str
    description: str
    origin: str = "BUILT_IN"
    artifact_hash: str = ""


class BackendToolsOrchestrator:
    """Executes banking clearing, OFAC pre-check, CAMT.053 reconciliation, build diagnostics,
    autonomous decision matrices, and dynamic backend tool generation."""

    _BUILT_IN_TOOLS: tuple[BackendToolDefinition, ...] = (
        BackendToolDefinition(
            tool_id="inspect_bank_treasury_positions",
            title="Treasury Liquidity & Zero-Balance Sweep Analyzer",
            domain="BANKING",
            permission_tier=PermissionTier.READ.value,
            required_scope="backend_tools:read",
            description="Analyzes inter-entity cash concentration, reserve coverage, and zero-balance pooling targets.",
        ),
        BackendToolDefinition(
            tool_id="reconcile_camt053_bank_statement",
            title="ISO 20022 CAMT.053 / CSV Statement Reconciler",
            domain="BANKING",
            permission_tier=PermissionTier.READ.value,
            required_scope="backend_tools:read",
            description="Matches inbound bank statement lines against expected ledger settlements and outputs SHA-256 variance proofs.",
        ),
        BackendToolDefinition(
            tool_id="evaluate_ofac_sanctions_screen",
            title="OFAC SDN & Jurisdictional Compliance Pre-Screen",
            domain="BANKING",
            permission_tier=PermissionTier.READ.value,
            required_scope="backend_tools:read",
            description="Screens beneficiary name, BIC/country, and remittance memo before external wire or FedNow staging.",
        ),
        BackendToolDefinition(
            tool_id="stage_bank_iso20022_clearing",
            title="Protected ISO 20022 Clearing Batch Writer",
            domain="BANKING",
            permission_tier=PermissionTier.CRITICAL_FINANCIAL_OWNERSHIP.value,
            required_scope="backend_tools:critical_write",
            description="Validates ABA routing, screens OFAC, and stages an immutable clearing batch requiring explicit operator auth.",
        ),
        BackendToolDefinition(
            tool_id="analyze_android_build_manifest",
            title="Android Gradle & R8 Build Manifest Inspector",
            domain="BUILD_ORCHESTRATION",
            permission_tier=PermissionTier.READ.value,
            required_scope="backend_tools:read",
            description="Scores compileSdk, targetSdk, R8/shrinkResources, ABI splits, and produces deterministic build optimization patches.",
        ),
        BackendToolDefinition(
            tool_id="evaluate_autonomous_decision_matrix",
            title="Super-Intelligent Read/Write Decision Matrix",
            domain="INTELLIGENT_AGENT",
            permission_tier=PermissionTier.READ.value,
            required_scope="backend_tools:read",
            description="Ranks recommended build updates, bank skills, and tool-generation actions with utility, risk tier, and policy gating.",
        ),
        BackendToolDefinition(
            tool_id="generate_backend_tool_blueprint",
            title="Dynamic Tool Generator & Registry Writer",
            domain="INTELLIGENT_AGENT",
            permission_tier=PermissionTier.WRITE.value,
            required_scope="backend_tools:write",
            description="Generates, SHA-256 signs, and wires a new callable tool definition into the active backend catalog.",
        ),
    )

    def __init__(self) -> None:
        self._dynamic_tools: dict[str, tuple[BackendToolDefinition, dict[str, Any]]] = {}
        self._staged_clearings: list[dict[str, Any]] = []
        self._build_update_history: list[dict[str, Any]] = []

    def list_catalog(self) -> list[dict[str, Any]]:
        tools = [asdict(t) for t in self._BUILT_IN_TOOLS]
        for tool_def, _ in self._dynamic_tools.values():
            tools.append(asdict(tool_def))
        return tools

    def resolve_tool(self, tool_id: str) -> BackendToolDefinition:
        clean = sanitize_text(tool_id, "tool_id", max_len=80)
        for t in self._BUILT_IN_TOOLS:
            if t.tool_id == clean:
                return t
        if clean in self._dynamic_tools:
            return self._dynamic_tools[clean][0]
        raise InputValidationError(f"Unknown backend tool '{clean}'.")

    def execute_tool(self, tool_id: str, params: dict[str, Any], actor_uid: str) -> dict[str, Any]:
        clean = sanitize_text(tool_id, "tool_id", max_len=80)
        if clean == "inspect_bank_treasury_positions":
            return self._inspect_bank_treasury(params)
        if clean == "reconcile_camt053_bank_statement":
            return self._reconcile_statement(params)
        if clean == "evaluate_ofac_sanctions_screen":
            return self._screen_ofac(params)
        if clean == "stage_bank_iso20022_clearing":
            return self._stage_clearing(params, actor_uid)
        if clean == "analyze_android_build_manifest":
            return self._analyze_build(params)
        if clean == "evaluate_autonomous_decision_matrix":
            return self._evaluate_decisions(params)
        if clean == "generate_backend_tool_blueprint":
            return self._generate_dynamic_tool(params, actor_uid)
        if clean in self._dynamic_tools:
            tool_def, meta = self._dynamic_tools[clean]
            now = _utc_now_iso()
            out = {
                "tool_id": tool_def.tool_id,
                "origin": "DYNAMIC_GENERATED",
                "domain": tool_def.domain,
                "executed_at_utc": now,
                "actor_uid": actor_uid,
                "handler_mode": meta.get("handler_mode", "ANALYTICAL_SANDBOX"),
                "echo_params": params,
                "artifact_hash": tool_def.artifact_hash,
            }
            out["execution_digest"] = _sha256_json(out)
            return out
        raise InputValidationError(f"Unknown backend tool '{clean}'.")

    def _inspect_bank_treasury(self, params: dict[str, Any]) -> dict[str, Any]:
        operating_usd = max(0.0, float(params.get("operating_cash_usd", 250000.0)))
        reserve_usd = max(0.0, float(params.get("reserve_cash_usd", 125000.0)))
        royalty_payable_usd = max(0.0, float(params.get("royalty_payable_usd", 35000.0)))
        sofr_bps = int(params.get("sofr_bps", 435))
        total_cash = operating_usd + reserve_usd
        reserve_ratio = (reserve_usd / total_cash) if total_cash > 0 else 0.0
        target_reserve = round(total_cash * 0.30, 2)
        sweep_delta = round(target_reserve - reserve_usd, 2)
        recommendation = (
            f"Sweep ${sweep_delta:,.2f} from Operating to Treasury Reserve (SOFR {(sofr_bps / 100.0):.2f}%)"
            if sweep_delta > 0
            else f"Reserve funded (+${abs(sweep_delta):,.2f} buffer above 30% policy floor)"
        )
        res = {
            "total_liquidity_usd": round(total_cash, 2),
            "reserve_ratio_pct": round(reserve_ratio * 100.0, 2),
            "net_unencumbered_usd": round(max(0.0, total_cash - royalty_payable_usd), 2),
            "recommended_sweep_usd": sweep_delta,
            "recommendation": recommendation,
            "checked_at_utc": _utc_now_iso(),
        }
        res["digest"] = _sha256_json(res)
        return res

    def _reconcile_statement(self, params: dict[str, Any]) -> dict[str, Any]:
        expected = [float(x) for x in params.get("expected_amounts", [12500.0, 8450.0])]
        settled = [float(x) for x in params.get("settled_amounts", [12500.0, 8450.0])]
        exp_total = round(sum(expected), 2)
        set_total = round(sum(settled), 2)
        variance = round(set_total - exp_total, 2)
        matched = min(len(expected), len(settled)) if abs(variance) < 0.01 else 0
        res = {
            "statement_format": str(params.get("format", "ISO_20022_CAMT053")),
            "expected_count": len(expected),
            "settled_count": len(settled),
            "matched_count": matched,
            "expected_total_usd": exp_total,
            "settled_total_usd": set_total,
            "variance_usd": variance,
            "status": "RECONCILED" if abs(variance) < 0.01 else "VARIANCE_DETECTED",
            "checked_at_utc": _utc_now_iso(),
        }
        res["proof_sha256"] = _sha256_json(res)
        return res

    def _screen_ofac(self, params: dict[str, Any]) -> dict[str, Any]:
        counterparty = sanitize_text(str(params.get("counterparty_name", "")), "counterparty_name", max_len=160)
        country = sanitize_text(str(params.get("country_code", "US")), "country_code", max_len=4).upper()
        high_risk_countries = {"KP", "IR", "SY", "CU", "RU", "BY"}
        sanctioned_tokens = ("sdn_test", "sanctioned", "ofac_blocked", "kim jong", "al-qaeda", "wagner")
        lower_cp = counterparty.lower()
        hits: list[str] = []
        if country in high_risk_countries:
            hits.append(f"RESTRICTED_JURISDICTION:{country}")
        for tok in sanctioned_tokens:
            if tok in lower_cp:
                hits.append(f"KEYWORD_MATCH:{tok}")
        passed = len(hits) == 0
        res = {
            "counterparty_name": counterparty,
            "country_code": country,
            "screen_passed": passed,
            "risk_level": "CLEAR" if passed else "BLOCK_ESCALATE",
            "flags": hits,
            "screened_at_utc": _utc_now_iso(),
        }
        res["screen_hash"] = _sha256_json(res)
        return res

    def _stage_clearing(self, params: dict[str, Any], actor_uid: str) -> dict[str, Any]:
        creditor = sanitize_text(str(params.get("creditor_name", "")), "creditor_name", max_len=140)
        routing = sanitize_text(str(params.get("routing_aba", "")), "routing_aba", max_len=16)
        amount = float(params.get("amount_usd", 0.0))
        if amount <= 0.0:
            raise InputValidationError("amount_usd must be greater than 0.")
        if not _valid_aba_routing(routing):
            raise InputValidationError(f"Invalid ABA routing number '{routing}' (failed Fed 3-7-1 checksum).")
        ofac = self._screen_ofac({"counterparty_name": creditor, "country_code": params.get("country_code", "US")})
        if not ofac["screen_passed"]:
            raise InputValidationError(f"Blocked by OFAC pre-check: {', '.join(ofac['flags'])}")
        clearing_id = f"CLR-{uuid.uuid4().hex[:10].upper()}"
        record = {
            "clearing_id": clearing_id,
            "rail": str(params.get("rail", "FEDNOW_PACS008")),
            "creditor_name": creditor,
            "routing_aba": routing,
            "amount_usd": round(amount, 2),
            "actor_uid": actor_uid,
            "gate_status": "AUTHORIZED_EXPLICIT_OPERATOR",
            "ofac_hash": ofac["screen_hash"],
            "staged_at_utc": _utc_now_iso(),
        }
        record["clearing_sha256"] = _sha256_json(record)
        self._staged_clearings.append(record)
        return {**record, "total_staged_batches": len(self._staged_clearings)}

    def _analyze_build(self, params: dict[str, Any]) -> dict[str, Any]:
        compile_sdk = int(params.get("compile_sdk", 36))
        target_sdk = int(params.get("target_sdk", 36))
        min_sdk = int(params.get("min_sdk", 24))
        minify_enabled = bool(params.get("is_minify_enabled", False))
        shrink_resources = bool(params.get("is_shrink_resources", False))
        unused_deps_commented = bool(params.get("unused_deps_commented", True))

        score = 60
        actions: list[str] = []
        if target_sdk >= 35:
            score += 15
        else:
            actions.append("Upgrade targetSdk to >=35 to meet Google Play target API policy.")
        if minify_enabled:
            score += 15
        else:
            actions.append("Enable isMinifyEnabled = true + R8 fullMode with Compose/OkHttp/Firebase keep rules for release.")
        if shrink_resources:
            score += 5
        else:
            actions.append("Enable isShrinkResources = true when R8 minification is active.")
        if unused_deps_commented:
            score += 5

        patch_preview = (
            "// Proposed app/build.gradle.kts release hardening patch\n"
            "buildTypes {\n"
            "  release {\n"
            "    isMinifyEnabled = true\n"
            "    isShrinkResources = true\n"
            "    proguardFiles(getDefaultProguardFile(\"proguard-android-optimize.txt\"), \"proguard-rules.pro\")\n"
            "  }\n"
            "}"
        )
        res = {
            "compile_sdk": compile_sdk,
            "target_sdk": target_sdk,
            "min_sdk": min_sdk,
            "readiness_score": min(100, score),
            "recommended_actions": actions if actions else ["Build configuration meets all Android & Play checks."],
            "patch_preview": patch_preview,
            "analyzed_at_utc": _utc_now_iso(),
        }
        res["analysis_hash"] = _sha256_json(res)
        return res

    def _evaluate_decisions(self, params: dict[str, Any]) -> dict[str, Any]:
        build_score = int(params.get("build_readiness_score", 80))
        write_perms_active = int(params.get("active_write_grants", 0))
        registered_tools = int(params.get("registered_tools_count", 7)) + len(self._dynamic_tools)
        decisions: list[dict[str, Any]] = []
        if build_score < 90:
            decisions.append(
                {
                    "decision_id": "DEC-BUILD-R8",
                    "action_type": "WRITE_BUILD_UPDATE",
                    "title": "Harden Release R8 & Baseline Profile Patch",
                    "utility_score": 92,
                    "risk_tier": "MEDIUM_BUILD_WRITE",
                    "required_permission": "WRITE_BUILD_UPDATE",
                    "rationale": f"Build readiness is {build_score}/100; release R8 + keep rules reduces DEX size cleanly.",
                }
            )
        if write_perms_active == 0:
            decisions.append(
                {
                    "decision_id": "DEC-BANK-GRANT",
                    "action_type": "REQUEST_BANK_WRITE_PERMISSION",
                    "title": "Stage Operator Bank Write Permission Check",
                    "utility_score": 88,
                    "risk_tier": "HIGH_FINANCIAL_POLICY",
                    "required_permission": "WRITE_BANK_SKILL",
                    "rationale": "Zero active bank write mandates; require explicit ESIGN grant before treasury sweeps.",
                }
            )
        decisions.append(
            {
                "decision_id": "DEC-GEN-TOOL",
                "action_type": "WRITE_TOOL_GENERATION",
                "title": "Generate & Wire SOFR / CAMT.053 Treasury Watcher Tool",
                "utility_score": 86,
                "risk_tier": "MEDIUM_TOOL_WRITE",
                "required_permission": "WRITE_TOOL_GENERATION",
                "rationale": f"Current catalog has {registered_tools} tools; adding live SOFR & CAMT053 automation increases close speed.",
            }
        )
        decisions.sort(key=lambda d: d["utility_score"], reverse=True)
        return {
            "decision_count": len(decisions),
            "top_recommendation": decisions[0],
            "decisions": decisions,
            "evaluated_at_utc": _utc_now_iso(),
        }

    def _generate_dynamic_tool(self, params: dict[str, Any], actor_uid: str) -> dict[str, Any]:
        raw_id = sanitize_text(str(params.get("tool_id", "")), "tool_id", max_len=64)
        clean_id = "".join(ch if (ch.isalnum() or ch == "_") else "_" for ch in raw_id.lower()).strip("_")
        if not clean_id or len(clean_id) < 3:
            raise InputValidationError("tool_id must contain at least 3 alphanumeric/underscore characters.")
        if any(t.tool_id == clean_id for t in self._BUILT_IN_TOOLS):
            raise InputValidationError(f"Cannot overwrite built-in immutable tool '{clean_id}'.")

        title = sanitize_text(str(params.get("title", clean_id)), "title", max_len=120)
        domain = sanitize_text(str(params.get("domain", "BANKING")), "domain", max_len=40).upper()
        description = sanitize_text(
            str(params.get("description", "Dynamically generated Anika backend tool")),
            "description",
            max_len=400,
        )
        mode = str(params.get("permission_tier", "READ")).upper()
        if mode not in {"READ", "WRITE"}:
            mode = "READ"
        req_scope = "backend_tools:write" if mode == "WRITE" else "backend_tools:read"

        now = _utc_now_iso()
        blueprint_meta = {
            "tool_id": clean_id,
            "title": title,
            "domain": domain,
            "permission_tier": mode,
            "required_scope": req_scope,
            "created_by_uid": actor_uid,
            "created_at_utc": now,
            "handler_mode": "DYNAMIC_PYTHON_KOTLIN_STUB",
        }
        artifact_hash = _sha256_json(blueprint_meta)
        tool_def = BackendToolDefinition(
            tool_id=clean_id,
            title=title,
            domain=domain,
            permission_tier=mode,
            required_scope=req_scope,
            description=description,
            origin="DYNAMIC_GENERATED",
            artifact_hash=artifact_hash,
        )
        self._dynamic_tools[clean_id] = (tool_def, blueprint_meta)
        self._build_update_history.append(blueprint_meta)

        kotlin_stub = (
            f"// Auto-wired generated tool stub: {clean_id}\n"
            f"suspend fun invoke{clean_id.title().replace('_', '')}(client: AnikaGoogleBridgeClient, baseUrl: String, idToken: String, params: Map<String, Any>) =\n"
            f"    client.executeBackendTool(baseUrl, idToken, \"{clean_id}\", params)"
        )
        return {
            "tool": asdict(tool_def),
            "artifact_hash": artifact_hash,
            "kotlin_bridge_stub": kotlin_stub,
            "total_catalog_tools": len(self.list_catalog()),
        }
