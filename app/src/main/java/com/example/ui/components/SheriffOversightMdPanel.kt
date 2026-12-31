package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.example.legalai.AuditScoreStatus
import com.example.legalai.ConstitutionalQiAnalysisBuilder
import com.example.legalai.MdConnectionNode
import com.example.legalai.MisconductCategory
import com.example.legalai.QiAuthorityRef
import com.example.legalai.SheriffAuditCategory
import com.example.legalai.SheriffMdToolType
import com.example.legalai.SheriffOversightAndMdConnectionEngine
import com.example.legalai.SheriffOversightMarkdownTemplates
import com.example.permissionsbridge.ChainVerificationSummary
import com.example.ui.theme.LocalAnikaBrandColors

enum class SheriffSubTool(val label: String, val tag: String) {
    AUDIT("Dept. Audit", "chip_so_audit"),
    CITATION("Misconduct Cite", "chip_so_cite"),
    QI_CHALLENGE("QI Challenge", "chip_so_qi"),
    CONSTITUTIONAL_QI("Const. QI", "chip_so_const_qi"),
    RECORDS_REFERRAL("FOIA / Referral", "chip_so_records"),
    MD_GRAPH("MD Graph & I/O", "chip_so_graph"),
}

data class SheriffOversightUiState(
    val nodes: List<MdConnectionNode> = emptyList(),
    val chain: ChainVerificationSummary = ChainVerificationSummary(0, true, null, "", "Genesis state."),
    val selectedSubTool: SheriffSubTool = SheriffSubTool.AUDIT,
    val agencyName: String = "",
    val countyState: String = "",
    val incidentDate: String = "",
    val auditScores: Map<SheriffAuditCategory, AuditScoreStatus> =
        SheriffAuditCategory.entries.associateWith { AuditScoreStatus.NOT_VERIFIED },
    val auditNotes: String = "",
    val selectedConstClauses: Set<String> =
        ConstitutionalQiAnalysisBuilder.clauseChecks.map { it.id }.toSet(),
    val constPreservationThesis: String = "",
)

private val DEFAULT_QI_INDICATORS = listOf(
    "Unarmed or non-lethal threat documented",
    "No imminent threat of death / serious injury",
    "Warning / de-escalation opportunity omitted",
    "Prior analogous circuit / SCOTUS precedent cited",
    "Medical aid delayed or denied after force",
    "Body-worn camera missing, muted, or delayed",
    "Prior similar complaints / Monell custom noted",
    "State statute removes/limits QI (verify state)",
)

