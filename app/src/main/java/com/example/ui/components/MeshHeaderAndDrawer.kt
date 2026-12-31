package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.AnikaRoutes
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.BaseMeshTelemetry
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.MeshNodeConfig
import java.text.NumberFormat
import java.util.Locale

data class SidebarNavEntry(
    val route: String,
    val label: String,
    val badge: String?,
    val icon: ImageVector,
    val testTag: String,
)

data class SidebarSectionGroup(
    val title: String,
    val entries: List<SidebarNavEntry>,
)

val SidebarSections: List<SidebarSectionGroup> = listOf(
    SidebarSectionGroup(
        title = "CORE",
        entries = listOf(
            SidebarNavEntry(AnikaRoutes.ROUTE_HUB, "Hub", null, Icons.Filled.Dashboard, "sidebar_hub"),
            SidebarNavEntry(AnikaRoutes.ROUTE_APP_LAUNCHER, "All Workspaces", "APPS", Icons.Filled.Apps, "sidebar_app_launcher"),
            SidebarNavEntry(AnikaRoutes.ROUTE_PLATFORM_HUB, "IP & Token Vault", "VAULT", Icons.Filled.Token, "sidebar_platform_hub"),
            SidebarNavEntry(AnikaRoutes.ROUTE_CIVIC_OVERSIGHT_PLATFORM, "Oversight Platform", "HUB", Icons.Filled.VerifiedUser, "sidebar_civic_oversight_platform"),
        ),
    ),
    SidebarSectionGroup(
        title = "LAW & FINANCE",
        entries = listOf(
            SidebarNavEntry(AnikaRoutes.ROUTE_LAWYER_TOOLS, "Lawyer Tools & Courts", "LAW", Icons.Filled.Gavel, "sidebar_lawyer_tools_connections"),
            SidebarNavEntry(AnikaRoutes.ROUTE_GOV_SPEND_REGULATION, "Gov Spend Regulation", "SPEND", Icons.Filled.AccountBalance, "sidebar_gov_spend_regulation"),
            SidebarNavEntry(AnikaRoutes.ROUTE_FIN_OS, "ANIKA FinOS", "FIN", Icons.Filled.AccountBalance, "sidebar_fin_os"),
            SidebarNavEntry(AnikaRoutes.ROUTE_BROWSER_WALLET, "Browser Wallet", "BASE", Icons.Filled.Language, "sidebar_browser_wallet"),
            SidebarNavEntry(AnikaRoutes.ROUTE_AUTOMOTIVE_RWA, "Automotive RWA", "CARS", Icons.Filled.DirectionsCar, "sidebar_automotive_rwa"),
        ),
    ),
    SidebarSectionGroup(
        title = "AI & CLOUD",
        entries = listOf(
            SidebarNavEntry(AnikaRoutes.ROUTE_SIDEBAR_AI, "AI Studio", "GEMINI", Icons.Filled.SmartToy, "sidebar_ai_studio"),
            SidebarNavEntry(AnikaRoutes.ROUTE_SOUND_LAB, "Sound & Audio Lab", "DSP", Icons.Filled.GraphicEq, "sidebar_sound_lab"),
            SidebarNavEntry(AnikaRoutes.ROUTE_GOOGLE_BRIDGE, "Google Bridge", "API", Icons.Filled.Hub, "sidebar_google_bridge"),
        ),
    ),
)

val SidebarDestinations: List<SidebarNavEntry> = SidebarSections.flatMap { it.entries }

