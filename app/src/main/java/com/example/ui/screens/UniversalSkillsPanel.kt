package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.ucc.AnikaSkillDomain
import com.example.ucc.AnikaUniversalSkill
import com.example.ucc.AnikaUniversalSkillsEngine
import com.example.ucc.SkillExecutionReceipt
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun UniversalSkillsPanel(
    onOpenRoute: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
    onExportFile: (fileName: String, content: String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current

    var allSkills by remember { mutableStateOf(AnikaUniversalSkillsEngine.allSkills(context)) }
    var receipts by remember { mutableStateOf(AnikaUniversalSkillsEngine.loadReceipts(context)) }
    var selectedDomain by remember { mutableStateOf(AnikaSkillDomain.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var customInput by remember { mutableStateOf("") }
    var lastReceipt by remember { mutableStateOf<SkillExecutionReceipt?>(null) }

    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newDesc by remember { mutableStateOf("") }
    var newCite by remember { mutableStateOf("") }
    var newDomain by remember { mutableStateOf(AnikaSkillDomain.LEGAL_AUTOMATION) }

    val filtered = remember(allSkills, selectedDomain, searchQuery) {
        AnikaUniversalSkillsEngine.filterSkills(allSkills, selectedDomain, searchQuery)
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("skills_header_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = brand.violet, modifier = Modifier.size(18.dp))
                        Text("Universal Skills Runner (${allSkills.size} Skills)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showCreate = !showCreate },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("skills_create_toggle_btn"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Create custom skill", modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Skill")
                    }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search skills across Law, Gov, UCC, Finance, Audio, Cloud…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("skills_search_input"),
                )
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { customInput = it },
                    label = { Text("Optional input override for Run Skill") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("skills_override_input"),
                )
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnikaSkillDomain.entries.forEach { dom ->
                        FilterChip(
                            selected = selectedDomain == dom,
                            onClick = { selectedDomain = dom },
                            label = { Text(dom.label) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("skills_dom_${dom.name}"),
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        val (json, hash) = AnikaUniversalSkillsEngine.exportCatalogJson(context)
                        onExportFile("anika_skills_catalog_${hash.take(8)}.json", json)
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("skills_export_manifest_btn"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export All Skills Manifest (JSON + SHA-256)")
                }
            }
        }

        AnimatedVisibility(visible = showCreate) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("skills_create_form"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Build Custom Skill", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Skill Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("skills_new_name_input"))
                    OutlinedTextField(value = newDesc, onValueChange = { newDesc = it }, label = { Text("What this skill automates") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newCite, onValueChange = { newCite = it }, label = { Text("Citation / Standard") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnikaSkillDomain.entries.filter { it != AnikaSkillDomain.ALL }.forEach { dom ->
                            FilterChip(selected = newDomain == dom, onClick = { newDomain = dom }, label = { Text(dom.shortLabel) }, modifier = Modifier.minimumInteractiveComponentSize())
                        }
                    }
                    Button(
                        onClick = {
                            if (newName.isNotBlank()) {
                                allSkills = AnikaUniversalSkillsEngine.createCustomSkill(context, newName, newDomain, newDesc, newCite)
                                newName = ""
                                newDesc = ""
                                newCite = ""
                                showCreate = false
                                onNotify("Created custom skill (${allSkills.size} total).")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("skills_new_save_btn"),
                    ) {
                        Text("Save Custom Skill")
                    }
                }
            }
        }

        lastReceipt?.let { rec ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = brand.emeraldContainer.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("skills_last_receipt"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${rec.receiptId} · ${rec.skillName} [${rec.status}]", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                    Text(rec.outputPreview, style = MaterialTheme.typography.bodySmall)
                    Text("SHA-256: ${rec.sha256Digest.take(28)}…", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                    OutlinedButton(onClick = { onCopyText(rec.receiptId, rec.outputPreview) }, modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Output")
                    }
                }
            }
        }

        filtered.forEach { sk: AnikaUniversalSkill ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, if (sk.isCustom) brand.cyan.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("skill_card_${sk.id}"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${sk.code} · ${sk.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Surface(shape = RoundedCornerShape(6.dp), color = brand.cyanContainer) {
                            Text(sk.domain.shortLabel, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = brand.cyan, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(sk.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(sk.citationOrStandard, style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val rec = AnikaUniversalSkillsEngine.executeSkill(context, sk, customInput)
                                lastReceipt = rec
                                receipts = AnikaUniversalSkillsEngine.loadReceipts(context)
                                onNotify("Ran ${sk.code}: ${rec.status}")
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("skill_run_${sk.id}"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Run Skill")
                        }
                        OutlinedButton(
                            onClick = { onOpenRoute(sk.targetRoute) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open workspace", modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        if (receipts.isNotEmpty()) {
            Text("Recent Skill Receipts (${receipts.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            receipts.take(4).forEach { rec ->
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "${rec.receiptId} · ${rec.skillName} [${rec.status}] · ${rec.executedAtUtc}",
                        modifier = Modifier.padding(8.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }
}
