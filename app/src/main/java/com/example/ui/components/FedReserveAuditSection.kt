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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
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
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.OkHttpConnectionTransport
import com.example.finos.CamelsRatingInput
import com.example.finos.FedAuditControl
import com.example.finos.FedAuditControlStatus
import com.example.finos.FedReserveAuditEngine
import com.example.finos.ReserveSnapshotInput
import com.example.finos.ReserveSnapshotRecord
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private enum class FedSubTab(val label: String, val tag: String) {
    CHARTS("Charts Dashboard", "fed_sub_charts"),
    SNAPSHOTS("Snapshot Ledger", "fed_sub_snapshot"),
    CAMELS("CAMELS & Audit", "fed_sub_audit"),
    LINKS("Fed API & Links", "fed_sub_links"),
}

@Composable
fun FedReserveAuditSection(
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    transport: ConnectionHttpTransport = remember { OkHttpConnectionTransport() },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var subTab by remember { mutableStateOf(FedSubTab.CHARTS) }
    var bannerText by remember { mutableStateOf<String?>(null) }

    var snapshots by remember { mutableStateOf(FedReserveAuditEngine.loadReserveSnapshots(context)) }
    var controls by remember { mutableStateOf(FedReserveAuditEngine.loadControls(context)) }
    val cachedRates = remember { FedReserveAuditEngine.loadCachedNyFedRates(context) }
    var sofrPoints by remember { mutableStateOf(cachedRates.first) }
    var effrPoints by remember { mutableStateOf(cachedRates.second) }
    var fetchingRates by remember { mutableStateOf(false) }

    // Snapshot form state
    var instName by remember { mutableStateOf("Member Bank Entity") }
    var dateIso by remember { mutableStateOf("2026-12-30") }
    var hqlaStr by remember { mutableStateOf("24500000") }
    var outflowsStr by remember { mutableStateOf("19000000") }
    var tier1Str by remember { mutableStateOf("16500000") }
    var exposureStr by remember { mutableStateOf("240000000") }
    var rwaStr by remember { mutableStateOf("138000000") }
    var fedBalStr by remember { mutableStateOf("18200000") }
    var depositsStr by remember { mutableStateOf("195000000") }
    var nplStr by remember { mutableStateOf("1100000") }
    var aclStr by remember { mutableStateOf("2100000") }
    var loansStr by remember { mutableStateOf("132000000") }

    val previewSnapshot = remember(
        instName, dateIso, hqlaStr, outflowsStr, tier1Str, exposureStr,
        rwaStr, fedBalStr, depositsStr, nplStr, aclStr, loansStr,
    ) {
        FedReserveAuditEngine.computeReserveSnapshot(
            ReserveSnapshotInput(
                institutionName = instName,
                snapshotDateIso = dateIso,
                hqlaUsd = hqlaStr.toDoubleOrNull() ?: 0.0,
                netOutflows30dUsd = outflowsStr.toDoubleOrNull() ?: 1.0,
                tier1CapitalUsd = tier1Str.toDoubleOrNull() ?: 0.0,
                totalExposureUsd = exposureStr.toDoubleOrNull() ?: 1.0,
                riskWeightedAssetsUsd = rwaStr.toDoubleOrNull() ?: 1.0,
                fedReserveBalanceUsd = fedBalStr.toDoubleOrNull() ?: 0.0,
                totalDepositsUsd = depositsStr.toDoubleOrNull() ?: 1.0,
                nonPerformingLoansUsd = nplStr.toDoubleOrNull() ?: 0.0,
                allowanceCreditLossUsd = aclStr.toDoubleOrNull() ?: 0.0,
                totalLoansUsd = loansStr.toDoubleOrNull() ?: 1.0,
            ),
        )
    }

    // CAMELS ratings (1 = Strong .. 5 = Critically Deficient)
    var cRate by remember { mutableIntStateOf(2) }
    var aRate by remember { mutableIntStateOf(2) }
    var mRate by remember { mutableIntStateOf(2) }
    var eRate by remember { mutableIntStateOf(2) }
    var lRate by remember { mutableIntStateOf(2) }
    var sRate by remember { mutableIntStateOf(2) }

    val camels = remember(cRate, aRate, mRate, eRate, lRate, sRate) {
        FedReserveAuditEngine.evaluateCamels(CamelsRatingInput(cRate, aRate, mRate, eRate, lRate, sRate))
    }

    val passCount = controls.count { it.status == FedAuditControlStatus.PASS }
    val controlReadiness = if (controls.isEmpty()) 0f else passCount.toFloat() / controls.size.toFloat()

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("fed_reserve_audit_section"),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(22.dp))
                    Text("Federal Reserve Banking, Audit & Charts", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Text(
                    text = FedReserveAuditEngine.INDEPENDENT_FED_NOTICE,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FedSubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = subTab == tab,
                            onClick = { subTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag(tab.tag),
                        )
                    }
                }
            }
        }

        bannerText?.let { msg ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = brand.emeraldContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("fed_status_banner"),
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = brand.emerald,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("fed_reserve_lazy_list"),
        ) {

        when (subTab) {
            FedSubTab.CHARTS -> {
                item(key = "fed_sync_rates_btn") {
                    Button(
                        onClick = {
                            fetchingRates = true
                            scope.launch {
                                val res = FedReserveAuditEngine.fetchLiveNyFedRates(transport)
                                if (res.ok) {
                                    sofrPoints = res.sofrPoints
                                    effrPoints = res.effrPoints
                                    FedReserveAuditEngine.cacheNyFedRates(context, res.sofrPoints, res.effrPoints)
                                }
                                fetchingRates = false
                                bannerText = res.message
                            }
                        },
                        enabled = !fetchingRates,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("fed_sync_nyfed_btn"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (fetchingRates) "Syncing NY Fed Markets API..." else "Sync Live NY Fed Rates (SOFR & EFFR)")
                    }
                }
                item(key = "fed_ratios_chart") { HistoricalRatiosChartCard(snapshots = snapshots) }
                item(key = "fed_bar_chart") { ReserveSnapshotsBarChartCard(snapshots = snapshots) }
                item(key = "fed_rates_chart") { NyFedRatesChartCard(sofrPoints = sofrPoints, effrPoints = effrPoints) }
            }

            FedSubTab.SNAPSHOTS -> {
                item(key = "fed_snapshot_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Record Reserve & Basel III Ratio Snapshot", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(instName, { instName = it }, label = { Text("Institution") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(dateIso, { dateIso = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(0.85f).testTag("fed_date_input"))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FedNumField("HQLA ($)", hqlaStr, { hqlaStr = it }, Modifier.weight(1f))
                                FedNumField("30d Outflows ($)", outflowsStr, { outflowsStr = it }, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FedNumField("Tier 1 Cap ($)", tier1Str, { tier1Str = it }, Modifier.weight(1f))
                                FedNumField("Total Exposure ($)", exposureStr, { exposureStr = it }, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FedNumField("RWA ($)", rwaStr, { rwaStr = it }, Modifier.weight(1f))
                                FedNumField("Fed Balance ($)", fedBalStr, { fedBalStr = it }, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FedNumField("Total Deposits ($)", depositsStr, { depositsStr = it }, Modifier.weight(1f))
                                FedNumField("Total Loans ($)", loansStr, { loansStr = it }, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FedNumField("NPL ($)", nplStr, { nplStr = it }, Modifier.weight(1f))
                                FedNumField("ACL Allowance ($)", aclStr, { aclStr = it }, Modifier.weight(1f))
                            }
                            HorizontalDivider()
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Preview · LCR %.1f%% · T1 RBC %.1f%% · Lev %.1f%% · Res/Dep %.1f%% · %s",
                                    previewSnapshot.lcrPct,
                                    previewSnapshot.tier1RbcPct,
                                    previewSnapshot.tier1LeveragePct,
                                    previewSnapshot.reserveToDepositPct,
                                    previewSnapshot.pcaCategory,
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                                color = brand.cyan,
                            )
                            Button(
                                onClick = {
                                    snapshots = FedReserveAuditEngine.saveReserveSnapshot(context, previewSnapshot)
                                    bannerText = "Saved snapshot ${previewSnapshot.id} (${previewSnapshot.snapshotDateIso})."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("fed_save_snapshot_btn"),
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Snapshot to History Charts")
                            }
                        }
                    }
                }
                items(snapshots.reversed(), key = { it.id }) { s ->
                    SnapshotRowCard(
                        snapshot = s,
                        onCopy = {
                            val txt = String.format(
                                Locale.US,
                                "Snapshot %s (%s) — %s\nLCR: %.2f%% | Tier 1 RBC: %.2f%% | Leverage: %.2f%% | Reserve/Dep: %.2f%% | NPL: %.2f%% | ACL Cov: %.1f%%\nPCA: %s | SHA-256: %s",
                                s.id, s.snapshotDateIso, s.institutionName, s.lcrPct, s.tier1RbcPct,
                                s.tier1LeveragePct, s.reserveToDepositPct, s.nplRatioPct, s.aclCoveragePct, s.pcaCategory, s.sha256,
                            )
                            onCopyText(s.id, txt)
                            bannerText = "Copied ${s.id}."
                        },
                        onDelete = {
                            snapshots = FedReserveAuditEngine.deleteReserveSnapshot(context, s.id)
                            bannerText = "Removed ${s.id}."
                        },
                    )
                }
            }

            FedSubTab.CAMELS -> {
                item(key = "fed_camels_card") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("fed_camels_card"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("CAMELS Supervisory Rating Calculator (1=Strong, 5=Critical)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            CamelsSlider("C — Capital Adequacy", cRate) { cRate = it }
                            CamelsSlider("A — Asset Quality", aRate) { aRate = it }
                            CamelsSlider("M — Management", mRate) { mRate = it }
                            CamelsSlider("E — Earnings", eRate) { eRate = it }
                            CamelsSlider("L — Liquidity", lRate) { lRate = it }
                            CamelsSlider("S — Sensitivity to Market Risk", sRate) { sRate = it }
                            HorizontalDivider()
                            val ratingColor = when {
                                camels.compositeRating <= 2 -> brand.emerald
                                camels.compositeRating == 3 -> brand.amber
                                else -> MaterialTheme.colorScheme.error
                            }
                            Text(
                                text = String.format(Locale.US, "Composite: %d (%s) · Avg %.2f", camels.compositeRating, camels.designation, camels.compositeScore),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ratingColor,
                                modifier = Modifier.testTag("fed_camels_result"),
                            )
                            Text(camels.supervisoryAction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Audit Controls: $passCount/${controls.size} PASS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold))
                            LinearProgressIndicator(progress = { controlReadiness }, modifier = Modifier.fillMaxWidth())
                            OutlinedButton(
                                onClick = {
                                    val (json, sha) = FedReserveAuditEngine.exportFedAuditDossierJson(
                                        institutionName = instName,
                                        snapshots = snapshots,
                                        camels = camels,
                                        controls = controls,
                                    )
                                    onCopyText("fed-reserve-audit.json", json)
                                    bannerText = "Copied Fed audit dossier JSON (SHA-256 ${sha.take(12)}...)."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("fed_export_dossier_btn"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Tamper-Evident Fed Audit Dossier (JSON)")
                            }
                        }
                    }
                }
                items(controls, key = { it.id }) { ctrl ->
                    FedControlCard(ctrl) {
                        controls = FedReserveAuditEngine.cycleControlStatus(context, ctrl.id)
                        bannerText = "Updated ${ctrl.title}."
                    }
                }
            }

            FedSubTab.LINKS -> {
                items(FedReserveAuditEngine.officialResources, key = { it.url }) { link ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        onClick = { onOpenUrl(link.url) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(link.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(link.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open ${link.title}", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CamelsSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("$value / 5", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold))
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(1, 5)) },
            valueRange = 1f..5f,
            steps = 3,
        )
    }
}

@Composable
private fun FedControlCard(control: FedAuditControl, onCycle: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    val (color, icon) = when (control.status) {
        FedAuditControlStatus.PASS -> brand.emerald to Icons.Filled.CheckCircle
        FedAuditControlStatus.PENDING -> brand.amber to Icons.Filled.WarningAmber
        FedAuditControlStatus.DEFICIENT -> MaterialTheme.colorScheme.error to Icons.Filled.WarningAmber
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = control.status.label, tint = color, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(control.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(control.authority, style = MaterialTheme.typography.labelSmall, color = color)
                Text(control.requirement, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = onCycle, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(control.status.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SnapshotRowCard(
    snapshot: ReserveSnapshotRecord,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${snapshot.snapshotDateIso} · ${snapshot.institutionName}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Text(
                    String.format(Locale.US, "LCR %.1f%% · T1 RBC %.1f%% · Lev %.1f%% · %s", snapshot.lcrPct, snapshot.tier1RbcPct, snapshot.tier1LeveragePct, snapshot.pcaCategory),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text("SHA-256: ${snapshot.sha256.take(18)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
            }
            IconButton(onClick = onCopy, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy snapshot ${snapshot.id}")
            }
            IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete snapshot ${snapshot.id}")
            }
        }
    }
}

@Composable
private fun FedNumField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}
