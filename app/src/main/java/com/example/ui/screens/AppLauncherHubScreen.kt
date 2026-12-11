package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.LeonardGarciaRegistry

data class BuiltInAppItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val isHot: Boolean = false,
)

@Composable
fun AppLauncherHubScreen(
    is247AgentActive: Boolean = false,
    onLaunchApp: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current

    val builtInApps = listOf(
        BuiltInAppItem(
            id = "anika_fin_os",
            title = "ANIKA FinOS 8.0",
            subtitle = "Banking, Commerce, Capital, IP, UCC & GL",
            icon = Icons.Filled.AccountBalance,
            route = "anika_fin_os",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "universal_connect",
            title = "ANIKA Nexus v5.0",
            subtitle = "Universal Connect & Registry",
            icon = Icons.Filled.Hub,
            route = "universal_connect_v5",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "wallet",
            title = "Browser Wallet",
            subtitle = "Coinbase SDK & Base 8453",
            icon = Icons.Filled.AccountBalanceWallet,
            route = "browser_wallet",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "agent_trading",
            title = "Agent Trading",
            subtitle = "24/7 Autonomous Bot",
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            route = "agent_trading",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "predictive_ai",
            title = "Predictive AI",
            subtitle = "Gemini Quant Alpha Signals",
            icon = Icons.Filled.QueryStats,
            route = "predictive_ai",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "online_checkout",
            title = "Marketplace",
            subtitle = "Posted Products & Base Pay",
            icon = Icons.Filled.ShoppingCart,
            route = "online_checkout",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "gas_optimizer",
            title = "Gas & Blob",
            subtitle = "L2 Fees & Treasury",
            icon = Icons.Filled.LocalGasStation,
            route = "gas_optimizer",
        ),
        BuiltInAppItem(
            id = "mev_scanner",
            title = "MEV Shield",
            subtitle = "Flash Arb & Private RPC",
            icon = Icons.Filled.Security,
            route = "mev_scanner",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "automotive_rwa",
            title = "Auto RWA",
            subtitle = "Bellevue Revuelto",
            icon = Icons.Filled.DirectionsCar,
            route = "automotive_rwa",
        ),
        BuiltInAppItem(
            id = "sidebar_ai",
            title = "Sidebar AI",
            subtitle = "Gemini 3.8 Flash Concierge",
            icon = Icons.Filled.SmartToy,
            route = "sidebar_ai",
        ),
        BuiltInAppItem(
            id = "worlds_ip",
            title = "Worlds & IP",
            subtitle = "Base IP Architecture",
            icon = Icons.Filled.AutoAwesome,
            route = "worlds_ip",
        ),
        BuiltInAppItem(
            id = "sound_lab",
            title = "Sound Lab",
            subtitle = "432/528 Hz Frequencies",
            icon = Icons.Filled.GraphicEq,
            route = "sound_lab",
        ),
        BuiltInAppItem(
            id = "mp3_to_wav_studio",
            title = "MP3 to WAV",
            subtitle = "MediaCodec Converter & DSP",
            icon = Icons.Filled.Transform,
            route = "mp3_to_wav_studio",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "video_production_maker",
            title = "Video Maker",
            subtitle = "On-Device H.264 MP4 Studio",
            icon = Icons.Filled.Videocam,
            route = "video_production_maker",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "gen5_cloud",
            title = "Gen-5 Cloud",
            subtitle = "Firebase & Telemetry",
            icon = Icons.Filled.CloudQueue,
            route = "gen5_cloud",
        ),
        BuiltInAppItem(
            id = "google_bridge",
            title = "Google Bridge",
            subtitle = "Workspace & Domain Sync",
            icon = Icons.Filled.Hub,
            route = "google_bridge",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "engineering_lab",
            title = "Build Forge",
            subtitle = "AI Agents, SWE & Hardware",
            icon = Icons.Filled.Build,
            route = "engineering_lab",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "eng_lab_grid",
            title = "Engineering Lab",
            subtitle = "Tool Grid & Trigger Dispatch",
            icon = Icons.Filled.DeveloperBoard,
            route = "engineering_lab_grid",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "community_transparency",
            title = "Transparency",
            subtitle = "\$ANIKA, VAULT IP & BaseScan",
            icon = Icons.Filled.VerifiedUser,
            route = "community_transparency",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "muse_v6",
            title = "Meta Muse v6",
            subtitle = "Architecture Gen & Command 2.0",
            icon = Icons.Filled.AutoAwesome,
            route = "muse_v6_command_center",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "muse_social",
            title = "Muse Social v6.2",
            subtitle = "Multi-Platform Publishing & Growth",
            icon = Icons.Filled.Share,
            route = "muse_social_command_center",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "muse_autonomous",
            title = "Meta Muse v6.3",
            subtitle = "Autonomous Intelligence & R&D",
            icon = Icons.Filled.Psychology,
            route = "muse_autonomous_v63",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "ip_valuation",
            title = "IP Valuation 7.0",
            subtitle = "Appraisal & Owner Control",
            icon = Icons.Filled.QueryStats,
            route = "ip_valuation_nexus_70",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "ip_comparison",
            title = "Owner vs Comps",
            subtitle = "IP Market Comparison Matrix",
            icon = Icons.AutoMirrored.Filled.CompareArrows,
            route = "ip_valuation_comparison",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "music_asset_registry",
            title = "Music Asset Registry",
            subtitle = "Southern West Coast Heavy",
            icon = Icons.Filled.LibraryMusic,
            route = "music_asset_registry",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "nft_agent_suite",
            title = "AI NFT Agent Suite",
            subtitle = "Studio, GitHub App & Base Mint",
            icon = Icons.Filled.AutoAwesome,
            route = "nft_agent_suite",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "coinbase_control_center",
            title = "Coinbase Control",
            subtitle = "Account, Wallet & AgentKit",
            icon = Icons.Filled.AccountBalanceWallet,
            route = "coinbase_control_center",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "master_ip_catalog",
            title = "Master IP Catalog",
            subtitle = "7 Divisions & Dual Drive Ingestion",
            icon = Icons.Filled.Inventory,
            route = "master_ip_catalog",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "self_publisher_portal",
            title = "Self-Publisher Portal",
            subtitle = "Nexus Engine & 5-Pillar Charter",
            icon = Icons.Filled.Publish,
            route = "self_publisher_portal",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "nexus_toolbox",
            title = "Nexus Toolbox",
            subtitle = "12 Workspaces • CDP Factory & Gas",
            icon = Icons.Filled.Build,
            route = "nexus_toolbox",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "ai_dev_center",
            title = "AI Dev & Base Center",
            subtitle = "31 Tools • 11-Gate Lab & IP Broadcast",
            icon = Icons.Filled.DeveloperBoard,
            route = "ai_dev_base_center",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "muse_business_v4",
            title = "Muse Enterprise v4",
            subtitle = "343 Business Tools • Legal, GL & Ops",
            icon = Icons.Filled.BusinessCenter,
            route = "muse_business_v4",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "universal_asset_mobility",
            title = "Universal Asset Center",
            subtitle = "Section 52 • 18 Tools & Cross-App Transfer",
            icon = Icons.Filled.SwapHoriz,
            route = "universal_asset_mobility",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "token_analytics",
            title = "Base IP Token Analytics",
            subtitle = "Recharts Live Charts, Depth & Velocity",
            icon = Icons.Filled.QueryStats,
            route = "base_ip_token_analytics",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "settlement_log",
            title = "Mainnet Settlement Log",
            subtitle = "Tx Hashes, Gas Fees & Verified Receipts",
            icon = Icons.AutoMirrored.Filled.ReceiptLong,
            route = "live_mainnet_settlement_log",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "universal_ad_ops",
            title = "Universal Ad Ops Center",
            subtitle = "Campaigns, Gemini Creative & Meta API",
            icon = Icons.Filled.Analytics,
            route = "universal_advertising_ops",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "base_tokenization_contracts",
            title = "Base Tokenization & Contracts",
            subtitle = "ERC-721/1155 Deeds, 11-Gate Lab & Ops",
            icon = Icons.Filled.Token,
            route = "base_tokenization_contracts",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "fin_os",
            title = "ANIKA FinOS Operating System",
            subtitle = "Treasury, Commerce, Payments & Ledger",
            icon = Icons.Filled.AccountBalance,
            route = "anika_fin_os",
            isHot = true,
        ),
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_launcher_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "ANIKA INC • BUILT-IN ANDROID ECOSYSTEM",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )
                    Text(
                        text = "Leonard Garcia Phone Suite (Base 8453)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Identity: leonardg.base.eth • Node: ANIKA-GAR-SEA-01",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        items(builtInApps, key = { it.id }) { app ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, if (app.isHot) brand.cyan.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLaunchApp(app.route) }
                    .testTag("launcher_app_${app.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = app.icon,
                            contentDescription = null,
                            tint = if (app.isHot) brand.cyan else brand.emerald,
                            modifier = Modifier.size(28.dp),
                        )
                        if (app.id == "agent_trading" && is247AgentActive) {
                            Badge(containerColor = brand.emeraldContainer) {
                                Text("24/7 LIVE", color = brand.emerald, style = MaterialTheme.typography.labelSmall)
                            }
                        } else if (app.isHot) {
                            Badge(containerColor = brand.cyanContainer) {
                                Text("HOT", color = brand.cyan, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Text(
                        text = app.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = app.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
