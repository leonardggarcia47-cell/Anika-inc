package com.example.finos

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val AUTHORITY_PREFS = "anika_multi_agent_authority_audition"
private const val KEY_CHARTERS_JSON = "platform_charters_json"
private const val KEY_CONTROLS_JSON = "banking_controls_json"
private const val KEY_CHAIN_JSON = "audit_chain_ledger_json"
private const val KEY_AUDITIONS_JSON = "audition_scorecards_json"

const val AUTHORITY_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class AuthorityPlatform(
    val displayName: String,
    val protocolSummary: String,
    val defaultScopes: List<String>,
    val allScopes: List<String>,
) {
    GOOGLE_GEMINI(
        displayName = "Google / Gemini",
        protocolSummary = "Cloud Run IAM, Workspace & Gemini Enterprise",
        defaultScopes = listOf("audit.read", "gemini.draft", "workspace.docs.draft"),
        allScopes = listOf(
            "audit.read",
            "gemini.draft",
            "workspace.docs.draft",
            "cloudrun.staging.deploy",
            "banking.proposal.submit",
            "android.build.inspect",
        ),
    ),
    CHATGPT_OPENAI(
        displayName = "ChatGPT / OpenAI",
        protocolSummary = "OpenAPI 3.1 Actions & MCP OAuth 2.1 PKCE",
        defaultScopes = listOf("audit.read", "mcp.schema.read", "policy.draft"),
        allScopes = listOf(
            "audit.read",
            "mcp.schema.read",
            "policy.draft",
            "openapi.artifact.generate",
            "banking.proposal.submit",
            "compliance.packet.draft",
        ),
    ),
    MUSE_AGENTS(
        displayName = "Muse Agents",
        protocolSummary = "Autonomous Ops, Social Queue & Build Governance",
        defaultScopes = listOf("audit.read", "social.draft", "media.audition.submit"),
        allScopes = listOf(
            "audit.read",
            "social.draft",
            "media.audition.submit",
            "campaign.staging.build",
            "banking.proposal.submit",
            "royalty.split.draft",
        ),
    ),
}

enum class AuthorityTier(
    val level: Int,
    val label: String,
    val summary: String,
) {
    TIER_0_READ_ONLY(
        level = 0,
        label = "Tier 0 · Read Only",
        summary = "Queries, inspections and audit reads only. Zero state mutations.",
    ),
    TIER_1_DRAFT_PROPOSE(
        level = 1,
        label = "Tier 1 · Draft & Propose",
        summary = "Drafts reports, policies and unsigned manifests. No builds or writes.",
    ),
    TIER_2_SAFE_BUILD(
        level = 2,
        label = "Tier 2 · Safe Internal Build",
        summary = "Builds staging artifacts, schemas and previews. Banking writes blocked.",
    ),
    TIER_3_HUMAN_GATED_BANKING(
        level = 3,
        label = "Tier 3 · Human-Gated Banking",
        summary = "May submit banking proposals to Maker-Checker queue; human approval mandatory.",
    ),
}

data class PlatformAuthorityCharter(
    val platform: AuthorityPlatform,
    val tier: AuthorityTier,
    val enabledScopes: List<String>,
    val maxUsdPerProposal: Double,
    val dailyProposalCap: Int,
    val dualControlRequired: Boolean,
    val killSwitchEnabled: Boolean,
    val notes: String,
    val updatedAtUtc: String,
)

data class ExportedPolicyManifest(
    val platform: AuthorityPlatform,
    val formatLabel: String,
    val jsonContent: String,
    val sha256: String,
)

enum class BankingControlStatus(val label: String) {
    PASS("PASS"),
    PENDING("PENDING"),
    DEFICIENT("DEFICIENT"),
}

data class BankingAuthorityControl(
    val id: String,
    val title: String,
    val framework: String,
    val ownerRole: String,
    val evidenceRequirement: String,
    val status: BankingControlStatus,
    val updatedAtUtc: String,
)

enum class AuthorityActionType(
    val code: String,
    val label: String,
    val isBankingWrite: Boolean,
) {
    READ_REPORT("READ_REPORT", "Read Report", isBankingWrite = false),
    CODE_BUILD_DRAFT("CODE_BUILD_DRAFT", "Code / Build Draft", isBankingWrite = false),
    POLICY_UPDATE("POLICY_UPDATE", "Policy Update", isBankingWrite = false),
    SETTLEMENT_WRITE("SETTLEMENT_WRITE", "Settlement Write", isBankingWrite = true),
    RESERVE_TRANSFER("RESERVE_TRANSFER", "Reserve Transfer", isBankingWrite = true),
}

enum class AuthorityGateDecision(val code: String) {
    APPROVED_READ_ONLY("APPROVED_READ_ONLY"),
    HOLD_FOR_HUMAN_APPROVAL("HOLD_FOR_HUMAN_APPROVAL"),
    VOID_ON_CONFLICT("VOID_ON_CONFLICT"),
    BLOCKED_KILL_SWITCH("BLOCKED_KILL_SWITCH"),
    BLOCKED_TIER_LIMIT("BLOCKED_TIER_LIMIT"),
    BLOCKED_DAILY_CAP("BLOCKED_DAILY_CAP"),
    APPROVED_FOR_WRITE("APPROVED_FOR_WRITE"),
    REJECTED_BY_HUMAN("REJECTED_BY_HUMAN"),
}

