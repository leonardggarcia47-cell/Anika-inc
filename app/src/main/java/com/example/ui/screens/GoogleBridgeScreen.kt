package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bridge.AnikaGoogleBindings
import com.example.bridge.AnikaGoogleBridgeUiState
import com.example.bridge.BridgeAuditEntry
import com.example.bridge.BridgeModuleCapability
import com.example.bridge.ExplicitAuthOperation
import com.example.bridge.GoogleTechBuildPlan
import com.example.bridge.GoogleTechBuilderUiState
import com.example.bridge.IntegratedDashboardSection
import com.example.ui.GoogleSettlementUiState
import com.example.ui.components.AnikaFrontendBuildCard
import com.example.ui.components.AndroidBuildDiagnosticsCard
import com.example.ui.components.AndroidPlatformToolsCard
import com.example.ui.components.ConnectionsHubCard
import com.example.ui.components.GeminiCapabilityStudioCard
import com.example.ui.components.GoogleDeploymentConsoleCard
import com.example.ui.components.GoogleProductsBackgroundCheckCard
import com.example.ui.components.GoogleTechBuilderCard
import com.example.ui.components.GoogleWeeklySettlementCard
import com.example.ui.components.IntegratedDashboardHeaderStrip
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.GooglePartnershipConfig
import java.text.NumberFormat
import java.util.Locale

