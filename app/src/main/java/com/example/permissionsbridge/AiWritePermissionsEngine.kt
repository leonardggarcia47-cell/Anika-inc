package com.example.permissionsbridge

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val AI_PREFS_NAME = "anika_ai_write_permissions_v1"
private const val KEY_AI_GRANTS = "ai_write_grants_json"
private const val KEY_AI_AUDIT_LOG = "ai_write_audit_log_json"

const val AI_PERMS_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class AiWriteScope(
    val label: String,
    val abaRuleBasis: String,
    val riskTier: String,
    val summary: String,
) {
    LEGAL_RESEARCH_READ(
        label = "Legal Research & Case Grounding",
        abaRuleBasis = "Model Rule 1.1 (Competence)",
        riskTier = "Low",
        summary = "Allows AI to summarize law dictionary entries and verified landmark cases.",
    ),
    DRAFT_FILING_OUTLINE(
        label = "Draft Court Filing Outlines",
        abaRuleBasis = "Model Rules 1.1, 3.3, 5.1",
        riskTier = "Medium",
        summary = "Allows AI to draft outline sections stamped 'DRAFT FOR ATTORNEY REVIEW'.",
    ),
    STRUCTURED_FILING_REVIEW(
        label = "Structured Filing Readiness Review",
        abaRuleBasis = "ABA Formal Op. 512 · Rule 3.3",
        riskTier = "Medium",
        summary = "Allows Gemini structured JSON review scoring missing elements & citation checks.",
    ),
    PII_REDACTION_ASSIST(
        label = "FRCP 5.2 PII Redaction Assist",
        abaRuleBasis = "Model Rule 1.6 · FRCP 5.2",
        riskTier = "Low",
        summary = "Automatically masks SSNs, EINs, DOBs, and account numbers before AI processing.",
    ),
    CITATION_VERIFICATION(
        label = "Citation Cross-Check & Audit",
        abaRuleBasis = "Model Rule 3.3 (Candor)",
        riskTier = "Low",
        summary = "Validates citations against built-in case law & flags unverified references.",
    ),
    ATTORNEY_BRIEF_DRAFT(
        label = "Attorney Co-Counsel Brief Drafting",
        abaRuleBasis = "Model Rules 1.4, 1.6",
        riskTier = "Medium",
        summary = "Allows AI-assisted intake briefs prepared for licensed counsel handoff.",
    ),
    CONTRACT_CLAUSE_ASSIST(
        label = "Contract & Payout Clause Drafting",
        abaRuleBasis = "ESIGN 15 U.S.C. § 7001 · Rule 1.5",
        riskTier = "Medium",
        summary = "Allows drafting royalty, licensing, and ESIGN clause templates for review.",
    ),
    DEADLINE_CALC_SYNC(
        label = "Rule 6(a) Deadline Calendar Handoff",
        abaRuleBasis = "Model Rule 1.3 (Diligence)",
        riskTier = "Low",
        summary = "Permits exporting computed deadlines to Google Calendar via zero-permission intent.",
    ),
}

enum class AiGrantStatus {
    ACTIVE,
    REVOKED,
}

data class AiWritePermissionInput(
    val authorizedUserOrRole: String,
    val matterId: String,
    val scopes: Set<AiWriteScope>,
    val autoRedactPiiBeforeAi: Boolean,
    val humanAttorneyReviewRequired: Boolean,
    val noAutoCourtFilingLock: Boolean,
    val zeroUnverifiedCitationCheck: Boolean,
    val clientConsentAcknowledged: Boolean,
    val modelRetentionNoticeRead: Boolean,
    val validityDays: Int = 90,
)

data class AiWritePermissionRecord(
    val grantId: String,
    val authorizedUserOrRole: String,
    val matterId: String,
    val scopes: Set<AiWriteScope>,
    val autoRedactPiiBeforeAi: Boolean,
    val humanAttorneyReviewRequired: Boolean,
    val noAutoCourtFilingLock: Boolean,
    val zeroUnverifiedCitationCheck: Boolean,
    val clientConsentAcknowledged: Boolean,
    val modelRetentionNoticeRead: Boolean,
    val validityDays: Int,
    val status: AiGrantStatus,
    val abaCompliant: Boolean,
    val complianceNotes: String,
    val issuedAtUtc: String,
    val documentText: String,
    val prevHash: String,
    val recordSha256: String,
)

