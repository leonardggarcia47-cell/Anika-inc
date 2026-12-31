package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.bankingsai.AiBankingConnectionsEngine
import com.example.bankingsai.AiBankingRail
import com.example.ui.components.AiBankingConnectionsSection
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiBankingConnectionsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_ai_banking_connections_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun aiBankingEngine_evaluatesStressTestAndCamels() = runBlocking {
        val result = AiBankingConnectionsEngine.evaluateAiLiquidityStress(
            context = context,
            institutionName = "ANIKA Federal Trust",
            totalAssetsUsd = 200000000.0,
            tier1CapitalUsd = 30000000.0,
        )

        assertTrue(result.liquidityRatioPct > 0.0)
        assertTrue(result.camelsRatingScore in 1..5)
        assertTrue(result.aiRiskAnalysis.isNotBlank())
        assertEquals(64, result.sha256.length)
        assertFalse(result.aiRiskAnalysis.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun aiBankingEngine_computesSmartRouterDecision() {
        val decision = AiBankingConnectionsEngine.computeSmartRouterDecision(
            transferAmountUsd = 250000.0,
            urgencyHours = 1,
        )

        assertEquals(AiBankingRail.FEDNOW_INSTANT, decision.selectedRail)
        assertTrue(decision.estimatedFeeUsd > 0.0)
        assertTrue(decision.routingRationale.isNotBlank())
        assertEquals(64, decision.sha256.length)
    }

    @Test
    fun aiBankingEngine_managesDocketsAndVerifiesChain() {
        val initial = AiBankingConnectionsEngine.loadAiDockets(context)
        assertTrue(initial.isNotEmpty())

        val (docket, updated) = AiBankingConnectionsEngine.executeAiBankingDocket(
            context = context,
            title = "Fedwire Liquidity Transfer",
            rail = AiBankingRail.FEDWIRE_FUNDS,
            amountUsd = 1000000.0,
            senderName = "ANIKA Operations",
            recipientName = "Federal Reserve Bank",
        )

        assertNotNull(docket)
        assertEquals(64, docket.docketSha256.length)
        assertTrue(updated.size > initial.size)

        val chain = AiBankingConnectionsEngine.verifyAiChain(context)
        assertTrue(chain.isIntact)
        assertEquals(updated.size, chain.totalDockets)
        assertFalse(chain.message.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun aiBankingConnectionsSection_rendersAndSwitchesTabs() {
        composeRule.setContent {
            AnikaTheme {
                AiBankingConnectionsSection(
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("ai_banking_connections_section").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_ai_router").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_ai_ledger").performClick()
        composeRule.waitForIdle()
    }
}
