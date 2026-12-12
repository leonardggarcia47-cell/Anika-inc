package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nexus.AnikaCommerceAndTradingCardsEngine
import com.example.nexus.AnikaTradingCard
import com.example.nexus.TcgBattleMove
import com.example.nexus.TcgBattleState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TcgBattleArenaTab(
    cards: List<AnikaTradingCard>,
    battleState: TcgBattleState,
    onSelectMatchup: (playerCardId: String, opponentCardId: String) -> Unit,
    onSwapSides: () -> Unit,
    onExecuteMove: (TcgBattleMove) -> Unit,
    onResetBattle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playerCard = cards.firstOrNull { it.cardId == battleState.playerCardId } ?: cards.firstOrNull()
    val opponentCard = cards.firstOrNull { it.cardId == battleState.opponentCardId }
        ?: cards.firstOrNull { it.cardId != playerCard?.cardId }
        ?: playerCard

    if (playerCard == null || opponentCard == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Mint or load ANIKA Trading Cards to enter the Battle Arena.")
        }
        return
    }

    val counterMatchup = AnikaCommerceAndTradingCardsEngine.resolveCounterMatchup(playerCard, opponentCard)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tcg_battle_arena_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Arena Header & Scoreboard
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                )
                            )
                        )
                        .padding(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ANIKA TCG BATTLE SIMULATOR",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 1.sp,
                                ),
                            )
                            Text(
                                text = "Turn ${battleState.turnNumber} • Power & Counter Duel",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = "W ${battleState.winsCount} • L ${battleState.lossesCount}",
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("battle_record_badge"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Counter Cycle: Architect > Collateral Enforcer > Chain Defense > AI Orchestrator > Architect",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        ),
                    )
                }
            }
        }

        // 2. Fighter Selectors (Your Card & Opponent Card)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Select Matchup Fighters",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        FilledTonalButton(
                            onClick = onSwapSides,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("battle_swap_sides_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Swap Sides", fontSize = 12.sp)
                        }
                    }

                    Text(
                        text = "Your Fighter",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(cards, key = { "p_${it.cardId}" }) { card ->
                            FilterChip(
                                selected = card.cardId == playerCard.cardId,
                                onClick = {
                                    if (card.cardId != playerCard.cardId) {
                                        onSelectMatchup(card.cardId, opponentCard.cardId)
                                    }
                                },
                                label = {
                                    Text(
                                        text = "${card.characterName} (${card.archetype.displayName})",
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("player_pick_${card.cardId}"),
                            )
                        }
                    }

                    Text(
                        text = "Opponent Fighter",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                        ),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(cards, key = { "o_${it.cardId}" }) { card ->
                            FilterChip(
                                selected = card.cardId == opponentCard.cardId,
                                onClick = {
                                    if (card.cardId != opponentCard.cardId) {
                                        onSelectMatchup(playerCard.cardId, card.cardId)
                                    }
                                },
                                label = {
                                    Text(
                                        text = "${card.characterName} (${card.archetype.displayName})",
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("opponent_pick_${card.cardId}"),
                            )
                        }
                    }
                }
            }
        }

        // 3. Counter Matchup Indicator Banner
        item {
            val bannerBg = when {
                counterMatchup.isAdvantage -> MaterialTheme.colorScheme.tertiaryContainer
                counterMatchup.isDisadvantage -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.secondaryContainer
            }
            val bannerFg = when {
                counterMatchup.isAdvantage -> MaterialTheme.colorScheme.onTertiaryContainer
                counterMatchup.isDisadvantage -> MaterialTheme.colorScheme.onErrorContainer
                else -> MaterialTheme.colorScheme.onSecondaryContainer
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("battle_counter_banner"),
                shape = RoundedCornerShape(12.dp),
                color = bannerBg,
                border = BorderStroke(1.dp, bannerFg.copy(alpha = 0.25f)),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = counterMatchup.relationLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = bannerFg,
                        ),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = counterMatchup.detailText,
                        style = MaterialTheme.typography.bodySmall.copy(color = bannerFg),
                    )
                }
            }
        }

        // 4. Victory / Defeat Result Card
        item {
            AnimatedVisibility(visible = battleState.isBattleOver && battleState.winnerLabel != null) {
                val playerWon = battleState.winnerCardId == playerCard.cardId
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("battle_outcome_banner"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (playerWon) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                    ),
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = if (playerWon) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = if (playerWon) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (playerWon) "VICTORY" else "DEFEAT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                    ),
                                )
                                Text(
                                    text = battleState.winnerLabel.orEmpty(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                        Button(
                            onClick = onResetBattle,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("battle_rematch_button"),
                        ) {
                            Text("Rematch")
                        }
                    }
                }
            }
        }

        // 5. Responsive Fighter Face-Off Cards
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wideLayout = maxWidth >= 540.dp
                if (wideLayout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ArenaFighterCard(
                            label = "YOUR CARD",
                            card = playerCard,
                            currentHp = battleState.playerCurrentHp,
                            maxHp = battleState.playerMaxHp,
                            shieldActive = battleState.playerShieldActive,
                            lastHitTaken = battleState.lastOpponentDamageDealt,
                            isPlayer = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("battle_player_card"),
                        )
                        ArenaFighterCard(
                            label = "OPPONENT",
                            card = opponentCard,
                            currentHp = battleState.opponentCurrentHp,
                            maxHp = battleState.opponentMaxHp,
                            shieldActive = battleState.opponentShieldActive,
                            lastHitTaken = battleState.lastPlayerDamageDealt,
                            isPlayer = false,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("battle_opponent_card"),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ArenaFighterCard(
                            label = "OPPONENT",
                            card = opponentCard,
                            currentHp = battleState.opponentCurrentHp,
                            maxHp = battleState.opponentMaxHp,
                            shieldActive = battleState.opponentShieldActive,
                            lastHitTaken = battleState.lastPlayerDamageDealt,
                            isPlayer = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("battle_opponent_card"),
                        )
                        ArenaFighterCard(
                            label = "YOUR CARD",
                            card = playerCard,
                            currentHp = battleState.playerCurrentHp,
                            maxHp = battleState.playerMaxHp,
                            shieldActive = battleState.playerShieldActive,
                            lastHitTaken = battleState.lastOpponentDamageDealt,
                            isPlayer = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("battle_player_card"),
                        )
                    }
                }
            }
        }

        // 6. Action Command Bar
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Battle Commands",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onExecuteMove(TcgBattleMove.BASIC_ATTACK) },
                            enabled = !battleState.isBattleOver,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("battle_attack_button"),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Basic Strike", fontWeight = FontWeight.Bold)
                        }

                        val specialReady = !battleState.isBattleOver && battleState.playerSpecialCooldown == 0
                        Button(
                            onClick = { onExecuteMove(TcgBattleMove.SPECIAL_ABILITY) },
                            enabled = specialReady,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("battle_special_button"),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (battleState.playerSpecialCooldown > 0) {
                                    "Special (${battleState.playerSpecialCooldown}t CD)"
                                } else {
                                    "Special Power"
                                },
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        FilledTonalButton(
                            onClick = { onExecuteMove(TcgBattleMove.GUARD) },
                            enabled = !battleState.isBattleOver,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("battle_guard_button"),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guard & Heal", fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = onResetBattle,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("battle_reset_button"),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Duel")
                        }
                    }
                    Text(
                        text = "Special Ability: ${playerCard.primaryAbility} — ${playerCard.specialPowerDescription}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        ),
                    )
                }
            }
        }

        // 7. Combat Log
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("battle_combat_log"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Turn-by-Turn Combat Log",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    battleState.battleLog.forEachIndexed { index, entry ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = if (index == 0) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                        ) {
                            Text(
                                text = entry,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 11.sp,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaFighterCard(
    label: String,
    card: AnikaTradingCard,
    currentHp: Int,
    maxHp: Int,
    shieldActive: Boolean,
    lastHitTaken: Int?,
    isPlayer: Boolean,
    modifier: Modifier = Modifier,
) {
    val hpFraction = if (maxHp > 0) (currentHp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedHp by animateFloatAsState(targetValue = hpFraction, label = "hp_progress")
    val borderColor = if (isPlayer) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.5.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isPlayer) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        text = "$label • ${card.archetype.displayName}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (isPlayer) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                        ),
                    )
                }

                if (lastHitTaken != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = "-$lastHitTaken HP",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.characterName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${card.titleRole} • ${card.rarityTier}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (shieldActive) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = "Shield Active", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("SHIELD", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "HP",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "$currentHp / $maxHp",
                    modifier = Modifier.testTag(if (isPlayer) "battle_player_hp_text" else "battle_opponent_hp_text"),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { animatedHp },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = when {
                    hpFraction > 0.5f -> MaterialTheme.colorScheme.primary
                    hpFraction > 0.25f -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.error
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatPill("ATK", "${card.attackPower}", Modifier.weight(1f))
                StatPill("DEF", "${card.defensePower}", Modifier.weight(1f))
                StatPill("BEATS", card.archetype.displayName.take(10), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(label, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
