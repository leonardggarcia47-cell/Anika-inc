package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.androidtools.AndroidDocumentExportHelper
import com.example.legalai.AttorneyReferralBrief
import com.example.legalai.CourtFilingPacket
import com.example.legalai.FilingPacketInput
import com.example.legalai.FilingPacketType
import com.example.legalai.LandmarkCaseEntry
import com.example.legalai.LawDictionaryEntry
import com.example.legalai.LawyerFilingAndCaseLawAiEngine
import com.example.legalai.LegalAiResearchResult
import com.example.legalai.LegalDomain
import com.example.legalai.LegalFilingChainStatus
import com.example.legalai.LegalPortalProbeResult
import com.example.legalai.LegalPortalTarget
import com.example.legalai.LegalPracticeToolsEngine
import com.example.legalai.SheriffOversightAndMdConnectionEngine
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

private enum class LegalAiTab(val label: String, val tag: String) {
    LEGAL_AI("Legal AI", "tab_lai_ai"),
    SHERIFF_OVERSIGHT_MD("Sheriff Oversight (.md)", "tab_lai_sheriff_md"),
    FILING_SKILLS("Filing Skills", "tab_lai_skills"),
    PRACTICE_TOOLS("Practice Tools", "tab_lai_practice"),
    CASE_LAW("Case Law", "tab_lai_cases"),
    DICTIONARY("Law Dictionary", "tab_lai_dict"),
    FILING_TOOLS("Filing Tools", "tab_lai_filing"),
    LAWYER_BRIDGE("Lawyer Bridge", "tab_lai_bridge"),
}

