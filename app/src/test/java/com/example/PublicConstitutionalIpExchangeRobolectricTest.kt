package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ipexchange.IpClearanceInput
import com.example.ipexchange.IpExchangeDealType
import com.example.ipexchange.IpRightCategory
import com.example.ipexchange.PublicConstitutionalIpExchangeEngine
import com.example.ui.components.PublicConstitutionalIpExchangeSection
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
class PublicConstitutionalIpExchangeRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_public_ip_exchange_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun evaluateIpClearance_checksStatutoryRulesAndNoPseudolegalText() {
        val compliant = PublicConstitutionalIpExchangeEngine.evaluateIpClearance(
            IpClearanceInput(
                assetTitle = "ANIKA Master Score",
                category = IpRightCategory.COPYRIGHT_WORK,
                dealType = IpExchangeDealType.EXCLUSIVE_LICENSE,
                originOrFilingYear = 2026,
                isWorkMadeForHire = true,
                hasSignedWriting = true,
                includesGoodwillForTrademark = true,
                hasFederalRecordation = true,
                hasUcc1Filing = true,
                includesDtsaImmunityNotice = true,
                hasExclusiveElectronicControl = true,
            ),
        )
        assertTrue(compliant.overallCompliant)
        assertEquals(100, compliant.publicReadyScore)
        assertTrue(compliant.estimatedExpirationYear.contains("2121"))
        assertEquals(64, compliant.sha256.length)
        assertFalse(compliant.summary.contains("sovereign", ignoreCase = true))

        val missingTrademarkGoodwill = PublicConstitutionalIpExchangeEngine.evaluateIpClearance(
            IpClearanceInput(
                assetTitle = "ANIKA Brand Mark",
                category = IpRightCategory.TRADEMARK_BRAND,
                dealType = IpExchangeDealType.FULL_ASSIGNMENT,
                originOrFilingYear = 2026,
                isWorkMadeForHire = false,
                hasSignedWriting = false,
                includesGoodwillForTrademark = false,
                hasFederalRecordation = false,
                hasUcc1Filing = false,
                includesDtsaImmunityNotice = false,
                hasExclusiveElectronicControl = false,
            ),
        )
        assertFalse(missingTrademarkGoodwill.overallCompliant)
        assertEquals(0, missingTrademarkGoodwill.publicReadyScore)
        assertTrue(missingTrademarkGoodwill.checks.any { !it.passed && it.citation.contains("15 U.S.C. § 1060") })

