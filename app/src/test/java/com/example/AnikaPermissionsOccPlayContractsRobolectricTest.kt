package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.permissionsbridge.AnikaPermissionsOccPlayContractsEngine
import com.example.permissionsbridge.PayoutPartyLine
import com.example.permissionsbridge.PermissionGrantType
import com.example.permissionsbridge.WritingPermissionInput
import com.example.ui.components.AnikaPermissionsOccPlayContractsSection
import com.example.ui.theme.AnikaTheme
import org.json.JSONArray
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
class AnikaPermissionsOccPlayContractsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_permissions_occ_play_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun writingPermissions_validatesEsignAndGoodwillAndChain() {
        val (perm1, _) = AnikaPermissionsOccPlayContractsEngine.createWritingPermission(
            context = context,
            input = WritingPermissionInput(
                workTitle = "ANIKA Series Episode 1",
                grantorName = "Creator A",
                granteeName = "Anika Incorporated",
                grantType = PermissionGrantType.EXCLUSIVE_COPYRIGHT_LICENSE,
                territory = "Worldwide",
                termYears = 10,
                feeOrRoyaltySummary = "35% net share",
                hasIntentToSign = true,
                hasLogicalAssociation = true,
                isRetrievableByParties = true,
                includesGoodwill = false,
            ),
        )
        assertTrue(perm1.esignCompliant)
        assertTrue(perm1.statutoryCompliant)
        assertTrue(perm1.documentText.contains("17 U.S.C. § 204(a)"))
        assertTrue(perm1.documentText.contains("15 U.S.C. § 7001"))
        assertFalse(perm1.documentText.contains("sovereign", ignoreCase = true))

        val (perm2, all) = AnikaPermissionsOccPlayContractsEngine.createWritingPermission(
            context = context,
            input = WritingPermissionInput(
                workTitle = "ANIKA Brand Logo",
                grantorName = "Founder",
                granteeName = "Anika Incorporated",
                grantType = PermissionGrantType.TRADEMARK_GOODWILL_ASSIGNMENT,
                territory = "United States",
                termYears = 99,
                feeOrRoyaltySummary = "Stock & IP consideration",
                hasIntentToSign = true,
                hasLogicalAssociation = true,
                isRetrievableByParties = true,
                includesGoodwill = false,
            ),
        )
        assertEquals(2, all.size)
        assertFalse(perm2.statutoryCompliant)
        assertTrue(perm2.complianceNotes.contains("1060"))
        assertEquals(perm1.recordSha256, perm2.prevHash)

        val chain = AnikaPermissionsOccPlayContractsEngine.verifyPermissionsChain(context)
        assertTrue(chain.isIntact)
        assertEquals(2, chain.totalRecords)
    }

    @Test
    fun occTools_containsOfficialUrlsAndPersistsChecklist() {
        val endpoints = AnikaPermissionsOccPlayContractsEngine.occPublicEndpoints
        assertEquals(4, endpoints.size)
        assertTrue(endpoints.all { it.url.startsWith("https://") })
        assertTrue(endpoints.any { it.url.contains("bulletin-2023-17") })
        assertTrue(endpoints.any { it.url.contains("section-5.20") })

        val checklist = AnikaPermissionsOccPlayContractsEngine.occTprmChecklist
        assertEquals(6, checklist.size)

        val chosen = setOf("tprm_planning", "tprm_diligence", "tprm_contract")
        AnikaPermissionsOccPlayContractsEngine.saveOccCheckedIds(context, chosen)
        assertEquals(chosen, AnikaPermissionsOccPlayContractsEngine.loadOccCheckedIds(context))
    }

    @Test
    fun playBridge_registersAppValidatesRulesAndGeneratesAssetLinksArray() {
        val initial = AnikaPermissionsOccPlayContractsEngine.loadPlayBridgeApps(context)
        assertEquals(4, initial.size)
        assertEquals(BuildConfig.APPLICATION_ID, initial.first().packageName)

        val (added, updated) = AnikaPermissionsOccPlayContractsEngine.registerPlayBridgeApp(
            context = context,
            displayTitle = "Anika Partner Studio",
            packageName = "com.aistudio.anikapartner.studio",
            category = "Business",
            roleSummary = "Partner payouts & asset registry",
            sha256Fingerprint = "AA:BB:CC:DD",
        )
        assertEquals(5, updated.size)

        val validation = AnikaPermissionsOccPlayContractsEngine.validatePlayBridgeApp(added)
        assertTrue(validation.titleUnder30Chars)
        assertTrue(validation.targetSdkCompliant)
        assertTrue(validation.validPackageId)
        assertTrue(validation.hasPrivacyPolicyHttps)
        assertTrue(validation.zeroProhibitedPermissions)
        assertEquals(100, validation.readyScore)

        val json = AnikaPermissionsOccPlayContractsEngine.generateAssetLinksJson(updated)
        val arr = JSONArray(json)
        assertEquals(5, arr.length())
        val first = arr.getJSONObject(0)
        assertEquals("delegate_permission/common.handle_all_urls", first.getJSONArray("relation").getString(0))
        val target = first.getJSONObject("target")
        assertEquals("android_app", target.getString("namespace"))
        assertEquals(BuildConfig.APPLICATION_ID, target.getString("package_name"))
    }

    @Test
    fun payoutContracts_balancesExactSplitComputesAmountsAndVerifiesChain() {
        val defaultParties = AnikaPermissionsOccPlayContractsEngine.defaultPayoutParties()
        assertEquals(10_000, defaultParties.sumOf { it.shareBps })

        val (balanced, _) = AnikaPermissionsOccPlayContractsEngine.createPaymentPayoutContract(
            context = context,
            contractTitle = "Q4 2026 Play Suite Distribution",
            grossAmountUsd = 100_000.0,
            parties = defaultParties,
            linkedPermissionId = "PRM-TEST0001",
            linkedPlayPackage = BuildConfig.APPLICATION_ID,
        )
        assertTrue(balanced.isBalanced)
        assertEquals(10_000, balanced.totalBps)
        assertEquals(100_000.0, balanced.payouts.sumOf { it.payoutUsd }, 0.001)
        assertEquals(35_000.0, balanced.payouts.first { it.partyName.contains("Lead Creator") }.payoutUsd, 0.001)
        assertTrue(balanced.contractText.contains("PRM-TEST0001"))
        assertFalse(balanced.contractText.contains("sovereign", ignoreCase = true))

        val (unbalanced, all) = AnikaPermissionsOccPlayContractsEngine.createPaymentPayoutContract(
            context = context,
            contractTitle = "Draft Unbalanced Split",
            grossAmountUsd = 10_000.0,
            parties = listOf(PayoutPartyLine("Party A", "Creator", 6000, "ACH", "W-9")),
            linkedPermissionId = "",
            linkedPlayPackage = BuildConfig.APPLICATION_ID,
        )
        assertEquals(2, all.size)
        assertFalse(unbalanced.isBalanced)
        assertEquals(balanced.contractSha256, unbalanced.prevHash)

        val chain = AnikaPermissionsOccPlayContractsEngine.verifyContractsChain(context)
        assertTrue(chain.isIntact)
        assertEquals(2, chain.totalRecords)
    }

    @Test
    fun permissionsOccPlaySection_rendersAndSwitchesAllTabs() {
        composeRule.setContent {
            AnikaTheme {
                AnikaPermissionsOccPlayContractsSection(
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("pop_bridge_section").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_pop_occ").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_pop_play").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_pop_contracts").performClick()
        composeRule.waitForIdle()
    }
}
