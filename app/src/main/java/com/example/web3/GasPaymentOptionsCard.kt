package com.example.web3

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

@Composable
fun GasPaymentOptionsCard(
    state: Web3IpCollateralUiState,
    onSelectMode: (GasPaymentMode) -> Unit,
    onRefreshGas: () -> Unit,
    onPaymasterUrlChange: (String) -> Unit,
    onProbePaymaster: () -> Unit,
    onCustomTokenChange: (String, String) -> Unit,
    onSignGasPermit: () -> Unit,
    onCopyApproveEip681: () -> Unit,
    onCopyPermitMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val mode = state.selectedGasMode
    val comparison = state.gasComparison

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("web3_gas_options_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalGasStation,
                        contentDescription = "Alternative Gas Payment Options",
                        tint = brand.amber,
                    )
                    Column {
                        Text(
                            text = "Gas Payment Rails",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Pay Base fees without holding ETH",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Badge(
                    containerColor = if (!mode.requiresEthInWallet) brand.emeraldContainer else brand.amberContainer,
                ) {
                    Text(
                        text = if (!mode.requiresEthInWallet) "NO ETH MODE" else "NATIVE ETH",
                        color = if (!mode.requiresEthInWallet) brand.emerald else brand.amber,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            // Live Fee Comparison & Balances
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (comparison != null) {
                                "Base Gas: ${String.format(Locale.US, "%.4f", comparison.gasPriceGwei)} gwei (${comparison.congestionLevel})"
                            } else {
                                "Base Gas: Tap Sync Gas for live gwei & token balances"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = brand.cyan,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = onRefreshGas,
                            enabled = !state.isBusy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("web3_gas_sync_btn"),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync Gas")
                        }
                    }

                    if (comparison != null) {
                        val ethCostStr = String.format(Locale.US, "%.7f ETH", comparison.ethCost)
                        val usdcStr = if (comparison.usdcCostWithBuffer > 0.0) {
                            String.format(Locale.US, "~$%.4f USDC", comparison.usdcCostWithBuffer)
                        } else {
                            "USD n/a"
                        }
                        Text(
                            text = "Est. anchor tx (${comparison.estimatedGasUnits} gas): $ethCostStr  •  $usdcStr (+${comparison.paymasterBufferPercent.toInt()}% buffer)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BalanceChip("ETH", state.ethBalanceFormatted ?: "—", brand.amber)
                        BalanceChip("USDC", state.usdcBalanceFormatted ?: "—", brand.cyan)
                        BalanceChip("ANIKA", state.anikaBalanceFormatted ?: "—", brand.violet)
                        if (state.customGasTokenAddress.isNotBlank()) {
                            BalanceChip(
                                state.customGasTokenSymbol,
                                state.customGasTokenBalanceFormatted ?: "—",
                                brand.emerald,
                            )
                        }
                    }
                }
            }

            // Mode Selector Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GasPaymentMode.entries.forEach { option ->
                    FilterChip(
                        selected = mode == option,
                        onClick = { onSelectMode(option) },
                        label = { Text(option.shortLabel, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (!option.requiresEthInWallet) brand.emeraldContainer else brand.amberContainer,
                            selectedLabelColor = if (!option.requiresEthInWallet) brand.emerald else brand.amber,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("web3_gas_mode_${option.name}"),
                    )
                }
            }

            // Active Mode Details & Real Actions
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cardBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = mode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    when (mode) {
                        GasPaymentMode.SPONSORED_PAYMASTER -> {
                            OutlinedTextField(
                                value = state.paymasterUrlInput,
                                onValueChange = onPaymasterUrlChange,
                                label = { Text("EIP-7677 Paymaster RPC URL (https://...)") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("web3_paymaster_url_input"),
                            )
                            Button(
                                onClick = onProbePaymaster,
                                enabled = !state.isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = brand.emerald,
                                    contentColor = brand.onEmerald,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("web3_probe_paymaster_btn"),
                            ) {
                                Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Probe Paymaster RPC", fontWeight = FontWeight.Bold)
                            }
                            state.paymasterProbeResult?.let { probe ->
                                Text(
                                    text = "${if (probe.paymasterSupported) "READY" else if (probe.reachable) "RPC ONLY" else "FAILED"}: ${probe.detail}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (probe.paymasterSupported) brand.emerald else brand.amber,
                                    modifier = Modifier.testTag("web3_paymaster_probe_status"),
                                )
                            }
                        }

                        GasPaymentMode.CUSTOM_ERC20 -> {
                            OutlinedTextField(
                                value = state.customGasTokenAddress,
                                onValueChange = { onCustomTokenChange(it, state.customGasTokenSymbol) },
                                label = { Text("Custom Gas Token Contract (0x...)") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("web3_custom_gas_addr_input"),
                            )
                            OutlinedTextField(
                                value = state.customGasTokenSymbol,
                                onValueChange = { onCustomTokenChange(state.customGasTokenAddress, it) },
                                label = { Text("Token Symbol (e.g., DAI, cbBTC, DEGEN)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("web3_custom_gas_sym_input"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onCopyApproveEip681,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("web3_copy_gas_approve_btn"),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Approve URI", maxLines = 1)
                                }
                                Button(
                                    onClick = onSignGasPermit,
                                    enabled = !state.isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = brand.violet,
                                        contentColor = brand.onViolet,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("web3_sign_gas_permit_btn"),
                                ) {
                                    Icon(Icons.Filled.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sign Permit", maxLines = 1)
                                }
                            }
                        }

                        GasPaymentMode.USDC_PAYMASTER,
                        GasPaymentMode.EIP2612_PERMIT_RELAY,
                        GasPaymentMode.ANIKA_GAS_TANK,
                        -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = onSignGasPermit,
                                    enabled = !state.isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = brand.violet,
                                        contentColor = brand.onViolet,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("web3_sign_gas_permit_btn"),
                                ) {
                                    Icon(Icons.Filled.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sign 0-ETH Permit", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onCopyApproveEip681,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("web3_copy_gas_approve_btn"),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Approve URI", maxLines = 1)
                                }
                            }
                        }

                        GasPaymentMode.ETH_NATIVE -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, tint = brand.amber, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Direct EOA mode uses your Base Mainnet ETH balance (${state.ethBalanceFormatted ?: "sync RPC above"}).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    if (!state.gasPermitSignatureHex.isNullOrBlank()) {
                        Surface(
                            color = if (state.gasPermitSignatureVerified) brand.emeraldContainer.copy(alpha = 0.45f) else brand.amberContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("web3_gas_permit_status"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Permit Sig (${if (state.gasPermitSignatureVerified) "Verified" else "Unverified"}): ${state.gasPermitSignatureHex.take(16)}...",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = if (state.gasPermitSignatureVerified) brand.emerald else brand.amber,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedButton(
                                    onClick = { state.gasPermitMessage?.let(onCopyPermitMessage) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Copy")
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Non-ETH gas rails let you sign permits off-chain or prepare ERC-20 allowances instead of spending ETH upfront. Actual sponsored/ERC-20 gas settlement requires an external EIP-7677 bundler or relayer.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BalanceChip(
    symbol: String,
    balanceText: String,
    accent: androidx.compose.ui.graphics.Color,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = "$symbol: $balanceText",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
            ),
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