        val missingDtsa = PublicConstitutionalIpExchangeEngine.evaluateIpClearance(
            IpClearanceInput(
                assetTitle = "Audio DSP Recipe",
                category = IpRightCategory.TRADE_SECRET,
                dealType = IpExchangeDealType.NON_EXCLUSIVE_LICENSE,
                originOrFilingYear = 2026,
                isWorkMadeForHire = true,
                hasSignedWriting = true,
                includesGoodwillForTrademark = false,
                hasFederalRecordation = false,
                hasUcc1Filing = true,
                includesDtsaImmunityNotice = false,
                hasExclusiveElectronicControl = false,
            ),
        )
        assertFalse(missingDtsa.overallCompliant)
        assertTrue(missingDtsa.checks.any { !it.passed && it.citation.contains("1833(b)") })
    }

    @Test
    fun publicExchange_publishesSettlesAndVerifiesHashChain() {
        val initial = PublicConstitutionalIpExchangeEngine.loadPublicListings(context)
        assertEquals(3, initial.size)

        val (created, updated) = PublicConstitutionalIpExchangeEngine.publishPublicListing(
            context = context,
            title = "Public Synth Stem Pack",
            ownerName = "Anika Incorporated",
            category = IpRightCategory.COPYRIGHT_WORK,
            dealType = IpExchangeDealType.NON_EXCLUSIVE_LICENSE,
            askingPriceUsd = 10_000.0,
            royaltyRatePct = 5.0,
            registrationRef = "USCO-TEST-2026",
        )
        assertEquals(4, updated.size)
        assertEquals("OPEN", created.status)

        val (settlement1, _) = PublicConstitutionalIpExchangeEngine.executeExchangeTransfer(
            context = context,
            listingId = created.listingId,
            buyerName = "Buyer One LLC",
        )
        assertEquals(150.0, settlement1.clearingFeeUsd, 0.001)
        assertEquals(9_850.0, settlement1.netToSellerUsd, 0.001)

        val (_, allSettlements) = PublicConstitutionalIpExchangeEngine.executeExchangeTransfer(
            context = context,
            listingId = initial.first().listingId,
            buyerName = "Buyer Two Inc.",
        )
        assertEquals(2, allSettlements.size)

        val afterListings = PublicConstitutionalIpExchangeEngine.loadPublicListings(context)
        assertEquals("SETTLED", afterListings.first { it.listingId == created.listingId }.status)

        val chain = PublicConstitutionalIpExchangeEngine.verifySettlementChain(context)
        assertTrue(chain.isIntact)
        assertEquals(2, chain.totalRecords)
        assertEquals(allSettlements.last().settlementSha256, chain.headHash)
    }

    @Test
    fun publicSkills_executesAllSixSkillsAndPersistsReceipts() {
        val skills = PublicConstitutionalIpExchangeEngine.publicSkills
        assertEquals(6, skills.size)

        skills.forEach { skill ->
            val receipt = PublicConstitutionalIpExchangeEngine.executePublicSkill(
                context = context,
                skillId = skill.skillId,
                rawInput = skill.defaultInput,
            )
            assertEquals(skill.code, receipt.skillCode)
            assertEquals(64, receipt.sha256.length)
            assertTrue(receipt.outputText.isNotBlank())
            assertFalse(receipt.outputText.contains("sovereign", ignoreCase = true))
        }

        val persisted = PublicConstitutionalIpExchangeEngine.loadSkillReceipts(context)
        assertEquals(6, persisted.size)
    }

    @Test
    fun buildOfficialPlatformWebsite_generatesValidZeroJsAndroidBundle() {
        val bundle = PublicConstitutionalIpExchangeEngine.buildOfficialPlatformWebsite(context)
        assertEquals(BuildConfig.APPLICATION_ID, bundle.androidPackageId)
        assertTrue(bundle.indexHtml.contains(BuildConfig.APPLICATION_ID))
        assertTrue(bundle.indexHtml.contains("<!DOCTYPE html>"))
        assertFalse(bundle.indexHtml.contains("<script", ignoreCase = true))
        assertFalse(bundle.indexHtml.contains("sovereign", ignoreCase = true))
        assertEquals(64, bundle.manifestSha256.length)

        PublicConstitutionalIpExchangeEngine.publicSkills.forEach { skill ->
            assertTrue("Missing ${skill.code} in index.html", bundle.indexHtml.contains(skill.code))
            assertTrue("Missing ${skill.code} in skills.json", bundle.skillsCatalogJson.contains(skill.code))
        }

        val listings = PublicConstitutionalIpExchangeEngine.loadPublicListings(context)
        listings.forEach { listing ->
            assertTrue(bundle.exchangeCatalogJson.contains(listing.listingId))
        }

        val skillsParsed = JSONObject(bundle.skillsCatalogJson)
        assertEquals(6, skillsParsed.getInt("publicSkillsCount"))
        val exchangeParsed = JSONObject(bundle.exchangeCatalogJson)
        assertEquals(listings.size, exchangeParsed.getJSONArray("listings").length())

        assertTrue(bundle.sitemapXml.contains("<urlset"))
        assertTrue(bundle.robotsTxt.contains("Sitemap:"))
    }

    @Test
    fun publicIpExchangeSection_rendersAndSwitchesAllTabs() {
        composeRule.setContent {
            AnikaTheme {
                PublicConstitutionalIpExchangeSection(
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("public_ip_exchange_section").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_pip_exchange").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_pip_skills").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_pip_website").performClick()
        composeRule.waitForIdle()
    }
}
