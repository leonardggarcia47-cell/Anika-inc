package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.charter.FinancialCharterEngine
import com.example.charter.GoogleCloudIntegrationTier
import com.example.charter.InstitutionCharterType
import com.example.ui.components.FinancialCharterSection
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
class FinancialCharterRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_financial_charter_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun financialCharterEngine_evaluatesCharterAndCapital() = runBlocking {
        val (packet, updated) = FinancialCharterEngine.submitAndEvaluateCharter(
            context = context,
            institutionName = "ANIKA National Bank N.A.",
            charterType = InstitutionCharterType.OCC_NATIONAL_BANK,
            proposedCapitalUsd = 40000000.0,
            gcpTier = GoogleCloudIntegrationTier.ENTERPRISE_HIGH_AVAILABILITY,
        )

        assertNotNull(packet)
        assertEquals(40000000.0, packet.proposedCapitalUsd, 0.001)
        assertEquals(2400000.0, packet.fedReserveStockSubscriptionUsd, 0.001) // 6% under 12 U.S.C. § 287
        assertTrue(packet.aiComplianceSummary.isNotBlank())
        assertEquals(64, packet.packetSha256.length)
        assertFalse(packet.aiComplianceSummary.contains("sovereign", ignoreCase = true))
        assertTrue(updated.size > 1)
    }

    @Test
    fun financialCharterEngine_verifiesCryptographicChain() = runBlocking {
        val initial = FinancialCharterEngine.loadCharterPackets(context)
        assertTrue(initial.isNotEmpty())

        FinancialCharterEngine.submitAndEvaluateCharter(
            context = context,
            institutionName = "ANIKA Federal Reserve Member Trust",
            charterType = InstitutionCharterType.FED_STATE_MEMBER_BANK,
            proposedCapitalUsd = 20000000.0,
            gcpTier = GoogleCloudIntegrationTier.FIREBASE_AI_ATTESTED,
        )

        val chain = FinancialCharterEngine.verifyCharterChain(context)
        assertTrue(chain.isIntact)
        assertEquals(2, chain.totalPackets)
        assertFalse(chain.message.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun financialCharterSection_rendersAndSwitchesTabs() {
        composeRule.setContent {
            AnikaTheme {
                FinancialCharterSection(
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("financial_charter_section").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_charter_cloud").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_charter_ledger").performClick()
        composeRule.waitForIdle()
    }
}