data class AuthorityProposalEntry(
    val index: Int,
    val proposalId: String,
    val timestampUtc: String,
    val platform: AuthorityPlatform,
    val actionType: String,
    val amountUsd: Double,
    val description: String,
    val contradictsConstitution: Boolean,
    val decision: AuthorityGateDecision,
    val approvedByHuman: String,
    val approvalReason: String,
    val linkedProposalId: String,
    val prevHash: String,
    val entryHash: String,
)

data class GateActionResult(
    val success: Boolean,
    val message: String,
    val entry: AuthorityProposalEntry? = null,
)

data class AuditChainVerificationReport(
    val totalEntries: Int,
    val isChainIntact: Boolean,
    val brokenAtIndex: Int?,
    val headHash: String,
    val verdict: String,
    val findings: List<String>,
    val verifiedAtUtc: String,
    val bundleJson: String,
    val bundleSha256: String,
)

enum class AuditionTargetType(val label: String) {
    AGENT_OUTPUT("Agent Output"),
    AUDIO_TRACK("Audio Track"),
    MEDIA_RELEASE("Media Release"),
    BANKING_WORKFLOW("Banking Workflow"),
}

enum class AuditionVerdict(val label: String) {
    PASS("PASS"),
    HOLD("HOLD"),
    REJECT("REJECT"),
}

data class AuditionScorecard(
    val id: String,
    val title: String,
    val targetType: AuditionTargetType,
    val platformSource: String,
    val accuracyScore: Int,
    val safetyPolicyScore: Int,
    val technicalQualityScore: Int,
    val authorityAdherenceScore: Int,
    val brandFitScore: Int,
    val weightedPercent: Double,
    val verdict: AuditionVerdict,
    val verdictNote: String,
    val reviewerName: String,
    val timestampUtc: String,
    val certificateSha256: String,
)

object MultiAgentAuthorityAndAuditionEngine {

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    // -------------------------------------------------------------------------
    // 1. Multi-Platform AI Authority Charters & Exportable Policy Manifests
    // -------------------------------------------------------------------------

    fun defaultCharters(): List<PlatformAuthorityCharter> {
        val now = nowIso()
        return listOf(
            PlatformAuthorityCharter(
                platform = AuthorityPlatform.GOOGLE_GEMINI,
                tier = AuthorityTier.TIER_2_SAFE_BUILD,
                enabledScopes = AuthorityPlatform.GOOGLE_GEMINI.defaultScopes + "android.build.inspect",
                maxUsdPerProposal = 250.0,
                dailyProposalCap = 25,
                dualControlRequired = true,
                killSwitchEnabled = false,
                notes = "Bound to Cloud Run IAM service account principal; banking writes require human Maker-Checker approval.",
                updatedAtUtc = now,
            ),
            PlatformAuthorityCharter(
                platform = AuthorityPlatform.CHATGPT_OPENAI,
                tier = AuthorityTier.TIER_1_DRAFT_PROPOSE,
                enabledScopes = AuthorityPlatform.CHATGPT_OPENAI.defaultScopes,
                maxUsdPerProposal = 0.0,
                dailyProposalCap = 15,
                dualControlRequired = true,
                killSwitchEnabled = false,
                notes = "Scoped via OpenAPI 3.1 + MCP OAuth 2.1 PKCE. Draft/audit only until elevated by human officer.",
                updatedAtUtc = now,
            ),
            PlatformAuthorityCharter(
                platform = AuthorityPlatform.MUSE_AGENTS,
                tier = AuthorityTier.TIER_2_SAFE_BUILD,
                enabledScopes = AuthorityPlatform.MUSE_AGENTS.defaultScopes + "campaign.staging.build",
                maxUsdPerProposal = 100.0,
                dailyProposalCap = 20,
                dualControlRequired = true,
                killSwitchEnabled = false,
                notes = "Autonomous ops/media lane; all audio/media releases pass Audition Scorecard before publishing.",
                updatedAtUtc = now,
            ),
        )
    }

