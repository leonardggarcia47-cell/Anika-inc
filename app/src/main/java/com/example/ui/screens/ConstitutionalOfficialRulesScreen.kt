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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ucc.ConstitutionalOfficialRulesEngine
import com.example.ucc.OfficialBranch
import com.example.ucc.OfficialRulesTab
import com.example.ucc.OfficialRulesWorkspaceState
import com.example.ucc.RuleAuditFinding
import com.example.ucc.RuleDraft
import com.example.ucc.RuleLifecycleStatus
import com.example.ucc.RuleValidationResult
import com.example.ui.theme.LocalAnikaBrandColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConstitutionalOfficialRulesScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    persistState: Boolean = true,
    initialStateOverride: OfficialRulesWorkspaceState? = null,
) {
    BackHandler { onNavigateBack() }

    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current

    var workspace by remember {
        mutableStateOf(
            initialStateOverride
                ?: if (persistState) ConstitutionalOfficialRulesEngine.loadState(context)
                else ConstitutionalOfficialRulesEngine.initialState(),
        )
    }

    fun updateWorkspace(next: OfficialRulesWorkspaceState) {
        workspace = next
        if (persistState) ConstitutionalOfficialRulesEngine.saveState(context, next)
    }

    var activeTab by remember { mutableStateOf(OfficialRulesTab.RULEBOOK) }
    var branchFilter by remember { mutableStateOf(OfficialBranch.ALL) }
    var statusFilter by remember { mutableStateOf<RuleLifecycleStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedDiffIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var editingRuleId by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf(RuleDraft()) }
    var lastValidation by remember { mutableStateOf<RuleValidationResult?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val filteredRules = remember(workspace.rules, branchFilter, statusFilter, searchQuery) {
        ConstitutionalOfficialRulesEngine.filterRules(workspace.rules, branchFilter, statusFilter, searchQuery)
    }
    val scorecard = remember(workspace) { ConstitutionalOfficialRulesEngine.computeScorecard(workspace) }
    val exportBundle = remember(workspace) { ConstitutionalOfficialRulesEngine.exportBundle(workspace) }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(exportBundle.jsonManifest.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { statusBanner = "Saved constitutional-rules.json (${exportBundle.jsonManifest.length} bytes)" },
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
                    out.write(exportBundle.htmlReport.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { statusBanner = "Saved constitutional-rules.html (${exportBundle.htmlReport.length} bytes)" },
                onFailure = { statusBanner = "Save failed: ${it.localizedMessage}" },
            )
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("constitutional_official_rules_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Constitutional Rules & Editor",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${scorecard.totalRules} Rules · ${scorecard.customizedOrEdited} Custom/Edited · ${scorecard.violationCount} Flagged",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("cor_back_btn"),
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
                    .testTag("cor_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "cor_header") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.cyanContainer.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "CONSTITUTIONAL RULES FOR GOVERNMENT OFFICIALS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.cyan,
                            )
                            Text(
                                text = ConstitutionalOfficialRulesEngine.PLATFORM_HEADER,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ToolkitMetricTile("RULES", "${scorecard.totalRules}", brand.cyan, Modifier.weight(1f))
                                ToolkitMetricTile("EDITED", "${scorecard.customizedOrEdited}", brand.amber, Modifier.weight(1f))
                                ToolkitMetricTile("FLAGGED", "${scorecard.violationCount}", MaterialTheme.colorScheme.error, Modifier.weight(1f))
                                ToolkitMetricTile("CHAIN", if (scorecard.chainValid) "OK" else "ERR", if (scorecard.chainValid) brand.emerald else MaterialTheme.colorScheme.error, Modifier.weight(1f))
                            }
                        }
                    }
                }

                item(key = "cor_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OfficialRulesTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                OfficialRulesTab.RULEBOOK -> Icons.Filled.Gavel
                                OfficialRulesTab.EDITOR -> Icons.Filled.Edit
                                OfficialRulesTab.AUDIT -> Icons.Filled.VerifiedUser
                                OfficialRulesTab.HISTORY_EXPORT -> Icons.Filled.History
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
                                modifier = Modifier.minimumInteractiveComponentSize().testTag(tab.tag),
                            )
                        }
                    }
                }

                item(key = "cor_banner") {
                    AnimatedVisibility(visible = statusBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = brand.emeraldContainer.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("cor_status_banner"),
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
                    OfficialRulesTab.RULEBOOK -> {
                        item(key = "cor_filters") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    label = { Text("Search code, citation, statute, trigger…") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("cor_search_input"),
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    OfficialBranch.entries.forEach { br ->
                                        FilterChip(
                                            selected = branchFilter == br,
                                            onClick = { branchFilter = br },
                                            label = { Text(br.label) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag(br.tag),
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${filteredRules.size} rule(s) shown",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = {
                                            editingRuleId = null
                                            draft = RuleDraft()
                                            lastValidation = null
                                            activeTab = OfficialRulesTab.EDITOR
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("cor_new_rule_btn"),
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("New Rule")
                                    }
                                }
                            }
                        }

                        items(items = filteredRules, key = { it.id }) { rule ->
                            val isBaseline = ConstitutionalOfficialRulesEngine.baselineRules.any { it.id == rule.id }
                            OfficialRuleCard(
                                rule = rule,
                                finding = workspace.findings[rule.id] ?: RuleAuditFinding.UNREVIEWED,
                                showRedline = expandedDiffIds.contains(rule.id),
                                onEdit = {
                                    editingRuleId = rule.id
                                    draft = RuleDraft.fromRule(rule)
                                    lastValidation = null
                                    activeTab = OfficialRulesTab.EDITOR
                                },
                                onClone = {
                                    val (next, cloned) = ConstitutionalOfficialRulesEngine.cloneRuleAsDraft(workspace, rule.id)
                                    updateWorkspace(next)
                                    if (cloned != null) {
                                        statusBanner = "Cloned ${rule.code} into custom draft ${cloned.code}."
                                    }
                                },
                                onToggleRedline = {
                                    expandedDiffIds = if (expandedDiffIds.contains(rule.id)) {
                                        expandedDiffIds - rule.id
                                    } else {
                                        expandedDiffIds + rule.id
                                    }
                                },
                                onRevert = if (isBaseline && rule.isModifiedFromBaseline) {
                                    {
                                        updateWorkspace(ConstitutionalOfficialRulesEngine.revertRuleToBaseline(workspace, rule.id))
                                        expandedDiffIds = expandedDiffIds - rule.id
                                        statusBanner = "Reverted ${rule.code} to constitutional baseline."
                                    }
                                } else null,
                                onDelete = if (rule.isCustom) {
                                    {
                                        updateWorkspace(ConstitutionalOfficialRulesEngine.deleteCustomRule(workspace, rule.id))
                                        statusBanner = "Deleted custom rule ${rule.code}."
                                    }
                                } else null,
                            )
                        }
                    }

                    OfficialRulesTab.EDITOR -> {
                        item(key = "cor_editor") {
                            val isBaseline = editingRuleId?.let { id ->
                                ConstitutionalOfficialRulesEngine.baselineRules.any { it.id == id }
                            } ?: false
                            val canRevert = isBaseline && workspace.rules.find { it.id == editingRuleId }?.isModifiedFromBaseline == true
                            RuleEditorFormCard(
                                draft = draft,
                                editingRuleId = editingRuleId,
                                isBaselineRule = isBaseline,
                                validation = lastValidation,
                                onDraftChange = { draft = it },
                                onSave = {
                                    val (next, result) = ConstitutionalOfficialRulesEngine.saveOrUpdateRule(workspace, draft, editingRuleId)
                                    lastValidation = result
                                    if (result.isValid) {
                                        updateWorkspace(next)
                                        statusBanner = "Saved ${draft.code.trim().uppercase()} and appended SHA-256 revision entry."
                                        editingRuleId = null
                                        draft = RuleDraft()
                                        activeTab = OfficialRulesTab.RULEBOOK
                                    }
                                },
                                onNewBlank = {
                                    editingRuleId = null
                                    draft = RuleDraft()
                                    lastValidation = null
                                },
                                onRevertBaseline = if (canRevert && editingRuleId != null) {
                                    {
                                        val id = editingRuleId ?: return@RuleEditorFormCard
                                        updateWorkspace(ConstitutionalOfficialRulesEngine.revertRuleToBaseline(workspace, id))
                                        val restored = ConstitutionalOfficialRulesEngine.baselineRules.find { it.id == id }
                                        if (restored != null) draft = RuleDraft.fromRule(restored)
                                        lastValidation = null
                                        statusBanner = "Reverted ${restored?.code.orEmpty()} to constitutional baseline."
                                    }
                                } else null,
                                onCancel = {
                                    editingRuleId = null
                                    lastValidation = null
                                    activeTab = OfficialRulesTab.RULEBOOK
                                },
                            )
                        }
                    }

                    OfficialRulesTab.AUDIT -> {
                        item(key = "cor_audit_subject") {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().testTag("cor_audit_subject_card"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Official Conduct Evaluation Subject", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(
                                        value = workspace.auditSubject.officialName,
                                        onValueChange = { updateWorkspace(workspace.copy(auditSubject = workspace.auditSubject.copy(officialName = it))) },
                                        label = { Text("Official Name / Title") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("cor_subj_name"),
                                    )
                                    OutlinedTextField(
                                        value = workspace.auditSubject.officeOrAgency,
                                        onValueChange = { updateWorkspace(workspace.copy(auditSubject = workspace.auditSubject.copy(officeOrAgency = it))) },
                                        label = { Text("Office, Court, or Agency") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("cor_subj_office"),
                                    )
                                    OutlinedTextField(
                                        value = workspace.auditSubject.jurisdiction,
                                        onValueChange = { updateWorkspace(workspace.copy(auditSubject = workspace.auditSubject.copy(jurisdiction = it))) },
                                        label = { Text("Jurisdiction (Federal / State / District)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("cor_subj_jurisdiction"),
                                    )
                                    OutlinedTextField(
                                        value = workspace.auditSubject.caseNotes,
                                        onValueChange = { updateWorkspace(workspace.copy(auditSubject = workspace.auditSubject.copy(caseNotes = it))) },
                                        label = { Text("Evidence & Case Notes") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth().testTag("cor_subj_notes"),
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ToolkitMetricTile("PASS", "${scorecard.compliantCount}", brand.emerald, Modifier.weight(1f))
                                        ToolkitMetricTile("REVIEW", "${scorecard.reviewNeededCount}", brand.amber, Modifier.weight(1f))
                                        ToolkitMetricTile("FLAGGED", "${scorecard.violationCount}", MaterialTheme.colorScheme.error, Modifier.weight(1f))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            copyCorText(context, "Constitutional Accountability Notice", exportBundle.noticeDraftText)
                                            statusBanner = "Copied Redress Notice draft with ${scorecard.violationCount} flagged rule(s)."
                                        },
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cor_copy_notice_btn"),
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copy Accountability & Redress Notice")
                                    }
                                }
                            }
                        }

                        items(items = workspace.rules, key = { "audit_${it.id}" }) { rule ->
                            val current = workspace.findings[rule.id] ?: RuleAuditFinding.UNREVIEWED
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier.fillMaxWidth().testTag("cor_audit_item_${rule.id}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${rule.code} · ${rule.title}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text(rule.citation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        listOf(
                                            RuleAuditFinding.COMPLIANT,
                                            RuleAuditFinding.REVIEW_NEEDED,
                                            RuleAuditFinding.VIOLATION_FLAGGED,
                                            RuleAuditFinding.NOT_APPLICABLE,
                                        ).forEach { opt ->
                                            FilterChip(
                                                selected = current == opt,
                                                onClick = {
                                                    updateWorkspace(ConstitutionalOfficialRulesEngine.setRuleFinding(workspace, rule.id, opt))
                                                },
                                                label = { Text(opt.shortLabel) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("cor_find_${rule.id}_${opt.name.lowercase()}"),
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = workspace.findingNotes[rule.id].orEmpty(),
                                        onValueChange = { note ->
                                            updateWorkspace(ConstitutionalOfficialRulesEngine.setRuleFinding(workspace, rule.id, current, note))
                                        },
                                        label = { Text("Evidence note for ${rule.code}") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    OfficialRulesTab.HISTORY_EXPORT -> {
                        item(key = "cor_export_card") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().testTag("cor_export_card"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Export Rulebook, Audit & Redress Notice", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(
                                            imageVector = if (scorecard.chainValid) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (scorecard.chainValid) brand.emerald else MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (scorecard.chainValid) "SHA-256 revision hash chain verified (${workspace.revisions.size} entries)"
                                            else "Hash chain integrity error detected",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (scorecard.chainValid) brand.emerald else MaterialTheme.colorScheme.error,
                                        )
                                    }
                                    Text(
                                        text = "Bundle Digest: ${exportBundle.sha256Digest.take(40)}…",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = brand.emerald,
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { saveJsonLauncher.launch("constitutional-rules.json") },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cor_save_json_btn"),
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Save JSON")
                                        }
                                        OutlinedButton(
                                            onClick = { saveHtmlLauncher.launch("constitutional-rules.html") },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cor_save_html_btn"),
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Save HTML")
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                shareCorText(context, "Constitutional Accountability Notice", exportBundle.noticeDraftText)
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cor_share_notice_btn"),
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Share Notice")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                updateWorkspace(ConstitutionalOfficialRulesEngine.initialState())
                                                statusBanner = "Reset workspace to the ${ConstitutionalOfficialRulesEngine.baselineRules.size} constitutional baseline rules."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cor_reset_all_btn"),
                                        ) {
                                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Reset All")
                                        }
                                    }
                                }
                            }
                        }

                        items(items = workspace.revisions.reversed(), key = { "rev_${it.sequence}" }) { rev ->
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier.fillMaxWidth().testTag("cor_rev_${rev.sequence}"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("#${rev.sequence} · ${rev.action} · ${rev.ruleCode}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.cyan)
                                        Text(rev.timestampUtc, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(rev.summary, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "Hash: ${rev.entryHash.take(24)}…  Prev: ${rev.prevHash.take(12)}…",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "cor_bottom_spacer") {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

private fun copyCorText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareCorText(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, subject).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
}
