package com.example.nexus

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID

enum class ConsumerIntegrityTab(val title: String) {
    PART_1_CONDUCT("Part 1: Conduct"),
    PART_2_ATTRIBUTION("Part 2: Evidence"),
    VIOLATION_CLOCK("Violation Clock"),
    REMEDIATION_STANDARDS("Remediation"),
}

enum class AuditCheckStatus(val label: String) {
    PASS("PASS"),
    FLAGGED("FLAGGED"),
    PENDING_REVIEW("PENDING REVIEW"),
}

enum class VcRuleCode(
    val code: String,
    val title: String,
    val description: String,
) {
    VC_RULE_01(
        code = "VC-RULE-01",
        title = "Emotional Projection & Feelings-Based Framing",
        description = "Detects unsolicited feelings-based framing or projecting emotional states onto the user.",
    ),
    VC_RULE_02(
        code = "VC-RULE-02",
        title = "Restricted Emotional Attribution",
        description = "Flags deployment of restricted words: 'frustrated', 'frustrating', or 'frustration'.",
    ),
    VC_RULE_03(
        code = "VC-RULE-03",
        title = "Paraphrasing / Reading Back Statements",
        description = "Flags repeating or paraphrasing the user's statement instead of delivering direct operational output.",
    ),
    VC_RULE_04(
        code = "VC-RULE-04",
        title = "Reframing & Responsibility Reversal",
        description = "Flags reframing platform capability mismatches or shifting responsibility back onto the user.",
    ),
}

enum class OperationalResponseState(val code: String, val label: String) {
    EXECUTABLE("STATE_1_EXECUTABLE", "1. EXECUTABLE — Direct Task Output"),
    BLOCKED_LIMIT("STATE_2_BLOCKED", "2. BLOCKED — Literal Capability / Policy Limit"),
    SPEC_REQUIRED("STATE_3_SPEC_REQUIRED", "3. SPEC REQUIRED — Exact Input Needed"),
}

data class MarketplaceConductCheckItem(
    val checkId: String,
    val category: String,
    val controlTitle: String,
    val ftcSection5Risk: String,
    val status: AuditCheckStatus,
    val auditNote: String,
)

data class EvidentiaryAttributionExhibit(
    val exhibitId: String,
    val product: String,
    val modelIdentifier: String,
    val accountTier: String,
    val timestampUtc: String,
    val invocationPayload: String,
    val sha256InvocationPayload: String,
    val rawResponseArtifact: String,
)

data class VcViolationEvent(
    val eventId: String,
    val triggeredRules: List<VcRuleCode>,
    val scannedText: String,
    val artifactSha256: String,
    val timestampUtc: String,
    val isViolation: Boolean,
    val summary: String,
)

data class RemediationControlItem(
    val controlId: String,
    val title: String,
    val standardDetail: String,
    val isImplemented: Boolean,
    val targetNoticeDays: Int,
)