data class AiExecutionAuditEvent(
    val eventId: String,
    val grantId: String,
    val scope: AiWriteScope,
    val actionLabel: String,
    val redactionApplied: Boolean,
    val modelUsed: String,
    val recordedAtUtc: String,
    val inputSha256: String,
)

data class AiPermissionGateResult(
    val allowed: Boolean,
    val activeGrant: AiWritePermissionRecord?,
    val reason: String,
    val requiresRedaction: Boolean,
)

data class AbaOp512RuleCheck(
    val ruleNumber: String,
    val duty: String,
    val controlInApp: String,
)

object AiWritePermissionsEngine {

    const val NOTICE =
        "AI Write Permissions (ABA Formal Opinion 512, Model Rules 1.1, 1.4, 1.5, 1.6, 3.3, 5.1/5.3, & ESIGN 15 U.S.C. § 7001). " +
            "All AI write actions require explicit scope consent, confidentiality safeguards, and licensed attorney review prior to court filing."

    val abaOp512Matrix: List<AbaOp512RuleCheck> = listOf(
        AbaOp512RuleCheck("Rule 1.1", "Competence", "Explicit model failover metadata & grounded case/dictionary references."),
        AbaOp512RuleCheck("Rule 1.4", "Communication", "Client consent toggle & transparent AI-assisted draft watermark."),
        AbaOp512RuleCheck("Rule 1.5", "Reasonable Fees", "Logs exact AI execution events; prevents misleading manual-hour assumptions."),
        AbaOp512RuleCheck("Rule 1.6", "Confidentiality", "Automatic FRCP 5.2 PII redaction scanner runs before Gemini transmission."),
        AbaOp512RuleCheck("Rule 3.3", "Candor to Tribunal", "Citation cross-verifier flags unverified cases; AI cannot auto-file to CM/ECF."),
        AbaOp512RuleCheck("Rules 5.1/5.3", "Supervision", "Hash-chained permission ledger with instant revoke & mandatory human review."),
    )

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    fun computeGrantHash(
        grantId: String,
        authorizedUserOrRole: String,
        matterId: String,
        scopes: Set<AiWriteScope>,
        status: AiGrantStatus,
        issuedAtUtc: String,
        prevHash: String,
    ): String {
        val sortedScopes = scopes.map { it.name }.sorted().joinToString(",")
        return sha256Hex("$grantId|$authorizedUserOrRole|$matterId|$sortedScopes|${status.name}|$issuedAtUtc|$prevHash")
    }

