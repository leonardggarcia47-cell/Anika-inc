package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.contractwriter.ContractWriterToolsuiteEngine
import com.example.contractwriter.PodcastFeedItem
import com.example.contractwriter.PoolLiquidityReport
import com.example.contractwriter.PriorArtSnapshot
import com.example.contractwriter.SanctionsReport
import com.example.contractwriter.SplitContributor
import com.example.contractwriter.TrackAuditIssue
import com.example.contractwriter.TreasuryReceipt
import com.example.contractwriter.WaPublicRecordsRequest
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun ReleaseSplitSheetPanel(
    onSaveSplits: (String, String, List<SplitContributor>, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var releaseTitle by remember { mutableStateOf("Pacific Northwest Resonance (Master 432Hz)") }
    var isrc by remember { mutableStateOf("US-XYZ-26-00042") }
    var upc by remember { mutableStateOf("198000123456") }
    var masterVerified by remember { mutableStateOf(true) }
    var metadataVerified by remember { mutableStateOf(true) }
    var proCleared by remember { mutableStateOf(true) }
    var contractAnchored by remember { mutableStateOf(true) }

    val contributors = remember {
        listOf(
            SplitContributor("1", "Leonard Joseph Garcia", "Master Producer / Writer", 70.0, "BMI (IPI 0098453)", ContractWriterToolsuiteEngine.SETTLEMENT_WALLET),
            SplitContributor("2", "Anika Audio Engineer", "Co-Producer / Sound Lab", 20.0, "ASCAP", "0x389cC9023f7b9D1128A7F68fCf3D6014910E3f33"),
            SplitContributor("3", "Bellevue Media Guild", "Mastering / Publishing", 10.0, "BMI", "0xF36cC00aF2861Ed9527B6Ad8CF463fae64576E2c"),
        )
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth().testTag("cw_splits_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tool #3: Release Readiness & Split Sheet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = releaseTitle,
                onValueChange = { releaseTitle = it },
                label = { Text("Release Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cw_splits_title_input"),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = isrc,
                    onValueChange = { isrc = it },
                    label = { Text("ISRC Code") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("cw_splits_isrc_input"),
                )
                OutlinedTextField(
                    value = upc,
                    onValueChange = { upc = it },
                    label = { Text("UPC Code") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("cw_splits_upc_input"),
                )
            }

            Text("Release Readiness Checklist", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            val checklistItems = listOf(
                Triple("24-bit / 432Hz Master Stems Verified", masterVerified) { v: Boolean -> masterVerified = v },
                Triple("ISRC & UPC Registered", metadataVerified) { v: Boolean -> metadataVerified = v },
                Triple("PRO Writer Splits Signed (100%)", proCleared) { v: Boolean -> proCleared = v },
                Triple("IP Vault Contract Metadata Anchored", contractAnchored) { v: Boolean -> contractAnchored = v },
            )
            checklistItems.forEachIndexed { idx, (label, checked, onChecked) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Checkbox(
                        checked = checked,
                        onCheckedChange = onChecked,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("cw_splits_check_$idx"),
                    )
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }
            }

            Text("Contributor Splits (Total: ${contributors.sumOf { it.splitPercent }}%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            contributors.forEach { c ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${c.name} (${c.role})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text("${c.splitPercent}%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                }
            }

            Button(
                onClick = {
                    val checklist = checklistItems.map { it.first to it.second }
                    val (json, hash) = ContractWriterToolsuiteEngine.generateSplitSheetReport(
                        releaseTitle = releaseTitle,
                        isrc = isrc,
                        upc = upc,
                        contributors = contributors,
                        readinessChecklist = checklist,
                    )
                    onSaveSplits(releaseTitle, json, contributors, hash)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cw_splits_save_btn"),
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Write & Save Split Sheet to IP Ledger")
            }
        }
    }
}

@Composable
fun CatalogVerifierPanel(
    onWriteFixLog: (List<TrackAuditIssue>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val issues = remember { ContractWriterToolsuiteEngine.auditCatalogTracks(null) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth().testTag("cw_catalog_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tool #4: Music Catalog Verifier + Fix Log", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("Identified ${issues.size} metadata discrepancies in catalog master feeds:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            issues.forEach { issue ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (issue.severity == "HIGH") brand.amber.copy(alpha = 0.6f) else brand.cyan.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${issue.trackId} · ${issue.trackTitle}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(issue.field, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                        }
                        Text("Issue: ${issue.issueDescription}", style = MaterialTheme.typography.bodySmall)
                        Text("Fix: ${issue.proposedFix}", style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                    }
                }
            }

            Button(
                onClick = { onWriteFixLog(issues) },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cw_catalog_fix_btn"),
            ) {
                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Write Mismatch Records & Correction Draft")
            }
        }
    }
}

@Composable
fun SanctionsScreeningPanel(
    onWriteReport: (SanctionsReport) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var queryInput by remember { mutableStateOf("0x389cC9023f7b9D1128A7F68fCf3D6014910E3f33") }
    var report by remember { mutableStateOf<SanctionsReport?>(null) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth().testTag("cw_sanctions_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tool #5: Sanctions Screening + Report Writer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = queryInput,
                onValueChange = { queryInput = it },
                label = { Text("Counterparty Name or EVM 0x Wallet Address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cw_sanctions_input"),
            )

            Button(
                onClick = {
                    val rep = ContractWriterToolsuiteEngine.screenNameOrWallet(queryInput)
                    report = rep
                    onWriteReport(rep)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cw_sanctions_run_btn"),
            ) {
                Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Screen Name / Wallet & Write Signed Report")
            }

            if (report != null) {
                val rep = report!!
                val color = if (rep.status == "CLEARED_LOW_RISK") brand.emerald else MaterialTheme.colorScheme.error
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = color.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("cw_sanctions_result"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(rep.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color)
                            Text("Risk: ${rep.riskScore}/100", style = MaterialTheme.typography.labelSmall, color = color)
                        }
                        Text(rep.notes, style = MaterialTheme.typography.bodySmall)
                        Text("Signed Hash: ${rep.sha256Digest}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
fun WaRecordsRequestPanel(
    onWriteRequestLetter: (WaPublicRecordsRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var agencyName by remember { mutableStateOf("Pierce County Auditor's Office") }
    var recordDescription by remember { mutableStateOf("Commercial filings, UCC fixture recordings, and corporate documents for Anika Incorporated.") }
    var dateRange by remember { mutableStateOf("2020-01-01 through 2026-12-31") }
    var generatedRequest by remember { mutableStateOf<WaPublicRecordsRequest?>(null) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth().testTag("cw_wa_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tool #6: Washington Records + Request Writer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = agencyName,
                onValueChange = { agencyName = it },
                label = { Text("Agency Name (e.g. Pierce County Auditor, WA SOS)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cw_wa_agency_input"),
            )
            OutlinedTextField(
                value = recordDescription,
                onValueChange = { recordDescription = it },
                label = { Text("Specific Identifiable Records Description") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("cw_wa_desc_input"),
            )

            Button(
                onClick = {
                    val req = ContractWriterToolsuiteEngine.buildWaPublicRecordsRequest(
                        agencyName = agencyName,
                        requesterName = "Leonard Joseph Garcia / Anika Incorporated",
                        requesterAddress = "13617 NE 20th Street, Bellevue, WA 98005",
                        requesterEmail = "legal-ops@anika-inc.com",
                        recordDescription = recordDescription,
                        dateRange = dateRange,
                    )
                    generatedRequest = req
                    onWriteRequestLetter(req)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cw_wa_write_btn"),
            ) {
                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Write Formal RCW 42.56 Request Letter")
            }

            if (generatedRequest != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().testTag("cw_wa_letter_preview"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Generated Letter (${generatedRequest!!.responseDeadlineDays}-day statutory response clock):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.cyan)
                        Text(generatedRequest!!.formalLetterText.take(240) + "…", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
fun PodcastRssBuilderPanel(
    onWriteRssFeed: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var showTitle by remember { mutableStateOf("Anika Frequency & Tech Radio") }
    var showDescription by remember { mutableStateOf("Official 432Hz music sessions, legal engineering, and Base Mainnet updates from Anika Incorporated.") }
    var generatedXml by remember { mutableStateOf<String?>(null) }

    val sampleEpisodes = remember {
        listOf(
            PodcastFeedItem("EP-001", "Ep. 1: 432Hz Acoustic Principles & Base Settlement", "https://anika-inc.com/audio/ep01.mp3", 1840, 44200000L, "Mon, 15 Dec 2026 12:00:00 GMT", "Deep dive into 432Hz harmonic acoustic tuning."),
            PodcastFeedItem("EP-002", "Ep. 2: Smart Contract Sales & IP Collateral Vaults", "https://anika-inc.com/audio/ep02.mp3", 2120, 50800000L, "Wed, 24 Dec 2026 14:30:00 GMT", "How onchain contracts settle directly to creator wallets."),
        )
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth().testTag("cw_rss_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tool #7: Podcast/Audio RSS Builder", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = showTitle,
                onValueChange = { showTitle = it },
                label = { Text("Podcast Show Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cw_rss_title_input"),
            )
            OutlinedTextField(
                value = showDescription,
                onValueChange = { showDescription = it },
                label = { Text("Show Description") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("cw_rss_desc_input"),
            )

            Button(
                onClick = {
                    val xml = ContractWriterToolsuiteEngine.buildPodcastRssFeedXml(showTitle, showDescription, sampleEpisodes)
                    generatedXml = xml
                    onWriteRssFeed(xml)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cw_rss_write_btn"),
            ) {
                Icon(Icons.Filled.RssFeed, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Write & Publish Podcast Feed XML")
            }

            if (generatedXml != null) {
                Text("Published XML Feed (${generatedXml!!.length} bytes) to website hub.", style = MaterialTheme.typography.labelSmall, color = brand.emerald)
            }
        }
    }
}

@Composable
fun PriorArtEvidencePanel(
    onWritePacket: (PriorArtSnapshot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var title by remember { mutableStateOf("432Hz Harmonic Frequency Master Patent & Audio Release") }
    var targetUrl by remember { mutableStateOf("https://anika-inc.com/music/432hz-resonance") }
    var claims by remember { mutableStateOf("Prior-art sound synthesis algorithm published prior to third-party filing.") }
    var packet by remember { mutableStateOf<PriorArtSnapshot?>(null) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth().testTag("cw_art_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tool #8: Prior-Art Evidence Writer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Evidence Asset Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cw_art_title_input"),
            )
            OutlinedTextField(
                value = targetUrl,
                onValueChange = { targetUrl = it },
                label = { Text("Published URL (Internet Archive snapshot)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cw_art_url_input"),
            )

            Button(
                onClick = {
                    val p = ContractWriterToolsuiteEngine.createPriorArtEvidencePacket(title, targetUrl, claims)
                    packet = p
                    onWritePacket(p)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cw_art_write_btn"),
            ) {
                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Write Evidence Packet with SHA-256")
            }

            if (packet != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().testTag("cw_art_packet_preview"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Verified Prior-Art Packet: ${packet!!.id}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                        Text("Wayback URL: ${packet!!.waybackUrl}", style = MaterialTheme.typography.labelSmall)
                        Text("SHA-256 Digest: ${packet!!.sha256Digest}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
fun PoolMonitorPanel(
    onWritePoolReport: (PoolLiquidityReport) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var reserveAnikaInput by remember { mutableStateOf("1500000.0") }
    var reserveUsdcInput by remember { mutableStateOf("750000.0") }
    var alertThresholdInput by remember { mutableStateOf("0.40") }
    var report by remember { mutableStateOf<PoolLiquidityReport?>(null) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth().testTag("cw_pool_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tool #9: ANIKA Pool Monitor + Alert/Report Writer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = reserveAnikaInput,
                    onValueChange = { reserveAnikaInput = it },
                    label = { Text("\$ANIKA Reserve") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("cw_pool_anika_input"),
                )
                OutlinedTextField(
                    value = reserveUsdcInput,
                    onValueChange = { reserveUsdcInput = it },
                    label = { Text("USDC Reserve") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("cw_pool_usdc_input"),
                )
            }
            OutlinedTextField(
                value = alertThresholdInput,
                onValueChange = { alertThresholdInput = it },
                label = { Text("Price Alert Threshold USD") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cw_pool_threshold_input"),
            )

            Button(
                onClick = {
                    val anika = reserveAnikaInput.toDoubleOrNull() ?: 1500000.0
                    val usdc = reserveUsdcInput.toDoubleOrNull() ?: 750000.0
                    val thresh = alertThresholdInput.toDoubleOrNull() ?: 0.40
                    val rep = ContractWriterToolsuiteEngine.generatePoolReport(anika, usdc, thresh)
                    report = rep
                    onWritePoolReport(rep)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cw_pool_write_btn"),
            ) {
                Icon(Icons.Filled.QueryStats, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Write Pool Report & Set Alert")
            }

            if (report != null) {
                Text(report!!.statusSummary, style = MaterialTheme.typography.bodySmall, color = brand.emerald)
            }
        }
    }
}

@Composable
fun TreasuryWatchPanel(
    onWriteReceiptToLedger: (TreasuryReceipt) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var payerAddress by remember { mutableStateOf("0x389cC9023f7b9D1128A7F68fCf3D6014910E3f33") }
    var amountUsdInput by remember { mutableStateOf("500.0") }
    var purpose by remember { mutableStateOf("IP License & Sound Lab Master Asset Purchase") }
    var lastReceipt by remember { mutableStateOf<TreasuryReceipt?>(null) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth().testTag("cw_treasury_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Tool #10: Treasury Watch + Receipt Writer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "Incoming contract payments settle directly to your connected wallet (${ContractWriterToolsuiteEngine.SETTLEMENT_WALLET.take(12)}…). Writes official receipts directly to the Room DB ledger.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = payerAddress,
                onValueChange = { payerAddress = it },
                label = { Text("Payer / Counterparty Address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cw_treasury_payer_input"),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountUsdInput,
                    onValueChange = { amountUsdInput = it },
                    label = { Text("Amount USD") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("cw_treasury_amount_input"),
                )
                OutlinedTextField(
                    value = purpose,
                    onValueChange = { purpose = it },
                    label = { Text("Purpose") },
                    singleLine = true,
                    modifier = Modifier.weight(1.5f).testTag("cw_treasury_purpose_input"),
                )
            }

            Button(
                onClick = {
                    val usd = amountUsdInput.toDoubleOrNull() ?: 500.0
                    val (rec, _) = ContractWriterToolsuiteEngine.recordTreasuryReceipt(payerAddress, usd, "USDC", purpose)
                    lastReceipt = rec
                    onWriteReceiptToLedger(rec)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cw_treasury_write_btn"),
            ) {
                Icon(Icons.Filled.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Write Formal Receipt to Room DB Ledger")
            }

            if (lastReceipt != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("cw_treasury_receipt_view"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("RECEIPT WRITTEN: ${lastReceipt!!.receiptId}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                        Text("Amount: \$${lastReceipt!!.amountUsd} · Settled to: ${lastReceipt!!.beneficiaryAddress.take(14)}…", style = MaterialTheme.typography.labelSmall)
                        Text("Tx Hash: ${lastReceipt!!.txHash.take(24)}…", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
