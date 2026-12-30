package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ucc.AuditControlStatus
import com.example.ucc.FedAuditControl
import com.example.ucc.FedAuditEngine
import com.example.ucc.FedAuditPillar
import com.example.ucc.FedAuditTab
import com.example.ucc.FedMacroAuditInput
import com.example.ucc.FredLiveAuditSnapshot
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.UccHttpTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun FedAuditPanel(
    modifier: Modifier = Modifier,
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
    onOpenFullAuditLog: (() -> Unit)? = null,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf(FedAuditTab.SCORECARD) }
    var statusMap by remember { mutableStateOf(FedAuditEngine.defaultStatusMap()) }
    var notesMap by remember { mutableStateOf(emptyMap<String, String>()) }
    var macroInput by remember { mutableStateOf(FedMacroAuditInput()) }
    var auditorName by remember { mutableStateOf("Leonard Garcia") }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val macroResult = remember(macroInput) { FedAuditEngine.evaluateMacroBenchmarks(macroInput) }
    val scorecard = remember(statusMap, notesMap, auditorName, macroResult) {
        FedAuditEngine.buildScorecard(
            statuses = statusMap,
            notesByControlId = notesMap,
            auditorName = auditorName,
            macroResult = macroResult,
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("fed_audit_panel"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = brand.cyanContainer) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.FactCheck,
                        contentDescription = null,
                        tint = brand.cyan,
                        modifier = Modifier.padding(8.dp).size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FEDERAL RESERVE AUDIT WORKBENCH",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "12 Controls · Constitution · Fed Act · Congress / GAO (§ 714)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (onOpenFullAuditLog != null) {
                Button(
                    onClick = onOpenFullAuditLog,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("fed_audit_open_log_viewer_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open Live Constitutional Audit Log Viewer")
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = brand.amberContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = FedAuditEngine.AUDIT_DISCLAIMER,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolkitMetricTile(
                    label = "Controls PASS",
                    value = "${scorecard.passCount}/${scorecard.totalControls}",
                    accent = brand.emerald,
                    modifier = Modifier.weight(1f),
                )
                ToolkitMetricTile(
                    label = "Findings",
                    value = "${scorecard.findingCount}",
                    accent = if (scorecard.findingCount > 0) brand.amber else brand.cyan,
                    modifier = Modifier.weight(1f),
                )
                ToolkitMetricTile(
                    label = "Score",
                    value = String.format(Locale.US, "%.0f%%", scorecard.scorePct),
                    accent = brand.violet,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FedAuditTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = {
                            activeTab = tab
                            statusBanner = null
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.cyanContainer,
                            selectedLabelColor = brand.cyan,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(tab.tag),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (activeTab) {
                FedAuditTab.SCORECARD -> FedAuditScorecardTab(
                    statusMap = statusMap,
                    notesMap = notesMap,
                    onStatusChange = { id, status ->
                        statusMap = statusMap + (id to status)
                    },
                    onNoteChange = { id, note ->
                        notesMap = notesMap + (id to note)
                    },
                    onOpenSource = { openAuditHttps(context, it) },
                )

                FedAuditTab.LIVE_DATA -> FedAuditLiveDataTab(
                    transport = transport,
                    onApplyToMacro = { snapshot ->
                        val walclM = snapshot.observations.firstOrNull { it.seriesId == "WALCL" }?.value
                        val wcurcirB = snapshot.observations.firstOrNull { it.seriesId == "WCURCIR" }?.value
                        val unrate = snapshot.observations.firstOrNull { it.seriesId == "UNRATE" }?.value
                        macroInput = macroInput.copy(
                            fedTotalAssetsBillions = walclM?.let { String.format(Locale.US, "%.1f", it / 1000.0) }
                                ?: macroInput.fedTotalAssetsBillions,
                            currencyInCirculationBillions = wcurcirB?.let { String.format(Locale.US, "%.1f", it) }
                                ?: macroInput.currencyInCirculationBillions,
                            unemploymentPct = unrate?.let { String.format(Locale.US, "%.2f", it) }
                                ?: macroInput.unemploymentPct,
                        )
                        statusBanner = "Applied live FRED H.4.1 metrics into Statutory Tests."
                        activeTab = FedAuditTab.MACRO_TESTS
                    },
                )

                FedAuditTab.MACRO_TESTS -> FedAuditMacroTab(
                    input = macroInput,
                    onInputChange = { macroInput = it },
                )

                FedAuditTab.EXPORT_REPORT -> {
                    OutlinedTextField(
                        value = auditorName,
                        onValueChange = { auditorName = it },
                        label = { Text("Reviewer Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("audit_reviewer_input"),
                    )
                    ToolkitDraftBox(
                        title = "SHA-256 TAMPER-EVIDENT AUDIT REPORT",
                        draftText = scorecard.reportText,
                        digestSha256 = scorecard.digestSha256,
                        accentColor = brand.cyan,
                        copyTag = "audit_copy_btn",
                        shareTag = "audit_share_btn",
                        onCopy = {
                            copyAuditText(context, "Federal Reserve Audit Report", it)
                            statusBanner = "Copied audit report to clipboard."
                        },
                        onShare = { shareAuditText(context, "Federal Reserve Statutory Audit Report", it) },
                    )
                }
            }

            AnimatedVisibility(visible = statusBanner != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth().testTag("audit_status_banner"),
                ) {
                    Text(
                        text = statusBanner.orEmpty(),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.emerald,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun FedAuditScorecardTab(
    statusMap: Map<String, AuditControlStatus>,
    notesMap: Map<String, String>,
    onStatusChange: (String, AuditControlStatus) -> Unit,
    onNoteChange: (String, String) -> Unit,
    onOpenSource: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FedAuditPillar.entries.forEach { pillar ->
            Text(
                text = pillar.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = when (pillar) {
                    FedAuditPillar.CONSTITUTION -> brand.violet
                    FedAuditPillar.FEDERAL_RESERVE_ACT -> brand.cyan
                    FedAuditPillar.CONGRESSIONAL_OVERSIGHT -> brand.emerald
                },
            )
            FedAuditEngine.standardControls.filter { it.pillar == pillar }.forEach { control ->
                AuditControlCard(
                    control = control,
                    currentStatus = statusMap[control.id] ?: control.defaultStatus,
                    note = notesMap[control.id].orEmpty(),
                    onStatusChange = { onStatusChange(control.id, it) },
                    onNoteChange = { onNoteChange(control.id, it) },
                    onOpenSource = { onOpenSource(control.evidenceSourceUrl) },
                )
            }
        }
    }
}

@Composable
private fun AuditControlCard(
    control: FedAuditControl,
    currentStatus: AuditControlStatus,
    note: String,
    onStatusChange: (AuditControlStatus) -> Unit,
    onNoteChange: (String) -> Unit,
    onOpenSource: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val accent = when (currentStatus) {
        AuditControlStatus.PASS -> brand.emerald
        AuditControlStatus.REVIEW_NEEDED -> brand.amber
        AuditControlStatus.FINDING -> MaterialTheme.colorScheme.error
        AuditControlStatus.NOT_VERIFIED -> brand.cyan
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audit_ctrl_${control.id.lowercase(Locale.US)}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${control.id} · ${control.citation}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = currentStatus.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
            Text(control.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text(control.benchmark, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AuditControlStatus.entries.forEach { st ->
                    FilterChip(
                        selected = currentStatus == st,
                        onClick = { onStatusChange(st) },
                        label = { Text(st.label) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("audit_set_${control.id.lowercase(Locale.US)}_${st.name.lowercase(Locale.US)}"),
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                label = { Text("Evidence note / citation (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedButton(
                onClick = onOpenSource,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Verify Primary Source")
            }
        }
    }
}

@Composable
private fun FedAuditLiveDataTab(
    transport: UccHttpTransport,
    onApplyToMacro: (FredLiveAuditSnapshot) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var isLoading by remember { mutableStateOf(false) }
    var snapshot by remember { mutableStateOf<FredLiveAuditSnapshot?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Live H.4.1 & Macro Audit Feed (FRED Public CSV)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Fetches live keyless CSV observations from the Federal Reserve Bank of St. Louis (WALCL, WCURCIR, UNRATE, FEDFUNDS).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = {
                if (!isLoading) {
                    isLoading = true
                    snapshot = null
                    scope.launch {
                        snapshot = FedAuditEngine.fetchLiveFredAuditData(transport)
                        isLoading = false
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("audit_fetch_fred_btn"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Pulling FRED H.4.1 CSV…")
            } else {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pull Live H.4.1 & Macro Metrics")
            }
        }

        AnimatedVisibility(visible = snapshot != null) {
            snapshot?.let { snap ->
                val accent = if (snap.success) brand.emerald else brand.amber
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("audit_fred_result_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (snap.success) Icons.Filled.CloudDone else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(snap.summary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                        }
                        if (!snap.errorMessage.isNullOrBlank()) {
                            Text("Error: ${snap.errorMessage}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        snap.observations.forEach { obs ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${obs.seriesId} · ${obs.label}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        Text("Observed: ${obs.dateIso}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = "${String.format(Locale.US, "%,.2f", obs.value)} ${obs.unit}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = brand.cyan,
                                    )
                                }
                            }
                        }
                        snap.assetsToCurrencyRatioPct?.let { ratio ->
                            Text(
                                text = "H.4.1 Assets / Currency Ratio: ${String.format(Locale.US, "%.1f%%", ratio)} (public balance-sheet indicator)",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.emerald,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (snap.success) {
                            OutlinedButton(
                                onClick = { onApplyToMacro(snap) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("audit_apply_fred_btn"),
                            ) {
                                Text("Apply Live Data to Statutory Tests")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FedAuditMacroTab(
    input: FedMacroAuditInput,
    onInputChange: (FedMacroAuditInput) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val result = remember(input) { FedAuditEngine.evaluateMacroBenchmarks(input) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Quantitative Statutory Benchmarks (§ 225a, § 412, § 225b)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.annualInflationPct,
                onValueChange = { onInputChange(input.copy(annualInflationPct = it)) },
                label = { Text("Inflation %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("audit_inflation_input"),
            )
            OutlinedTextField(
                value = input.unemploymentPct,
                onValueChange = { onInputChange(input.copy(unemploymentPct = it)) },
                label = { Text("Unemp. %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("audit_unemp_input"),
            )
            OutlinedTextField(
                value = input.semiannualHearingsHeld,
                onValueChange = { onInputChange(input.copy(semiannualHearingsHeld = it)) },
                label = { Text("Hearings/Yr") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.9f).testTag("audit_hearings_input"),
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.fedTotalAssetsBillions,
                onValueChange = { onInputChange(input.copy(fedTotalAssetsBillions = it)) },
                label = { Text("Fed Assets (B USD)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("audit_assets_input"),
            )
            OutlinedTextField(
                value = input.currencyInCirculationBillions,
                onValueChange = { onInputChange(input.copy(currencyInCirculationBillions = it)) },
                label = { Text("Currency (B USD)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("audit_currency_input"),
            )
        }

        ToolkitToggleRow(
            label = "Public 'Audit' page posts GAO, annual audits & § 13(3) reports (§ 225b)",
            checked = input.publicAuditReportsPosted,
            testTag = "audit_page_switch",
            onCheckedChange = { onInputChange(input.copy(publicAuditReportsPosted = it)) },
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolkitMetricTile(
                label = "§ 225a Infl. Gap",
                value = String.format(Locale.US, "%+.2f%%", result.inflationGapPts),
                accent = if (result.priceStabilityAligned) brand.emerald else brand.amber,
                modifier = Modifier.weight(1f),
            )
            ToolkitMetricTile(
                label = "§ 412 Coverage",
                value = String.format(Locale.US, "%.0f%%", result.assetToCurrencyCoveragePct),
                accent = if (result.assetCoverageSufficient) brand.emerald else brand.amber,
                modifier = Modifier.weight(1f),
            )
            ToolkitMetricTile(
                label = "Checks Aligned",
                value = "${result.checksPassed}/${result.checksTotal}",
                accent = brand.cyan,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun copyAuditText(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareAuditText(context: Context, subject: String, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(sendIntent, subject).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}

private fun openAuditHttps(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
