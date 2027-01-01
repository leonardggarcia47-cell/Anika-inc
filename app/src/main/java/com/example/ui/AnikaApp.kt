package com.example.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.model.AnikaSeedData
import com.example.nexus.AnikaCommerceTab
import com.example.nexus.AnikaCommerceUiState
import com.example.nexus.GoogleSponsorshipTab
import com.example.nexus.GoogleSponsorshipUiState
import com.example.data.repository.CloudSyncRepository
import com.example.data.repository.FirestoreCloudSyncRepository
import com.example.ui.components.AnikaSidebarDrawerSheet
import com.example.ui.components.AnikaTopMeshBar
import com.example.ui.components.ConfigureMeshKeysDialog
import com.example.ui.components.LinkDetailBottomSheet
import com.example.ui.components.LinkEditorDialog
import com.example.ui.components.QrCodeCardSheet
import com.example.ui.components.copyToClipboard
import com.example.ui.components.openExternalUrl
import com.example.ui.components.shareText
import com.example.ui.screens.AdminDiagnosticScreen
import com.example.ui.screens.AdvancedPredictiveAiScreen
import com.example.ui.screens.AgentTradingScreen
import com.example.ui.screens.AnikaToolsInfraScreen
import com.example.ui.screens.AppLauncherHubScreen
import com.example.ui.screens.AutomotiveRwaScreen
import com.example.ui.screens.BrowserWalletScreen
import com.example.ui.screens.GasOptimizerScreen
import com.example.ui.screens.MevScannerScreen
import com.example.ui.screens.OnlineCheckoutScreen
import com.example.ui.screens.CloudAuthUserInfo
import com.example.ui.screens.CommunityTransparencyScreen
import com.example.ui.screens.EngineeringLabScreen
import com.example.ui.screens.Gen5CloudPortalScreen
import com.example.ui.screens.GoogleBridgeScreen
import com.example.ui.screens.MuseSocialCommandCenterScreen
import com.example.ui.screens.MuseAutonomousCommandScreen
import com.example.ui.screens.UniversalConnectScreen
import com.example.ui.screens.MovieStudioScreen
import com.example.ui.screens.BlockchainCommandScreen
import com.example.ui.screens.SecurityIntelligenceScreen
import com.example.ui.screens.IpValuationScreen
import com.example.ui.screens.IpValuationComparisonScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.MuseV6CommandCenterScreen
import com.example.ui.screens.MusicAssetRegistryScreen
import com.example.ui.screens.NftAgentSuiteScreen
import com.example.ui.screens.CoinbaseControlCenterScreen
import com.example.ui.screens.MasterIpCatalogScreen
import com.example.ui.screens.NexusToolboxScreen
import com.example.ui.screens.AiDeveloperCenterScreen
import com.example.ui.screens.MuseBusinessOpsScreen
import com.example.ui.screens.UniversalAssetCenterScreen
import com.example.ui.screens.SelfPublisherPortalScreen
import com.example.ui.screens.SidebarAiScreen
import com.example.ui.screens.SoundLabScreen
import com.example.ui.screens.VideoProductionScreen
import com.example.ui.screens.BaseIpTokenAnalyticsScreen
import com.example.ui.screens.LiveMainnetSettlementLogScreen
import com.example.ui.screens.UniversalAdvertisingOpsScreen
import com.example.ui.screens.AnikaFinOsScreen
import com.example.ui.screens.BaseTokenizationAndContractManagementScreen
import com.example.ui.screens.AnikaCommerceAndTradingCardsScreen
import com.example.ui.screens.AnikaGoogleSponsorshipScreen
import com.example.ui.screens.ConsumerIntegrityAuditScreen
import com.example.ui.screens.ConstitutionalAuditLogScreen
import com.example.ui.screens.OfficialWebsiteHubScreen
import com.example.ui.screens.BankComplianceAuditScreen
import com.example.ui.screens.ChildProtectionComplianceScreen
import com.example.ui.screens.CivicOversightPlatformScreen
import com.example.ui.screens.ConstitutionalOfficialRulesScreen
import com.example.ui.screens.ContractWriterToolsuiteScreen
import com.example.ui.screens.GovSpendRegulationScreen
import com.example.ui.screens.LawyerToolsScreen
import com.example.ui.screens.UccCorporateRegistrySearchScreen
import com.example.ui.screens.WorldsAndIpScreen
import com.example.ui.screens.toCloudAuthUserInfo
import com.example.ui.theme.AnikaTheme
import com.example.wallet.GoogleAuthManager
import com.example.wallet.AgentTradingServiceState
import com.example.wallet.SmartContractDeploySkillEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

object AnikaRoutes {
    const val ROUTE_HUB = "hub"
    const val ROUTE_SOUND_LAB = "sound_lab"
    const val ROUTE_WORLDS_IP = "worlds_ip"
    const val ROUTE_GEN5_CLOUD = "gen5_cloud"
    const val ROUTE_BROWSER_WALLET = "browser_wallet"
    const val ROUTE_AGENT_TRADING = "agent_trading"
    const val ROUTE_GAS_OPTIMIZER = "gas_optimizer"
    const val ROUTE_MEV_SCANNER = "mev_scanner"
    const val ROUTE_PREDICTIVE_AI = "predictive_ai"
    const val ROUTE_ONLINE_CHECKOUT = "online_checkout"
    const val ROUTE_APP_LAUNCHER = "app_launcher"
    const val ROUTE_AUTOMOTIVE_RWA = "automotive_rwa"
    const val ROUTE_SIDEBAR_AI = "sidebar_ai"
    const val ROUTE_GOOGLE_BRIDGE = "google_bridge"
    const val ROUTE_ADMIN_DIAGNOSTICS = "admin_diagnostics"
    const val ROUTE_ENGINEERING_LAB = "engineering_lab"
    const val ROUTE_ENGINEERING_LAB_GRID = "engineering_lab_grid"
    const val ROUTE_COMMUNITY_TRANSPARENCY = "community_transparency"
    const val ROUTE_MUSE_V6_COMMAND_CENTER = "muse_v6_command_center"
    const val ROUTE_MUSE_SOCIAL = "muse_social_command_center"
    const val ROUTE_MUSE_AUTONOMOUS_V63 = "muse_autonomous_v63"
    const val ROUTE_UNIVERSAL_CONNECT = "universal_connect_v5"
    const val ROUTE_MOVIE_STUDIO = "movie_studio_production"
    const val ROUTE_BLOCKCHAIN_HUB = "blockchain_hub_nexus_60"
    const val ROUTE_SECURITY_INTELLIGENCE = "security_intelligence_nexus_63"
    const val ROUTE_IP_VALUATION = "ip_valuation_nexus_70"
    const val ROUTE_IP_VALUATION_COMPARISON = "ip_valuation_comparison"
    const val ROUTE_MUSIC_ASSET_REGISTRY = "music_asset_registry"
    const val ROUTE_NFT_AGENT_SUITE = "nft_agent_suite"
    const val ROUTE_COINBASE_CONTROL = "coinbase_control_center"
    const val ROUTE_MASTER_IP_CATALOG = "master_ip_catalog"
    const val ROUTE_SELF_PUBLISHER_PORTAL = "self_publisher_portal"
    const val ROUTE_NEXUS_TOOLBOX = "nexus_toolbox"
    const val ROUTE_AI_DEV_CENTER = "ai_dev_base_center"
    const val ROUTE_MUSE_BUSINESS_OPS = "muse_business_v4"
    const val ROUTE_UNIVERSAL_ASSET_CENTER = "universal_asset_mobility"
    const val ROUTE_MP3_TO_WAV = "mp3_to_wav_studio"
    const val ROUTE_VIDEO_PRODUCTION = "video_production_maker"
    const val ROUTE_TOKEN_ANALYTICS = "base_ip_token_analytics"
    const val ROUTE_SETTLEMENT_LOG = "live_mainnet_settlement_log"
    const val ROUTE_UNIVERSAL_AD_OPS = "universal_advertising_ops"
    const val ROUTE_FIN_OS = "anika_fin_os"
    const val ROUTE_BASE_TOKENIZATION_CONTRACTS = "base_tokenization_contracts"
    const val ROUTE_COMMERCE_TRADING_CARDS = "anika_commerce_trading_cards"
    const val ROUTE_GOOGLE_SPONSORSHIP = "google_startup_sponsorship"
    const val ROUTE_CONSUMER_INTEGRITY_AUDIT = "consumer_integrity_audit"
    const val ROUTE_CONSTITUTIONAL_AUDIT_LOG = "constitutional_audit_log"
    const val ROUTE_OFFICIAL_WEBSITE_HUB = "official_website_hub"
    const val ROUTE_BANK_COMPLIANCE_AUDIT = "bank_compliance_audit"
    const val ROUTE_CHILD_PROTECTION_COMPLIANCE = "child_protection_compliance"
    const val ROUTE_CIVIC_OVERSIGHT_PLATFORM = "civic_oversight_platform"
    const val ROUTE_CONSTITUTIONAL_OFFICIAL_RULES = "constitutional_official_rules"
    const val ROUTE_UCC_CORPORATE_REGISTRY = "ucc_corporate_registry"
    const val ROUTE_CONTRACT_WRITER_TOOLSUITE = "contract_writer_toolsuite"
    const val ROUTE_GOV_SPEND_REGULATION = "gov_spend_regulation"
    const val ROUTE_LAWYER_TOOLS = "lawyer_tools_connections"
    const val ROUTE_PLATFORM_HUB = "platform_hub"
}

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TopDestinations = listOf(
    NavDestinationItem(
        route = AnikaRoutes.ROUTE_HUB,
        labelRes = R.string.nav_hub,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_tab_hub",
    ),
    NavDestinationItem(
        route = AnikaRoutes.ROUTE_SOUND_LAB,
        labelRes = R.string.nav_sound,
        selectedIcon = Icons.Filled.GraphicEq,
        unselectedIcon = Icons.Outlined.GraphicEq,
        testTag = "nav_tab_sound",
    ),
    NavDestinationItem(
        route = AnikaRoutes.ROUTE_WORLDS_IP,
        labelRes = R.string.nav_worlds,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tab_worlds",
    ),
    NavDestinationItem(
        route = AnikaRoutes.ROUTE_GEN5_CLOUD,
        labelRes = R.string.nav_nexus_cloud,
        selectedIcon = Icons.Filled.CloudQueue,
        unselectedIcon = Icons.Outlined.CloudQueue,
        testTag = "nav_tab_gen5_cloud",
    ),
    NavDestinationItem(
        route = AnikaRoutes.ROUTE_BROWSER_WALLET,
        labelRes = R.string.nav_browser_wallet,
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "nav_tab_browser_wallet",
    ),
)