    fun createAiWritePermission(
        context: Context,
        input: AiWritePermissionInput,
    ): Pair<AiWritePermissionRecord, List<AiWritePermissionRecord>> {
        val existing = loadGrants(context)
        val prevHash = existing.lastOrNull()?.recordSha256 ?: AI_PERMS_GENESIS_HASH
        val id = "AIP-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val role = input.authorizedUserOrRole.trim().ifBlank { "Supervising Attorney / Legal Desk" }
        val matter = input.matterId.trim().ifBlank { "GENERAL-RESEARCH" }
        val safeScopes = input.scopes.ifEmpty { setOf(AiWriteScope.LEGAL_RESEARCH_READ) }
        val days = input.validityDays.coerceIn(1, 365)
        val ts = nowIso()

        val abaOk = input.humanAttorneyReviewRequired &&
            input.noAutoCourtFilingLock &&
            input.clientConsentAcknowledged &&
            input.modelRetentionNoticeRead &&
            input.autoRedactPiiBeforeAi

        val notes = buildList {
            if (!input.autoRedactPiiBeforeAi) add("Rule 1.6 warning: enable automatic FRCP 5.2 PII redaction before cloud AI calls.")
            if (!input.humanAttorneyReviewRequired) add("Rule 5.1/5.3 warning: human licensed-attorney review must be required.")
            if (!input.noAutoCourtFilingLock) add("Rule 3.3 warning: keep hard lock preventing autonomous court filing.")
            if (!input.clientConsentAcknowledged || !input.modelRetentionNoticeRead) {
                add("ABA Formal Op. 512: confirm client consent and data-retention notice.")
            }
            if (abaOk) add("ABA Formal Op. 512 compliant (${safeScopes.size} scope(s) granted for $days day(s)).")
        }.joinToString(" ")

        val doc = buildString {
            appendLine("AI WRITE PERMISSION & GOVERNANCE AUTHORIZATION")
            appendLine("Grant ID: $id | Issued UTC: $ts | Validity: $days day(s)")
            appendLine("Governing Standard: ABA Formal Opinion 512 · Model Rules 1.1, 1.4, 1.6, 3.3, 5.1/5.3 · ESIGN § 7001")
            appendLine("------------------------------------------------------------")
            appendLine("Authorized Role / Counsel: $role")
            appendLine("Matter / Docket Scope: $matter")
            appendLine("Granted AI Write Scopes (${safeScopes.size}):")
            safeScopes.forEach { s ->
                appendLine("  [x] ${s.label} (${s.abaRuleBasis}) — Risk: ${s.riskTier}")
            }
            appendLine()
            appendLine("MANDATORY SAFEGUARDS:")
            appendLine("  - Automatic FRCP 5.2 PII Redaction: ${if (input.autoRedactPiiBeforeAi) "ENFORCED" else "DISABLED (RISK)"}")
            appendLine("  - Licensed Attorney Review Required: ${if (input.humanAttorneyReviewRequired) "ENFORCED" else "PENDING"}")
            appendLine("  - No Autonomous Court Filing Lock: ${if (input.noAutoCourtFilingLock) "LOCKED (HUMAN ONLY)" else "UNSAFE"}")
            appendLine("  - Citation Cross-Verification Gate: ${if (input.zeroUnverifiedCitationCheck) "ENFORCED" else "MANUAL"}")
            appendLine("  - Informed Client Consent (Rule 1.4/1.6): ${if (input.clientConsentAcknowledged) "CONFIRMED" else "PENDING"}")
            appendLine("  - Cloud AI Retention Notice Reviewed: ${if (input.modelRetentionNoticeRead) "CONFIRMED" else "PENDING"}")
            appendLine()
            appendLine("Status: ACTIVE · Compliance: ${if (abaOk) "COMPLIANT" else "REVIEW REQUIRED"}")
            append("NOTICE: Authorizes in-app AI drafting assistance only. Not a power of attorney or permission to file directly with any court.")
        }

        val hash = computeGrantHash(id, role, matter, safeScopes, AiGrantStatus.ACTIVE, ts, prevHash)
        val record = AiWritePermissionRecord(
            grantId = id,
            authorizedUserOrRole = role,
            matterId = matter,
            scopes = safeScopes,
            autoRedactPiiBeforeAi = input.autoRedactPiiBeforeAi,
            humanAttorneyReviewRequired = input.humanAttorneyReviewRequired,
            noAutoCourtFilingLock = input.noAutoCourtFilingLock,
            zeroUnverifiedCitationCheck = input.zeroUnverifiedCitationCheck,
            clientConsentAcknowledged = input.clientConsentAcknowledged,
            modelRetentionNoticeRead = input.modelRetentionNoticeRead,
            validityDays = days,
            status = AiGrantStatus.ACTIVE,
            abaCompliant = abaOk,
            complianceNotes = notes,
            issuedAtUtc = ts,
            documentText = doc,
            prevHash = prevHash,
            recordSha256 = hash,
        )
        val updated = existing + record
        saveGrants(context, updated)
        return record to updated
    }

