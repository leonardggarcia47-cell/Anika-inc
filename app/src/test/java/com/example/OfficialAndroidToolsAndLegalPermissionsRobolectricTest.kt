package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.androidtools.OfficialAndroidSuiteEngine
import com.example.ipexchange.PublicConstitutionalIpExchangeEngine
import com.example.legalai.FilingPacketInput
import com.example.legalai.FilingPacketType
import com.example.legalai.LawyerFilingAndCaseLawAiEngine
import com.example.permissionsbridge.AnikaPermissionsOccPlayContractsEngine
import com.example.permissionsbridge.PermissionGrantType
import com.example.permissionsbridge.WritingPermissionInput
import com.example.ui.components.AnikaPermissionsOccPlayContractsSection
import com.example.ui.components.OfficialAndroidSuiteSection
import com.example.ui.theme.AnikaTheme
import org.json.JSONObject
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
class OfficialAndroidToolsAndLegalPermissionsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        listOf(
            "anika_public_ip_exchange_v1",
            "anika_const_token_banking_v1",
            "anika_permissions_occ_play_v1",
            "anika_legal_ai_filing_v1",
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun legalCapabilityPermissions_validatesConfidentialityAndChain() {
        val legalTypes = PermissionGrantType.entries.filter { it.isLegalCapability }
        assertEquals(6, legalTypes.size)

        val (validAuth, _) = AnikaPermissionsOccPlayContractsEngine.createWritingPermission(
            context = context,
            input = WritingPermissionInput(
                workTitle = "Legal AI Research — Civil Rights Intake",
                grantorName = "Client / Anika Inc.",
                granteeName = "Retained Counsel",
                grantType = PermissionGrantType.LEGAL_AI_DATA_AUTH,
                territory = "Federal / W.D. Wash.",
                termYears = 2,
                feeOrRoyaltySummary = "Per Engagement Letter",
                hasIntentToSign = true,
                hasLogicalAssociation = true,
                isRetrievableByParties = true,
                includesGoodwill = false,
                hasConfidentialityReview = true,
            ),
        )
        assertTrue(validAuth.statutoryCompliant)
        assertTrue(validAuth.documentText.contains("LEGAL CAPABILITY WRITTEN AUTHORIZATION"))
        assertTrue(validAuth.documentText.contains("Formal Op. 512"))
        assertFalse(validAuth.documentText.contains("sovereign", ignoreCase = true))

        val (missingConf, _) = AnikaPermissionsOccPlayContractsEngine.createWritingPermission(
            context = context,
            input = WritingPermissionInput(
                workTitle = "CM/ECF Draft Filing Submission",
                grantorName = "Client",
                granteeName = "Counsel of Record",
                grantType = PermissionGrantType.EFILING_SIGNER_AUTHORIZATION,
                territory = "U.S. District Court",
                termYears = 1,
                feeOrRoyaltySummary = "Authorization Only",
                hasIntentToSign = true,
                hasLogicalAssociation = true,
                isRetrievableByParties = true,
                includesGoodwill = false,
                hasConfidentialityReview = false,
            ),
        )
        assertFalse(missingConf.statutoryCompliant)
        assertTrue(missingConf.complianceNotes.contains("Rule 1.6"))

        val permChain = AnikaPermissionsOccPlayContractsEngine.verifyPermissionsChain(context)
        assertTrue(permChain.isIntact)
        assertEquals(2, permChain.totalRecords)
    }

    @Test
    fun officialAndroidSuiteEngine_collectsDiagnosticsAndAuditsAllFiveLedgers() {
        // Seed one record across multiple modules
        PublicConstitutionalIpExchangeEngine.executeExchangeTransfer(
            context = context,
            listingId = PublicConstitutionalIpExchangeEngine.defaultPublicListings().first().listingId,
            buyerName = "Test Licensee",
        )
        AnikaPermissionsOccPlayContractsEngine.createWritingPermission(
            context = context,
            input = WritingPermissionInput(
                workTitle = "Limited Scope Representation",
                grantorName = "Anika Inc.",
                granteeName = "Licensed Attorney",
                grantType = PermissionGrantType.ATTORNEY_CLIENT_ENGAGEMENT_AUTH,
                territory = "United States",
                termYears = 1,
                feeOrRoyaltySummary = "Flat review fee",
                hasIntentToSign = true,
                hasLogicalAssociation = true,
                isRetrievableByParties = true,
                includesGoodwill = false,
                hasConfidentialityReview = true,
            ),
        )
        LawyerFilingAndCaseLawAiEngine.createFilingPacket(
            context = context,
            input = FilingPacketInput(
                packetType = FilingPacketType.CIVIL_RIGHTS_1983_COMPLAINT,
                courtName = "U.S. District Court",
                caseNumber = "2:26-CV-999",
                plaintiffOrMovant = "Plaintiff",
                defendantOrRespondent = "Defendant",
                filingTitle = "Draft Complaint",
                factualSummary = "Summary",
                reliefRequested = "Relief",
                citedAuthorities = "42 U.S.C. § 1983",
                attorneyOrFilerName = "Counsel",
            ),
        )

        val report = OfficialAndroidSuiteEngine.runFullSuiteAudit(context)
        assertEquals(BuildConfig.APPLICATION_ID, report.diagnostics.applicationId)
        assertEquals(BuildConfig.VERSION_NAME, report.diagnostics.versionName)
        assertEquals(23, report.ledgers.size)
        assertTrue(report.allChainsIntact)
        assertEquals(3, report.totalAuditedRecords)
        assertEquals(28, report.legalDictionaryCount)
        assertEquals(25, report.landmarkCasesCount)
        assertEquals(6, report.publicSkillsCount)
        assertEquals(64, report.reportSha256.length)

        val json = JSONObject(report.exportJson)
        assertTrue(json.getBoolean("allChainsIntact"))
        assertEquals(23, json.getJSONArray("ledgers").length())
        assertEquals(report.reportSha256, json.getString("auditSha256"))
        assertFalse(report.exportJson.contains("sovereign", ignoreCase = true))
        assertTrue(OfficialAndroidSuiteEngine.officialAndroidDocs.all { it.url.startsWith("https://") })
    }

    @Test
    fun officialAndroidSuiteSection_rendersAndAudits() {
        composeRule.setContent {
            AnikaTheme {
                OfficialAndroidSuiteSection(
                    onCopyText = { _, _ -> },
                    onSelectDomainTab = {},
                )
            }
        }

        composeRule.onNodeWithTag("official_android_suite_section")
            .assertIsDisplayed()
            .performScrollToNode(hasTestTag("btn_oas_run_audit"))
        composeRule.onNodeWithTag("btn_oas_run_audit").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun permissionsSection_showsLegalCapabilitiesFilter() {
        composeRule.setContent {
            AnikaTheme {
                AnikaPermissionsOccPlayContractsSection(
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("chip_pop_perm_filter_legal").performClick()
        composeRule.waitForIdle()
    }
}
