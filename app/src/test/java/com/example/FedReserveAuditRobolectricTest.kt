package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.RawHttpResponse
import com.example.finos.CamelsRatingInput
import com.example.finos.FedAuditControlStatus
import com.example.finos.FedReserveAuditEngine
import com.example.finos.ReserveSnapshotInput
import com.example.ui.components.FedReserveAuditSection
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FedReserveAuditRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    private class FakeNyFedTransport : ConnectionHttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse {
            return if (url.contains("/sofr/")) {
                RawHttpResponse(
                    code = 200,
                    body = """
                        {"refRates":[
                          {"effectiveDate":"2026-12-28","type":"SOFR","percentRate":4.20,"volumeInBillions":2910.4},
                          {"effectiveDate":"2026-12-29","type":"SOFR","percentRate":4.22,"volumeInBillions":3120.8}
                        ]}
                    """.trimIndent(),
                    latencyMs = 18L,
                )
            } else {
                RawHttpResponse(
                    code = 200,
                    body = """
                        {"refRates":[
                          {"effectiveDate":"2026-12-28","type":"EFFR","percentRate":4.18,"volumeInBillions":94.2},
                          {"effectiveDate":"2026-12-29","type":"EFFR","percentRate":4.19,"volumeInBillions":96.1}
                        ]}
                    """.trimIndent(),
                    latencyMs = 16L,
                )
            }
        }

        override suspend fun postJson(
            url: String,
            jsonBody: String,
            headers: Map<String, String>,
        ): RawHttpResponse = RawHttpResponse(code = 405, body = "", latencyMs = 1L, error = "Method Not Allowed")
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_fed_reserve_audit", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun reserveSnapshot_computesBaselRatiosPcaAndPersistsChronologically() {
        val snap1 = FedReserveAuditEngine.computeReserveSnapshot(
            ReserveSnapshotInput(
                institutionName = "Anika Member Bank",
                snapshotDateIso = "2026-12-01",
                hqlaUsd = 25_000_000.0,
                netOutflows30dUsd = 20_000_000.0,
                tier1CapitalUsd = 18_000_000.0,
                totalExposureUsd = 250_000_000.0,
                riskWeightedAssetsUsd = 150_000_000.0,
                fedReserveBalanceUsd = 19_500_000.0,
                totalDepositsUsd = 200_000_000.0,
                nonPerformingLoansUsd = 1_000_000.0,
                allowanceCreditLossUsd = 2_000_000.0,
                totalLoansUsd = 100_000_000.0,
            ),
        )
        assertEquals(125.0, snap1.lcrPct, 0.01)
        assertEquals(12.0, snap1.tier1RbcPct, 0.01)
        assertEquals(7.2, snap1.tier1LeveragePct, 0.01)
        assertEquals(9.75, snap1.reserveToDepositPct, 0.01)
        assertEquals(1.0, snap1.nplRatioPct, 0.01)
        assertEquals(200.0, snap1.aclCoveragePct, 0.01)
        assertEquals("WELL_CAPITALIZED", snap1.pcaCategory)
        assertEquals(64, snap1.sha256.length)

        val snap2 = FedReserveAuditEngine.computeReserveSnapshot(
            ReserveSnapshotInput(
                institutionName = "Anika Member Bank",
                snapshotDateIso = "2026-11-01",
                hqlaUsd = 18_000_000.0,
                netOutflows30dUsd = 20_000_000.0,
                tier1CapitalUsd = 7_500_000.0,
                totalExposureUsd = 250_000_000.0,
                riskWeightedAssetsUsd = 150_000_000.0,
                fedReserveBalanceUsd = 12_000_000.0,
                totalDepositsUsd = 200_000_000.0,
                nonPerformingLoansUsd = 2_000_000.0,
                allowanceCreditLossUsd = 1_500_000.0,
                totalLoansUsd = 100_000_000.0,
            ),
        )
        assertEquals(90.0, snap2.lcrPct, 0.01)
        assertEquals("UNDERCAPITALIZED", snap2.pcaCategory)

        FedReserveAuditEngine.saveReserveSnapshot(context, snap1)
        val sorted = FedReserveAuditEngine.saveReserveSnapshot(context, snap2)
        assertEquals(2, sorted.size)
        assertEquals("2026-11-01", sorted[0].snapshotDateIso)
        assertEquals("2026-12-01", sorted[1].snapshotDateIso)

        val remaining = FedReserveAuditEngine.deleteReserveSnapshot(context, snap2.id)
        assertEquals(1, remaining.size)
    }

    @Test
    fun camelsControlsAndDossierExport_produceValidHashedJson() {
        val strong = FedReserveAuditEngine.evaluateCamels(CamelsRatingInput(1, 1, 1, 2, 1, 1))
        assertEquals(1, strong.compositeRating)
        assertEquals("Strong", strong.designation)

        val critical = FedReserveAuditEngine.evaluateCamels(CamelsRatingInput(5, 5, 4, 5, 5, 5))
        assertEquals(5, critical.compositeRating)
        assertEquals("Critically Deficient", critical.designation)
        assertTrue(critical.supervisoryAction.contains("1831o"))

        val controls = FedReserveAuditEngine.loadControls(context)
        assertEquals(8, controls.size)
        val updated = FedReserveAuditEngine.cycleControlStatus(context, controls.first().id)
        assertEquals(FedAuditControlStatus.PASS, updated.first().status)

        val (json, sha) = FedReserveAuditEngine.exportFedAuditDossierJson(
            institutionName = "Anika Member Bank",
            snapshots = emptyList(),
            camels = strong,
            controls = updated,
        )
        assertEquals(64, sha.length)
        assertFalse(json.contains("\\/"))
        assertTrue(json.contains("anika.fed.reserve.audit/v1"))
        assertTrue(json.contains("Anika Member Bank"))
    }

    @Test
    fun nyFedMarketsApiParser_fetchesAndCachesRealShapeRates() = runBlocking {
        val result = FedReserveAuditEngine.fetchLiveNyFedRates(FakeNyFedTransport())
        assertTrue(result.ok)
        assertEquals(2, result.sofrPoints.size)
        assertEquals(2, result.effrPoints.size)
        assertEquals(4.22, result.sofrPoints.last().percentRate, 0.001)
        assertEquals(4.19, result.effrPoints.last().percentRate, 0.001)

        FedReserveAuditEngine.cacheNyFedRates(context, result.sofrPoints, result.effrPoints)
        val (cachedSofr, cachedEffr) = FedReserveAuditEngine.loadCachedNyFedRates(context)
        assertEquals(2, cachedSofr.size)
        assertEquals(2, cachedEffr.size)
    }

    @Test
    fun fedReserveAuditSection_syncsRatesSavesSnapshotAndExportsDossier() {
        var copiedLabel: String? = null

        composeRule.setContent {
            AnikaTheme {
                FedReserveAuditSection(
                    onCopyText = { label, _ -> copiedLabel = label },
                    onOpenUrl = {},
                    transport = FakeNyFedTransport(),
                )
            }
        }

        composeRule.onNodeWithTag("fed_reserve_audit_section").assertIsDisplayed()
        composeRule.onNodeWithTag("fed_sync_nyfed_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fed_status_banner").assertIsDisplayed()

        composeRule.onNodeWithTag("fed_sub_snapshot").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fed_reserve_lazy_list").performScrollToNode(hasTestTag("fed_save_snapshot_btn"))
        composeRule.onNodeWithTag("fed_save_snapshot_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("fed_sub_charts").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fed_reserve_lazy_list").performScrollToNode(hasTestTag("fed_ratios_chart_card"))
        composeRule.onNodeWithTag("fed_ratios_chart_card").assertIsDisplayed()

        composeRule.onNodeWithTag("fed_sub_audit").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fed_reserve_lazy_list").performScrollToNode(hasTestTag("fed_export_dossier_btn"))
        composeRule.onNodeWithTag("fed_export_dossier_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("fed-reserve-audit.json", copiedLabel)

        composeRule.onNodeWithTag("fed_sub_links").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fed_reserve_audit_section").assertIsDisplayed()
    }
}
