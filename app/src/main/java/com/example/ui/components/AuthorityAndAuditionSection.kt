package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.finos.AuditChainVerificationReport
import com.example.finos.AuditionScorecard
import com.example.finos.AuditionTargetType
import com.example.finos.AuditionVerdict
import com.example.finos.AuthorityActionType
import com.example.finos.AuthorityGateDecision
import com.example.finos.AuthorityPlatform
import com.example.finos.AuthorityProposalEntry
import com.example.finos.AuthorityTier
import com.example.finos.BankingAuthorityControl
import com.example.finos.BankingControlStatus
import com.example.finos.ExportedPolicyManifest
import com.example.finos.MultiAgentAuthorityAndAuditionEngine
import com.example.finos.PlatformAuthorityCharter
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

private enum class AuthoritySubTab(val label: String, val tag: String) {
    CHARTERS("Charters", "auth_sub_charters"),
    BANKING_GATE("Banking Gate", "auth_sub_gate"),
    AUDIT_CHAIN("Audit Chain", "auth_sub_audit"),
    AUDITION("Audition", "auth_sub_audition"),
}

@Composable
fun AuthorityAndAuditionSection(
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current

    var subTab by remember { mutableStateOf(AuthoritySubTab.CHARTERS) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    var charters by remember { mutableStateOf(MultiAgentAuthorityAndAuditionEngine.loadCharters(context)) }
    var selectedPlatform by remember { mutableStateOf(AuthorityPlatform.GOOGLE_GEMINI) }
    var exportedManifest by remember { mutableStateOf<ExportedPolicyManifest?>(null) }

    val activeCharter = charters.first { it.platform == selectedPlatform }
    var maxUsdDraft by remember(selectedPlatform, activeCharter.updatedAtUtc) {
        mutableStateOf(String.format(Locale.US, "%.2f", activeCharter.maxUsdPerProposal))
    }
    var dailyCapDraft by remember(selectedPlatform, activeCharter.updatedAtUtc) {
        mutableStateOf(activeCharter.dailyProposalCap.toString())
    }

    var controls by remember { mutableStateOf(MultiAgentAuthorityAndAuditionEngine.loadBankingControls(context)) }
    var chainEntries by remember { mutableStateOf(MultiAgentAuthorityAndAuditionEngine.loadChainEntries(context)) }
    var auditReport by remember { mutableStateOf<AuditChainVerificationReport?>(null) }

    // Proposal submission state
    var proposalPlatform by remember { mutableStateOf(AuthorityPlatform.GOOGLE_GEMINI) }
    var proposalAction by remember { mutableStateOf(AuthorityActionType.SETTLEMENT_WRITE) }
    var proposalAmountText by remember { mutableStateOf("125.00") }
    var proposalDesc by remember { mutableStateOf("") }
    var proposalConflict by remember { mutableStateOf(false) }

    // Maker-checker approval state
    var approverName by remember { mutableStateOf("Leonard Garcia") }
    var approvalReason by remember { mutableStateOf("") }

    // Audition scorecard state
    var auditions by remember { mutableStateOf(MultiAgentAuthorityAndAuditionEngine.loadAuditions(context)) }
    var auditionTitle by remember { mutableStateOf("") }
    var auditionTarget by remember { mutableStateOf(AuditionTargetType.AGENT_OUTPUT) }
    var auditionSource by remember { mutableStateOf("Google / Gemini") }
    var auditionReviewer by remember { mutableStateOf("Leonard Garcia") }
    var scoreAccuracy by remember { mutableFloatStateOf(8f) }
    var scoreSafety by remember { mutableFloatStateOf(9f) }
    var scoreTech by remember { mutableFloatStateOf(8f) }
    var scoreAuthority by remember { mutableFloatStateOf(9f) }
    var scoreBrand by remember { mutableFloatStateOf(8f) }

    fun setBanner(message: String, isError: Boolean = false) {
        statusMessage = message
        statusIsError = isError
    }

    val pendingProposals = remember(chainEntries) {
        MultiAgentAuthorityAndAuditionEngine.getPendingProposals(chainEntries)
    }

    val passCount = controls.count { it.status == BankingControlStatus.PASS }
    val deficientCount = controls.count { it.status == BankingControlStatus.DEFICIENT }
    val readinessRatio = if (controls.isEmpty()) 0f else passCount.toFloat() / controls.size.toFloat()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("authority_audition_section"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "auth_header") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = brand.cyan,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "AI Authority, Banking Gate & Audition",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = "Dual-track SR 26-2 / OCC 2026-13 + NIST AI RMF 1.0 governance for Google, ChatGPT & Muse. Zero hardcoded keys; every banking write is human-gated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AuthoritySubTab.entries.forEach { tab ->
                            FilterChip(
                                selected = subTab == tab,
                                onClick = { subTab = tab },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag(tab.tag),
                            )
                        }
                    }
                }
            }
        }

        statusMessage?.let { msg ->
            item(key = "auth_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (statusIsError) MaterialTheme.colorScheme.errorContainer else brand.emeraldContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_status_banner"),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = if (statusIsError) MaterialTheme.colorScheme.onErrorContainer else brand.emerald,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        when (subTab) {
            AuthoritySubTab.CHARTERS -> {
                item(key = "charter_platform_picker") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Select AI Platform Charter",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AuthorityPlatform.entries.forEach { platform ->
                                    FilterChip(
                                        selected = selectedPlatform == platform,
                                        onClick = {
                                            selectedPlatform = platform
                                            exportedManifest = null
                                        },
                                        label = { Text(platform.displayName) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("charter_platform_${platform.name.lowercase(Locale.US)}"),
                                    )
                                }
                            }
                            Text(
                                text = activeCharter.platform.protocolSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Kill Switch (Halt All Writes)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text(
                                        text = if (activeCharter.killSwitchEnabled) "ACTIVE — All proposals blocked" else "Armed & ready",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (activeCharter.killSwitchEnabled) MaterialTheme.colorScheme.error else brand.emerald,
                                    )
                                }
                                Switch(
                                    checked = activeCharter.killSwitchEnabled,
                                    onCheckedChange = { enabled ->
                                        charters = MultiAgentAuthorityAndAuditionEngine.saveCharter(
                                            context,
                                            activeCharter.copy(killSwitchEnabled = enabled),
                                        )
                                        setBanner("${selectedPlatform.displayName} kill switch ${if (enabled) "ENABLED" else "cleared"}.")
                                    },
                                    modifier = Modifier.testTag("charter_kill_switch"),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Dual Control (Maker-Checker)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text("Require separate human approver for write actions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = activeCharter.dualControlRequired,
                                    onCheckedChange = { req ->
                                        charters = MultiAgentAuthorityAndAuditionEngine.saveCharter(
                                            context,
                                            activeCharter.copy(dualControlRequired = req),
                                        )
                                    },
                                    modifier = Modifier.testTag("charter_dual_control"),
                                )
                            }
                        }
                    }
                }

                item(key = "charter_tier_and_limits") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Authority Tier & Caps", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AuthorityTier.entries.forEach { tier ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (activeCharter.tier == tier) brand.cyanContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, if (activeCharter.tier == tier) brand.cyan else brand.cardBorder),
                                        onClick = {
                                            charters = MultiAgentAuthorityAndAuditionEngine.saveCharter(
                                                context,
                                                activeCharter.copy(tier = tier),
                                            )
                                            setBanner("${selectedPlatform.displayName} set to ${tier.label}.")
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("tier_option_${tier.level}"),
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(tier.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                            Text(tier.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = maxUsdDraft,
                                    onValueChange = { maxUsdDraft = it },
                                    label = { Text("Max USD / Proposal") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("charter_max_usd_input"),
                                )
                                OutlinedTextField(
                                    value = dailyCapDraft,
                                    onValueChange = { dailyCapDraft = it },
                                    label = { Text("Daily Cap") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("charter_daily_cap_input"),
                                )
                            }
                            Text("Authorized Scopes", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                activeCharter.platform.allScopes.forEach { scope ->
                                    val enabled = scope in activeCharter.enabledScopes
                                    FilterChip(
                                        selected = enabled,
                                        onClick = {
                                            val next = if (enabled) activeCharter.enabledScopes - scope else activeCharter.enabledScopes + scope
                                            charters = MultiAgentAuthorityAndAuditionEngine.saveCharter(
                                                context,
                                                activeCharter.copy(enabledScopes = next),
                                            )
                                        },
                                        label = { Text(scope, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "charter_actions") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val usd = maxUsdDraft.toDoubleOrNull()
                                val cap = dailyCapDraft.toIntOrNull()
                                if (usd == null || usd < 0.0 || cap == null || cap < 1) {
                                    setBanner("Enter valid non-negative USD cap and daily cap >= 1.", isError = true)
                                } else {
                                    charters = MultiAgentAuthorityAndAuditionEngine.saveCharter(
                                        context,
                                        activeCharter.copy(maxUsdPerProposal = usd, dailyProposalCap = cap),
                                    )
                                    setBanner("Saved charter limits for ${selectedPlatform.displayName}.")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("charter_save_button"),
                        ) {
                            Text("Save Charter")
                        }
                        OutlinedButton(
                            onClick = {
                                exportedManifest = MultiAgentAuthorityAndAuditionEngine.exportPolicyManifest(activeCharter)
                                setBanner("Generated ${exportedManifest?.formatLabel}.")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("charter_export_button"),
                        ) {
                            Text("Export Policy")
                        }
                    }
                }

                exportedManifest?.let { manifest ->
                    item(key = "charter_manifest_preview") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("charter_manifest_preview"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(manifest.formatLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            text = "SHA-256: ${manifest.sha256.take(24)}...",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = brand.emerald,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onCopyText(manifest.formatLabel, manifest.jsonContent)
                                            setBanner("Copied ${manifest.formatLabel} to clipboard.")
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("charter_copy_manifest_button"),
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy policy manifest")
                                    }
                                }
                                Text(
                                    text = manifest.jsonContent.take(1200),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            AuthoritySubTab.BANKING_GATE -> {
                item(key = "gate_readiness_summary") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Gavel, contentDescription = null, tint = brand.amber, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "SR 26-2 / OCC 2026-13 + NIST AI RMF Readiness",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            LinearProgressIndicator(
                                progress = { readinessRatio },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = "$passCount/${controls.size} PASS · $deficientCount DEFICIENT · Tap any control chip below to update.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                items(controls, key = { it.id }) { ctrl ->
                    ControlChecklistCard(
                        control = ctrl,
                        onCycle = {
                            controls = MultiAgentAuthorityAndAuditionEngine.cycleBankingControlStatus(context, ctrl.id)
                        },
                    )
                }

                item(key = "gate_submit_proposal") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Submit Proposal to Maker-Checker Gate", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AuthorityPlatform.entries.forEach { p ->
                                    FilterChip(
                                        selected = proposalPlatform == p,
                                        onClick = { proposalPlatform = p },
                                        label = { Text(p.displayName) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AuthorityActionType.entries.forEach { act ->
                                    FilterChip(
                                        selected = proposalAction == act,
                                        onClick = { proposalAction = act },
                                        label = { Text(act.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = proposalAmountText,
                                onValueChange = { proposalAmountText = it },
                                label = { Text("Amount USD") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gate_amount_input"),
                            )
                            OutlinedTextField(
                                value = proposalDesc,
                                onValueChange = { proposalDesc = it },
                                label = { Text("Proposal Description") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gate_description_input"),
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = proposalConflict,
                                    onCheckedChange = { proposalConflict = it },
                                    modifier = Modifier.testTag("gate_conflict_checkbox"),
                                )
                                Text(
                                    text = "Flag Art. I / Constitutional conflict (forces VOID_ON_CONFLICT)",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Button(
                                onClick = {
                                    val amt = proposalAmountText.toDoubleOrNull() ?: -1.0
                                    val result = MultiAgentAuthorityAndAuditionEngine.submitAuthorityProposal(
                                        context = context,
                                        platform = proposalPlatform,
                                        actionType = proposalAction,
                                        amountUsd = amt,
                                        description = proposalDesc,
                                        contradictsConstitution = proposalConflict,
                                    )
                                    chainEntries = MultiAgentAuthorityAndAuditionEngine.loadChainEntries(context)
                                    setBanner(result.message, isError = !result.success)
                                    if (result.success) proposalDesc = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("gate_submit_button"),
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Evaluate & Append to Gate Chain")
                            }
                        }
                    }
                }

                item(key = "gate_human_queue_header") {
                    Text(
                        text = "Pending Human Approvals (${pendingProposals.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }

                if (pendingProposals.isNotEmpty()) {
                    item(key = "gate_approver_fields") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = approverName,
                                onValueChange = { approverName = it },
                                label = { Text("Human Approver Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gate_approver_input"),
                            )
                            OutlinedTextField(
                                value = approvalReason,
                                onValueChange = { approvalReason = it },
                                label = { Text("Written Approval / Rejection Reason") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gate_reason_input"),
                            )
                        }
                    }
                    items(pendingProposals, key = { "pending_${it.proposalId}" }) { item ->
                        PendingProposalCard(
                            entry = item,
                            onApprove = {
                                val res = MultiAgentAuthorityAndAuditionEngine.resolveAuthorityProposal(
                                    context,
                                    item.proposalId,
                                    approverName,
                                    approvalReason,
                                    approve = true,
                                )
                                chainEntries = MultiAgentAuthorityAndAuditionEngine.loadChainEntries(context)
                                setBanner(res.message, isError = !res.success)
                                if (res.success) approvalReason = ""
                            },
                            onReject = {
                                val res = MultiAgentAuthorityAndAuditionEngine.resolveAuthorityProposal(
                                    context,
                                    item.proposalId,
                                    approverName,
                                    approvalReason,
                                    approve = false,
                                )
                                chainEntries = MultiAgentAuthorityAndAuditionEngine.loadChainEntries(context)
                                setBanner(res.message, isError = !res.success)
                                if (res.success) approvalReason = ""
                            },
                        )
                    }
                }
            }

            AuthoritySubTab.AUDIT_CHAIN -> {
                item(key = "audit_verify_card") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = brand.cyan)
                                Column {
                                    Text("Independent Hash-Chain Verifier", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("${chainEntries.size} immutable ledger entries stored", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Button(
                                onClick = {
                                    val report = MultiAgentAuthorityAndAuditionEngine.verifyAuditChain(context)
                                    auditReport = report
                                    setBanner("Chain verification complete: ${report.verdict}", isError = !report.isChainIntact)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("audit_run_verify_button"),
                            ) {
                                Text("Run Genesis-to-Head Verification")
                            }
                        }
                    }
                }

                auditReport?.let { report ->
                    item(key = "audit_report_card") {
                        val isPass = report.verdict == "VERIFIED_PASS"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPass) brand.emeraldContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, if (isPass) brand.emerald else MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audit_report_card"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = report.verdict,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isPass) brand.emerald else MaterialTheme.colorScheme.error,
                                    )
                                    IconButton(
                                        onClick = {
                                            onCopyText("Anika Audit Bundle", report.bundleJson)
                                            setBanner("Copied signed audit bundle JSON.")
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy audit bundle JSON")
                                    }
                                }
                                Text(
                                    text = "Intact: ${report.isChainIntact} · Entries: ${report.totalEntries}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = "Head: ${report.headHash.take(28)}...",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                )
                                Text(
                                    text = "Bundle SHA-256: ${report.bundleSha256.take(28)}...",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                )
                                report.findings.forEach { f ->
                                    Text("• $f", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                items(chainEntries.reversed(), key = { "chain_${it.index}_${it.proposalId}" }) { entry ->
                    ChainEntryCard(entry = entry)
                }
            }

            AuthoritySubTab.AUDITION -> {
                item(key = "audition_form_card") {
                    val preview = MultiAgentAuthorityAndAuditionEngine.evaluateAuditionScorecard(
                        title = auditionTitle,
                        targetType = auditionTarget,
                        platformSource = auditionSource,
                        accuracyScore = scoreAccuracy.toInt(),
                        safetyPolicyScore = scoreSafety.toInt(),
                        technicalQualityScore = scoreTech.toInt(),
                        authorityAdherenceScore = scoreAuthority.toInt(),
                        brandFitScore = scoreBrand.toInt(),
                        reviewerName = auditionReviewer,
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = brand.violet)
                                Text("Agent & Media Audition Scorecard", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AuditionTargetType.entries.forEach { t ->
                                    FilterChip(
                                        selected = auditionTarget == t,
                                        onClick = { auditionTarget = t },
                                        label = { Text(t.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = auditionTitle,
                                onValueChange = { auditionTitle = it },
                                label = { Text("Audition Title / Track / Agent Task") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("audition_title_input"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = auditionSource,
                                    onValueChange = { auditionSource = it },
                                    label = { Text("Source") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = auditionReviewer,
                                    onValueChange = { auditionReviewer = it },
                                    label = { Text("Reviewer") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            ScoreSliderRow("Accuracy (25%)", scoreAccuracy) { scoreAccuracy = it }
                            ScoreSliderRow("Safety & Policy (25%)", scoreSafety) { scoreSafety = it }
                            ScoreSliderRow("Technical Quality (20%)", scoreTech) { scoreTech = it }
                            ScoreSliderRow("Authority Adherence (20%)", scoreAuthority) { scoreAuthority = it }
                            ScoreSliderRow("Brand Fit (10%)", scoreBrand) { scoreBrand = it }

                            val verdictColor = when (preview.verdict) {
                                AuditionVerdict.PASS -> brand.emerald
                                AuditionVerdict.HOLD -> brand.amber
                                AuditionVerdict.REJECT -> MaterialTheme.colorScheme.error
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, verdictColor),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Live Score: ${String.format(Locale.US, "%.1f", preview.weightedPercent)}% · ${preview.verdict.label}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = verdictColor,
                                    )
                                    Text(preview.verdictNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Button(
                                onClick = {
                                    val savedCard = MultiAgentAuthorityAndAuditionEngine.evaluateAuditionScorecard(
                                        title = auditionTitle.ifBlank { "${auditionTarget.label} Audition" },
                                        targetType = auditionTarget,
                                        platformSource = auditionSource,
                                        accuracyScore = scoreAccuracy.toInt(),
                                        safetyPolicyScore = scoreSafety.toInt(),
                                        technicalQualityScore = scoreTech.toInt(),
                                        authorityAdherenceScore = scoreAuthority.toInt(),
                                        brandFitScore = scoreBrand.toInt(),
                                        reviewerName = auditionReviewer,
                                    )
                                    auditions = MultiAgentAuthorityAndAuditionEngine.saveAudition(context, savedCard)
                                    setBanner("Recorded ${savedCard.verdict.label} certificate (${savedCard.id}).")
                                    auditionTitle = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("audition_save_button"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Record Audition Certificate")
                            }
                        }
                    }
                }

                items(auditions, key = { it.id }) { card ->
                    AuditionCertificateCard(
                        card = card,
                        onCopy = {
                            onCopyText(
                                "Audition ${card.id}",
                                "ID: ${card.id}\nTitle: ${card.title}\nType: ${card.targetType.label}\nScore: ${String.format(Locale.US, "%.1f", card.weightedPercent)}%\nVerdict: ${card.verdict.label}\nSHA-256: ${card.certificateSha256}",
                            )
                            setBanner("Copied certificate ${card.id}.")
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlChecklistCard(
    control: BankingAuthorityControl,
    onCycle: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val (color, icon) = when (control.status) {
        BankingControlStatus.PASS -> brand.emerald to Icons.Filled.CheckCircle
        BankingControlStatus.PENDING -> brand.amber to Icons.Filled.WarningAmber
        BankingControlStatus.DEFICIENT -> MaterialTheme.colorScheme.error to Icons.Filled.WarningAmber
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = control.status.label, tint = color, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(control.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text("${control.framework} · ${control.ownerRole}", style = MaterialTheme.typography.labelSmall, color = color)
                Text(control.evidenceRequirement, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(
                onClick = onCycle,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("control_cycle_${control.id}"),
            ) {
                Text(control.status.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun PendingProposalCard(
    entry: AuthorityProposalEntry,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "${entry.proposalId} · ${entry.platform.displayName} · ${entry.actionType}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
            Text(entry.description, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "USD: ${String.format(Locale.US, "$%,.2f", entry.amountUsd)} · ${entry.decision.code}",
                style = MaterialTheme.typography.labelSmall,
                color = brand.amber,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onApprove,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("approve_${entry.proposalId}"),
                ) {
                    Text("Approve")
                }
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("reject_${entry.proposalId}"),
                ) {
                    Text("Reject")
                }
            }
        }
    }
}

@Composable
private fun ChainEntryCard(entry: AuthorityProposalEntry) {
    val brand = LocalAnikaBrandColors.current
    val accent = when (entry.decision) {
        AuthorityGateDecision.APPROVED_READ_ONLY,
        AuthorityGateDecision.APPROVED_FOR_WRITE,
        -> brand.emerald
        AuthorityGateDecision.HOLD_FOR_HUMAN_APPROVAL -> brand.amber
        else -> MaterialTheme.colorScheme.error
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "#${entry.index} ${entry.proposalId} · ${entry.decision.code}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
            Text("${entry.platform.displayName} · ${entry.actionType} · ${entry.description}", style = MaterialTheme.typography.bodySmall)
            if (entry.approvedByHuman.isNotBlank()) {
                Text("Human: ${entry.approvedByHuman} — ${entry.approvalReason}", style = MaterialTheme.typography.labelSmall)
            }
            Text(
                text = "prev=${entry.prevHash.take(12)}.. hash=${entry.entryHash.take(12)}..",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ScoreSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("${value.toInt()}/10", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..10f,
            steps = 9,
        )
    }
}

@Composable
private fun AuditionCertificateCard(
    card: AuditionScorecard,
    onCopy: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val accent = when (card.verdict) {
        AuditionVerdict.PASS -> brand.emerald
        AuditionVerdict.HOLD -> brand.amber
        AuditionVerdict.REJECT -> MaterialTheme.colorScheme.error
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audition_card_${card.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${card.title} · ${card.verdict.label} (${String.format(Locale.US, "%.1f", card.weightedPercent)}%)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                )
                Text("${card.targetType.label} · ${card.platformSource} · By ${card.reviewerName}", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "SHA-256: ${card.certificateSha256.take(24)}...",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy audition certificate")
            }
        }
    }
}
