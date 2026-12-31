package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAnikaBrandColors

data class BuiltInAppItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val isHot: Boolean = false,
)

private data class LauncherSection(
    val title: String,
    val items: List<BuiltInAppItem>,
)

@Composable
fun AppLauncherHubScreen(
    is247AgentActive: Boolean = false,
    totalTradesExecuted: Int = 0,
    lastMarketSignalText: String? = null,
    onStartTokenTrading: (() -> Unit)? = null,
    onLaunchApp: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current

    val sections = listOf(
        LauncherSection(
            title = "Law, Oversight & Governance",
            items = listOf(
                BuiltInAppItem(
                    id = "civic_oversight_platform",
                    title = "Anika Oversight Platform",
                    subtitle = "Constitution, Bank Audit, Child Protection & Official Website Hub",
                    icon = Icons.Filled.Shield,
                    route = "civic_oversight_platform",
                    isHot = true,
                ),
                BuiltInAppItem(
                    id = "lawyer_tools_connections",
                    title = "Lawyer Tools & Skills",
                    subtitle = "CourtListener, Automation Playbooks, FRCP 5.2, LEDES & 26 Skills",
                    icon = Icons.Filled.Gavel,
                    route = "lawyer_tools_connections",
                    isHot = true,
                ),
                BuiltInAppItem(
                    id = "gov_spend_regulation",
                    title = "Gov Spend Regulation",
                    subtitle = "USAspending, Treasury MTS, Anti-Deficiency & GAO/IG Packets",
                    icon = Icons.Filled.AccountBalance,
                    route = "gov_spend_regulation",
                    isHot = true,
                ),
                BuiltInAppItem(
                    id = "ucc_corporate_registry",
                    title = "UCC, DMV, Licensing & Police Audit",
                    subtitle = "SOS, UCC-9/VIN, Biz Licensing, Law Enforcement Audit & FOIA",
                    icon = Icons.Filled.Search,
                    route = "ucc_corporate_registry",
                ),
                BuiltInAppItem(
                    id = "contract_writer_toolsuite",
                    title = "Contract Writers Suite",
                    subtitle = "10 Smart-Contract Connected Writers & Ledger Receipts",
                    icon = Icons.Filled.Description,
                    route = "contract_writer_toolsuite",
                ),
            ),
        ),
        LauncherSection(
            title = "Finance, Trading & IP Vault",
            items = listOf(
                BuiltInAppItem(
                    id = "platform_hub",
                    title = "IP Collateral & Token Vault",
                    subtitle = "IP Collateral, Tokenization Studio, IP Ledger & Diagnostics",
                    icon = Icons.Filled.Token,
                    route = "platform_hub",
                    isHot = true,
                ),
                BuiltInAppItem(
                    id = "browser_wallet",
                    title = "Browser Wallet (Base 8453)",
                    subtitle = "Assets, Contract Deploy Skills & Etherscan Inspector",
                    icon = Icons.Filled.AccountBalanceWallet,
                    route = "browser_wallet",
                ),
                BuiltInAppItem(
                    id = "anika_fin_os",
                    title = "ANIKA FinOS",
                    subtitle = "Note Exchange, Payouts & Bank Notes, Official Tools & IP Banking",
                    icon = Icons.Filled.AccountBalance,
                    route = "anika_fin_os",
                ),
                BuiltInAppItem(
                    id = "online_checkout",
                    title = "Marketplace & Checkout",
                    subtitle = "Storefront Catalog, Cart & Onchain Order Settlement",
                    icon = Icons.Filled.ShoppingCart,
                    route = "online_checkout",
                ),
            ),
        ),
        LauncherSection(
            title = "AI, Media & Cloud",
            items = listOf(
                BuiltInAppItem(
                    id = "sound_lab",
                    title = "Sound & Audio Lab",
                    subtitle = "432/528Hz Harmonics, MP3-to-WAV DSP & Music Audit",
                    icon = Icons.Filled.GraphicEq,
                    route = "sound_lab",
                ),
                BuiltInAppItem(
                    id = "universal_ad_ops",
                    title = "Ad Ops & Muse Studio",
                    subtitle = "Campaigns, Social Queue, Growth Planner & Creative Studio",
                    icon = Icons.Filled.Analytics,
                    route = "universal_advertising_ops",
                ),
                BuiltInAppItem(
                    id = "sidebar_ai",
                    title = "AI Studio",
                    subtitle = "Gemini Prompt Workspace & Live Telemetry Analysis",
                    icon = Icons.Filled.SmartToy,
                    route = "sidebar_ai",
                ),
                BuiltInAppItem(
                    id = "google_bridge",
                    title = "Google, Gemini & Android Hub",
                    subtitle = "gemini-4-hydrogen, Cloud Run Deploy, MCP/A2A & Workspace",
                    icon = Icons.Filled.Hub,
                    route = "google_bridge",
                ),
            ),
        ),
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(1),
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_launcher_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(1) }) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = brand.cyan,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Anika Workspaces",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "13 consolidated workspaces · Zero redundant views",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Verified",
                        tint = brand.cyan,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        item(span = { GridItemSpan(1) }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hub_token_trading_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (is247AgentActive) brand.emeraldContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainer,
                ),
                border = BorderStroke(
                    width = 1.25.dp,
                    color = if (is247AgentActive) brand.emerald else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                tint = if (is247AgentActive) brand.emerald else MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Base 8453 Token Trading Agent",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = lastMarketSignalText ?: "Pairs: ETH, WETH, USDC, USDbC, cbETH, \$ANIKA",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 11.sp,
                                    ),
                                )
                            }
                        }
                        Badge(
                            containerColor = if (is247AgentActive) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = if (is247AgentActive) "ACTIVE • $totalTradesExecuted" else "STANDBY",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (is247AgentActive) brand.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onStartTokenTrading?.invoke() ?: onLaunchApp("agent_trading")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("hub_start_token_trading_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (is247AgentActive) brand.emerald else MaterialTheme.colorScheme.primary,
                        ),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (is247AgentActive) "Open Active Token Trading Desk" else "Start Trading Tokens",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        sections.forEach { section ->
            item(span = { GridItemSpan(1) }) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            items(section.items, key = { it.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLaunchApp(item.route) }
                        .testTag("app_item_${item.id}"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                    )
                                    if (item.isHot) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                                            Text("CORE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
