package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import com.example.ui.AnikaViewModel
import com.example.ui.screens.OnlineCheckoutScreen
import com.example.ui.theme.AnikaTheme
import com.example.wallet.MarketplaceUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MarketplaceAnikaInterfaceRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AnikaRepository(
            dao = database.creatorLinkDao(),
            ledgerDao = database.ledgerAuditDao(),
            verifiedAssetDao = database.verifiedAssetDao(),
            recipeDeedDao = database.recipeDeedDao(),
            ownershipAttestationDao = database.ownershipAttestationDao(),
            ethPriceAlertDao = database.ethPriceAlertDao(),
            agentTradeProposalDao = database.agentTradeProposalDao(),
            rpcNodePingDao = database.rpcNodePingDao(),
            dataRevenueDisclosureDao = database.dataRevenueDisclosureDao(),
            onchainDeploymentDao = database.onchainDeploymentDao(),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun marketplaceState_searchesAndFiltersPostedProductsAccurately() {
        val initial = MarketplaceUiState()
        assertTrue(initial.postedProducts.size >= 8)

        val feazerMatches = initial.copy(searchQuery = "feazer burn").filteredProducts()
        assertEquals(1, feazerMatches.size)
        assertEquals("prod-feazer-burn", feazerMatches.first().id)

        val stradaMatches = initial.copy(selectedSource = "Strade Base 8453").filteredProducts()
        assertTrue(stradaMatches.isNotEmpty())
        assertTrue(stradaMatches.all { it.sourceMarketplace == "Strade Base 8453" })

        val officialOnly = initial.copy(onlyAnikaOfficial = true).filteredProducts()
        assertTrue(officialOnly.isNotEmpty())
        assertTrue(officialOnly.all { it.isAnikaOfficial })

        // Verify IP-Liquidator advisory LTV caps match asset class policy
        assertEquals(40, feazerMatches.first().advisoryLtvPercent)
        assertEquals(29.0 * 0.40, feazerMatches.first().advisoryCapacityUsd, 0.001)
        assertTrue(initial.totalAdvisoryCapacityUsd > 0.0)

        // Verify Google Tech Builder registers Marketplace module
        val frontendModules = com.example.bridge.GoogleTechBuilderUiState.defaultFrontendModules()
        assertTrue(frontendModules.any { it.id == "marketplace_ui" && it.route == "online_checkout" })
    }

    @Test
    fun viewModel_postLinkQueueAndSyncWithAnikaInc() {
        val vm = AnikaViewModel(repository = repository)
        val initialSize = vm.marketplaceState.value.postedProducts.size

        // 1. Post a new marketplace product
        vm.postNewMarketplaceProduct(
            title = "Sonic 528 Hz Limited Kit",
            subtitle = "Posted stem + spatial master bundle",
            priceUsd = 64.0,
            category = "MUSIC_MASTERS",
            seller = "Anika Studio Store",
            productUrl = "https://anika-inc.example/sonic-528",
            sourceMarketplace = "Anika Store",
        )
        val posted = vm.marketplaceState.value.postedProducts.first()
        assertEquals(initialSize + 1, vm.marketplaceState.value.postedProducts.size)
        assertEquals("Sonic 528 Hz Limited Kit", posted.item.title)
        assertEquals("POSTED_LIVE", posted.postingStatus)
        assertEquals(40, posted.advisoryLtvPercent)

        // 2. Link posted product into Anika Inc Creator Hub (Room persistence)
        vm.linkMarketplaceProductToAnikaHub(posted.id)
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            runBlocking {
                database.creatorLinkDao().getAllLinksOnce()
                    .any { it.title == "Sonic 528 Hz Limited Kit" && it.badge == "MARKET" }
            }
        }
        val persistedLinks = runBlocking { database.creatorLinkDao().getAllLinksOnce() }
        assertTrue(
            "Posted product should be saved into Anika Hub creator_links",
            persistedLinks.any { it.title == "Sonic 528 Hz Limited Kit" && it.badge == "MARKET" },
        )
        assertTrue(vm.marketplaceState.value.postedProducts.first { it.id == posted.id }.isLinkedToAnikaHub)

        // 3. Stage posted product into Anika IP Vault (VerifiedAssetRecord in Room)
        vm.stageMarketplaceProductInAnikaIpLedger(posted.id)
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            runBlocking {
                database.verifiedAssetDao().observeAllVerifiedAssets().first()
                    .any { it.id == "mkt-ip-${posted.id}" && it.statusBadge == "MARKET IP" }
            }
        }
        assertTrue(vm.marketplaceState.value.postedProducts.first { it.id == posted.id }.isStagedInIpLedger)

        // 4. Queue posted product into Anika Social Follower Dashboard
        vm.queueMarketplaceProductInAnikaSocial(posted.id)
        assertTrue(
            "Posted product should appear in Social queue",
            vm.socialDashboardState.value.queueItems.any { it.title.contains("Sonic 528 Hz Limited Kit") },
        )
        assertTrue(vm.marketplaceState.value.postedProducts.first { it.id == posted.id }.isQueuedForSocial)

        // 5. Sync marketplace with Anika Inc
        vm.syncMarketplaceWithAnikaInc()
        val syncSummary = vm.marketplaceState.value.lastAnikaSyncSummary
        assertNotNull(syncSummary)
        assertTrue(syncSummary!!.contains("Anika Incorporated"))
        assertTrue(syncSummary.contains("leonardg.base.eth"))
        assertTrue(syncSummary.contains("IP Vault"))
    }

    @Test
    fun onlineCheckoutScreen_uiDisplaysPostedProductsAndAnikaInterfaceActions() {
        var syncedClicked = false
        var linkedProductId: String? = null
        var queuedProductId: String? = null
        var stagedIpProductId: String? = null
        var openHubClicked = false
        var openWorldsClicked = false
        var addedToCartTitle: String? = null
        var latestQuery = ""

        val uiStateHolder = androidx.compose.runtime.mutableStateOf(MarketplaceUiState())
        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                OnlineCheckoutScreen(
                    cartItems = emptyList(),
                    lastReceipt = null,
                    isProcessing = false,
                    errorMessage = null,
                    linkedWalletAddress = null,
                    ethPriceUsd = 2500.0,
                    onAddToCart = { addedToCartTitle = it.title },
                    onUpdateCartQuantity = { _, _ -> },
                    onClearCart = {},
                    onAddCustomPurchase = { _, _, _ -> },
                    onProcessCartCheckout = { _, _, _ -> },
                    onConnectWallet = {},
                    onOpenCoinbaseProfile = {},
                    onOpenExternalUrl = {},
                    onDismissError = {},
                    marketplaceState = uiStateHolder.value,
                    onSearchMarketplaceQuery = {
                        latestQuery = it
                        uiStateHolder.value = uiStateHolder.value.copy(searchQuery = it)
                    },
                    onSyncMarketplaceWithAnika = { syncedClicked = true },
                    onLinkProductToAnikaHub = { linkedProductId = it },
                    onQueueProductForSocial = { queuedProductId = it },
                    onStageProductInIpLedger = { stagedIpProductId = it },
                    onOpenAnikaHub = { openHubClicked = true },
                    onOpenWorldsAndIp = { openWorldsClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("anika_marketplace_interface_card").assertIsDisplayed()
        composeRule.onNodeWithTag("marketplace_open_anika_hub_btn").performClick()
        assertTrue(openHubClicked)
        composeRule.onNodeWithTag("marketplace_open_worlds_btn").performClick()
        assertTrue(openWorldsClicked)
        composeRule.onNodeWithTag("sync_marketplace_anika_btn").performClick()
        assertTrue(syncedClicked)

        val lazyList = composeRule.onNodeWithTag("online_checkout_screen")
        lazyList.performScrollToNode(hasTestTag("marketplace_search_input"))
        composeRule.onNodeWithTag("marketplace_search_input").performTextInput("feazer burn")
        composeRule.waitForIdle()
        assertEquals("feazer burn", latestQuery)

        lazyList.performScrollToNode(hasTestTag("marketplace_product_prod-feazer-burn"))
        composeRule.onNodeWithTag("marketplace_product_prod-feazer-burn").assertIsDisplayed()
        composeRule.onNodeWithText("feazer burn — Master & Reels Drop").assertIsDisplayed()

        lazyList.performScrollToNode(hasTestTag("link_hub_prod-feazer-burn"))
        composeRule.onNodeWithTag("link_hub_prod-feazer-burn").performClick()
        assertEquals("prod-feazer-burn", linkedProductId)

        lazyList.performScrollToNode(hasTestTag("queue_social_prod-feazer-burn"))
        composeRule.onNodeWithTag("queue_social_prod-feazer-burn").performClick()
        assertEquals("prod-feazer-burn", queuedProductId)

        lazyList.performScrollToNode(hasTestTag("stage_ip_prod-feazer-burn"))
        composeRule.onNodeWithTag("stage_ip_prod-feazer-burn").performClick()
        assertEquals("prod-feazer-burn", stagedIpProductId)

        lazyList.performScrollToNode(hasTestTag("add_cart_prod-feazer-burn"))
        composeRule.onNodeWithTag("add_cart_prod-feazer-burn").performClick()
        assertEquals("feazer burn — Master & Reels Drop", addedToCartTitle)
    }
}
