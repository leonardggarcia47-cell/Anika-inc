package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.casino.BjCard
import com.example.casino.BjGameState
import com.example.casino.CasinoAppScreen
import com.example.casino.CasinoTab
import com.example.casino.CasinoViewModel
import com.example.casino.DiceGuess
import com.example.casino.InMemoryCasinoChipStore
import com.example.casino.PersistedCasinoProfile
import com.example.casino.PrefsCasinoChipStore
import com.example.casino.RouletteBetType
import com.example.casino.RouletteColor
import com.example.casino.calculateBlackjackScore
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

import androidx.compose.ui.test.performScrollTo
import kotlinx.coroutines.test.UnconfinedTestDispatcher

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class CasinoRoyaleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `blackjack score handles multiple aces properly`() {
        val soft21 = listOf(BjCard("♠", "A", 11), BjCard("♥", "K", 10))
        assertEquals(21, calculateBlackjackScore(soft21))

        val doubleAce = listOf(BjCard("♠", "A", 11), BjCard("♦", "A", 11), BjCard("♣", "9", 9))
        assertEquals(21, calculateBlackjackScore(doubleAce))

        val bustHandled = listOf(BjCard("♠", "A", 11), BjCard("♦", "9", 9), BjCard("♣", "5", 5))
        assertEquals(15, calculateBlackjackScore(bustHandled))
    }

    @Test
    fun `slots spin updates chips and persists to store`() = runTest(testDispatcher) {
        val store = InMemoryCasinoChipStore(PersistedCasinoProfile(chipBalance = 1_000L))
        val vm = CasinoViewModel(chipStore = store, random = Random(42), animStepMs = 0L)

        vm.setBet(50L)
        vm.spinSlots()
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(1, state.gamesPlayed)
        assertEquals(state.chipBalance, store.load().chipBalance)
        assertTrue(state.totalWon > 0L || state.totalLost == 50L)
    }

    @Test
    fun `roulette straight bet pays 36x on hit and tracks color`() = runTest(testDispatcher) {
        val fixedZeroRandom = object : Random() {
            override fun nextBits(bitCount: Int): Int = 0
            override fun nextInt(from: Int, until: Int): Int = from // always picks 0
        }
        val store = InMemoryCasinoChipStore(PersistedCasinoProfile(chipBalance = 1_000L))
        val vm = CasinoViewModel(chipStore = store, random = fixedZeroRandom, animStepMs = 0L)

        vm.setBet(10L)
        vm.setRouletteStraightNumber(0)
        vm.spinRoulette()
        advanceUntilIdle()

        val s = vm.state.value
        assertEquals(0, s.rouletteWinningNumber)
        assertEquals(RouletteColor.GREEN, s.rouletteWinningColor)
        assertEquals(1_350L, s.chipBalance) // 1000 - 10 + 360
        assertEquals(360L, s.biggestWin)
    }

    @Test
    fun `dice doubles guess pays 5x when dice match`() = runTest(testDispatcher) {
        val doubleSixRandom = object : Random() {
            override fun nextBits(bitCount: Int): Int = 0
            override fun nextInt(from: Int, until: Int): Int = 6 // 6 and 6
        }
        val store = InMemoryCasinoChipStore(PersistedCasinoProfile(chipBalance = 500L))
        val vm = CasinoViewModel(chipStore = store, random = doubleSixRandom, animStepMs = 0L)

        vm.setBet(20L)
        vm.setDiceGuess(DiceGuess.DOUBLES)
        vm.rollDice()
        advanceUntilIdle()

        val s = vm.state.value
        assertEquals(6, s.dice1)
        assertEquals(6, s.dice2)
        assertEquals(580L, s.chipBalance) // 500 - 20 + 100
    }

    @Test
    fun `prefs chip store saves and reloads bankroll across instances`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PrefsCasinoChipStore(context)
        store.save(PersistedCasinoProfile(chipBalance = 2_450L, totalWon = 1_800L, totalLost = 350L, biggestWin = 900L, gamesPlayed = 14))

        val reloaded = PrefsCasinoChipStore(context).load()
        assertEquals(2_450L, reloaded.chipBalance)
        assertEquals(1_800L, reloaded.totalWon)
        assertEquals(350L, reloaded.totalLost)
        assertEquals(900L, reloaded.biggestWin)
        assertEquals(14, reloaded.gamesPlayed)
    }

    @Test
    fun `ui navigation works across all casino tabs and cashier bonus updates chips`() {
        val store = InMemoryCasinoChipStore(PersistedCasinoProfile(chipBalance = 1_000L))
        val vm = CasinoViewModel(chipStore = store, random = Random(7), animStepMs = 0L)

        composeTestRule.setContent {
            AnikaTheme(darkTheme = true) {
                CasinoAppScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("casino_lobby_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("1,000 Chips").assertIsDisplayed()

        // Navigate to Slots
        composeTestRule.onNodeWithTag("lobby_play_slots_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("casino_slots_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("spin_slots_btn").performScrollTo().assertIsDisplayed()

        // Navigate to Blackjack
        composeTestRule.onNodeWithTag(CasinoTab.BLACKJACK.testTag).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("casino_blackjack_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bj_deal_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(
            vm.state.value.bjGameState == BjGameState.PLAYING ||
                vm.state.value.bjGameState == BjGameState.ROUND_OVER,
        )

        // Navigate to Roulette & test Straight number picker
        composeTestRule.onNodeWithTag(CasinoTab.ROULETTE.testTag).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("casino_roulette_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("roulette_bet_${RouletteBetType.STRAIGHT.name}").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("roulette_num_plus").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(18, vm.state.value.rouletteBetNumber)

        // Navigate to Dice
        composeTestRule.onNodeWithTag(CasinoTab.DICE.testTag).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("casino_dice_screen").assertIsDisplayed()

        // Open Cashier via top-bar chip pill & claim 500 chips
        composeTestRule.onNodeWithTag("casino_cashier_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("casino_cashier_screen").assertIsDisplayed()
        val beforeBonus = vm.state.value.chipBalance
        composeTestRule.onNodeWithTag("claim_bonus_chips_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(beforeBonus + 500L, vm.state.value.chipBalance)
    }
}
