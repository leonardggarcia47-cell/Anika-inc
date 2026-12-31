package com.example

import android.content.Context
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.RawHttpResponse
import com.example.ucc.DmvConstitutionalReviewInput
import com.example.ucc.DmvControlStatus
import com.example.ucc.Ucc9CollateralType
import com.example.ucc.Ucc9LapseStatus
import com.example.ucc.UccDmvConstitutionalAuditEngine
import com.example.ui.components.UccDmvConstitutionalAuditPanel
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
class UccDmvConstitutionalAuditRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    private class FakeNhtsaTransport : ConnectionHttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse = RawHttpResponse(
            code = 200,
            body = """{"Results":[{"Make":"HONDA","Model":"Accord","ModelYear":"2003","VehicleType":"PASSENGER CAR","PlantCountry":"UNITED STATES (USA)"}]}""",
            latencyMs = 24L,
        )

        override suspend fun postJson(
            url: String,
            jsonBody: String,
            headers: Map<String, String>,
        ): RawHttpResponse = RawHttpResponse(code = 405, body = "", latencyMs = 1L, error = "Method Not Allowed")
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_ucc_dmv_constitutional_audit", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun ucc9PerfectionAudit_enforcesTitledVehicleAltAMatchAnd5YearLapse() {
        val titledVehicle = UccDmvConstitutionalAuditEngine.evaluateUcc9Perfection(
            collateralType = Ucc9CollateralType.TITLED_MOTOR_VEHICLE,
            filingDebtorName = "Jane Doe",
            driversLicenseExactName = "Jane Doe",
            filingDateIso = "2024-01-10",
            authorizedByDebtor = true,
            referenceDateIso = "2026-12-30",
        )
        assertFalse(titledVehicle.overallCompliant)
        assertTrue(titledVehicle.findings.any { it.contains("9-311(a)(2)") })

        val windowOpen = UccDmvConstitutionalAuditEngine.evaluateUcc9Perfection(
            collateralType = Ucc9CollateralType.EQUIPMENT_GENERAL_INTANGIBLES,
            filingDebtorName = "Jane A. Doe",
            driversLicenseExactName = "Jane A. Doe",
            filingDateIso = "2022-03-15",
            authorizedByDebtor = true,
            referenceDateIso = "2026-12-30",
        )
        assertTrue(windowOpen.overallCompliant)
        assertEquals(Ucc9LapseStatus.CONTINUATION_WINDOW_OPEN, windowOpen.lapseStatus)

        val mismatchAndLapsed = UccDmvConstitutionalAuditEngine.evaluateUcc9Perfection(
            collateralType = Ucc9CollateralType.EQUIPMENT_GENERAL_INTANGIBLES,
            filingDebtorName = "Jane Doe",
            driversLicenseExactName = "Jane A. Doe",
            filingDateIso = "2020-01-01",
            authorizedByDebtor = false,
            referenceDateIso = "2026-12-30",
        )
        assertFalse(mismatchAndLapsed.debtorNameMatchExact)
        assertEquals(Ucc9LapseStatus.LAPSED, mismatchAndLapsed.lapseStatus)
        assertFalse(mismatchAndLapsed.overallCompliant)
    }

    @Test
    fun vinValidatorAndNhtsaProbe_verifyCheckDigitAndDecode() = runBlocking {
        val valid = UccDmvConstitutionalAuditEngine.validateAndDecodeVin("1HGCM82633A004352")
        assertTrue(valid.isCheckDigitValid)
        assertEquals("United States", valid.regionLabel)

        val badCheck = UccDmvConstitutionalAuditEngine.validateAndDecodeVin("1HGCM82643A004352")
        assertFalse(badCheck.isCheckDigitValid)
        assertEquals('3', badCheck.expectedCheckDigit)

        val badChar = UccDmvConstitutionalAuditEngine.validateAndDecodeVin("1HGCM8263IA004352")
        assertFalse(badChar.hasValidCharacters)

        val nhtsa = UccDmvConstitutionalAuditEngine.probeNhtsaVin("1HGCM82633A004352", FakeNhtsaTransport())
        assertTrue(nhtsa.ok)
        assertEquals("HONDA", nhtsa.make)
        assertEquals("Accord", nhtsa.model)
    }

    @Test
    fun dmvChecklistAndConstitutionalReview_persistAndFlagViolations() {
        val controls = UccDmvConstitutionalAuditEngine.loadDmvControls(context)
        assertEquals(8, controls.size)
        val cycled = UccDmvConstitutionalAuditEngine.cycleDmvControlStatus(context, controls.first().id)
        assertEquals(DmvControlStatus.PASS, cycled.first().status)

        val flagged = UccDmvConstitutionalAuditEngine.evaluateConstitutionalDmvReview(
            DmvConstitutionalReviewInput(
                subjectLabel = "Suspension Without Notice",
                writtenNoticeProvided = false,
                hearingOpportunityProvided = false,
                stopHadReasonableSuspicionOrCheckpoint = false,
                dppaPermissibleUseCited = false,
                vehicleModelYear = 2020,
                odometerDisclosureProvided = false,
            ),
        )
        assertEquals("VIOLATION_FLAGGED", flagged.status)
        assertTrue(flagged.odometerRequired)
        assertTrue(flagged.packetText.contains("Bell v. Burson"))
        assertTrue(flagged.packetText.contains("Delaware v. Prouse"))
        assertEquals(64, flagged.sha256.length)

        UccDmvConstitutionalAuditEngine.saveReviewPacket(context, flagged)
        assertEquals(1, UccDmvConstitutionalAuditEngine.loadReviewPackets(context).size)
    }

    @Test
    fun uccDmvPanel_navigatesAcrossAllTabs() {
        lateinit var scrollState: androidx.compose.foundation.ScrollState
        composeRule.setContent {
            AnikaTheme {
                scrollState = rememberScrollState()
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(scrollState),
                ) {
                    UccDmvConstitutionalAuditPanel(
                        onCopyText = { _, _ -> },
                        onOpenUrl = {},
                        transport = FakeNhtsaTransport(),
                    )
                }
            }
        }

        composeRule.onNodeWithTag("ucc_dmv_audit_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("ucc9_audit_result").performScrollTo().assertIsDisplayed()

        composeRule.runOnIdle { kotlinx.coroutines.runBlocking { scrollState.scrollTo(0) } }
        composeRule.onNodeWithTag("ucc_dmv_sub_vin").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dmv_nhtsa_probe_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dmv_status_banner").performScrollTo().assertIsDisplayed()

        composeRule.runOnIdle { kotlinx.coroutines.runBlocking { scrollState.scrollTo(0) } }
        composeRule.onNodeWithTag("ucc_dmv_sub_const").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dmv_const_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dmv_status_banner").performScrollTo().assertIsDisplayed()

        composeRule.runOnIdle { kotlinx.coroutines.runBlocking { scrollState.scrollTo(0) } }
        composeRule.onNodeWithTag("ucc_dmv_sub_links").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ucc_dmv_audit_panel").assertIsDisplayed()
    }
}
