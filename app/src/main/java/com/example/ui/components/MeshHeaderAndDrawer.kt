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
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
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
import androidx.compose.ui.window.Dialog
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

val SidebarDestinations = listOf(
    SidebarNavEntry(AnikaRoutes.ROUTE_APP_LAUNCHER, "Phone Apps", "HOME", Icons.Filled.Apps, "sidebar_app_launcher"),
    SidebarNavEntry(AnikaRoutes.ROUTE_HUB, "Hub", null, Icons.Filled.Dashboard, "sidebar_hub"),
    SidebarNavEntry(AnikaRoutes.ROUTE_CIVIC_OVERSIGHT_PLATFORM, "Oversight Platform", "ALL", Icons.Filled.VerifiedUser, "sidebar_civic_oversight_platform"),
    SidebarNavEntry(AnikaRoutes.ROUTE_CONSTITUTIONAL_OFFICIAL_RULES, "Officials Rules & Editor", "EDIT", Icons.Filled.Gavel, "sidebar_constitutional_official_rules"),
    SidebarNavEntry(AnikaRoutes.ROUTE_UCC_CORPORATE_REGISTRY, "UCC & Corporate Search", "UCC", Icons.Filled.Search, "sidebar_ucc_corporate_registry"),
    SidebarNavEntry(AnikaRoutes.ROUTE_CONTRACT_WRITER_TOOLSUITE, "Contract Writers Suite", "10 WRITERS", Icons.Filled.Description, "sidebar_contract_writer_toolsuite"),
    SidebarNavEntry(AnikaRoutes.ROUTE_OFFICIAL_WEBSITE_HUB, "Official Website & Channels", "WEB", Icons.Filled.Language, "sidebar_official_website_hub"),
    SidebarNavEntry(AnikaRoutes.ROUTE_BANK_COMPLIANCE_AUDIT, "Bank Audit & Penalties", "CMP", Icons.Filled.Gavel, "sidebar_bank_compliance_audit"),
    SidebarNavEntry(AnikaRoutes.ROUTE_CHILD_PROTECTION_COMPLIANCE, "Child Protection & Awards", "FAR", Icons.Filled.VerifiedUser, "sidebar_child_protection_compliance"),
    SidebarNavEntry(AnikaRoutes.ROUTE_BROWSER_WALLET, "Browser Wallet", "WEB3", Icons.Filled.Language, "sidebar_browser_wallet"),
    SidebarNavEntry(AnikaRoutes.ROUTE_PREDICTIVE_AI, "Predictive AI", "ALPHA", Icons.Filled.QueryStats, "sidebar_predictive_ai"),
    SidebarNavEntry(AnikaRoutes.ROUTE_ONLINE_CHECKOUT, "Marketplace", "SHOP", Icons.Filled.ShoppingCart, "sidebar_online_checkout"),
    SidebarNavEntry(AnikaRoutes.ROUTE_AGENT_TRADING, "Agent Trading", "BOT", Icons.AutoMirrored.Filled.TrendingUp, "sidebar_agent_trading"),
    SidebarNavEntry(AnikaRoutes.ROUTE_GAS_OPTIMIZER, "Gas & Blob", "L2", Icons.Filled.LocalGasStation, "sidebar_gas_optimizer"),
    SidebarNavEntry(AnikaRoutes.ROUTE_MEV_SCANNER, "MEV Shield", "RPC", Icons.Filled.Security, "sidebar_mev_scanner"),
    SidebarNavEntry(AnikaRoutes.ROUTE_AUTOMOTIVE_RWA, "Automotive RWA", "CARS", Icons.Filled.DirectionsCar, "sidebar_automotive_rwa"),
    SidebarNavEntry(AnikaRoutes.ROUTE_SIDEBAR_AI, "AI Studio", "GEMINI", Icons.Filled.SmartToy, "sidebar_ai_studio"),
    SidebarNavEntry(AnikaRoutes.ROUTE_WORLDS_IP, "Worlds & IP", "BASE", Icons.Filled.AutoAwesome, "sidebar_worlds_ip"),
    SidebarNavEntry(AnikaRoutes.ROUTE_COMMUNITY_TRANSPARENCY, "Transparency", "AUDIT", Icons.Filled.VerifiedUser, "sidebar_community_transparency"),
    SidebarNavEntry(AnikaRoutes.ROUTE_SOUND_LAB, "Sound Lab", "432Hz", Icons.Filled.GraphicEq, "sidebar_sound_lab"),
    SidebarNavEntry(AnikaRoutes.ROUTE_MP3_TO_WAV, "MP3 to WAV", "DSP", Icons.Filled.GraphicEq, "sidebar_mp3_to_wav"),
    SidebarNavEntry(AnikaRoutes.ROUTE_VIDEO_PRODUCTION, "Video Maker", "MP4", Icons.Filled.AutoAwesome, "sidebar_video_production"),
    SidebarNavEntry(AnikaRoutes.ROUTE_GEN5_CLOUD, "Gen-5 Cloud", "SYNC", Icons.Filled.CloudQueue, "sidebar_gen5_cloud"),
    SidebarNavEntry(AnikaRoutes.ROUTE_SELF_PUBLISHER_PORTAL, "Self-Publisher Portal", "PUB", Icons.Filled.Publish, "sidebar_self_publisher_portal"),
    SidebarNavEntry(AnikaRoutes.ROUTE_GOOGLE_BRIDGE, "Google Bridge", "API", Icons.Filled.Hub, "sidebar_google_bridge"),
    SidebarNavEntry(AnikaRoutes.ROUTE_ENGINEERING_LAB, "Build & Hardware", "FORGE", Icons.Filled.DeveloperBoard, "sidebar_engineering_lab"),
    SidebarNavEntry(AnikaRoutes.ROUTE_ENGINEERING_LAB_GRID, "Engineering Lab Grid", "TOOLS", Icons.Filled.Build, "sidebar_eng_lab_grid"),
    SidebarNavEntry(AnikaRoutes.ROUTE_MUSE_V6_COMMAND_CENTER, "Meta Muse v6.0", "v6.0", Icons.Filled.AutoAwesome, "sidebar_muse_v6"),
    SidebarNavEntry(AnikaRoutes.ROUTE_MUSE_SOCIAL, "Muse v6.1 Social", "v6.1", Icons.Filled.Share, "sidebar_muse_social"),
    SidebarNavEntry(AnikaRoutes.ROUTE_MUSE_AUTONOMOUS_V63, "Meta Muse v6.3", "v6.3", Icons.Filled.Psychology, "sidebar_muse_autonomous"),
    SidebarNavEntry(AnikaRoutes.ROUTE_UNIVERSAL_CONNECT, "ANIKA Nexus v5.0", "v5.0", Icons.Filled.Hub, "sidebar_universal_connect"),
    SidebarNavEntry(AnikaRoutes.ROUTE_MOVIE_STUDIO, "ANIKA Movie Studio", "FILM", Icons.Filled.AutoAwesome, "sidebar_movie_studio"),
    SidebarNavEntry(AnikaRoutes.ROUTE_BLOCKCHAIN_HUB, "ANIKA Nexus 6.0 Web3", "CHAIN", Icons.Filled.Hub, "sidebar_blockchain_hub"),
    SidebarNavEntry(AnikaRoutes.ROUTE_SECURITY_INTELLIGENCE, "ANIKA Security Intelligence", "SEC", Icons.Filled.Security, "sidebar_security_intelligence"),
    SidebarNavEntry(AnikaRoutes.ROUTE_IP_VALUATION, "ANIKA IP Valuation", "VAL", Icons.Filled.QueryStats, "sidebar_ip_valuation"),
    SidebarNavEntry(AnikaRoutes.ROUTE_IP_VALUATION_COMPARISON, "IP Value vs Comps", "COMPS", Icons.AutoMirrored.Filled.CompareArrows, "sidebar_ip_valuation_comparison"),
    SidebarNavEntry(AnikaRoutes.ROUTE_MUSIC_ASSET_REGISTRY, "Music Asset Registry", "MUSIC", Icons.Filled.LibraryMusic, "sidebar_music_asset_registry"),
    SidebarNavEntry(AnikaRoutes.ROUTE_NFT_AGENT_SUITE, "AI NFT Agent Suite", "NFT", Icons.Filled.AutoAwesome, "sidebar_nft_agent_suite"),
    SidebarNavEntry(AnikaRoutes.ROUTE_COINBASE_CONTROL, "Coinbase Control", "CB", Icons.Filled.AccountBalanceWallet, "sidebar_coinbase_control"),
    SidebarNavEntry(AnikaRoutes.ROUTE_MASTER_IP_CATALOG, "Master IP Catalog", "CATALOG", Icons.Filled.Inventory, "sidebar_master_ip_catalog"),
    SidebarNavEntry(AnikaRoutes.ROUTE_NEXUS_TOOLBOX, "Nexus Toolbox", "12 WS", Icons.Filled.Build, "sidebar_nexus_toolbox"),
    SidebarNavEntry(AnikaRoutes.ROUTE_AI_DEV_CENTER, "AI Dev & Base Center", "31 TOOLS", Icons.Filled.DeveloperBoard, "sidebar_ai_dev_center"),
    SidebarNavEntry(AnikaRoutes.ROUTE_MUSE_BUSINESS_OPS, "Muse Enterprise Ops v4", "343 TOOLS", Icons.Filled.BusinessCenter, "sidebar_muse_business_v4"),
    SidebarNavEntry(AnikaRoutes.ROUTE_UNIVERSAL_ASSET_CENTER, "Universal Asset Center", "SEC 52", Icons.Filled.SwapHoriz, "sidebar_universal_asset_center"),
    SidebarNavEntry(AnikaRoutes.ROUTE_TOKEN_ANALYTICS, "Base IP Token Analytics", "CHARTS", Icons.AutoMirrored.Filled.TrendingUp, "sidebar_token_analytics"),
    SidebarNavEntry(AnikaRoutes.ROUTE_SETTLEMENT_LOG, "Mainnet Settlement Log", "TX LOG", Icons.AutoMirrored.Filled.ReceiptLong, "sidebar_settlement_log"),
    SidebarNavEntry(AnikaRoutes.ROUTE_UNIVERSAL_AD_OPS, "Universal Ad Ops Center", "ADS", Icons.Filled.Analytics, "sidebar_universal_ad_ops"),
    SidebarNavEntry(AnikaRoutes.ROUTE_ADMIN_DIAGNOSTICS, "Admin Diagnostics", "DIAG", Icons.Filled.MonitorHeart, "sidebar_admin_diag"),
)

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
            "Syncing..."
        }
    }
    val gasFormatted = remember(telemetry.gasGwei) {
        if (telemetry.gasGwei > 0.0) {
            String.format(Locale.US, "%.4f Gwei", telemetry.gasGwei)
        } else {
            "-- Gwei"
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
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    contentDescription = "Open Menu & Wallet Sidebar",
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Menu & Wallet",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column {
                Text(
                    text = "ANIKA INCORPORATED",
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.cyan,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Garcia Unified Architecture",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
            MeshStatusPill(label = "Mesh Node", value = meshConfig.nodeId)
            MeshStatusPill(label = "Base Block", value = blockFormatted)
            MeshStatusPill(label = "Base Gas", value = gasFormatted)
            MeshStatusPill(label = "Etherscan V2 Key", value = meshConfig.etherscanKeyMasked)
            val effectiveWallet = linkedWalletAddress?.takeIf { it.isNotBlank() }
                ?: LeonardGarciaRegistry.COINBASE_PROFILE_ADDRESS
            MeshStatusPill(
                label = if (linkedWalletAddress.isNullOrBlank()) "CB Profile" else "Wallet",
                value = "${effectiveWallet.take(6)}...${effectiveWallet.takeLast(4)}",
            )
            if (is247TradingActive) {
                MeshStatusPill(
                    label = "24/7 Bot",
                    value = "ARMED",
                )
            }
            OutlinedButton(
                onClick = onConfigureMeshAndKeys,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("configure_mesh_keys_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Configure Mesh & Keys")
            }
            IconButton(
                onClick = onRefreshTelemetry,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("refresh_mesh_telemetry_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh Base Block & Gas",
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
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "$label:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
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
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
            Text(
                text = "ANIKA INCORPORATED",
                style = MaterialTheme.typography.labelSmall,
                color = brand.cyan,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Garcia Unified Architecture",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${LeonardGarciaRegistry.VALIDATOR_ENS} • ${meshConfig.nodeId}",
                style = MaterialTheme.typography.bodySmall,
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
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (linkedWalletAddress.isNullOrBlank()) "Coinbase Profile Active" else "SDK Linked (Base 8453)",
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
                            Text(if (linkedWalletAddress.isNullOrBlank()) "Connect SDK" else "Switch")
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
        Spacer(modifier = Modifier.height(6.dp))

        SidebarDestinations.forEach { item ->
            val selected = currentRoute == item.route
            NavigationDrawerItem(
                label = { Text(item.label) },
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
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .testTag(item.testTag),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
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

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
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
                    label = { Text("Optional Explorer Key (Not Required)") },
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
