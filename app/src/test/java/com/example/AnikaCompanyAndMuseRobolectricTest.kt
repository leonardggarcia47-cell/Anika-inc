package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.AnikaSeedData
import com.example.data.model.CreatorProfile
import com.example.data.model.MusePartnershipPacket
import com.example.data.model.SocialFollowerDashboardState
import com.example.ui.components.AnikaProfileEditorDialog
import com.example.ui.components.MusePartnershipLanesSection
import com.example.ui.components.SocialFollowerDashboardSection
import com.example.ui.theme.AnikaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnikaCompanyAndMuseRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun creatorProfile_hasCompleteCompanyFields() {
        val profile = AnikaSeedData.profile

        assertEquals("Anika Incorporated", profile.fullBrand)
        assertEquals("Leonard Garcia", profile.creatorName)
        assertEquals("leonardg.base.eth", profile.ensName)

        assertTrue(profile.whatAnikaIs.contains("Purple Monster Chronicles"))
        assertTrue(profile.whatAnikaIs.contains("Anika Nexus"))

        assertTrue(profile.musicCatalogSummary.contains("30 tracks on Suno"))
        assertTrue(profile.musicCatalogSummary.contains("feazer burn"))
        assertTrue(profile.musicCatalogSummary.contains("one time"))
        assertTrue(profile.musicCatalogSummary.contains("Leonard's approval"))

        assertTrue(profile.platformSummary.contains("Anika Nexus"))
        assertTrue(profile.platformSummary.contains("com.anikainc.nexus.autonomous"))
        assertTrue(profile.platformSummary.contains("Firebase AI Logic"))
        assertTrue(profile.platformSummary.contains("human-approval hold"))

        assertTrue(profile.onchainRecordSummary.contains("leonardg.base.eth"))
        assertTrue(profile.onchainRecordSummary.contains("850,000,000 ANIKA"))
        assertTrue(profile.onchainRecordSummary.contains("85%"))

        assertTrue(profile.channels.contains("Suno @anikainc"))
        assertTrue(profile.channels.contains("Instagram @anika_inc_"))
        assertTrue(profile.channels.contains("garciaaudit.org"))

        assertEquals("Leonard Garcia, founder — Anika Inc", profile.contactLine)
    }

    @Test
    fun musePartnershipPackets_defaultValuesAndChecklistIntegrity() {
        val packets = MusePartnershipPacket.defaultPackets()
        assertEquals(5, packets.size)

        val museMeta = packets.first { it.id == "muse_meta" }
        assertEquals("Muse / Meta", museMeta.partnerName)
        assertEquals(10.0, museMeta.royaltyPercent, 0.01)
        assertEquals(7, museMeta.checklist.size)
        assertEquals(0, museMeta.completedChecklistCount)
        assertTrue(museMeta.evidenceNote.contains("Facebook"))
        assertTrue(museMeta.outreachDraft.contains("Leonard Garcia"))

        val googlePacket = packets.first { it.id == "google_ai_studio" }
        assertEquals("Google AI Studio / Firebase", googlePacket.partnerName)
        assertEquals(18.5, googlePacket.royaltyPercent, 0.01)

        val sunoPacket = packets.first { it.id == "suno_platform" }
        assertEquals("Suno", sunoPacket.partnerName)
        assertEquals(15.0, sunoPacket.royaltyPercent, 0.01)

        val basePacket = packets.first { it.id == "base_coinbase" }
        assertEquals("Base / Coinbase", basePacket.partnerName)
        assertEquals(12.0, basePacket.royaltyPercent, 0.01)

        val stradePacket = packets.first { it.id == "strade_routenote" }
        assertEquals("Strade / RouteNote distribution", stradePacket.partnerName)
        assertEquals(15.0, stradePacket.royaltyPercent, 0.01)
    }

    @Test
    fun socialFollowerDashboardState_defaultsAndQueueIntegrity() {
        val state = SocialFollowerDashboardState()

        assertEquals(10000008L, state.facebookViews)
        assertEquals(100000L, state.instagramViews)
        assertEquals(2000000L, state.combinedTarget)
        assertEquals(1344000L, state.totalFollowers)
        assertEquals(2230010L, state.totalViews)
        assertEquals(1528088L, state.totalShares)
        assertEquals(1410888L, state.totalComments)
        assertEquals(478008L, state.totalSaves)

        assertEquals(9, state.platforms.size)
        assertEquals(11, state.externalLanes.size)
        assertTrue(state.platforms.any { it.id == "messenger" })

        assertTrue(state.queueItems.any { it.title.contains("bl w job") && it.isWinner })
        assertTrue(state.queueItems.any { it.title.contains("feazer burn") })
        assertTrue(state.queueItems.any { it.title.contains("one time") })

        assertTrue(state.rejectedItems.any { it.contains("feazer burn") })
        assertTrue(state.rejectedItems.any { it.contains("Heavy Handed remix") })
    }

    @Test
    fun musePartnershipLanesSection_rendersCorrectly() {
        val packets = MusePartnershipPacket.defaultPackets()
        var toggledPacketId: String? = null
        var toggledItemId: String? = null

        composeRule.setContent {
            AnikaTheme {
                MusePartnershipLanesSection(
                    packets = packets,
                    onToggleChecklistItem = { pId, iId ->
                        toggledPacketId = pId
                        toggledItemId = iId
                    },
                    onUpdateRoyaltySplit = { _, _ -> },
                    onUpdateOutreachDraft = { _, _ -> },
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("muse_partnership_lanes_section").assertIsDisplayed()
        composeRule.onNodeWithTag("muse_packet_card_muse_meta").assertIsDisplayed()
        composeRule.onNodeWithText("Anika Inc × Strategic Partners").assertIsDisplayed()
    }

    @Test
    fun socialFollowerDashboardSection_rendersMetricsAndQueue() {
        val state = SocialFollowerDashboardState()

        composeRule.setContent {
            AnikaTheme {
                SocialFollowerDashboardSection(
                    state = state,
                    onSaveFacebookInstagramTotals = { _, _ -> },
                    onUpdateQueueItemStatus = { _, _ -> },
                    onAddQueueItem = { _, _ -> },
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("social_follower_dashboard_section").assertIsDisplayed()
        composeRule.onNodeWithTag("fb_views_input").assertIsDisplayed()
        composeRule.onNodeWithTag("ig_views_input").assertIsDisplayed()
        composeRule.onNodeWithTag("save_social_totals_btn").assertIsDisplayed()
    }

    @Test
    fun profileEditorDialog_allowsEditingAndDismissal() {
        var dismissed = false
        var savedProfile: CreatorProfile? = null

        composeRule.setContent {
            AnikaTheme {
                AnikaProfileEditorDialog(
                    profile = AnikaSeedData.profile,
                    onDismiss = { dismissed = true },
                    onSaveProfile = { savedProfile = it },
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("anika_profile_editor_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("close_profile_editor_btn").performClick()
        assertTrue(dismissed)
    }
}