@Composable
fun LawyerFilingAndCaseLawAiSection(
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(LegalAiTab.LEGAL_AI) }
    var bannerText by remember { mutableStateOf<String?>(null) }

    // 1. Legal AI State
    var aiQuery by remember { mutableStateOf("Compare standards under 42 U.S.C. § 1983 excessive force (Graham v. Connor) and municipal liability (Monell).") }
    var aiLoading by remember { mutableStateOf(false) }
    var aiStreamingText by remember { mutableStateOf("") }
    var aiResult by remember { mutableStateOf<LegalAiResearchResult?>(null) }
    var aiError by remember { mutableStateOf<String?>(null) }

    // 2. Case Law State
    var caseSearch by remember { mutableStateOf("") }
    var caseDomainFilter by remember { mutableStateOf<LegalDomain?>(null) }
    val filteredCases = remember(caseSearch, caseDomainFilter) {
        LawyerFilingAndCaseLawAiEngine.searchCases(caseSearch, caseDomainFilter)
    }

    // 3. Law Dictionary State
    var dictSearch by remember { mutableStateOf("") }
    var dictDomainFilter by remember { mutableStateOf<LegalDomain?>(null) }
    val filteredDict = remember(dictSearch, dictDomainFilter) {
        LawyerFilingAndCaseLawAiEngine.searchDictionary(dictSearch, dictDomainFilter)
    }

    // 4. Filing Packet State
    var filingType by remember { mutableStateOf(FilingPacketType.CIVIL_RIGHTS_1983_COMPLAINT) }
    var filingCourt by remember { mutableStateOf("U.S. District Court") }
    var filingCaseNo by remember { mutableStateOf("") }
    var filingPlaintiff by remember { mutableStateOf("Plaintiff / Movant") }
    var filingDefendant by remember { mutableStateOf("Defendant / Respondent") }
    var filingTitle by remember { mutableStateOf("Draft Civil Rights Complaint Outline") }
    var filingFacts by remember { mutableStateOf("") }
    var filingRelief by remember { mutableStateOf("") }
    var filingCites by remember { mutableStateOf("42 U.S.C. § 1983; Graham v. Connor, 490 U.S. 386 (1989); Monell v. DSS, 436 U.S. 658 (1978)") }
    var filingFiler by remember { mutableStateOf("") }
    var filings by remember { mutableStateOf(LawyerFilingAndCaseLawAiEngine.loadFilingPackets(context)) }
    var filingChain by remember { mutableStateOf(LawyerFilingAndCaseLawAiEngine.verifyFilingChain(context)) }

    // 4b. Legal Practice Tools State
    var practiceState by remember {
        mutableStateOf(
            LegalPracticeUiState(
                evidenceList = LegalPracticeToolsEngine.loadEvidenceRecords(context),
                evidenceChain = LegalPracticeToolsEngine.verifyEvidenceChain(context),
                chronology = LegalPracticeToolsEngine.loadChronology(context),
                timeEntries = LegalPracticeToolsEngine.loadTimeEntries(context),
            ),
        )
    }

    // 4c. Sheriff Oversight & Qualified Immunity Markdown Graph State
    var sheriffState by remember {
        mutableStateOf(
            SheriffOversightUiState(
                nodes = SheriffOversightAndMdConnectionEngine.loadNodes(context),
                chain = SheriffOversightAndMdConnectionEngine.verifyMdChain(context),
            ),
        )
    }

    // 5. Lawyer Bridge & Court Portals State
    var briefTitle by remember { mutableStateOf("Civil Rights / Criminal Defense Review") }
    var briefDomain by remember { mutableStateOf(LegalDomain.CIVIL_RIGHTS) }
    var briefJurisdiction by remember { mutableStateOf("Federal / U.S. District Court") }
    var briefOpposing by remember { mutableStateOf("") }
    var briefDeadline by remember { mutableStateOf("") }
    var briefLinkedRef by remember { mutableStateOf("") }
    var briefNotes by remember { mutableStateOf("") }
    var briefs by remember { mutableStateOf(LawyerFilingAndCaseLawAiEngine.loadAttorneyBriefs(context)) }
    val portals = LawyerFilingAndCaseLawAiEngine.legalPortals
    val portalResults = remember { mutableStateMapOf<String, LegalPortalProbeResult>() }
    var isProbingPortals by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("lawyer_ai_filing_section"),
    ) {
        item(key = "lai_header") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Balance,
                            contentDescription = "Legal AI, case law, dictionary, and court filing tools",
                            tint = brand.cyan,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = "Legal AI, Case Law & Court Filing Bridge",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = LawyerFilingAndCaseLawAiEngine.NOTICE,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        bannerText?.let { msg ->
            item(key = "lai_banner") {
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

        item(key = "lai_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LegalAiTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag(tab.tag),
                    )
                }
            }
        }

        when (selectedTab) {
            LegalAiTab.LEGAL_AI -> {
                item(key = "lai_ai_prompts") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "42 U.S.C. § 1983 & Monell" to "Explain elements of a 42 U.S.C. § 1983 civil rights claim including Monell municipal liability and qualified immunity.",
                            "Motion to Suppress (4th Amend.)" to "Outline Fourth Amendment grounds for a criminal motion to suppress citing Mapp v. Ohio, Terry v. Ohio, and Katz v. United States.",
                            "Brady & Giglio Disclosure" to "Explain prosecutorial disclosure obligations under Brady v. Maryland and Giglio v. United States in criminal cases.",
                            "Miranda Warnings" to "Summarize Miranda v. Arizona custodial interrogation rules and suppression remedies.",
                        ).forEach { (label, prompt) ->
                            FilterChip(
                                selected = false,
                                onClick = { aiQuery = prompt },
                                label = { Text(label) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                    }
                }

                item(key = "lai_ai_box") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Firebase AI Legal Research (Grounded in Built-In Case Law & Dictionary)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            OutlinedTextField(
                                value = aiQuery,
                                onValueChange = { aiQuery = it },
                                label = { Text("Ask Civil Rights, Criminal, Constitutional, or IP Law Question") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("input_lai_query"),
                            )
                            Button(
                                onClick = {
                                    if (aiLoading) return@Button
                                    aiLoading = true
                                    aiError = null
                                    aiResult = null
                                    aiStreamingText = ""
                                    scope.launch {
                                        val res = LawyerFilingAndCaseLawAiEngine.runLegalAiResearch(
                                            userQuestion = aiQuery,
                                            onStreamChunk = { partial -> aiStreamingText = partial },
                                        )
                                        aiLoading = false
                                        res.onSuccess { result ->
                                            aiResult = result
                                            aiStreamingText = ""
                                            bannerText = "Analysis completed via ${result.modelUsed}."
                                        }.onFailure { err ->
                                            aiError = err.message ?: "Legal AI service unavailable."
                                        }
                                    }
                                },
                                enabled = !aiLoading,
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_lai_run_ai"),
                            ) {
                                if (aiLoading) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = if (aiLoading) "Researching with Case Law Context…" else "Run Grounded Legal AI Analysis",
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                    }
                }

                if (aiLoading && aiStreamingText.isNotBlank()) {
                    item(key = "lai_ai_streaming") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(aiStreamingText, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(14.dp))
                        }
                    }
                }

                aiError?.let { err ->
                    item(key = "lai_ai_error") {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = "AI error", tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(20.dp))
                                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }

                aiResult?.let { result ->
                    item(key = "lai_ai_result") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Model: ${result.modelUsed} · Grounded Response",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = brand.emerald,
                                    )
                                    Row {
                                        IconButton(onClick = {
                                            onCopyText("Legal AI Research", result.responseText)
                                            bannerText = "Copied Legal AI research analysis."
                                        }) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy AI research", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = {
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "Legal Research Note")
                                                putExtra(Intent.EXTRA_TEXT, result.responseText)
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(share, "Share Legal Analysis")) }
                                        }) {
                                            Icon(Icons.Filled.Share, contentDescription = "Share AI research", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                if (result.groundedCases.isNotEmpty()) {
                                    Text(
                                        text = "Grounded Cases: ${result.groundedCases.joinToString(" · ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.cyan,
                                    )
                                }
                                if (result.groundedTerms.isNotEmpty()) {
                                    Text(
                                        text = "Dictionary Terms: ${result.groundedTerms.joinToString(" · ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(result.responseText, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            LegalAiTab.FILING_SKILLS -> {
                item(key = "lai_filing_skills_panel") {
                    CourtFilingSkillsPanel(
                        initialDraftText = buildString {
                            if (filingFacts.isNotBlank()) appendLine(filingFacts)
                            if (filingCites.isNotBlank()) appendLine(filingCites)
                            if (filingRelief.isNotBlank()) appendLine(filingRelief)
                        },
                        caseNumber = filingCaseNo,
                        courtName = filingCourt,
                        filerName = filingFiler,
                        opposingParty = filingDefendant,
                        onCopyText = onCopyText,
                        onBanner = { msg -> bannerText = msg },
                    )
                }
            }

            LegalAiTab.SHERIFF_OVERSIGHT_MD -> {
                sheriffOversightMdItems(
                    state = sheriffState,
                    onStateChange = { sheriffState = it },
                    onCopyText = onCopyText,
                    onSendToFilingTools = { title, facts, cites ->
                        filingTitle = title
                        filingFacts = facts
                        filingCites = cites
                        filingType = FilingPacketType.CIVIL_RIGHTS_1983_COMPLAINT
                        selectedTab = LegalAiTab.FILING_TOOLS
                        bannerText = "Loaded sheriff oversight outline into § 1983 Filing Tools."
                    },
                    onBanner = { msg -> bannerText = msg },
                )
            }

            LegalAiTab.PRACTICE_TOOLS -> {
                legalPracticeToolsItems(
                    state = practiceState,
                    onStateChange = { practiceState = it },
                    onCopyText = onCopyText,
                    onExportChronologyToFacts = { text ->
                        filingFacts = text
                        selectedTab = LegalAiTab.FILING_TOOLS
                    },
                    onBanner = { msg -> bannerText = msg },
                )
            }

            LegalAiTab.CASE_LAW -> {
                item(key = "lai_case_search") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = caseSearch,
                            onValueChange = { caseSearch = it },
                            label = { Text("Search Landmark Cases (${filteredCases.size}/${LawyerFilingAndCaseLawAiEngine.landmarkCases.size})") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("input_lai_case_search"),
                        )
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = caseDomainFilter == null, onClick = { caseDomainFilter = null }, label = { Text("All") }, modifier = Modifier.minimumInteractiveComponentSize())
                            FilterChip(selected = caseDomainFilter == LegalDomain.CIVIL_RIGHTS, onClick = { caseDomainFilter = LegalDomain.CIVIL_RIGHTS }, label = { Text("Civil Rights") }, modifier = Modifier.minimumInteractiveComponentSize())
                            FilterChip(selected = caseDomainFilter == LegalDomain.CRIMINAL_LAW, onClick = { caseDomainFilter = LegalDomain.CRIMINAL_LAW }, label = { Text("Criminal Law") }, modifier = Modifier.minimumInteractiveComponentSize())
                        }
                    }
                }

                items(filteredCases, key = { "lai_case_${it.id}" }) { c ->
                    LandmarkCaseCard(
                        entry = c,
                        onAskAi = {
                            aiQuery = "Analyze ${c.caseName}, ${c.citation} (${c.year}) and how courts apply its standard today."
                            selectedTab = LegalAiTab.LEGAL_AI
                        },
                        onCiteInFiling = {
                            val citeStr = "${c.caseName}, ${c.citation} (${c.year})"
                            filingCites = if (filingCites.contains(c.citation)) filingCites else "$filingCites; $citeStr"
                            selectedTab = LegalAiTab.FILING_TOOLS
                            bannerText = "Cited ${c.caseName} inside Filing Tools."
                        },
                    )
                }
            }

            LegalAiTab.DICTIONARY -> {
                item(key = "lai_dict_search") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dictSearch,
                            onValueChange = { dictSearch = it },
                            label = { Text("Search Built-In Law Dictionary (${filteredDict.size}/${LawyerFilingAndCaseLawAiEngine.lawDictionary.size})") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("input_lai_dict_search"),
                        )
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = dictDomainFilter == null, onClick = { dictDomainFilter = null }, label = { Text("All") }, modifier = Modifier.minimumInteractiveComponentSize())
                            LegalDomain.entries.forEach { d ->
                                FilterChip(selected = dictDomainFilter == d, onClick = { dictDomainFilter = d }, label = { Text(d.label) }, modifier = Modifier.minimumInteractiveComponentSize())
                            }
                        }
                    }
                }

                items(filteredDict, key = { "lai_term_${it.term}" }) { term ->
                    DictionaryTermCard(
                        entry = term,
                        onAskAi = {
                            aiQuery = "Explain the legal doctrine '${term.term}' (${term.citation}) with practical civil rights or criminal procedure examples."
                            selectedTab = LegalAiTab.LEGAL_AI
                        },
                    )
                }
            }

            LegalAiTab.FILING_TOOLS -> {
                item(key = "lai_filing_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Court & Agency Document Filing Draft Builder", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilingPacketType.entries.forEach { pt ->
                                    FilterChip(
                                        selected = filingType == pt,
                                        onClick = {
                                            filingType = pt
                                            filingCourt = pt.courtLevel
                                            filingTitle = pt.label
                                        },
                                        label = { Text(pt.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Text(filingType.primaryCitation, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.cyan)
                            OutlinedTextField(value = filingCourt, onValueChange = { filingCourt = it }, label = { Text("Court / Agency") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = filingCaseNo, onValueChange = { filingCaseNo = it }, label = { Text("Case / Docket Number (if assigned)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = filingPlaintiff, onValueChange = { filingPlaintiff = it }, label = { Text("Plaintiff / Movant") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = filingDefendant, onValueChange = { filingDefendant = it }, label = { Text("Defendant") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            OutlinedTextField(value = filingTitle, onValueChange = { filingTitle = it }, label = { Text("Filing Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = filingFacts, onValueChange = { filingFacts = it }, label = { Text("Factual Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = filingCites, onValueChange = { filingCites = it }, label = { Text("Cited Authorities") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = filingRelief, onValueChange = { filingRelief = it }, label = { Text("Relief Requested") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = filingFiler, onValueChange = { filingFiler = it }, label = { Text("Attorney / Filer Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    val (pkt, updated) = LawyerFilingAndCaseLawAiEngine.createFilingPacket(
                                        context = context,
                                        input = FilingPacketInput(
                                            packetType = filingType,
                                            courtName = filingCourt,
                                            caseNumber = filingCaseNo,
                                            plaintiffOrMovant = filingPlaintiff,
                                            defendantOrRespondent = filingDefendant,
                                            filingTitle = filingTitle,
                                            factualSummary = filingFacts,
                                            reliefRequested = filingRelief,
                                            citedAuthorities = filingCites,
                                            attorneyOrFilerName = filingFiler,
                                        ),
                                    )
                                    filings = updated
                                    briefLinkedRef = pkt.packetId
                                    filingChain = LawyerFilingAndCaseLawAiEngine.verifyFilingChain(context)
                                    bannerText = "Drafted filing packet ${pkt.packetId} (SHA-256 hash-chained)."
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_lai_create_filing"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Generate Filing Draft Packet", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }

                item(key = "lai_filing_chain") {
                    FilingChainStatusCard(
                        status = filingChain,
                        onVerify = {
                            filingChain = LawyerFilingAndCaseLawAiEngine.verifyFilingChain(context)
                            bannerText = filingChain.message
                        },
                    )
                }

                items(filings.reversed(), key = { "lai_pkt_${it.packetId}" }) { pkt ->
                    FilingPacketCard(
                        packet = pkt,
                        onCopy = {
                            onCopyText(pkt.packetId, pkt.documentText)
                            bannerText = "Copied filing draft ${pkt.packetId}."
                        },
                        onShare = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Filing Draft — ${pkt.packetId}")
                                putExtra(Intent.EXTRA_TEXT, pkt.documentText)
                            }
                            runCatching { context.startActivity(Intent.createChooser(share, "Export ${pkt.packetId}")) }
                        },
                        onPrintPdf = {
                            val ok = AndroidDocumentExportHelper.printOrSavePdf(
                                context = context,
                                jobName = "Filing_${pkt.packetId}",
                                title = pkt.filingTitle,
                                bodyText = pkt.documentText,
                                footerHash = pkt.recordSha256,
                            )
                            bannerText = if (ok) "Opened Save-as-PDF for ${pkt.packetId}." else "Print framework unavailable."
                        },
                    )
                }
            }

            LegalAiTab.LAWYER_BRIDGE -> {
                item(key = "lai_brief_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Attorney Referral & Co-Counsel Brief Builder", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            OutlinedTextField(value = briefTitle, onValueChange = { briefTitle = it }, label = { Text("Matter Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LegalDomain.entries.forEach { d ->
                                    FilterChip(selected = briefDomain == d, onClick = { briefDomain = d }, label = { Text(d.label) }, modifier = Modifier.minimumInteractiveComponentSize())
                                }
                            }
                            OutlinedTextField(value = briefJurisdiction, onValueChange = { briefJurisdiction = it }, label = { Text("Jurisdiction / Court") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = briefOpposing, onValueChange = { briefOpposing = it }, label = { Text("Opposing Party") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = briefDeadline, onValueChange = { briefDeadline = it }, label = { Text("Key Deadline") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                            OutlinedTextField(value = briefLinkedRef, onValueChange = { briefLinkedRef = it }, label = { Text("Linked Filing/Permission ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = briefNotes, onValueChange = { briefNotes = it }, label = { Text("Summary & Questions for Counsel") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    val (b, updated) = LawyerFilingAndCaseLawAiEngine.createAttorneyBrief(
                                        context, briefTitle, briefDomain, briefJurisdiction, briefOpposing, briefDeadline, briefLinkedRef, briefNotes,
                                    )
                                    briefs = updated
                                    bannerText = "Prepared attorney brief ${b.briefId}."
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_lai_create_brief"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Build Attorney Handoff Brief", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }

                items(briefs, key = { "lai_brf_${it.briefId}" }) { b ->
                    BriefCard(
                        brief = b,
                        onCopy = { onCopyText(b.briefId, b.briefText); bannerText = "Copied brief ${b.briefId}." },
                        onShare = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Attorney Brief — ${b.briefId}")
                                putExtra(Intent.EXTRA_TEXT, b.briefText)
                            }
                            runCatching { context.startActivity(Intent.createChooser(share, "Share ${b.briefId}")) }
                        },
                        onPrintPdf = {
                            val ok = AndroidDocumentExportHelper.printOrSavePdf(
                                context = context,
                                jobName = "AttorneyBrief_${b.briefId}",
                                title = b.matterTitle,
                                bodyText = b.briefText,
                                footerHash = b.sha256,
                            )
                            bannerText = if (ok) "Opened Save-as-PDF for ${b.briefId}." else "Print framework unavailable."
                        },
                    )
                }

                item(key = "lai_portals_btn") {
                    Button(
                        onClick = {
                            if (isProbingPortals) return@Button
                            isProbingPortals = true
                            scope.launch {
                                portals.forEach { p -> portalResults[p.id] = LawyerFilingAndCaseLawAiEngine.probePortal(p) }
                                isProbingPortals = false
                                val ok = portalResults.values.count { it.isReachable }
                                bannerText = "Court/API portal probe: $ok/${portals.size} reachable."
                            }
                        },
                        enabled = !isProbingPortals,
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_lai_probe_portals"),
                    ) {
                        if (isProbingPortals) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                        else Icon(Icons.Filled.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (isProbingPortals) "Probing Court Portals…" else "Probe Official Court & Case Law Portals", modifier = Modifier.padding(start = 8.dp))
                    }
                }

                items(portals, key = { "lai_portal_${it.id}" }) { portal ->
                    LegalPortalCard(
                        target = portal,
                        result = portalResults[portal.id],
                        onProbe = { scope.launch { portalResults[portal.id] = LawyerFilingAndCaseLawAiEngine.probePortal(portal) } },
                        onOpen = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, portal.url.toUri())) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun LandmarkCaseCard(entry: LandmarkCaseEntry, onAskAi: () -> Unit, onCiteInFiling: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${entry.domain.label} · ${entry.year} · ${entry.citation}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
            Text(entry.caseName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(entry.constitutionalHook, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.emerald)
            Text(entry.holding, style = MaterialTheme.typography.bodySmall)
            Text("Standard: ${entry.legalStandard}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onAskAi, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Ask AI") }
                OutlinedButton(onClick = onCiteInFiling, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Cite in Filing") }
            }
        }
    }
}

@Composable
private fun DictionaryTermCard(entry: LawDictionaryEntry, onAskAi: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${entry.domain.label} · ${entry.citation}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
            Text(entry.term, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(entry.definition, style = MaterialTheme.typography.bodySmall)
            Text("Example: ${entry.exampleUsage}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onAskAi, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Explain with AI") }
        }
    }
}

@Composable
private fun FilingChainStatusCard(status: LegalFilingChainStatus, onVerify: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    val accent = if (status.isIntact) brand.emerald else MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(if (status.isIntact) Icons.Filled.VerifiedUser else Icons.Filled.ErrorOutline, contentDescription = "Filing chain status", tint = accent, modifier = Modifier.size(18.dp))
                Text(status.message, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = accent)
            }
            Text("Head: ${status.headHash}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onVerify, modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_lai_verify_filings")) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Verify Filing Chain", modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun FilingPacketCard(packet: CourtFilingPacket, onCopy: () -> Unit, onShare: () -> Unit, onPrintPdf: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${packet.packetId} · ${packet.packetType.label}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = brand.emerald, modifier = Modifier.weight(1f))
                Row {
                    IconButton(onClick = onCopy) { Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${packet.packetId}", modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = onPrintPdf) { Icon(Icons.Filled.Print, contentDescription = "Print PDF ${packet.packetId}", modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = "Share ${packet.packetId}", modifier = Modifier.size(18.dp)) }
                }
            }
            Text("${packet.courtName} — ${packet.plaintiffOrMovant} v. ${packet.defendantOrRespondent}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
            Text("SHA-256: ${packet.recordSha256}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BriefCard(brief: AttorneyReferralBrief, onCopy: () -> Unit, onShare: () -> Unit, onPrintPdf: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${brief.briefId} · ${brief.domain.label}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = brand.cyan, modifier = Modifier.weight(1f))
                Row {
                    IconButton(onClick = onCopy) { Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${brief.briefId}", modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = onPrintPdf) { Icon(Icons.Filled.Print, contentDescription = "Print PDF ${brief.briefId}", modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = "Share ${brief.briefId}", modifier = Modifier.size(18.dp)) }
                }
            }
            Text(brief.matterTitle, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
            Text("Jurisdiction: ${brief.jurisdiction} · Deadline: ${brief.keyDeadline.ifBlank { "TBD" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LegalPortalCard(target: LegalPortalTarget, result: LegalPortalProbeResult?, onProbe: () -> Unit, onOpen: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (result?.isReachable == true) brand.emerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(target.category, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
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
