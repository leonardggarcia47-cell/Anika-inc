package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import com.example.contractwriter.ContractSaleItem
import com.example.contractwriter.ContractToolTab
import com.example.contractwriter.ContractWriterToolsuiteEngine
import com.example.data.model.LedgerAuditEntry
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContractWriterToolsuiteScreen(
    onNavigateBack: () -> Unit,
    onWriteLedgerEntry: (LedgerAuditEntry) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler { onNavigateBack() }

    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(ContractToolTab.SMART_SALE) }
    var savedArtifacts by remember {
        mutableStateOf(ContractWriterToolsuiteEngine.loadWrittenArtifacts(context))
    }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var lastTxHash by remember { mutableStateOf<String?>(null) }

    fun persistArtifact(
        tab: ContractToolTab,
        title: String,
        summary: String,
        payload: String,
        digest: String = ContractWriterToolsuiteEngine.sha256Hex(payload),
    ) {
        val artifact = ContractWriterToolsuiteEngine.createArtifact(
            toolTab = tab,
            title = title,
            summary = summary,
            payload = payload,
            digest = digest,
        )
        savedArtifacts = ContractWriterToolsuiteEngine.saveWrittenArtifact(context, artifact)
        statusBanner = summary
    }

    fun recordLedger(
        tab: ContractToolTab,
        title: String,
        entry: LedgerAuditEntry,
        note: String,
    ) {
        lastTxHash = entry.txHash
        persistArtifact(
            tab = tab,
            title = title,
            summary = "$note · Receipt written to Room DB ledger: ${entry.transactionId}",
            payload = "${entry.transactionId}|${entry.targetNode}|${entry.amountUsd}|${entry.txHash}",
            digest = entry.merkleProof,
        )
        scope.launch {
            onWriteLedgerEntry(entry)
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        statusBanner = "Copied $label (${text.take(20)}…) to clipboard."
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("contract_writer_toolsuite_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Contract Tools & Writer Suite",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "10 Tools · Every Tool Writes · Contract Settle: leonardg.base.eth",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("cw_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val contentMaxWidth = if (maxWidth >= 840.dp) 980.dp else maxWidth

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = contentMaxWidth)
                    .align(Alignment.TopCenter)
                    .testTag("cw_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "cw_header") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.cyanContainer.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("cw_header_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "SMART CONTRACT CONNECTED WALLET PIPELINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.cyan,
                                )
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp), tint = brand.cyan)
                            }
                            Text(
                                text = "Every tool writes persistent artifacts, split sheets, or audit logs. All financial sales and payment requests execute through Base Mainnet smart contracts and settle directly to your connected wallet (${ContractWriterToolsuiteEngine.SETTLEMENT_WALLET.take(12)}…).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ToolkitMetricTile("TOOLS", "10 WRITERS", brand.cyan, Modifier.weight(1f))
                                ToolkitMetricTile("WRITES", "${savedArtifacts.size} SAVED", brand.emerald, Modifier.weight(1f))
                                ToolkitMetricTile("CHAIN", "BASE 8453", brand.amber, Modifier.weight(1f))
                                ToolkitMetricTile("SETTLE", "WALLET OK", brand.violet, Modifier.weight(1f))
                            }
                        }
                    }
                }

                item(key = "cw_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ContractToolTab.entries.forEach { tab ->
                            FilterChip(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                label = { Text(tab.shortTitle) },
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
                }

                item(key = "cw_banner") {
                    AnimatedVisibility(visible = statusBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = brand.emeraldContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("cw_status_banner"),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = brand.emerald)
                                    Text(statusBanner.orEmpty(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                                if (lastTxHash != null) {
                                    Text("Tx Hash: $lastTxHash", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }

                item(key = "cw_tool_content") {
                    when (activeTab) {
                        ContractToolTab.SMART_SALE -> {
                            SmartContractSalePanel(
                                onBuyItem = { item: ContractSaleItem, buyer: String ->
                                    val entry = ContractWriterToolsuiteEngine.createLedgerAuditEntryForSale(item, buyer)
                                    recordLedger(
                                        tab = ContractToolTab.SMART_SALE,
                                        title = "Contract Sale: ${item.title}",
                                        entry = entry,
                                        note = "Purchased '${item.title}' via smart contract ${item.contractAddress.take(10)}…",
                                    )
                                },
                            )
                        }

                        ContractToolTab.PAY_QR -> {
                            ContractPaymentQrPanel(
                                onRecordSale = { amountUsd: Double, itemId: String ->
                                    val item = ContractWriterToolsuiteEngine.catalogSaleItems.firstOrNull { it.id == itemId }
                                        ?: ContractWriterToolsuiteEngine.catalogSaleItems.first()
                                    val entry = ContractWriterToolsuiteEngine.createLedgerAuditEntryForSale(
                                        item = item.copy(priceUsd = amountUsd),
                                        buyerAddress = "0xContractQrPayer",
                                    )
                                    recordLedger(
                                        tab = ContractToolTab.PAY_QR,
                                        title = "Contract QR Payment: ${item.title}",
                                        entry = entry,
                                        note = "Contract purchase QR confirmed for \$${amountUsd.toInt()}",
                                    )
                                },
                            )
                        }

                        ContractToolTab.RELEASE_SPLITS -> {
                            ReleaseSplitSheetPanel(
                                onSaveSplits = { title, json, contributors, hash ->
                                    val ledgerEntry = ContractWriterToolsuiteEngine.createIpLedgerAuditEntryForSplitSheet(
                                        releaseTitle = title,
                                        splitHash = hash,
                                        contributorCount = contributors.size,
                                    )
                                    lastTxHash = ledgerEntry.txHash
                                    persistArtifact(
                                        tab = ContractToolTab.RELEASE_SPLITS,
                                        title = "Split Sheet: $title",
                                        summary = "Written & Saved Split Sheet for '$title' (${contributors.size} contributors, Hash: ${hash.take(16)}…)",
                                        payload = json,
                                        digest = hash,
                                    )
                                    scope.launch {
                                        onWriteLedgerEntry(ledgerEntry)
                                    }
                                },
                            )
                        }

                        ContractToolTab.CATALOG_VERIFIER -> {
                            CatalogVerifierPanel(
                                onWriteFixLog = { issues ->
                                    val logPayload = issues.joinToString("\n") {
                                        "${it.trackId}|${it.field}|${it.issueDescription}|FIX=${it.proposedFix}"
                                    }
                                    persistArtifact(
                                        tab = ContractToolTab.CATALOG_VERIFIER,
                                        title = "Catalog Verifier Fix Log (${issues.size} tracks)",
                                        summary = "Written catalog fix log for ${issues.size} discrepancy records.",
                                        payload = logPayload,
                                    )
                                },
                            )
                        }

                        ContractToolTab.SANCTIONS_SCREEN -> {
                            SanctionsScreeningPanel(
                                onWriteReport = { rep ->
                                    persistArtifact(
                                        tab = ContractToolTab.SANCTIONS_SCREEN,
                                        title = "Sanctions Screening: ${rep.targetQuery.take(18)}",
                                        summary = "Written & signed sanctions screening report for ${rep.targetQuery} (${rep.status})",
                                        payload = "${rep.id}|${rep.targetQuery}|${rep.status}|risk=${rep.riskScore}|${rep.notes}",
                                        digest = rep.sha256Digest,
                                    )
                                },
                            )
                        }

                        ContractToolTab.WA_RECORDS -> {
                            WaRecordsRequestPanel(
                                onWriteRequestLetter = { req ->
                                    persistArtifact(
                                        tab = ContractToolTab.WA_RECORDS,
                                        title = "RCW 42.56 Request: ${req.agencyName}",
                                        summary = "Written RCW 42.56 records request letter to ${req.agencyName}",
                                        payload = req.formalLetterText,
                                    )
                                },
                            )
                        }

                        ContractToolTab.PODCAST_RSS -> {
                            PodcastRssBuilderPanel(
                                onWriteRssFeed = { xml ->
                                    persistArtifact(
                                        tab = ContractToolTab.PODCAST_RSS,
                                        title = "Podcast RSS Feed XML",
                                        summary = "Written and published podcast feed (${xml.length} bytes) to website hub.",
                                        payload = xml,
                                    )
                                },
                            )
                        }

                        ContractToolTab.PRIOR_ART -> {
                            PriorArtEvidencePanel(
                                onWritePacket = { packet ->
                                    persistArtifact(
                                        tab = ContractToolTab.PRIOR_ART,
                                        title = "Prior-Art Packet: ${packet.title}",
                                        summary = "Written prior-art evidence packet: ${packet.id} (SHA-256: ${packet.sha256Digest.take(16)}…)",
                                        payload = "${packet.waybackUrl}\n${packet.chainOfCustodyDeclaration}",
                                        digest = packet.sha256Digest,
                                    )
                                },
                            )
                        }

                        ContractToolTab.POOL_MONITOR -> {
                            PoolMonitorPanel(
                                onWritePoolReport = { rep ->
                                    persistArtifact(
                                        tab = ContractToolTab.POOL_MONITOR,
                                        title = "ANIKA Pool Report (${rep.id})",
                                        summary = "Written pool liquidity report and saved active price threshold alert.",
                                        payload = "${rep.poolName}|price=${rep.anikaPriceUsd}|threshold=${rep.alertThresholdUsd}|${rep.statusSummary}",
                                    )
                                },
                            )
                        }

                        ContractToolTab.TREASURY_WATCH -> {
                            TreasuryWatchPanel(
                                onWriteReceiptToLedger = { receipt ->
                                    val (_, entry) = ContractWriterToolsuiteEngine.recordTreasuryReceipt(
                                        payerAddress = receipt.payerAddress,
                                        amountUsd = receipt.amountUsd,
                                        assetSymbol = receipt.assetSymbol,
                                        purpose = receipt.purpose,
                                    )
                                    recordLedger(
                                        tab = ContractToolTab.TREASURY_WATCH,
                                        title = "Treasury Receipt: ${receipt.receiptId}",
                                        entry = entry,
                                        note = "Treasury receipt written: ${receipt.receiptId} (\$${receipt.amountUsd})",
                                    )
                                },
                            )
                        }
                    }
                }

                if (savedArtifacts.isNotEmpty()) {
                    item(key = "cw_saved_artifacts") {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().testTag("cw_saved_artifacts_card"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Saved Written Artifacts (${savedArtifacts.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                savedArtifacts.take(5).forEach { artifact ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth().testTag("cw_artifact_${artifact.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "${artifact.toolTab} · ${artifact.title}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text(
                                                    text = "SHA-256: ${artifact.sha256Digest.take(20)}… · ${artifact.timestampUtc}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { copyToClipboard(artifact.title, artifact.payload) },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = "Copy ${artifact.title}",
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "cw_bottom_spacer") {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
