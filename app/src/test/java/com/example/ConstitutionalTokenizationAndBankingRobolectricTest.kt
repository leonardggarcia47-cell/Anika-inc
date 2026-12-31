package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ipexchange.IpRightCategory
import com.example.ipexchange.PublicConstitutionalIpExchangeEngine
import com.example.tokenization.AssetTokenizationInput
import com.example.tokenization.BASE_MAINNET_CHAIN_ID
import com.example.tokenization.ConstitutionalTokenizationAndBankingEngine
import com.example.tokenization.Iso20022DvpInput
import com.example.tokenization.TokenStandardSpec
import com.example.ui.components.ConstitutionalTokenizationAndBankingSection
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
class ConstitutionalTokenizationAndBankingRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_const_token_banking_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun officialTargets_containsVerifiedHttpsEndpoints() {
        val targets = ConstitutionalTokenizationAndBankingEngine.officialTargets
        assertEquals(6, targets.size)
        assertTrue(targets.all { it.url.startsWith("https://") })
        assertTrue(targets.any { it.id == "base_mainnet_rpc" })
        assertTrue(targets.any { it.id == "ny_fed_rates" })
        assertTrue(targets.any { it.id == "fednow_services" })
        assertTrue(targets.any { it.id == "nacha_ach" })
        assertFalse(ConstitutionalTokenizationAndBankingEngine.NOTICE.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun buildIso20022DvpMessage_escapesXmlAndLinksListingAndPersists() {
        val listing = PublicConstitutionalIpExchangeEngine.defaultPublicListings().first()
        val prefill = ConstitutionalTokenizationAndBankingEngine.prefillIsoFromListing(listing, "FedNow Instant")
        val msg = ConstitutionalTokenizationAndBankingEngine.buildIso20022DvpMessage(
            context = context,
            input = Iso20022DvpInput(
                debtorName = "Alpha & Beta Holdings",
                debtorBankRef = "REF-1001",
                creditorName = prefill.creditorName,
                creditorBankRef = "REF-2002",
                amountUsd = prefill.amountUsd,
                linkedAssetRef = prefill.linkedAssetRef,
                linkedAssetTitle = prefill.linkedAssetTitle,
                uccAuthorityRef = prefill.uccAuthorityRef,
                constitutionalRef = prefill.constitutionalRef,
                railLabel = prefill.railLabel,
            ),
        )

        assertTrue(msg.xmlPayload.contains("urn:iso:std:iso:20022:tech:xsd:pacs.008.001.08"))
        assertTrue(msg.xmlPayload.contains("Alpha &amp; Beta Holdings"))
        assertTrue(msg.xmlPayload.contains(listing.listingId))
        assertEquals(64, msg.sha256.length)
        assertFalse(msg.xmlPayload.contains("sovereign", ignoreCase = true))

        val loaded = ConstitutionalTokenizationAndBankingEngine.loadIsoMessages(context)
        assertEquals(1, loaded.size)
        assertEquals(msg.messageId, loaded.first().messageId)
    }

    @Test
    fun valueMetrics_computesYieldFeeReserveAndDscrAccurately() {
        val metrics = ConstitutionalTokenizationAndBankingEngine.computeValueMetrics(
            AssetTokenizationInput(
                assetTitle = "Master Catalog",
                issuerName = "Anika Inc.",
                ipCategory = IpRightCategory.COPYRIGHT_WORK,
                tokenStandard = TokenStandardSpec.ERC_3643,
                totalSupply = 10_000L,
                valuationUsd = 200_000.0,
                annualGrossRevenueUsd = 40_000.0,
                clearingFeeBps = 150,
                reservePct = 10.0,
                targetLtvPct = 40.0,
                registrationRef = "USCO-1",
                hasSignedWriting = true,
                hasFederalRecordation = true,
                hasUcc1Filing = true,
            ),
        )
        // Fee = 40000 * 1.5% = 600; Reserve = 40000 * 10% = 4000; Net = 35400
        assertEquals(600.0, metrics.clearingFeeUsd, 0.001)
        assertEquals(4_000.0, metrics.reserveAllocationUsd, 0.001)
        assertEquals(35_400.0, metrics.netDistributableAnnualUsd, 0.001)
        assertEquals(3.54, metrics.netCashflowPerTokenUsd, 0.001)
        assertEquals(20.0, metrics.impliedGrossYieldPct, 0.001)
        assertEquals(17.7, metrics.impliedNetYieldPct, 0.001)
        // Max advance = 200000 * 40% = 80000; debt service @ 7.5% = 6000; DSCR = 35400 / 6000 = 5.9
        assertEquals(80_000.0, metrics.maxCollateralAdvanceUsd, 0.001)
        assertEquals(6_000.0, metrics.estimatedAnnualDebtServiceUsd, 0.001)
        assertEquals(5.9, metrics.dscrRatio, 0.001)
    }

    @Test
    fun createTokenizedAssetBlueprint_buildsManifestSolidityAndIntactChain() {
        val listing = PublicConstitutionalIpExchangeEngine.defaultPublicListings()[1]
        val prefill = ConstitutionalTokenizationAndBankingEngine.prefillTokenFromListing(listing, "PACS8-TEST0001")

        val (bp1, _) = ConstitutionalTokenizationAndBankingEngine.createTokenizedAssetBlueprint(context, prefill)
        assertEquals(BASE_MAINNET_CHAIN_ID, bp1.chainId)
        assertEquals(64, bp1.cerControlHash.length)
        assertEquals(100, bp1.complianceScore)
        assertTrue(bp1.solidityStub.contains("pragma solidity ^0.8.24;"))
        assertTrue(bp1.solidityStub.contains(bp1.cerControlHash))
        assertFalse(bp1.solidityStub.contains("sovereign", ignoreCase = true))

        val manifest = JSONObject(bp1.deploymentManifestJson)
        assertEquals(8453, manifest.getInt("chainId"))
        assertEquals("PACS8-TEST0001", manifest.getString("linkedIso20022MessageId"))

        val (bp2, all) = ConstitutionalTokenizationAndBankingEngine.createTokenizedAssetBlueprint(
            context = context,
            input = prefill.copy(
                assetTitle = "Unrecorded Draft IP",
                tokenStandard = TokenStandardSpec.ERC_3643,
                hasSignedWriting = false,
                hasFederalRecordation = false,
                hasUcc1Filing = false,
            ),
        )
        assertEquals(2, all.size)
        assertTrue(bp2.complianceScore < 100)
        assertEquals(bp1.recordSha256, bp2.prevHash)

        val chain = ConstitutionalTokenizationAndBankingEngine.verifyTokenRegistryChain(context)
        assertTrue(chain.isIntact)
        assertEquals(2, chain.totalRecords)
        assertEquals(bp2.recordSha256, chain.headHash)
    }

    @Test
    fun tokenizationSection_rendersAndSwitchesAllTabs() {
        composeRule.setContent {
            AnikaTheme {
                ConstitutionalTokenizationAndBankingSection(
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("const_token_banking_section").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_ctb_iso").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_ctb_tokenize").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_ctb_registry").performClick()
        composeRule.waitForIdle()
    }
}
