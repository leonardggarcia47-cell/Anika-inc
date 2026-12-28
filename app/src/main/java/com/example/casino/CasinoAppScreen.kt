package com.example.casino

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Token
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.tokenization.TokenizationStudioScreen
import com.example.tokenization.TokenizationStudioViewModel
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.web3.IpTokenStandard
import com.example.web3.Web3IpCollateralScreen
import com.example.web3.Web3IpCollateralViewModel
import java.text.NumberFormat
import java.util.Locale

private val PrimaryCasinoTabs = listOf(
    CasinoTab.LOBBY,
    CasinoTab.SLOTS,
    CasinoTab.BLACKJACK,
    CasinoTab.ROULETTE,
    CasinoTab.DICE,
)

private fun tabIcons(tab: CasinoTab): Pair<ImageVector, ImageVector> = when (tab) {
    CasinoTab.LOBBY -> Icons.Filled.SportsEsports to Icons.Outlined.SportsEsports
    CasinoTab.SLOTS -> Icons.Filled.Star to Icons.Outlined.StarOutline
    CasinoTab.BLACKJACK -> Icons.Filled.Style to Icons.Outlined.Style
    CasinoTab.ROULETTE -> Icons.Filled.Token to Icons.Outlined.Token
    CasinoTab.DICE -> Icons.Filled.Casino to Icons.Outlined.Casino
    CasinoTab.CASHIER -> Icons.Filled.LocalAtm to Icons.Filled.LocalAtm
}

