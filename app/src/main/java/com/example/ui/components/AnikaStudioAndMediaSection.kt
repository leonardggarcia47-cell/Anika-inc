package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.AnikaStudioAndMediaPipelineEngine
import com.example.media.MediaPayoutSplitItem
import com.example.media.MediaProductionCategory
import com.example.media.MediaProductionProject
import com.example.media.MediaStudioWebsiteBundle
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

private enum class StudioMediaTab(val label: String, val tag: String) {
    PROJECTS("Media Vault", "tab_sm_projects"),
    PAYOUT_PIPELINE("Multi-Party Payouts", "tab_sm_payouts"),
    WEBSITE_PORTAL("New Tools Website", "tab_sm_website"),
}

@Composable
fun AnikaStudioAndMediaSection(
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current

    var selectedTab by remember { mutableStateOf(StudioMediaTab.PROJECTS) }
    var bannerText by remember { mutableStateOf<String?>(null) }

    var projects by remember { mutableStateOf(AnikaStudioAndMediaPipelineEngine.loadProjects(context)) }
    var splits by remember { mutableStateOf(AnikaStudioAndMediaPipelineEngine.loadSplits(context)) }
    var websiteBundle by remember { mutableStateOf(AnikaStudioAndMediaPipelineEngine.generateStudioToolsWebsite()) }

    // New Project Form State
    var newTitleInput by remember { mutableStateOf("Cybernetic Cartoon Episode 1") }
    var newCategory by remember { mutableStateOf(MediaProductionCategory.CARTOON_ANIMATION) }
    var newDurationInput by remember { mutableStateOf("22") }
    var newGrossInput by remember { mutableStateOf("120000") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("anika_studio_media_section"),
    ) {
        item(key = "asm_header") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Movie, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(24.dp))
                        Text(
                            "Anika Studio & Media Payout Pipeline",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = AnikaStudioAndMediaPipelineEngine.NOTICE,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        bannerText?.let { msg ->
            item(key = "asm_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth().testTag("asm_status_banner"),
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

        item(key = "asm_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StudioMediaTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(tab.tag),
                    )
                }
            }
        }

        when (selectedTab) {
            StudioMediaTab.PROJECTS -> {
                // Summary Metrics
                item(key = "asm_metrics") {
                    val totalGross = projects.sumOf { it.grossRevenueUsd }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricCard(
                            title = "Total Production Revenue",
                            value = "$${String.format(Locale.US, "%,.0f", totalGross)}",
                            subtitle = "${projects.size} Cartoons, MVs & Movies",
                            modifier = Modifier.weight(1f),
                        )
                        MetricCard(
                            title = "Google Play AAB Ready",
                            value = "${projects.count { it.androidPlayReadyStatus.contains("READY") }}",
                            subtitle = "SDK 36 / Media3 ExoPlayer",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // New Production Form
                item(key = "asm_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Register Cartoon, Music Video or Movie Production", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(
                                value = newTitleInput,
                                onValueChange = { newTitleInput = it },
                                label = { Text("Production Title") },
                                modifier = Modifier.fillMaxWidth().testTag("input_asm_title"),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                MediaProductionCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = newCategory == cat,
                                        onClick = { newCategory = cat },
                                        label = { Text(cat.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newDurationInput,
                                    onValueChange = { newDurationInput = it },
                                    label = { Text("Duration (Mins)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("input_asm_duration"),
                                )
                                OutlinedTextField(
                                    value = newGrossInput,
                                    onValueChange = { newGrossInput = it },
                                    label = { Text("Gross Revenue ($)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("input_asm_gross"),
                                )
                            }
                            Button(
                                onClick = {
                                    val dur = newDurationInput.toIntOrNull() ?: 30
                                    val gross = newGrossInput.toDoubleOrNull() ?: 100000.0
                                    projects = AnikaStudioAndMediaPipelineEngine.registerNewProject(
                                        context = context,
                                        title = newTitleInput.trim().ifEmpty { "New Studio Release" },
                                        category = newCategory,
                                        durationMinutes = dur,
                                        productionGrade = "MOVIE_GRADE_15",
                                        grossRevenueUsd = gross,
                                    )
                                    splits = AnikaStudioAndMediaPipelineEngine.loadSplits(context)
                                    bannerText = "Registered production and generated multi-party payout pipeline."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_register_project"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Register & Generate Payout Pipeline")
                            }
                        }
                    }
                }

                items(projects, key = { it.projectId }) { proj ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().testTag("proj_card_${proj.projectId}"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(proj.projectId, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Text(proj.androidPlayReadyStatus, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = brand.emerald))
                            }
                            Text(proj.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text("Category: ${proj.category.label} (${proj.durationMinutes} mins)", style = MaterialTheme.typography.bodySmall, color = brand.cyan)
                            Text("Gross Revenue: $${String.format(Locale.US, "%,.2f", proj.grossRevenueUsd)} · Grade: ${proj.productionGrade}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                            Text("Android Spec: ${proj.category.androidPlayerSpec}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Text("SHA-256: ${proj.projectSha256.take(24)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                        }
                    }
                }
            }

            StudioMediaTab.PAYOUT_PIPELINE -> {
                item(key = "asm_payout_header") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Multi-Party Royalty & Revenue Payout Pipeline", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "Automatically splits earnings across Creators (50%), Studio (30%), Artists (10%), and Distribution Partners (10%) with FedNow/Base USDC rails.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                items(splits, key = { it.splitId }) { split ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().testTag("split_card_${split.splitId}"),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(16.dp))
                                    Text(split.partyRole.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                }
                                Text("Project: ${split.projectTitle}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text("Recipient: ${split.recipientName} (${split.rail})", style = MaterialTheme.typography.bodySmall)
                                Text("Gross: $${String.format(Locale.US, "%,.2f", split.grossAllocationUsd)} · Net Payout: $${String.format(Locale.US, "%,.2f", split.netPayoutUsd)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = brand.emerald))
                                Text("SHA-256: ${split.receiptSha256.take(24)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                            }
                            IconButton(
                                onClick = {
                                    onCopyText(split.splitId, "${split.splitId}|${split.netPayoutUsd}|${split.receiptSha256}")
                                    bannerText = "Copied receipt proof for ${split.splitId}."
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy receipt")
                            }
                        }
                    }
                }
            }

            StudioMediaTab.WEBSITE_PORTAL -> {
                item(key = "asm_website_card") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("New Studio Tools Website Bundle", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                OutlinedButton(
                                    onClick = {
                                        websiteBundle = AnikaStudioAndMediaPipelineEngine.generateStudioToolsWebsite()
                                        bannerText = "Regenerated studio website bundle successfully."
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_regen_website"),
                                ) {
                                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Regenerate", fontSize = 12.sp)
                                }
                            }
                            Text("Bundle Title: ${websiteBundle.bundleTitle}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = brand.cyan)
                            Text("HTML Snippet Preview (index.html):", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = websiteBundle.indexHtml.take(600) + "\n...",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                            Button(
                                onClick = {
                                    onCopyText("Anika Studio Website HTML", websiteBundle.indexHtml)
                                    bannerText = "Copied full website HTML bundle to clipboard."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_copy_website_html"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Website HTML Bundle")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = brand.emerald))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
        }
    }
}
