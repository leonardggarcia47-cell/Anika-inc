package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    totalTradesExecuted: Int = 0,
    lastMarketSignalText: String? = null,
    onStartTokenTrading: (() -> Unit)? = null,
    onLaunchApp: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current

    val corePlatforms = listOf(
        BuiltInAppItem(
            id = "civic_oversight_platform",
            title = "Anika Oversight Platform",
            subtitle = "Unified Hub: Constitution, Fed, Banks, Child Protection & APIs",
            icon = Icons.Filled.Shield,
            route = "civic_oversight_platform",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "constitutional_official_rules",
            title = "Officials Rules & Editor",
            subtitle = "Constitutional Rulebook, Live Redline Editor & Conduct Audit",
            icon = Icons.Filled.Gavel,
            route = "constitutional_official_rules",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "ucc_corporate_registry",
            title = "UCC & Corporate Search",
            subtitle = "State UCC Filings, Corporate Charters & Article 9 Verification",
            icon = Icons.Filled.Search,
            route = "ucc_corporate_registry",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "contract_writer_toolsuite",
            title = "Contract Writers Suite",
            subtitle = "10 Tools That Write: Smart Contract Sales, Splits, Sanctions & Ledger",
            icon = Icons.Filled.Description,
            route = "contract_writer_toolsuite",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "agent_trading",
            title = "24/7 Token Trading Desk",
            subtitle = "Policy-Bounded Base 8453 Swaps, Coinbase Quotes & Wallet Sign",
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            route = "agent_trading",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "anika_fin_os",
            title = "ANIKA FinOS Operating System",
            subtitle = "Banking, Treasury, Commerce, Payments & Ledger",
            icon = Icons.Filled.AccountBalance,
            route = "anika_fin_os",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "base_tokenization_contracts",
            title = "Base Tokenization & Contract Studio",
            subtitle = "ERC-721/1155 Deeds, 11-Gate Lab & Base 8453 Ops",
            icon = Icons.Filled.Token,
            route = "base_tokenization_contracts",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "universal_ad_ops",
            title = "Universal Ad Ops & Muse + Gemini",
            subtitle = "Campaigns, Creative Studio, Meta API & Insights",
            icon = Icons.Filled.Analytics,
            route = "universal_advertising_ops",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "universal_asset_mobility",
            title = "Universal Asset Ledger & Vault",
            subtitle = "IP Collateral, UCC Liens, Valuation & Transfers",
            icon = Icons.Filled.Hub,
            route = "universal_asset_mobility",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "token_analytics",
            title = "Base IP Token Analytics",
            subtitle = "Depth, Liquidity & Velocity Metrics",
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
            id = "commerce_trading_cards",
            title = "ANIKA Store, Trading Cards & Toys",
            subtitle = "Shopify, Amazon, Walmart, eBay & TCG Studio",
            icon = Icons.Filled.Games,
            route = "anika_commerce_trading_cards",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "google_startup_sponsorship",
            title = "Google Startup Funding & Sponsorship",
            subtitle = "Cloud Grants, Gemini AI Credits & Pitch Packets",
            icon = Icons.Filled.Verified,
            route = "google_startup_sponsorship",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "consumer_integrity_audit",
            title = "Consumer Integrity & VC Audit",
            subtitle = "FTC § 5 Conduct, SHA-256 Evidence & Violation Clock",
            icon = Icons.Filled.Gavel,
            route = "consumer_integrity_audit",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "official_website_hub",
            title = "Official Website & Connection Hub",
            subtitle = "Static HTML5 Site, 30+ Verified Links & Live Gov APIs",
            icon = Icons.Filled.Language,
            route = "official_website_hub",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "bank_compliance_audit",
            title = "Bank Audit & Penalty Suite",
            subtitle = "FDIC/CFPB Audits, CMP Calculator & Referral Packets",
            icon = Icons.Filled.AccountBalance,
            route = "bank_compliance_audit",
            isHot = true,
        ),
        BuiltInAppItem(
            id = "child_protection_compliance",
            title = "Child Protection & Federal Awards",
            subtitle = "USAspending Audit, FAR 52.222-50, FLSA CMPs & Reporting",
            icon = Icons.Filled.Shield,
            route = "child_protection_compliance",
            isHot = true,
        ),
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(1),
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_launcher_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Header
        item(span = { GridItemSpan(1) }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = brand.cyan,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "ANIKA INC PLATFORM",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                ),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "BASE 8453 ACTIVE",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Unified Financial Technology & Transaction Operating System",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Validator: ${LeonardGarciaRegistry.VALIDATOR_ADDRESS.take(6)}…${LeonardGarciaRegistry.VALIDATOR_ADDRESS.takeLast(6)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                            ),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = brand.cyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Secured",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }
        }

        // Quick Token Trading Launcher Card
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

        // Section Title
        item(span = { GridItemSpan(1) }) {
            Text(
                text = "Core Production Platforms",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        // Core Platforms List
        items(corePlatforms, key = { it.id }) { item ->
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
                        .padding(16.dp),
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
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                )
                                if (item.isHot) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                                        Text("LIVE", fontSize = 9.sp, fontWeight = FontWeight.Bold)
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
