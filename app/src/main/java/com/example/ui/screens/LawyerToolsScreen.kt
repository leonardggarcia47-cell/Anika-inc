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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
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
import com.example.ucc.DraftedLegalInstrument
import com.example.ucc.LawyerToolTab
import com.example.ucc.LawyerToolsAndConnectionsEngine
import com.example.ucc.LegalConnectionProbeStatus
import com.example.ucc.LegalSearchSnapshot
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.UccHttpTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LawyerToolsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
    onOpenRoute: (String) -> Unit = {},
) {
    BackHandler { onNavigateBack() }

    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(LawyerToolTab.LEGAL_RESEARCH) }
    var searchQuery by remember { mutableStateOf("appropriations") }
    var isSearching by remember { mutableStateOf(false) }
    var searchSnapshot by remember { mutableStateOf<LegalSearchSnapshot?>(null) }

    var isProbing by remember { mutableStateOf(false) }
    var probeResults by remember { mutableStateOf<List<LegalConnectionProbeStatus>>(emptyList()) }

    var savedDeadlines by remember { mutableStateOf(LawyerToolsAndConnectionsEngine.loadDeadlines(context)) }
    var conflictMatters by remember { mutableStateOf(LawyerToolsAndConnectionsEngine.loadConflictMatters(context)) }
    var savedDrafts by remember { mutableStateOf(LawyerToolsAndConnectionsEngine.loadDrafts(context)) }

    var draftSubject by remember { mutableStateOf("Notice of Constitutional & Statutory Record Demand") }
    var draftFacts by remember { mutableStateOf("Pursuant to U.S. Constitution Art. I § 9 cl. 7, FRCP Rule 37(e), and 5 U.S.C. § 552.") }
    var pendingExportDraft by remember { mutableStateOf<DraftedLegalInstrument?>(null) }
    var pendingExportPair by remember { mutableStateOf<Pair<String, String>?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val saveDraftLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri: Uri? ->
        val draft = pendingExportDraft
        val pair = pendingExportPair
        if (uri != null && pair != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pair.second.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { statusBanner = "Saved ${pair.first} (${pair.second.length} bytes)" },
                onFailure = { statusBanner = "Save failed: ${it.localizedMessage}" },
            )
            pendingExportPair = null
        } else if (uri != null && draft != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(draft.bodyText.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { statusBanner = "Saved ${draft.id}.txt (${draft.bodyText.length} bytes)" },
                onFailure = { statusBanner = "Save failed: ${it.localizedMessage}" },
            )
        }
    }

    fun openOfficialHttps(url: String) {
        if (!url.startsWith("https://")) return
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("lawyer_tools_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Lawyer Tools, Automation & Skills",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "CourtListener · Playbooks · Redact · LEDES · 26 Skills",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("law_back_btn"),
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
                    .testTag("law_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "law_header") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.cyanContainer.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("law_header_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "PRACTITIONER TOOLS & OFFICIAL COURT CHANNELS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.cyan,
                                )
                                Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp), tint = brand.cyan)
                            }
                            Text(
                                text = LawyerToolsAndConnectionsEngine.PROFESSIONAL_NOTICE,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ToolkitMetricTile("PORTALS", "${LawyerToolsAndConnectionsEngine.officialConnections.size} OFFICIAL", brand.cyan, Modifier.weight(1f))
                                ToolkitMetricTile("DEADLINES", "${savedDeadlines.size} SAVED", brand.emerald, Modifier.weight(1f))
                                ToolkitMetricTile("MATTERS", "${conflictMatters.size} INDEX", brand.amber, Modifier.weight(1f))
                                ToolkitMetricTile("DRAFTS", "${savedDrafts.size} FILES", brand.violet, Modifier.weight(1f))
                            }
                        }
                    }
                }

                item(key = "law_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LawyerToolTab.entries.forEach { tab ->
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

                item(key = "law_banner") {
                    AnimatedVisibility(visible = statusBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = brand.emeraldContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("law_status_banner"),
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

                item(key = "law_content") {
                    when (activeTab) {
                        LawyerToolTab.LEGAL_RESEARCH -> {
                            LegalResearchPanel(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                isLoading = isSearching,
                                snapshot = searchSnapshot,
                                onSearchCourtListener = {
                                    scope.launch {
                                        isSearching = true
                                        searchSnapshot = LawyerToolsAndConnectionsEngine.searchCourtListenerOpinions(transport, searchQuery)
                                        isSearching = false
                                    }
                                },
                                onSearchEcfr = {
                                    scope.launch {
                                        isSearching = true
                                        searchSnapshot = LawyerToolsAndConnectionsEngine.searchEcfrRegulations(transport, searchQuery)
                                        isSearching = false
                                    }
                                },
                                onSearchFedReg = {
                                    scope.launch {
                                        isSearching = true
                                        searchSnapshot = LawyerToolsAndConnectionsEngine.searchFederalRegister(transport, searchQuery)
                                        isSearching = false
                                    }
                                },
                                onOpenUrl = ::openOfficialHttps,
                                onSendToDrafter = { caption, cite ->
                                    draftSubject = caption
                                    draftFacts = cite
                                    activeTab = LawyerToolTab.FILING_DRAFTER
                                },
                            )
                        }

                        LawyerToolTab.CONNECTIONS -> {
                            OfficialLegalConnectionsPanel(
                                probeResults = probeResults,
                                isProbing = isProbing,
                                onRunProbes = {
                                    scope.launch {
                                        isProbing = true
                                        probeResults = LawyerToolsAndConnectionsEngine.probeOfficialConnections(transport)
                                        isProbing = false
                                    }
                                },
                                onOpenUrl = ::openOfficialHttps,
                            )
                        }

                        LawyerToolTab.DEADLINES -> {
                            CourtDeadlinesPanel(
                                savedDeadlines = savedDeadlines,
                                onSaveDeadline = { dl ->
                                    savedDeadlines = LawyerToolsAndConnectionsEngine.saveDeadline(context, dl)
                                    statusBanner = "Saved deadline ${dl.dueDate} (${dl.ruleType.citation})."
                                },
                            )
                        }

                        LawyerToolTab.CONFLICTS -> {
                            ConflictCheckPanel(
                                matters = conflictMatters,
                                onAddMatter = { matter, client, adverse, counsel ->
                                    conflictMatters = LawyerToolsAndConnectionsEngine.addConflictMatter(context, matter, client, adverse, counsel)
                                    statusBanner = "Indexed matter '$matter' for conflict checks."
                                },
                            )
                        }

                        LawyerToolTab.FILING_DRAFTER -> {
                            LegalFilingDrafterPanel(
                                initialSubject = draftSubject,
                                initialFacts = draftFacts,
                                savedDrafts = savedDrafts,
                                onSaveDraft = { doc ->
                                    savedDrafts = LawyerToolsAndConnectionsEngine.saveDraft(context, doc)
                                    statusBanner = "Drafted & archived ${doc.id} (${doc.template.label})."
                                },
                                onCopyText = { label, text ->
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                                    statusBanner = "Copied $label to clipboard."
                                },
                                onExportDraftText = { doc ->
                                    pendingExportDraft = doc
                                    saveDraftLauncher.launch("${doc.id}.txt")
                                },
                                onShareDraft = { doc ->
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, doc.captionOrSubject)
                                        putExtra(Intent.EXTRA_TEXT, doc.bodyText)
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent.createChooser(send, "Share Legal Instrument").apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            },
                                        )
                                    }
                                },
                            )
                        }

                        LawyerToolTab.AUTOMATION -> {
                            LawyerAutomationPanel(
                                transport = transport,
                                onCopyText = { label, text ->
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                                    statusBanner = "Copied $label to clipboard."
                                },
                                onExportFile = { fileName, content ->
                                    pendingExportPair = fileName to content
                                    saveDraftLauncher.launch(fileName)
                                },
                                onNotify = { msg -> statusBanner = msg },
                                onDataChanged = {
                                    savedDeadlines = LawyerToolsAndConnectionsEngine.loadDeadlines(context)
                                    savedDrafts = LawyerToolsAndConnectionsEngine.loadDrafts(context)
                                },
                            )
                        }

                        LawyerToolTab.ALL_SKILLS -> {
                            UniversalSkillsPanel(
                                onOpenRoute = onOpenRoute,
                                onCopyText = { label, text ->
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
                                    statusBanner = "Copied $label to clipboard."
                                },
                                onExportFile = { fileName, content ->
                                    pendingExportPair = fileName to content
                                    saveDraftLauncher.launch(fileName)
                                },
                                onNotify = { msg -> statusBanner = msg },
                            )
                        }
                    }
                }

                item(key = "law_bottom_spacer") {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
