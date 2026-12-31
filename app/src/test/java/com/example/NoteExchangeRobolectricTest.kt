package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.noteexchange.NoteExchangeEngine
import com.example.noteexchange.NoteExchangeListing
import com.example.noteexchange.NoteExchangeType
import com.example.ui.components.NoteExchangeSection
import com.example.ui.theme.AnikaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NoteExchangeRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_note_exchange_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun noteExchangeEngine_evaluatesBilateralSwapAndCashBoot() {
        val swap = NoteExchangeEngine.evaluateBilateralSwap(
            noteAFace = 500000.0,
            noteARate = 4.35,
            noteADays = 90,
            noteBFace = 515000.0,
            noteBRate = 4.85,
            noteBDays = 120,
            benchmarkDiscountRate = 4.25,
        )

        assertTrue(swap.noteAPresentValueUsd > 0.0)
        assertTrue(swap.noteBPresentValueUsd > 0.0)
        assertTrue(swap.presentValueDifferentialUsd > 0.0)
        assertTrue(swap.cashBootPayingParty.isNotBlank())
        assertEquals(50, swap.settlementSpreadBps)
        assertTrue(swap.isUcc3NegotiableMutual)
        assertEquals(64, swap.evaluationSha256.length)

        val allNotes = swap.statutoryNotes.joinToString(" ")
        assertTrue(allNotes.contains("UCC § 3-201"))
        assertTrue(allNotes.contains("UCC § 3-416"))
        assertFalse(allNotes.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun noteExchangeEngine_calculatesRepoFacility() {
        val repo = NoteExchangeEngine.calculateRepoFacility(
            noteFaceUsd = 1000000.0,
            haircutPct = 2.0,
            termDays = 30,
            repoRatePct = 4.5,
        )

        assertEquals(980000.0, repo.purchasePriceUsd, 0.001)
        assertTrue(repo.repoInterestUsd > 0.0)
        assertEquals(repo.purchasePriceUsd + repo.repoInterestUsd, repo.repurchasePriceUsd, 0.001)
        assertEquals(30, repo.termDays)
        assertNotNull(repo.repurchaseDateIso)
        assertEquals(64, repo.calculationSha256.length)
    }

    @Test
    fun noteExchangeEngine_managesListingsAndExecutesExchange() {
        val listings = NoteExchangeEngine.loadListings(context)
        assertEquals(3, listings.size)

        val target = listings.first()
        val (docket, updatedDockets) = NoteExchangeEngine.executeNoteExchange(
            context = context,
            listingId = target.listingId,
            exchangeType = target.exchangeType,
            sellerParty = target.holderPartyName,
            buyerParty = "ANIKA Secondary Treasury Desk",
            noteSummary = "${target.noteTitle} ($${target.faceValueUsd})",
            settlementAmountUsd = target.askingPriceUsd,
            cashBootUsd = 0.0,
            settlementRail = "FedNow Instant Credit",
        )

        assertNotNull(docket)
        assertEquals(64, docket.docketSha256.length)
        assertTrue(updatedDockets.any { it.docketId == docket.docketId })

        val reloadListings = NoteExchangeEngine.loadListings(context)
        val matchedListing = reloadListings.find { it.listingId == target.listingId }
        assertNotNull(matchedListing)
        assertEquals("SETTLED", matchedListing?.status)

        val chain = NoteExchangeEngine.verifyExchangeChain(context)
        assertTrue(chain.isIntact)
        assertEquals(updatedDockets.size, chain.totalDockets)
        assertFalse(chain.message.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun noteExchangeSection_rendersAndSwitchesTabs() {
        composeRule.setContent {
            AnikaTheme {
                NoteExchangeSection(
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("note_exchange_section").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_nex_swap").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_nex_ledger").performClick()
        composeRule.waitForIdle()
    }
}