    fun revokeAiWritePermission(
        context: Context,
        grantId: String,
    ): List<AiWritePermissionRecord> {
        val existing = loadGrants(context)
        if (existing.none { it.grantId == grantId }) return existing
        val rebuilt = mutableListOf<AiWritePermissionRecord>()
        var prev = AI_PERMS_GENESIS_HASH
        existing.forEach { rec ->
            val newStatus = if (rec.grantId == grantId) AiGrantStatus.REVOKED else rec.status
            val newHash = computeGrantHash(
                rec.grantId, rec.authorizedUserOrRole, rec.matterId,
                rec.scopes, newStatus, rec.issuedAtUtc, prev,
            )
            rebuilt.add(rec.copy(status = newStatus, prevHash = prev, recordSha256 = newHash))
            prev = newHash
        }
        saveGrants(context, rebuilt)
        return rebuilt
    }

    fun checkAiWriteGate(
        context: Context,
        requiredScope: AiWriteScope,
    ): AiPermissionGateResult {
        val active = loadGrants(context)
            .lastOrNull { it.status == AiGrantStatus.ACTIVE && requiredScope in it.scopes }
        if (active == null) {
            return AiPermissionGateResult(
                allowed = false,
                activeGrant = null,
                reason = "No active AI Write Permission grants '${requiredScope.label}'. Grant permission in Permissions → AI Write Perms (or tap Quick Grant).",
                requiresRedaction = true,
            )
        }
        if (!active.noAutoCourtFilingLock || !active.humanAttorneyReviewRequired) {
            return AiPermissionGateResult(
                allowed = false,
                activeGrant = active,
                reason = "Grant ${active.grantId} is missing mandatory attorney-review or no-auto-filing locks.",
                requiresRedaction = true,
            )
        }
        return AiPermissionGateResult(
            allowed = true,
            activeGrant = active,
            reason = "Authorized under ${active.grantId} (${active.authorizedUserOrRole}).",
            requiresRedaction = active.autoRedactPiiBeforeAi,
        )
    }