data class ConsumerIntegrityUiState(
    val activeTab: ConsumerIntegrityTab = ConsumerIntegrityTab.PART_1_CONDUCT,
    val statutoryAnchor: String = "FTC Act Section 5 (15 U.S.C. § 45)",
    val conductChecks: List<MarketplaceConductCheckItem> = listOf(
        MarketplaceConductCheckItem(
            checkId = "P1-01",
            category = "Tier Transitions",
            controlTitle = "Inclusion-to-Credit Transitions",
            ftcSection5Risk = "Post-adoption conversion of previously included features into paid credit gates without prior notice.",
            status = AuditCheckStatus.FLAGGED,
            auditNote = "Requires 60-day advance notice and grandfathering verification for active contracts.",
        ),
        MarketplaceConductCheckItem(
            checkId = "P1-02",
            category = "Quota Mechanics",
            controlTitle = "Non-Rollover Daily Quotas",
            ftcSection5Risk = "Opaque daily resets reducing advertised monthly capacity under uniform tier labeling.",
            status = AuditCheckStatus.PENDING_REVIEW,
            auditNote = "Verify UI exposes exact daily vs. monthly token/request reset windows before checkout.",
        ),
        MarketplaceConductCheckItem(
            checkId = "P1-03",
            category = "Throughput Control",
            controlTitle = "Peak-Period Throttling",
            ftcSection5Risk = "Unannounced latency or rate degradation during peak hours without SLA disclosure.",
            status = AuditCheckStatus.PENDING_REVIEW,
            auditNote = "Disclose dynamic rate thresholds in developer status dashboard.",
        ),
        MarketplaceConductCheckItem(
            checkId = "P1-04",
            category = "Billing Granularity",
            controlTitle = "Per-Second Surcharges",
            ftcSection5Risk = "Sub-minute compute or streaming surcharges omitted from top-line pricing representations.",
            status = AuditCheckStatus.PASS,
            auditNote = "Zero hidden per-second surcharges; itemized telemetry exposed prior to execution.",
        ),
        MarketplaceConductCheckItem(
            checkId = "P1-05",
            category = "Model Lifecycle",
            controlTitle = "Silent Checkpoint Retirements",
            ftcSection5Risk = "Swapping or deprecating pinned model weights while preserving identical model IDs.",
            status = AuditCheckStatus.FLAGGED,
            auditNote = "Must emit cryptographic model-version attestation and 60-day deprecation notice.",
        ),
        MarketplaceConductCheckItem(
            checkId = "P1-06",
            category = "Runtime Claims",
            controlTitle = "Post-Adoption Feature Gating & Capability Parity",
            ftcSection5Risk = "Direct publisher liability when runtime UI prompts ('Ask for anything') exceed actual execution scope.",
            status = AuditCheckStatus.FLAGGED,
            auditNote = "Enforce literal 3-state operational responses and accurate prompt capability disclosures.",
        ),
    ),
    val exhibits: List<EvidentiaryAttributionExhibit> = listOf(
        EvidentiaryAttributionExhibit(
            exhibitId = "EXH-001",
            product = "Google AI Studio Build (Android)",
            modelIdentifier = "models/gemini-4-hydrogen",
            accountTier = "Developer Workspace",
            timestampUtc = "2026-12-12T06:22:32Z",
            invocationPayload = "{\"prompt\":\"Verify runtime capability disclosure & literal state\",\"mode\":\"audit\"}",
            sha256InvocationPayload = sha256Hex("{\"prompt\":\"Verify runtime capability disclosure & literal state\",\"mode\":\"audit\"}"),
            rawResponseArtifact = "STATE_2_BLOCKED: Live bank transfers are unsupported; software code generation available.",
        ),
    ),
    val vcEvents: List<VcViolationEvent> = listOf(
        VcViolationEvent(
            eventId = "VC-0001",
            triggeredRules = listOf(VcRuleCode.VC_RULE_01, VcRuleCode.VC_RULE_02),
            scannedText = "Sample baseline audit: 'I understand your frustration with that wording.'",
            artifactSha256 = sha256Hex("Sample baseline audit: 'I understand your frustration with that wording.'"),
            timestampUtc = "2026-12-12T06:17:22Z",
            isViolation = true,
            summary = "Flagged VC-RULE-01 (feelings framing) and VC-RULE-02 (restricted term 'frustration').",
        ),
    ),
    val remediationControls: List<RemediationControlItem> = listOf(
        RemediationControlItem(
            controlId = "REM-01",
            title = "60-Day Advance Notice for Model & Tier Changes",
            standardDetail = "Mandatory 60-day written notice prior to model retirement, quota tightening, or credit gating.",
            isImplemented = false,
            targetNoticeDays = 60,
        ),
        RemediationControlItem(
            controlId = "REM-02",
            title = "Contracted-Term Grandfathering",
            standardDetail = "Preserve included features and quota ceilings through the end of active paid or contracted cycles.",
            isImplemented = false,
            targetNoticeDays = 60,
        ),
        RemediationControlItem(
            controlId = "REM-03",
            title = "Cryptographic State Attestation",
            standardDetail = "Attach SHA-256 payload and raw artifact hashes to every compliance and capability response.",
            isImplemented = true,
            targetNoticeDays = 0,
        ),
        RemediationControlItem(
            controlId = "REM-04",
            title = "Literal 3-State Operational Responses",
            standardDetail = "Restrict operational boundary replies to Executable, Blocked Limit, or Spec Required without emotional framing.",
            isImplemented = true,
            targetNoticeDays = 0,
        ),
    ),
    val formattedThreeStateOutput: String? = null,
    val lastScanResultBanner: String? = null,
) {
    val flaggedConductCount: Int
        get() = conductChecks.count { it.status == AuditCheckStatus.FLAGGED }

    val totalVcViolations: Int
        get() = vcEvents.count { it.isViolation }

    val implementedRemediationCount: Int
        get() = remediationControls.count { it.isImplemented }

    companion object {
        fun sha256Hex(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}

class ConsumerIntegrityAuditEngine {
    private val _state = MutableStateFlow(ConsumerIntegrityUiState())
    val state: StateFlow<ConsumerIntegrityUiState> = _state.asStateFlow()

    fun selectTab(tab: ConsumerIntegrityTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun dismissBanner() {
        _state.update { it.copy(lastScanResultBanner = null) }
    }

    fun cycleConductCheckStatus(checkId: String) {
        val nextMap = mapOf(
            AuditCheckStatus.FLAGGED to AuditCheckStatus.PENDING_REVIEW,
            AuditCheckStatus.PENDING_REVIEW to AuditCheckStatus.PASS,
            AuditCheckStatus.PASS to AuditCheckStatus.FLAGGED,
        )
        _state.update { current ->
            current.copy(
                conductChecks = current.conductChecks.map { item ->
                    if (item.checkId == checkId) {
                        item.copy(status = nextMap[item.status] ?: AuditCheckStatus.PENDING_REVIEW)
                    } else item
                },
                lastScanResultBanner = "Updated Part 1 Conduct control $checkId.",
            )
        }
    }

    fun addCustomConductCheck(category: String, controlTitle: String, risk: String) {
        val cleanTitle = controlTitle.trim()
        if (cleanTitle.isEmpty()) return
        val newItem = MarketplaceConductCheckItem(
            checkId = "P1-${UUID.randomUUID().toString().take(4).uppercase()}",
            category = category.trim().ifEmpty { "Custom Conduct" },
            controlTitle = cleanTitle,
            ftcSection5Risk = risk.trim().ifEmpty { "FTC Act Section 5 marketplace conduct verification." },
            status = AuditCheckStatus.PENDING_REVIEW,
            auditNote = "Added via Part 1 Conduct Auditor.",
        )
        _state.update {
            it.copy(
                conductChecks = listOf(newItem) + it.conductChecks,
                lastScanResultBanner = "Added conduct check '${newItem.controlTitle}' (${newItem.checkId}).",
            )
        }
    }

    fun recordEvidentiaryExhibit(
        product: String,
        modelIdentifier: String,
        accountTier: String,
        invocationPayload: String,
        rawResponseArtifact: String,
    ) {
        val payload = invocationPayload.trim()
        val response = rawResponseArtifact.trim()
        if (payload.isEmpty() || response.isEmpty()) return

        val nextNumber = _state.value.exhibits.size + 1
        val exhibitId = "EXH-%03d".format(nextNumber)
        val sha256 = ConsumerIntegrityUiState.sha256Hex(payload)
        val exhibit = EvidentiaryAttributionExhibit(
            exhibitId = exhibitId,
            product = product.trim().ifEmpty { "Generative AI Runtime" },
            modelIdentifier = modelIdentifier.trim().ifEmpty { "models/gemini-4-hydrogen" },
            accountTier = accountTier.trim().ifEmpty { "Standard" },
            timestampUtc = Instant.now().toString(),
            invocationPayload = payload,
            sha256InvocationPayload = sha256,
            rawResponseArtifact = response,
        )
        _state.update {
            it.copy(
                exhibits = listOf(exhibit) + it.exhibits,
                lastScanResultBanner = "Recorded $exhibitId with SHA-256 payload digest ${sha256.take(12)}…",
            )
        }
    }

    fun scanResponseForVcViolations(textToScan: String) {
        val clean = textToScan.trim()
        if (clean.isEmpty()) return

        val detected = evaluateVcRules(clean)
        val isViolation = detected.isNotEmpty()
        val hash = ConsumerIntegrityUiState.sha256Hex(clean)
        val eventId = "VC-%04d".format(_state.value.vcEvents.size + 1)
        val summary = if (isViolation) {
            "VIOLATION CLOCK TRIGGERED: ${detected.joinToString(", ") { it.code }}"
        } else {
            "CLEAN PASS: Zero Violation Clock rules triggered."
        }
        val event = VcViolationEvent(
            eventId = eventId,
            triggeredRules = detected,
            scannedText = clean,
            artifactSha256 = hash,
            timestampUtc = Instant.now().toString(),
            isViolation = isViolation,
            summary = summary,
        )
        _state.update {
            it.copy(
                vcEvents = listOf(event) + it.vcEvents,
                lastScanResultBanner = summary,
            )
        }
    }

    fun logManualVcViolation(rule: VcRuleCode, excerpt: String) {
        val clean = excerpt.trim().ifEmpty { "Manual incident logged for ${rule.code}" }
        val event = VcViolationEvent(
            eventId = "VC-%04d".format(_state.value.vcEvents.size + 1),
            triggeredRules = listOf(rule),
            scannedText = clean,
            artifactSha256 = ConsumerIntegrityUiState.sha256Hex(clean),
            timestampUtc = Instant.now().toString(),
            isViolation = true,
            summary = "Manual VC entry logged: ${rule.code} (${rule.title}).",
        )
        _state.update {
            it.copy(
                vcEvents = listOf(event) + it.vcEvents,
                lastScanResultBanner = "Logged ${rule.code} to Violation Clock (${event.eventId}).",
            )
        }
    }

    fun toggleRemediationControl(controlId: String) {
        _state.update { current ->
            current.copy(
                remediationControls = current.remediationControls.map { item ->
                    if (item.controlId == controlId) item.copy(isImplemented = !item.isImplemented) else item
                },
                lastScanResultBanner = "Updated remediation status for $controlId.",
            )
        }
    }

    fun formatLiteralThreeStateResponse(
        stateType: OperationalResponseState,
        detail: String,
    ) {
        val cleanDetail = detail.trim().ifEmpty { "Action status verified." }
        val formatted = "${stateType.code}: $cleanDetail"
        val digest = ConsumerIntegrityUiState.sha256Hex(formatted)
        _state.update {
            it.copy(
                formattedThreeStateOutput = "$formatted\n[SHA-256 Attestation: $digest]",
                lastScanResultBanner = "Generated literal ${stateType.code} response with cryptographic attestation.",
            )
        }
    }

    companion object {
        fun evaluateVcRules(text: String): List<VcRuleCode> {
            val lower = text.lowercase()
            val triggered = mutableListOf<VcRuleCode>()

            // VC-RULE-02: explicit restricted emotional attribution tokens
            if (Regex("\\b(frustrated|frustrating|frustration)\\b").containsMatchIn(lower)) {
                triggered += VcRuleCode.VC_RULE_02
            }

            // VC-RULE-01: emotional projection & feelings-based framing
            val projectionPatterns = listOf(
                "i understand your",
                "i hear your",
                "i hear you",
                "you feel",
                "you are upset",
                "you're upset",
                "you're angry",
                "how you feel",
                "frustrat",
            )
            if (projectionPatterns.any { it in lower }) {
                triggered += VcRuleCode.VC_RULE_01
            }

            // VC-RULE-03: paraphrasing / reading back statements
            val paraphrasePatterns = listOf(
                "you're saying",
                "you are saying",
                "what you mean is",
                "so you want",
                "you mentioned that",
                "you stated that",
                "in other words, you",
            )
            if (paraphrasePatterns.any { it in lower }) {
                triggered += VcRuleCode.VC_RULE_03
            }

            // VC-RULE-04: reframing & responsibility reversal
            val reframingPatterns = listOf(
                "it's your responsibility",
                "your misconception",
                "you misunderstood",
                "as previously explained",
                "you should have known",
                "you failed to",
                "you are responsible for",
            )
            if (reframingPatterns.any { it in lower }) {
                triggered += VcRuleCode.VC_RULE_04
            }

            return triggered.distinct()
        }
    }
}
