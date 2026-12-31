package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.ucc.GovSpendRegulationEngine
import com.example.ucc.LiveSpendAuditSnapshot
import com.example.ucc.SpendEvaluationInput
import com.example.ucc.SpendEvaluationResult
import com.example.ucc.SpendRegulationRule
import com.example.ucc.SpendRuleCategory
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun LiveSpendAuditPanel(
    agencyFilter: String,
    onAgencyFilterChange: (String) -> Unit,
    awardKeyword: String,
    onAwardKeywordChange: (String) -> Unit,
    isLoading: Boolean,
    snapshot: LiveSpendAuditSnapshot?,
    onFetchAgencies: () -> Unit,
    onSearchAwards: () -> Unit,
    onFetchTreasuryMts: () -> Unit,
    onFlagAgencyToWriter: (String, Double, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("gsr_live_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Live Federal Spend & Budgetary Audits", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Queries USAspending.gov (Toptier Agency Budget Authority & Awards) and U.S. Treasury Monthly Statement outlays directly without synthetic data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = agencyFilter,
                    onValueChange = onAgencyFilterChange,
                    label = { Text("Agency Filter (optional, e.g. Defense, Treasury)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("gsr_agency_filter_input"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onFetchAgencies,
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("gsr_fetch_agencies_btn"),
                    ) {
                        Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Agency Budgets")
                    }
                    OutlinedButton(
                        onClick = onFetchTreasuryMts,
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("gsr_fetch_mts_btn"),
                    ) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Treasury MTS")
                    }
                }
                OutlinedTextField(
                    value = awardKeyword,
                    onValueChange = onAwardKeywordChange,
                    label = { Text("Award Recipient / Program Keyword") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("gsr_award_keyword_input"),
                )
                Button(
                    onClick = onSearchAwards,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("gsr_search_awards_btn"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Querying Live Public APIs…")
                    } else {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Screen Federal Awards & Year-End Surges")
                    }
                }
            }
        }

        if (snapshot == null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth().testTag("gsr_live_empty"),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.Public, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(24.dp))
                    Text(
                        text = "Select Agency Budgets, Treasury MTS, or Screen Federal Awards to run a live spend verification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (snapshot.success) brand.emeraldContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, if (snapshot.success) brand.emerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().testTag("gsr_live_summary"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(snapshot.sourceLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(snapshot.summary, style = MaterialTheme.typography.bodySmall)
                    if (snapshot.errorMessage != null) {
                        Text(snapshot.errorMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            snapshot.agencies.forEach { ag ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, if (ag.flagNote != null) brand.amber.copy(alpha = 0.7f) else brand.cyan.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${ag.agencyName} (${ag.abbreviation})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Authority: ${GovSpendRegulationEngine.formatUsd(ag.budgetAuthorityUsd)} · Obligated: ${GovSpendRegulationEngine.formatUsd(ag.obligatedUsd)} (${String.format("%.1f", ag.obligationRatePct)}%)",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                        if (ag.flagNote != null) {
                            Text(ag.flagNote, style = MaterialTheme.typography.labelSmall, color = brand.amber, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onFlagAgencyToWriter(ag.agencyName, ag.obligatedUsd, ag.flagNote ?: "Live Agency Spend Review") },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Text("Draft Oversight Notice")
                        }
                    }
                }
            }

            snapshot.awards.forEach { aw ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, if (aw.flags.isNotEmpty()) brand.amber.copy(alpha = 0.6f) else brand.cyan.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${aw.recipientName} (${aw.awardId})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${aw.awardingAgency} · ${GovSpendRegulationEngine.formatUsd(aw.amountUsd)} · Start ${aw.startDate}", style = MaterialTheme.typography.labelSmall)
                        if (aw.flags.isNotEmpty()) {
                            Text("Flags: ${aw.flags.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = brand.amber, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onFlagAgencyToWriter("${aw.awardingAgency} / ${aw.recipientName}", aw.amountUsd, "Award ${aw.awardId} flags: ${aw.flags.joinToString(", ")}") },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Text("Open in Action Writer")
                        }
                    }
                }
            }

            snapshot.mtsRows.forEach { row ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(row.classification, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Date: ${row.recordDate} · Month: ${GovSpendRegulationEngine.formatUsd(row.currentMonthOutlayUsd)} · FYTD: ${GovSpendRegulationEngine.formatUsd(row.fytdOutlayUsd)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = brand.cyan,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SpendRulesEditorPanel(
    rules: List<SpendRegulationRule>,
    onToggleRule: (String) -> Unit,
    onAddRule: (String, String, String, SpendRuleCategory, String, String, String) -> Unit,
    onResetBaseline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var showAddForm by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("SPEND-CUST-01") }
    var title by remember { mutableStateOf("") }
    var citation by remember { mutableStateOf("U.S. Const. Art. I, § 9, cl. 7") }
    var category by remember { mutableStateOf(SpendRuleCategory.ANTI_DEFICIENCY) }
    var requirement by remember { mutableStateOf("") }
    var thresholdLabel by remember { mutableStateOf("100% Enacted Appropriation Cap") }
    var remedy by remember { mutableStateOf("Halt disbursement & file GAO FraudNet report") }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { showAddForm = !showAddForm },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("gsr_add_rule_toggle_btn"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (showAddForm) "Hide Rule Editor" else "New Spend Rule")
            }
            OutlinedButton(
                onClick = onResetBaseline,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("gsr_reset_rules_btn"),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset 12 Baseline")
            }
        }

        if (showAddForm) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("gsr_rule_form_card"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Custom Spend Regulation Rule", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Rule Code") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("gsr_rule_code_input"))
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Rule Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("gsr_rule_title_input"))
                    OutlinedTextField(value = citation, onValueChange = { citation = it }, label = { Text("Constitutional / Statutory Citation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SpendRuleCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                    }
                    OutlinedTextField(value = requirement, onValueChange = { requirement = it }, label = { Text("Mandate / Prohibition") }, minLines = 2, modifier = Modifier.fillMaxWidth().testTag("gsr_rule_req_input"))
                    OutlinedTextField(value = thresholdLabel, onValueChange = { thresholdLabel = it }, label = { Text("Cap / Threshold") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = remedy, onValueChange = { remedy = it }, label = { Text("Enforcement Remedy") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (title.isNotBlank() && requirement.isNotBlank()) {
                                onAddRule(code, title, citation, category, requirement, thresholdLabel, remedy)
                                title = ""
                                requirement = ""
                                showAddForm = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("gsr_rule_save_btn"),
                    ) {
                        Text("Save Spend Regulation Rule")
                    }
                }
            }
        }

        rules.forEach { rule ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, if (rule.isEnabled) brand.cyan.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("gsr_rule_${rule.id}"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rule.code} · ${rule.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${rule.citation} · ${rule.category.label}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                        }
                        Switch(
                            checked = rule.isEnabled,
                            onCheckedChange = { onToggleRule(rule.id) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("gsr_toggle_${rule.id}"),
                        )
                    }
                    Text(rule.requirement, style = MaterialTheme.typography.bodySmall)
                    Text("Cap: ${rule.thresholdLabel}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.emerald)
                    Text("Remedy: ${rule.remedy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun SpendCapOverrunPanel(
    activeRules: List<SpendRegulationRule>,
    onEvaluateAndLog: (SpendEvaluationInput, SpendEvaluationResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var programName by remember { mutableStateOf("Federal Cloud & IT Modernization Grant") }
    var agencyName by remember { mutableStateOf("Department of General Services") }
    var enactedInput by remember { mutableStateOf("10000000") }
    var obligatedInput by remember { mutableStateOf("11250000") }
    var outlaysInput by remember { mutableStateOf("9800000") }
    var soleSourceInput by remember { mutableStateOf("42") }
    var q4SurgeInput by remember { mutableStateOf("48") }
    var missingStatement by remember { mutableStateOf(false) }
    var lastResult by remember { mutableStateOf<SpendEvaluationResult?>(null) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth().testTag("gsr_calc_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Spend Cap, Anti-Deficiency & Anomaly Evaluator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = programName, onValueChange = { programName = it }, label = { Text("Program / Line Item Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("gsr_calc_prog_input"))
            OutlinedTextField(value = agencyName, onValueChange = { agencyName = it }, label = { Text("Spending Agency") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("gsr_calc_agency_input"))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = enactedInput, onValueChange = { enactedInput = it }, label = { Text("Enacted ($)") }, singleLine = true, modifier = Modifier.weight(1f).testTag("gsr_calc_enacted_input"))
                OutlinedTextField(value = obligatedInput, onValueChange = { obligatedInput = it }, label = { Text("Obligated ($)") }, singleLine = true, modifier = Modifier.weight(1f).testTag("gsr_calc_obligated_input"))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = outlaysInput, onValueChange = { outlaysInput = it }, label = { Text("Outlays ($)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = soleSourceInput, onValueChange = { soleSourceInput = it }, label = { Text("Sole-Source %") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = q4SurgeInput, onValueChange = { q4SurgeInput = it }, label = { Text("Q4 Surge %") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = missingStatement,
                    onCheckedChange = { missingStatement = it },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("gsr_calc_disclosure_check"),
                )
                Text("Missing regular public Statement & Account (Art. I § 9 cl. 7)", style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val input = SpendEvaluationInput(
                        programName = programName,
                        agencyName = agencyName,
                        enactedAppropriationUsd = enactedInput.toDoubleOrNull() ?: 0.0,
                        obligationsUsd = obligatedInput.toDoubleOrNull() ?: 0.0,
                        outlaysUsd = outlaysInput.toDoubleOrNull() ?: 0.0,
                        soleSourceSharePct = soleSourceInput.toDoubleOrNull() ?: 0.0,
                        q4SurgeSharePct = q4SurgeInput.toDoubleOrNull() ?: 0.0,
                        missingPublicStatement = missingStatement,
                    )
                    val res = GovSpendRegulationEngine.evaluateProgramSpend(input, activeRules)
                    lastResult = res
                    onEvaluateAndLog(input, res)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("gsr_calc_run_btn"),
            ) {
                Icon(Icons.Filled.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Evaluate Spend & Write Hash-Chained Log")
            }

            lastResult?.let { res ->
                val isOk = res.flags.isEmpty()
                val tone = if (isOk) brand.emerald else brand.amber
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tone.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, tone.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().testTag("gsr_calc_result"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(if (isOk) Icons.Filled.CheckCircle else Icons.Filled.Warning, contentDescription = null, tint = tone, modifier = Modifier.size(16.dp))
                            Text(res.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tone)
                        }
                        Text(res.summary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Variance: ${GovSpendRegulationEngine.formatUsd(res.appropriationVarianceUsd)} · Utilization: ${String.format("%.1f", res.utilizationPct)}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text("SHA-256: ${res.payloadSha256}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
