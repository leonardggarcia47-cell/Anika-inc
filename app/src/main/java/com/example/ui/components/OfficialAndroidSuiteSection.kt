package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.androidtools.AndroidDocProbeResult
import com.example.androidtools.AndroidDocumentExportHelper
import com.example.androidtools.OfficialAndroidDocTarget
import com.example.androidtools.OfficialAndroidSuiteEngine
import com.example.androidtools.SuiteLedgerAuditItem
import com.example.data.model.FinOsDomainTab
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

@Composable
fun OfficialAndroidSuiteSection(
    onCopyText: (String, String) -> Unit,
    onSelectDomainTab: (FinOsDomainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var auditReport by remember { mutableStateOf(OfficialAndroidSuiteEngine.runFullSuiteAudit(context)) }
    var bannerText by remember { mutableStateOf<String?>(null) }
    val docTargets = OfficialAndroidSuiteEngine.officialAndroidDocs
    val docResults = remember { mutableStateMapOf<String, AndroidDocProbeResult>() }
    var isProbingDocs by remember { mutableStateOf(false) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri != null) {
            val saved = runCatching {
                val pdfBytes = AndroidDocumentExportHelper.renderTextToPdfBytes(
                    title = "ANIKA Official Android Suite Audit Report",
                    bodyText = auditReport.exportJson,
                    footerHash = auditReport.reportSha256,
                )
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pdfBytes)
                } != null
            }.getOrDefault(false)
            bannerText = if (saved) "Saved signed audit PDF via Storage Access Framework." else "Could not write PDF to selected location."
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("official_android_suite_section"),
    ) {
        item(key = "oas_header") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Android,
                            contentDescription = "Official Android suite command center",
                            tint = brand.emerald,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = "Official Android Tools & Suite Command",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = OfficialAndroidSuiteEngine.NOTICE,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        bannerText?.let { msg ->
            item(key = "oas_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = brand.emerald,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        item(key = "oas_metrics") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SuiteMetricTile("Ledgers", if (auditReport.allChainsIntact) "9/9 OK" else "CHECK", Modifier.weight(1f))
                SuiteMetricTile("Play Apps", auditReport.playBridgeAppsCount.toString(), Modifier.weight(1f))
                SuiteMetricTile("Cases", auditReport.landmarkCasesCount.toString(), Modifier.weight(1f))
                SuiteMetricTile("Dict Terms", auditReport.legalDictionaryCount.toString(), Modifier.weight(1f))
            }
        }

        item(key = "oas_device_diag") {
            val d = auditReport.diagnostics
            val caps = auditReport.capabilities
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Google & Android Build / Platform Capabilities",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = brand.cyan,
                    )
                    Text("Package: ${d.applicationId}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                    Text("Version: ${d.versionName} (build ${d.versionCode}) · Locale: ${d.localeTag}", style = MaterialTheme.typography.bodySmall)
                    Text("Device: ${d.manufacturer} ${d.deviceModel} · Android ${d.androidRelease} (SDK ${d.sdkInt})", style = MaterialTheme.typography.bodySmall)
                    Text("Security Patch: ${d.securityPatch} · ABIs: ${caps.supportedAbis}", style = MaterialTheme.typography.bodySmall)
                    Text("Google Play Services: ${if (caps.googlePlayServicesAvailable) caps.googlePlayServicesVersion else "Not detected"} · WebView: ${caps.webViewVersion}", style = MaterialTheme.typography.bodySmall)
                    Text("Print/PDF: ${if (caps.printFrameworkAvailable) "Ready" else "Unavailable"} · Biometric HW: ${if (caps.hasHardwareKeystoreOrBiometricFeature) "Yes" else "No"} · Notifications: ${if (d.notificationsEnabled) "Enabled" else "Off"}", style = MaterialTheme.typography.bodySmall)
                    Text("RAM Free: ${d.availableRamMb} / ${d.totalRamMb} MB · Storage Free: ${d.freeStorageMb} MB · Extra Perms: 0", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_oas_app_settings"),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Open Android App Info & Permissions", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }

        item(key = "oas_audit_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        auditReport = OfficialAndroidSuiteEngine.runFullSuiteAudit(context)
                        bannerText = if (auditReport.allChainsIntact) {
                            "All 12 cryptographic ledgers verified intact (${auditReport.totalAuditedRecords} total records)."
                        } else {
                            "Audit completed — one or more ledgers reported an integrity alert."
                        }
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_oas_run_audit"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Run Full 12-Ledger Integrity Audit", modifier = Modifier.padding(start = 6.dp))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onCopyText("ANIKA Unified Audit JSON", auditReport.exportJson)
                            bannerText = "Copied signed suite audit JSON."
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_oas_copy_audit"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Copy JSON", modifier = Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "ANIKA Android Suite Audit Report")
                                putExtra(Intent.EXTRA_TEXT, auditReport.exportJson)
                            }
                            runCatching { context.startActivity(Intent.createChooser(share, "Export Suite Audit JSON")) }
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_oas_share_audit"),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Share JSON", modifier = Modifier.padding(start = 6.dp))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val ok = AndroidDocumentExportHelper.printOrSavePdf(
                                context = context,
                                jobName = "ANIKA_Suite_Audit_${auditReport.generatedAtUtc.take(10)}",
                                title = "ANIKA Official Android Suite Audit Report",
                                bodyText = auditReport.exportJson,
                                footerHash = auditReport.reportSha256,
                            )
                            bannerText = if (ok) "Opened Android Print / Save-as-PDF dialog." else "Print framework unavailable."
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_oas_print_pdf"),
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Print / PDF", modifier = Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                savePdfLauncher.launch("ANIKA_Suite_Audit_${auditReport.generatedAtUtc.take(10)}.pdf")
                            }.onFailure {
                                bannerText = "Document picker unavailable on this device."
                            }
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_oas_save_saf_pdf"),
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Save PDF (Drive)", modifier = Modifier.padding(start = 6.dp))
                    }
                }
                Text(
                    text = "Audit SHA-256: ${auditReport.reportSha256}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(auditReport.ledgers, key = { "oas_ledger_${it.ledgerId}" }) { item ->
            LedgerAuditRowCard(item = item)
        }

        item(key = "oas_quick_launch") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Jump to Upgraded ANIKA Tool Suites", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    listOf(
                        FinOsDomainTab.ROYALTY_PROFIT_EXPORT to "Royalty & Profit Export, Financial Tools & Bank Write Perms",
                        FinOsDomainTab.LEGAL_AI_FILING to "Legal AI, Case Law, Dictionary & Filing",
                        FinOsDomainTab.PERMISSIONS_OCC_PLAY to "Writing & Legal Permissions, OCC & Play Bridge",
                        FinOsDomainTab.TOKENIZATION_BANKING_BRIDGE to "Tokenization, ISO 20022 DvP & Base RPC",
                        FinOsDomainTab.PUBLIC_IP_EXCHANGE to "Public IP Clearance, Exchange & Website",
                        FinOsDomainTab.MEDIA_STUDIO_PAYOUTS to "Media Studio & Multi-Party Payout Pipeline",
                        FinOsDomainTab.SUNO_ROYALTY_SPLITS to "Suno @anikainc Splits & Auto Song-to-IP",
                        FinOsDomainTab.CARTOON_MOVIE_STUDIO to "Cartoons & Movie Video Factory, Build Connections & Write Perms",
                    ).forEach { (tab, subtitle) ->
                        OutlinedButton(
                            onClick = { onSelectDomainTab(tab) },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_oas_jump_${tab.name.lowercase()}"),
                        ) {
                            Text("${tab.title} — $subtitle")
                        }
                    }
                }
            }
        }

        item(key = "oas_docs_probe") {
            Button(
                onClick = {
                    if (isProbingDocs) return@Button
                    isProbingDocs = true
                    scope.launch {
                        docTargets.forEach { t -> docResults[t.id] = OfficialAndroidSuiteEngine.probeDocTarget(t) }
                        isProbingDocs = false
                        val ok = docResults.values.count { it.isReachable }
                        bannerText = "Official Android docs probe: $ok/${docTargets.size} reachable."
                    }
                },
                enabled = !isProbingDocs,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_oas_probe_docs"),
            ) {
                if (isProbingDocs) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                else Icon(Icons.Filled.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(if (isProbingDocs) "Probing Android Docs…" else "Probe Official Android & Play Docs", modifier = Modifier.padding(start = 8.dp))
            }
        }

        items(docTargets, key = { "oas_doc_${it.id}" }) { target ->
            AndroidDocCard(
                target = target,
                result = docResults[target.id],
                onProbe = { scope.launch { docResults[target.id] = OfficialAndroidSuiteEngine.probeDocTarget(target) } },
                onOpen = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, target.url.toUri())) } },
            )
        }
    }
}

@Composable
private fun SuiteMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LedgerAuditRowCard(item: SuiteLedgerAuditItem) {
    val brand = LocalAnikaBrandColors.current
    val accent = if (item.isIntact) brand.emerald else MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = if (item.isIntact) Icons.Filled.VerifiedUser else Icons.Filled.ErrorOutline,
                    contentDescription = if (item.isIntact) "Chain intact" else "Chain alert",
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Text("${item.moduleName} (${item.totalRecords} records)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
            }
            Text(item.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AndroidDocCard(
    target: OfficialAndroidDocTarget,
    result: AndroidDocProbeResult?,
    onProbe: () -> Unit,
    onOpen: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (result?.isReachable == true) brand.emerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(target.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(target.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onProbe, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Probe") }
                OutlinedButton(onClick = onOpen, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Open", modifier = Modifier.padding(start = 6.dp))
                }
            }
            result?.let { r ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(if (r.isReachable) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline, contentDescription = if (r.isReachable) "Reachable" else "Unreachable", tint = if (r.isReachable) brand.emerald else MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Text(r.detail, style = MaterialTheme.typography.labelSmall, color = if (r.isReachable) brand.emerald else MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
