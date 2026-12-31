package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.legalai.ConstitutionalQiAnalysisBuilder
import com.example.legalai.SheriffOversightAndMdConnectionEngine
import com.example.ui.theme.LocalAnikaBrandColors

fun LazyListScope.constitutionalQiItems(
    state: SheriffOversightUiState,
    onStateChange: (SheriffOversightUiState) -> Unit,
    onSendToFilingTools: (title: String, facts: String, cites: String) -> Unit,
    onBanner: (String) -> Unit,
) {
    item(key = "cqi_header") {
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().testTag("card_cqi_header"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = "Constitutional supremacy and qualified immunity analysis",
                        tint = brand.emerald,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Constitutional Challenge to Qualified Immunity",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Text(
                    text = ConstitutionalQiAnalysisBuilder.CORE_NOTICE,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    item(key = "cqi_clauses_title") {
        Text(
            text = "Select Constitutional Clauses to Preserve (${state.selectedConstClauses.size}/${ConstitutionalQiAnalysisBuilder.clauseChecks.size})",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
    }

    items(ConstitutionalQiAnalysisBuilder.clauseChecks, key = { "cqi_clause_${it.id}" }) { clause ->
        val brand = LocalAnikaBrandColors.current
        val selected = clause.id in state.selectedConstClauses
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, if (selected) brand.emerald.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(clause.clauseTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(clause.citation, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.cyan)
                    }
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val updated = if (selected) state.selectedConstClauses - clause.id else state.selectedConstClauses + clause.id
                            onStateChange(state.copy(selectedConstClauses = updated))
                        },
                        label = { Text(if (selected) "Included" else "Include") },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("chip_${clause.id}"),
                    )
                }
                Text("Constitution: ${clause.constitutionalRule}", style = MaterialTheme.typography.bodySmall)
                Text("QI Tension: ${clause.conflictWithJudgeMadeQi}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    item(key = "cqi_thesis_and_actions") {
        val context = LocalContext.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.constPreservationThesis,
                    onValueChange = { onStateChange(state.copy(constPreservationThesis = it)) },
                    label = { Text("Appellate / Certiorari Preservation Argument (Optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("input_cqi_thesis"),
                )
                Button(
                    onClick = {
                        val (node, updated) = SheriffOversightAndMdConnectionEngine.createConstitutionalQiBriefNode(
                            context = context,
                            agencyName = state.agencyName,
                            countyState = state.countyState,
                            incidentDate = state.incidentDate,
                            selectedClauseIds = state.selectedConstClauses,
                            preservationThesis = state.constPreservationThesis,
                        )
                        onStateChange(state.copy(nodes = updated, chain = SheriffOversightAndMdConnectionEngine.verifyMdChain(context)))
                        onBanner("Saved ${node.fileName} (${node.scorePercent ?: 0}% clause coverage) linked in MD graph.")
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_so_create_const_qi"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Generate Constitutional QI Brief (.md)", modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(
                    onClick = {
                        onSendToFilingTools(
                            "Constitutional & Supremacy Clause QI Preservation — ${state.agencyName.ifBlank { "County Sheriff" }}",
                            state.constPreservationThesis.ifBlank {
                                "Preserve objection that modern judge-made qualified immunity has no textual basis in U.S. Const. art. VI cl. 2, amends. IV/V/XIV, or 42 U.S.C. § 1983, and domestic civilian officers hold no military combatant privilege to use deadly force with immunity."
                            },
                            "U.S. Const. art. VI, cl. 2; amends. IV, V, XIV; 42 U.S.C. § 1983; 18 U.S.C. §§ 242, 1385; Marbury v. Madison, 5 U.S. 137 (1803); Screws v. United States, 325 U.S. 91 (1945); United States v. Lanier, 520 U.S. 259 (1997); Ziglar v. Abbasi, 582 U.S. 120 (2017); Baxter v. Bracey, 140 S. Ct. 1862 (2020)",
                        )
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_cqi_send_filing"),
                ) {
                    Text("Send Preservation Outline to Filing Tools")
                }
            }
        }
    }

    item(key = "cqi_matrix_title") {
        Text(
            text = "Civilian Policing vs. Military Deadly-Force Law",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
    }

    items(ConstitutionalQiAnalysisBuilder.militaryVsCivilianComparison, key = { "cqi_cmp_${it.actorCategory}" }) { row ->
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(row.actorCategory, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(row.legalFramework, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.cyan)
                Text("Force Rule: ${row.deadlyForceRule}", style = MaterialTheme.typography.bodySmall)
                Text("Immunity: ${row.immunityScope}", style = MaterialTheme.typography.bodySmall, color = brand.emerald)
                Text("Criminal Law: ${row.criminalAccountability}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    item(key = "cqi_debate_title") {
        Text(
            text = "Supreme Court & Constitutional Debate Authorities",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
    }

    items(ConstitutionalQiAnalysisBuilder.doctrineDebateAuthorities, key = { "cqi_deb_${it.id}" }) { auth ->
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(auth.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                    Text(auth.viewpoint, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                }
                Text(auth.citation, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.emerald)
                Text(auth.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
