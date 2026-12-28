package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AnikaSeedData
import com.example.export.ExportFormat
import com.example.export.RoyaltyProfitExportEngine
import com.example.ledger.AiStudioIpLedgerEngine
import com.example.ledger.AiStudioIpLedgerScreen
import com.example.ledger.AiStudioIpLedgerSnapshot
import com.example.ledger.AiStudioIpLedgerViewModel
import com.example.ledger.InMemoryAiStudioIpLedgerStore
import com.example.ledger.IpAssetOrigin
import com.example.ledger.IpLedgerEventType
import com.example.ledger.IpPayoutStatus
import com.example.ledger.IpValuationMethod
import com.example.ledger.PrefsAiStudioIpLedgerStore
import com.example.platform.InMemoryModulePermissionStore
import com.example.platform.ModulePermissionSnapshot
import com.example.platform.ModulePermissionState
import com.example.platform.PlatformModuleId
import com.example.tokenization.TokenizedAssetCategory
import com.example.tokenization.TokenizedAssetDraft
import com.example.tokenization.TokenizedAssetStandard
import com.example.ui.theme.AnikaTheme
import com.example.web3.IpCollateralCategory
import com.example.web3.IpCollateralWalletRecord
import com.example.web3.IpCollateralWalletStatus
import com.example.web3.IpTokenStandard
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class AiStudioIpLedgerRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun defaultSeed_containsGenuineAiStudioIpWithZeroFakePayouts() {
        val seeds = AiStudioIpLedgerEngine.defaultAiStudioIpEntries()
        assertEquals(9, seeds.size)
        val snap = AiStudioIpLedgerSnapshot(entries = seeds, events = emptyList())
        assertEquals(1_750_000.0, snap.totalValuationUsd, 0.0)
        assertEquals(0.0, snap.totalIncomingRoyaltiesReceivedUsd, 0.0)
        assertEquals(0.0, snap.totalCreatorPaidOutUsd, 0.0)
        assertTrue(seeds.all { it.creatorPayoutPercent == 100.0 && it.estimatedValueUsd > 0.0 && it.provenanceSha256.startsWith("0x") })
    }

    @Test
    fun reliefFromRoyalty_computesDiscountedPvAndZeroDiscountEdge() {
        val zeroDisc = AiStudioIpLedgerEngine.calculateReliefFromRoyalty(
            annualProjectedRevenueUsd = 100_000.0,
            royaltyRatePercent = 10.0,
            discountRatePercent = 0.0,
            usefulLifeYears = 5,
        )
        assertEquals(50_000.0, zeroDisc.presentValueUsd, 0.01)
        assertEquals(25_000.0, zeroDisc.borrowingBaseUsd, 0.01)

        val disc12 = AiStudioIpLedgerEngine.calculateReliefFromRoyalty(
            annualProjectedRevenueUsd = 100_000.0,
            royaltyRatePercent = 10.0,
            discountRatePercent = 12.0,
            usefulLifeYears = 5,
        )
        // PV of $10k/yr for 5 yrs at 12% ≈ $36,047.76
        assertEquals(36_047.76, disc12.presentValueUsd, 1.0)
        assertEquals(10_000.0, disc12.annualRoyaltySavingsUsd, 0.01)
    }

    @Test
    fun workspaceSync_isIdempotentAndUpdatesChangedValuations() {
        val base = AiStudioIpLedgerEngine.defaultAiStudioIpEntries()
        val draft = TokenizedAssetDraft(
            id = "TOK-123456",
            title = "Garcia Master Track",
            category = TokenizedAssetCategory.AUDIO_MASTER,
            standard = TokenizedAssetStandard.ERC721,
            contractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            tokenId = "9",
            symbol = "GARCIA",
            ownerWallet = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            valuationUsd = 50_000.0,
            borrowingBaseUsd = 25_000.0,
            incomingRoyaltyBps = 1250,
            provenanceSha256 = "0x" + "ab".repeat(32),
            metadataJson = "{}",
            createdAtUtc = "2026-12-27T00:00:00Z",
        )
        val col = IpCollateralWalletRecord(
            id = "IPW-999999",
            title = "Base Patent Deed",
            category = IpCollateralCategory.PATENT,
            walletAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            chainId = 8453L,
            chainName = "Base Mainnet",
            contractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            tokenStandard = IpTokenStandard.ERC721,
            tokenId = "1",
            symbol = "PAT",
            decimals = 0,
            valuationUsd = 20_000.0,
            advanceRatePercent = 50,
            borrowingBaseUsd = 10_000.0,
            status = IpCollateralWalletStatus.STAGED_LOCAL,
            updatedAtUtc = "2026-12-27T00:00:00Z",
        )

        val (first, count1) = AiStudioIpLedgerEngine.syncWorkspaceAssets(base, listOf(draft), listOf(col))
        assertEquals(2, count1)
        assertEquals(base.size + 2, first.size)

        val (second, count2) = AiStudioIpLedgerEngine.syncWorkspaceAssets(first, listOf(draft), listOf(col))
        assertEquals(0, count2)
        assertEquals(first.size, second.size)

        val updatedDraft = draft.copy(valuationUsd = 75_000.0)
        val (third, count3) = AiStudioIpLedgerEngine.syncWorkspaceAssets(second, listOf(updatedDraft), listOf(col))
        assertEquals(1, count3)
        assertEquals(75_000.0, third.first { it.linkedSourceId == "TOK:TOK-123456" }.estimatedValueUsd, 0.01)
    }

    @Test
    fun hashChain_verifiesValidEventsAndDetectsTampering() {
        val entry = AiStudioIpLedgerEngine.defaultAiStudioIpEntries().first()
        var events = AiStudioIpLedgerEngine.appendEvent(
            existingEvents = emptyList(),
            entry = entry,
            counterparty = "Partner Alpha",
            eventType = IpLedgerEventType.ROYALTY_ACCRUED,
            grossBaseUsd = 10_000.0,
            royaltyRatePercent = 10.0,
            status = IpPayoutStatus.PENDING_PARTNER,
        )
        events = AiStudioIpLedgerEngine.appendEvent(
            existingEvents = events,
            entry = entry,
            counterparty = "Partner Alpha",
            eventType = IpLedgerEventType.PARTNER_PAYOUT_RECEIVED,
            grossBaseUsd = 10_000.0,
            royaltyRatePercent = 10.0,
            status = IpPayoutStatus.RECEIVED_ONCHAIN,
            txOrInvoiceRef = "0x" + "12".repeat(32),
        )
        val (valid, broken) = AiStudioIpLedgerEngine.verifyChainIntegrity(events)
        assertTrue(valid)
        assertEquals(null, broken)

        val tampered = events.toMutableList().apply {
            this[0] = this[0].copy(incomingRoyaltyUsd = 99_999.0)
        }
        val (tamperValid, tamperBroken) = AiStudioIpLedgerEngine.verifyChainIntegrity(tampered)
        assertFalse(tamperValid)
        assertEquals(events[0].id, tamperBroken)
    }

    @Test
    fun prefsStoreAndExport_roundTripAndPreserveZeroCreatorPayout() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val store = PrefsAiStudioIpLedgerStore(context)
        val vm = AiStudioIpLedgerViewModel(store = store)
        vm.resetLedgerToDefaults()

        assertTrue(
            vm.addIpEntry(
                title = "Studio Audio AI Tool",
                description = "Audio IP tool",
                origin = IpAssetOrigin.SOFTWARE_TOOL,
                contractOrRef = "ANIKA-AUD-1",
                tokenStandard = "OFF-CHAIN DEED",
                valuationMethod = IpValuationMethod.COST_APPROACH,
                estimatedValueUsd = 15_000.0,
                incomingRoyaltyPercent = 8.0,
                copyrightStatus = "Trade Secret",
            ),
        )
        val addedId = vm.state.value.snapshot.entries.first().id
        assertTrue(
            vm.recordRoyaltyOrPayoutEvent(
                entryId = addedId,
                counterparty = "Licensing Co",
                eventType = IpLedgerEventType.PARTNER_PAYOUT_RECEIVED,
                grossBaseUsd = 10_000.0,
                royaltyRatePercent = 8.0,
                status = IpPayoutStatus.RECEIVED_OFFCHAIN,
            ),
        )

        val reloaded = store.load()
        assertTrue(reloaded.entries.any { it.id == addedId && it.estimatedValueUsd == 15_000.0 })
        assertEquals(800.0, reloaded.totalIncomingRoyaltiesReceivedUsd, 0.01)
        assertEquals(800.0, reloaded.totalCreatorPaidOutUsd, 0.01)

        val payload = AiStudioIpLedgerEngine.toExportPayload(reloaded)
        val csv = RoyaltyProfitExportEngine.buildDocument(payload, ExportFormat.CSV, "ip_ledger")
        val txt = RoyaltyProfitExportEngine.buildDocument(payload, ExportFormat.TXT, "ip_ledger")
        val json = RoyaltyProfitExportEngine.buildDocument(payload, ExportFormat.JSON, "ip_ledger")
        assertTrue(csv.content.contains("Studio Audio AI Tool"))
        assertTrue(txt.content.contains("VERIFIED"))
        val parsed = JSONObject(json.content)
        assertEquals(800.0, parsed.getJSONObject("totals").getDouble("totalIncomingRoyaltiesUsd"), 0.01)
        assertEquals(800.0, parsed.getJSONObject("totals").getDouble("totalCreatorPaidOutUsd"), 0.01)
    }

    @Test
    fun viewModel_enforcesModulePermissionGating() {
        val lockedPerms = InMemoryModulePermissionStore(
            ModulePermissionSnapshot(
                autoActivateOnLaunch = false,
                permissions = PlatformModuleId.entries.map {
                    if (it == PlatformModuleId.TOKENIZE) ModulePermissionState(it, canRead = true, canWrite = false)
                    else ModulePermissionState(it, canRead = true, canWrite = true)
                },
            ),
        )
        val lockedVm = AiStudioIpLedgerViewModel(
            store = InMemoryAiStudioIpLedgerStore(),
            modulePermissionStore = lockedPerms,
        )
        val blocked = lockedVm.addIpEntry(
            title = "Blocked IP",
            description = "",
            origin = IpAssetOrigin.AI_STUDIO_APP,
            contractOrRef = "",
            tokenStandard = "OFF-CHAIN DEED",
            valuationMethod = IpValuationMethod.OWNER_DECLARED,
            estimatedValueUsd = 100.0,
            incomingRoyaltyPercent = 5.0,
            copyrightStatus = "Trade Secret",
        )
        assertFalse(blocked)
        assertNotNull(lockedVm.state.value.errorMessage)
    }

    @Test
    fun ledgerUi_registersIpValuesItAndLogsRoyaltyPayout() {
        val vm = AiStudioIpLedgerViewModel(
            store = InMemoryAiStudioIpLedgerStore(),
            modulePermissionStore = InMemoryModulePermissionStore(),
        )
        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                AiStudioIpLedgerScreen(
                    viewModel = vm,
                    tokenDrafts = emptyList(),
                    collateralRecords = emptyList(),
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithTag("ip_ledger_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("ip_ledger_chain_badge").assertIsDisplayed()

        composeRule.onNodeWithTag("ip_ledger_list").performScrollToNode(hasTestTag("ip_ledger_add_title_input"))
        composeRule.onNodeWithTag("ip_ledger_add_title_input").performClick().performTextReplacement("Anika Synth Engine")
        composeRule.onNodeWithTag("ip_ledger_list").performScrollToNode(hasTestTag("ip_ledger_add_value_input"))
        composeRule.onNodeWithTag("ip_ledger_add_value_input").performClick().performTextReplacement("12000")
        composeRule.onNodeWithTag("ip_ledger_list").performScrollToNode(hasTestTag("ip_ledger_add_btn"))
        composeRule.onNodeWithTag("ip_ledger_add_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("Anika Synth Engine", vm.state.value.snapshot.entries.first().title)

        composeRule.onNodeWithTag("ip_ledger_tab_VALUATIONS").performScrollTo().performClick()
        composeRule.onNodeWithTag("ip_ledger_list").performScrollToNode(hasTestTag("ip_rfr_apply_btn"))
        composeRule.onNodeWithTag("ip_rfr_apply_btn").performClick()
        composeRule.onNodeWithTag("ip_ledger_list").performScrollToNode(hasTestTag("ip_rfr_output"))
        composeRule.onNodeWithTag("ip_rfr_output").assertIsDisplayed()

        composeRule.onNodeWithTag("ip_ledger_tab_PAYOUTS").performScrollTo().performClick()
        composeRule.onNodeWithTag("ip_ledger_list").performScrollToNode(hasTestTag("ip_event_counterparty_input"))
        composeRule.onNodeWithTag("ip_event_counterparty_input").performTextReplacement("Test Licensee")
        composeRule.onNodeWithTag("ip_ledger_list").performScrollToNode(hasTestTag("ip_event_record_btn"))
        composeRule.onNodeWithTag("ip_event_record_btn").performClick()
        assertEquals(2, vm.state.value.snapshot.events.size)
        assertTrue(vm.state.value.chainIntegrityValid)

        composeRule.onNodeWithTag("ip_ledger_tab_EXPORT").performScrollTo().performClick()
        composeRule.onNodeWithTag("ip_ledger_list").performScrollToNode(hasTestTag("ip_ledger_export_card"))
        composeRule.onNodeWithTag("ip_ledger_export_card").assertIsDisplayed()
    }
}