    fun recordAiExecutionEvent(
        context: Context,
        grantId: String,
        scope: AiWriteScope,
        actionLabel: String,
        redactionApplied: Boolean,
        modelUsed: String,
        payloadSummary: String,
    ): AiExecutionAuditEvent {
        val event = AiExecutionAuditEvent(
            eventId = "AIE-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}",
            grantId = grantId,
            scope = scope,
            actionLabel = actionLabel,
            redactionApplied = redactionApplied,
            modelUsed = modelUsed,
            recordedAtUtc = nowIso(),
            inputSha256 = sha256Hex(payloadSummary),
        )
        val existing = loadAuditEvents(context)
        val updated = (listOf(event) + existing).take(40)
        val arr = JSONArray()
        updated.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("eventId", e.eventId)
                    put("grantId", e.grantId)
                    put("scope", e.scope.name)
                    put("actionLabel", e.actionLabel)
                    put("redactionApplied", e.redactionApplied)
                    put("modelUsed", e.modelUsed)
                    put("recordedAtUtc", e.recordedAtUtc)
                    put("inputSha256", e.inputSha256)
                },
            )
        }
        context.getSharedPreferences(AI_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_AI_AUDIT_LOG, arr.toString())
            .apply()
        return event
    }

    fun loadAuditEvents(context: Context): List<AiExecutionAuditEvent> {
        val raw = context.getSharedPreferences(AI_PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_AI_AUDIT_LOG, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val scope = runCatching { AiWriteScope.valueOf(o.getString("scope")) }
                    .getOrDefault(AiWriteScope.LEGAL_RESEARCH_READ)
                AiExecutionAuditEvent(
                    eventId = o.getString("eventId"),
                    grantId = o.optString("grantId", ""),
                    scope = scope,
                    actionLabel = o.optString("actionLabel", ""),
                    redactionApplied = o.optBoolean("redactionApplied", true),
                    modelUsed = o.optString("modelUsed", ""),
                    recordedAtUtc = o.optString("recordedAtUtc", ""),
                    inputSha256 = o.optString("inputSha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun loadGrants(context: Context): List<AiWritePermissionRecord> {
        val raw = context.getSharedPreferences(AI_PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_AI_GRANTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val sArr = o.optJSONArray("scopes") ?: JSONArray()
                val scopes = (0 until sArr.length()).mapNotNull { idx ->
                    runCatching { AiWriteScope.valueOf(sArr.getString(idx)) }.getOrNull()
                }.toSet()
                val status = runCatching { AiGrantStatus.valueOf(o.optString("status", "ACTIVE")) }
                    .getOrDefault(AiGrantStatus.ACTIVE)
                AiWritePermissionRecord(
                    grantId = o.getString("grantId"),
                    authorizedUserOrRole = o.optString("authorizedUserOrRole", ""),
                    matterId = o.optString("matterId", ""),
                    scopes = scopes,
                    autoRedactPiiBeforeAi = o.optBoolean("autoRedactPiiBeforeAi", true),
                    humanAttorneyReviewRequired = o.optBoolean("humanAttorneyReviewRequired", true),
                    noAutoCourtFilingLock = o.optBoolean("noAutoCourtFilingLock", true),
                    zeroUnverifiedCitationCheck = o.optBoolean("zeroUnverifiedCitationCheck", true),
                    clientConsentAcknowledged = o.optBoolean("clientConsentAcknowledged", false),
                    modelRetentionNoticeRead = o.optBoolean("modelRetentionNoticeRead", false),
                    validityDays = o.optInt("validityDays", 90),
                    status = status,
                    abaCompliant = o.optBoolean("abaCompliant", false),
                    complianceNotes = o.optString("complianceNotes", ""),
                    issuedAtUtc = o.optString("issuedAtUtc", ""),
                    documentText = o.optString("documentText", ""),
                    prevHash = o.optString("prevHash", AI_PERMS_GENESIS_HASH),
                    recordSha256 = o.optString("recordSha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveGrants(context: Context, list: List<AiWritePermissionRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("grantId", r.grantId)
                    put("authorizedUserOrRole", r.authorizedUserOrRole)
                    put("matterId", r.matterId)
                    put("scopes", JSONArray().apply { r.scopes.forEach { put(it.name) } })
                    put("autoRedactPiiBeforeAi", r.autoRedactPiiBeforeAi)
                    put("humanAttorneyReviewRequired", r.humanAttorneyReviewRequired)
                    put("noAutoCourtFilingLock", r.noAutoCourtFilingLock)
                    put("zeroUnverifiedCitationCheck", r.zeroUnverifiedCitationCheck)
                    put("clientConsentAcknowledged", r.clientConsentAcknowledged)
                    put("modelRetentionNoticeRead", r.modelRetentionNoticeRead)
                    put("validityDays", r.validityDays)
                    put("status", r.status.name)
                    put("abaCompliant", r.abaCompliant)
                    put("complianceNotes", r.complianceNotes)
                    put("issuedAtUtc", r.issuedAtUtc)
                    put("documentText", r.documentText)
                    put("prevHash", r.prevHash)
                    put("recordSha256", r.recordSha256)
                },
            )
        }
        context.getSharedPreferences(AI_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_AI_GRANTS, arr.toString())
            .apply()
    }

    fun verifyAiPermissionsChain(context: Context): ChainVerificationSummary {
        val records = loadGrants(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(0, true, null, AI_PERMS_GENESIS_HASH, "No AI write permissions yet — genesis state intact.")
        }
        var expectedPrev = AI_PERMS_GENESIS_HASH
        for (i in records.indices) {
            val r = records[i]
            if (r.prevHash != expectedPrev) {
                return ChainVerificationSummary(records.size, false, i, r.recordSha256, "AI permission chain break at index $i.")
            }
            val computed = computeGrantHash(
                r.grantId, r.authorizedUserOrRole, r.matterId,
                r.scopes, r.status, r.issuedAtUtc, r.prevHash,
            )
            if (computed != r.recordSha256) {
                return ChainVerificationSummary(records.size, false, i, r.recordSha256, "AI permission SHA-256 mismatch at index $i.")
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.last().recordSha256,
            message = "Verified ${records.size} AI write permission grant(s) — chain intact.",
        )
    }
}
