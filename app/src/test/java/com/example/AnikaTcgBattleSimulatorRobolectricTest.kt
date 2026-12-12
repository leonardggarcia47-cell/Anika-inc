package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.nexus.AnikaCommerceAndTradingCardsEngine
import com.example.nexus.AnikaCommerceTab
import com.example.nexus.CardArchetype
import com.example.nexus.TcgBattleMove
import com.example.ui.screens.AnikaCommerceAndTradingCardsScreen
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
class AnikaTcgBattleSimulatorRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `counter mechanics grant 1_35x advantage and 0_75x disadvantage along archetype cycle`() {
        val engine = AnikaCommerceAndTradingCardsEngine()
        val cards = engine.state.value.tradingCards
        val leonard = cards.first { it.cardId == "CARD-01" } // ARCHITECT
        val muse = cards.first { it.cardId == "CARD-02" } // AI_ORCHESTRATOR
        val sentinel = cards.first { it.cardId == "CARD-03" } // CHAIN_DEFENSE
        val liquidator = cards.first { it.cardId == "CARD-04" } // LIQUIDATOR

        val adv = AnikaCommerceAndTradingCardsEngine.resolveCounterMatchup(leonard, liquidator)
        assertTrue(adv.isAdvantage)
        assertEquals(1.35, adv.multiplier, 0.001)

        val disadv = AnikaCommerceAndTradingCardsEngine.resolveCounterMatchup(liquidator, leonard)
        assertTrue(disadv.isDisadvantage)
        assertEquals(0.75, disadv.multiplier, 0.001)

        val even = AnikaCommerceAndTradingCardsEngine.resolveCounterMatchup(leonard, sentinel)
        assertFalse(even.isAdvantage)
        assertFalse(even.isDisadvantage)
        assertEquals(1.0, even.multiplier, 0.001)

        assertTrue(muse.archetype.beats(leonard.archetype))
        assertTrue(sentinel.archetype.beats(muse.archetype))
        assertTrue(liquidator.archetype.beats(sentinel.archetype))
    }

    @Test
    fun `battle engine executes special power guard and tracks win upon knockout`() {
        val engine = AnikaCommerceAndTradingCardsEngine()
        engine.selectBattleMatchup(playerCardId = "CARD-01", opponentCardId = "CARD-04")

        val initialOppHp = engine.state.value.battleState.opponentCurrentHp
        engine.executeBattleMove(TcgBattleMove.SPECIAL_ABILITY)

        val afterSpecial = engine.state.value.battleState
        assertTrue(afterSpecial.opponentCurrentHp < initialOppHp)
        assertEquals(2, afterSpecial.playerSpecialCooldown)
        assertEquals(2, afterSpecial.turnNumber)

        engine.executeBattleMove(TcgBattleMove.GUARD)
        val afterGuard = engine.state.value.battleState
        assertEquals(1, afterGuard.playerSpecialCooldown)

        var safety = 0
        while (!engine.state.value.battleState.isBattleOver && safety < 20) {
            val cd = engine.state.value.battleState.playerSpecialCooldown
            engine.executeBattleMove(
                if (cd == 0) TcgBattleMove.SPECIAL_ABILITY else TcgBattleMove.BASIC_ATTACK
            )
            safety++
        }

        val finished = engine.state.value.battleState
        assertTrue(finished.isBattleOver)
        assertEquals("CARD-01", finished.winnerCardId)
        assertEquals(1, finished.winsCount)
        assertEquals(0, finished.opponentCurrentHp)
    }

    @Test
    fun `minted trading card can enter battle arena directly`() {
        val engine = AnikaCommerceAndTradingCardsEngine()
        engine.addNewTradingCard(
            name = "Base Chain Shield",
            role = "Chain Defense Guardian",
            rarity = "SECRET RARE",
            hp = 175,
            attack = 135,
            defense = 165,
            archetype = CardArchetype.CHAIN_DEFENSE,
        )
        val minted = engine.state.value.tradingCards.first()
        engine.startBattleWithCard(minted.cardId)

        assertEquals(AnikaCommerceTab.BATTLE_SIMULATOR, engine.state.value.activeTab)
        assertEquals(minted.cardId, engine.state.value.battleState.playerCardId)
        assertEquals("CARD-02", engine.state.value.battleState.opponentCardId) // CHAIN_DEFENSE beats AI_ORCHESTRATOR
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `battle arena ui renders fighters counter banner and updates hp on attack`() {
        val engine = AnikaCommerceAndTradingCardsEngine()
        engine.selectTab(AnikaCommerceTab.BATTLE_SIMULATOR)

        composeRule.setContent {
            val state by engine.state.collectAsState()
            AnikaCommerceAndTradingCardsScreen(
                state = state,
                onSelectTab = engine::selectTab,
                onDismissBanner = engine::dismissBanner,
                onNavigateBack = {},
                onSyncChannel = engine::syncMultichannelApi,
                onMintCard = { n, r, rar, hp, atk, def -> engine.addNewTradingCard(n, r, rar, hp, atk, def) },
                onOptimizeRetail = engine::optimizeRetailReadiness,
                onSelectBattleMatchup = engine::selectBattleMatchup,
                onStartBattleWithCard = engine::startBattleWithCard,
                onSwapBattleSides = engine::swapBattleCards,
                onExecuteBattleMove = engine::executeBattleMove,
                onResetBattle = engine::resetBattle,
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tcg_battle_arena_list").performScrollToNode(androidx.compose.ui.test.hasText("COUNTER ADVANTAGE (+35%)"))
        composeRule.onNodeWithTag("battle_counter_banner").assertIsDisplayed()
        composeRule.onNodeWithText("COUNTER ADVANTAGE (+35%)").assertIsDisplayed()
        composeRule.onNodeWithTag("tcg_battle_arena_list").performScrollToNode(hasTestTag("battle_opponent_card"))
        composeRule.onNodeWithTag("battle_opponent_hp_text").assertTextContains("160 / 160")

        composeRule.onNodeWithTag("tcg_battle_arena_list").performScrollToNode(androidx.compose.ui.test.hasText("Battle Commands"))
        composeRule.onNodeWithTag("battle_attack_button").performClick()
        composeRule.waitForIdle()

        assertTrue(engine.state.value.battleState.opponentCurrentHp < 160)
        composeRule.onNodeWithTag("tcg_battle_arena_list").performScrollToNode(androidx.compose.ui.test.hasText("Battle Commands"))
        composeRule.onNodeWithTag("battle_reset_button").performClick()
        composeRule.waitForIdle()
        assertEquals(160, engine.state.value.battleState.opponentCurrentHp)

        composeRule.onNodeWithTag("tcg_battle_arena_list").performScrollToNode(androidx.compose.ui.test.hasText("ANIKA TCG BATTLE SIMULATOR"))
        composeRule.onNodeWithTag("battle_record_badge").assertIsDisplayed()
    }
}
