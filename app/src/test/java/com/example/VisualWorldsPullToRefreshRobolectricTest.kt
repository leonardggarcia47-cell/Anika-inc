package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.example.data.model.AnikaSeedData
import com.example.data.model.VisualWorldsUiState
import com.example.ui.AgentWalletUiState
import com.example.ui.EthPriceTrackerUiState
import com.example.ui.WalletVerificationUiState
import com.example.ui.components.AnimatedVisualWorldsGridSection
import com.example.ui.screens.WorldsAndIpScreen
import com.example.ui.theme.AnikaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VisualWorldsPullToRefreshRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun worldsAndIpScreen_pullToRefreshTriggersFirebaseStorageSync() {
        var syncCallCount = 0

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                WorldsAndIpScreen(
                    ledgerEntries = AnikaSeedData.initialLedgerAuditEntries,
                    verifiedAssets = AnikaSeedData.initialVerifiedAssetRecords,
                    recipeDeeds = AnikaSeedData.initialRecipeDeedRegistry,
                    ownershipAttestations = emptyList(),
                    walletState = WalletVerificationUiState(),
                    baseScanOverview = AnikaSeedData.baseScanAddressOverview,
                    baseScanSyncing = false,
                    baseScanSyncError = null,
                    selectedBaseTxFilter = "ALL",
                    ethPriceState = EthPriceTrackerUiState(),
                    ethPriceAlerts = emptyList(),
                    agentWalletState = AgentWalletUiState(),
                    agentTradeProposals = emptyList(),
                    selectedAuditRail = null,
                    selectedAuditCategory = null,
                    selectedRecipeCategory = "ALL",
                    onRefreshBaseRpc = {},
                    onSelectBaseTxFilter = {},
                    onFetchEthPrice = {},
                    onToggleAutoTrackPrice = {},
                    onUpdateCustomRpcUrl = {},
                    onAddEthPriceAlert = { _, _ -> },
                    onToggleEthPriceAlert = { _, _ -> },
                    onDeleteEthPriceAlert = {},
                    onDismissEthAlertBanner = {},
                    onToggleAgentLiveMode = {},
                    onRunTradeAgent = {},
                    onApproveTradeProposal = {},
                    onRejectTradeProposal = {},
                    onDeleteTradeProposal = {},
                    onDismissAgentError = {},
                    onSelectAuditRail = {},
                    onSelectAuditCategory = {},
                    onSelectRecipeCategory = {},
                    onImportLedgerCsv = {},
                    onToggleAssetVisibility = {},
                    onSaveAssetRecord = {},
                    onConnectCoinbaseWallet = {},
                    onDisconnectCoinbaseWallet = {},
                    onSelectVerifiableAsset = {},
                    onSignOwnershipWithWallet = {},
                    onOpenManualVerifyDialog = {},
                    onDismissManualVerifyDialog = {},
                    onVerifyManualSignature = { _, _, _ -> },
                    onDeleteAttestation = {},
                    onOpenBaseQr = {},
                    onOpenUrl = {},
                    onCopyIdentifier = { _, _ -> },
                    visualWorldsState = VisualWorldsUiState(),
                    onSyncFirebaseStorageCdn = { syncCallCount++ },
                )
            }
        }

        composeRule.onNodeWithTag("visual_worlds_pull_to_refresh").assertIsDisplayed()
        composeRule.onNodeWithTag("worlds_list").performTouchInput {
            swipeDown(startY = 120f, endY = 900f)
        }
        composeRule.waitForIdle()

        assertTrue(
            "Pulling down on Visual Worlds gallery should trigger Firebase Storage refresh",
            syncCallCount >= 1,
        )
    }

    @Test
    fun animatedVisualWorldsGrid_quickRefreshAndSyncBannerWork() {
        var syncedCount = 0
        val refreshedState = VisualWorldsUiState(
            isSyncingCdn = false,
            refreshNonce = 2,
            syncNotice = "Firebase Storage gallery refreshed (12:00:00 UTC • 6 visual worlds ready via Coil).",
        )

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    AnimatedVisualWorldsGridSection(
                        state = refreshedState,
                        onSelectFilter = {},
                        onSelectLayoutMode = {},
                        onSelectWorld = {},
                        onTogglePlay = {},
                        onChangeSpeed = {},
                        onTuneFrequency = {},
                        onSyncCdn = { syncedCount++ },
                        onAddCustomAsset = { _, _ -> },
                        onCopyText = { _, _ -> },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("visual_worlds_inline_sync_notice").assertIsDisplayed()
        composeRule.onNodeWithText("Firebase Storage gallery refreshed", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("visual_worlds_quick_refresh_btn").performClick()
        assertEquals(1, syncedCount)
    }

    @Test
    fun visualWorldsUiState_refreshNonceDefaultsZeroAndIncrements() {
        val initial = VisualWorldsUiState()
        assertEquals(0, initial.refreshNonce)
        val refreshed = initial.copy(refreshNonce = initial.refreshNonce + 1)
        assertEquals(1, refreshed.refreshNonce)
    }
}
