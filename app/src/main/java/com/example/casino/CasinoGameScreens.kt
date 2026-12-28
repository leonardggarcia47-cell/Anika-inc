package com.example.casino

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalAnikaBrandColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CasinoSlotsScreen(viewModel: CasinoViewModel, state: CasinoState) {
    val brand = LocalAnikaBrandColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("casino_slots_screen")
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "LUCKY 7s SLOT MACHINE",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = brand.amber,
                ),
            )
            Text(
                text = "Match 2 or 3 symbols to win up to 50x your bet",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(2.dp, if (state.lastSlotWin > 0L) brand.emerald else brand.amber),
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                state.slotReels.forEachIndexed { idx, symbol ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(84.dp)
                            .testTag("slot_reel_$idx"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = symbol, fontSize = 40.sp)
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "PAYTABLE",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = brand.amber,
                )
                PaytableRow("7️⃣ 7️⃣ 7️⃣", "50x Jackpot")
                PaytableRow("💎 💎 💎", "25x")
                PaytableRow("⭐ ⭐ ⭐", "15x")
                PaytableRow("Any 3 Matching", "10x")
                PaytableRow("Any 2 Matching", "2x")
            }
        }

        if (state.isSpinning) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = brand.amber)
            }
        } else {
            Button(
                onClick = { viewModel.spinSlots() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = brand.amber,
                    contentColor = brand.onAmber,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("spin_slots_btn"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = "SPIN REELS (${state.currentBet} Chips)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun PaytableRow(combo: String, payout: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(combo, style = MaterialTheme.typography.bodySmall)
        Text(
            text = payout,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = LocalAnikaBrandColors.current.emerald,
        )
    }
}

@Composable
fun CasinoBlackjackScreen(viewModel: CasinoViewModel, state: CasinoState) {
    val brand = LocalAnikaBrandColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("casino_blackjack_screen")
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "BLACKJACK 21",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = brand.amber,
                ),
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Natural 21 pays 3:2 • Dealer stands on 17",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Dealer Hand", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        if (state.bjDealerHand.isNotEmpty()) {
                            Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    text = "Score: ${state.bjDealerVisibleScore}",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (state.bjDealerHand.isEmpty()) {
                            Text(
                                text = "Ready to deal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            state.bjDealerHand.forEach { card -> BjCardView(card) }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Your Hand", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        if (state.bjPlayerHand.isNotEmpty()) {
                            Badge(containerColor = brand.amberContainer) {
                                Text(
                                    text = "Score: ${state.bjPlayerScore}",
                                    color = brand.amber,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (state.bjPlayerHand.isEmpty()) {
                            Text(
                                text = "Choose a bet above and tap Deal Cards",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            state.bjPlayerHand.forEach { card -> BjCardView(card) }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.bjGameState == BjGameState.BETTING || state.bjGameState == BjGameState.ROUND_OVER) {
                Button(
                    onClick = { viewModel.startBlackjackGame() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = brand.amber,
                        contentColor = brand.onAmber,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("bj_deal_btn"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("DEAL CARDS (${state.currentBet} Chips)", fontWeight = FontWeight.Bold)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { viewModel.bjHit() },
                        enabled = state.bjGameState == BjGameState.PLAYING,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("bj_hit_btn"),
                    ) {
                        Text("HIT", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { viewModel.bjStand() },
                        enabled = state.bjGameState == BjGameState.PLAYING,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brand.emerald,
                            contentColor = brand.onEmerald,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("bj_stand_btn"),
                    ) {
                        Text("STAND", fontWeight = FontWeight.Bold)
                    }
                    if (state.canDoubleDown) {
                        OutlinedButton(
                            onClick = { viewModel.bjDoubleDown() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("bj_double_btn"),
                        ) {
                            Text("2x", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BjCardView(card: BjCard) {
    val isRedSuit = card.suit == "♥" || card.suit == "♦"
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (card.faceUp) MaterialTheme.colorScheme.inverseSurface else MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.size(58.dp, 82.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
            if (card.faceUp) {
                val inkColor = if (isRedSuit) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.inverseOnSurface
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = card.rank,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = inkColor,
                        ),
                    )
                    Text(
                        text = card.suit,
                        style = MaterialTheme.typography.titleMedium.copy(color = inkColor),
                    )
                }
            } else {
                Text("★", fontSize = 24.sp, color = LocalAnikaBrandColors.current.amber)
            }
        }
    }
}

@Composable
fun CasinoRouletteScreen(viewModel: CasinoViewModel, state: CasinoState) {
    val brand = LocalAnikaBrandColors.current
    val wheelBorderColor = when (state.rouletteWinningColor) {
        RouletteColor.GREEN -> brand.emerald
        RouletteColor.RED -> MaterialTheme.colorScheme.error
        RouletteColor.BLACK -> MaterialTheme.colorScheme.outline
        null -> brand.amber
    }
    val wheelBgColor = when (state.rouletteWinningColor) {
        RouletteColor.GREEN -> brand.emeraldContainer
        RouletteColor.RED -> MaterialTheme.colorScheme.errorContainer
        RouletteColor.BLACK -> MaterialTheme.colorScheme.surfaceContainerHighest
        null -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("casino_roulette_screen")
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "EUROPEAN ROULETTE",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = brand.amber,
                ),
            )
            Text(
                text = "Single-zero wheel • Straight number pays 36x",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = CircleShape,
                color = wheelBgColor,
                border = BorderStroke(3.dp, wheelBorderColor),
                modifier = Modifier
                    .size(136.dp)
                    .testTag("roulette_wheel_result"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (state.isSpinningWheel) {
                        CircularProgressIndicator(color = brand.amber)
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = state.rouletteWinningColor?.name ?: "WHEEL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = if (state.rouletteWinningNumber >= 0) "${state.rouletteWinningNumber}" else "—",
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = brand.amber,
                            )
                        }
                    }
                }
            }

            if (state.recentRouletteNumbers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.recentRouletteNumbers.forEach { n ->
                        val c = viewModel.colorForRouletteNumber(n)
                        Surface(
                            shape = CircleShape,
                            color = when (c) {
                                RouletteColor.GREEN -> brand.emeraldContainer
                                RouletteColor.RED -> MaterialTheme.colorScheme.errorContainer
                                RouletteColor.BLACK -> MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("$n", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Bet Selection:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RouletteBetType.entries.forEach { type ->
                    FilterChip(
                        selected = state.rouletteBetType == type,
                        onClick = { viewModel.setRouletteBet(type) },
                        label = { Text("${type.label} (${type.payoutText})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.amberContainer,
                            selectedLabelColor = brand.amber,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("roulette_bet_${type.name}"),
                    )
                }
            }

            if (state.rouletteBetType == RouletteBetType.STRAIGHT) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Picked Number (0–36):", style = MaterialTheme.typography.labelMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.setRouletteStraightNumber((state.rouletteBetNumber - 1).coerceAtLeast(0)) },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("roulette_num_minus"),
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease number")
                                }
                                Text(
                                    text = "${state.rouletteBetNumber}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.amber,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                )
                                IconButton(
                                    onClick = { viewModel.setRouletteStraightNumber((state.rouletteBetNumber + 1).coerceAtMost(36)) },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("roulette_num_plus"),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase number")
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(0, 7, 11, 17, 23, 32).forEach { fav ->
                                FilterChip(
                                    selected = state.rouletteBetNumber == fav,
                                    onClick = { viewModel.setRouletteStraightNumber(fav) },
                                    label = { Text("#$fav") },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { viewModel.spinRoulette() },
                enabled = !state.isSpinningWheel,
                colors = ButtonDefaults.buttonColors(
                    containerColor = brand.amber,
                    contentColor = brand.onAmber,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("spin_roulette_btn"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("SPIN ROULETTE (${state.currentBet} Chips)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CasinoDiceScreen(viewModel: CasinoViewModel, state: CasinoState) {
    val brand = LocalAnikaBrandColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("casino_dice_screen")
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "LUCKY DICE",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = brand.amber,
                ),
            )
            Text(
                text = "Total: ${state.dice1 + state.dice2} • Call the roll outcome",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                DieFaceCard(value = state.dice1, pipColor = brand.amber)
                DieFaceCard(value = state.dice2, pipColor = brand.amber)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Select Outcome:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DiceGuess.entries.forEach { guess ->
                    FilterChip(
                        selected = state.diceGuess == guess,
                        onClick = { viewModel.setDiceGuess(guess) },
                        label = { Text("${guess.label} (${guess.payoutText})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.amberContainer,
                            selectedLabelColor = brand.amber,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dice_guess_${guess.name}"),
                    )
                }
            }

            Button(
                onClick = { viewModel.rollDice() },
                enabled = !state.isRollingDice,
                colors = ButtonDefaults.buttonColors(
                    containerColor = brand.amber,
                    contentColor = brand.onAmber,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("roll_dice_btn"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("ROLL DICE (${state.currentBet} Chips)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DieFaceCard(value: Int, pipColor: Color) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(2.dp, brand.amber),
        modifier = Modifier.size(92.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            val left = size.width * 0.2f
            val midX = size.width * 0.5f
            val right = size.width * 0.8f
            val top = size.height * 0.2f
            val midY = size.height * 0.5f
            val bottom = size.height * 0.8f
            val radius = size.minDimension * 0.1f

            val pips = when (value) {
                1 -> listOf(Offset(midX, midY))
                2 -> listOf(Offset(left, top), Offset(right, bottom))
                3 -> listOf(Offset(left, top), Offset(midX, midY), Offset(right, bottom))
                4 -> listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
                5 -> listOf(Offset(left, top), Offset(right, top), Offset(midX, midY), Offset(left, bottom), Offset(right, bottom))
                else -> listOf(Offset(left, top), Offset(right, top), Offset(left, midY), Offset(right, midY), Offset(left, bottom), Offset(right, bottom))
            }
            pips.forEach { center ->
                drawCircle(color = pipColor, radius = radius, center = center)
            }
        }
    }
}

@Composable
fun CasinoCashierScreen(viewModel: CasinoViewModel, state: CasinoState) {
    val brand = LocalAnikaBrandColors.current
    val fmt = NumberFormat.getNumberInstance(Locale.US)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("casino_cashier_screen")
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "VIRTUAL CHIP CASHIER",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                color = brand.amber,
            ),
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Available Bankroll",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${fmt.format(state.chipBalance)} Chips",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = brand.amber,
                    ),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Won: ${fmt.format(state.totalWon)}", color = brand.emerald)
                    Text("Total Lost: ${fmt.format(state.totalLost)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Biggest Win: ${fmt.format(state.biggestWin)}", color = brand.amber)
                    Text("Rounds Played: ${state.gamesPlayed}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val netSign = if (state.netChipProfit > 0L) "+" else ""
                Text(
                    text = "Net Profit (Virtual Chips): $netSign${fmt.format(state.netChipProfit)}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = if (state.netChipProfit >= 0L) brand.emerald else MaterialTheme.colorScheme.error,
                )
            }
        }

        Button(
            onClick = { viewModel.claimDailyBonus() },
            colors = ButtonDefaults.buttonColors(
                containerColor = brand.amber,
                contentColor = brand.onAmber,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("claim_bonus_chips_btn"),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Filled.MonetizationOn, contentDescription = stringResource(R.string.cd_bonus_chips))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Claim 500 Free Virtual Chips", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
            onClick = { viewModel.resetBankroll() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("reset_bankroll_btn"),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Reset Bankroll to 1,000 Chips", fontWeight = FontWeight.SemiBold)
        }

        CasinoRecordsAndExportSection(
            viewModel = viewModel,
            state = state,
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Entertainment only: all chips in Casino Royale are virtual play chips with no real-money wagering, deposits, or cash payouts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}
