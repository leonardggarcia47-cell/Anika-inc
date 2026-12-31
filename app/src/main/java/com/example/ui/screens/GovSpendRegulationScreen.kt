package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ucc.GovSpendRegulationEngine
import com.example.ucc.GovSpendTab
import com.example.ucc.LiveSpendAuditSnapshot
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.UccHttpTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GovSpendRegulationScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
) {
    BackHandler { onNavigateBack() }

    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(GovSpendTab.LIVE_AUDIT) }
    var rules by remember { mutableStateOf(GovSpendRegulationEngine.loadRules(context)) }
    var auditTrail by remember { mutableStateOf(GovSpendRegulationEngine.loadAuditTrail(context)) }
    var savedPackets by remember { mutableStateOf(GovSpendRegulationEngine.loadSavedPackets(context)) }

    var agencyFilter by remember { mutableStateOf("") }
    var awardKeyword by remember { mutableStateOf("consulting") }
    var isLoadingLive by remember { mutableStateOf(false) }
    var liveSnapshot by remember { mutableStateOf<LiveSpendAuditSnapshot?>(null) }

    var writerAgency by remember { mutableStateOf("U.S. Federal Agency") }
    var writerAmount by remember { mutableStateOf(1_000_000.0) }
    var writerFinding by remember { mutableStateOf("Appropriations Clause (Art. I § 9 cl. 7) & Anti-Deficiency Act review") }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val chainVerification = remember(auditTrail) {
        GovSpendRegulationEngine.verifyAuditChain(auditTrail)
    }
    val dossierBundle = remember(rules, auditTrail, savedPackets) {
        GovSpendRegulationEngine.exportDossierBundle(rules, auditTrail, savedPackets)
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(dossierBundle.jsonExport.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { statusBanner = "Saved gov-spend-regulation.json (${dossierBundle.jsonExport.length} bytes)" },
                onFailure = { statusBanner = "Export failed: ${it.localizedMessage}" },
            )
        }
    }

    val saveHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(dossierBundle.htmlExport.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { statusBanner = "Saved gov-spend-regulation.html (${dossierBundle.htmlExport.length} bytes)" },
                onFailure = { statusBanner = "Export failed: ${it.localizedMessage}" },
            )
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("gov_spend_regulation_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Government Spend Regulation",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Art. I § 9 cl. 7 · Anti-Deficiency · CICA · USAspending",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("gsr_back_btn"),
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
                    .testTag("gsr_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "gsr_header") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.cyanContainer.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("gsr_header_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "APPROPRIATIONS CLAUSE & SPEND REGULATION",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.cyan,
                                )
                                Icon(Icons.Filled.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp), tint = brand.cyan)
                            }
                            Text(
                                text = GovSpendRegulationEngine.CONSTITUTIONAL_ANCHOR,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ToolkitMetricTile("RULES", "${rules.count { it.isEnabled }} ACTIVE", brand.cyan, Modifier.weight(1f))
                                ToolkitMetricTile("AUDITS", "${auditTrail.size} LOGGED", brand.emerald, Modifier.weight(1f))
                                ToolkitMetricTile("PACKETS", "${savedPackets.size} SAVED", brand.amber, Modifier.weight(1f))
                                ToolkitMetricTile("CHAIN", if (chainVerification.valid) "VALID" else "ERR", brand.violet, Modifier.weight(1f))
                            }
                        }
                    }
                }

                item(key = "gsr_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GovSpendTab.entries.forEach { tab ->
                            FilterChip(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                label = { Text(tab.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = brand.cyanContainer,
                                    selectedLabelColor = brand.cyan,
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag(tab.tag),
                            )
                        }
                    }
                }

                item(key = "gsr_banner") {
                    AnimatedVisibility(visible = statusBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = brand.emeraldContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("gsr_status_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = brand.emerald)
                                Text(statusBanner.orEmpty(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item(key = "gsr_content") {
                    when (activeTab) {
                        GovSpendTab.LIVE_AUDIT -> {
                            LiveSpendAuditPanel(
                                agencyFilter = agencyFilter,
                                onAgencyFilterChange = { agencyFilter = it },
                                awardKeyword = awardKeyword,
                                onAwardKeywordChange = { awardKeyword = it },
                                isLoading = isLoadingLive,
                                snapshot = liveSnapshot,
                                onFetchAgencies = {
                                    scope.launch {
                                        isLoadingLive = true
                                        liveSnapshot = GovSpendRegulationEngine.fetchTopTierAgencyBudgets(transport, agencyFilter)
                                        isLoadingLive = false
                                    }
                                },
                                onSearchAwards = {
                                    scope.launch {
                                        isLoadingLive = true
                                        liveSnapshot = GovSpendRegulationEngine.searchFlaggedAwards(transport, awardKeyword)
                                        isLoadingLive = false
                                    }
                                },
                                onFetchTreasuryMts = {
                                    scope.launch {
                                        isLoadingLive = true
                                        liveSnapshot = GovSpendRegulationEngine.fetchTreasuryMtsOutlays(transport)
                                        isLoadingLive = false
                                    }
                                },
                                onFlagAgencyToWriter = { agency, amount, finding ->
                                    writerAgency = agency
                                    writerAmount = amount
                                    writerFinding = finding
                                    activeTab = GovSpendTab.ACTION_WRITER
                                },
                            )
                        }

                        GovSpendTab.SPEND_RULES -> {
                            SpendRulesEditorPanel(
                                rules = rules,
                                onToggleRule = { id ->
                                    rules = GovSpendRegulationEngine.toggleRule(context, rules, id)
                                    statusBanner = "Updated rule status."
                                },
                                onAddRule = { code, title, citation, cat, req, threshold, remedy ->
                                    rules = GovSpendRegulationEngine.upsertCustomRule(
                                        context = context,
                                        current = rules,
                                        code = code,
                                        title = title,
                                        citation = citation,
                                        category = cat,
                                        requirement = req,
                                        thresholdLabel = threshold,
                                        remedy = remedy,
                                    )
                                    statusBanner = "Saved spend rule '$code: $title'."
                                },
                                onResetBaseline = {
                                    rules = GovSpendRegulationEngine.resetBaselineRules(context)
                                    statusBanner = "Reset 12 baseline spending regulation rules."
                                },
                            )
                        }

                        GovSpendTab.CAP_OVERRUN -> {
                            SpendCapOverrunPanel(
                                activeRules = rules,
                                onEvaluateAndLog = { input, result ->
                                    auditTrail = GovSpendRegulationEngine.appendAuditEntry(
                                        context = context,
                                        eval = result,
                                        enactedUsd = input.enactedAppropriationUsd,
                                        obligatedUsd = input.obligationsUsd,
                                    )
                                    writerAgency = input.agencyName
                                    writerAmount = input.obligationsUsd
                                    writerFinding = result.summary
                                    statusBanner = "Appended ${result.evaluationId} (${result.status}) to hash-chained audit trail."
                                },
                            )
                        }

                        GovSpendTab.ACTION_WRITER -> {
                            SpendActionWriterPanel(
                                initialAgency = writerAgency,
                                initialAmountUsd = writerAmount,
                                initialFinding = writerFinding,
                                rules = rules,
                                savedPackets = savedPackets,
                                onSavePacket = { pkt ->
                                    savedPackets = GovSpendRegulationEngine.savePacket(context, pkt)
                                    statusBanner = "Written & saved ${pkt.packetId} (${pkt.actionType.label})."
                                },
                                onCopyText = { label, text ->
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                                    statusBanner = "Copied $label to clipboard."
                                },
                                onOpenUrl = { url ->
                                    if (url.startsWith("https://")) {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                },
                                            )
                                        }
                                    }
                                },
                            )
                        }

                        GovSpendTab.AUDIT_TRAIL -> {
                            SpendAuditTrailPanel(
                                auditTrail = auditTrail,
                                verification = chainVerification,
                                onExportJson = { saveJsonLauncher.launch("gov-spend-regulation.json") },
                                onExportHtml = { saveHtmlLauncher.launch("gov-spend-regulation.html") },
                                onShareJson = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Government Spend Regulation Dossier")
                                        putExtra(Intent.EXTRA_TEXT, dossierBundle.jsonExport)
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent.createChooser(send, "Share Dossier").apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    }
                }

                item(key = "gsr_bottom_spacer") {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