@Composable
fun AnikaTopMeshBar(
    meshConfig: MeshNodeConfig,
    telemetry: BaseMeshTelemetry,
    linkedWalletAddress: String?,
    is247TradingActive: Boolean = false,
    onOpenMenu: () -> Unit,
    onConfigureMeshAndKeys: () -> Unit,
    onRefreshTelemetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val blockFormatted = remember(telemetry.blockNumber) {
        if (telemetry.blockNumber > 0L) {
            "#" + NumberFormat.getIntegerInstance(Locale.US).format(telemetry.blockNumber)
        } else {
            "Base 8453"
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onClick = onOpenMenu,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("menu_wallet_sidebar_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = "Open Navigation Drawer",
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Menu",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = "ANIKA",
                style = MaterialTheme.typography.labelLarge,
                color = brand.cyan,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            MeshStatusPill(
                label = if (is247TradingActive) "24/7" else "Base",
                value = if (is247TradingActive) "ARMED" else blockFormatted,
            )

            IconButton(
                onClick = onConfigureMeshAndKeys,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("configure_mesh_keys_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Configure Mesh & Keys",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(
                onClick = onRefreshTelemetry,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("refresh_mesh_telemetry_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh Base Telemetry",
                    tint = brand.emerald,
                )
            }
        }
    }
}

@Composable
private fun MeshStatusPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "$label:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AnikaSidebarDrawerSheet(
    currentRoute: String?,
    meshConfig: MeshNodeConfig,
    linkedWalletAddress: String?,
    onSelectRoute: (String) -> Unit,
    onConnectWallet: () -> Unit,
    onOpenCoinbaseProfile: () -> Unit,
    onConfigureMeshAndKeys: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    ModalDrawerSheet(
        modifier = Modifier.width(304.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "ANIKA INCORPORATED",
                    style = MaterialTheme.typography.titleMedium,
                    color = brand.cyan,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${LeonardGarciaRegistry.VALIDATOR_ENS} • ${meshConfig.nodeId}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (linkedWalletAddress.isNullOrBlank()) "Coinbase Profile" else "Wallet Linked (Base 8453)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.emerald,
                                )
                                Text(
                                    text = linkedWalletAddress ?: LeonardGarciaRegistry.COINBASE_PROFILE_ADDRESS,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(onClick = onConnectWallet) {
                                Text(if (linkedWalletAddress.isNullOrBlank()) "Connect" else "Switch")
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenCoinbaseProfile,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("drawer_open_cb_profile_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Coinbase Profile")
                        }
                    }
                }
            }

            HorizontalDivider()
            Spacer(modifier = Modifier.height(4.dp))

            SidebarSections.forEach { section ->
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
                section.entries.forEach { item ->
                    val selected = currentRoute == item.route
                    NavigationDrawerItem(
                        label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        selected = selected,
                        onClick = { onSelectRoute(item.route) },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        badge = item.badge?.let { b ->
                            {
                                Badge(containerColor = brand.cyanContainer) {
                                    Text(
                                        text = b,
                                        color = brand.cyan,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 0.dp)
                            .height(48.dp)
                            .testTag(item.testTag),
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider()
            OutlinedButton(
                onClick = onConfigureMeshAndKeys,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Configure Mesh & Keys")
            }
        }
    }
}

@Composable
fun ConfigureMeshKeysDialog(
    currentConfig: MeshNodeConfig,
    onDismiss: () -> Unit,
    onSave: (nodeId: String, customRpcUrl: String, etherscanApiKey: String?) -> Unit,
) {
    var nodeId by remember { mutableStateOf(currentConfig.nodeId) }
    var customRpc by remember { mutableStateOf(currentConfig.customRpcUrl) }
    var etherscanKey by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .widthIn(max = 520.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null)
                    Text(
                        text = "Configure Mesh & Keys",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Text(
                    text = "Configure your Base Mainnet (Chain ID 8453) mesh node and optional custom RPC URL. No API keys or secrets are required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = nodeId,
                    onValueChange = { nodeId = it },
                    label = { Text("Mesh Node ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("mesh_node_id_input"),
                )
                OutlinedTextField(
                    value = customRpc,
                    onValueChange = { customRpc = it },
                    label = { Text("Custom Base Mainnet RPC URL") },
                    placeholder = { Text("https://mainnet.base.org") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("mesh_rpc_url_input"),
                )
                OutlinedTextField(
                    value = etherscanKey,
                    onValueChange = { etherscanKey = it },
                    label = { Text("Explorer Key (Optional)") },
                    placeholder = { Text("Leave blank for public Base RPC") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("etherscan_v2_key_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val keyToSave = etherscanKey.trim().takeIf { it.isNotEmpty() }
                            onSave(nodeId, customRpc, keyToSave)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_mesh_keys_btn"),
                    ) {
                        Text("Save Config")
                    }
                }
            }
        }
    }
}