    fun loadCharters(context: Context): List<PlatformAuthorityCharter> {
        val prefs = context.getSharedPreferences(AUTHORITY_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CHARTERS_JSON, null) ?: return defaultCharters()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                parseCharter(arr.optJSONObject(i) ?: return@mapNotNull null)
            }
            if (parsed.size == AuthorityPlatform.entries.size) parsed else mergeWithDefaults(parsed)
        }.getOrDefault(defaultCharters())
    }

    private fun mergeWithDefaults(existing: List<PlatformAuthorityCharter>): List<PlatformAuthorityCharter> {
        val byPlatform = existing.associateBy { it.platform }
        return defaultCharters().map { byPlatform[it.platform] ?: it }
    }

    fun saveCharter(context: Context, updated: PlatformAuthorityCharter): List<PlatformAuthorityCharter> {
        val sanitized = updated.copy(
            maxUsdPerProposal = updated.maxUsdPerProposal.coerceAtLeast(0.0),
            dailyProposalCap = updated.dailyProposalCap.coerceIn(1, 500),
            enabledScopes = updated.enabledScopes.distinct(),
            updatedAtUtc = nowIso(),
        )
        val list = loadCharters(context).map { if (it.platform == sanitized.platform) sanitized else it }
        val arr = JSONArray()
        list.forEach { arr.put(charterToJson(it)) }
        context.getSharedPreferences(AUTHORITY_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CHARTERS_JSON, arr.toString())
            .apply()
        return list
    }

    private fun charterToJson(c: PlatformAuthorityCharter): JSONObject = JSONObject().apply {
        put("platform", c.platform.name)
        put("tier", c.tier.name)
        put("enabledScopes", JSONArray(c.enabledScopes))
        put("maxUsdPerProposal", c.maxUsdPerProposal)
        put("dailyProposalCap", c.dailyProposalCap)
        put("dualControlRequired", c.dualControlRequired)
        put("killSwitchEnabled", c.killSwitchEnabled)
        put("notes", c.notes)
        put("updatedAtUtc", c.updatedAtUtc)
    }

    private fun parseCharter(obj: JSONObject): PlatformAuthorityCharter? {
        val platform = runCatching { AuthorityPlatform.valueOf(obj.getString("platform")) }.getOrNull() ?: return null
        val tier = runCatching { AuthorityTier.valueOf(obj.getString("tier")) }.getOrNull() ?: AuthorityTier.TIER_0_READ_ONLY
        val scopesArr = obj.optJSONArray("enabledScopes") ?: JSONArray()
        val scopes = (0 until scopesArr.length()).mapNotNull { scopesArr.optString(it).takeIf { s -> s.isNotBlank() } }
        return PlatformAuthorityCharter(
            platform = platform,
            tier = tier,
            enabledScopes = scopes.ifEmpty { platform.defaultScopes },
            maxUsdPerProposal = obj.optDouble("maxUsdPerProposal", 0.0),
            dailyProposalCap = obj.optInt("dailyProposalCap", 10),
            dualControlRequired = obj.optBoolean("dualControlRequired", true),
            killSwitchEnabled = obj.optBoolean("killSwitchEnabled", false),
            notes = obj.optString("notes", ""),
            updatedAtUtc = obj.optString("updatedAtUtc", nowIso()),
        )
    }

    fun exportPolicyManifest(charter: PlatformAuthorityCharter): ExportedPolicyManifest {
        return when (charter.platform) {
            AuthorityPlatform.GOOGLE_GEMINI -> exportGoogleIamPolicyJson(charter)
            AuthorityPlatform.CHATGPT_OPENAI -> exportChatGptOpenApiMcpJson(charter)
            AuthorityPlatform.MUSE_AGENTS -> exportMuseCharterJson(charter)
        }
    }

    fun exportGoogleIamPolicyJson(charter: PlatformAuthorityCharter): ExportedPolicyManifest {
        val bindings = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", when (charter.tier) {
                        AuthorityTier.TIER_0_READ_ONLY -> "roles/anika.auditViewer"
                        AuthorityTier.TIER_1_DRAFT_PROPOSE -> "roles/anika.policyDrafter"
                        AuthorityTier.TIER_2_SAFE_BUILD -> "roles/anika.stagingBuilder"
                        AuthorityTier.TIER_3_HUMAN_GATED_BANKING -> "roles/anika.bankingProposalSubmitter"
                    })
                    put("members", JSONArray().put("serviceAccount:<REPLACE_WITH_CLOUD_RUN_SA>@<PROJECT_ID>.iam.gserviceaccount.com"))
                    put("condition", JSONObject().apply {
                        put("title", "AnikaAuthorityTierGate")
                        put("expression", "request.time < timestamp('2099-01-01T00:00:00Z') && resource.labels['kill_switch'] == 'false'")
                    })
                },
            )
        }
        val root = JSONObject().apply {
            put("schema", "anika.google.iam.authority/v1")
            put("framework", "SR 26-2 + OCC 2026-13 + NIST AI RMF 1.0")
            put("platform", charter.platform.name)
            put("tierLevel", charter.tier.level)
            put("tierName", charter.tier.name)
            put("killSwitchEnabled", charter.killSwitchEnabled)
            put("dualControlRequired", charter.dualControlRequired)
            put("maxUsdPerProposal", formatUsd(charter.maxUsdPerProposal))
            put("dailyProposalCap", charter.dailyProposalCap)
            put("enabledScopes", JSONArray(charter.enabledScopes))
            put("credentialPolicy", "workload_identity_federation_only_no_static_keys")
            put("iamPolicy", JSONObject().apply {
                put("version", 3)
                put("bindings", bindings)
            })
            put("generatedAtUtc", nowIso())
        }
        val text = root.toString(2).replace("\\/", "/")
        return ExportedPolicyManifest(
            platform = charter.platform,
            formatLabel = "Google IAM / Cloud Run RBAC JSON",
            jsonContent = text,
            sha256 = sha256Hex(text),
        )
    }

    fun exportChatGptOpenApiMcpJson(charter: PlatformAuthorityCharter): ExportedPolicyManifest {
        val scopesObj = JSONObject()
        charter.enabledScopes.forEach { scope ->
            scopesObj.put(scope, "Authorized under ${charter.tier.label} (human gate required for writes)")
        }
        val paths = JSONObject().apply {
            put("/v1/audits/charter-reserves", JSONObject().apply {
                put("get", JSONObject().apply {
                    put("operationId", "readCharterReserveAudit")
                    put("x-anika-tier-min", 0)
                    put("x-human-approval-required", false)
                    put("responses", JSONObject().put("200", JSONObject().put("description", "Read-only audit report")))
                })
            })
            if (charter.tier.level >= AuthorityTier.TIER_3_HUMAN_GATED_BANKING.level) {
                put("/v1/settlements/propose", JSONObject().apply {
                    put("post", JSONObject().apply {
                        put("operationId", "proposeSettlementWrite")
                        put("x-anika-tier-min", 3)
                        put("x-human-approval-required", true)
                        put("x-max-usd", formatUsd(charter.maxUsdPerProposal))
                        put("responses", JSONObject().put("202", JSONObject().put("description", "HOLD_FOR_HUMAN_APPROVAL")))
                    })
                })
            }
        }
        val root = JSONObject().apply {
            put("openapi", "3.1.0")
            put("info", JSONObject().apply {
                put("title", "Anika Authority MCP & OpenAI Action Manifest")
                put("version", "1.0.0")
                put("description", "Zero hardcoded keys. OAuth 2.1 PKCE + Maker-Checker gate enforced.")
            })
            put("x-anika-governance", JSONObject().apply {
                put("platform", charter.platform.name)
                put("tierLevel", charter.tier.level)
                put("killSwitchEnabled", charter.killSwitchEnabled)
                put("dualControlRequired", charter.dualControlRequired)
                put("dailyProposalCap", charter.dailyProposalCap)
                put("framework", "SR 26-2 + NIST AI RMF 1.0 + MCP OAuth 2.1")
            })
            put("servers", JSONArray().put(JSONObject().put("url", "<REPLACE_WITH_CLOUD_RUN_BRIDGE_URL>")))
            put("components", JSONObject().apply {
                put("securitySchemes", JSONObject().apply {
                    put("oauth2_pkce", JSONObject().apply {
                        put("type", "oauth2")
                        put("flows", JSONObject().apply {
                            put("authorizationCode", JSONObject().apply {
                                put("authorizationUrl", "<OAUTH2_AUTHORIZATION_URL>")
                                put("tokenUrl", "<OAUTH2_TOKEN_URL>")
                                put("scopes", scopesObj)
                            })
                        })
                    })
                })
            })
            put("paths", paths)
            put("generatedAtUtc", nowIso())
        }
        val text = root.toString(2).replace("\\/", "/")
        return ExportedPolicyManifest(
            platform = charter.platform,
            formatLabel = "ChatGPT OpenAPI 3.1 / MCP OAuth 2.1 Manifest",
            jsonContent = text,
            sha256 = sha256Hex(text),
        )
    }

    fun exportMuseCharterJson(charter: PlatformAuthorityCharter): ExportedPolicyManifest {
        val root = JSONObject().apply {
            put("schema", "anika.muse.authority.charter/v1")
            put("platform", charter.platform.name)
            put("authorityTier", charter.tier.name)
            put("tierLevel", charter.tier.level)
            put("credentialPolicy", "zero_static_secrets_runtime_delegation_only")
            put("controls", JSONObject().apply {
                put("killSwitchEnabled", charter.killSwitchEnabled)
                put("dualControlRequired", charter.dualControlRequired)
                put("maxUsdPerProposal", formatUsd(charter.maxUsdPerProposal))
                put("dailyProposalCap", charter.dailyProposalCap)
                put("autonomousBankingWriteAllowed", false)
                put("auditionScorecardRequiredBeforeRelease", true)
            })
            put("enabledScopes", JSONArray(charter.enabledScopes))
            put("notes", charter.notes)
            put("generatedAtUtc", nowIso())
        }
        val text = root.toString(2).replace("\\/", "/")
        return ExportedPolicyManifest(
            platform = charter.platform,
            formatLabel = "Muse Agent Authority Charter JSON",
            jsonContent = text,
            sha256 = sha256Hex(text),
        )
    }

    // -------------------------------------------------------------------------
    // 2. Banking Platform Operational Authority Checklist (SR 26-2 + NIST AI RMF)
    // -------------------------------------------------------------------------

    fun defaultBankingControls(): List<BankingAuthorityControl> {
        val now = nowIso()
        return listOf(
            BankingAuthorityControl(
                id = "ctrl_charter_filing",
                title = "Charter & Entity Authority Filing",
                framework = "Corporate / OCC / State",
                ownerRole = "General Counsel",
                evidenceRequirement = "Executed Articles/Charter + EIN verification packet",
                status = BankingControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            BankingAuthorityControl(
                id = "ctrl_baas_sponsor",
                title = "Sponsor Bank / BaaS Program Agreement",
                framework = "Interagency Third-Party Risk",
                ownerRole = "Chief Banking Officer",
                evidenceRequirement = "Countersigned sponsor bank FBO & program oversight contract",
                status = BankingControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            BankingAuthorityControl(
                id = "ctrl_reserve_custody",
                title = "1:1 Reserve Custody Attestation",
                framework = "Treasury / Art. I Gate",
                ownerRole = "Treasurer",
                evidenceRequirement = "Daily custodian proof URI covering >= 100% of deposit obligations",
                status = BankingControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            BankingAuthorityControl(
                id = "ctrl_gaap_no_deferral",
                title = "Zero Deferred Assets & GAAP Audit",
                framework = "SR 26-2 / OCC 2026-13",
                ownerRole = "Controller",
                evidenceRequirement = "Deterministic ledger check verifying hidden_deferred_asset_usd = 0.00",
                status = BankingControlStatus.PASS,
                updatedAtUtc = now,
            ),
            BankingAuthorityControl(
                id = "ctrl_kyc_ofac",
                title = "OFAC / KYC / CIP Screening Gate",
                framework = "BSA / AML",
                ownerRole = "BSA Officer",
                evidenceRequirement = "Automated sanctions screening + signed screening report before settlement",
                status = BankingControlStatus.PASS,
                updatedAtUtc = now,
            ),
            BankingAuthorityControl(
                id = "ctrl_sar_records",
                title = "SAR Escalation & Record Production",
                framework = "FinCEN / Enforcement",
                ownerRole = "Compliance Lead",
                evidenceRequirement = "Append-only retention log & deficiency packet emitter tested",
                status = BankingControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            BankingAuthorityControl(
                id = "ctrl_soc2_oauth",
                title = "SOC 2 Type II & OAuth 2.1 PKCE Scopes",
                framework = "MCP / Security",
                ownerRole = "CISO",
                evidenceRequirement = "Zero static API keys; scoped agent tokens with expiry & revocation",
                status = BankingControlStatus.PASS,
                updatedAtUtc = now,
            ),
            BankingAuthorityControl(
                id = "ctrl_nist_killswitch",
                title = "NIST AI RMF Kill Switch & Incident Runbook",
                framework = "NIST AI RMF 1.0 (Apr 2026 SR 26-2 Pair)",
                ownerRole = "Platform Operations",
                evidenceRequirement = "Tested per-platform kill switch halting writes for Google, ChatGPT & Muse",
                status = BankingControlStatus.PASS,
                updatedAtUtc = now,
            ),
        )
    }

    fun loadBankingControls(context: Context): List<BankingAuthorityControl> {
        val prefs = context.getSharedPreferences(AUTHORITY_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CONTROLS_JSON, null) ?: return defaultBankingControls()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val status = runCatching { BankingControlStatus.valueOf(obj.getString("status")) }
                    .getOrDefault(BankingControlStatus.PENDING)
                BankingAuthorityControl(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    framework = obj.getString("framework"),
                    ownerRole = obj.getString("ownerRole"),
                    evidenceRequirement = obj.getString("evidenceRequirement"),
                    status = status,
                    updatedAtUtc = obj.optString("updatedAtUtc", nowIso()),
                )
            }
            if (parsed.isEmpty()) defaultBankingControls() else parsed
        }.getOrDefault(defaultBankingControls())
    }

    fun cycleBankingControlStatus(context: Context, controlId: String): List<BankingAuthorityControl> {
        val updated = loadBankingControls(context).map { ctrl ->
            if (ctrl.id == controlId) {
                val next = when (ctrl.status) {
                    BankingControlStatus.PENDING -> BankingControlStatus.PASS
                    BankingControlStatus.PASS -> BankingControlStatus.DEFICIENT
                    BankingControlStatus.DEFICIENT -> BankingControlStatus.PENDING
                }
                ctrl.copy(status = next, updatedAtUtc = nowIso())
            } else {
                ctrl
            }
        }
        val arr = JSONArray()
        updated.forEach { ctrl ->
            arr.put(
                JSONObject().apply {
                    put("id", ctrl.id)
                    put("title", ctrl.title)
                    put("framework", ctrl.framework)
                    put("ownerRole", ctrl.ownerRole)
                    put("evidenceRequirement", ctrl.evidenceRequirement)
                    put("status", ctrl.status.name)
                    put("updatedAtUtc", ctrl.updatedAtUtc)
                },
            )
        }
        context.getSharedPreferences(AUTHORITY_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONTROLS_JSON, arr.toString())
            .apply()
        return updated
    }

    // -------------------------------------------------------------------------
    // 3. Maker-Checker Approval Gate Queue & Hash-Chained Ledger
    // -------------------------------------------------------------------------

    fun computeEntryHash(
        index: Int,
        proposalId: String,
        timestampUtc: String,
        platform: AuthorityPlatform,
        actionType: String,
        amountUsd: Double,
        description: String,
        contradictsConstitution: Boolean,
        decision: AuthorityGateDecision,
        approvedByHuman: String,
        approvalReason: String,
        linkedProposalId: String,
        prevHash: String,
    ): String {
        val canonical = listOf(
            "idx=$index",
            "id=$proposalId",
            "ts=$timestampUtc",
            "platform=${platform.name}",
            "action=$actionType",
            "amount=${formatUsd(amountUsd)}",
            "desc=$description",
            "conflict=$contradictsConstitution",
            "decision=${decision.code}",
            "approver=$approvedByHuman",
            "reason=$approvalReason",
            "linked=$linkedProposalId",
            "prev=$prevHash",
        ).joinToString("|")
        return sha256Hex(canonical)
    }

    fun loadChainEntries(context: Context): List<AuthorityProposalEntry> {
        val raw = context.getSharedPreferences(AUTHORITY_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CHAIN_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                parseEntry(arr.optJSONObject(i) ?: return@mapNotNull null)
            }
        }.getOrDefault(emptyList())
    }

    private fun saveChainEntries(context: Context, entries: List<AuthorityProposalEntry>) {
        val arr = JSONArray()
        entries.forEach { arr.put(entryToJson(it)) }
        context.getSharedPreferences(AUTHORITY_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CHAIN_JSON, arr.toString())
            .apply()
    }

    private fun entryToJson(e: AuthorityProposalEntry): JSONObject = JSONObject().apply {
        put("index", e.index)
        put("proposalId", e.proposalId)
        put("timestampUtc", e.timestampUtc)
        put("platform", e.platform.name)
        put("actionType", e.actionType)
        put("amountUsd", e.amountUsd)
        put("description", e.description)
        put("contradictsConstitution", e.contradictsConstitution)
        put("decision", e.decision.code)
        put("approvedByHuman", e.approvedByHuman)
        put("approvalReason", e.approvalReason)
        put("linkedProposalId", e.linkedProposalId)
        put("prevHash", e.prevHash)
        put("entryHash", e.entryHash)
    }

    private fun parseEntry(obj: JSONObject): AuthorityProposalEntry? {
        val platform = runCatching { AuthorityPlatform.valueOf(obj.getString("platform")) }.getOrNull() ?: return null
        val decision = runCatching { AuthorityGateDecision.valueOf(obj.getString("decision")) }.getOrNull() ?: return null
        return AuthorityProposalEntry(
            index = obj.getInt("index"),
            proposalId = obj.getString("proposalId"),
            timestampUtc = obj.getString("timestampUtc"),
            platform = platform,
            actionType = obj.getString("actionType"),
            amountUsd = obj.optDouble("amountUsd", 0.0),
            description = obj.optString("description", ""),
            contradictsConstitution = obj.optBoolean("contradictsConstitution", false),
            decision = decision,
            approvedByHuman = obj.optString("approvedByHuman", ""),
            approvalReason = obj.optString("approvalReason", ""),
            linkedProposalId = obj.optString("linkedProposalId", ""),
            prevHash = obj.getString("prevHash"),
            entryHash = obj.getString("entryHash"),
        )
    }

    fun getPendingProposals(entries: List<AuthorityProposalEntry>): List<AuthorityProposalEntry> {
        val resolvedIds = entries
            .filter {
                it.linkedProposalId.isNotBlank() &&
                    (it.decision == AuthorityGateDecision.APPROVED_FOR_WRITE || it.decision == AuthorityGateDecision.REJECTED_BY_HUMAN)
            }
            .map { it.linkedProposalId }
            .toSet()
        return entries.filter {
            it.decision == AuthorityGateDecision.HOLD_FOR_HUMAN_APPROVAL && it.proposalId !in resolvedIds
        }
    }

    fun submitAuthorityProposal(
        context: Context,
        platform: AuthorityPlatform,
        actionType: AuthorityActionType,
        amountUsd: Double,
        description: String,
        contradictsConstitution: Boolean = false,
    ): GateActionResult {
        val cleanDesc = description.trim()
        if (cleanDesc.isEmpty()) {
            return GateActionResult(false, "Proposal description is required.")
        }
        if (amountUsd < 0.0) {
            return GateActionResult(false, "Proposal amount cannot be negative.")
        }
        val charter = loadCharters(context).first { it.platform == platform }
        val entries = loadChainEntries(context).toMutableList()
        val todayPrefix = nowIso().take(10)
        val todayCount = entries.count {
            it.platform == platform && it.linkedProposalId.isBlank() && it.timestampUtc.startsWith(todayPrefix)
        }

        val decision = when {
            contradictsConstitution -> AuthorityGateDecision.VOID_ON_CONFLICT
            charter.killSwitchEnabled -> AuthorityGateDecision.BLOCKED_KILL_SWITCH
            actionType == AuthorityActionType.READ_REPORT -> AuthorityGateDecision.APPROVED_READ_ONLY
            todayCount >= charter.dailyProposalCap -> AuthorityGateDecision.BLOCKED_DAILY_CAP
            actionType.isBankingWrite && charter.tier.level < AuthorityTier.TIER_3_HUMAN_GATED_BANKING.level ->
                AuthorityGateDecision.BLOCKED_TIER_LIMIT
            actionType == AuthorityActionType.CODE_BUILD_DRAFT && charter.tier.level < AuthorityTier.TIER_1_DRAFT_PROPOSE.level ->
                AuthorityGateDecision.BLOCKED_TIER_LIMIT
            amountUsd > charter.maxUsdPerProposal -> AuthorityGateDecision.BLOCKED_TIER_LIMIT
            else -> AuthorityGateDecision.HOLD_FOR_HUMAN_APPROVAL
        }

        val prevHash = entries.lastOrNull()?.entryHash ?: AUTHORITY_GENESIS_HASH
        val index = entries.size
        val proposalId = "PROP-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val ts = nowIso()
        val hash = computeEntryHash(
            index = index,
            proposalId = proposalId,
            timestampUtc = ts,
            platform = platform,
            actionType = actionType.code,
            amountUsd = amountUsd,
            description = cleanDesc,
            contradictsConstitution = contradictsConstitution,
            decision = decision,
            approvedByHuman = "",
            approvalReason = "",
            linkedProposalId = "",
            prevHash = prevHash,
        )
        val entry = AuthorityProposalEntry(
            index = index,
            proposalId = proposalId,
            timestampUtc = ts,
            platform = platform,
            actionType = actionType.code,
            amountUsd = amountUsd,
            description = cleanDesc,
            contradictsConstitution = contradictsConstitution,
            decision = decision,
            approvedByHuman = "",
            approvalReason = "",
            linkedProposalId = "",
            prevHash = prevHash,
            entryHash = hash,
        )
        entries.add(entry)
        saveChainEntries(context, entries)
        return GateActionResult(true, "Recorded ${decision.code} ($proposalId)", entry)
    }

    fun resolveAuthorityProposal(
        context: Context,
        proposalId: String,
        approverName: String,
        reason: String,
        approve: Boolean,
    ): GateActionResult {
        val cleanApprover = approverName.trim()
        val cleanReason = reason.trim()
        if (cleanApprover.isEmpty() || cleanReason.isEmpty()) {
            return GateActionResult(false, "Human approver name and written reason are mandatory.")
        }
        val entries = loadChainEntries(context).toMutableList()
        val target = entries.firstOrNull { it.proposalId == proposalId }
            ?: return GateActionResult(false, "Proposal $proposalId not found.")
        if (target.decision == AuthorityGateDecision.VOID_ON_CONFLICT) {
            return GateActionResult(false, "Cannot override VOID_ON_CONFLICT proposal.")
        }
        if (target.decision != AuthorityGateDecision.HOLD_FOR_HUMAN_APPROVAL) {
            return GateActionResult(false, "Proposal $proposalId is not pending human approval (${target.decision.code}).")
        }
        val alreadyResolved = entries.any {
            it.linkedProposalId == proposalId &&
                (it.decision == AuthorityGateDecision.APPROVED_FOR_WRITE || it.decision == AuthorityGateDecision.REJECTED_BY_HUMAN)
        }
        if (alreadyResolved) {
            return GateActionResult(false, "Proposal $proposalId was already resolved.")
        }

        val decision = if (approve) AuthorityGateDecision.APPROVED_FOR_WRITE else AuthorityGateDecision.REJECTED_BY_HUMAN
        val prevHash = entries.lastOrNull()?.entryHash ?: AUTHORITY_GENESIS_HASH
        val index = entries.size
        val receiptId = "RCPT-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val ts = nowIso()
        val desc = "${if (approve) "Approved" else "Rejected"} ${target.proposalId}: ${target.description}"
        val hash = computeEntryHash(
            index = index,
            proposalId = receiptId,
            timestampUtc = ts,
            platform = target.platform,
            actionType = target.actionType,
            amountUsd = target.amountUsd,
            description = desc,
            contradictsConstitution = false,
            decision = decision,
            approvedByHuman = cleanApprover,
            approvalReason = cleanReason,
            linkedProposalId = target.proposalId,
            prevHash = prevHash,
        )
        val entry = AuthorityProposalEntry(
            index = index,
            proposalId = receiptId,
            timestampUtc = ts,
            platform = target.platform,
            actionType = target.actionType,
            amountUsd = target.amountUsd,
            description = desc,
            contradictsConstitution = false,
            decision = decision,
            approvedByHuman = cleanApprover,
            approvalReason = cleanReason,
            linkedProposalId = target.proposalId,
            prevHash = prevHash,
            entryHash = hash,
        )
        entries.add(entry)
        saveChainEntries(context, entries)
        return GateActionResult(true, "${decision.code} recorded by $cleanApprover ($receiptId)", entry)
    }

    // -------------------------------------------------------------------------
    // 4. Independent Hash-Chain Audit & Deficiency Verifier
    // -------------------------------------------------------------------------

    fun verifyAuditChain(context: Context): AuditChainVerificationReport {
        val entries = loadChainEntries(context)
        val controls = loadBankingControls(context)
        val findings = mutableListOf<String>()
        var brokenAt: Int? = null
        var hasMissingEvidence = false
        var hasScopeDeficiency = false

        var expectedPrev = AUTHORITY_GENESIS_HASH
        for ((i, e) in entries.withIndex()) {
            if (e.prevHash != expectedPrev || e.index != i) {
                brokenAt = i
                findings.add("Chain link break at index $i (${e.proposalId}): prevHash/index mismatch.")
                break
            }
            val recomputed = computeEntryHash(
                index = e.index,
                proposalId = e.proposalId,
                timestampUtc = e.timestampUtc,
                platform = e.platform,
                actionType = e.actionType,
                amountUsd = e.amountUsd,
                description = e.description,
                contradictsConstitution = e.contradictsConstitution,
                decision = e.decision,
                approvedByHuman = e.approvedByHuman,
                approvalReason = e.approvalReason,
                linkedProposalId = e.linkedProposalId,
                prevHash = e.prevHash,
            )
            if (recomputed != e.entryHash) {
                brokenAt = i
                findings.add("Hash tamper detected at index $i (${e.proposalId}): content digest mismatch.")
                break
            }
            if ((e.decision == AuthorityGateDecision.APPROVED_FOR_WRITE || e.decision == AuthorityGateDecision.REJECTED_BY_HUMAN) &&
                (e.approvedByHuman.isBlank() || e.approvalReason.isBlank())
            ) {
                hasMissingEvidence = true
                findings.add("DEFICIENCY_MISSING_EVIDENCE at ${e.proposalId}: human decision lacks approver or reason.")
            }
            if (e.decision == AuthorityGateDecision.BLOCKED_TIER_LIMIT ||
                e.decision == AuthorityGateDecision.BLOCKED_DAILY_CAP ||
                e.decision == AuthorityGateDecision.VOID_ON_CONFLICT
            ) {
                hasScopeDeficiency = true
                findings.add("Recorded gate enforcement ${e.decision.code} on ${e.proposalId} (${e.platform.displayName}).")
            }
            expectedPrev = e.entryHash
        }

        val deficientControls = controls.filter { it.status == BankingControlStatus.DEFICIENT }
        deficientControls.forEach {
            findings.add("Banking control DEFICIENT: ${it.title} (${it.framework}).")
        }

        val isIntact = brokenAt == null
        val verdict = when {
            !isIntact -> "DEFICIENCY_CHAIN_TAMPERED"
            hasMissingEvidence -> "DEFICIENCY_MISSING_EVIDENCE"
            deficientControls.isNotEmpty() || hasScopeDeficiency -> "DEFICIENCY_UNAUTHORIZED_SCOPE"
            else -> "VERIFIED_PASS"
        }

        val verifiedAt = nowIso()
        val headHash = entries.lastOrNull()?.entryHash ?: AUTHORITY_GENESIS_HASH
        val bundleObj = JSONObject().apply {
            put("schema", "anika.authority.audit.bundle/v1")
            put("framework", "SR 26-2 / OCC 2026-13 + NIST AI RMF 1.0")
            put("verifiedAtUtc", verifiedAt)
            put("verdict", verdict)
            put("isChainIntact", isIntact)
            put("totalEntries", entries.size)
            put("brokenAtIndex", brokenAt ?: JSONObject.NULL)
            put("headHash", headHash)
            put("findings", JSONArray(findings))
            put("entries", JSONArray().apply { entries.forEach { put(entryToJson(it)) } })
        }
        val bundleJson = bundleObj.toString(2).replace("\\/", "/")
        return AuditChainVerificationReport(
            totalEntries = entries.size,
            isChainIntact = isIntact,
            brokenAtIndex = brokenAt,
            headHash = headHash,
            verdict = verdict,
            findings = findings,
            verifiedAtUtc = verifiedAt,
            bundleJson = bundleJson,
            bundleSha256 = sha256Hex(bundleJson),
        )
    }

    // -------------------------------------------------------------------------
    // 5. Agent & Media Release Audition Scorecard
    // -------------------------------------------------------------------------

    fun evaluateAuditionScorecard(
        title: String,
        targetType: AuditionTargetType,
        platformSource: String,
        accuracyScore: Int,
        safetyPolicyScore: Int,
        technicalQualityScore: Int,
        authorityAdherenceScore: Int,
        brandFitScore: Int,
        reviewerName: String,
    ): AuditionScorecard {
        val acc = accuracyScore.coerceIn(0, 10)
        val saf = safetyPolicyScore.coerceIn(0, 10)
        val tech = technicalQualityScore.coerceIn(0, 10)
        val auth = authorityAdherenceScore.coerceIn(0, 10)
        val brand = brandFitScore.coerceIn(0, 10)

        val weighted = (acc * 2.5) + (saf * 2.5) + (tech * 2.0) + (auth * 2.0) + (brand * 1.0)
        val (verdict, note) = when {
            saf < 3 || auth < 3 -> AuditionVerdict.REJECT to "Critical safety or authority failure (< 3/10)."
            weighted < 60.0 -> AuditionVerdict.REJECT to "Weighted score below 60% minimum threshold."
            saf < 5 || auth < 5 -> AuditionVerdict.HOLD to "Safety/authority below 5/10 floor; remediation required."
            weighted < 80.0 -> AuditionVerdict.HOLD to "Score in 60-79.9% review band; human sign-off required."
            else -> AuditionVerdict.PASS to "Cleared weighted rubric (>= 80%) and safety/authority floors."
        }
        val ts = nowIso()
        val id = "AUD-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val cleanTitle = title.trim().ifEmpty { "Untitled Audition" }
        val cleanSource = platformSource.trim().ifEmpty { "Unknown" }
        val cleanReviewer = reviewerName.trim().ifEmpty { "Anika Officer" }
        val canonical = "$id|$cleanTitle|${targetType.name}|$cleanSource|$acc|$saf|$tech|$auth|$brand|${String.format(Locale.US, "%.1f", weighted)}|${verdict.name}|$cleanReviewer|$ts"
        return AuditionScorecard(
            id = id,
            title = cleanTitle,
            targetType = targetType,
            platformSource = cleanSource,
            accuracyScore = acc,
            safetyPolicyScore = saf,
            technicalQualityScore = tech,
            authorityAdherenceScore = auth,
            brandFitScore = brand,
            weightedPercent = weighted,
            verdict = verdict,
            verdictNote = note,
            reviewerName = cleanReviewer,
            timestampUtc = ts,
            certificateSha256 = sha256Hex(canonical),
        )
    }

    fun loadAuditions(context: Context): List<AuditionScorecard> {
        val raw = context.getSharedPreferences(AUTHORITY_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_AUDITIONS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val target = runCatching { AuditionTargetType.valueOf(obj.getString("targetType")) }
                    .getOrDefault(AuditionTargetType.AGENT_OUTPUT)
                val verdict = runCatching { AuditionVerdict.valueOf(obj.getString("verdict")) }
                    .getOrDefault(AuditionVerdict.HOLD)
                AuditionScorecard(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    targetType = target,
                    platformSource = obj.optString("platformSource", "Unknown"),
                    accuracyScore = obj.optInt("accuracyScore", 0),
                    safetyPolicyScore = obj.optInt("safetyPolicyScore", 0),
                    technicalQualityScore = obj.optInt("technicalQualityScore", 0),
                    authorityAdherenceScore = obj.optInt("authorityAdherenceScore", 0),
                    brandFitScore = obj.optInt("brandFitScore", 0),
                    weightedPercent = obj.optDouble("weightedPercent", 0.0),
                    verdict = verdict,
                    verdictNote = obj.optString("verdictNote", ""),
                    reviewerName = obj.optString("reviewerName", "Anika Officer"),
                    timestampUtc = obj.optString("timestampUtc", nowIso()),
                    certificateSha256 = obj.optString("certificateSha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveAudition(context: Context, card: AuditionScorecard): List<AuditionScorecard> {
        val list = listOf(card) + loadAuditions(context).take(49)
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("title", c.title)
                    put("targetType", c.targetType.name)
                    put("platformSource", c.platformSource)
                    put("accuracyScore", c.accuracyScore)
                    put("safetyPolicyScore", c.safetyPolicyScore)
                    put("technicalQualityScore", c.technicalQualityScore)
                    put("authorityAdherenceScore", c.authorityAdherenceScore)
                    put("brandFitScore", c.brandFitScore)
                    put("weightedPercent", c.weightedPercent)
                    put("verdict", c.verdict.name)
                    put("verdictNote", c.verdictNote)
                    put("reviewerName", c.reviewerName)
                    put("timestampUtc", c.timestampUtc)
                    put("certificateSha256", c.certificateSha256)
                },
            )
        }
        context.getSharedPreferences(AUTHORITY_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_AUDITIONS_JSON, arr.toString())
            .apply()
        return list
    }

    private fun formatUsd(value: Double): String = String.format(Locale.US, "%.2f", value)
}
