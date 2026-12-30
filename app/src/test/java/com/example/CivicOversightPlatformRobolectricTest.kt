package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import com.example.ucc.CivicOversightPlatformEngine
import com.example.ucc.PlatformSearchDomain
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.CivicOversightPlatformScreen
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CivicOversightPlatformRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeAnchorTransport(
        private val forceError: Int? = null,
    ) : UccHttpTransport {
        override suspend fun post(
            url: String,
            body: String,
            contentType: String,
            headers: Map<String, String>,
        ): UccHttpResponse = error("POST not expected")

        override suspend fun get(url: String, headers: Map<String, String>): UccHttpResponse {
            if (forceError != null) return UccHttpResponse(forceError, "Unavailable")
            return UccHttpResponse(200, """{"data":[{"ok":true}]}""")
        }
    }

    @Test
    fun unifiedSearchAndSnapshotExportCoverEveryPillarCleanly() {
        val all = CivicOversightPlatformEngine.buildUnifiedSearchIndex()
        assertTrue(all.size >= 70)

        val farHits = CivicOversightPlatformEngine.searchAll(PlatformSearchDomain.CHILD_PROTECTION, "FAR 52.222-50")
        assertTrue(farHits.isNotEmpty())

        val bankHits = CivicOversightPlatformEngine.searchAll(PlatformSearchDomain.BANKING, "1818")
        assertFalse(bankHits.isEmpty())

        val hotlines = CivicOversightPlatformEngine.searchAll(PlatformSearchDomain.REPORTING, "NCMEC")
        assertEquals(1, hotlines.size)

        val fedHits = CivicOversightPlatformEngine.searchAll(PlatformSearchDomain.CONSTITUTION_FED, "GAO")
        assertTrue(fedHits.isNotEmpty())

        val peopleHits = CivicOversightPlatformEngine.searchAll(PlatformSearchDomain.ALL, "We the People")
        assertTrue(peopleHits.isNotEmpty())

        val petitionHits = CivicOversightPlatformEngine.searchAll(PlatformSearchDomain.ALL, "Right to Petition")
        assertTrue(petitionHits.isNotEmpty())

        val bundle = CivicOversightPlatformEngine.exportPlatformSnapshot()
        assertEquals(64, bundle.sha256Digest.length)
        assertTrue(bundle.jsonManifest.contains("child_protection_compliance"))
        assertTrue(bundle.jsonManifest.contains("bank_compliance_audit"))
        assertTrue(bundle.jsonManifest.contains("constitutional_audit_log"))
        assertTrue(bundle.jsonManifest.contains("We the People"))
        assertFalse(bundle.htmlDossier.contains("<script", ignoreCase = true))
        assertFalse(bundle.jsonManifest.contains("sovereign", ignoreCase = true))
        assertFalse(bundle.htmlDossier.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun anchorPulseChecksAllFourPillarsAndReportsErrorsHonestly() = runTest {
        val ok = CivicOversightPlatformEngine.runCrossPlatformPulse(FakeAnchorTransport())
        assertEquals(4, ok.size)
        assertTrue(ok.all { it.healthy && it.httpStatusCode == 200 })

        val fail = CivicOversightPlatformEngine.runCrossPlatformPulse(FakeAnchorTransport(forceError = 502))
        assertEquals(4, fail.size)
        assertTrue(fail.all { !it.healthy && it.httpStatusCode == 502 })
    }

    @Test
    fun screenRunsPulseSearchesOpensModuleAndNavigatesBack() {
        var backPressed = false
        var openedRoute: String? = null
        composeRule.setContent {
            AnikaTheme {
                CivicOversightPlatformScreen(
                    onNavigateBack = { backPressed = true },
                    onOpenRoute = { openedRoute = it },
                    transport = FakeAnchorTransport(),
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("civic_oversight_platform_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("plat_list").performScrollToKey("plat_hero")
        composeRule.onNodeWithTag("plat_pulse_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("plat_list").performScrollToKey("mod_bank_audit")
        composeRule.onNodeWithTag("plat_open_mod_bank_audit").performClick()
        assertEquals("bank_compliance_audit", openedRoute)

        composeRule.onNodeWithTag("plat_list").performScrollToKey("plat_tabs")
        composeRule.onNodeWithTag("plat_tab_search").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("plat_list").performScrollToKey("plat_search_box")
        composeRule.onNodeWithTag("plat_search_input").performTextInput("NCMEC")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("plat_list").performScrollToKey("cprep_ncmec")
        composeRule.onNodeWithTag("plat_hit_cprep_ncmec").assertExists()

        composeRule.onNodeWithTag("plat_list").performScrollToKey("plat_tabs")
        composeRule.onNodeWithTag("plat_tab_laws").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("plat_list").performScrollToKey("law_art1")
        composeRule.onNodeWithTag("plat_law_law_art1").assertExists()

        composeRule.onNodeWithTag("plat_list").performScrollToKey("plat_tabs")
        composeRule.onNodeWithTag("plat_tab_export").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Master Platform Snapshot & Public Hosting Archive").assertExists()

        composeRule.onNodeWithTag("plat_back_btn").performClick()
        assertTrue(backPressed)
    }
}
