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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ucc.CheckStatus
import com.example.ucc.ComplianceGrade
import com.example.ucc.ComplianceSubject
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.RegistrySearchRecord
import com.example.ucc.RegistrySearchTab
import com.example.ucc.RegistrySource
import com.example.ucc.UccCorporateRegistrySearchEngine
import com.example.ucc.UccHttpTransport
import com.example.ui.components.BusinessLicensingUccPanel
import com.example.ui.components.LawEnforcementAuditPanel
import com.example.ui.components.UccDmvConstitutionalAuditPanel
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UccCorporateRegistrySearchScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
) {
    BackHandler { onNavigateBack() }

    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(RegistrySearchTab.SEARCH) }
    var selectedSource by remember { mutableStateOf(RegistrySource.ALL) }
    var searchQuery by remember { mutableStateOf("DENVER") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<RegistrySearchRecord>>(emptyList()) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    var subject by remember {
        mutableStateOf(
            ComplianceSubject(
                entityName = "DENVER COMMERCIAL HOLDINGS LLC",
                jurisdiction = "US-CO",
                filingNumber = "2024-UCC-109284",
                filingDate = "2024-03-15",
                securedParty = "FIRST COMMERCIAL CAPITAL CORP",
                collateralDescription = "All equipment, accounts, inventory, and general intangibles.",
                leiNumber = "",
                cikNumber = "",
                caseNotes = "Initial UCC Article 9 compliance review.",
            ),
        )
    }

    var customFindings by remember { mutableStateOf<Map<String, CheckStatus>>(emptyMap()) }
    var customNotes by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var directorySearchQuery by remember { mutableStateOf("") }

    val dirEntries = remember(directorySearchQuery) {
        val q = directorySearchQuery.trim().lowercase()
        if (q.isBlank()) {
            UccCorporateRegistrySearchEngine.stateSosDirectory
        } else {
            UccCorporateRegistrySearchEngine.stateSosDirectory.filter {
                it.stateName.lowercase().contains(q) ||
                    it.stateCode.lowercase().contains(q) ||
                    it.uccPortalName.lowercase().contains(q)
            }
        }
    }

    val evaluation = remember(subject, customFindings, customNotes) {
        UccCorporateRegistrySearchEngine.evaluateCompliance(subject, customFindings, customNotes)
    }

    val exportBundle = remember(evaluation) {
        UccCorporateRegistrySearchEngine.exportVerificationCertificate(evaluation)
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(exportBundle.jsonDossier.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { statusBanner = "Saved ucc-compliance-certificate.json (${exportBundle.jsonDossier.length} bytes)" },
                onFailure = { statusBanner = "Save failed: ${it.localizedMessage}" },
            )
        }
    }

    val saveHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(exportBundle.htmlCertificate.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { statusBanner = "Saved ucc-compliance-certificate.html (${exportBundle.htmlCertificate.length} bytes)" },
                onFailure = { statusBanner = "Save failed: ${it.localizedMessage}" },
            )
        }
    }

    fun executeSearch() {
        if (!isSearching) {
            scope.launch {
                isSearching = true
                statusBanner = null
                val records = UccCorporateRegistrySearchEngine.searchRegistries(
                    source = selectedSource,
                    query = searchQuery,
                    transport = transport,
                )
                searchResults = records
                isSearching = false
                statusBanner = "Search completed · ${records.size} record(s) retrieved from ${selectedSource.label}."
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("ucc_corporate_registry_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = UccCorporateRegistrySearchEngine.MODULE_TITLE,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${selectedSource.shortLabel} · ${searchResults.size} Results · Score ${evaluation.scorePercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("ucc_back_btn"),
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
                    .testTag("ucc_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "ucc_header") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.cyanContainer.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("ucc_header_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "STATE & FEDERAL OPEN DATA REGISTRY VERIFICATION",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.cyan,
                            )
                            Text(
                                text = UccCorporateRegistrySearchEngine.MODULE_SUBTITLE,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ToolkitMetricTile("REGISTRIES", "4", brand.cyan, Modifier.weight(1f))
                                ToolkitMetricTile("RESULTS", "${searchResults.size}", brand.emerald, Modifier.weight(1f))
                                ToolkitMetricTile("COMPLIANCE", "${evaluation.scorePercent}%", if (evaluation.grade == ComplianceGrade.COMPLIANT_PASS) brand.emerald else brand.amber, Modifier.weight(1f))
                                ToolkitMetricTile("GRADE", evaluation.grade.badge, if (evaluation.grade == ComplianceGrade.NON_COMPLIANT_FAIL) MaterialTheme.colorScheme.error else brand.cyan, Modifier.weight(1f))
                            }
                        }
                    }
                }

                item(key = "ucc_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RegistrySearchTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                RegistrySearchTab.SEARCH -> Icons.Filled.Search
                                RegistrySearchTab.VERIFICATION -> Icons.Filled.VerifiedUser
                                RegistrySearchTab.DIRECTORY -> Icons.Filled.Language
                                RegistrySearchTab.EXPORT -> Icons.Filled.Folder
                                RegistrySearchTab.DMV_AUDIT -> Icons.Filled.Balance
                                RegistrySearchTab.BUSINESS_LICENSING -> Icons.Filled.Business
                                RegistrySearchTab.LAW_ENFORCEMENT_AUDIT -> Icons.Filled.Policy
                            }
                            FilterChip(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(tab.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = brand.cyanContainer,
                                    selectedLabelColor = brand.cyan,
                                    selectedLeadingIconColor = brand.cyan,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag(tab.tag),
                            )
                        }
                    }
                }

                item(key = "ucc_banner") {
                    AnimatedVisibility(visible = statusBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = brand.emeraldContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("ucc_banner_surface"),
                        ) {
                            Text(
                                text = statusBanner.orEmpty(),
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                when (activeTab) {
                    RegistrySearchTab.SEARCH -> {
                        item(key = "ucc_search_controls") {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().testTag("ucc_search_box"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "Query State & Federal Registries",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        RegistrySource.entries.forEach { src ->
                                            FilterChip(
                                                selected = selectedSource == src,
                                                onClick = { selectedSource = src },
                                                label = { Text(src.shortLabel) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = brand.cyanContainer,
                                                    selectedLabelColor = brand.cyan,
                                                ),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag(src.tag),
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        label = { Text("Debtor / Entity Name, Filing Number, LEI, or CIK") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("ucc_query_input"),
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Try: ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.CenterVertically),
                                        )
                                        listOf("DENVER", "APPLE", "HOLDINGS", "0000320193", "").forEach { sample ->
                                            SuggestionChip(
                                                onClick = {
                                                    searchQuery = sample
                                                    executeSearch()
                                                },
                                                label = { Text(if (sample.isEmpty()) "Recent Filings" else sample) },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = { executeSearch() },
                                        enabled = !isSearching,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("ucc_execute_search_btn"),
                                    ) {
                                        if (isSearching) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Connecting to Open Data APIs…")
                                        } else {
                                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Search Selected Registry")
                                        }
                                    }
                                }
                            }
                        }

                        if (searchResults.isEmpty() && !isSearching) {
                            item(key = "ucc_empty_results") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Ready to Query Live Open Registries",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Tap 'Search Selected Registry' to retrieve live records from Colorado SOS SODA (UCC & Entities), GLEIF LEI v1, and SEC EDGAR.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        items(items = searchResults, key = { it.id }) { record ->
                            RegistrySearchResultCard(
                                record = record,
                                onVerifyCompliance = { rec ->
                                    subject = subject.copy(
                                        entityName = rec.entityOrDebtorName,
                                        jurisdiction = rec.jurisdiction,
                                        filingNumber = rec.recordNumber,
                                        filingDate = rec.filingOrRegistrationDate.take(10),
                                        caseNotes = "Imported from ${rec.source.label}: ${rec.recordNumber}",
                                    )
                                    activeTab = RegistrySearchTab.VERIFICATION
                                    statusBanner = "Loaded ${rec.entityOrDebtorName} into Compliance Verification workbench."
                                },
                            )
                        }
                    }

                    RegistrySearchTab.VERIFICATION -> {
                        item(key = "ucc_eval_hero") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (evaluation.grade == ComplianceGrade.COMPLIANT_PASS) brand.emerald else brand.amber,
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("ucc_eval_hero_card"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "UCC Article 9 Compliance Scorecard",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (evaluation.grade == ComplianceGrade.COMPLIANT_PASS) brand.emerald.copy(alpha = 0.18f) else brand.amber.copy(alpha = 0.18f),
                                        ) {
                                            Text(
                                                text = evaluation.grade.label,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (evaluation.grade == ComplianceGrade.COMPLIANT_PASS) brand.emerald else brand.amber,
                                            )
                                        }
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ToolkitMetricTile("SCORE", "${evaluation.scorePercent}%", brand.cyan, Modifier.weight(1f))
                                        ToolkitMetricTile("PASS", "${evaluation.passedCount}", brand.emerald, Modifier.weight(1f))
                                        ToolkitMetricTile("REVIEW", "${evaluation.reviewCount}", brand.amber, Modifier.weight(1f))
                                        ToolkitMetricTile("FLAGGED", "${evaluation.flaggedCount}", MaterialTheme.colorScheme.error, Modifier.weight(1f))
                                    }

                                    if (evaluation.uccLapseDateEstimate != null) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (evaluation.isInContinuationWindow) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f) else brand.cyanContainer.copy(alpha = 0.35f),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    text = "5-Year Statutory Lapse Date: ${evaluation.uccLapseDateEstimate}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (evaluation.isInContinuationWindow) {
                                                    Text(
                                                        text = "IN CONTINUATION WINDOW",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.error,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "ucc_subject_inputs") {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier.fillMaxWidth().testTag("ucc_subject_card"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Evaluation Subject Details",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = subject.entityName,
                                            onValueChange = { subject = subject.copy(entityName = it) },
                                            label = { Text("Debtor Legal Name") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.3f).testTag("ucc_input_debtor"),
                                        )
                                        OutlinedTextField(
                                            value = subject.jurisdiction,
                                            onValueChange = { subject = subject.copy(jurisdiction = it) },
                                            label = { Text("Jurisdiction (e.g. US-CO)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(0.9f).testTag("ucc_input_jurisdiction"),
                                        )
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = subject.filingNumber,
                                            onValueChange = { subject = subject.copy(filingNumber = it) },
                                            label = { Text("UCC-1 Filing ID") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("ucc_input_filing_id"),
                                        )
                                        OutlinedTextField(
                                            value = subject.filingDate,
                                            onValueChange = { subject = subject.copy(filingDate = it) },
                                            label = { Text("Filing Date (YYYY-MM-DD)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("ucc_input_filing_date"),
                                        )
                                    }

                                    OutlinedTextField(
                                        value = subject.securedParty,
                                        onValueChange = { subject = subject.copy(securedParty = it) },
                                        label = { Text("Secured Party Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("ucc_input_secured_party"),
                                    )

                                    OutlinedTextField(
                                        value = subject.collateralDescription,
                                        onValueChange = { subject = subject.copy(collateralDescription = it) },
                                        label = { Text("Collateral Description (UCC § 9-108)") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth().testTag("ucc_input_collateral"),
                                    )
                                }
                            }
                        }

                        items(items = UccCorporateRegistrySearchEngine.complianceControls, key = { it.id }) { ctl ->
                            val st = evaluation.controlFindings[ctl.id] ?: CheckStatus.UNREVIEWED
                            val note = evaluation.findingNotes[ctl.id].orEmpty()
                            ComplianceControlCard(
                                control = ctl,
                                currentStatus = st,
                                note = note,
                                onStatusChange = { newSt ->
                                    customFindings = customFindings + (ctl.id to newSt)
                                },
                                onNoteChange = { newNote ->
                                    customNotes = customNotes + (ctl.id to newNote)
                                },
                            )
                        }
                    }

                    RegistrySearchTab.DIRECTORY -> {
                        item(key = "ucc_dir_filter") {
                            OutlinedTextField(
                                value = directorySearchQuery,
                                onValueChange = { directorySearchQuery = it },
                                label = { Text("Filter state filing offices (e.g., Colorado, Delaware, California)…") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("ucc_dir_search_input"),
                            )
                        }

                        items(items = dirEntries, key = { it.stateCode }) { entry ->
                            StateSosDirectoryCard(entry = entry)
                        }
                    }

                    RegistrySearchTab.EXPORT -> {
                        item(key = "ucc_export_card") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().testTag("ucc_export_card"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "UCC & Corporate Due Diligence Certificate",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Exports the verified compliance evaluation, open registry findings, UCC 5-year lapse estimate, and statutory controls as machine-readable JSON or printable HTML5 certificate.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "SHA-256: ${exportBundle.sha256Digest.take(40)}…",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = brand.emerald,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = { saveJsonLauncher.launch("ucc-compliance-certificate.json") },
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .testTag("ucc_save_json_btn"),
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Save JSON")
                                        }
                                        OutlinedButton(
                                            onClick = { saveHtmlLauncher.launch("ucc-compliance-certificate.html") },
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .testTag("ucc_save_html_btn"),
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Save HTML")
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                copyUccText(context, "UCC Due Diligence Memo", exportBundle.memorandumText)
                                                statusBanner = "Copied Due Diligence Memorandum (${exportBundle.memorandumText.length} chars)."
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .testTag("ucc_copy_memo_btn"),
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Copy Memo")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                shareUccText(context, "UCC Due Diligence Certificate", exportBundle.memorandumText)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .testTag("ucc_share_btn"),
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    RegistrySearchTab.DMV_AUDIT -> {
                        item(key = "ucc_dmv_audit_panel_item") {
                            UccDmvConstitutionalAuditPanel(
                                onCopyText = { label, text ->
                                    copyUccText(context, label, text)
                                    statusBanner = "Copied $label."
                                },
                                onOpenUrl = { url ->
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    }

                    RegistrySearchTab.BUSINESS_LICENSING -> {
                        item(key = "ucc_biz_licensing_panel_item") {
                            BusinessLicensingUccPanel(
                                onCopyText = { label, text ->
                                    copyUccText(context, label, text)
                                    statusBanner = "Copied $label."
                                },
                                onOpenUrl = { url ->
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    }

                    RegistrySearchTab.LAW_ENFORCEMENT_AUDIT -> {
                        item(key = "ucc_le_audit_panel_item") {
                            LawEnforcementAuditPanel(
                                onCopyText = { label, text ->
                                    copyUccText(context, label, text)
                                    statusBanner = "Copied $label."
                                },
                                onOpenUrl = { url ->
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    }
                }

                item(key = "ucc_bottom_spacer") {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

private fun copyUccText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareUccText(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, subject).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
}
