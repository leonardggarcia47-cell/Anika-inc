package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import com.example.ucc.CheckStatus
import com.example.ucc.ComplianceGrade
import com.example.ucc.ComplianceSubject
import com.example.ucc.RegistrySource
import com.example.ucc.UccCorporateRegistrySearchEngine
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.UccCorporateRegistrySearchScreen
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UccCorporateRegistrySearchRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeUccRegistryTransport : UccHttpTransport {
        override suspend fun post(
            url: String,
            body: String,
            contentType: String,
            headers: Map<String, String>,
        ): UccHttpResponse = error("POST not expected")

        override suspend fun get(url: String, headers: Map<String, String>): UccHttpResponse {
            return when {
                url.contains("wffy-3uut.json") -> {
                    // Colorado SOS UCC Filings
                    val body = """
                    [
                      {
                        "fileid": "2024-UCC-998877",
                        "debtorname": "DENVER APEX LOGISTICS LLC",
                        "securedpartyname": "ROCKY MOUNTAIN CAPITAL CORP",
                        "filingdate": "2024-06-20",
                        "status": "ACTIVE UCC-1",
                        "collateral": "All commercial fleet vehicles, accounts, and equipment."
                      }
                    ]
                    """.trimIndent()
                    UccHttpResponse(200, body)
                }

                url.contains("4ykn-tg5h.json") -> {
                    // Colorado SOS Business Entities
                    val body = """
                    [
                      {
                        "entityid": "20231987654",
                        "entityname": "DENVER APEX HOLDINGS INC",
                        "entitystatus": "Good Standing",
                        "entityformdate": "2023-01-15",
                        "entitytype": "Corporation",
                        "agentname": "CORPORATE AGENTS OF COLORADO"
                      }
                    ]
                    """.trimIndent()
                    UccHttpResponse(200, body)
                }

                url.contains("api.gleif.org") -> {
                    // GLEIF LEI lookup
                    val body = """
                    {
                      "data": [
                        {
                          "id": "5493006MHB84DD0ZWV18",
                          "attributes": {
                            "entity": {
                              "legalName": { "name": "DENVER LEASING CORPORATION" },
                              "jurisdiction": "US-CO"
                            },
                            "registration": {
                              "status": "ISSUED",
                              "initialRegistrationDate": "2022-04-10"
                            }
                          }
                        }
                      ]
                    }
                    """.trimIndent()
                    UccHttpResponse(200, body)
                }

                url.contains("data.sec.gov") -> {
                    // SEC EDGAR submissions
                    val body = """
                    {
                      "cik": "0000320193",
                      "name": "DENVER COMMERCIAL ISSUER INC",
                      "sicDescription": "Electronic Computers",
                      "stateOfIncorporation": "CO",
                      "fiscalYearEnd": "0930"
                    }
                    """.trimIndent()
                    UccHttpResponse(200, body)
                }

                else -> UccHttpResponse(404, "Not Found")
            }
        }
    }

    @Test
    fun engineParsesAllFourRegistriesCorrectly() = runTest {
        val transport = FakeUccRegistryTransport()

        val uccRecords = UccCorporateRegistrySearchEngine.searchRegistries(RegistrySource.STATE_UCC, "DENVER", transport)
        assertEquals(1, uccRecords.size)
        assertEquals("DENVER APEX LOGISTICS LLC", uccRecords[0].entityOrDebtorName)
        assertEquals("2024-UCC-998877", uccRecords[0].recordNumber)
        assertEquals("ACTIVE UCC-1", uccRecords[0].status)

        val entityRecords = UccCorporateRegistrySearchEngine.searchRegistries(RegistrySource.STATE_ENTITIES, "DENVER", transport)
        assertEquals(1, entityRecords.size)
        assertEquals("DENVER APEX HOLDINGS INC", entityRecords[0].entityOrDebtorName)
        assertEquals("Good Standing", entityRecords[0].status)

        val gleifRecords = UccCorporateRegistrySearchEngine.searchRegistries(RegistrySource.GLEIF_LEI, "DENVER", transport)
        assertEquals(1, gleifRecords.size)
        assertEquals("5493006MHB84DD0ZWV18", gleifRecords[0].recordNumber)
        assertEquals("DENVER LEASING CORPORATION", gleifRecords[0].entityOrDebtorName)

        val secRecords = UccCorporateRegistrySearchEngine.searchRegistries(RegistrySource.SEC_EDGAR, "320193", transport)
        assertEquals(1, secRecords.size)
        assertEquals("DENVER COMMERCIAL ISSUER INC", secRecords[0].entityOrDebtorName)

        val allRecords = UccCorporateRegistrySearchEngine.searchRegistries(RegistrySource.ALL, "DENVER", transport)
        assertEquals(4, allRecords.size)
    }

    @Test
    fun complianceEvaluationLapseCalculatorAndCertificateExport() {
        val (lapseDate, inWindow) = UccCorporateRegistrySearchEngine.computeUccLapse("2024-03-15")
        assertEquals("2029-03-15", lapseDate)
        assertFalse(inWindow)

        val subject = ComplianceSubject(
            entityName = "DENVER APEX LOGISTICS LLC",
            jurisdiction = "US-CO",
            filingNumber = "2024-UCC-998877",
            filingDate = "2024-06-20",
            securedParty = "ROCKY MOUNTAIN CAPITAL CORP",
            collateralDescription = "All commercial fleet vehicles and accounts.",
            leiNumber = "5493006MHB84DD0ZWV18",
            cikNumber = "0000320193",
        )

        val eval = UccCorporateRegistrySearchEngine.evaluateCompliance(subject)
        assertTrue(eval.scorePercent >= 80)
        assertEquals(ComplianceGrade.COMPLIANT_PASS, eval.grade)
        assertEquals(64, eval.sha256Digest.length)

        // Flagging critical control degrades grade
        val flaggedEval = UccCorporateRegistrySearchEngine.evaluateCompliance(
            subject = subject,
            customFindings = mapOf("ctl_ucc_perfection" to CheckStatus.FLAG),
        )
        assertEquals(ComplianceGrade.NON_COMPLIANT_FAIL, flaggedEval.grade)

        // Certificate export bundle verification
        val bundle = UccCorporateRegistrySearchEngine.exportVerificationCertificate(eval)
        assertEquals(64, bundle.sha256Digest.length)
        assertTrue(bundle.jsonDossier.contains("DENVER APEX LOGISTICS LLC"))
        assertTrue(bundle.memorandumText.contains("UCC-PERF-01"))
        assertFalse(bundle.htmlCertificate.contains("<script", ignoreCase = true))
        assertFalse(bundle.jsonDossier.contains("sovereign", ignoreCase = true))
        assertFalse(bundle.htmlCertificate.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun screenPerformsSearchAuditsAndExportsCleanly() {
        var backPressed = false
        composeRule.setContent {
            AnikaTheme {
                UccCorporateRegistrySearchScreen(
                    onNavigateBack = { backPressed = true },
                    transport = FakeUccRegistryTransport(),
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ucc_corporate_registry_screen").assertIsDisplayed()

        // Execute live search
        composeRule.onNodeWithTag("ucc_list").performScrollToKey("ucc_search_controls")
        composeRule.onNodeWithTag("ucc_execute_search_btn").performClick()
        composeRule.waitForIdle()

        // Verify result card appeared and tap Verify Compliance
        composeRule.onNodeWithTag("ucc_list").performScrollToKey("coucc_2024-UCC-998877")
        composeRule.onNodeWithTag("ucc_verify_btn_coucc_2024-UCC-998877").performClick()
        composeRule.waitForIdle()

        // Verification tab should be active
        composeRule.onNodeWithTag("ucc_list").performScrollToKey("ucc_eval_hero")
        composeRule.onNodeWithTag("ucc_eval_hero_card").assertExists()
        composeRule.onNodeWithTag("ucc_list").performScrollToKey("ucc_subject_inputs")
        composeRule.onNodeWithTag("ucc_input_debtor").assertExists()

        // 50-State SOS Directory tab
        composeRule.onNodeWithTag("ucc_list").performScrollToKey("ucc_tabs")
        composeRule.onNodeWithTag("ucc_tab_dir").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ucc_list").performScrollToKey("CO")
        composeRule.onNodeWithTag("ucc_state_CO").assertExists()

        // Certificate & Export tab
        composeRule.onNodeWithTag("ucc_list").performScrollToKey("ucc_tabs")
        composeRule.onNodeWithTag("ucc_tab_export").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ucc_list").performScrollToKey("ucc_export_card")
        composeRule.onNodeWithTag("ucc_save_json_btn").assertExists()

        composeRule.onNodeWithTag("ucc_back_btn").performClick()
        assertTrue(backPressed)
    }
}