@Composable
fun CasinoAppScreen(
    viewModel: CasinoViewModel,
    web3ViewModel: Web3IpCollateralViewModel? = null,
    tokenizationViewModel: TokenizationStudioViewModel? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val brand = LocalAnikaBrandColors.current
    val fmtChips = NumberFormat.getNumberInstance(Locale.US).format(state.chipBalance)
    var showWeb3Collateral by remember { mutableStateOf(false) }
    var showTokenizationStudio by remember { mutableStateOf(false) }

    if (showTokenizationStudio && tokenizationViewModel != null) {
        TokenizationStudioScreen(
            viewModel = tokenizationViewModel,
            onBack = { showTokenizationStudio = false },
            onSendToCollateralWallet = if (web3ViewModel != null) {
                { title, category, contract, standard, tokenId, symbol, valuationUsd, notes ->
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
                    showTokenizationStudio = false
                    showWeb3Collateral = true
                }
            } else {
                null
            },
        )
        return
    }

    if (showWeb3Collateral && web3ViewModel != null) {
        Web3IpCollateralScreen(
            viewModel = web3ViewModel,
            onBack = { showWeb3Collateral = false },
            baseExportPayload = viewModel.buildExportPayload(state),
        )
        return
    }

    BackHandler(enabled = state.activeTab != CasinoTab.LOBBY) {
        viewModel.selectTab(CasinoTab.LOBBY)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("casino_app_screen"),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = brand.amberContainer,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Casino,
                                        contentDescription = stringResource(R.string.cd_casino_crest),
                                        tint = brand.amber,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.brand_short_name),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = brand.amber,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.casino_virtual_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (state.activeTab == CasinoTab.CASHIER) {
                                brand.amberContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            border = BorderStroke(1.dp, brand.amber),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { viewModel.selectTab(CasinoTab.CASHIER) }
                                .testTag("casino_cashier_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Token,
                                    contentDescription = stringResource(R.string.cd_chip_balance),
                                    tint = brand.amber,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "$fmtChips Chips",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        PrimaryCasinoTabs.forEach { tab ->
                            val selected = state.activeTab == tab
                            val (filled, outlined) = tabIcons(tab)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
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
                                    selectedIconColor = brand.amber,
                                    selectedTextColor = brand.amber,
                                    indicatorColor = brand.amberContainer,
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
                        (PrimaryCasinoTabs + CasinoTab.CASHIER).forEach { tab ->
                            val selected = state.activeTab == tab
                            val (filled, outlined) = tabIcons(tab)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) filled else outlined,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = brand.amber,
                                    selectedTextColor = brand.amber,
                                    indicatorColor = brand.amberContainer,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = brand.amber,
                            ),
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("casino_status_banner"),
                            textAlign = TextAlign.Center,
                        )
                    }

                    if (state.activeTab != CasinoTab.LOBBY && state.activeTab != CasinoTab.CASHIER) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Bet:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                listOf(5L, 10L, 25L, 50L, 100L, 500L).forEach { chip ->
                                    FilterChip(
                                        selected = state.currentBet == chip,
                                        onClick = { viewModel.setBet(chip) },
                                        label = {
                                            Text(
                                                text = "$chip",
                                                fontWeight = FontWeight.Bold,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = brand.amberContainer,
                                            selectedLabelColor = brand.amber,
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("bet_chip_$chip"),
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 640.dp),
                    ) {
                        when (state.activeTab) {
                            CasinoTab.LOBBY -> CasinoLobbyScreen(
                                viewModel = viewModel,
                                state = state,
                                onOpenWeb3Collateral = if (web3ViewModel != null) {
                                    { showWeb3Collateral = true }
                                } else {
                                    null
                                },
                                onOpenTokenization = if (tokenizationViewModel != null) {
                                    { showTokenizationStudio = true }
                                } else {
                                    null
                                },
                            )
                            CasinoTab.SLOTS -> CasinoSlotsScreen(viewModel, state)
                            CasinoTab.BLACKJACK -> CasinoBlackjackScreen(viewModel, state)
                            CasinoTab.ROULETTE -> CasinoRouletteScreen(viewModel, state)
                            CasinoTab.DICE -> CasinoDiceScreen(viewModel, state)
                            CasinoTab.CASHIER -> CasinoCashierScreen(viewModel, state)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CasinoLobbyScreen(
    viewModel: CasinoViewModel,
    state: CasinoState,
    onOpenWeb3Collateral: (() -> Unit)? = null,
    onOpenTokenization: (() -> Unit)? = null,
) {
    val brand = LocalAnikaBrandColors.current
    val games = listOf(
        Triple(CasinoTab.SLOTS, "Lucky 7s Slots", "3-reel jackpot machine paying up to 50x"),
        Triple(CasinoTab.BLACKJACK, "Blackjack 21", "52-card shoe with Hit, Stand & Double Down"),
        Triple(CasinoTab.ROULETTE, "European Roulette", "Red/Black, Even/Odd, Ranges & Straight 0–36 (36x)"),
        Triple(CasinoTab.DICE, "Lucky Dice", "High/Low, Lucky 7 (5x) & Doubles (5x)"),
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("casino_lobby_screen"),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = BorderStroke(1.5.dp, brand.amber.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_casino_hero_1797345414529),
                            contentDescription = stringResource(R.string.cd_casino_hero),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(brand.heroScrimTop, brand.heroScrimBottom),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Badge(containerColor = brand.amberContainer) {
                                Text(
                                    text = "PLAY-ONLY VIRTUAL CHIPS",
                                    color = brand.amber,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                text = "CASINO ROYALE LOUNGE",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = brand.amber,
                                ),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Spin slots, beat the Blackjack dealer, pick your Roulette number, or roll Lucky Dice using free virtual chips.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { viewModel.selectTab(CasinoTab.SLOTS) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = brand.amber,
                                    contentColor = brand.onAmber,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("lobby_play_slots_btn"),
                            ) {
                                Text("Play Slots", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { viewModel.selectTab(CasinoTab.CASHIER) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("lobby_open_cashier_btn"),
                            ) {
                                Icon(Icons.Filled.LocalAtm, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cashier (${state.gamesPlayed})", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        OutlinedButton(
                            onClick = { viewModel.selectTab(CasinoTab.CASHIER) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("lobby_export_summary_btn"),
                        ) {
                            Text("Export Royalty & Profit Summary", fontWeight = FontWeight.SemiBold)
                        }
                        if (onOpenWeb3Collateral != null) {
                            Button(
                                onClick = onOpenWeb3Collateral,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = brand.cyan,
                                    contentColor = brand.onCyan,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("lobby_open_web3_ip_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Web3 IP Collateral Wallet", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (onOpenTokenization != null) {
                            Button(
                                onClick = onOpenTokenization,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = brand.violet,
                                    contentColor = brand.onViolet,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("lobby_open_tokenization_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Token,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Anika Tokenization Studio", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Casino Floor",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                ),
            )
        }

        items(games, key = { it.first.name }) { (tab, title, desc) ->
            val (icon, _) = tabIcons(tab)
            Card(
                onClick = { viewModel.selectTab(tab) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("lobby_card_${tab.name}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.amberContainer,
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = brand.amber)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = { viewModel.selectTab(tab) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Play", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
