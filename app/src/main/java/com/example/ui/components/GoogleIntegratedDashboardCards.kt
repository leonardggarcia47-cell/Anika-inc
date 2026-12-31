package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.bridge.AnikaGoogleBindings
import com.example.bridge.FrontendBuildModuleItem
import com.example.bridge.GoogleBackgroundCheckReport
import com.example.bridge.GoogleProductHealthStatus
import com.example.bridge.GoogleTechBuildPlan
import com.example.bridge.GoogleTechBuilderUiState
import com.example.bridge.IntegratedDashboardSection
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun IntegratedDashboardHeaderStrip(
    selectedSection: IntegratedDashboardSection,
    onSelectSection: (IntegratedDashboardSection) -> Unit,
    bgReport: GoogleBackgroundCheckReport?,
    hasActivePlan: Boolean,
    frontendModuleCount: Int,
) {
    val brand = LocalAnikaBrandColors.current
    val passed = bgReport?.passedCount ?: 0
    val total = bgReport?.totalCount ?: 8

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("integrated_dashboard_header"),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            brand.cyanContainer.copy(alpha = 0.25f),
                            brand.emeraldContainer.copy(alpha = 0.16f),
                        ),
                    ),
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brand.cyanContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.DashboardCustomize,
                        contentDescription = "Google × Anika Integrated Dashboard",
                        tint = brand.cyan,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GOOGLE × ANIKA INC • INTEGRATED DASHBOARD",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Tech Builder • Background Checks • Frontend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Badge(containerColor = brand.emeraldContainer) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        color = brand.emerald,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DashboardKpiTile(
                    label = "GOOGLE STACK",
                    value = "$passed/$total",
                    accentColor = brand.emerald,
                    modifier = Modifier.weight(1f),
                )
                DashboardKpiTile(
                    label = "BG MONITOR",
                    value = if (bgReport?.backgroundMonitorActive == true) "15m LIVE" else "MANUAL",
                    accentColor = brand.cyan,
                    modifier = Modifier.weight(1f),
                )
                DashboardKpiTile(
                    label = "FRONTEND",
                    value = "$frontendModuleCount MODS",
                    accentColor = if (hasActivePlan) brand.emerald else brand.violet,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IntegratedDashboardSection.entries.forEach { section ->
                    FilterChip(
                        selected = selectedSection == section,
                        onClick = { onSelectSection(section) },
                        label = { Text(section.label) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_section_chip_${section.name.lowercase()}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiTile(
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoogleTechBuilderCard(
    state: GoogleTechBuilderUiState,
    onPromptChange: (String) -> Unit,
    onBuildTechnology: (String) -> Unit,
    onSyncPlanToCloud: (GoogleTechBuildPlan) -> Unit,
    onCopyText: (String, String) -> Unit,
    onDismissError: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("google_tech_builder_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brand.violetContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Google Gemini Tech Builder",
                        tint = brand.violet,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GOOGLE GEMINI TECH ARCHITECT • FIREBASE.AI",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.violet,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Have Google Build Anika Technology",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Text(
                text = "Uses Firebase AI Logic (gemini-4-hydrogen LOW → gemini-3.5-flash-lite failover) with App Check to architect Cloud Run endpoints, MCP/A2A connectors, Workspace pipelines, and Jetpack Compose specs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GoogleTechBuilderUiState.BUILD_PRESETS.forEachIndexed { idx, (label, presetPrompt) ->
                    FilterChip(
                        selected = state.promptInput.trim() == presetPrompt.trim(),
                        onClick = { onPromptChange(presetPrompt) },
                        label = { Text(label) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("google_tech_preset_$idx"),
                    )
                }
            }

            OutlinedTextField(
                value = state.promptInput,
                onValueChange = onPromptChange,
                label = { Text("Technology & Frontend Build Objective") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("google_tech_prompt_input"),
            )

            Button(
                onClick = { onBuildTechnology(state.promptInput) },
                enabled = !state.isBuilding && state.promptInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("build_google_tech_btn"),
            ) {
                if (state.isBuilding) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Building Technology with Google Gemini...")
                } else {
                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Build Technology with Google Gemini")
                }
            }

            state.errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_tech_error_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissError,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss Tech Build Error",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.activePlan != null) {
                state.activePlan?.let { plan ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("google_tech_build_result_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = plan.technologyTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.emerald,
                                    modifier = Modifier.weight(1f),
                                )
                                Badge(containerColor = brand.violetContainer) {
                                    Text(
                                        text = plan.modelUsed,
                                        color = brand.violet,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = plan.architectureSummary,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (plan.googleProductsStack.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    plan.googleProductsStack.forEach { prod ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = brand.cyanContainer,
                                        ) {
                                            Text(
                                                text = prod,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = brand.cyan,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = brand.cardBorder)
                            Text("Backend Cloud Run Spec", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = brand.cyan)
                            Text(plan.backendCloudRunSpec, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Frontend Compose Build Spec", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = brand.violet)
                            Text(plan.frontendComposeSpec, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (plan.backgroundCheckGates.isNotEmpty()) {
                                Text("Background Verification Gates", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = brand.emerald)
                                plan.backgroundCheckGates.forEach { gate ->
                                    Text("• $gate", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val fullSpec = buildString {
                                            appendLine("# ${plan.technologyTitle}")
                                            appendLine(plan.architectureSummary)
                                            appendLine("\n## Google Products\n${plan.googleProductsStack.joinToString(", ")}")
                                            appendLine("\n## Backend Cloud Run Spec\n${plan.backendCloudRunSpec}")
                                            appendLine("\n## Frontend Compose Spec\n${plan.frontendComposeSpec}")
                                            appendLine("\n## Background Gates\n${plan.backgroundCheckGates.joinToString("\n- ", "- ")}")
                                        }
                                        onCopyText("Google Tech Blueprint", fullSpec)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("copy_tech_blueprint_btn"),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy Spec")
                                }
                                Button(
                                    onClick = { onSyncPlanToCloud(plan) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("sync_tech_blueprint_btn"),
                                ) {
                                    Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sync to Bridge")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleProductsBackgroundCheckCard(
    report: GoogleBackgroundCheckReport?,
    isChecking: Boolean,
    autoMonitorEnabled: Boolean,
    onRunBackgroundCheck: () -> Unit,
    onToggleAutoMonitor: (Boolean) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("google_products_bg_check_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(brand.emeraldContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FactCheck,
                            contentDescription = "Google Products Background Check",
                            tint = brand.emerald,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "DIRECT GOOGLE PRODUCTS & BACKGROUND CHECK",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Continuous Infrastructure Verification",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (report != null) {
                    Badge(containerColor = brand.emeraldContainer) {
                        Text(
                            text = "${report.passedCount}/${report.totalCount} OK",
                            color = brand.emerald,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "15-Min Background Monitor (WorkManager)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (report != null) {
                            "Last check: ${report.checkedAtUtc} (${report.triggerSource})"
                        } else {
                            "Probes Gemini, Firebase Auth, Cloud Run, Firestore, Workspace & Base L2"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = autoMonitorEnabled,
                    onCheckedChange = onToggleAutoMonitor,
                    modifier = Modifier.testTag("toggle_bg_monitor_switch"),
                )
            }

            Button(
                onClick = onRunBackgroundCheck,
                enabled = !isChecking,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("run_google_bg_check_btn"),
            ) {
                if (isChecking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Running Google Products Check...")
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Run Full Google Background Check Now")
                }
            }

            if (report == null) {
                Text(
                    text = "Tap above to run a live background check across all 8 Google Products & Anika Inc systems.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    report.products.forEach { item ->
                        val (statusColor, statusLabel, iconVec) = when (item.status) {
                            GoogleProductHealthStatus.CONNECTED -> Triple(brand.emerald, "CONNECTED", Icons.Filled.CheckCircle)
                            GoogleProductHealthStatus.CONFIGURED -> Triple(brand.cyan, "CONFIGURED", Icons.Filled.CloudDone)
                            GoogleProductHealthStatus.NEEDS_AUTH -> Triple(brand.amber, "SIGN-IN REQ", Icons.Filled.Shield)
                            GoogleProductHealthStatus.WARNING -> Triple(MaterialTheme.colorScheme.error, "CHECK WARN", Icons.Filled.WarningAmber)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bg_product_row_${item.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = iconVec,
                                    contentDescription = statusLabel,
                                    tint = statusColor,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = item.productName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        val latencyTag = item.latencyMs?.let { "$statusLabel • ${it}ms" } ?: statusLabel
                                        Text(
                                            text = latencyTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Text(
                                        text = item.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.cyan,
                                    )
                                    Text(
                                        text = item.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnikaFrontendBuildCard(
    modules: List<FrontendBuildModuleItem>,
    isBusy: Boolean,
    onOpenFrontendRoute: (String) -> Unit,
    onQuickWorkspaceAction: (moduleId: String, action: String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("anika_frontend_build_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FRONTEND BUILD • COMPOSE MATERIAL 3",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Anika Inc Active App Modules",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = AnikaGoogleBindings.ANDROID_PACKAGE_NAME,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                modules.forEach { mod ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("frontend_module_row_${mod.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mod.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(mod.stackSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(mod.buildStatus, style = MaterialTheme.typography.labelSmall, color = brand.emerald, fontFamily = FontFamily.Monospace)
                            }
                            if (mod.route != "google_bridge") {
                                OutlinedButton(
                                    onClick = { onOpenFrontendRoute(mod.route) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("launch_frontend_module_${mod.id}"),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Open")
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = brand.cardBorder)
            Text(
                text = "Direct Google Workspace Quick Triggers (OkHttp Bearer Auth)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = brand.cyan,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    Triple("drive", "list_assets", "Drive Assets"),
                    Triple("gmail", "list_licensing_threads", "Gmail Threads"),
                    Triple("sheets", "read_royalty_schedule", "Sheets Royalties"),
                    Triple("docs", "read_agreement_doc", "Docs Agreement"),
                    Triple("calendar", "list_settlement_milestones", "Calendar Sync"),
                ).forEach { (modId, action, label) ->
                    OutlinedButton(
                        onClick = { onQuickWorkspaceAction(modId, action) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quick_workspace_btn_$modId"),
                    ) {
                        Text(label)
                    }
                }
            }
        }
    }
}
