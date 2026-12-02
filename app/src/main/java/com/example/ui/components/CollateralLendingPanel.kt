package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lending.CollateralLedgerState
import com.example.lending.IpValuationEngine
import com.example.lending.IpValuationResult
import com.example.lending.RemoteAuthVerificationResult
import com.example.lending.RemoteWithdrawResult
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.TokenCollateralCheckResult
import java.text.NumberFormat
import java.util.Locale

data class IpCollateralUiState(
    val selectedAssetId: String = "contract_IPCollateralVault_0",
    val selectedAssetTitle: String = "IPCollateralVault (GUA-IP)",
    val selectedContractAddress: String = "0x389cC9023f7b9D1128A7F68fCf3D6014910E3f33",
    val selectedStandard: String = "ERC1155",
    val annualRevenueInputUsd: Double = 2_882_352.94,
    val lastValuation: IpValuationResult? = null,
    val ledgerState: CollateralLedgerState = CollateralLedgerState(
        selectedAssetId = "contract_IPCollateralVault_0",
        selectedAssetTitle = "IPCollateralVault (GUA-IP)",
    ),
    val isVerifyingToken: Boolean = false,
    val tokenCheckResult: TokenCollateralCheckResult? = null,
    val isExecutingRemote: Boolean = false,
    val remoteAuthResult: RemoteAuthVerificationResult? = null,
    val remoteWithdrawResult: RemoteWithdrawResult? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

@Composable
fun CollateralLendingPanel(
    collateralState: IpCollateralUiState,
    linkedWalletAddress: String?,
    onComputeValuation: (Double, Double) -> Unit,
    onVerifyAndLockValuation: () -> Unit,
    onValidateLocalDrawdown: (Double, String) -> Unit,
    onExecuteRemoteAuth: (String, String, String, String) -> Unit,
    onExecuteRemoteWithdraw: (String, Double, Double, Double, String) -> Unit,
    onClearError: () -> Unit,
    onOpenBlueprint: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val currency = remember {
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 2
        }
    }

    var annualRevenueText by rememberSaveable(collateralState.selectedAssetId) {
        mutableStateOf(String.format(Locale.US, "%.0f", collateralState.annualRevenueInputUsd))
    }
    var multiplierText by rememberSaveable {
        mutableStateOf(IpValuationEngine.DEFAULT_RISK_MULTIPLIER.toString())
    }
    var drawdownAmountText by rememberSaveable { mutableStateOf("") }
    var destinationAccountText by rememberSaveable { mutableStateOf("Treasury Prime Operating ACH") }
    var backendBaseUrlText by rememberSaveable { mutableStateOf("") }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("collateral_lending_panel"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "COLLATERAL LENDING & IP VALUATION ENGINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                    )
                    Text(
                        text = collateralState.selectedAssetTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(
                    onClick = onOpenBlueprint,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_lending_blueprint_btn"),
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Node API")
                }
            }

            if (collateralState.isVerifyingToken) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Querying Base 8453 eth_call collateral balance...",
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.cyan,
                    )
                }
            }

            collateralState.tokenCheckResult?.let { tokenRes ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (tokenRes.isVerifiedHolder) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (tokenRes.isVerifiedHolder) brand.emerald else brand.cyan.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onchain_collateral_result_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (tokenRes.isVerifiedHolder) Icons.Default.CheckCircle else Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = if (tokenRes.isVerifiedHolder) brand.emerald else brand.cyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${tokenRes.standard} On-Chain Proof • Holder Verified: ${tokenRes.isVerifiedHolder}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = "Contract: ${tokenRes.contractAddress} • Balance: ${tokenRes.balanceRaw} • Bytecode: ${tokenRes.contractHasBytecode}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }

            // Valuation inputs (Annual Revenue * Risk Multiplier default 8.5, 50% advance rate)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = annualRevenueText,
                    onValueChange = { annualRevenueText = it },
                    label = { Text("Annual Revenue (USD)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("ip_annual_revenue_input"),
                )
                OutlinedTextField(
                    value = multiplierText,
                    onValueChange = { multiplierText = it },
                    label = { Text("Multiplier (8.5x)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ip_risk_multiplier_input"),
                )
            }

            Button(
                onClick = {
                    val rev = annualRevenueText.toDoubleOrNull() ?: -1.0
                    val mult = multiplierText.toDoubleOrNull() ?: -1.0
                    onComputeValuation(rev, mult)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("compute_ip_valuation_btn"),
            ) {
                Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Compute IP Valuation (50% Borrowing Base)")
            }

            collateralState.lastValuation?.let { valRes ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ip_valuation_result_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Valuation: ${currency.format(valRes.assetValuationUsd)} (${valRes.riskMultiplier}x rev)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.amber,
                        )
                        Text(
                            text = "50% Borrowing Base Limit: ${currency.format(valRes.borrowingBaseLimitUsd)} • Available: ${currency.format(valRes.availableCollateralUsd)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.emerald,
                        )
                    }
                }
            }

            if (collateralState.lastValuation != null) {
                Button(
                    onClick = onVerifyAndLockValuation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("verify_lock_valuation_vault_btn"),
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Verify Ownership & Lock Valuation into IPCollateralVault")
                }
            }

            HorizontalDivider()

            // Strict Ledger Manager metrics
            val ledger = collateralState.ledgerState
            Text(
                text = "LEDGER ACCOUNTING • STRICT ADVANCE ENFORCEMENT",
                style = MaterialTheme.typography.labelSmall,
                color = brand.cyan,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LedgerMetricTile(
                    label = "Credit Limit",
                    value = currency.format(ledger.creditLimitUsd),
                    modifier = Modifier.weight(1f),
                )
                LedgerMetricTile(
                    label = "Drawn Amount",
                    value = currency.format(ledger.drawnAmountUsd),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LedgerMetricTile(
                    label = "Active Credit",
                    value = currency.format(ledger.activeCreditUsd),
                    modifier = Modifier.weight(1f),
                )
                LedgerMetricTile(
                    label = "Active Liens",
                    value = "${ledger.activeLiensCount}",
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = drawdownAmountText,
                    onValueChange = { drawdownAmountText = it },
                    label = { Text("Drawdown (USD)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drawdown_amount_input"),
                )
                OutlinedTextField(
                    value = destinationAccountText,
                    onValueChange = { destinationAccountText = it },
                    label = { Text("Destination Rail") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("drawdown_destination_input"),
                )
            }

            OutlinedButton(
                onClick = {
                    val amt = drawdownAmountText.toDoubleOrNull() ?: -1.0
                    onValidateLocalDrawdown(amt, destinationAccountText)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("validate_drawdown_btn"),
            ) {
                Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Validate & Record Collateral Lien")
            }

            if (ledger.liens.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ledger.liens.take(3).forEach { lien ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${lien.id} • ${lien.destinationAccount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${currency.format(lien.amountUsd)} (${lien.status})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.emerald,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Live Node/Express Backend Bridge (zero mock payouts)
            Text(
                text = "LIVE NODE.JS / EXPRESS BACKEND & BAAS RAILS",
                style = MaterialTheme.typography.labelSmall,
                color = brand.violet,
            )
            OutlinedTextField(
                value = backendBaseUrlText,
                onValueChange = { backendBaseUrlText = it },
                label = { Text("Express Backend Base URL (https://...)") },
                placeholder = { Text("https://api.garcia-lending.example.com") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("collateral_backend_url_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onExecuteRemoteAuth(
                            backendBaseUrlText,
                            collateralState.selectedContractAddress,
                            "1",
                            collateralState.selectedStandard,
                        )
                    },
                    enabled = !collateralState.isExecutingRemote,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("remote_blockchain_auth_btn"),
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("POST /auth")
                }
                Button(
                    onClick = {
                        val rev = annualRevenueText.toDoubleOrNull() ?: collateralState.annualRevenueInputUsd
                        val mult = multiplierText.toDoubleOrNull() ?: IpValuationEngine.DEFAULT_RISK_MULTIPLIER
                        val amt = drawdownAmountText.toDoubleOrNull() ?: -1.0
                        onExecuteRemoteWithdraw(backendBaseUrlText, rev, mult, amt, destinationAccountText)
                    },
                    enabled = !collateralState.isExecutingRemote,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("remote_lending_withdraw_btn"),
                ) {
                    if (collateralState.isExecutingRemote) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("POST /withdraw")
                    }
                }
            }

            if (linkedWalletAddress != null) {
                Text(
                    text = "Linked Signer: $linkedWalletAddress",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            collateralState.errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("collateral_error_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onClearError) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            collateralState.remoteAuthResult?.let { auth ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = brand.cyanContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${auth.message} (holder=${auth.tokenHolderVerified})",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            collateralState.remoteWithdrawResult?.let { wd ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "BaaS Payout ${wd.railStatus}: ${currency.format(wd.amountUsd)} • TxID ${wd.transactionId} • Remaining ${currency.format(wd.remainingCreditUsd)}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            collateralState.statusMessage?.let { status ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.emerald,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LedgerMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
