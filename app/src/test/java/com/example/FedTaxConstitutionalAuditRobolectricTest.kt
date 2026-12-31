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
import com.example.ucc.FedTaxAuditInput
import com.example.ucc.FedTaxConstitutionalAuditEngine
import com.example.ucc.FedTaxControlStatus
import com.example.ucc.FedTaxEvaluationCategory
import com.example.ui.components.FedTaxConstitutionalAuditPanel
import com.example.ui.theme.AnikaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FedTaxConstitutionalAuditRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_fed_tax_audit", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun fedTaxEngine_evaluatesExemptionApportionmentAndUccScope() {
        val packet531 = FedTaxConstitutionalAuditEngine.evaluateFedTaxAudit(
            FedTaxAuditInput(
                entityOrSubjectName = "Federal Reserve Bank of New York",
                category = FedTaxEvaluationCategory.FEDERAL_RESERVE_TAX_EXEMPTION,
                assertsFederalReserveExemptionUnder531 = true,
                assertsDirectTaxApportionmentRule = false,
                assertsSixteenthAmendmentScope = false,
                assertsUccArticle9CollateralScope = false,
                additionalContextNotes = "Checking 12 U.S.C. § 531 status.",
            ),
        )
        assertEquals("statutorily_exempt", packet531.findingStatus)
        assertTrue(packet531.analysisText.contains("12 U.S.C. § 531"))
        assertEquals(64, packet531.sha256.length)

        val packetApportionment = FedTaxConstitutionalAuditEngine.evaluateFedTaxAudit(
            FedTaxAuditInput(
                entityOrSubjectName = "Citizen Taxpayer",
                category = FedTaxEvaluationCategory.DIRECT_TAX_APPORTIONMENT,
                assertsFederalReserveExemptionUnder531 = false,
                assertsDirectTaxApportionmentRule = true,
                assertsSixteenthAmendmentScope = true,
                assertsUccArticle9CollateralScope = false,
                additionalContextNotes = "Reviewing 16th Amendment reach.",
            ),
        )
        assertTrue(packetApportionment.analysisText.contains("Article I, Section 8"))
        assertTrue(packetApportionment.analysisText.contains("16th Amendment"))

        val controls = FedTaxConstitutionalAuditEngine.loadControls(context)
        assertEquals(4, controls.size)
        val updated = FedTaxConstitutionalAuditEngine.cycleControlStatus(context, controls.first().id)
        assertEquals(FedTaxControlStatus.STATUTORY_REVIEW, updated.first().status)

        FedTaxConstitutionalAuditEngine.saveTaxPacket(context, packet531)
        assertEquals(1, FedTaxConstitutionalAuditEngine.loadTaxPackets(context).size)
    }
}

