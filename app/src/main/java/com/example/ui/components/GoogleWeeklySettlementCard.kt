package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.GooglePartnershipConfig
import com.example.wallet.GoogleWeeklySettlementEngine
import java.text.NumberFormat
import java.util.Locale

@Composable
fun GoogleWeeklySettlementCard(
    config: GooglePartnershipConfig,
    ethPriceUsd: Double?,
    isDispatching: Boolean,
    lastMessage: String?,
    onDispatchPayout: (payoutEth: String, payoutUsd: Double) -> Unit,
    onCopyText: (label: String, value: String) -> Unit,
    onDismissMessage: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val currencyFmt = rememberNumberFormat()
    val netUsd = GoogleWeeklySettlementEngine.calculateWeeklyShare(config.accumulatedGrossUsd, config.sharePercent)
    val ethAmount = GoogleWeeklySettlementEngine.ethEquivalentFromUsd(netUsd, ethPriceUsd)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("google_weekly_settlement_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(brand.emeraldContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Payments,
                            contentDescription = "Google Weekly Partnership Settlement",
                            tint = brand.emerald,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "WEEKLY GOOGLE PARTNERSHIP SETTLEMENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Google LLC • 18.5% Revenue Share",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Badge(containerColor = brand.emeraldContainer) {
                    Text(
                        text = "EVERY 7 DAYS",
                        color = brand.emerald,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Text(
                text = "Automated weekly settlement of developer platform revenue share sent directly to Google's Base Mainnet developer treasury on Chain ID 8453.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Gross Weekly App & API Revenue:", style = MaterialTheme.typography.bodySmall)
                        Text(currencyFmt.format(config.accumulatedGrossUsd), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Google Share Percentage:", style = MaterialTheme.typography.bodySmall)
                        Text("${config.sharePercent}%", style = MaterialTheme.typography.bodySmall, color = brand.emerald, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = brand.cardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Net Weekly Payout:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${currencyFmt.format(netUsd)} (~${ethAmount.toPlainString()} ETH)",
                            style = MaterialTheme.typography.titleSmall,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("google_weekly_payout_amount_text"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = brand.cyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Weekly Schedule:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "Last: ${config.lastPayoutUtc.take(10)} • Next: ${config.nextScheduledPayoutUtc.take(10)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = brand.cyan,
                            modifier = Modifier.testTag("google_weekly_schedule_text"),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GOOGLE DEVELOPER TREASURY (BASE 8453)",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )
                    Text(
                        text = config.googleTreasuryAddress,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("google_treasury_address_text"),
                    )
                }
                IconButton(
                    onClick = { onCopyText("Google Developer Treasury Address", config.googleTreasuryAddress) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("copy_google_treasury_btn"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Google Treasury Address")
                }
            }

            if (!lastMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = lastMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.emerald,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissMessage,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss status message",
                                tint = brand.emerald,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onDispatchPayout(ethAmount.toPlainString(), netUsd) },
                enabled = !isDispatching,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("dispatch_google_weekly_payout_btn"),
            ) {
                if (isDispatching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Dispatching Weekly Settlement...")
                } else {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Dispatch Weekly Google Payout via Base Mainnet")
                }
            }
        }
    }
}

@Composable
private fun rememberNumberFormat(): NumberFormat {
    return remember { NumberFormat.getCurrencyInstance(Locale.US) }
}