@Composable
fun AnikaApp(
    viewModel: AnikaViewModel,
    meshViewModel: MeshBrowserViewModel? = null,
    authUserOverride: CloudAuthUserInfo? = null,
    useAuthOverride: Boolean = false,
    cloudRepositoryFactory: (() -> CloudSyncRepository)? = null,
    platformHubContent: (@Composable () -> Unit)? = null,
) {
    val activeMeshViewModel = meshViewModel ?: androidx.lifecycle.viewmodel.compose.viewModel(
        factory = MeshBrowserViewModel.Factory(
            repository = viewModel.anikaRepository,
            walletClient = viewModel.walletClientOrNull,
        ),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val ledgerEntries by viewModel.ledgerEntries.collectAsStateWithLifecycle()
    val verifiedAssets by viewModel.verifiedAssets.collectAsStateWithLifecycle()
    val recipeDeeds by viewModel.recipeDeeds.collectAsStateWithLifecycle()
    val ownershipAttestations by viewModel.ownershipAttestations.collectAsStateWithLifecycle()
    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val selectedAuditRail by viewModel.selectedAuditRail.collectAsStateWithLifecycle()
    val selectedAuditCategory by viewModel.selectedAuditCategory.collectAsStateWithLifecycle()
    val selectedRecipeCategory by viewModel.selectedRecipeCategory.collectAsStateWithLifecycle()
    val baseScanOverview by viewModel.baseScanOverview.collectAsStateWithLifecycle()
    val baseScanSyncing by viewModel.baseScanSyncing.collectAsStateWithLifecycle()
    val baseScanSyncError by viewModel.baseScanSyncError.collectAsStateWithLifecycle()
    val selectedBaseTxFilter by viewModel.selectedBaseTxFilter.collectAsStateWithLifecycle()
    val ethPriceState by viewModel.ethPriceState.collectAsStateWithLifecycle()
    val ethPriceAlerts by viewModel.ethPriceAlerts.collectAsStateWithLifecycle()
    val agentWalletState by viewModel.agentWalletState.collectAsStateWithLifecycle()
    val agentTradeProposals by viewModel.agentTradeProposals.collectAsStateWithLifecycle()
    val coinbaseInfraState by viewModel.coinbaseInfraState.collectAsStateWithLifecycle()
    val skillGenState by viewModel.skillGenState.collectAsStateWithLifecycle()
    val txVerifierState by viewModel.txVerifierState.collectAsStateWithLifecycle()
    val publisherConfig by viewModel.publisherConfig.collectAsStateWithLifecycle()
    val publisherAttestationHex by viewModel.publisherAttestationHex.collectAsStateWithLifecycle()
    val isAttestingPublisher by viewModel.isAttestingPublisher.collectAsStateWithLifecycle()
    val rpcPingStatuses by viewModel.rpcPingStatuses.collectAsStateWithLifecycle()
    val isPingingRpcNodes by viewModel.isPingingRpcNodes.collectAsStateWithLifecycle()
    val geminiSmokeTestState by viewModel.geminiSmokeTestState.collectAsStateWithLifecycle()
    val baseIpHierarchy by viewModel.baseIpHierarchy.collectAsStateWithLifecycle()
    val ipCollateralState by viewModel.ipCollateralState.collectAsStateWithLifecycle()
    val dataRevenueState by viewModel.dataRevenueWalletState.collectAsStateWithLifecycle()
    val meshConfig by activeMeshViewModel.meshNodeConfig.collectAsStateWithLifecycle()
    val baseMeshTelemetry by activeMeshViewModel.baseMeshTelemetry.collectAsStateWithLifecycle()
    val showConfigureMeshDialog by activeMeshViewModel.showConfigureMeshDialog.collectAsStateWithLifecycle()
    val browserWalletState by activeMeshViewModel.browserWalletState.collectAsStateWithLifecycle()
    val automotiveRwaState by activeMeshViewModel.automotiveRwaState.collectAsStateWithLifecycle()
    val sidebarAiState by activeMeshViewModel.sidebarAiState.collectAsStateWithLifecycle()
    val contractSkillState by activeMeshViewModel.contractSkillState.collectAsStateWithLifecycle()
    val requestedContractsTabNonce by activeMeshViewModel.openContractsDeployNonce.collectAsStateWithLifecycle()
    val onchainDeployments by activeMeshViewModel.onchainDeployments.collectAsStateWithLifecycle()
    val agentTradingState by viewModel.agentTradingState.collectAsStateWithLifecycle(initialValue = AgentTradingServiceState())
    val gasEstimateState by viewModel.gasEstimateState.collectAsStateWithLifecycle()
    val predictiveAiState by viewModel.predictiveAiState.collectAsStateWithLifecycle()
    val isPredicting by viewModel.isPredicting.collectAsStateWithLifecycle()
    val predictiveError by viewModel.predictiveError.collectAsStateWithLifecycle()
    val checkoutCartState by viewModel.checkoutCartState.collectAsStateWithLifecycle()
    val isProcessingCheckout by viewModel.isProcessingCheckout.collectAsStateWithLifecycle()
    val checkoutError by viewModel.checkoutError.collectAsStateWithLifecycle()
    val checkoutReceiptState by viewModel.checkoutReceiptState.collectAsStateWithLifecycle()
    val googleBridgeState by viewModel.googleBridgeState.collectAsStateWithLifecycle()
    val googlePartnershipConfig by viewModel.googlePartnershipConfig.collectAsStateWithLifecycle()
    val googleSettlementState by viewModel.googleSettlementState.collectAsStateWithLifecycle()
    val googleTechBuilderState by viewModel.googleTechBuilderState.collectAsStateWithLifecycle()
    val visualWorldsState by viewModel.visualWorldsUiState.collectAsStateWithLifecycle()
    val toolsInfraState by viewModel.toolsInfraState.collectAsStateWithLifecycle()
    val communityTransparencyState by viewModel.communityTransparencyState.collectAsStateWithLifecycle()
    val museV6State by viewModel.museV6State.collectAsStateWithLifecycle()
    val baseWalletToolsState by viewModel.baseWalletToolsState.collectAsStateWithLifecycle()
    val videoProductionState by viewModel.videoProductionState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = uiState.isDarkThemeOverride ?: true // Default to Obsidian dark-first aesthetic unless user toggles light
    val context = LocalContext.current

    LaunchedEffect(context) {
        viewModel.initializeDataRevenueWidgetContext(context)
        viewModel.initialize247AgentContext(context)
        viewModel.initializeGoogleBridgeContext(context)
        activeMeshViewModel.initializeContext(context)
    }
    LaunchedEffect(walletState.linkedAddress) {
        activeMeshViewModel.syncWalletAddress(walletState.linkedAddress)
    }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val firebaseAuth = remember {
        if (useAuthOverride) null else runCatching { Firebase.auth }.getOrNull()
    }
    val authFlow = remember(firebaseAuth) {
        if (firebaseAuth != null) {
            GoogleAuthManager.authStateFlow(firebaseAuth)
        } else {
            flowOf(null)
        }
    }
    val liveFirebaseUser by authFlow.collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)
    val authenticatedUser = if (useAuthOverride) {
        authUserOverride
    } else {
        liveFirebaseUser?.toCloudAuthUserInfo()
    }

    LaunchedEffect(firebaseAuth) {
        if (firebaseAuth != null && firebaseAuth.currentUser == null) {
            GoogleAuthManager.attemptSilentSignIn(context, firebaseAuth)
        }
    }

    LaunchedEffect(Unit) {
        launch {
            viewModel.messages.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }
        launch {
            activeMeshViewModel.messages.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val navigateToRoute: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    AnikaTheme(darkTheme = useDarkTheme) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = currentDestination?.route != AnikaRoutes.ROUTE_BROWSER_WALLET,
            drawerContent = {
                AnikaSidebarDrawerSheet(
                    currentRoute = currentDestination?.route,
                    meshConfig = meshConfig,
                    linkedWalletAddress = walletState.linkedAddress,
                    onSelectRoute = { route ->
                        scope.launch { drawerState.close() }
                        navigateToRoute(route)
                    },
                    onConnectWallet = {
                        scope.launch { drawerState.close() }
                        viewModel.connectWalletAndStart247Trading(context)
                    },
                    onOpenCoinbaseProfile = {
                        scope.launch { drawerState.close() }
                        openExternalUrl(context, AnikaSeedData.COINBASE_WALLET_PROFILE_URL) { err ->
                            viewModel.notifyMessage(err)
                        }
                    },
                    onConfigureMeshAndKeys = {
                        scope.launch { drawerState.close() }
                        activeMeshViewModel.openConfigureMeshDialog()
                    },
                )
            },
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(
                                bottom = if (currentDestination?.route == AnikaRoutes.ROUTE_SIDEBAR_AI) 96.dp else 0.dp,
                            ),
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                TopDestinations.forEach { dest ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToRoute(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        modifier = Modifier.testTag(dest.testTag),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        AnikaTopMeshBar(
                            meshConfig = meshConfig,
                            telemetry = baseMeshTelemetry,
                            linkedWalletAddress = walletState.linkedAddress,
                            is247TradingActive = agentTradingState.isRunning || agentTradingState.is247ScheduleArmed,
                            onOpenMenu = { scope.launch { drawerState.open() } },
                            onConfigureMeshAndKeys = activeMeshViewModel::openConfigureMeshDialog,
                            onRefreshTelemetry = activeMeshViewModel::refreshMeshTelemetry,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f),
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ) {
                                    TopDestinations.forEach { dest ->
                                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateToRoute(dest.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes),
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(dest.labelRes),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                            modifier = Modifier.testTag(dest.testTag),
                                        )
                                    }
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = AnikaRoutes.ROUTE_HUB,
                                modifier = Modifier.weight(1f),
                            ) {
                        composable(AnikaRoutes.ROUTE_APP_LAUNCHER) {
                            val signalText = agentTradingState.lastMarketTrend?.let { trend ->
                                "${trend.pair} • ${trend.trendSignal} (${String.format(java.util.Locale.US, "$%,.2f", trend.spotUsd)})"
                            }
                            AppLauncherHubScreen(
                                is247AgentActive = agentTradingState.isRunning || agentTradingState.is247ScheduleArmed,
                                totalTradesExecuted = agentTradingState.totalTradesExecuted,
                                lastMarketSignalText = signalText,
                                onStartTokenTrading = {
                                    viewModel.startAgentTradingService(context)
                                    navigateToRoute(AnikaRoutes.ROUTE_AGENT_TRADING)
                                },
                                onLaunchApp = navigateToRoute,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_HUB) {
                            HubScreen(
                                uiState = uiState,
                                isDarkTheme = useDarkTheme,
                                dataRevenueState = dataRevenueState,
                                onRefreshDataTelemetry = { viewModel.refreshDeviceTrafficTelemetry(context) },
                                onRecordManualDisclosure = { recipient, mb, gross, cat, ref ->
                                    viewModel.recordManualDataDisclosure(recipient, mb, gross, cat, ref, context)
                                },
                                onImportJsonDisclosure = { rawJson ->
                                    viewModel.importJsonDataDisclosures(rawJson, context)
                                },
                                onSavePartnerFeedUrl = { url -> viewModel.savePartnerFeedUrl(url, context) },
                                onSyncPartnerFeed = { viewModel.syncPartnerDisclosureFeed(context) },
                                onDeleteDisclosure = { id -> viewModel.deleteDataDisclosure(id, context) },
                                onDismissDataRevenueError = viewModel::dismissDataRevenueError,
                                onToggleEditMode = viewModel::toggleEditMode,
                                onToggleTheme = { viewModel.toggleTheme(useDarkTheme) },
                                onOpenQrCard = { viewModel.openQrCard(AnikaSeedData.qrTargets.first()) },
                                onOpenInstagramQr = { viewModel.openQrCard(AnikaSeedData.qrTargets[1]) },
                                onCopyEns = {
                                    copyToClipboard(context, "Base Identity", uiState.profile.ensName)
                                    viewModel.notifyMessage("Copied ${uiState.profile.ensName}")
                                },
                                onShareProfile = {
                                    shareText(
                                        context = context,
                                        title = "${uiState.profile.fullBrand} (${uiState.profile.handle})",
                                        content = "${uiState.profile.fullBrand} — ${uiState.profile.creatorName} (${uiState.profile.handle})\n${uiState.profile.ensName}\n${uiState.profile.bio}",
                                    )
                                },
                                onSelectCategory = viewModel::selectCategory,
                                onInspectLink = viewModel::inspectLink,
                                onEditLink = viewModel::startEditingLink,
                                onAddLink = viewModel::startCreatingLink,
                                onToggleVisibility = viewModel::toggleLinkVisibility,
                                onMoveLink = viewModel::moveLink,
                                onDeleteLink = viewModel::deleteLink,
                                onResetDefaults = viewModel::resetToDefaultLinks,
                                onExploreWorlds = { navigateToRoute(AnikaRoutes.ROUTE_WORLDS_IP) },
                                onOpenRoute = navigateToRoute,
                                onUpdateCompanyProfile = viewModel::updateCompanyProfile,
                                onCopyText = { label, content ->
                                    copyToClipboard(context, label, content)
                                    viewModel.notifyMessage("Copied $label")
                                },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_SOUND_LAB) {
                            SoundLabScreen(
                                soundLab = uiState.soundLab,
                                onSelectFrequency = viewModel::selectFrequency,
                                onTogglePulse = viewModel::toggle92BpmPulse,
                                onTogglePlayback = viewModel::toggleTonePlayback,
                                onOpenUrl = { url ->
                                    openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                },
                                onCopySnippet = { label, content ->
                                    copyToClipboard(context, label, content)
                                    viewModel.notifyMessage("Copied $label to clipboard")
                                },
                                onUpdateSunoInputs = viewModel::updateSunoTrackInputs,
                                onExportWavStem = { slug ->
                                    viewModel.exportHarmonicWavStem(context = context, trackSlug = slug)
                                },
                                onRunSunoAudit = viewModel::runSunoTrackReleaseAudit,
                                onSelectSoundSection = viewModel::selectSoundLabSection,
                                onImportAudioSafUris = { uris ->
                                    viewModel.importAudioSafUris(context = context, uris = uris)
                                },
                                onImportHarmonicStemToConverter = { artifact ->
                                    viewModel.importHarmonicStemIntoConverter(context = context, artifact = artifact)
                                },
                                onRemoveImportedAudioFile = viewModel::removeImportedAudioFile,
                                onClearImportedAudioQueue = viewModel::clearImportedAudioQueue,
                                onSelectAudioOutputFormat = viewModel::updateAudioConverterFormat,
                                onSelectAudioSampleRate = viewModel::updateAudioConverterSampleRate,
                                onSelectAudioBitDepth = viewModel::updateAudioConverterBitDepth,
                                onSelectAudioChannels = viewModel::updateAudioConverterChannels,
                                onStartAudioConversion = {
                                    viewModel.startBatchAudioConversion(context = context)
                                },
                                onCancelAudioConversion = viewModel::cancelAudioConversion,
                                onPreviewConvertedWav = viewModel::previewConvertedWav,
                                onStopWavPreview = viewModel::stopConvertedWavPreview,
                                onExportConvertedWav = { record, destUri ->
                                    viewModel.exportConvertedWavToSafUri(
                                        context = context,
                                        record = record,
                                        destinationUri = destUri,
                                    )
                                },
                                onSendConvertedWavToSunoAudit = viewModel::sendConvertedWavToSunoAudit,
                                onComputeConvertedWavRoyaltySplit = viewModel::computeConvertedWavRoyaltySplit,
                                onAnalyzeConvertedWav = viewModel::analyzeConvertedWav,
                                onMasterConvertedWavDsp = { record, cfg ->
                                    viewModel.masterConvertedWavDsp(
                                        context = context,
                                        record = record,
                                        config = cfg,
                                    )
                                },
                                onSendWavToVideoMaker = { record ->
                                    viewModel.attachWavRecordToVideoMaker(record)
                                    navigateToRoute(AnikaRoutes.ROUTE_VIDEO_PRODUCTION)
                                },
                                onClearAudioConversionHistory = viewModel::clearAudioConversionHistory,
                                onOpenMusicAssetRegistry = { navigateToRoute(AnikaRoutes.ROUTE_MUSIC_ASSET_REGISTRY) },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_AGENT_TRADING) {
                            AgentTradingScreen(
                                serviceState = agentTradingState,
                                linkedWalletAddress = walletState.linkedAddress,
                                onConnectWalletAndStart247 = { viewModel.connectWalletAndStart247Trading(context) },
                                onTestConnection = { viewModel.testWalletAndAgentConnection(context) },
                                onStartService = { viewModel.startAgentTradingService(context) },
                                onStopService = { viewModel.stopAgentTradingService(context) },
                                onRunScanNow = viewModel::triggerExpertScanNow,
                                onToggleAutoDispatch = { enabled ->
                                    viewModel.toggleAutoDispatchToWallet(enabled, context)
                                },
                                onSelectVolumeTier = viewModel::setAgentVolumeTier,
                                onSelectStrategyMode = viewModel::setExpertStrategyMode,
                                onSetPayoutAddress = viewModel::setAgentPayoutAddress,
                                onUseCoinbaseProfilePayout = viewModel::useDesignatedCoinbaseProfilePayout,
                                onOpenCoinbaseProfile = {
                                    openExternalUrl(context, AnikaSeedData.COINBASE_WALLET_PROFILE_URL) { err ->
                                        viewModel.notifyMessage(err)
                                    }
                                },
                                onConnectOrSyncCoinbasePayout = viewModel::syncCoinbaseWalletAsPayout,
                                onExecuteViaCoinbaseWallet = { plan ->
                                    viewModel.executeExpertPlanViaCoinbaseWallet(plan) { url ->
                                        openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                    }
                                },
                                onSelectLoopSpeed = viewModel::setTradingLoopSpeed,
                                onTradeTokenForUsdNow = { tokenSymbol, usdAmount ->
                                    viewModel.tradeTokenForUsdNow(tokenSymbol, usdAmount) { url ->
                                        openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                    }
                                },
                                onPlaceAllTokensOnMarket = viewModel::placeAllTokensOnMarket,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_PREDICTIVE_AI) {
                            AdvancedPredictiveAiScreen(
                                prediction = predictiveAiState,
                                isPredicting = isPredicting,
                                errorMessage = predictiveError,
                                onRunPrediction = viewModel::runMarketPrediction,
                                onExecuteStrategy = { prompt ->
                                    viewModel.runTradeAgent(prompt)
                                    navigateToRoute(AnikaRoutes.ROUTE_WORLDS_IP)
                                },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_ONLINE_CHECKOUT) {
                            val marketplaceState by viewModel.marketplaceState.collectAsStateWithLifecycle()
                            OnlineCheckoutScreen(
                                cartItems = checkoutCartState,
                                lastReceipt = checkoutReceiptState,
                                isProcessing = isProcessingCheckout,
                                errorMessage = checkoutError,
                                linkedWalletAddress = walletState.linkedAddress,
                                ethPriceUsd = ethPriceState.currentPriceUsd ?: baseMeshTelemetry.ethUsdPrice.takeIf { it > 0.0 } ?: 2500.0,
                                onAddToCart = viewModel::addToCart,
                                onUpdateCartQuantity = viewModel::updateCartQuantity,
                                onClearCart = viewModel::clearCart,
                                onAddCustomPurchase = viewModel::addCustomPurchaseToCart,
                                onProcessCartCheckout = { method, recipient, addr ->
                                    viewModel.processCartCheckout(
                                        method = method,
                                        recipientName = recipient,
                                        shippingAddress = addr,
                                        onOpenExternalUrl = { url ->
                                            openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                        },
                                    )
                                },
                                onConnectWallet = viewModel::connectCoinbaseWallet,
                                onOpenCoinbaseProfile = {
                                    openExternalUrl(context, AnikaSeedData.COINBASE_WALLET_PROFILE_URL) { err ->
                                        viewModel.notifyMessage(err)
                                    }
                                },
                                onOpenExternalUrl = { url ->
                                    openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                },
                                onDismissError = viewModel::dismissCheckoutError,
                                marketplaceState = marketplaceState,
                                onSearchMarketplaceQuery = viewModel::updateMarketplaceSearchQuery,
                                onSelectMarketplaceCategory = viewModel::selectMarketplaceCategory,
                                onSelectMarketplaceSource = viewModel::selectMarketplaceSource,
                                onToggleMarketplaceAnikaOnly = viewModel::toggleMarketplaceAnikaOnly,
                                onResetMarketplaceFilters = viewModel::resetMarketplaceFilters,
                                onPostMarketplaceProduct = viewModel::postNewMarketplaceProduct,
                                onLinkProductToAnikaHub = viewModel::linkMarketplaceProductToAnikaHub,
                                onQueueProductForSocial = viewModel::queueMarketplaceProductInAnikaSocial,
                                onStageProductInIpLedger = viewModel::stageMarketplaceProductInAnikaIpLedger,
                                onSyncMarketplaceWithAnika = viewModel::syncMarketplaceWithAnikaInc,
                                onOpenAnikaHub = { navigateToRoute(AnikaRoutes.ROUTE_HUB) },
                                onOpenWorldsAndIp = { navigateToRoute(AnikaRoutes.ROUTE_WORLDS_IP) },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_GAS_OPTIMIZER) {
                            GasOptimizerScreen(
                                gasEstimate = gasEstimateState,
                                isRefreshing = false,
                                onRefreshGas = viewModel::refreshGasEstimate,
                                onSimulateTopup = viewModel::simulateGasTopup,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_MEV_SCANNER) {
                            MevScannerScreen(
                                onExecutePrivateTx = viewModel::executePrivateMevArbitrage,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_WORLDS_IP) {
                            WorldsAndIpScreen(
                                ledgerEntries = ledgerEntries,
                                verifiedAssets = verifiedAssets,
                                recipeDeeds = recipeDeeds,
                                ownershipAttestations = ownershipAttestations,
                                walletState = walletState,
                                baseScanOverview = baseScanOverview,
                                baseScanSyncing = baseScanSyncing,
                                baseScanSyncError = baseScanSyncError,
                                selectedBaseTxFilter = selectedBaseTxFilter,
                                ethPriceState = ethPriceState,
                                ethPriceAlerts = ethPriceAlerts,
                                agentWalletState = agentWalletState,
                                agentTradeProposals = agentTradeProposals,
                                selectedAuditRail = selectedAuditRail,
                                selectedAuditCategory = selectedAuditCategory,
                                selectedRecipeCategory = selectedRecipeCategory,
                                onRefreshBaseRpc = viewModel::refreshBaseMainnetRpc,
                                onSelectBaseTxFilter = viewModel::selectBaseTxFilter,
                                onFetchEthPrice = viewModel::fetchEthPrice,
                                onToggleAutoTrackPrice = viewModel::setAutoTrackEthPrice,
                                onUpdateCustomRpcUrl = viewModel::updateCustomRpcUrl,
                                onAddEthPriceAlert = viewModel::addEthPriceAlert,
                                onToggleEthPriceAlert = viewModel::toggleEthPriceAlert,
                                onDeleteEthPriceAlert = viewModel::deleteEthPriceAlert,
                                onDismissEthAlertBanner = viewModel::dismissEthAlertBanner,
                                onToggleAgentLiveMode = viewModel::setAgentLiveMode,
                                onRunTradeAgent = viewModel::runTradeAgent,
                                onApproveTradeProposal = viewModel::approveTradeProposal,
                                onRejectTradeProposal = viewModel::rejectTradeProposal,
                                onDeleteTradeProposal = viewModel::deleteTradeProposal,
                                onDismissAgentError = viewModel::dismissAgentError,
                                onSelectAgentVolumeTier = viewModel::setAgentVolumeTier,
                                onSyncCoinbaseWalletPayout = viewModel::syncCoinbaseWalletAsPayout,
                                onSelectAuditRail = viewModel::selectAuditRail,
                                onSelectAuditCategory = viewModel::selectAuditCategory,
                                onSelectRecipeCategory = viewModel::selectRecipeCategory,
                                onImportLedgerCsv = { uri -> viewModel.importLedgerCsv(context, uri) },
                                onToggleAssetVisibility = viewModel::toggleVerifiedAssetVisibility,
                                onSaveAssetRecord = viewModel::saveVerifiedAsset,
                                onConnectCoinbaseWallet = viewModel::connectCoinbaseWallet,
                                onDisconnectCoinbaseWallet = viewModel::disconnectCoinbaseWallet,
                                onSelectVerifiableAsset = viewModel::selectVerifiableAsset,
                                onSignOwnershipWithWallet = viewModel::signOwnershipWithCoinbaseWallet,
                                onOpenManualVerifyDialog = viewModel::openManualVerifyDialog,
                                onDismissManualVerifyDialog = viewModel::dismissManualVerifyDialog,
                                onVerifyManualSignature = viewModel::verifyManualSignature,
                                onDeleteAttestation = viewModel::deleteOwnershipAttestation,
                                onOpenBaseQr = {
                                    val baseTarget = AnikaSeedData.qrTargets.firstOrNull {
                                        it.payload == AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
                                    } ?: AnikaSeedData.qrTargets.first()
                                    viewModel.openQrCard(baseTarget)
                                },
                                onOpenUrl = { url ->
                                    openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                },
                                onCopyIdentifier = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                                baseIpHierarchy = baseIpHierarchy,
                                ipCollateralState = ipCollateralState,
                                onSelectCollateralAsset = viewModel::selectCollateralAsset,
                                onVerifyTokenCollateral = viewModel::verifyTokenCollateral,
                                onComputeIpValuation = viewModel::computeIpValuation,
                                onValidateLocalDrawdown = viewModel::validateLocalDrawdown,
                                onExecuteRemoteAuth = viewModel::executeRemoteBlockchainAuth,
                                onExecuteRemoteWithdraw = viewModel::executeRemoteWithdraw,
                                onClearCollateralError = viewModel::clearCollateralError,
                                onSignSelectedIpAsset = viewModel::signSelectedIpAssetWithCoinbaseWallet,
                                onOpenAdminDiagnostics = {
                                    navController.navigate(AnikaRoutes.ROUTE_ADMIN_DIAGNOSTICS)
                                },
                                visualWorldsState = visualWorldsState,
                                onSelectVisualWorldFilter = viewModel::selectVisualWorldFilter,
                                onSelectVisualWorldLayoutMode = viewModel::selectVisualWorldLayoutMode,
                                onSelectVisualWorld = viewModel::selectVisualWorld,
                                onToggleVisualWorldPlay = viewModel::toggleVisualWorldPlay,
                                onChangeVisualWorldSpeed = viewModel::changeVisualWorldSpeed,
                                onTuneVisualWorldFrequency = viewModel::tuneVisualWorldFrequency,
                                onSyncFirebaseStorageCdn = viewModel::syncFirebaseStorageCdn,
                                onAddCustomStorageAsset = viewModel::addCustomStorageAsset,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_GEN5_CLOUD) {
                            Gen5CloudPortalScreen(
                                authenticatedUser = authenticatedUser,
                                coinbaseInfraState = coinbaseInfraState,
                                skillGenState = skillGenState,
                                txVerifierState = txVerifierState,
                                publisherConfig = publisherConfig,
                                publisherAttestationHex = publisherAttestationHex,
                                isAttestingPublisher = isAttestingPublisher,
                                ethPriceUsd = ethPriceState.currentPriceUsd,
                                linkedWalletAddress = walletState.linkedAddress,
                                onRefreshCoinbaseInfra = viewModel::refreshCoinbaseInfrastructure,
                                onDismissCoinbaseError = viewModel::clearCoinbaseError,
                                onVerifyBaseTx = viewModel::verifyBaseTransaction,
                                onDismissTxVerifierError = viewModel::clearTxVerifierError,
                                onUpdatePublisherConfig = viewModel::updatePublisherConfig,
                                onAttestPublisherCharter = viewModel::attestPublisherCharter,
                                onGenerateSkill = viewModel::generateCoinbaseTradingSkill,
                                onConveySkillToPhone = viewModel::applyConveyedSkillToPhone,
                                onCloudSkillsObserved = viewModel::syncConveyedSkillFromCloud,
                                onRunSkillInAgent = { skill ->
                                    viewModel.applyConveyedSkillToPhone(skill, notifyPhone = true)
                                    if (SmartContractDeploySkillEngine.isContractDeploySkill(skill)) {
                                        activeMeshViewModel.loadContractSkillFromCloud(skill, walletState.linkedAddress)
                                        navigateToRoute(AnikaRoutes.ROUTE_BROWSER_WALLET)
                                    } else {
                                        viewModel.runTradeAgent(skill.suggestedInstruction)
                                        navigateToRoute(AnikaRoutes.ROUTE_WORLDS_IP)
                                    }
                                },
                                onDismissSkillGenError = viewModel::dismissSkillGenError,
                                onSignInClick = {
                                    val auth = firebaseAuth
                                    if (auth == null) {
                                        viewModel.notifyMessage("Firebase Auth is not initialized in this environment.")
                                    } else {
                                        scope.launch {
                                            GoogleAuthManager.signInInteractive(context, auth).fold(
                                                onSuccess = { user ->
                                                    viewModel.notifyMessage("Signed in as ${user.email ?: user.uid}")
                                                },
                                                onFailure = { err ->
                                                    viewModel.notifyMessage(err.localizedMessage ?: "Google Sign-In failed.")
                                                },
                                            )
                                        }
                                    }
                                },
                                onSignOutClick = {
                                    val auth = firebaseAuth
                                    if (auth != null) {
                                        scope.launch {
                                            GoogleAuthManager.signOut(context, auth)
                                            viewModel.notifyMessage("Signed out of Google Cloud Sync")
                                        }
                                    }
                                },
                                onNotifyMessage = viewModel::notifyMessage,
                                onOpenUrl = { url ->
                                    openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                },
                                onOpenAdminDiagnostics = {
                                    navController.navigate(AnikaRoutes.ROUTE_ADMIN_DIAGNOSTICS)
                                },
                                dataRevenueState = dataRevenueState,
                                onAgreementsSynced = viewModel::syncAgreementsSnapshotForRevenue,
                                onRefreshDataTelemetry = { viewModel.refreshDeviceTrafficTelemetry(context) },
                                onRecordManualDisclosure = { recipient, mb, gross, cat, ref ->
                                    viewModel.recordManualDataDisclosure(recipient, mb, gross, cat, ref, context)
                                },
                                onImportJsonDisclosure = { rawJson ->
                                    viewModel.importJsonDataDisclosures(rawJson, context)
                                },
                                onSavePartnerFeedUrl = { url -> viewModel.savePartnerFeedUrl(url, context) },
                                onSyncPartnerFeed = { viewModel.syncPartnerDisclosureFeed(context) },
                                onDeleteDisclosure = { id -> viewModel.deleteDataDisclosure(id, context) },
                                onDismissDataRevenueError = viewModel::dismissDataRevenueError,
                                onOpenSelfPublisherPortal = { navigateToRoute(AnikaRoutes.ROUTE_SELF_PUBLISHER_PORTAL) },
                                cloudRepositoryFactory = cloudRepositoryFactory,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_BROWSER_WALLET) {
                            BrowserWalletScreen(
                                browserState = browserWalletState,
                                walletState = walletState,
                                meshConfig = meshConfig,
                                deployments = onchainDeployments,
                                onConnectCoinbaseWallet = viewModel::connectCoinbaseWallet,
                                onDisconnectCoinbaseWallet = viewModel::disconnectCoinbaseWallet,
                                onSwitchToBaseChain = activeMeshViewModel::switchCoinbaseWalletToBase,
                                onRefreshPortfolio = activeMeshViewModel::refreshBrowserWalletPortfolio,
                                onIntegrateToken = { token ->
                                    activeMeshViewModel.integrateTokenOnCoinbaseWallet(token, walletState.linkedAddress)
                                },
                                onIntegrateAllTokens = {
                                    activeMeshViewModel.integrateAllTokensOnCoinbaseWallet(walletState.linkedAddress)
                                },
                                onSendBaseTx = { toAddr, ethAmt, dataHex, title ->
                                    activeMeshViewModel.sendNativeOrContractTxViaCoinbaseWallet(
                                        fromAddress = walletState.linkedAddress,
                                        toAddress = toAddr,
                                        ethAmount = ethAmt,
                                        dataHex = dataHex,
                                        title = title,
                                    )
                                },
                                onDeployContract = { name, bytecode ->
                                    activeMeshViewModel.deployContractToCoinbaseWallet(
                                        contractName = name,
                                        bytecodeHex = bytecode,
                                        fromAddress = walletState.linkedAddress,
                                    )
                                },
                                onFetchEtherscanTxs = activeMeshViewModel::fetchEtherscanV2TxHistory,
                                onInspectContractAbi = activeMeshViewModel::inspectContractAbi,
                                onDismissAbi = activeMeshViewModel::dismissInspectedAbi,
                                onUpdateBrowserUrl = activeMeshViewModel::updateBrowserUrl,
                                onOpenInCoinbaseDappBrowser = activeMeshViewModel::openInCoinbaseWalletDappBrowser,
                                onCopyText = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                                onOpenExternalUrl = { url ->
                                    openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                },
                                contractSkillState = contractSkillState,
                                requestedContractsTabNonce = requestedContractsTabNonce,
                                isCloudSignedIn = authenticatedUser != null,
                                onSelectContractTemplate = { template ->
                                    activeMeshViewModel.selectContractTemplate(template, walletState.linkedAddress)
                                },
                                onUpdateContractSkillDraft = { name, symbol, bytecode, goal, maxGas ->
                                    activeMeshViewModel.updateContractSkillDraft(
                                        contractName = name,
                                        symbolOrTag = symbol,
                                        bytecodeHex = bytecode,
                                        goalInput = goal,
                                        maxGasGweiInput = maxGas,
                                        ownerAddress = walletState.linkedAddress,
                                    )
                                },
                                onSynthesizeContractSkill = { goal ->
                                    activeMeshViewModel.synthesizeContractDeploySkill(
                                        goal = goal,
                                        ownerAddress = walletState.linkedAddress,
                                        userId = authenticatedUser?.uid.orEmpty(),
                                    )
                                },
                                onRunContractPreflight = {
                                    activeMeshViewModel.runContractSkillPreflight(walletState.linkedAddress)
                                },
                                onExecuteContractSkillDeploy = {
                                    activeMeshViewModel.executeContractDeploySkill(walletState.linkedAddress)
                                },
                                onSyncContractSkillToCloud = { skill ->
                                    val user = authenticatedUser
                                    if (user == null) {
                                        viewModel.notifyMessage("Sign in with Google on Gen-5 Cloud to sync skills.")
                                    } else {
                                        scope.launch {
                                            val repo = cloudRepositoryFactory?.invoke()
                                                ?: FirestoreCloudSyncRepository(context.applicationContext)
                                            val ethSpot = ethPriceState.currentPriceUsd ?: baseMeshTelemetry.ethUsdPrice
                                            val cloudSkill = SmartContractDeploySkillEngine.toCloudTradingSkill(
                                                skill = skill.copy(conveyedToPhone = true),
                                                userId = user.uid,
                                                ethSpotUsd = ethSpot,
                                            )
                                            repo.upsertTradingSkill(user.uid, cloudSkill).fold(
                                                onSuccess = {
                                                    viewModel.applyConveyedSkillToPhone(cloudSkill, notifyPhone = true)
                                                    viewModel.notifyMessage("Synced '${skill.contractName}' deploy skill to Firestore cloud.")
                                                },
                                                onFailure = { err ->
                                                    viewModel.notifyMessage(err.localizedMessage ?: "Failed to sync contract skill to cloud.")
                                                },
                                            )
                                        }
                                    }
                                },
                                onDismissContractSkillFeedback = activeMeshViewModel::dismissContractSkillFeedback,
                                baseWalletAuditSnapshot = toolsInfraState.baseWalletAuditSnapshot,
                                isAuditingBaseWallet = toolsInfraState.isAuditingBaseWallet,
                                baseWalletAuditError = toolsInfraState.baseWalletAuditError,
                                onRunBaseWalletAudit = { address ->
                                    viewModel.runBaseWalletAndContractAudit(address)
                                },
                                onOpenIpCollateralVault = {
                                    navigateToRoute(AnikaRoutes.ROUTE_WORLDS_IP)
                                },
                                baseWalletToolsState = baseWalletToolsState,
                                ethUsdPrice = ethPriceState.currentPriceUsd ?: baseMeshTelemetry.ethUsdPrice,
                                onToolInspectAddress = viewModel::inspectBaseAddressWithTools,
                                onToolFormatChecksum = viewModel::formatEip55ChecksumTool,
                                onToolQueryErc20Balance = viewModel::queryBaseErc20BalanceTool,
                                onToolEncodeCalldata = viewModel::encodeBaseCalldataTool,
                                onToolDecodeCalldata = viewModel::decodeBaseCalldataTool,
                                onToolEstimateGas = viewModel::estimateBaseTxGasTool,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_AUTOMOTIVE_RWA) {
                            AutomotiveRwaScreen(
                                rwaState = automotiveRwaState,
                                ethPriceUsd = ethPriceState.currentPriceUsd ?: baseMeshTelemetry.ethUsdPrice,
                                onSelectFilter = activeMeshViewModel::selectInventoryFilter,
                                onSelectVehicle = activeMeshViewModel::selectBellevueVehicle,
                                onUpdateForm = activeMeshViewModel::updateAutomotiveForm,
                                onBindContracts = activeMeshViewModel::bindKnownGarciaRwaContracts,
                                onLogOnchainIntent = {
                                    activeMeshViewModel.logOnchainAcquisitionIntent(walletState.linkedAddress)
                                },
                                onAskAiConcierge = {
                                    activeMeshViewModel.askAiConciergeForSelectedVehicle(walletState.linkedAddress)
                                },
                                onCopyPayloadJson = { json ->
                                    copyToClipboard(context, "Gemini Studio Dealership Payload", json)
                                    viewModel.notifyMessage("Copied anika.automotive.intent.v1 JSON payload")
                                },
                                onOpenExternalUrl = { url ->
                                    openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_SIDEBAR_AI) {
                            SidebarAiScreen(
                                aiState = sidebarAiState,
                                meshConfig = meshConfig,
                                telemetry = baseMeshTelemetry,
                                linkedWalletAddress = walletState.linkedAddress,
                                onSendPrompt = { prompt ->
                                    activeMeshViewModel.sendSidebarAiPrompt(prompt, walletState.linkedAddress)
                                },
                                onClearHistory = activeMeshViewModel::clearSidebarAiHistory,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_GOOGLE_BRIDGE) {
                            GoogleBridgeScreen(
                                state = googleBridgeState,
                                isSignedIn = authenticatedUser != null,
                                userEmail = authenticatedUser?.email,
                                onSaveBridgeUrl = { url -> viewModel.saveGoogleBridgeUrl(url, context) },
                                onRefreshBridge = {
                                    scope.launch {
                                        val tok = GoogleAuthManager.fetchIdToken(firebaseAuth)
                                        viewModel.refreshGoogleBridge(tok)
                                    }
                                },
                                onRunConnectorAction = { moduleId, action ->
                                    scope.launch {
                                        val tok = GoogleAuthManager.fetchIdToken(firebaseAuth)
                                        viewModel.runGoogleBridgeConnectorAction(tok, moduleId, action)
                                    }
                                },
                                onSyncIpMetadata = {
                                    scope.launch {
                                        val tok = GoogleAuthManager.fetchIdToken(firebaseAuth)
                                        viewModel.syncIpLiquidatorToGoogleBridge(tok)
                                    }
                                },
                                onSyncGarciaRoyalty = {
                                    scope.launch {
                                        val tok = GoogleAuthManager.fetchIdToken(firebaseAuth)
                                        viewModel.syncGarciaRoyaltyToGoogleBridge(tok)
                                    }
                                },
                                onRequestExplicitOperation = viewModel::requestExplicitBridgeOperation,
                                onDismissExplicitDialog = viewModel::dismissExplicitBridgeOperation,
                                onConfirmExplicitOperation = { op, reason ->
                                    scope.launch {
                                        val tok = GoogleAuthManager.fetchIdToken(firebaseAuth)
                                        viewModel.confirmExplicitBridgeOperation(tok, op, reason)
                                    }
                                },
                                onDismissError = viewModel::dismissGoogleBridgeError,
                                onVerifyGoogleAnikaConnection = {
                                    scope.launch {
                                        val tok = GoogleAuthManager.fetchIdToken(firebaseAuth)
                                        viewModel.verifyGoogleAnikaConnection(
                                            context = context,
                                            userId = authenticatedUser?.uid,
                                            userEmail = authenticatedUser?.email,
                                            firebaseIdToken = tok,
                                        )
                                    }
                                },
                                onSignInClick = {
                                    val auth = firebaseAuth
                                    if (auth == null) {
                                        viewModel.notifyMessage("Firebase Auth is not initialized in this environment.")
                                    } else {
                                        scope.launch {
                                            GoogleAuthManager.signInInteractive(context, auth).fold(
                                                onSuccess = { user ->
                                                    viewModel.notifyMessage("Signed in as ${user.email ?: user.uid}")
                                                },
                                                onFailure = { err ->
                                                    viewModel.notifyMessage(err.localizedMessage ?: "Google Sign-In failed.")
                                                },
                                            )
                                        }
                                    }
                                },
                                googlePartnershipConfig = googlePartnershipConfig,
                                googleSettlementState = googleSettlementState,
                                ethPriceUsd = ethPriceState.currentPriceUsd ?: baseMeshTelemetry.ethUsdPrice.takeIf { it > 0.0 },
                                onDispatchWeeklyPayout = { eth, usd ->
                                    viewModel.dispatchWeeklyGooglePayout(
                                        payoutEth = eth,
                                        payoutUsd = usd,
                                        linkedAddress = walletState.linkedAddress,
                                        context = context,
                                    )
                                },
                                onCopyText = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                                onDismissSettlementMessage = viewModel::dismissGoogleSettlementMessage,
                                techBuilderState = googleTechBuilderState,
                                onUpdateTechPrompt = viewModel::updateGoogleTechPrompt,
                                onBuildGoogleTech = viewModel::buildGoogleTechnologyWithGemini,
                                onSyncTechPlanToBridge = { plan ->
                                    scope.launch {
                                        val tok = GoogleAuthManager.fetchIdToken(firebaseAuth)
                                        viewModel.syncGoogleTechPlanToBridge(tok, plan)
                                    }
                                },
                                onDismissTechError = viewModel::dismissGoogleTechError,
                                onRunBackgroundCheck = {
                                    scope.launch {
                                        val tok = GoogleAuthManager.fetchIdToken(firebaseAuth)
                                        viewModel.runGoogleProductsBackgroundCheck(
                                            context = context,
                                            isSignedIn = authenticatedUser != null,
                                            userEmail = authenticatedUser?.email,
                                            firebaseIdToken = tok,
                                        )
                                    }
                                },
                                onToggleBackgroundMonitor = { enabled ->
                                    viewModel.toggleGoogleBackgroundMonitor(context, enabled)
                                },
                                onNavigateRoute = navigateToRoute,
                                onOpenExternalUrl = { url ->
                                    openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_ADMIN_DIAGNOSTICS) {
                            AdminDiagnosticScreen(
                                roomPingStatuses = rpcPingStatuses,
                                isPingingRpcNodes = isPingingRpcNodes,
                                smokeTestState = geminiSmokeTestState,
                                onPingAllRpcNodes = viewModel::pingAllBaseRpcNodes,
                                onRunGeminiSmokeTest = viewModel::runGeminiReadOnlySmokeTest,
                                onDismissSmokeTestError = viewModel::clearGeminiSmokeTestError,
                                onNotifyMessage = viewModel::notifyMessage,
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_ENGINEERING_LAB) {
                            AnikaToolsInfraScreen(
                                state = toolsInfraState,
                                onSelectSection = viewModel::selectInfraSection,
                                onUpdateAgentObjective = viewModel::updateAgentObjective,
                                onGenerateAgentBlueprint = viewModel::generateAgentArchitectureBlueprint,
                                onInjectBlueprintToHub = viewModel::injectAgentBlueprintToHub,
                                onToggleAgentTool = viewModel::toggleAgentToolBinding,
                                onRunAgentSkill = viewModel::runAgentExecutableSkill,
                                onCreateBuildJob = viewModel::createSoftwareBuildJob,
                                onApproveJobGate = viewModel::approveSoftwareJobGate,
                                onAdvanceBuildJob = viewModel::advanceSoftwareBuildJob,
                                onSelectExportTarget = viewModel::selectInfraExportTarget,
                                onSelectHardwareNode = viewModel::selectHardwareNode,
                                onCycleHardwarePartStatus = viewModel::cycleHardwareBomPartStatus,
                                onAddHardwareBomPart = viewModel::addHardwareBomPart,
                                onAddCustomHardwareNode = viewModel::addCustomHardwareNode,
                                onAdvanceHardwarePhase = viewModel::advanceHardwarePhase,
                                onStageHardwareToMarketplace = viewModel::stageHardwareNodeToMarketplace,
                                onRefreshHostTelemetry = viewModel::refreshHostHardwareTelemetry,
                                onUpdateBaseAuditAddress = viewModel::updateBaseAuditAddress,
                                onRunBaseWalletAudit = viewModel::runBaseWalletAndContractAudit,
                                onCopyText = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                                onOpenAnikaHub = { navigateToRoute(AnikaRoutes.ROUTE_HUB) },
                                onOpenMarketplace = { navigateToRoute(AnikaRoutes.ROUTE_ONLINE_CHECKOUT) },
                                onOpenToolGrid = { navigateToRoute(AnikaRoutes.ROUTE_ENGINEERING_LAB_GRID) },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_ENGINEERING_LAB_GRID) {
                            EngineeringLabScreen(
                                state = toolsInfraState,
                                onTriggerTool = { toolId -> viewModel.triggerRegisteredInfraTool(toolId, context) },
                                onToggleTool = viewModel::toggleAgentToolBinding,
                                onOpenBuildForge = { navigateToRoute(AnikaRoutes.ROUTE_ENGINEERING_LAB) },
                                onOpenAudioConverter = {
                                    viewModel.selectSoundLabSection(SoundLabSection.AUDIO_CONVERTER)
                                    navigateToRoute(AnikaRoutes.ROUTE_SOUND_LAB)
                                },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_COMMUNITY_TRANSPARENCY) {
                            LaunchedEffect(Unit) {
                                viewModel.refreshCommunityTransparency(context)
                            }
                            CommunityTransparencyScreen(
                                state = communityTransparencyState,
                                onRefresh = { viewModel.refreshCommunityTransparency(context) },
                                onSelectArchitectureLayer = viewModel::selectTransparencyArchitectureLayer,
                                onToggleArchitectureDiagram = viewModel::toggleTransparencyArchitectureDiagram,
                                onSelectTxFilter = viewModel::selectTransparencyTxFilter,
                                onVerifyTxReceipt = viewModel::verifyTransparencyTransaction,
                                onDismissVerifiedReceipt = viewModel::dismissTransparencyVerification,
                                onClearError = viewModel::clearTransparencyError,
                                onOpenExternalUrl = { url ->
                                    openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                },
                                onCopyText = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                                onOpenVaultManagement = { navigateToRoute(AnikaRoutes.ROUTE_WORLDS_IP) },
                                onOpenMeshKeysConfig = activeMeshViewModel::openConfigureMeshDialog,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_MUSE_V6_COMMAND_CENTER) {
                            MuseV6CommandCenterScreen(
                                state = museV6State,
                                onSelectTab = viewModel::selectMuseV6Tab,
                                onUpdateObjective = viewModel::updateMuseV6Objective,
                                onRunArchitectureGenerator = viewModel::runMuseArchitectureGenerator,
                                onDismissError = viewModel::dismissMuseV6Error,
                                onExecuteTool = { toolId -> viewModel.executeMuseV6Tool(toolId, context) },
                                onToggleToolEnabled = viewModel::toggleMuseV6ToolEnabled,
                                onFilterToolStatus = viewModel::filterMuseV6ToolsByStatus,
                                onUpdateToolSearch = viewModel::updateMuseV6ToolSearch,
                                onApproveGate = viewModel::approveMuseV6Gate,
                                onCreatePipelineJob = viewModel::createMuseV6PipelineJob,
                                onApprovePipelineGate = viewModel::approveMuseV6PipelineGate,
                                onAdvancePipelineJob = viewModel::advanceMuseV6PipelineJob,
                                onNavigateRoute = navigateToRoute,
                                onCopyText = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_MUSE_SOCIAL) {
                            val museSocialState by viewModel.museSocialV61State.collectAsStateWithLifecycle()
                            MuseSocialCommandCenterScreen(
                                state = museSocialState,
                                onSelectTab = viewModel::selectSocialCommandTab,
                                onSelectBrand = viewModel::selectSocialBrandTemplate,
                                onSelectAsset = viewModel::selectSocialAsset,
                                onTogglePlatform = viewModel::toggleSocialTargetPlatform,
                                onUpdateTopicPrompt = viewModel::updateSocialTopicPrompt,
                                onUpdateDraftFields = viewModel::updateCustomPostDraftFields,
                                onGenerateAiVariations = { viewModel.generateAiSocialVariations(context) },
                                onGenerateAiHashtags = viewModel::generateAiSocialHashtags,
                                onSaveManualDraft = { platform -> viewModel.saveManualSocialDraft(platform, context) },
                                onScheduleDraft = { draftId, freq -> viewModel.scheduleSocialDraft(draftId, freq, context) },
                                onApproveJob = { jobId -> viewModel.approveSocialJob(jobId, context) },
                                onRejectJob = { jobId -> viewModel.rejectSocialJob(jobId, context) },
                                onExecutePublishJob = { jobId -> viewModel.executeSocialPublishJob(jobId, context) },
                                onConnectPlatform = { platform, accId, handle, token ->
                                    viewModel.connectPlatformCredential(platform, accId, handle, token, context)
                                },
                                onRevokePlatform = { platform -> viewModel.revokePlatformCredential(platform, context) },
                                onLogEngagement = { platform, isPaid, views, watchSec, shares, saves, comments ->
                                    viewModel.logSocialEngagementMetrics(platform, isPaid, views, watchSec, shares, saves, comments, context)
                                },
                                onApproveCampaignAdSpend = { campId, budget ->
                                    viewModel.approveCampaignAdSpend(campId, budget, context)
                                },
                                onLogRevenueAttribution = { platform, source, conv, rev, adSpend, note ->
                                    viewModel.logSocialRevenueAttribution(platform, source, conv.toLong(), rev, adSpend, note, context)
                                },
                                onDismissMessages = viewModel::dismissSocialStatusMessages,
                                onCopyText = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                                onOpenV6CommandCenter = { navigateToRoute(AnikaRoutes.ROUTE_MUSE_V6_COMMAND_CENTER) },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_MUSE_AUTONOMOUS_V63) {
                            val autonomousState by viewModel.autonomousV63State.collectAsStateWithLifecycle()
                            MuseAutonomousCommandScreen(
                                state = autonomousState,
                                onSelectTab = viewModel::selectAutonomousTab,
                                onCreateTask = viewModel::createAutonomousTask,
                                onAdvanceTask = viewModel::advanceAutonomousTask,
                                onApproveTask = viewModel::approveAutonomousTask,
                                onResolveIncident = viewModel::resolveAutonomousIncident,
                                onDismissMessages = viewModel::clearAutonomousMessages,
                                onOpenV6Center = { navigateToRoute(AnikaRoutes.ROUTE_MUSE_V6_COMMAND_CENTER) },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_UNIVERSAL_CONNECT) {
                            val universalState by viewModel.universalConnectV5State.collectAsStateWithLifecycle()
                            UniversalConnectScreen(
                                state = universalState,
                                onSelectTab = viewModel::selectUniversalTab,
                                onRegisterAgent = viewModel::registerUniversalAgent,
                                onDelegateTask = viewModel::delegateUniversalTask,
                                onAuthorizePayment = viewModel::authorizeAgentPayment,
                                onDismissMessages = viewModel::clearUniversalMessages,
                                onOpenNexusDashboard = { navigateToRoute(AnikaRoutes.ROUTE_HUB) },
                                onRegisterBuilderCode = viewModel::registerAgentBuilderCode,
                                onTestUccProviderConnection = viewModel::testUccProviderConnection,
                                onToggleUccProviderEnvironment = viewModel::toggleUccProviderEnvironment,
                                onPrepareAndValidateUccFiling = viewModel::prepareAndValidateUccFiling,
                                onAuthorizeUccFilingFounder = viewModel::authorizeUccFilingWithFounderGate,
                                onSubmitAuthorizedUccFiling = viewModel::submitAuthorizedUccFiling,
                                onReconcileUccFilingStatus = viewModel::reconcileUccFilingStatus,
                                onExecuteUccProviderQuery = viewModel::executeUccProviderQuery,
                                onOpenConstitutionalAuditLog = { navigateToRoute(AnikaRoutes.ROUTE_CONSTITUTIONAL_AUDIT_LOG) },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_MOVIE_STUDIO) {
                            val movieState by viewModel.movieStudioState.collectAsStateWithLifecycle()
                            MovieStudioScreen(
                                state = movieState,
                                onSelectTab = viewModel::selectMovieStudioTab,
                                onSelectProject = viewModel::selectMovieProject,
                                onCreateProject = viewModel::createMovieProject,
                                onSubmitJob = viewModel::submitMovieProductionJob,
                                onDismissMessages = viewModel::clearMovieStudioMessages,
                                onOpenVideoProductionMaker = {
                                    navigateToRoute(AnikaRoutes.ROUTE_VIDEO_PRODUCTION)
                                },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_BLOCKCHAIN_HUB) {
                            val bcState by viewModel.blockchainCommandState.collectAsStateWithLifecycle()
                            BlockchainCommandScreen(
                                state = bcState,
                                onSelectTab = viewModel::selectBlockchainTab,
                                onRegisterNetwork = viewModel::registerBlockchainNetwork,
                                onDeployContract = viewModel::deploySmartContract,
                                onMintAsset = viewModel::mintTokenizedAsset,
                                onExecuteBridge = viewModel::executeCrossChainTransfer,
                                onDismissMessages = viewModel::clearBlockchainMessages,
                                onOpenBaseTokenization = { navigateToRoute(AnikaRoutes.ROUTE_BASE_TOKENIZATION_CONTRACTS) },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_SECURITY_INTELLIGENCE) {
                            val secState by viewModel.securityIntelligenceState.collectAsStateWithLifecycle()
                            SecurityIntelligenceScreen(
                                state = secState,
                                onSelectTab = viewModel::selectSecurityTab,
                                onScanEndpoint = viewModel::scanApiEndpoint,
                                onRunContractScan = viewModel::runSmartContractSecurityScan,
                                onResolveVuln = viewModel::resolveSecurityVulnerability,
                                onDismissMessages = viewModel::clearSecurityMessages,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_IP_VALUATION) {
                            val ipState by viewModel.ipValuationState.collectAsStateWithLifecycle()
                            IpValuationScreen(
                                state = ipState,
                                onSelectTab = viewModel::selectIpValuationTab,
                                onSelectAsset = viewModel::selectIpAsset,
                                onRegisterAsset = viewModel::registerIpAsset,
                                onUpdateOwnerValue = viewModel::updateOwnerValuation,
                                onRunAiAppraisal = viewModel::runAiAppraisal,
                                onDismissMessages = viewModel::clearIpValuationMessages,
                                onAddComparableTransaction = viewModel::addMarketComparableTransaction,
                                onGenerateReport = viewModel::generateIpValuationReport,
                                onOpenComparisonMatrix = { navigateToRoute(AnikaRoutes.ROUTE_IP_VALUATION_COMPARISON) },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_IP_VALUATION_COMPARISON) {
                            val ipState by viewModel.ipValuationState.collectAsStateWithLifecycle()
                            IpValuationComparisonScreen(
                                state = ipState,
                                onSelectAsset = viewModel::selectIpAsset,
                                onUpdateOwnerValue = viewModel::updateOwnerValuation,
                                onAddComparableTransaction = viewModel::addMarketComparableTransaction,
                                onGenerateReport = viewModel::generateIpValuationReport,
                                onOpenFullWorkbench = { navigateToRoute(AnikaRoutes.ROUTE_IP_VALUATION) },
                                onDismissMessages = viewModel::clearIpValuationMessages,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_MUSIC_ASSET_REGISTRY) {
                            val musicState by viewModel.musicRegistryState.collectAsStateWithLifecycle()
                            MusicAssetRegistryScreen(
                                state = musicState,
                                onSelectTab = viewModel::selectMusicRegistryTab,
                                onSelectAsset = viewModel::selectMusicAsset,
                                onAttachAudioMaster = viewModel::attachMusicAudioMaster,
                                onUpdateMetadata = viewModel::updateMusicAssetMetadata,
                                onAddAlternateArrangement = viewModel::addMusicAlternateArrangement,
                                onRecordRoyaltyEntry = viewModel::recordMusicRoyaltyEntry,
                                onExportJson = viewModel::exportMusicAssetJson,
                                onStageInIpValuation = viewModel::stageMusicAssetInIpValuation,
                                onOpenUrl = { url ->
                                    openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                },
                                onCopyText = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                                onOpenIpComparison = { navigateToRoute(AnikaRoutes.ROUTE_IP_VALUATION_COMPARISON) },
                                onOpenSoundLab = { navigateToRoute(AnikaRoutes.ROUTE_SOUND_LAB) },
                                onDismissMessages = viewModel::clearMusicRegistryMessages,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_NFT_AGENT_SUITE) {
                            val nftState by viewModel.nftAgentState.collectAsStateWithLifecycle()
                            NftAgentSuiteScreen(
                                state = nftState,
                                linkedWalletAddress = walletState.linkedAddress,
                                isCoinbaseWalletInstalled = walletState.isCoinbaseWalletInstalled,
                                onSelectTab = viewModel::selectNftSuiteTab,
                                onSelectCollection = viewModel::selectNftCollection,
                                onSelectDraft = viewModel::selectNftDraft,
                                onCreateCollection = viewModel::createNftCollection,
                                onCreateDraft = viewModel::createNftDraftAsset,
                                onCreateTypedDraft = viewModel::createTypedNftDraftAsset,
                                onGenerateArtwork = { draftId, prompt ->
                                    viewModel.generateNftArtwork(context, draftId, prompt)
                                },
                                onGenerateMetadata = viewModel::generateNftMetadata,
                                onAttachMusicAudioMaster = viewModel::attachMusicAudioMaster,
                                onConvertMusicAssetToNft = viewModel::convertMusicAssetToNftDraft,
                                onStageMultiMarketplaceListings = viewModel::stageMultiMarketplaceListings,
                                onRunAgentGitHubWorkflow = viewModel::runAgentGitHubWorkflow,
                                onToggleServiceDelegation = viewModel::toggleNftServiceDelegation,
                                onRefreshWalletInventory = viewModel::refreshNftWalletInventory,
                                onPrepareTransferTransaction = viewModel::prepareNftTransferTransaction,
                                onVerifyBaseTransaction = viewModel::verifyNftTransactionOnBase,
                                onAddGitHubPolicy = viewModel::addOrUpdateNftGitHubPolicy,
                                onToggleGitHubAllowlist = viewModel::toggleNftGitHubAllowlist,
                                onDispatchGitHubPr = viewModel::dispatchNftGitHubPrJob,
                                onRunMarketplaceDiscovery = viewModel::runNftMarketplaceDiscovery,
                                onToggleBuilderConnector = viewModel::toggleNftBuilderConnector,
                                onPrepareMintTransaction = viewModel::prepareNftMintTransaction,
                                onSendMintViaCoinbaseWallet = viewModel::sendPreparedMintToCoinbaseWallet,
                                onConnectWallet = viewModel::connectCoinbaseWallet,
                                onCopyText = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                                onOpenUrl = { url ->
                                    openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                },
                                onDismissMessages = viewModel::clearNftSuiteMessages,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_COINBASE_CONTROL) {
                            val cbState by viewModel.coinbaseControlState.collectAsStateWithLifecycle()
                            CoinbaseControlCenterScreen(
                                state = cbState,
                                onSelectTab = viewModel::selectCoinbaseControlTab,
                                onRefreshMarkets = viewModel::refreshCoinbaseMarkets,
                                onProbeAccountPortfolio = viewModel::probeCoinbaseAccountPortfolio,
                                onStageOrderPreview = viewModel::stageCoinbaseOrderPreview,
                                onStageUsdUsdcConversion = viewModel::stageCoinbaseUsdUsdcConversion,
                                onStageInternalTransfer = viewModel::stageCoinbaseInternalTransfer,
                                onCancelOrder = viewModel::cancelCoinbaseOrderPreview,
                                onConnectWallet = viewModel::connectCoinbaseWallet,
                                onDisconnectWallet = viewModel::disconnectCoinbaseWallet,
                                onSwitchToBase = viewModel::switchWalletToBaseNetwork,
                                onSyncBaseBalances = viewModel::syncCoinbaseControlWalletBalances,
                                onLinkBaseAsset = viewModel::linkBaseAssetToAnikaRegistry,
                                onOpenNftStudio = { navigateToRoute(AnikaRoutes.ROUTE_NFT_AGENT_SUITE) },
                                onCreateInvoice = viewModel::createCoinbasePaymentInvoice,
                                onPayInvoiceInWallet = viewModel::payInvoiceViaCoinbaseWallet,
                                onAnalyzeInvoiceWithAi = viewModel::stageInvoiceForAiAnalysis,
                                onReconcileInvoiceTx = viewModel::reconcileCoinbasePaymentOnBase,
                                onInspectContract = viewModel::inspectBaseSmartContract,
                                onBuildTxPreview = viewModel::constructCoinbaseWalletTxPreview,
                                onRunAiTxAnalysis = viewModel::runAiTransactionAnalysis,
                                onRunAiPortfolioAnalysis = viewModel::runAiPortfolioAndIpAnalysis,
                                onSignStagedTx = viewModel::signStagedTxViaCoinbaseWallet,
                                onUpdatePolicy = viewModel::updateAgentKitPolicy,
                                onAddAllowedDestination = viewModel::addCoinbaseAllowedDestination,
                                onToggleAllowedDestination = viewModel::toggleCoinbaseAllowedDestination,
                                onCopyText = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                                onDismissMessages = viewModel::clearCoinbaseControlMessages,
                            )
                        }
                        composable(AnikaRoutes.ROUTE_MASTER_IP_CATALOG) {
                            val masterState by viewModel.masterIpCatalogState.collectAsStateWithLifecycle()
                            MasterIpCatalogScreen(
                                assets = masterState.assets,
                                dualDriveConfig = masterState.dualDriveConfig,
                                ingestionBatches = masterState.ingestionBatches,
                                onUpdateOwnerValue = viewModel::updateMasterIpOwnerValue,
                                onRunBatchIntake = viewModel::runMasterIpBatchIntake,
                                onSyncIpLiquidator = viewModel::syncMasterIpToIpLiquidator,
                                onExportJson = viewModel::exportMasterIpCatalogJson,
                                onNavigateBack = { navigateToRoute(AnikaRoutes.ROUTE_APP_LAUNCHER) },
                                onOpenIpValuation = { navigateToRoute(AnikaRoutes.ROUTE_IP_VALUATION) },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_SELF_PUBLISHER_PORTAL) {
                            val cloudAgreements: List<com.example.data.model.PartnershipAgreement>
                            val cloudSkills: List<com.example.data.model.TradingSkill>
                            val activeUser = authenticatedUser
                            if (activeUser != null) {
                                val cloudViewModel: Gen5CloudViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                                    key = "portal_${activeUser.uid}",
                                    factory = remember(activeUser.uid, cloudRepositoryFactory) {
                                        val repo = cloudRepositoryFactory?.invoke()
                                            ?: FirestoreCloudSyncRepository(context.applicationContext)
                                        Gen5CloudViewModel.factory(repo, activeUser.uid)
                                    },
                                )
                                val agState by cloudViewModel.agreementsState.collectAsStateWithLifecycle()
                                val skState by cloudViewModel.tradingSkillsState.collectAsStateWithLifecycle()
                                cloudAgreements = (agState as? CloudCollectionState.Ready)?.items.orEmpty()
                                cloudSkills = (skState as? CloudCollectionState.Ready)?.items.orEmpty()
                            } else {
                                cloudAgreements = emptyList()
                                cloudSkills = listOfNotNull(skillGenState.activeConveyedSkill)
                            }
                            SelfPublisherPortalScreen(
                                operatorName = activeUser?.displayName?.ifBlank { uiState.profile.creatorName }
                                    ?: uiState.profile.creatorName,
                                ensName = uiState.profile.ensName,
                                walletAddress = walletState.linkedAddress ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                                publisherConfig = publisherConfig,
                                publisherAttestationHex = publisherAttestationHex,
                                isAttestingPublisher = isAttestingPublisher,
                                coinbaseInfraState = coinbaseInfraState,
                                ethPriceUsd = ethPriceState.currentPriceUsd,
                                agreements = cloudAgreements,
                                skills = cloudSkills,
                                onRefreshCoinbaseInfra = viewModel::refreshCoinbaseInfrastructure,
                                onAttestCharter = viewModel::attestPublisherCharter,
                                onOpenUrl = { url ->
                                    openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                },
                                onCopyText = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                                onNotifyMessage = viewModel::notifyMessage,
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }

                        composable(AnikaRoutes.ROUTE_NEXUS_TOOLBOX) {
                            val toolboxState by viewModel.nexusToolboxState.collectAsStateWithLifecycle()
                            NexusToolboxScreen(
                                state = toolboxState,
                                onSelectTab = viewModel::selectNexusToolboxTab,
                                onSelectWorkspace = viewModel::selectNexusWorkspace,
                                onRefreshStatus = viewModel::refreshNexusBaseAndCdpStatus,
                                onCompileWorkspace = viewModel::compileNexusWorkspace,
                                onRunSecurityScan = viewModel::runNexusSecurityValidation,
                                onToggleFounderApproval = viewModel::setNexusFounderApproval,
                                onDeployViaFactory = viewModel::deployNexusWorkspaceViaFactory,
                                onVerifyDeploymentTx = viewModel::verifyNexusDeploymentOnBase,
                                onRecordGasEstimate = viewModel::recordNexusGasEstimate,
                                onConnectWallet = viewModel::connectCoinbaseWallet,
                                onCopyText = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                                onDismissMessages = viewModel::clearNexusToolboxMessages,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_AI_DEV_CENTER) {
                            val aiDevState by viewModel.aiDevCenterState.collectAsStateWithLifecycle()
                            AiDeveloperCenterScreen(
                                state = aiDevState,
                                onSelectSection = viewModel::selectAiDevSection,
                                onSelectWorkspaceFile = viewModel::selectAiDevWorkspaceFile,
                                onSelectContract = viewModel::selectAiDevContract,
                                onExecuteTool = viewModel::executeAiDevTool,
                                onGenerateAiCode = viewModel::generateAiDevCodeWithAi,
                                onBuildCustomTool = viewModel::buildCustomAiDevTool,
                                onInspectContracts = viewModel::inspectExistingBaseContracts,
                                onGenerateContract = viewModel::generateSmartContract,
                                onRunElevenGateLab = viewModel::runContractElevenGateLab,
                                onDeployContractWithWallet = viewModel::deploySmartContractWithWallet,
                                onVerifyContractReceipt = viewModel::verifySmartContractDeployReceipt,
                                onDiscoverBroadcastAssets = viewModel::discoverBroadcastIpCandidates,
                                onToggleBroadcastCandidate = viewModel::toggleBroadcastCandidate,
                                onStageBroadcastBatch = viewModel::stageIpBroadcastBatch,
                                onSignBroadcastWithWallet = viewModel::signAndSendBroadcastBatchWithWallet,
                                onVerifyBroadcastReceipt = viewModel::verifyBroadcastBatchReceipt,
                                onCreateCycleTask = viewModel::createAiDevCycleTask,
                                onAdvanceCycleStage = viewModel::advanceAiDevCycleStage,
                                onRefreshBaseMonitor = viewModel::refreshAiDevBaseMonitor,
                                onConnectWallet = viewModel::connectCoinbaseWallet,
                                onCopyText = { label, value ->
                                    copyToClipboard(context, label, value)
                                    viewModel.notifyMessage("Copied $label")
                                },
                                onDismissMessages = viewModel::clearAiDevCenterMessages,
                                onToggleOwnerMode = viewModel::toggleAiDevOwnerMode,
                                onSyncSharedProjects = viewModel::syncDevProjectsWithIpLiquidator,
                            )
                        }

                        composable(AnikaRoutes.ROUTE_MUSE_BUSINESS_OPS) {
                            val bizState by viewModel.museBusinessOpsState.collectAsStateWithLifecycle()
                            MuseBusinessOpsScreen(
                                state = bizState,
                                onSelectSection = viewModel::selectBusinessHubSection,
                                onSelectDepartmentFilter = viewModel::selectBusinessDepartmentFilter,
                                onSelectLifecycleFilter = viewModel::selectBusinessLifecycleFilter,
                                onUpdateSearchQuery = viewModel::updateBusinessToolSearch,
                                onDiscoverOrCreateTool = viewModel::discoverOrCreateBusinessTool,
                                onAdvanceToolLifecycle = viewModel::advanceBusinessToolLifecycle,
                                onExecuteTool = viewModel::executeBusinessTool,
                                onCreateFiling = viewModel::createBusinessFormationFiling,
                                onApproveFiling = viewModel::approveBusinessFiling,
                                onRecordFilingSubmission = viewModel::recordBusinessExternalFilingSubmission,
                                onConfirmAgencyReceipt = viewModel::confirmBusinessAgencyReceipt,
                                onCreateContract = viewModel::createBusinessContract,
                                onAdvanceContract = viewModel::advanceBusinessContractLifecycle,
                                onPostJournalEntry = viewModel::postBalancedBusinessJournalEntry,
                                onUpdatePaymentEntry = viewModel::authorizeOrReconcileBusinessPayment,
                                onRecordQuarterlyTaxEstimate = viewModel::recordBusinessQuarterlyTaxEstimate,
                                onCreateCommercialSale = viewModel::createCommercialCustomerSale,
                                onRunThreeWayMatch = viewModel::runProcurementThreeWayMatch,
                                onOnboardWorkforce = viewModel::onboardBusinessWorkforceMember,
                                onCreateIntellgusOrder = viewModel::createIntellgusExternalOrder,
                                onAuthorizeIntellgusOrder = viewModel::authorizeIntellgusExternalOrder,
                                onStartWorkflow = viewModel::startBusinessWorkflow,
                                onAdvanceWorkflow = viewModel::advanceBusinessWorkflowStep,
                                onRecoverWorkflow = viewModel::recoverBusinessWorkflowError,
                                onGenerateAiBrief = viewModel::generateBusinessAiExecutiveBrief,
                                onDismissMessages = viewModel::clearBusinessOpsMessages,
                                onEvaluateRbac = { pId, dept, recType, act ->
                                    viewModel.evaluateBusinessRbacAccess(pId, dept, recType, act)
                                },
                                onAssignRbacPrincipal = viewModel::assignBusinessRbacPrincipal,
                                onCertifyAccessReview = viewModel::certifyBusinessAccessReview,
                                onRequestHighRiskGate = viewModel::requestBusinessHighRiskGate,
                                onAuthorizeHighRiskGate = viewModel::authorizeBusinessHighRiskGate,
                                onCreateIncident = viewModel::createBusinessSecurityIncident,
                                onAdvanceIncident = viewModel::advanceBusinessSecurityIncident,
                                onValidateBackup = viewModel::validateBusinessBackupPlan,
                                onVerifyRecovery = viewModel::verifyBusinessRecoveryPlan,
                                onchainDeployments = onchainDeployments,
                                linkedWalletAddress = walletState.linkedAddress,
                                ethUsdPrice = ethPriceState.currentPriceUsd ?: 0.0,
                                onDispatchUccLiveTx = viewModel::dispatchUccArticle3LiveTransaction,
                                onToggleUccMaturityMonitor = { enabled ->
                                    viewModel.toggleUccMaturityMonitor(context, enabled)
                                },
                                onScanUccMaturitiesNow = {
                                    viewModel.scanAndNotifyUccMaturitiesNow(context)
                                },
                                onUccCalendarSynced = viewModel::markUccCalendarSynced,
                                onOpenUccConnect = {
                                    viewModel.selectUniversalTab(com.example.nexus.UniversalConnectTab.UCC_CONNECT)
                                    navigateToRoute(AnikaRoutes.ROUTE_UNIVERSAL_CONNECT)
                                },
                                onOpenConstitutionalAuditLog = { navigateToRoute(AnikaRoutes.ROUTE_CONSTITUTIONAL_AUDIT_LOG) },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_UNIVERSAL_ASSET_CENTER) {
                            UniversalAssetCenterScreen(
                                viewModel = viewModel,
                                onNavigateBack = { navigateToRoute(AnikaRoutes.ROUTE_APP_LAUNCHER) },
                                onOpenTokenAnalytics = { navigateToRoute(AnikaRoutes.ROUTE_TOKEN_ANALYTICS) },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_MP3_TO_WAV) {
                            LaunchedEffect(Unit) {
                                viewModel.selectSoundLabSection(SoundLabSection.AUDIO_CONVERTER)
                            }
                            SoundLabScreen(
                                soundLab = uiState.soundLab,
                                onSelectFrequency = viewModel::selectFrequency,
                                onTogglePulse = viewModel::toggle92BpmPulse,
                                onTogglePlayback = viewModel::toggleTonePlayback,
                                onOpenUrl = { url ->
                                    openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                                },
                                onCopySnippet = { label, content ->
                                    copyToClipboard(context, label, content)
                                    viewModel.notifyMessage("Copied $label to clipboard")
                                },
                                onUpdateSunoInputs = viewModel::updateSunoTrackInputs,
                                onExportWavStem = { slug ->
                                    viewModel.exportHarmonicWavStem(context = context, trackSlug = slug)
                                },
                                onRunSunoAudit = viewModel::runSunoTrackReleaseAudit,
                                onSelectSoundSection = viewModel::selectSoundLabSection,
                                onImportAudioSafUris = { uris ->
                                    viewModel.importAudioSafUris(context = context, uris = uris)
                                },
                                onImportHarmonicStemToConverter = { artifact ->
                                    viewModel.importHarmonicStemIntoConverter(context = context, artifact = artifact)
                                },
                                onRemoveImportedAudioFile = viewModel::removeImportedAudioFile,
                                onClearImportedAudioQueue = viewModel::clearImportedAudioQueue,
                                onSelectAudioOutputFormat = viewModel::updateAudioConverterFormat,
                                onSelectAudioSampleRate = viewModel::updateAudioConverterSampleRate,
                                onSelectAudioBitDepth = viewModel::updateAudioConverterBitDepth,
                                onSelectAudioChannels = viewModel::updateAudioConverterChannels,
                                onStartAudioConversion = {
                                    viewModel.startBatchAudioConversion(context = context)
                                },
                                onCancelAudioConversion = viewModel::cancelAudioConversion,
                                onPreviewConvertedWav = viewModel::previewConvertedWav,
                                onStopWavPreview = viewModel::stopConvertedWavPreview,
                                onExportConvertedWav = { record, destUri ->
                                    viewModel.exportConvertedWavToSafUri(
                                        context = context,
                                        record = record,
                                        destinationUri = destUri,
                                    )
                                },
                                onSendConvertedWavToSunoAudit = viewModel::sendConvertedWavToSunoAudit,
                                onComputeConvertedWavRoyaltySplit = viewModel::computeConvertedWavRoyaltySplit,
                                onAnalyzeConvertedWav = viewModel::analyzeConvertedWav,
                                onMasterConvertedWavDsp = { record, cfg ->
                                    viewModel.masterConvertedWavDsp(
                                        context = context,
                                        record = record,
                                        config = cfg,
                                    )
                                },
                                onSendWavToVideoMaker = { record ->
                                    viewModel.attachWavRecordToVideoMaker(record)
                                    navigateToRoute(AnikaRoutes.ROUTE_VIDEO_PRODUCTION)
                                },
                                onClearAudioConversionHistory = viewModel::clearAudioConversionHistory,
                                onOpenMusicAssetRegistry = { navigateToRoute(AnikaRoutes.ROUTE_MUSIC_ASSET_REGISTRY) },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_VIDEO_PRODUCTION) {
                            VideoProductionScreen(
                                state = videoProductionState,
                                latestConvertedWav = uiState.soundLab.audioConverter.latestCompletedRecord,
                                onUpdateProjectTitle = viewModel::updateVideoProjectTitle,
                                onSelectAspectPreset = viewModel::selectVideoAspectPreset,
                                onSelectGradePreset = viewModel::selectVideoGradePreset,
                                onSelectFps = viewModel::selectVideoFps,
                                onImportImageUris = { uris ->
                                    viewModel.importStoryboardImages(context = context, uris = uris)
                                },
                                onAddTitleSlide = viewModel::addStoryboardTitleSlide,
                                onUpdateSlide = viewModel::updateStoryboardSlide,
                                onMoveSlide = viewModel::moveStoryboardSlide,
                                onRemoveSlide = viewModel::removeStoryboardSlide,
                                onAttachAudioUri = { uri ->
                                    viewModel.attachAudioUriToVideo(context = context, uri = uri)
                                },
                                onAttachConvertedWav = viewModel::attachWavRecordToVideoMaker,
                                onClearAudio = viewModel::clearVideoAudio,
                                onRenderMp4 = {
                                    viewModel.renderVideoProductionMp4(context = context)
                                },
                                onCancelRender = viewModel::cancelVideoProductionRender,
                                onExportMp4ToUri = { artifact, destUri ->
                                    viewModel.exportRenderedMp4ToSafUri(
                                        context = context,
                                        artifact = artifact,
                                        destUri = destUri,
                                    )
                                },
                                onClearMessages = viewModel::clearVideoProductionMessages,
                            )
                        }
                        composable(AnikaRoutes.ROUTE_TOKEN_ANALYTICS) {
                            BaseIpTokenAnalyticsScreen(
                                onNavigateBack = { navigateToRoute(AnikaRoutes.ROUTE_UNIVERSAL_ASSET_CENTER) },
                                onInspectContract = { navigateToRoute(AnikaRoutes.ROUTE_ENGINEERING_LAB) },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_SETTLEMENT_LOG) {
                            LiveMainnetSettlementLogScreen(
                                onNavigateBack = { navigateToRoute(AnikaRoutes.ROUTE_APP_LAUNCHER) },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_UNIVERSAL_AD_OPS) {
                            UniversalAdvertisingOpsScreen(
                                viewModel = viewModel,
                                onNavigateBack = { navigateToRoute(AnikaRoutes.ROUTE_APP_LAUNCHER) },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_FIN_OS) {
                            val finOsState by viewModel.finOsState.collectAsStateWithLifecycle()
                            AnikaFinOsScreen(
                                state = finOsState,
                                onSelectTab = viewModel::selectFinOsTab,
                                onRefreshSeed = viewModel::initializeFinOs,
                                onDismissBanner = viewModel::dismissFinOsBanner,
                                onNavigateBack = { navigateToRoute(AnikaRoutes.ROUTE_APP_LAUNCHER) },
                                onOpenUccConnect = { navigateToRoute(AnikaRoutes.ROUTE_UNIVERSAL_CONNECT) },
                                onOpenUniversalAssets = { navigateToRoute(AnikaRoutes.ROUTE_UNIVERSAL_ASSET_CENTER) },
                                onOpenSettlementLog = { navigateToRoute(AnikaRoutes.ROUTE_SETTLEMENT_LOG) },
                                onOpenBusinessOps = { navigateToRoute(AnikaRoutes.ROUTE_MUSE_BUSINESS_OPS) },
                                onCreateEntity = viewModel::createFinOsEntity,
                                onExecuteTreasuryTransfer = viewModel::executeFinOsTreasuryTransfer,
                                onCreateCustomer = viewModel::createFinOsCustomer,
                                onRecordUsageAndSettle = viewModel::recordFinOsUsageAndSettleInvoice,
                                onRecognizeDeferred = viewModel::recognizeFinOsDeferredRevenue,
                                onRefundInvoice = viewModel::refundFinOsInvoice,
                                onExecutePayment = viewModel::executeFinOsPayment,
                                onReconcileTx = viewModel::reconcileFinOsTransaction,
                                onRecoverTx = viewModel::recoverFinOsTransaction,
                                onTokenizeIp = viewModel::tokenizeFinOsIpCollateral,
                                onPledgeCollateral = viewModel::pledgeFinOsCollateral,
                                onLinkUccFiling = viewModel::linkUccFilingToFinOsCollateral,
                                onReleaseCollateral = viewModel::releaseFinOsCollateral,
                                onCreateCapitalAssessment = viewModel::createFinOsCapitalAssessment,
                                onApproveCapitalFacility = viewModel::approveFinOsCapitalFacility,
                                onDisburseCapitalFacility = viewModel::disburseFinOsCapitalFacility,
                                onRepayCapitalFacility = viewModel::repayFinOsCapitalFacility,
                                onCreateGarciaRoyalty = viewModel::createAndPayGarciaRoyalty,
                                onPayGarciaRoyalty = viewModel::payGarciaSoundsRoyaltyStatement,
                                onOpenVideoProductionMaker = { navigateToRoute(AnikaRoutes.ROUTE_VIDEO_PRODUCTION) },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_BASE_TOKENIZATION_CONTRACTS) {
                            val baseTokenState by viewModel.baseTokenizationState.collectAsStateWithLifecycle()
                            BaseTokenizationAndContractManagementScreen(
                                state = baseTokenState,
                                onSelectTab = viewModel::selectBaseTokenizationTab,
                                onDismissBanner = viewModel::dismissBaseTokenizationBanner,
                                onNavigateBack = { navigateToRoute(AnikaRoutes.ROUTE_APP_LAUNCHER) },
                                onTokenizeAsset = viewModel::tokenizeAssetOnBase,
                                onGenerateContract = viewModel::generateBaseSmartContract,
                                onRunElevenGateLab = viewModel::runElevenGateLabOnBaseContract,
                                onDeployContract = viewModel::deploySmartContractToBase,
                                onUpdateContractOperation = viewModel::updateSmartContractOperation,
                            )
                        }
                        composable(AnikaRoutes.ROUTE_COMMERCE_TRADING_CARDS) {
                            val commerceState by viewModel.commerceCardsState.collectAsStateWithLifecycle()
                            AnikaCommerceAndTradingCardsScreen(
                                state = commerceState,
                                onSelectTab = viewModel::selectCommerceTab,
                                onDismissBanner = viewModel::dismissCommerceBanner,
                                onNavigateBack = { navigateToRoute(AnikaRoutes.ROUTE_APP_LAUNCHER) },
                                onSyncChannel = viewModel::syncCommerceChannel,
                                onMintCard = viewModel::mintAnikaTradingCard,
                                onOptimizeRetail = viewModel::optimizeRetailReadiness,
                                onSelectBattleMatchup = viewModel::selectBattleMatchup,
                                onStartBattleWithCard = viewModel::startBattleWithCard,
                                onSwapBattleSides = viewModel::swapBattleSides,
                                onExecuteBattleMove = viewModel::executeBattleMove,
                                onResetBattle = viewModel::resetTcgBattle,
                            )
                        }
                        composable(AnikaRoutes.ROUTE_GOOGLE_SPONSORSHIP) {
                            val googleSponsorshipState by viewModel.googleSponsorshipState.collectAsStateWithLifecycle()
                            AnikaGoogleSponsorshipScreen(
                                state = googleSponsorshipState,
                                onSelectTab = viewModel::selectGoogleSponsorshipTab,
                                onDismissBanner = viewModel::dismissGoogleSponsorshipBanner,
                                onNavigateBack = { navigateToRoute(AnikaRoutes.ROUTE_APP_LAUNCHER) },
                                onSubmitApplication = viewModel::submitGoogleSponsorshipApplication,
                                onGeneratePitch = viewModel::generateGoogleSponsorshipPitch,
                            )
                        }
                        composable(AnikaRoutes.ROUTE_CONSUMER_INTEGRITY_AUDIT) {
                            val integrityState by viewModel.consumerIntegrityState.collectAsStateWithLifecycle()
                            ConsumerIntegrityAuditScreen(
                                state = integrityState,
                                onSelectTab = viewModel::selectConsumerIntegrityTab,
                                onDismissBanner = viewModel::dismissConsumerIntegrityBanner,
                                onNavigateBack = { navigateToRoute(AnikaRoutes.ROUTE_APP_LAUNCHER) },
                                onCycleConductStatus = viewModel::cycleConductCheckStatus,
                                onAddConductCheck = viewModel::addCustomConductCheck,
                                onRecordExhibit = viewModel::recordEvidentiaryExhibit,
                                onScanForVcViolations = viewModel::scanForVcViolations,
                                onLogManualVcViolation = viewModel::logManualVcViolation,
                                onToggleRemediationControl = viewModel::toggleRemediationControl,
                                onFormatThreeStateResponse = viewModel::formatLiteralThreeStateResponse,
                            )
                        }
                        composable(AnikaRoutes.ROUTE_CONSTITUTIONAL_AUDIT_LOG) {
                            ConstitutionalAuditLogScreen(
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_OFFICIAL_WEBSITE_HUB) {
                            OfficialWebsiteHubScreen(
                                onNavigateBack = { navController.popBackStack() },
                                onOpenRoute = navigateToRoute,
                            )
                        }
                        composable(AnikaRoutes.ROUTE_BANK_COMPLIANCE_AUDIT) {
                            BankComplianceAuditScreen(
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_CHILD_PROTECTION_COMPLIANCE) {
                            ChildProtectionComplianceScreen(
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_CIVIC_OVERSIGHT_PLATFORM) {
                            CivicOversightPlatformScreen(
                                onNavigateBack = { navController.popBackStack() },
                                onOpenRoute = navigateToRoute,
                            )
                        }
                        composable(AnikaRoutes.ROUTE_CONSTITUTIONAL_OFFICIAL_RULES) {
                            ConstitutionalOfficialRulesScreen(
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_UCC_CORPORATE_REGISTRY) {
                            UccCorporateRegistrySearchScreen(
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_CONTRACT_WRITER_TOOLSUITE) {
                            ContractWriterToolsuiteScreen(
                                onNavigateBack = { navController.popBackStack() },
                                onWriteLedgerEntry = viewModel::recordLedgerAuditEntry,
                            )
                        }
                        composable(AnikaRoutes.ROUTE_GOV_SPEND_REGULATION) {
                            GovSpendRegulationScreen(
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                        composable(AnikaRoutes.ROUTE_LAWYER_TOOLS) {
                            LawyerToolsScreen(
                                onNavigateBack = { navController.popBackStack() },
                                onOpenRoute = navigateToRoute,
                            )
                        }
                        composable(AnikaRoutes.ROUTE_PLATFORM_HUB) {
                            if (platformHubContent != null) {
                                platformHubContent()
                            } else {
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = androidx.compose.ui.Alignment.Center,
                                ) {
                                    androidx.compose.foundation.layout.Column(
                                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = "IP Collateral & Token Vault",
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                        Text(
                                            text = "Inspect tokenized assets, collateral vault records, and IP ledger entries.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        androidx.compose.material3.Button(
                                            onClick = { navigateToRoute(AnikaRoutes.ROUTE_WORLDS_IP) },
                                        ) {
                                            Text("Open Worlds & IP Vault")
                                        }
                                    }
                                }
                            }
                        }
                    }
                        }
                    }
                }

                if (showConfigureMeshDialog) {
                    ConfigureMeshKeysDialog(
                        currentConfig = meshConfig,
                        onDismiss = activeMeshViewModel::dismissConfigureMeshDialog,
                        onSave = { nodeId, customRpc, key ->
                            activeMeshViewModel.saveMeshAndKeys(
                                context = context,
                                nodeId = nodeId,
                                customRpcUrl = customRpc,
                                etherscanApiKeyInput = key,
                            )
                        },
                    )
                }

                if (uiState.showQrSheet) {
                    QrCodeCardSheet(
                        selectedTarget = uiState.selectedQrTarget,
                        onSelectTarget = viewModel::selectQrTarget,
                        onDismiss = viewModel::closeQrCard,
                        onCopied = viewModel::notifyMessage,
                    )
                }

                uiState.inspectedLink?.let { link ->
                    LinkDetailBottomSheet(
                        link = link,
                        onDismiss = viewModel::closeInspector,
                        onOpenUrl = { url ->
                            viewModel.closeInspector()
                            openExternalUrl(context, url) { err -> viewModel.notifyMessage(err) }
                        },
                        onCopyUrl = { url ->
                            copyToClipboard(context, link.title, url)
                            viewModel.notifyMessage("Copied ${link.title} URL")
                        },
                    )
                }

                uiState.editingLink?.let { editing ->
                    LinkEditorDialog(
                        initialLink = editing,
                        isCreatingNew = uiState.isCreatingNewLink,
                        onDismiss = viewModel::dismissLinkEditor,
                        onSave = viewModel::saveLink,
                    )
                }
            }
        }
    }
}