@Composable
fun GoogleBridgeScreen(
    state: AnikaGoogleBridgeUiState,
    isSignedIn: Boolean,
    userEmail: String?,
    onSaveBridgeUrl: (String) -> Unit,
    onRefreshBridge: () -> Unit,
    onRunConnectorAction: (moduleId: String, action: String) -> Unit,
    onSyncIpMetadata: () -> Unit,
    onSyncGarciaRoyalty: () -> Unit,
    onRequestExplicitOperation: (ExplicitAuthOperation) -> Unit,
    onDismissExplicitDialog: () -> Unit,
    onConfirmExplicitOperation: (operation: ExplicitAuthOperation, reason: String) -> Unit,
    onDismissError: () -> Unit,
    onSignInClick: () -> Unit,
    onVerifyGoogleAnikaConnection: () -> Unit = {},
    googlePartnershipConfig: GooglePartnershipConfig = GooglePartnershipConfig(),
    googleSettlementState: GoogleSettlementUiState = GoogleSettlementUiState(),
    ethPriceUsd: Double? = null,
    onDispatchWeeklyPayout: (String, Double) -> Unit = { _, _ -> },
    onCopyText: (String, String) -> Unit = { _, _ -> },
    onDismissSettlementMessage: () -> Unit = {},
    techBuilderState: GoogleTechBuilderUiState = GoogleTechBuilderUiState(),
    onUpdateTechPrompt: (String) -> Unit = {},
    onBuildGoogleTech: (String) -> Unit = {},
    onSyncTechPlanToBridge: (GoogleTechBuildPlan) -> Unit = {},
    onDismissTechError: () -> Unit = {},
    onRunBackgroundCheck: () -> Unit = {},
    onToggleBackgroundMonitor: (Boolean) -> Unit = {},
    onNavigateRoute: (String) -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var bridgeUrlInput by remember(state.bridgeBaseUrl) { mutableStateOf(state.bridgeBaseUrl) }
    val presets = remember { AnikaGoogleBridgeUiState.endpointPresets() }
    val currencyFmt = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    var selectedSection by remember { mutableStateOf(IntegratedDashboardSection.ALL) }
    val frontendModules = remember { GoogleTechBuilderUiState.defaultFrontendModules() }

    val showGeminiStudio = selectedSection == IntegratedDashboardSection.ALL ||
        selectedSection == IntegratedDashboardSection.GEMINI_STUDIO
    val showConnections = selectedSection == IntegratedDashboardSection.ALL ||
        selectedSection == IntegratedDashboardSection.CONNECTIONS
    val showAndroidTools = selectedSection == IntegratedDashboardSection.ALL ||
        selectedSection == IntegratedDashboardSection.ANDROID_TOOLS
    val showTechBuilder = selectedSection == IntegratedDashboardSection.ALL ||
        selectedSection == IntegratedDashboardSection.TECH_BUILDER
    val showProductsCheck = selectedSection == IntegratedDashboardSection.ALL ||
        selectedSection == IntegratedDashboardSection.PRODUCTS_CHECK
    val showFrontendBuild = selectedSection == IntegratedDashboardSection.ALL ||
        selectedSection == IntegratedDashboardSection.FRONTEND_BUILD
    val showBridgeAudit = selectedSection == IntegratedDashboardSection.ALL ||
        selectedSection == IntegratedDashboardSection.BRIDGE_AUDIT

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("google_bridge_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "integrated_dashboard_header") {
            IntegratedDashboardHeaderStrip(
                selectedSection = selectedSection,
                onSelectSection = { selectedSection = it },
                bgReport = techBuilderState.backgroundReport,
                hasActivePlan = techBuilderState.activePlan != null,
                frontendModuleCount = frontendModules.size,
            )
        }

        if (showGeminiStudio) {
            item(key = "gemini_capability_studio") {
                GeminiCapabilityStudioCard(
                    onCopyText = onCopyText,
                )
            }
        }

        if (showConnections) {
            item(key = "connections_hub_card") {
                ConnectionsHubCard(
                    onCopyText = onCopyText,
                    onOpenExternalUrl = onOpenExternalUrl,
                )
            }
            item(key = "google_deploy_console_item") {
                GoogleDeploymentConsoleCard(
                    bridgeBaseUrl = state.bridgeBaseUrl,
                    onCopyText = onCopyText,
                )
            }
        }

        if (showAndroidTools) {
            item(key = "android_platform_tools_card") {
                AndroidPlatformToolsCard(
                    onCopyText = onCopyText,
                    onRunBackgroundCheck = onRunBackgroundCheck,
                )
            }
            item(key = "android_build_diagnostics_card") {
                AndroidBuildDiagnosticsCard(
                    onCopyText = onCopyText,
                )
            }
        }

        if (showTechBuilder) {
            item(key = "google_tech_builder") {
                GoogleTechBuilderCard(
                    state = techBuilderState,
                    onPromptChange = onUpdateTechPrompt,
                    onBuildTechnology = onBuildGoogleTech,
                    onSyncPlanToCloud = onSyncTechPlanToBridge,
                    onCopyText = onCopyText,
                    onDismissError = onDismissTechError,
                )
            }
        }

        if (showProductsCheck) {
            item(key = "google_products_bg_check") {
                GoogleProductsBackgroundCheckCard(
                    report = techBuilderState.backgroundReport,
                    isChecking = techBuilderState.isCheckingBackground,
                    autoMonitorEnabled = techBuilderState.autoBackgroundMonitorEnabled,
                    onRunBackgroundCheck = onRunBackgroundCheck,
                    onToggleAutoMonitor = onToggleBackgroundMonitor,
                )
            }
        }

        if (showFrontendBuild) {
            item(key = "anika_frontend_build") {
                AnikaFrontendBuildCard(
                    modules = frontendModules,
                    isBusy = state.isBusy,
                    onOpenFrontendRoute = onNavigateRoute,
                    onQuickWorkspaceAction = onRunConnectorAction,
                )
            }
        }

        if (showBridgeAudit) {
            item(key = "google_weekly_settlement") {
                GoogleWeeklySettlementCard(
                    config = googlePartnershipConfig,
                    ethPriceUsd = ethPriceUsd,
                    isDispatching = googleSettlementState.isDispatching,
                    lastMessage = googleSettlementState.lastMessage,
                    onDispatchPayout = onDispatchWeeklyPayout,
                    onCopyText = onCopyText,
                    onDismissMessage = onDismissSettlementMessage,
                )
            }
        }

        item(key = "bridge_hero") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 880.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Hub,
                            contentDescription = "ANIKA Google Bridge",
                            tint = brand.cyan,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ANIKA GOOGLE BRIDGE • SHARED INTEGRATION LAYER",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "IP-LIQUIDATOR × Garcia Sounds × ANIKA Android",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Badge(
                            containerColor = if (state.healthStatus == "HEALTHY") brand.emeraldContainer else brand.amberContainer,
                        ) {
                            Text(
                                text = state.healthStatus,
                                color = if (state.healthStatus == "HEALTHY") brand.emerald else brand.amber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Text(
                        text = "Authenticates strictly via Firebase ID tokens. Private Google Cloud & Gemini keys stay in Secret Manager on Cloud Run—never stored on Android.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BridgeSecurityBadge("NO RECORD OVERWRITES", Icons.Filled.Lock, brand.emerald)
                        BridgeSecurityBadge("READ / WRITE RBAC", Icons.Filled.AdminPanelSettings, brand.cyan)
                        BridgeSecurityBadge("ZERO KEYS ON DEVICE", Icons.Filled.Security, brand.violet)
                        BridgeSecurityBadge("IMMUTABLE AUDIT", Icons.Filled.VerifiedUser, brand.amber)
                    }

                    HorizontalDivider(color = brand.cardBorder)

                    Text(
                        text = "Primary GCP: ${AnikaGoogleBindings.GCP_PROJECT_ID} (#${AnikaGoogleBindings.GCP_PROJECT_NUMBER}) • Workspace GCP: ${AnikaGoogleBindings.WORKSPACE_PROJECT_ID} (#${AnikaGoogleBindings.WORKSPACE_PROJECT_NUMBER}) • Firestore: ${AnikaGoogleBindings.FIRESTORE_DATABASE_ID}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = bridgeUrlInput.trim().trimEnd('/') == preset.url,
                                onClick = {
                                    bridgeUrlInput = preset.url
                                    onSaveBridgeUrl(preset.url)
                                },
                                label = { Text(preset.label) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("bridge_preset_${preset.id}"),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = bridgeUrlInput,
                        onValueChange = { bridgeUrlInput = it },
                        label = { Text("Cloud Run Bridge URL (https://...)") },
                        placeholder = { Text("https://anika-google-bridge-706410201219.us-west2.run.app") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bridge_url_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onSaveBridgeUrl(bridgeUrlInput) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("save_bridge_url_btn"),
                        ) {
                            Text("Save Endpoint")
                        }
                        Button(
                            onClick = {
                                if (!isSignedIn) onSignInClick() else onRefreshBridge()
                            },
                            enabled = !state.isBusy,
                            modifier = Modifier
                                .weight(1.25f)
                                .minimumInteractiveComponentSize()
                                .testTag("sync_bridge_btn"),
                        ) {
                            if (state.isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Syncing...")
                            } else {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isSignedIn) "Connect & Sync" else "Google Sign-In")
                            }
                        }
                    }

                    Text(
                        text = if (isSignedIn) {
                            "Caller: ${userEmail ?: "Authenticated"} • Role: ${state.callerRole} • Treasury: ${AnikaGoogleBindings.OWNER_ENS} • Keys on device: ${state.keysShippedToAndroid}"
                        } else {
                            "Sign in with Google (${AnikaGoogleBindings.OPERATOR_EMAIL}) to obtain a Firebase ID token for Cloud Firestore & Bridge."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (showBridgeAudit) {
            item(key = "gcp_asset_inventory") {
                GoogleCloudAssetInventoryCard(
                    onOpenExternalUrl = onOpenExternalUrl,
                    onCopyText = onCopyText,
                )
            }
        }

        item(key = "verify_connection_card") {
            OutlinedButton(
                onClick = onVerifyGoogleAnikaConnection,
                enabled = !state.isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("verify_google_anika_connection_btn"),
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Verify Google × Anika Inc End-to-End Connection")
            }
        }

        if (state.connectionChecks.isNotEmpty()) {
            item(key = "connection_readiness") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (state.connectionOverallReady) brand.emerald.copy(alpha = 0.55f) else brand.amber.copy(alpha = 0.55f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connection_readiness_card"),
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
                                text = "Google × Anika Inc Connection Readiness",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${state.connectionChecks.count { it.ready }}/${state.connectionChecks.size} READY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (state.connectionOverallReady) brand.emerald else brand.amber,
                            )
                        }
                        state.connectionChecks.forEach { itemCheck ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = if (itemCheck.ready) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                    contentDescription = if (itemCheck.ready) "Ready" else "Action needed",
                                    tint = if (itemCheck.ready) brand.emerald else brand.amber,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = itemCheck.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = itemCheck.detail,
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

        state.errorMessage?.let { err ->
            item(key = "bridge_error") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bridge_error_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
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
                                contentDescription = "Dismiss Bridge Error",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }

        state.lastSyncResult?.let { last ->
            item(key = "bridge_last_sync") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = brand.emeraldContainer,
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bridge_last_sync_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${last.title} [${last.permissionTier}]",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.emerald,
                        )
                        Text(
                            text = last.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        last.eventId?.let {
                            Text(
                                text = "Pub/Sub Event: $it",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item(key = "domain_bridges_card") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = brand.violet)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("IP-LIQUIDATOR Adapter", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Assets: ${state.ipAssets.size} • Ledger Rows: ${state.ipLedgerCount} (Append-Only Guard Active)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onSyncIpMetadata,
                                enabled = !state.isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("ip_liquidator_metadata_sync_btn"),
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Metadata")
                            }
                            Button(
                                onClick = { onRequestExplicitOperation(ExplicitAuthOperation.IP_LIQUIDATOR_DRAWDOWN) },
                                enabled = !state.isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("ip_liquidator_drawdown_gate_btn"),
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Auth Drawdown")
                            }
                        }
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = brand.amber)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Garcia Sounds Adapter", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Catalog: ${state.garciaTracks.size} tracks • Net Royalty Sync: ${currencyFmt.format(state.garciaRoyaltyTotalUsd)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onSyncGarciaRoyalty,
                                enabled = !state.isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("garcia_sounds_royalty_sync_btn"),
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Append Royalty")
                            }
                            Button(
                                onClick = { onRequestExplicitOperation(ExplicitAuthOperation.GARCIA_SOUNDS_LICENSE_GRANT) },
                                enabled = !state.isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("garcia_sounds_license_gate_btn"),
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Auth License")
                            }
                        }
                    }
                }
            }
        }

        item(key = "modules_section_header") {
            Text(
                text = "Integration Modules (Read vs. Write RBAC)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        items(state.modules, key = { it.moduleId }) { mod ->
            BridgeModuleRowCard(
                module = mod,
                isBusy = state.isBusy,
                onRunRead = { action -> onRunConnectorAction(mod.moduleId, action) },
                onRunWrite = { action -> onRunConnectorAction(mod.moduleId, action) },
            )
        }

        item(key = "audit_trail_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Immutable Hash-Chained Audit Trail",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (state.auditIntegrity.valid) {
                        "SHA-256 VERIFIED (${state.auditIntegrity.checkedCount})"
                    } else {
                        "INTEGRITY ALERT"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.auditIntegrity.valid) brand.emerald else MaterialTheme.colorScheme.error,
                )
            }
        }

        if (state.auditEntries.isEmpty()) {
            item(key = "audit_empty") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Connect to the ANIKA Google Bridge backend to inspect cryptographically chained audit entries.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        } else {
            items(state.auditEntries, key = { it.seq }) { entry ->
                AuditEntryRow(entry = entry)
            }
        }
    }

    state.pendingExplicitOp?.let { op ->
        ExplicitAuthorizationDialog(
            operation = op,
            onDismiss = onDismissExplicitDialog,
            onConfirm = { reason -> onConfirmExplicitOperation(op, reason) },
        )
    }
}

