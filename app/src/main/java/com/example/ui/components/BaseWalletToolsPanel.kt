package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Token
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AnikaSeedData
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.BaseAddressInspection
import com.example.wallet.BaseCalldataPreset
import com.example.wallet.BaseErc20BalanceResult
import com.example.wallet.BaseGasFeeEstimate
import com.example.wallet.BaseWalletCodec
import com.example.wallet.BaseWalletToolsEngine
import com.example.wallet.DecodedCalldataResult
import com.example.wallet.LeonardGarciaRegistry
import java.util.Locale

data class BaseWalletToolsUiState(
    val isInspectingAddress: Boolean = false,
    val addressInspection: BaseAddressInspection? = null,
    val checksumPreview: String? = null,
    val isQueryingErc20: Boolean = false,
    val erc20BalanceResult: BaseErc20BalanceResult? = null,
    val encodedCalldataHex: String = "",
    val decodedCalldataResult: DecodedCalldataResult? = null,
    val isEstimatingGas: Boolean = false,
    val gasFeeEstimate: BaseGasFeeEstimate? = null,
    val toolError: String? = null,
    val toolStatus: String? = null,
)

@Composable
fun BaseWalletToolsPanel(
    toolsState: BaseWalletToolsUiState,
    activeWalletAddress: String,
    ethUsdPrice: Double?,
    onInspectAddress: (String) -> Unit,
    onFormatChecksum: (String) -> Unit,
    onQueryErc20Balance: (tokenAddress: String, holderAddress: String, symbolHint: String) -> Unit,
    onEncodeCalldata: (preset: BaseCalldataPreset, targetAddress: String, decimalAmount: String, decimals: Int) -> Unit,
    onDecodeCalldata: (String) -> Unit,
    onEstimateGas: (fromAddress: String, toAddress: String, valueEth: String, dataHex: String) -> Unit,
    onSendEncodedTx: (toAddress: String, ethAmount: String, dataHex: String, title: String) -> Unit,
    onCopyText: (label: String, value: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current

    var inspectInput by rememberSaveable(activeWalletAddress) { mutableStateOf(activeWalletAddress) }
    var tokenAddressInput by rememberSaveable { mutableStateOf(AnikaSeedData.ANIKA_TOKEN_ADDRESS) }
    var tokenSymbolHint by rememberSaveable { mutableStateOf("ANIKA") }
    var holderAddressInput by rememberSaveable(activeWalletAddress) { mutableStateOf(activeWalletAddress) }

    var selectedPreset by rememberSaveable { mutableStateOf(BaseCalldataPreset.ERC20_TRANSFER) }
    var targetRecipientInput by rememberSaveable { mutableStateOf(LeonardGarciaRegistry.VALIDATOR_ADDRESS) }
    var amountInput by rememberSaveable { mutableStateOf("100") }
    var decimalsInput by rememberSaveable { mutableIntStateOf(18) }
    var contractToInput by rememberSaveable { mutableStateOf(AnikaSeedData.ANIKA_TOKEN_ADDRESS) }
    var calldataHexInput by rememberSaveable(toolsState.encodedCalldataHex) {
        mutableStateOf(toolsState.encodedCalldataHex)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("base_wallet_tools_panel"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Feedback Banners
        toolsState.toolError?.let { err ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bw_tool_error_banner"),
            ) {
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        toolsState.toolStatus?.let { ok ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = brand.emeraldContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bw_tool_status_banner"),
            ) {
                Text(
                    text = ok,
                    color = brand.emerald,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        // 1. EIP-55 Address & Live Base Contract Inspector
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "BASE 8453 • ADDRESS & BYTECODE INSPECTOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Badge(containerColor = brand.cyanContainer) {
                        Text("EIP-55", color = brand.cyan, style = MaterialTheme.typography.labelSmall)
                    }
                }

                OutlinedTextField(
                    value = inspectInput,
                    onValueChange = { inspectInput = it },
                    label = { Text("Base Wallet or Contract Address (0x...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bw_tool_address_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = inspectInput.equals(activeWalletAddress, ignoreCase = true),
                        onClick = { inspectInput = activeWalletAddress },
                        label = { Text("Active Wallet") },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                    FilterChip(
                        selected = inspectInput.equals(AnikaSeedData.ANIKA_TOKEN_ADDRESS, ignoreCase = true),
                        onClick = { inspectInput = AnikaSeedData.ANIKA_TOKEN_ADDRESS },
                        label = { Text("\$ANIKA Token") },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                    FilterChip(
                        selected = inspectInput.equals(AnikaSeedData.IP_VAULT_ADDRESS, ignoreCase = true),
                        onClick = { inspectInput = AnikaSeedData.IP_VAULT_ADDRESS },
                        label = { Text("Vault IP NFT") },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onInspectAddress(inspectInput) },
                        enabled = !toolsState.isInspectingAddress,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("bw_tool_inspect_btn"),
                    ) {
                        if (toolsState.isInspectingAddress) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        } else {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Inspect Base RPC")
                    }
                    OutlinedButton(
                        onClick = { onFormatChecksum(inspectInput) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bw_tool_checksum_btn"),
                    ) {
                        Text("EIP-55")
                    }
                }

                toolsState.checksumPreview?.let { cs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Checksum: $cs",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = brand.emerald,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        IconButton(
                            onClick = { onCopyText("EIP-55 Address", cs) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy EIP-55 address")
                        }
                    }
                }

                toolsState.addressInspection?.let { info ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bw_tool_inspect_result"),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Kind: ${info.accountKind} • Bytecode: ${info.bytecodeBytes} bytes",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (info.accountKind == "LIVE_CONTRACT") brand.cyan else brand.emerald,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "ETH Balance: ${info.ethBalanceFormatted} • Nonce: ${info.nonce}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            info.checksumAddress?.let {
                                Text(
                                    text = "Checksummed: $it",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            info.errorMessage?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. ERC-20 Live Balance Reader
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "ERC-20 LIVE BALANCEOF READER (BASE MAINNET)",
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.emerald,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BaseWalletToolsEngine.BASE_POPULAR_TOKENS.forEach { (sym, addr) ->
                        FilterChip(
                            selected = tokenAddressInput.equals(addr, ignoreCase = true),
                            onClick = {
                                tokenAddressInput = addr
                                tokenSymbolHint = sym
                                contractToInput = addr
                                decimalsInput = when (sym) {
                                    "USDC" -> 6
                                    "cbBTC" -> 8
                                    else -> 18
                                }
                            },
                            label = { Text(sym) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("bw_tool_token_preset_$sym"),
                        )
                    }
                }

                OutlinedTextField(
                    value = tokenAddressInput,
                    onValueChange = { tokenAddressInput = it },
                    label = { Text("ERC-20 Token Contract (0x...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bw_tool_token_addr_input"),
                )

                OutlinedTextField(
                    value = holderAddressInput,
                    onValueChange = { holderAddressInput = it },
                    label = { Text("Holder Address (0x...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bw_tool_holder_addr_input"),
                )

                Button(
                    onClick = { onQueryErc20Balance(tokenAddressInput, holderAddressInput, tokenSymbolHint) },
                    enabled = !toolsState.isQueryingErc20,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("bw_tool_query_erc20_btn"),
                ) {
                    if (toolsState.isQueryingErc20) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    } else {
                        Icon(Icons.Filled.Token, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Query On-Chain ERC-20 Balance")
                }

                toolsState.erc20BalanceResult?.let { bal ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = brand.emeraldContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bw_tool_erc20_result"),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(16.dp))
                                Text(
                                    text = bal.formattedBalance,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.emerald,
                                )
                            }
                            Text(
                                text = "Decimals: ${bal.decimals} • Raw Units: ${bal.rawUnits}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
        }

        // 3. ABI Calldata Encoder, Selector Decoder & Base Gas Estimator
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, tint = brand.violet, modifier = Modifier.size(18.dp))
                    Text(
                        text = "ABI CALLDATA BUILDER, DECODER & BASE GAS TOOL",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.violet,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BaseCalldataPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { selectedPreset = preset },
                            label = { Text(preset.signature) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("bw_tool_preset_${preset.name}"),
                        )
                    }
                }

                OutlinedTextField(
                    value = contractToInput,
                    onValueChange = { contractToInput = it },
                    label = { Text("Target Contract (0x...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = targetRecipientInput,
                    onValueChange = { targetRecipientInput = it },
                    label = {
                        Text(
                            when (selectedPreset) {
                                BaseCalldataPreset.ERC20_TRANSFER -> "Recipient Address (to)"
                                BaseCalldataPreset.ERC20_APPROVE -> "Spender Address (spender)"
                                BaseCalldataPreset.ERC20_BALANCE_OF -> "Owner Address (owner)"
                            },
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bw_tool_target_addr_input"),
                )

                if (selectedPreset != BaseCalldataPreset.ERC20_BALANCE_OF) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it },
                            label = { Text("Token Amount") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bw_tool_token_amount_input"),
                        )
                        listOf(18, 6, 8).forEach { dec ->
                            FilterChip(
                                selected = decimalsInput == dec,
                                onClick = { decimalsInput = dec },
                                label = { Text("${dec}d") },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        onEncodeCalldata(selectedPreset, targetRecipientInput, amountInput, decimalsInput)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("bw_tool_encode_btn"),
                ) {
                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Encode ABI Calldata (${selectedPreset.selector})")
                }

                OutlinedTextField(
                    value = calldataHexInput,
                    onValueChange = { calldataHexInput = it },
                    label = { Text("Calldata Hex (0x...)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bw_tool_calldata_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onDecodeCalldata(calldataHexInput) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("bw_tool_decode_btn"),
                    ) {
                        Text("Decode ABI")
                    }
                    OutlinedButton(
                        onClick = {
                            onEstimateGas(activeWalletAddress, contractToInput, "0", calldataHexInput)
                        },
                        enabled = !toolsState.isEstimatingGas,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("bw_tool_estimate_gas_btn"),
                    ) {
                        if (toolsState.isEstimatingGas) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        } else {
                            Icon(Icons.Filled.LocalGasStation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text("Est. Gas")
                    }
                }

                toolsState.decodedCalldataResult?.let { decoded ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bw_tool_decoded_summary"),
                    ) {
                        Text(
                            text = decoded.decodedSummary,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                toolsState.gasFeeEstimate?.let { est ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = brand.cyanContainer.copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bw_tool_gas_result"),
                    ) {
                        val usdPart = est.estimatedUsd?.let {
                            String.format(Locale.US, " (~$%.5f)", it)
                        } ?: ethUsdPrice?.let { "" }.orEmpty()
                        Text(
                            text = "Gas Limit: ${est.gasLimit} • Gas Price: ${est.gasPriceGwei} Gwei\nEst. L2 Exec Fee: ${est.totalFeeEth} ETH$usdPart",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = brand.cyan,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                HorizontalDivider(color = brand.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onCopyText("Base Calldata", calldataHexInput) },
                        enabled = calldataHexInput.isNotBlank(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bw_tool_copy_calldata_btn"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy calldata", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy Hex")
                    }
                    Button(
                        onClick = {
                            val data = calldataHexInput.trim().ifBlank { "0x" }
                            onSendEncodedTx(
                                contractToInput,
                                "0",
                                data,
                                "Base Tools: ${selectedPreset.signature}",
                            )
                        },
                        enabled = BaseWalletCodec.isValidEvmAddress(contractToInput) && calldataHexInput.startsWith("0x"),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("bw_tool_send_encoded_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dispatch via Coinbase Wallet")
                    }
                }
            }
        }
    }
}
