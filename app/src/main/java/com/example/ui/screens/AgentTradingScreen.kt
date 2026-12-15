package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.AgentTradingServiceState
import com.example.wallet.AgentVolumeTier
import com.example.wallet.AutomatedRebalancePlan
import com.example.wallet.ExpertTraderStrategyMode
import com.example.wallet.TradingLoopSpeed
import java.util.Locale

@Composable
fun AgentTradingScreen(
    serviceState: AgentTradingServiceState,
    linkedWalletAddress: String?,
    onConnectWalletAndStart247: () -> Unit,
    onTestConnection: () -> Unit = {},
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    onRunScanNow: () -> Unit,
    onToggleAutoDispatch: (Boolean) -> Unit,
    onSelectVolumeTier: (AgentVolumeTier) -> Unit,
    onSelectStrategyMode: (ExpertTraderStrategyMode) -> Unit,
    onSetPayoutAddress: (String) -> Unit,
    onUseCoinbaseProfilePayout: () -> Unit,
    onOpenCoinbaseProfile: () -> Unit,
    onConnectOrSyncCoinbasePayout: () -> Unit,
    onExecuteViaCoinbaseWallet: (AutomatedRebalancePlan) -> Unit,
    onSelectLoopSpeed: (TradingLoopSpeed) -> Unit = {},
    onTradeTokenForUsdNow: (String, Double) -> Unit = { _, _ -> },
    onPlaceAllTokensOnMarket: () -> Unit = {},
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val trend = serviceState.lastMarketTrend
    val activePlan = serviceState.pendingOnchainPlan ?: serviceState.lastRebalancePlan
    var payoutInput by rememberSaveable { mutableStateOf(serviceState.payoutAddress) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        onConnectWalletAndStart247()
    }
    val launch247WithNotificationCheck: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onConnectWalletAndStart247()
        }
    }

    LaunchedEffect(serviceState.payoutAddress) {
        if (payoutInput != serviceState.payoutAddress) {
            payoutInput = serviceState.payoutAddress
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("agent_trading_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. 24/7 Wallet-Connected Trading Bridge & Desk Control Header
        item {
            val is247Live = serviceState.isRunning || serviceState.is247ScheduleArmed
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (is247Live) brand.emerald.copy(alpha = 0.8f) else brand.cyan.copy(alpha = 0.6f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "24/7 WALLET-CONNECTED AGENT • BASE 8453",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (is247Live) brand.emerald else brand.cyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Autonomous 24/7 Trading Bridge",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Badge(
                            containerColor = if (is247Live) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = if (is247Live) "24/7 ARMED" else "STANDBY",
                                color = if (is247Live) brand.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (serviceState.isWalletSessionConnected) brand.emeraldContainer else brand.cyanContainer,
                        ) {
                            Text(
                                text = if (serviceState.isWalletSessionConnected) {
                                    "CB SDK LIVE • ${serviceState.connectedWalletAddress.take(6)}…${serviceState.connectedWalletAddress.takeLast(4)}"
                                } else {
                                    "WALLET BOUND • ${serviceState.connectedWalletAddress.take(6)}…${serviceState.connectedWalletAddress.takeLast(4)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (serviceState.isWalletSessionConnected) brand.emerald else brand.cyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(13.dp), tint = brand.cyan)
                                Text(
                                    text = if (serviceState.is247ScheduleArmed) {
                                        "WorkManager 24/7 • ${serviceState.backgroundCyclesCount} bg runs"
                                    } else {
                                        "Background Schedule Off"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (!serviceState.payoutWalletEthBalance.isNullOrBlank() || !serviceState.walletUsdcBalance.isNullOrBlank()) {
                        Text(
                            text = "Live Wallet Balance (Base 8453): ${serviceState.payoutWalletEthBalance ?: "-- ETH"} • ${serviceState.walletUsdcBalance ?: "-- USDC"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = brand.emerald,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Text(
                        text = "Strategy: ${serviceState.currentStrategy}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (serviceState.baseBlockNumber > 0L) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "Base Block #%d • Gas %.4f Gwei%s",
                                serviceState.baseBlockNumber,
                                serviceState.baseGasGwei,
                                serviceState.lastBackgroundSyncUtc?.let { " • Last 24/7 Bg: $it" } ?: "",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = brand.cyan,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Dispatch Signals to Connected Wallet",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (serviceState.autoDispatchToWallet) {
                                    "Sends high-confidence trades (≥85%) directly to Coinbase Wallet (5m cooldown)"
                                } else {
                                    "Stages 24/7 signals & notifies you for manual approval"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = serviceState.autoDispatchToWallet,
                            onCheckedChange = onToggleAutoDispatch,
                            modifier = Modifier.testTag("agent_auto_dispatch_switch"),
                        )
                    }

                    Button(
                        onClick = launch247WithNotificationCheck,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brand.cyan,
                            contentColor = brand.onCyan,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("connect_wallet_start_247_btn"),
                    ) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (!serviceState.isWalletSessionConnected) {
                                "Connect Wallet & Arm 24/7 Trading"
                            } else if (!is247Live) {
                                "Resume 24/7 Wallet Trading"
                            } else {
                                "Sync Wallet & Boost 24/7 Desk"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!serviceState.isRunning) {
                            Button(
                                onClick = onStartService,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = brand.emerald,
                                    contentColor = brand.onEmerald,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("start_agent_trading_btn"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start 24/7 Loop", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = onStopService,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("stop_agent_trading_btn"),
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pause 24/7 Bot", fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = onRunScanNow,
                            enabled = !serviceState.isScanningNow,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("scan_expert_now_btn"),
                        ) {
                            if (serviceState.isScanningNow) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan Now")
                        }
                    }

                    OutlinedButton(
                        onClick = onTestConnection,
                        enabled = !serviceState.isTestingConnection,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("test_wallet_agent_connection_btn"),
                    ) {
                        if (serviceState.isTestingConnection) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp), tint = brand.cyan)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (serviceState.isTestingConnection) {
                                "Testing Wallet & Agent Pipeline…"
                            } else {
                                "Test Wallet & Agent Connection"
                            },
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // 1B. Super-Fast Token -> USD (USDC) Instant Trading & Loop Speed Panel
        item {
            var selectedSellToken by rememberSaveable { mutableStateOf("ETH") }
            var selectedUsdAmount by rememberSaveable { mutableStateOf(100.0) }
            val sellTokens = listOf("ETH", "WETH", "cbETH", "cbBTC", "\$ANIKA", "USDbC", "ELAMBO")
            val usdAmounts = listOf(25.0, 100.0, 250.0, 1000.0)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.25.dp, brand.emerald.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("turbo_usd_trading_card"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SUPER-FAST TOKEN → USD (USDC)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = brand.emerald,
                            )
                            Text(
                                text = "Zero API keys required • Public Coinbase & Base 8453 quotes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Badge(containerColor = brand.emeraldContainer) {
                            Text(
                                text = serviceState.loopSpeed.label.uppercase(Locale.US),
                                color = brand.emerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TradingLoopSpeed.entries.forEach { speed ->
                            FilterChip(
                                selected = serviceState.loopSpeed == speed,
                                onClick = { onSelectLoopSpeed(speed) },
                                label = { Text(speed.label, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("loop_speed_${speed.name}"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        sellTokens.forEach { token ->
                            FilterChip(
                                selected = selectedSellToken == token,
                                onClick = { selectedSellToken = token },
                                label = { Text(token, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("usd_sell_token_${token.replace("$", "")}"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        usdAmounts.forEach { usd ->
                            FilterChip(
                                selected = selectedUsdAmount == usd,
                                onClick = { selectedUsdAmount = usd },
                                label = { Text("$${usd.toInt()} USD") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("usd_sell_amt_${usd.toInt()}"),
                            )
                        }
                    }

                    Button(
                        onClick = { onTradeTokenForUsdNow(selectedSellToken, selectedUsdAmount) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brand.emerald,
                            contentColor = brand.onEmerald,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("instant_trade_for_usd_btn"),
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Trade $selectedSellToken → $${selectedUsdAmount.toInt()} USD (USDC) Now",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // 1C. Expanded Trade Wallet • Place All Base Mainnet Tokens on Market
        item {
            val allTokens = com.example.wallet.LeonardGarciaRegistry.integratedTokens
            val placements = serviceState.marketPlacements
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.25.dp,
                    if (placements.isNotEmpty()) brand.cyan.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expanded_trade_wallet_market_card"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "EXPANDED TRADE WALLET • ALL ${allTokens.size} TOKENS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = brand.cyan,
                            )
                            Text(
                                text = "ETH, \$ANIKA, USDC, WETH, cbBTC, cbETH, USDbC & ELAMBO on Base 8453 market",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Badge(
                            containerColor = if (placements.isNotEmpty()) brand.emeraldContainer else brand.cyanContainer,
                        ) {
                            Text(
                                text = if (placements.isNotEmpty()) {
                                    "${placements.size}/${allTokens.size} ON MARKET"
                                } else {
                                    "${allTokens.size} TOKENS"
                                },
                                color = if (placements.isNotEmpty()) brand.emerald else brand.cyan,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        allTokens.forEach { spec ->
                            val placed = placements.any { it.symbol.equals(spec.symbol, ignoreCase = true) }
                            FilterChip(
                                selected = placed,
                                onClick = { onTradeTokenForUsdNow(spec.symbol, 100.0) },
                                label = { Text(spec.symbol, fontWeight = FontWeight.Bold) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("wallet_market_token_chip_${spec.symbol}"),
                            )
                        }
                    }

                    Button(
                        onClick = onPlaceAllTokensOnMarket,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brand.cyan,
                            contentColor = brand.onCyan,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("place_all_tokens_market_btn"),
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (placements.isEmpty()) {
                                "Place All ${allTokens.size} Tokens on Market"
                            } else {
                                "Refresh All ${allTokens.size} Market Listings"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    if (placements.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        placements.forEach { placement ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                                    .testTag("market_placement_row_${placement.symbol}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${placement.quotePair} • ${placement.amountDisplay}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "Spot $%,.2f • Order $%,.2f • %s",
                                            placement.spotUsd,
                                            placement.orderUsd,
                                            if (placement.status == "ONCHAIN_SIGNED") "ON-CHAIN SIGNED" else "ON MARKET (STAGED)",
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (placement.status == "ONCHAIN_SIGNED") brand.emerald else brand.cyan,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onExecuteViaCoinbaseWallet(placement.plan) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("sign_market_placement_${placement.symbol}"),
                                ) {
                                    Text("Sign Swap", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        serviceState.connectionReport?.let { report ->
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (report.allHealthy) brand.emerald.copy(alpha = 0.7f) else MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connection_diagnostics_card"),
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
                                text = "CONNECTION DIAGNOSTICS • ${report.checkedAtUtc}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (report.allHealthy) brand.emerald else MaterialTheme.colorScheme.error,
                            )
                            Badge(
                                containerColor = if (report.allHealthy) brand.emeraldContainer else MaterialTheme.colorScheme.errorContainer,
                            ) {
                                Text(
                                    text = if (report.allHealthy) "4/4 HEALTHY" else "ACTION NEEDED",
                                    color = if (report.allHealthy) brand.emerald else MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        report.checks.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = if (item.passed) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                    contentDescription = if (item.passed) "Passed" else "Failed",
                                    tint = if (item.passed) brand.emerald else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.stepName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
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

        // 2. Coinbase Wallet Payout Address Routing Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("agent_payout_wallet_card"),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = "COINBASE WALLET PAYOUT ADDRESS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = brand.emerald,
                            )
                        }
                        Badge(
                            containerColor = if (serviceState.isCoinbaseWalletPayoutLinked) brand.emeraldContainer else brand.amberContainer,
                        ) {
                            Text(
                                text = if (!linkedWalletAddress.isNullOrBlank()) {
                                    "CB SDK LINKED"
                                } else if (serviceState.isCoinbaseWalletPayoutLinked) {
                                    "CB PROFILE ACTIVE"
                                } else {
                                    "CUSTOM PAYOUT"
                                },
                                color = if (serviceState.isCoinbaseWalletPayoutLinked) brand.emerald else brand.amber,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Text(
                        text = "Active Payout: ${serviceState.payoutAddress}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Profile: ${serviceState.payoutProfileLabel} • inviteCode=NRQ4W509",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )

                    serviceState.payoutWalletEthBalance?.let { bal ->
                        Text(
                            text = "Base Mainnet Balance at Payout: $bal",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = brand.cyan,
                        )
                    }

                    OutlinedTextField(
                        value = payoutInput,
                        onValueChange = { payoutInput = it },
                        label = { Text("Coinbase Wallet 0x Address or Profile URL") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agent_payout_address_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onSetPayoutAddress(payoutInput) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("save_payout_address_btn"),
                        ) {
                            Text("Save Payout")
                        }
                        Button(
                            onClick = onConnectOrSyncCoinbasePayout,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("sync_coinbase_payout_btn"),
                        ) {
                            Text(
                                text = if (linkedWalletAddress.isNullOrBlank()) "Connect CB SDK" else "Use SDK Wallet",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onUseCoinbaseProfilePayout,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("use_cb_profile_payout_btn"),
                        ) {
                            Text("Bind 0x2E85…dF16")
                        }
                        OutlinedButton(
                            onClick = onOpenCoinbaseProfile,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("open_cb_profile_payout_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open CB Profile")
                        }
                    }
                }
            }
        }

        // 3. Trade Volume Tier & Expert Strategy Selector
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "TRADE VOLUME TIER & CAPITAL SCALING",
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
                        AgentVolumeTier.entries.forEach { tier ->
                            val selected = serviceState.volumeTier == tier
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectVolumeTier(tier) },
                                label = {
                                    Text(
                                        text = tier.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = brand.emeraldContainer,
                                    selectedLabelColor = brand.emerald,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("volume_tier_${tier.name}"),
                            )
                        }
                    }

                    Text(
                        text = "EXPERT STRATEGY ENGINE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = brand.violet,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExpertTraderStrategyMode.entries.forEach { mode ->
                            val selected = serviceState.strategyMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectStrategyMode(mode) },
                                label = {
                                    Text(
                                        text = mode.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = brand.violetContainer,
                                    selectedLabelColor = brand.violet,
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                    }
                    Text(
                        text = serviceState.strategyMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 4. High-Volume Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Executions (Staged/Live)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${serviceState.totalTradesExecuted} (${serviceState.onchainSettledCount} live)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.cyan,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Total Trade Volume", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = String.format(Locale.US, "$%,.2f", serviceState.totalVolumeUsd),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.emerald,
                        )
                    }
                }
            }
        }

        // 5. Primary Signal & One-Tap Coinbase Wallet Execution Card
        if (trend != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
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
                                text = "EXPERT QUANT SIGNAL • ${trend.pair}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.violet,
                            )
                            Badge(containerColor = brand.cyanContainer) {
                                Text(
                                    text = trend.trendSignal,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        Text(
                            text = String.format(
                                Locale.US,
                                "Spot: $%,.2f (%+.2f%%) • Size: $%,.2f • Confidence %d%%",
                                trend.spotUsd,
                                trend.change24hPercent,
                                trend.suggestedAmountUsd,
                                (trend.confidenceScore * 100).toInt(),
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Text(
                            text = String.format(
                                Locale.US,
                                "RSI(14): %.1f • Stoch %%K: %.0f%% • Volatility: %.2f%% • R/R: %.2f:1",
                                trend.rsiEstimate,
                                trend.stochasticRangePct,
                                trend.volatilityPct,
                                trend.riskRewardRatio,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Text(
                            text = String.format(
                                Locale.US,
                                "Stop-Loss: $%,.2f • Take-Profit: $%,.2f • Action: %s",
                                trend.stopLossUsd,
                                trend.takeProfitUsd,
                                trend.recommendedAction,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.amber,
                            fontWeight = FontWeight.SemiBold,
                        )

                        if (activePlan != null) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Button(
                                onClick = { onExecuteViaCoinbaseWallet(activePlan) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = brand.emerald,
                                    contentColor = brand.onEmerald,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("execute_expert_cb_wallet_btn"),
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "Execute $%,.0f Trade -> Coinbase Payout",
                                        activePlan.expectedValueUsd,
                                    ),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (serviceState.multiPairSignals.size > 1) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "MULTI-PAIR LIVE SCANNER (${serviceState.multiPairSignals.size} MARKETS)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = brand.cyan,
                        )
                        serviceState.multiPairSignals.forEach { sig ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${sig.pair} ($${String.format(Locale.US, "%,.2f", sig.spotUsd)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${sig.recommendedAction} • R/R ${String.format(Locale.US, "%.2f", sig.riskRewardRatio)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = brand.emerald,
                                )
                            }
                        }
                    }
                }
            }
        }

        serviceState.errorMessage?.let { err ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        item {
            Text(
                text = "EXPERT EXECUTION & COINBASE PAYOUT LOGS (${serviceState.logs.size})",
                style = MaterialTheme.typography.labelMedium,
                color = brand.emerald,
                fontWeight = FontWeight.Bold,
            )
        }

        if (serviceState.logs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Expert Trading Engine ready (${serviceState.volumeTier.label}). Tap 'Start Expert Bot' or 'Scan Now' to scan Coinbase & Base L2 liquidity and stage high-volume trades to your Coinbase Wallet payout address.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        } else {
            items(serviceState.logs, key = { it.id }) { log ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (log.isSuccess) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = log.headline,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (log.isSuccess) brand.emerald else MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = log.timestampUtc,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = log.details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        log.txHashVerified?.let { hash ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Base Mainnet Tx: $hash",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = brand.cyan,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