@Composable
private fun BridgeSecurityBadge(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun BridgeModuleRowCard(
    module: BridgeModuleCapability,
    isBusy: Boolean,
    onRunRead: (String) -> Unit,
    onRunWrite: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bridge_module_${module.moduleId}"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = module.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = module.googleServices.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Badge(containerColor = brand.cyanContainer) {
                    Text(
                        text = module.status,
                        color = brand.cyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            if (module.readActions.isNotEmpty() || module.writeActions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    module.readActions.firstOrNull()?.let { readAct ->
                        if (module.moduleId != "google_identity") {
                            OutlinedButton(
                                onClick = { onRunRead(readAct) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Text("READ: $readAct", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    module.writeActions.firstOrNull()?.let { writeAct ->
                        Button(
                            onClick = { onRunWrite(writeAct) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize(),
                        ) {
                            Text("WRITE: $writeAct", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditEntryRow(entry: BridgeAuditEntry) {
    val brand = LocalAnikaBrandColors.current
    val outcomeColor = when (entry.outcome) {
        "ALLOWED" -> brand.emerald
        "CONFLICT_IMMUTABLE" -> brand.amber
        else -> MaterialTheme.colorScheme.error
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, outcomeColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "#${entry.seq} • ${entry.module}.${entry.action}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = entry.outcome,
                    style = MaterialTheme.typography.labelSmall,
                    color = outcomeColor,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = entry.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "SHA256: ${entry.entryHash.take(24)}… • ${entry.permissionTier}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExplicitAuthorizationDialog(
    operation: ExplicitAuthOperation,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var reason by remember {
        mutableStateOf(
            if (operation == ExplicitAuthOperation.IP_LIQUIDATOR_DRAWDOWN) {
                "Operator approved Q4 IP-LIQUIDATOR drawdown to Base L2 treasury"
            } else {
                "Operator approved Garcia Sounds master license preserving leonardg.base.eth"
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (operation == ExplicitAuthOperation.IP_LIQUIDATOR_DRAWDOWN) {
                    "Explicit Authorization: Financial Drawdown"
                } else {
                    "Explicit Authorization: IP Licensing"
                },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "This operation affects financial credit lines or IP licensing/ownership rights. Prior immutable ledger records and creator provenance remain locked and unmodified.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Authorization Reason (min 8 chars)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explicit_auth_reason_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim()) },
                enabled = reason.trim().length >= 8,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_explicit_auth_btn"),
            ) {
                Text("Authorize & Record")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun GoogleCloudAssetInventoryCard(
    onOpenExternalUrl: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val resources = remember { AnikaGoogleBindings.provisionedAssetInventory() }
    val workspaceCount = remember(resources) {
        resources.count { it.projectId == AnikaGoogleBindings.WORKSPACE_PROJECT_ID }
    }
    val primaryCount = remember(resources) {
        resources.count { it.projectId == AnikaGoogleBindings.GCP_PROJECT_ID }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 880.dp)
            .testTag("gcp_asset_inventory_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Inventory2,
                    contentDescription = "Google Cloud Asset Inventory",
                    tint = brand.emerald,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "IAM & ADMIN • CLOUD ASSET INVENTORY",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Provisioned Multi-Project GCP Resources",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Badge(containerColor = brand.cyanContainer) {
                    Text(
                        text = "PROVISIONED CONFIG",
                        color = brand.cyan,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Text(
                text = "Configured resource inventory across Workspace (${AnikaGoogleBindings.WORKSPACE_PROJECT_ID} • $workspaceCount assets) and Primary Cloud Run/Firebase (${AnikaGoogleBindings.GCP_PROJECT_ID} • $primaryCount assets). Open the Google Cloud Console links below for live IAM resource inspection.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onOpenExternalUrl(AnikaGoogleBindings.WORKSPACE_ASSET_INVENTORY_URL) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_workspace_asset_inventory_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Asset Inventory (${AnikaGoogleBindings.WORKSPACE_PROJECT_ID.take(16)}…)")
                }
                OutlinedButton(
                    onClick = { onOpenExternalUrl(AnikaGoogleBindings.PRIMARY_ASSET_INVENTORY_URL) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_primary_asset_inventory_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Primary GCP Inventory")
                }
                OutlinedButton(
                    onClick = {
                        onCopyText("Workspace GCP Project ID", AnikaGoogleBindings.WORKSPACE_PROJECT_ID)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("copy_workspace_project_id_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Project ID")
                }
            }

            HorizontalDivider(color = brand.cardBorder)

            resources.forEach { asset ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gcp_asset_item_${asset.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = asset.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = asset.regionOrScope,
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        Text(
                            text = "${asset.assetType} • ${asset.projectId} (#${asset.projectNumber})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            text = asset.resourceIdentifier,
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
