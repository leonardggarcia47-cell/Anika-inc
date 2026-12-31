package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.AndroidBuildDiagnosticsEngine
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.RawHttpResponse
import com.example.finos.BankingConnectionsAndRailsEngine
import com.example.finos.Iso20022MessageType
import com.example.finos.NachaSecCode
import com.example.ui.components.AndroidBuildDiagnosticsCard
import com.example.ui.components.BankingConnectionsToolsSection
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidBuildAndBankingRailsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeBankTransport : ConnectionHttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse {
            return when {
                url.contains("banks.data.fdic.gov") -> RawHttpResponse(
                    code = 200,
                    body = """{"data":[{"data":{"NAME":"JPMorgan Chase Bank","CERT":"628","CITY":"Columbus","STALP":"OH","REGAGNT":"OCC","ASSET":3400000000,"ACTIVE":1}}]}""",
                    latencyMs = 22L,
                )
                url.contains("api.fiscaldata.treasury.gov") -> RawHttpResponse(
                    code = 200,
                    body = """{"data":[{"record_date":"2026-11-30","classification_desc":"Total Receipts"}]}""",
                    latencyMs = 18L,
                )
                url.contains("fdx-configuration") -> RawHttpResponse(
                    code = 200,
                    body = """{"issuer":"https://api.example-bank.com"}""",
                    latencyMs = 15L,
                )
                else -> RawHttpResponse(code = 404, body = "", latencyMs = 10L, error = "Not Found")
            }
        }

        override suspend fun postJson(url: String, jsonBody: String, headers: Map<String, String>) =
            RawHttpResponse(code = 200, body = "{}", latencyMs = 10L)
    }

    @Test
    fun abaIbanAndBicValidatorsWorkDeterministically() {
        val nyFed = BankingConnectionsAndRailsEngine.validateAbaRouting("021000021")
        assertTrue(nyFed.valid)
        assertTrue(nyFed.districtName.contains("New York"))

        val sfFed = BankingConnectionsAndRailsEngine.validateAbaRouting("121000358")
        assertTrue(sfFed.valid)
        assertTrue(sfFed.districtName.contains("San Francisco"))

        assertFalse(BankingConnectionsAndRailsEngine.validateAbaRouting("021000022").valid)
        assertFalse(BankingConnectionsAndRailsEngine.validateAbaRouting("12345").valid)

        assertTrue(BankingConnectionsAndRailsEngine.validateIban("DE89 3704 0044 0532 0130 00").valid)
        assertFalse(BankingConnectionsAndRailsEngine.validateIban("DE89 3704 0044 0532 0130 01").valid)

        assertTrue(BankingConnectionsAndRailsEngine.validateBicSwift("CHASUS33XXX").valid)
        assertTrue(BankingConnectionsAndRailsEngine.validateBicSwift("CHASUS33").valid)
        assertFalse(BankingConnectionsAndRailsEngine.validateBicSwift("BAD").valid)
    }

    @Test
    fun iso20022NachaAndRailSelectorAndBankProbesWork() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()

        val pain = BankingConnectionsAndRailsEngine.buildIso20022Xml(
            type = Iso20022MessageType.PAIN_001_09,
            debtorName = "Anika & Partners",
            debtorRoutingOrBic = "021000021",
            debtorAccount = "000123456789",
            creditorName = "Beneficiary <LLC>",
            creditorRoutingOrBic = "121000358",
            creditorAccount = "000987654321",
            amountUsd = 2500.50,
            remittanceMemo = "Royalty payout",
        )
        assertTrue(pain.validationPassed)
        assertEquals("HOLD_FOR_HUMAN_APPROVAL", pain.gateStatus)
        assertTrue(pain.body.contains("Anika &amp; Partners"))
        assertTrue(pain.body.contains("Beneficiary &lt;LLC&gt;"))
        assertEquals(64, pain.sha256Digest.length)

        val pacs = BankingConnectionsAndRailsEngine.buildIso20022Xml(
            type = Iso20022MessageType.PACS_008_08,
            debtorName = "Anika Inc",
            debtorRoutingOrBic = "021000021",
            debtorAccount = "111",
            creditorName = "Vendor",
            creditorRoutingOrBic = "121000358",
            creditorAccount = "222",
            amountUsd = 500.0,
            remittanceMemo = "Instant test",
        )
        assertTrue(pacs.body.contains("FIToFICstmrCdtTrf"))

        val nacha = BankingConnectionsAndRailsEngine.buildNachaBatchFile(
            originRouting = "021000021",
            originCompanyName = "Anika Inc",
            originCompanyId = "1000000001",
            receiverRouting = "121000358",
            receiverAccount = "9876543210",
            receiverName = "Vendor LLC",
            amountUsd = 1500.25,
            secCode = NachaSecCode.CCD,
        )
        assertTrue(nacha.validationPassed)
        val lines = nacha.body.split("\n")
        assertEquals(10, lines.size)
        assertTrue(lines.all { it.length == 94 })

        val saved = BankingConnectionsAndRailsEngine.saveDraftPacket(context, nacha)
        assertTrue(saved.any { it.id == nacha.id })

        assertEquals("fednow", BankingConnectionsAndRailsEngine.comparePaymentRails(10_000.0, true).first { it.recommended }.id)
        assertEquals("rtp", BankingConnectionsAndRailsEngine.comparePaymentRails(750_000.0, true).first { it.recommended }.id)
        assertEquals("fedwire", BankingConnectionsAndRailsEngine.comparePaymentRails(2_000_000.0, true).first { it.recommended }.id)
        assertEquals("std_ach", BankingConnectionsAndRailsEngine.comparePaymentRails(10_000.0, false).first { it.recommended }.id)

        val transport = FakeBankTransport()
        val fdic = BankingConnectionsAndRailsEngine.probeFdicInstitution("Chase", transport)
        assertTrue(fdic.reachable)
        assertEquals(1, fdic.institutions.size)
        assertTrue(BankingConnectionsAndRailsEngine.probeTreasuryFiscalData(transport).reachable)
        assertTrue(BankingConnectionsAndRailsEngine.probeFdxOpenBanking("https://api.example-bank.com", transport).reachable)
    }

    @Test
    fun androidBuildDiagnosticsGeneratesValidPackets() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val checks = AndroidBuildDiagnosticsEngine.runBuildReadinessAudit(context)
        assertTrue(checks.size >= 6)
        assertTrue(checks.any { it.id == "r8_dynamic_lookup" && it.status == "WARN" })

        val r8 = AndroidBuildDiagnosticsEngine.generateR8AndKeepPacket()
        assertTrue(r8.content.contains("recaptcha_site_key"))
        assertEquals(64, r8.sha256Digest.length)

        val bp = AndroidBuildDiagnosticsEngine.generateBaselineProfilePacket()
        assertTrue(bp.content.contains("MainActivity"))
        assertEquals(64, bp.sha256Digest.length)

        val (json, hash) = AndroidBuildDiagnosticsEngine.buildDiagnosticsJson(context)
        assertTrue(json.contains("packageName"))
        assertEquals(64, hash.length)
    }

    @Test
    fun buildDiagnosticsAndBankingCardsRenderInteractively() {
        var copiedTitle: String? = null
        composeRule.setContent {
            AnikaTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    AndroidBuildDiagnosticsCard(onCopyText = { t, _ -> copiedTitle = t })
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("android_build_diagnostics_card").assertIsDisplayed()
        composeRule.onNodeWithTag("build_gen_r8_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("build_artifact_preview").assertExists()
        composeRule.onNodeWithTag("build_copy_packet_btn").performScrollTo().performClick()
        assertEquals("AGP 9 R8 + keep.xml Rules", copiedTitle)
    }

    @Test
    fun bankingConnectionsSectionRendersTabsAndBuildsIsoAndProbes() {
        composeRule.setContent {
            AnikaTheme {
                BankingConnectionsToolsSection(
                    onCopyText = { _, _ -> },
                    onOpenUrl = {},
                    transport = FakeBankTransport(),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("banking_connections_section").assertIsDisplayed()
        composeRule.onNodeWithTag("bank_aba_status").assertExists()

        composeRule.onNodeWithTag("bank_sub_iso").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bank_build_iso_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("banking_connections_section").performScrollToKey("bank_packet_preview")
        composeRule.onNodeWithTag("bank_packet_preview").assertExists()

        composeRule.onNodeWithTag("banking_connections_section").performScrollToKey("bank_header")
        composeRule.onNodeWithTag("bank_sub_fdx").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bank_probe_fdic_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bank_probe_result").assertExists()
    }
}
