package com.example.platform

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Token
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.casino.CasinoAppScreen
import com.example.casino.CasinoViewModel
import com.example.export.RoyaltyProfitExportCard
import com.example.ledger.AiStudioIpLedgerScreen
import com.example.ledger.AiStudioIpLedgerViewModel
import com.example.tokenization.TokenizationStudioScreen
import com.example.tokenization.TokenizationStudioViewModel
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.web3.IpTokenStandard
import com.example.web3.Web3IpCollateralScreen
import com.example.web3.Web3IpCollateralViewModel
import java.text.NumberFormat
import java.util.Locale

private fun platformTabIcons(tab: PlatformTab): Pair<ImageVector, ImageVector> = when (tab) {
    PlatformTab.HOME -> Icons.Filled.Home to Icons.Outlined.Home
    PlatformTab.COLLATERAL -> Icons.Filled.AccountBalanceWallet to Icons.Outlined.AccountBalanceWallet
    PlatformTab.TOKENIZE -> Icons.Filled.Token to Icons.Outlined.Token
    PlatformTab.EXPORT -> Icons.Filled.Description to Icons.Outlined.Description
    PlatformTab.TEST -> Icons.Filled.NetworkCheck to Icons.Outlined.NetworkCheck
}

@Composable
fun AnikaPlatformHubScreen(
    hubViewModel: AnikaPlatformHubViewModel,
    web3ViewModel: Web3IpCollateralViewModel,
    tokenizationViewModel: TokenizationStudioViewModel,
    casinoViewModel: CasinoViewModel? = null,
    ipLedgerViewModel: AiStudioIpLedgerViewModel? = null,
    embedded: Boolean = false,
) {
    val hubState by hubViewModel.state.collectAsStateWithLifecycle()
    val web3State by web3ViewModel.state.collectAsStateWithLifecycle()
    val tokenState by tokenizationViewModel.state.collectAsStateWithLifecycle()
    val casinoState = casinoViewModel?.state?.collectAsStateWithLifecycle()?.value
    val ledgerState = ipLedgerViewModel?.state?.collectAsStateWithLifecycle()?.value
    val brand = LocalAnikaBrandColors.current

    if (hubState.showIpLedger && ipLedgerViewModel != null) {
        val basePayloadForLedger = remember(casinoState) {
            if (casinoViewModel != null && casinoState != null) {
                casinoViewModel.buildExportPayload(casinoState)
            } else {
                null
            }
        }
        val web3CombinedForLedger = remember(web3State, basePayloadForLedger) {
            web3ViewModel.buildCombinedExportPayload(basePayloadForLedger)
        }
        AiStudioIpLedgerScreen(
            viewModel = ipLedgerViewModel,
            tokenDrafts = tokenState.tokenizedAssets,
            collateralRecords = web3State.records,
            baseExportPayload = web3CombinedForLedger,
            onBack = { hubViewModel.closeIpLedger() },
        )
        return
    }

    if (hubState.showCasinoLounge && casinoViewModel != null) {
        BackHandler { hubViewModel.closeCasinoLounge() }
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { if (embedded) it else it.statusBarsPadding() }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Optional Virtual-Chip Lounge",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = brand.amber,
                    )
                    TextButton(
                        onClick = { hubViewModel.closeCasinoLounge() },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("close_casino_lounge_btn"),
                    ) {
                        Text("Back to Anika Inc", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                CasinoAppScreen(
                    viewModel = casinoViewModel,
                    web3ViewModel = web3ViewModel,
                    tokenizationViewModel = tokenizationViewModel,
                )
            }
        }
        return
    }

    BackHandler(enabled = hubState.activeTab != PlatformTab.HOME) {
        hubViewModel.selectTab(PlatformTab.HOME)
    }

    val baseExportPayload = remember(casinoState) {
        if (casinoViewModel != null && casinoState != null) {
            casinoViewModel.buildExportPayload(casinoState)
        } else {
            null
        }
    }
    val combinedExportPayload = remember(web3State, baseExportPayload, ledgerState) {
        val web3Combined = web3ViewModel.buildCombinedExportPayload(baseExportPayload)
        if (ipLedgerViewModel != null && ledgerState != null) {
            ipLedgerViewModel.buildExportPayload(web3Combined)
        } else {
            web3Combined
        }
    }

    if (hubState.showResetDialog) {
        PlatformResetDialog(
            hasCasinoStore = casinoViewModel != null,
            onDismiss = { hubViewModel.dismissResetDialog() },
            onConfirm = { options ->
                hubViewModel.resetPlatformData(
                    options = options,
                    onAfterReset = {
                        web3ViewModel.reloadFromStore()
                        tokenizationViewModel.reloadFromStore()
                        if (options.resetCasinoSession) {
                            casinoViewModel?.reloadFromStore()
                        }
                    },
                )
            },
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("anika_platform_hub_screen"),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = if (embedded) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        windowInsets = if (embedded) WindowInsets(0, 0, 0, 0) else WindowInsets.navigationBars,
                    ) {
                        PlatformTab.entries.forEach { tab ->
                            val selected = hubState.activeTab == tab
                            val (filled, outlined) = platformTabIcons(tab)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { hubViewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) filled else outlined,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = brand.cyan,
                                    selectedTextColor = brand.cyan,
                                    indicatorColor = brand.cyanContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        PlatformTab.entries.forEach { tab ->
                            val selected = hubState.activeTab == tab
                            val (filled, outlined) = platformTabIcons(tab)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { hubViewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) filled else outlined,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = brand.cyan,
                                    selectedTextColor = brand.cyan,
                                    indicatorColor = brand.cyanContainer,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (hubState.activeTab) {
                        PlatformTab.HOME -> PlatformHomeTab(
                            hubState = hubState,
                            collateralCount = web3State.records.size,
                            borrowingBaseUsd = web3State.totalBorrowingBaseUsd,
                            proposalCount = tokenState.rightsProposals.size,
                            draftCount = tokenState.tokenizedAssets.size,
                            royaltyLogCount = combinedExportPayload.royaltyLogs.size,
                            ledgerAssetCount = ledgerState?.snapshot?.entries?.size,
                            ledgerValuationUsd = ledgerState?.snapshot?.totalValuationUsd ?: 0.0,
                            ledgerRoyaltiesUsd = ledgerState?.snapshot?.totalIncomingRoyaltiesAccruedUsd ?: 0.0,
                            onSelectTab = { hubViewModel.selectTab(it) },
                            onOpenLedger = if (ipLedgerViewModel != null) {
                                { hubViewModel.openIpLedger() }
                            } else {
                                null
                            },
                            onRunAllTests = {
                                hubViewModel.selectTab(PlatformTab.TEST)
                                hubViewModel.runAllConnectionChecks()
                            },
                            onOpenReset = { hubViewModel.openResetDialog() },
                        )

                        PlatformTab.COLLATERAL -> Column(modifier = Modifier.fillMaxSize()) {
                            ModulePermissionGuardBanner(
                                permission = hubState.modulePermissions.forModule(PlatformModuleId.COLLATERAL),
                                onEnableReadWrite = {
                                    hubViewModel.toggleModuleWrite(PlatformModuleId.COLLATERAL, true)
                                },
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                Web3IpCollateralScreen(
                                    viewModel = web3ViewModel,
                                    onBack = { hubViewModel.selectTab(PlatformTab.HOME) },
                                    baseExportPayload = baseExportPayload,
                                )
                            }
                        }

                        PlatformTab.TOKENIZE -> Column(modifier = Modifier.fillMaxSize()) {
                            ModulePermissionGuardBanner(
                                permission = hubState.modulePermissions.forModule(PlatformModuleId.TOKENIZE),
                                onEnableReadWrite = {
                                    hubViewModel.toggleModuleWrite(PlatformModuleId.TOKENIZE, true)
                                },
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                TokenizationStudioScreen(
                                    viewModel = tokenizationViewModel,
                                    onBack = { hubViewModel.selectTab(PlatformTab.HOME) },
                                    onSendToCollateralWallet = { title, category, contract, standard, tokenId, symbol, valuationUsd, notes ->
                                        web3ViewModel.addIpCollateralAndVerify(
                                            title = title,
                                            category = category,
                                            contractAddress = contract,
                                            tokenStandard = standard,
                                            tokenId = tokenId,
                                            symbol = symbol,
                                            decimals = if (standard == IpTokenStandard.ERC20) 18 else 0,
                                            valuationUsd = valuationUsd,
                                            notes = notes,
                                        )
                                        hubViewModel.selectTab(PlatformTab.COLLATERAL)
                                    },
                                )
                            }
                        }

                        PlatformTab.EXPORT -> Column(modifier = Modifier.fillMaxSize()) {
                            ModulePermissionGuardBanner(
                                permission = hubState.modulePermissions.forModule(PlatformModuleId.EXPORT),
                                onEnableReadWrite = {
                                    hubViewModel.toggleModuleWrite(PlatformModuleId.EXPORT, true)
                                },
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                PlatformExportTab(
                                    payload = combinedExportPayload,
                                    onStatusMessage = { hubViewModel.setStatusMessage(it) },
                                    onGoCollateral = { hubViewModel.selectTab(PlatformTab.COLLATERAL) },
                                )
                            }
                        }

                        PlatformTab.TEST -> PlatformDiagnosticsTab(
                            hubState = hubState,
                            hasCasinoLounge = casinoViewModel != null,
                            onRunChecks = { hubViewModel.runAllConnectionChecks() },
                            onToggleAutoActivate = { hubViewModel.setAutoActivateOnLaunch(it) },
                            onToggleRead = { id, enabled -> hubViewModel.toggleModuleRead(id, enabled) },
                            onToggleWrite = { id, enabled -> hubViewModel.toggleModuleWrite(id, enabled) },
                            onActivateAll = { hubViewModel.activateAllReadWrite() },
                            onStatusMessage = { hubViewModel.setStatusMessage(it) },
                            onOpenReset = { hubViewModel.openResetDialog() },
                            onOpenCasino = { hubViewModel.openCasinoLounge() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformHomeTab(
    hubState: PlatformHubUiState,
    collateralCount: Int,
    borrowingBaseUsd: Double,
    proposalCount: Int,
    draftCount: Int,
    royaltyLogCount: Int,
    ledgerAssetCount: Int? = null,
    ledgerValuationUsd: Double = 0.0,
    ledgerRoyaltiesUsd: Double = 0.0,
    onSelectTab: (PlatformTab) -> Unit,
    onOpenLedger: (() -> Unit)? = null,
    onRunAllTests: () -> Unit,
    onOpenReset: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val usd = NumberFormat.getCurrencyInstance(Locale.US)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("platform_home_list"),
        ) {
            item(key = "hero_header") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        brand.cyanContainer.copy(alpha = 0.45f),
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        brand.violetContainer.copy(alpha = 0.35f),
                                    ),
                                ),
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = brand.cyanContainer,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = "Anika Incorporated Crest",
                                            tint = brand.cyan,
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "ANIKA INC",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                    )
                                    Text(
                                        text = "Leonard Garcia • leonardg.base.eth • Base 8453",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.cyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Badge(
                                containerColor = if (hubState.hasRunChecks && hubState.failCount == 0) {
                                    brand.emeraldContainer
                                } else {
                                    brand.amberContainer
                                },
                            ) {
                                Text(
                                    text = if (hubState.hasRunChecks) {
                                        "${hubState.okCount}/${hubState.checks.size} OK"
                                    } else {
                                        "UNTESTED"
                                    },
                                    color = if (hubState.hasRunChecks && hubState.failCount == 0) {
                                        brand.emerald
                                    } else {
                                        brand.amber
                                    },
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        Text(
                            text = hubState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Badge(
                                containerColor = if (hubState.modulePermissions.allReadWriteActive) {
                                    brand.emeraldContainer
                                } else {
                                    brand.amberContainer
                                },
                                modifier = Modifier.testTag("home_rw_badge"),
                            ) {
                                Text(
                                    text = "${hubState.modulePermissions.fullAccessCount}/${hubState.modulePermissions.totalCount} R/W ON",
                                    color = if (hubState.modulePermissions.allReadWriteActive) {
                                        brand.emerald
                                    } else {
                                        brand.amber
                                    },
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            if (hubState.modulePermissions.autoActivateOnLaunch) {
                                Badge(containerColor = brand.cyanContainer) {
                                    Text(
                                        text = "AUTO-ACTIVATE",
                                        color = brand.cyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onRunAllTests,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = brand.cyan,
                                    contentColor = brand.onCyan,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("home_run_all_tests_btn"),
                            ) {
                                Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Connections", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenReset,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_reset_platform_btn"),
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item(key = "summary_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SummaryStatCard(
                            label = "IP Collateral",
                            value = "$collateralCount assets",
                            subtitle = "50% base: ${usd.format(borrowingBaseUsd)}",
                            accent = brand.cyan,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectTab(PlatformTab.COLLATERAL) }
                                .testTag("home_stat_collateral"),
                        )
                        SummaryStatCard(
                            label = "Tokenization",
                            value = "$draftCount drafts",
                            subtitle = "$proposalCount Clanker V5 staged",
                            accent = brand.violet,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectTab(PlatformTab.TOKENIZE) }
                                .testTag("home_stat_tokenize"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SummaryStatCard(
                            label = "Creator Royalties",
                            value = "$0.00 paid out",
                            subtitle = "$royaltyLogCount logged split entries",
                            accent = brand.emerald,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectTab(PlatformTab.EXPORT) }
                                .testTag("home_stat_export"),
                        )
                        SummaryStatCard(
                            label = "Connections",
                            value = if (hubState.hasRunChecks) "${hubState.okCount} OK / ${hubState.failCount} Fail" else "Ready to check",
                            subtitle = if (hubState.warnCount > 0) "${hubState.warnCount} warnings" else "Base, BSC, Wallet, Cloud",
                            accent = brand.amber,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectTab(PlatformTab.TEST) }
                                .testTag("home_stat_test"),
                        )
                    }
                }
            }

            item(key = "section_title") {
                Text(
                    text = "Core Workspace (All Consolidated)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            if (onOpenLedger != null) {
                item(key = "nav_card_ip_ledger") {
                    QuickLaunchCard(
                        title = "AI Studio IP Ledger (${ledgerAssetCount ?: 0} Assets)",
                        description = "Track every IP created in AI Studio, Relief-from-Royalty valuations (${usd.format(ledgerValuationUsd)}), incoming royalties (${usd.format(ledgerRoyaltiesUsd)}), payout amounts, and SHA-256 audit chain.",
                        icon = Icons.Filled.MenuBook,
                        accent = brand.emerald,
                        container = brand.emeraldContainer,
                        testTag = "home_launch_ledger",
                        onClick = onOpenLedger,
                    )
                }
            }

            item(key = "nav_card_collateral") {
                QuickLaunchCard(
                    title = "Web3 IP Collateral Wallet",
                    description = "Connect Coinbase Wallet, verify Base (8453) bytecode & balances, choose USDC/ANIKA/ETH gas rails, and run the 8-step automation pipeline.",
                    icon = Icons.Filled.AccountBalanceWallet,
                    accent = brand.cyan,
                    container = brand.cyanContainer,
                    testTag = "home_launch_collateral",
                    onClick = { onSelectTab(PlatformTab.COLLATERAL) },
                )
            }

            item(key = "nav_card_tokenize") {
                QuickLaunchCard(
                    title = "Anika Tokenization Studio",
                    description = "Inspect live Base & BSC tokens, audit all 10 Anika contracts, stage Clanker V5 creator rights transfers, and mint IP metadata manifests.",
                    icon = Icons.Filled.Token,
                    accent = brand.violet,
                    container = brand.violetContainer,
                    testTag = "home_launch_tokenize",
                    onClick = { onSelectTab(PlatformTab.TOKENIZE) },
                )
            }

            item(key = "nav_card_export") {
                QuickLaunchCard(
                    title = "Royalty & Profit Export Center",
                    description = "Preview, copy, share, or download CSV/TXT/JSON summaries of incoming creator royalties (0% paid by creator) and IP collateral logs.",
                    icon = Icons.Filled.Description,
                    accent = brand.emerald,
                    container = brand.emeraldContainer,
                    testTag = "home_launch_export",
                    onClick = { onSelectTab(PlatformTab.EXPORT) },
                )
            }

            item(key = "nav_card_test") {
                QuickLaunchCard(
                    title = "Connections, Diagnostics & Reset",
                    description = "Test Base/BSC RPCs, Coinbase Wallet SDK, Firebase project config, WorkManager sync, storage round-trip, and reset local pages cleanly.",
                    icon = Icons.Filled.NetworkCheck,
                    accent = brand.amber,
                    container = brand.amberContainer,
                    testTag = "home_launch_test",
                    onClick = { onSelectTab(PlatformTab.TEST) },
                )
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.heightIn(min = 84.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickLaunchCard(
    title: String,
    description: String,
    icon: ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    container: androidx.compose.ui.graphics.Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = container,
                modifier = Modifier.size(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Open $title",
                tint = accent,
            )
        }
    }
}

@Composable
private fun PlatformExportTab(
    payload: com.example.export.RoyaltyProfitExportPayload,
    onStatusMessage: (String) -> Unit,
    onGoCollateral: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("platform_export_list"),
        ) {
            item(key = "export_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Royalty & Profit Export Center",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Transparent downloadable summary combining incoming creator royalties ($0.00 paid out by creator) and IP collateral logs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item(key = "export_card") {
                RoyaltyProfitExportCard(
                    payload = payload,
                    filePrefix = "anika_consolidated_summary",
                    testTagPrefix = "platform_export",
                    onStatusMessage = onStatusMessage,
                )
            }
            item(key = "go_collateral_btn") {
                OutlinedButton(
                    onClick = onGoCollateral,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Manage IP Collateral & Gas Rails")
                }
            }
        }
    }
}

@Composable
private fun PlatformDiagnosticsTab(
    hubState: PlatformHubUiState,
    hasCasinoLounge: Boolean,
    onRunChecks: () -> Unit,
    onToggleAutoActivate: (Boolean) -> Unit,
    onToggleRead: (PlatformModuleId, Boolean) -> Unit,
    onToggleWrite: (PlatformModuleId, Boolean) -> Unit,
    onActivateAll: () -> Unit,
    onStatusMessage: (String) -> Unit,
    onOpenReset: () -> Unit,
    onOpenCasino: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("platform_diagnostics_list"),
        ) {
            item(key = "diag_header") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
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
                                    text = "Connections & Diagnostics",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = hubState.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (hubState.isRunningChecks) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = brand.cyan,
                                    strokeWidth = 2.5.dp,
                                )
                            }
                        }

                        if (hubState.hasRunChecks) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Badge(containerColor = brand.emeraldContainer) {
                                    Text("${hubState.okCount} Connected", color = brand.emerald, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                                Badge(containerColor = brand.amberContainer) {
                                    Text("${hubState.warnCount} Warnings", color = brand.amber, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                                Badge(containerColor = MaterialTheme.colorScheme.errorContainer) {
                                    Text("${hubState.failCount} Failed", color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                        }

                        if (hubState.isRunningChecks) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = brand.cyan)
                        }

                        Button(
                            onClick = onRunChecks,
                            enabled = !hubState.isRunningChecks,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = brand.cyan,
                                contentColor = brand.onCyan,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("diag_run_all_btn"),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (hubState.isRunningChecks) "Running Live Checks..." else "Run All Connection Tests",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            items(hubState.checks, key = { it.id }) { check ->
                val (statusColor, statusContainer, icon) = when (check.status) {
                    ConnectionStatus.OK -> Triple(brand.emerald, brand.emeraldContainer, Icons.Filled.CheckCircle)
                    ConnectionStatus.WARN -> Triple(brand.amber, brand.amberContainer, Icons.Filled.WarningAmber)
                    ConnectionStatus.FAIL -> Triple(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer, Icons.Filled.ErrorOutline)
                    ConnectionStatus.CHECKING -> Triple(brand.cyan, brand.cyanContainer, Icons.Filled.NetworkCheck)
                    ConnectionStatus.IDLE -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceContainerHighest, Icons.Filled.NetworkCheck)
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diag_check_${check.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(icon, contentDescription = check.status.label, tint = statusColor, modifier = Modifier.size(20.dp))
                                Text(
                                    text = check.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Badge(containerColor = statusContainer) {
                                Text(
                                    text = check.latencyMs?.let { "${check.status.label} • ${it}ms" } ?: check.status.label,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "${check.category} • ${check.endpointOrTarget}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = check.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            item(key = "module_permissions") {
                ModulePermissionsCard(
                    snapshot = hubState.modulePermissions,
                    onToggleAutoActivate = onToggleAutoActivate,
                    onToggleRead = onToggleRead,
                    onToggleWrite = onToggleWrite,
                    onActivateAll = onActivateAll,
                    onStatusMessage = onStatusMessage,
                )
            }

            item(key = "reset_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Reset All Pages & Local Data",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = "Clears locally staged IP collateral records, Clanker V5 proposals, tokenization drafts, and WorkManager sync schedules. Does not affect on-chain contracts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onOpenReset,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("diag_reset_btn"),
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reset Local Workspace", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (hasCasinoLounge) {
                item(key = "optional_casino") {
                    OutlinedButton(
                        onClick = onOpenCasino,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("diag_open_casino_btn"),
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Optional Casino Royale Lounge")
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformResetDialog(
    hasCasinoStore: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (PlatformResetOptions) -> Unit,
) {
    var resetCollateral by remember { mutableStateOf(true) }
    var resetTokenize by remember { mutableStateOf(true) }
    var resetAutomation by remember { mutableStateOf(true) }
    var resetCasino by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Local Workspace?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Select what to clear locally and return to Home. On-chain balances and contracts are untouched.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.height(6.dp))
                ResetCheckRow("IP Collateral Wallet records", resetCollateral) { resetCollateral = it }
                ResetCheckRow("Tokenization drafts & Clanker V5 proposals", resetTokenize) { resetTokenize = it }
                ResetCheckRow("Automation config & background schedule", resetAutomation) { resetAutomation = it }
                if (hasCasinoStore) {
                    ResetCheckRow("Virtual-chip lounge session & logs", resetCasino) { resetCasino = it }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        PlatformResetOptions(
                            resetCollateralRecords = resetCollateral,
                            resetTokenizationDrafts = resetTokenize,
                            resetAutomationConfig = resetAutomation,
                            resetCasinoSession = resetCasino,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("confirm_reset_platform_btn"),
            ) {
                Text("Reset Selected")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun ResetCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(text = label, style = MaterialTheme.typography.bodySmall)
    }
}
