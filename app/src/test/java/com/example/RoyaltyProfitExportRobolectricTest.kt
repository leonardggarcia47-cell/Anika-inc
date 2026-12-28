package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.casino.CasinoAppScreen
import com.example.casino.CasinoViewModel
import com.example.casino.InMemoryCasinoChipStore
import com.example.casino.PersistedCasinoProfile
import com.example.casino.PrefsCasinoChipStore
import com.example.data.model.FinOsRoyaltyStatementEntity
import com.example.export.ExportFormat
import com.example.export.ProfitLogEntry
import com.example.export.RoyaltyProfitExportCard
import com.example.export.RoyaltyProfitExportEngine
import com.example.export.RoyaltyProfitExportPayload
import com.example.export.RoyaltySplitLogEntry
import com.example.finos.FinOsFinancialStatements
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class RoyaltyProfitExportRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun samplePayload() = RoyaltyProfitExportPayload(
        reportTitle = "Q4 Royalty & Profit Summary",
        generatedAtUtc = "2026-12-18T18:30:00Z",
        profitUnitLabel = "USD",
        totalGrossRevenueUsd = 1000.0,
        totalIncomingRoyaltiesUsd = 185.0,
        totalCreatorPaidOutUsd = 0.0,
        totalProfitAmount = 185.0,
        totalLossAmount = 0.0,
        netProfitAmount = 185.0,
        royaltyLogs = listOf(
            RoyaltySplitLogEntry(
                id = "ROY-1",
                timestampUtc = "2026-12-18T18:00:00Z",
                partnerName = "Partner, \"Alpha\" Inc",
                agreementRef = "AGR-101",
                assetOrScope = "Sound Catalog Master",
                grossBaseUsd = 1000.0,
                royaltyRatePercent = 18.5,
                incomingRoyaltyUsd = 185.0,
                creatorPaidOutUsd = 0.0,
                status = "INCOMING_LOGGED",
                notes = "Incoming only",
            ),
        ),
        profitLogs = listOf(
            ProfitLogEntry(
                id = "PRF-1",
                timestampUtc = "2026-12-18T18:10:00Z",
                source = "Sync License",
                unitLabel = "USD",
                stakeOrCost = 0.0,
                payoutOrRevenue = 185.0,
                netProfit = 185.0,
                status = "SETTLED_LOCAL",
            ),
        ),
    )

    @Test
    fun `csv export escapes commas and quotes and preserves zero creator payout`() {
        val doc = RoyaltyProfitExportEngine.buildDocument(samplePayload(), ExportFormat.CSV, "my_report")
        assertTrue(doc.fileName.startsWith("my_report_"))
        assertTrue(doc.fileName.endsWith(".csv"))
        assertTrue(doc.content.contains("\"Partner, \"\"Alpha\"\" Inc\""))
        assertTrue(doc.content.contains("ROYALTY_SPLIT,ROY-1"))
        assertTrue(doc.content.contains("PROFIT_RECORD,PRF-1"))
        assertTrue(doc.content.contains("SUMMARY_TOTALS,TOTAL"))
        assertTrue(doc.content.contains(",185.00,0.00,185.00,"))
    }

    @Test
    fun `text summary and json exports contain totals logs and disclosure`() {
        val txtDoc = RoyaltyProfitExportEngine.buildDocument(samplePayload(), ExportFormat.TXT)
        assertTrue(txtDoc.fileName.endsWith(".txt"))
        assertTrue(txtDoc.content.contains("Q4 ROYALTY & PROFIT SUMMARY"))
        assertTrue(txtDoc.content.contains("Creator Paid Out (USD):        $0.00 (0.0%)"))
        assertTrue(txtDoc.content.contains("Incoming Royalties Owed (USD): $185.00"))
        assertTrue(txtDoc.content.contains("TRANSPARENCY DISCLOSURE"))

        val jsonDoc = RoyaltyProfitExportEngine.buildDocument(samplePayload(), ExportFormat.JSON)
        assertTrue(jsonDoc.fileName.endsWith(".json"))
        val parsed = JSONObject(jsonDoc.content)
        assertEquals("anika.royalty_profit_summary.v1", parsed.getString("schema"))
        assertEquals(185.0, parsed.getJSONObject("totals").getDouble("totalIncomingRoyaltiesUsd"), 0.001)
        assertEquals(0.0, parsed.getJSONObject("totals").getDouble("totalCreatorPaidOutUsd"), 0.001)
        assertEquals(1, parsed.getJSONArray("royaltySplitLogs").length())
        assertEquals(1, parsed.getJSONArray("profitRecords").length())
    }

    @Test
    fun `finOs payload builder maps collected royalties as incoming to creator`() {
        val stmts = FinOsFinancialStatements(
            recognizedRevenueCents = 500_00L,
            royaltyRevenueCollectedCents = 250_00L,
            refundExpenseCents = 50_00L,
            isTrialBalanceBalanced = true,
        )
        val royalty = FinOsRoyaltyStatementEntity(
            statementId = "ROY-GS-1",
            entityId = "ENT-GARCIA-SOUNDS",
            musicOrIpAssetId = "music-1",
            assetTitle = "West Coast Master",
            licenseeName = "Broadcast Co",
            agreementRef = "SYNC-1",
            meteredUsageCount = 1000L,
            grossRevenueCents = 1000_00L,
            royaltyRateBps = 2500,
            payableRoyaltyCents = 250_00L,
            payoutStatus = "PAID",
            periodLabel = "2026-Q4",
            updatedAtUtc = "2026-12-18T18:00:00Z",
            updatedAtEpochMs = 1L,
        )
        val payload = RoyaltyProfitExportEngine.fromFinOs(stmts, listOf(royalty))
        assertEquals(250.0, payload.totalIncomingRoyaltiesUsd, 0.001)
        assertEquals(0.0, payload.totalCreatorPaidOutUsd, 0.001)
        assertEquals(700.0, payload.netProfitAmount, 0.001) // 500 + 250 - 50
        assertEquals("COLLECTED_LOCAL", payload.royaltyLogs.first().status)
    }

    @Test
    fun `casino viewmodel logs rounds and persists royalty splits across prefs reload`() = runTest(testDispatcher) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsStore = PrefsCasinoChipStore(context)
        val vm = CasinoViewModel(chipStore = prefsStore, random = Random(99), animStepMs = 0L)

        vm.clearExportLogs()
        assertFalse(vm.addRoyaltySplitLog("", "Scope", 100.0, 10.0))
        assertTrue(vm.addRoyaltySplitLog("Cascade Sync", "Audio Master", 1000.0, 20.0, "Q4 Split"))

        vm.setBet(25L)
        vm.spinSlots()
        advanceUntilIdle()

        assertEquals(1, vm.state.value.royaltyLogs.size)
        assertEquals(200.0, vm.state.value.royaltyLogs.first().incomingRoyaltyUsd, 0.001)
        assertEquals(0.0, vm.state.value.royaltyLogs.first().creatorPaidOutUsd, 0.001)
        assertEquals(1, vm.state.value.profitLogs.size)

        val reloaded = PrefsCasinoChipStore(context).load()
        assertEquals(1, reloaded.royaltyLogs.size)
        assertEquals(1, reloaded.profitLogs.size)
    }

    @Test
    fun `export card switches formats and toggles file preview`() {
        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                RoyaltyProfitExportCard(
                    payload = samplePayload(),
                    filePrefix = "unit_test_export",
                    testTagPrefix = "test_export",
                )
            }
        }
        composeRule.onNodeWithTag("test_export_card").assertIsDisplayed()
        composeRule.onNodeWithTag("test_export_format_JSON").performClick()
        composeRule.onNodeWithTag("test_export_preview_toggle_btn").performClick()
        composeRule.onNodeWithTag("test_export_preview_panel").assertIsDisplayed()
        composeRule.onNodeWithText("Download JSON Summary").assertIsDisplayed()
    }

    @Test
    fun `cashier screen lets user add royalty split log and preview export`() {
        val store = InMemoryCasinoChipStore(PersistedCasinoProfile(chipBalance = 1_000L))
        val vm = CasinoViewModel(chipStore = store, random = Random(7), animStepMs = 0L)

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                CasinoAppScreen(viewModel = vm)
            }
        }
        composeRule.onNodeWithTag("lobby_export_summary_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("casino_records_export_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_add_royalty_log_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("royalty_log_partner_input").performScrollTo().performTextInput("Apex Licensing")
        composeRule.onNodeWithTag("royalty_log_gross_input").performScrollTo().performTextInput("500")
        composeRule.onNodeWithTag("save_royalty_log_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(1, vm.state.value.royaltyLogs.size)
        assertEquals(92.5, vm.state.value.royaltyLogs.first().incomingRoyaltyUsd, 0.001)
    }
}