fun LazyListScope.sheriffOversightMdItems(
    state: SheriffOversightUiState,
    onStateChange: (SheriffOversightUiState) -> Unit,
    onCopyText: (String, String) -> Unit,
    onSendToFilingTools: (title: String, facts: String, cites: String) -> Unit,
    onBanner: (String) -> Unit,
) {
    item(key = "so_header_card") {
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("card_so_header"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Gavel,
                        contentDescription = "Sheriff oversight and qualified immunity Markdown tools",
                        tint = brand.cyan,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Sheriff Oversight, Misconduct & QI (.md Links)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Text(
                    text = SheriffOversightAndMdConnectionEngine.NOTICE,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    item(key = "so_shared_agency_fields") {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Shared Oversight Target (Links All .md Files)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                OutlinedTextField(
                    value = state.agencyName,
                    onValueChange = { onStateChange(state.copy(agencyName = it)) },
                    label = { Text("County Sheriff Department Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_so_agency"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.countyState,
                        onValueChange = { onStateChange(state.copy(countyState = it)) },
                        label = { Text("County, State") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_so_county"),
                    )
                    OutlinedTextField(
                        value = state.incidentDate,
                        onValueChange = { onStateChange(state.copy(incidentDate = it)) },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("input_so_date"),
                    )
                }
            }
        }
    }

    item(key = "so_subtool_chips") {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SheriffSubTool.entries.forEach { tool ->
                FilterChip(
                    selected = state.selectedSubTool == tool,
                    onClick = { onStateChange(state.copy(selectedSubTool = tool)) },
                    label = { Text(tool.label) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag(tool.tag),
                )
            }
        }
    }

    when (state.selectedSubTool) {
        SheriffSubTool.AUDIT -> {
            sheriffAuditBuilderItems(
                state = state,
                onStateChange = onStateChange,
                onBanner = onBanner,
            )
        }

        SheriffSubTool.CITATION -> {
            item(key = "so_citation_builder") {
                MisconductCitationBuilderCard(
                    state = state,
                    onCreated = { node, updated, ctx ->
                        onStateChange(state.copy(nodes = updated, chain = SheriffOversightAndMdConnectionEngine.verifyMdChain(ctx)))
                        onBanner("Saved misconduct citation ${node.fileName} linked to evidence & agency records.")
                    },
                )
            }
        }

        SheriffSubTool.QI_CHALLENGE -> {
            item(key = "so_qi_builder") {
                QiChallengeBuilderCard(
                    state = state,
                    onCreated = { node, updated, ctx ->
                        onStateChange(state.copy(nodes = updated, chain = SheriffOversightAndMdConnectionEngine.verifyMdChain(ctx)))
                        onBanner("Saved QI challenge brief ${node.fileName} (${node.scorePercent ?: 0}% factor coverage).")
                    },
                    onSendToFiling = { title, facts, cites -> onSendToFilingTools(title, facts, cites) },
                )
            }
            items(SheriffOversightMarkdownTemplates.qiAuthorities, key = { "so_qi_auth_${it.id}" }) { ref ->
                QiAuthorityCard(ref)
            }
        }

        SheriffSubTool.CONSTITUTIONAL_QI -> {
            constitutionalQiItems(
                state = state,
                onStateChange = onStateChange,
                onSendToFilingTools = onSendToFilingTools,
                onBanner = onBanner,
            )
        }

        SheriffSubTool.RECORDS_REFERRAL -> {
            item(key = "so_records_referral") {
                RecordsAndReferralBuilderCard(
                    state = state,
                    onCreated = { node, updated, ctx ->
                        onStateChange(state.copy(nodes = updated, chain = SheriffOversightAndMdConnectionEngine.verifyMdChain(ctx)))
                        onBanner("Saved linked document ${node.fileName}.")
                    },
                )
            }
        }

        SheriffSubTool.MD_GRAPH -> {
            item(key = "so_md_graph_controls") {
                MdGraphControlsCard(
                    state = state,
                    onRefresh = { ctx ->
                        val refreshed = SheriffOversightAndMdConnectionEngine.loadNodes(ctx)
                        val chain = SheriffOversightAndMdConnectionEngine.verifyMdChain(ctx)
                        onStateChange(state.copy(nodes = refreshed, chain = chain))
                        onBanner(chain.message)
                    },
                    onImported = { node, updated, ctx ->
                        onStateChange(state.copy(nodes = updated, chain = SheriffOversightAndMdConnectionEngine.verifyMdChain(ctx)))
                        onBanner("Imported ${node.fileName} with ${node.linkedSlugs.size} detected MD link(s).")
                    },
                    onCopyText = onCopyText,
                    onBanner = onBanner,
                )
            }
            items(state.nodes.reversed(), key = { "so_md_node_${it.nodeId}" }) { node ->
                MdNodeCard(
                    node = node,
                    onCopy = {
                        onCopyText(node.fileName, node.markdownContent)
                        onBanner("Copied ${node.fileName}.")
                    },
                    onSendToFiling = {
                        onSendToFilingTools(node.title, node.markdownContent.take(1600), node.toolType.primaryAuthority)
                    },
                    onBanner = onBanner,
                )
            }
        }
    }
}

private fun LazyListScope.sheriffAuditBuilderItems(
    state: SheriffOversightUiState,
    onStateChange: (SheriffOversightUiState) -> Unit,
    onBanner: (String) -> Unit,
) {
    item(key = "so_audit_intro") {
        Column(modifier = Modifier.fillMaxWidth().testTag("card_so_audit_builder"), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("10-Domain County Sheriff Audit (.md)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text("Tap each status to cycle Pending → Compliant → Partial → Deficient.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    items(SheriffAuditCategory.entries, key = { "so_audit_cat_${it.id}" }) { cat ->
        val cur = state.auditScores[cat] ?: AuditScoreStatus.NOT_VERIFIED
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(cat.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
                    Text(cat.legalBenchmark, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilterChip(
                    selected = cur == AuditScoreStatus.COMPLIANT || cur == AuditScoreStatus.DEFICIENT,
                    onClick = {
                        val next = when (cur) {
                            AuditScoreStatus.NOT_VERIFIED -> AuditScoreStatus.COMPLIANT
                            AuditScoreStatus.COMPLIANT -> AuditScoreStatus.PARTIAL
                            AuditScoreStatus.PARTIAL -> AuditScoreStatus.DEFICIENT
                            AuditScoreStatus.DEFICIENT -> AuditScoreStatus.NOT_VERIFIED
                        }
                        onStateChange(state.copy(auditScores = state.auditScores + (cat to next)))
                    },
                    label = { Text(cur.label.substringBefore(" ")) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("chip_audit_${cat.id}"),
                )
            }
        }
    }
    item(key = "so_audit_notes") {
        OutlinedTextField(
            value = state.auditNotes,
            onValueChange = { onStateChange(state.copy(auditNotes = it)) },
            label = { Text("Public-Source / Field Notes") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    item(key = "so_audit_create_btn") {
        val context = LocalContext.current
        val brand = LocalAnikaBrandColors.current
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(
                onClick = {
                    val (node, updated) = SheriffOversightAndMdConnectionEngine.createAuditReportNode(
                        context = context,
                        agencyName = state.agencyName,
                        countyState = state.countyState,
                        scores = state.auditScores,
                        notes = state.auditNotes,
                    )
                    onStateChange(state.copy(nodes = updated, chain = SheriffOversightAndMdConnectionEngine.verifyMdChain(context)))
                    onBanner("Saved ${node.fileName} (${node.scorePercent ?: 0}% transparency score) and auto-linked in MD graph.")
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_so_create_audit"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Generate Linked Audit Report (.md)", modifier = Modifier.padding(start = 6.dp))
            }
            Text("All saved .md reports automatically connect via [[wikilinks]].", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
        }
    }
}

@Composable
private fun MisconductCitationBuilderCard(
    state: SheriffOversightUiState,
    onCreated: (MdConnectionNode, List<MdConnectionNode>, android.content.Context) -> Unit,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    var category by remember { mutableStateOf(MisconductCategory.DEADLY_FORCE) }
    var unitRole by remember { mutableStateOf("") }
    var policyCited by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("card_so_citation_builder"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Misconduct Citation Sheet Builder (.md)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MisconductCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label.substringBefore(" /")) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }
            Text("Hook: ${category.constitutionalHook}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.cyan)
            Text("Cases: ${category.primaryCases.joinToString(" · ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = unitRole, onValueChange = { unitRole = it }, label = { Text("Unit / Role / Public Badge Ref (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = policyCited, onValueChange = { policyCited = it }, label = { Text("Dept. General Order / Policy Cited") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Chronological Factual Summary (Unadjudicated Allegation)") }, minLines = 3, modifier = Modifier.fillMaxWidth().testTag("input_so_cite_summary"))
            Button(
                onClick = {
                    val (node, updated) = SheriffOversightAndMdConnectionEngine.createMisconductCitationNode(
                        context = context,
                        agencyName = state.agencyName,
                        countyState = state.countyState,
                        incidentDate = state.incidentDate,
                        category = category,
                        involvedRoleOrUnit = unitRole,
                        factualSummary = summary,
                        policyViolated = policyCited,
                    )
                    onCreated(node, updated, context)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_so_create_citation"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Save Linked Misconduct Citation (.md)", modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun QiChallengeBuilderCard(
    state: SheriffOversightUiState,
    onCreated: (MdConnectionNode, List<MdConnectionNode>, android.content.Context) -> Unit,
    onSendToFiling: (String, String, String) -> Unit,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    var matterLabel by remember { mutableStateOf("") }
    var threatNotes by remember { mutableStateOf("") }
    var priorCaseNotes by remember { mutableStateOf("") }
    var countyPolicyGap by remember { mutableStateOf("") }
    val flags = remember {
        mutableStateMapOf<String, Boolean>().apply {
            DEFAULT_QI_INDICATORS.forEach { put(it, false) }
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("card_so_qi_builder"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Qualified Immunity Challenge & Bypass Builder (.md)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(
                "Note: Only a court (under § 1983, Hope/Taylor, or non-QI pathways like Monell / 18 U.S.C. § 242 / 34 U.S.C. § 12601) or legislation can overcome or remove qualified immunity.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(value = matterLabel, onValueChange = { matterLabel = it }, label = { Text("Estate / Claimant Reference Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = threatNotes, onValueChange = { threatNotes = it }, label = { Text("Prong 1: Force / Threat / Proportionality Facts") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = priorCaseNotes, onValueChange = { priorCaseNotes = it }, label = { Text("Prong 2: Controlling Circuit/SCOTUS Precedent") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = countyPolicyGap, onValueChange = { countyPolicyGap = it }, label = { Text("Monell County Policy / Training Gap (No QI)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Text("Tap documented factors to include in brief:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
            DEFAULT_QI_INDICATORS.forEach { indicator ->
                val checked = flags[indicator] == true
                FilterChip(
                    selected = checked,
                    onClick = { flags[indicator] = !checked },
                    label = { Text(if (checked) "✓ $indicator" else indicator) },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                )
            }
            Button(
                onClick = {
                    val (node, updated) = SheriffOversightAndMdConnectionEngine.createQiChallengeNode(
                        context = context,
                        agencyName = state.agencyName,
                        countyState = state.countyState,
                        incidentDate = state.incidentDate,
                        decedentOrVictimLabel = matterLabel,
                        threatAnalysis = threatNotes,
                        factualIndicators = flags.toMap(),
                        priorCaseAnalogy = priorCaseNotes,
                        countyPolicyGap = countyPolicyGap,
                    )
                    onCreated(node, updated, context)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_so_create_qi"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Generate QI Challenge Brief (.md)", modifier = Modifier.padding(start = 6.dp))
            }
            OutlinedButton(
                onClick = {
                    onSendToFiling(
                        "§ 1983 & Monell Fatal-Force Draft — ${state.agencyName.ifBlank { "County Sheriff" }}",
                        threatNotes.ifBlank { "Document threat/proportionality and county policy facts." },
                        "42 U.S.C. § 1983; Tennessee v. Garner, 471 U.S. 1 (1985); Graham v. Connor, 490 U.S. 386 (1989); Hope v. Pelzer, 536 U.S. 730 (2002); Taylor v. Riojas, 592 U.S. 7 (2020); Monell v. DSS, 436 U.S. 658 (1978); City of Canton v. Harris, 489 U.S. 378 (1989)",
                    )
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_so_send_qi_filing"),
            ) {
                Text("Send Outline to Court Filing Tools")
            }
        }
    }
}

@Composable
private fun QiAuthorityCard(ref: QiAuthorityRef) {
    val brand = LocalAnikaBrandColors.current
    val accent = if (ref.eliminatesOrBypassesQi) brand.emerald else brand.cyan
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(ref.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                if (ref.eliminatesOrBypassesQi) {
                    Text("No QI / Exception", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = brand.emerald)
                }
            }
            Text(ref.citation, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = accent)
            Text(ref.roleInFatalForceOrQi, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RecordsAndReferralBuilderCard(
    state: SheriffOversightUiState,
    onCreated: (MdConnectionNode, List<MdConnectionNode>, android.content.Context) -> Unit,
) {
    val context = LocalContext.current
    var requester by remember { mutableStateOf("") }
    var extraScope by remember { mutableStateOf("") }
    var referralSummary by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Public Records / FOIA & Preservation (.md)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            OutlinedTextField(value = requester, onValueChange = { requester = it }, label = { Text("Requester / Counsel Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = extraScope, onValueChange = { extraScope = it }, label = { Text("Additional Records Scope (e.g., BWC units, dates)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val (node, updated) = SheriffOversightAndMdConnectionEngine.createPublicRecordsNode(
                        context, state.agencyName, state.countyState, state.incidentDate, requester, extraScope,
                    )
                    onCreated(node, updated, context)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_so_create_foia"),
            ) {
                Text("Generate Records & Hold Demand (.md)")
            }

            Text("DOJ / Prosecutor / POST Referral Memo (.md)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 6.dp))
            OutlinedTextField(value = referralSummary, onValueChange = { referralSummary = it }, label = { Text("Referral Summary & Requested Review") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val (node, updated) = SheriffOversightAndMdConnectionEngine.createReferralMemoNode(
                            context = context,
                            agencyName = state.agencyName,
                            countyState = state.countyState,
                            incidentSummary = referralSummary,
                            recipients = listOf("DOJ Civil Rights Division (34 U.S.C. § 12601)", "Special Prosecutor / State AG (18 U.S.C. § 242)", "State POST Commission"),
                        )
                        onCreated(node, updated, context)
                    },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_so_create_referral"),
                ) {
                    Text("Save Referral (.md)")
                }
                OutlinedButton(
                    onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, "https://civilrights.justice.gov/report/".toUri())) } },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_so_open_doj"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("DOJ Portal", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun MdGraphControlsCard(
    state: SheriffOversightUiState,
    onRefresh: (android.content.Context) -> Unit,
    onImported: (MdConnectionNode, List<MdConnectionNode>, android.content.Context) -> Unit,
    onCopyText: (String, String) -> Unit,
    onBanner: (String) -> Unit,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val graph = remember(state.nodes) { SheriffOversightAndMdConnectionEngine.summarizeGraph(state.nodes) }

    val exportBundleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                val bundle = SheriffOversightAndMdConnectionEngine.buildConnectedBundleMarkdown(context)
                context.contentResolver.openOutputStream(uri)?.use { it.write(bundle.toByteArray(Charsets.UTF_8)) } != null
            }.getOrDefault(false)
            onBanner(if (ok) "Exported connected .md oversight bundle via SAF." else "Could not save .md bundle.")
        }
    }

    val importMdLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            }.getOrNull()
            if (text.isNullOrBlank()) {
                onBanner("Selected file could not be read or is empty.")
            } else {
                val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "imported-oversight.md"
                SheriffOversightAndMdConnectionEngine.importMarkdownNode(context, fileName, text)
                    .onSuccess { (node, updated) -> onImported(node, updated, context) }
                    .onFailure { onBanner(it.message ?: "Import failed.") }
            }
        }
    }

    val accent = if (state.chain.isIntact) brand.emerald else MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().testTag("card_so_md_graph"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (state.chain.isIntact) Icons.Filled.VerifiedUser else Icons.Filled.ErrorOutline,
                    contentDescription = "Oversight MD chain status",
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(state.chain.message, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = accent)
            }
            Text(
                text = "Nodes: ${graph.totalNodes} .md · Directed Links: ${graph.totalDirectedLinks} · Unresolved: ${graph.brokenLinkRefs.size} · Agencies: ${graph.agenciesTracked.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { runCatching { exportBundleLauncher.launch("sheriff-oversight-bundle.md") }.onFailure { onBanner("File saver unavailable.") } },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_so_export_bundle_md"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Save Bundle .md", modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(
                    onClick = { runCatching { importMdLauncher.launch(arrayOf("text/markdown", "text/plain", "*/*")) }.onFailure { onBanner("Document picker unavailable.") } },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_so_import_md"),
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Import .md", modifier = Modifier.padding(start = 6.dp))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val idx = SheriffOversightAndMdConnectionEngine.buildMasterIndexMarkdown(context)
                        onCopyText("INDEX.md", idx)
                        onBanner("Copied master INDEX.md with Mermaid link graph.")
                    },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_so_copy_index_md"),
                ) {
                    Icon(Icons.Filled.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Copy INDEX.md", modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(
                    onClick = { onRefresh(context) },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_so_verify_chain"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Verify Chain", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun MdNodeCard(
    node: MdConnectionNode,
    onCopy: () -> Unit,
    onSendToFiling: () -> Unit,
    onBanner: (String) -> Unit,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().testTag("card_md_node_${node.nodeId}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Description, contentDescription = "Markdown node", tint = brand.cyan, modifier = Modifier.size(18.dp))
                Text(node.fileName, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), fontFamily = FontFamily.Monospace, color = brand.cyan, modifier = Modifier.weight(1f))
                node.scorePercent?.let {
                    Text("$it%", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = brand.emerald)
                }
            }
            Text(node.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text("${node.agencyName} · ${node.countyState}${if (node.isImported) " · Imported" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (node.linkedSlugs.isNotEmpty()) {
                Text("Links: ${node.linkedSlugs.joinToString(" · ") { "[[$it]]" }}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.emerald)
            }
            if (expanded) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                    Text(node.markdownContent, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(10.dp))
                }
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Text(if (expanded) "Hide MD" else "Preview MD")
                }
                OutlinedButton(onClick = onCopy, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Copy", modifier = Modifier.padding(start = 4.dp))
                }
                OutlinedButton(
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/markdown"
                            putExtra(Intent.EXTRA_SUBJECT, node.fileName)
                            putExtra(Intent.EXTRA_TEXT, node.markdownContent)
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, "Share ${node.fileName}")) }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Share", modifier = Modifier.padding(start = 4.dp))
                }
                OutlinedButton(
                    onClick = {
                        val ok = AndroidDocumentExportHelper.printOrSavePdf(context, node.fileName, node.title, node.markdownContent, node.chainSha256)
                        onBanner(if (ok) "Opened Save-as-PDF for ${node.fileName}." else "Print framework unavailable.")
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("PDF", modifier = Modifier.padding(start = 4.dp))
                }
                if (node.toolType == SheriffMdToolType.QUALIFIED_IMMUNITY_CHALLENGE ||
                    node.toolType == SheriffMdToolType.CONSTITUTIONAL_QI_CHALLENGE ||
                    node.toolType == SheriffMdToolType.MISCONDUCT_CITATION
                ) {
                    OutlinedButton(onClick = onSendToFiling, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text("To Filing")
                    }
                }
            }
        }
    }
}
