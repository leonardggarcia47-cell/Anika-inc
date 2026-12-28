package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AssistChip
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AnikaSeedData
import com.example.data.model.PartnershipAgreement
import com.example.export.RoyaltyProfitExportCard
import com.example.export.RoyaltyProfitExportEngine
import com.example.ui.BaseTxVerifierUiState
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.AnikaOperatorTools
import com.example.wallet.PayRailMode
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Locale

@Composable
fun AnikaToolsDeckCard(
    txVerifierState: BaseTxVerifierUiState,
    ethPriceUsd: Double?,
    baseGasGwei: Double?,
    agreements: List<PartnershipAgreement>,
    onVerifyBaseTx: (String) -> Unit,
    onDismissTxVerifierError: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tools_deck_card"),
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
                            .background(brand.violetContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = "Anika Operator Tools",
                            tint = brand.violet,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "OPERATOR TOOLKIT • ZERO-KEY UTILITIES",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.violet,
                        )
                        Text(
                            text = "Anika Live Tools Deck",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Base Tx Verifier") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tool_tab_tx"),
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Wi-Fi QR Pay") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tool_tab_qr"),
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Swap & Royalty") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tool_tab_calc"),
                )
            }

            HorizontalDivider(color = brand.cardBorder)

            when (selectedTab) {
                0 -> BaseTxVerifierToolPanel(
                    state = txVerifierState,
                    onVerifyBaseTx = onVerifyBaseTx,
                    onDismissError = onDismissTxVerifierError,
                    onNotifyMessage = onNotifyMessage,
                    onOpenExternalUrl = onOpenExternalUrl,
                )

                1 -> WifiQrPayToolPanel(
                    ethPriceUsd = ethPriceUsd ?: 2500.0,
                    onNotifyMessage = onNotifyMessage,
                )

                else -> SwapRoyaltyCalculatorToolPanel(
                    ethPriceUsd = ethPriceUsd ?: 2500.0,
                    baseGasGwei = baseGasGwei ?: 0.02,
                    agreements = agreements,
                )
            }
        }
    }
}

@Composable
private fun BaseTxVerifierToolPanel(
    state: BaseTxVerifierUiState,
    onVerifyBaseTx: (String) -> Unit,
    onDismissError: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    var txHashInput by remember { mutableStateOf(AnikaOperatorTools.DEFAULT_PROTOCOL_TX_HASH) }
    val latestSeedTx = remember {
        AnikaSeedData.baseScanLatest25Txs.firstOrNull()?.txHash
            ?: "0x41c7f844e9f5f58c6e60c5c4aa904922fe61cc060857e52783e07d8d92ddbc8f"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Verify any 66-char Base Mainnet (8453) transaction hash live via eth_getTransactionByHash & receipt lookup.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AssistChip(
                onClick = { txHashInput = AnikaOperatorTools.DEFAULT_PROTOCOL_TX_HASH },
                label = { Text("Protocol Hash (0xffd6…)") },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("tx_preset_protocol"),
            )
            AssistChip(
                onClick = { txHashInput = latestSeedTx },
                label = { Text("Latest Base Out (0x41c7…)") },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("tx_preset_latest"),
            )
        }

        OutlinedTextField(
            value = txHashInput,
            onValueChange = { txHashInput = it },
            label = { Text("Base Tx Hash (0x…)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tx_verify_hash_input"),
        )

        Button(
            onClick = { onVerifyBaseTx(txHashInput) },
            enabled = !state.isVerifying && txHashInput.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("verify_base_tx_button"),
        ) {
            if (state.isVerifying) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Querying Base Mainnet RPC...")
            } else {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Verify on Base RPC")
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_verify_error_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismissError,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Dismiss verification error",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        }

        state.result?.let { res ->
            val (badgeColor, badgeBg) = when (res.statusLabel) {
                "CONFIRMED" -> brand.emerald to brand.emeraldContainer
                "REVERTED" -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
                else -> brand.amber to brand.amberContainer
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_verify_result_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeBg,
                        ) {
                            Text(
                                text = res.statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = res.blockNumber?.let { "Block #$it" } ?: "Not indexed on public RPC",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Text(
                        text = "Hash: ${res.txHash}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    res.fromAddress?.let {
                        Text(
                            text = "From: $it",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    res.toAddress?.let {
                        Text(
                            text = "To: $it",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Value: ${res.valueEthFormatted ?: "—"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Gas: ${res.gasUsed?.toString() ?: "—"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                copyToClipboard(context, "Base Tx Hash", res.txHash)
                                onNotifyMessage("Copied tx hash")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("tx_verify_copy_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy")
                        }
                        Button(
                            onClick = { onOpenExternalUrl(res.baseScanUrl) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("tx_verify_basescan_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("BaseScan")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WifiQrPayToolPanel(
    ethPriceUsd: Double,
    onNotifyMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    var localIp by remember { mutableStateOf(AnikaOperatorTools.detectLocalWifiIpv4()) }
    var selectedMode by remember { mutableStateOf(PayRailMode.BASE_PAY) }
    var recipientTag by remember { mutableStateOf("\$leonardgg100") }
    var amountInput by remember { mutableStateOf("500") }

    val parsedAmount = amountInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 500.0
    val payloadUri = remember(localIp, recipientTag, parsedAmount, selectedMode, ethPriceUsd) {
        AnikaOperatorTools.buildSameWifiPayUri(
            hostIp = localIp,
            recipientTag = recipientTag,
            amountUsd = parsedAmount,
            mode = selectedMode,
            ethPriceUsd = ethPriceUsd,
        )
    }

    val qrMatrix = remember(payloadUri) {
        runCatching {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            QRCodeWriter().encode(payloadUri, BarcodeFormat.QR_CODE, 64, 64, hints)
        }.getOrNull()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Local Interface IPv4 (Zero-Permission)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "$localIp • mDNS: garcia-holdings.local",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    color = brand.cyan,
                )
            }
            IconButton(
                onClick = {
                    localIp = AnikaOperatorTools.detectLocalWifiIpv4()
                    onNotifyMessage("Refreshed LAN IP: $localIp")
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("refresh_wifi_ip_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh local Wi-Fi IPv4",
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PayRailMode.entries.forEach { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode },
                    label = { Text(mode.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("qr_mode_${mode.name.lowercase(Locale.US)}"),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = recipientTag,
                onValueChange = { recipientTag = it },
                label = { Text("Tag / Handle") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("wifi_qr_tag_input"),
            )
            OutlinedTextField(
                value = amountInput,
                onValueChange = { amountInput = it },
                label = { Text("USD") },
                singleLine = true,
                modifier = Modifier
                    .weight(0.75f)
                    .testTag("wifi_qr_amount_input"),
            )
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(2.dp, brand.cyan.copy(alpha = 0.65f)),
                modifier = Modifier
                    .size(180.dp)
                    .testTag("wifi_qr_canvas"),
            ) {
                if (qrMatrix != null) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                    ) {
                        val width = qrMatrix.width
                        val height = qrMatrix.height
                        val cellW = size.width / width
                        val cellH = size.height / height
                        for (y in 0 until height) {
                            for (x in 0 until width) {
                                if (qrMatrix.get(x, y)) {
                                    drawRect(
                                        color = Color(0xFF07090F),
                                        topLeft = Offset(x * cellW, y * cellH),
                                        size = Size(cellW + 0.5f, cellH + 0.5f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wifi_qr_payload_text"),
        ) {
            Text(
                text = payloadUri,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = brand.cyan,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    copyToClipboard(context, "Anika Pay QR URI", payloadUri)
                    onNotifyMessage("Copied payment URI")
                },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("wifi_qr_copy_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy URI")
            }
            Button(
                onClick = {
                    shareText(
                        context = context,
                        title = "Anika Inc • ${selectedMode.label}",
                        content = payloadUri,
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("wifi_qr_share_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share QR")
            }
        }
    }
}

@Composable
private fun SwapRoyaltyCalculatorToolPanel(
    ethPriceUsd: Double,
    baseGasGwei: Double,
    agreements: List<PartnershipAgreement>,
) {
    val brand = LocalAnikaBrandColors.current
    var usdInput by remember { mutableStateOf("500") }
    val grossUsd = usdInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val swapEstimate = remember(grossUsd, ethPriceUsd, baseGasGwei) {
        AnikaOperatorTools.estimateSwapConversionAndGas(
            usdAmount = grossUsd,
            ethPriceUsd = ethPriceUsd,
            gasGwei = baseGasGwei,
        )
    }

    val royaltySplits = remember(grossUsd, agreements) {
        AnikaOperatorTools.computeRoyaltyBreakdown(
            grossRevenueUsd = grossUsd,
            agreements = agreements,
        )
    }
    val totalIncomingPct = royaltySplits.sumOf { it.royaltyPercent }
    val totalIncomingRoyaltiesUsd = royaltySplits.sumOf { it.allocationUsd }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Calculate Base L2 swap conversions, gas overhead, and incoming royalties owed to Leonard Garcia / Anika Inc across active Google/Meta/Claude/Gemini agreements (0% paid out by creator).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AssistChip(
                onClick = { usdInput = "100" },
                label = { Text("$100") },
                modifier = Modifier.minimumInteractiveComponentSize(),
            )
            AssistChip(
                onClick = { usdInput = "500" },
                label = { Text("$500") },
                modifier = Modifier.minimumInteractiveComponentSize(),
            )
            AssistChip(
                onClick = { usdInput = "2500" },
                label = { Text("$2,500") },
                modifier = Modifier.minimumInteractiveComponentSize(),
            )
        }

        OutlinedTextField(
            value = usdInput,
            onValueChange = { usdInput = it },
            label = { Text("Partner Gross Revenue Base (USD)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("calc_usd_input"),
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("swap_estimate_summary"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = String.format(
                        Locale.US,
                        "BASE SWAP CONVERSION (@ $%,.2f/ETH • %.4f gwei)",
                        ethPriceUsd,
                        baseGasGwei,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.cyan,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = String.format(Locale.US, "%.5f ETH", swapEstimate.ethEquivalent),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = String.format(Locale.US, "%.5f cbETH", swapEstimate.cbEthEquivalent),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = String.format(Locale.US, "%,.0f \$ANIKA", swapEstimate.anikaEquivalent),
                        style = MaterialTheme.typography.titleSmall,
                        color = brand.emerald,
                    )
                }
                Text(
                    text = String.format(
                        Locale.US,
                        "Est. 0x Settler Gas (~145k units): %.7f ETH ($%.4f USD)",
                        swapEstimate.estimatedGasEth,
                        swapEstimate.estimatedGasUsd,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("royalty_breakdown_list"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = String.format(
                    Locale.US,
                    "Incoming Royalties Owed to Anika Inc (%.1f%% Combined Rate • $0.00 Paid Out)",
                    totalIncomingPct,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            royaltySplits.forEach { split ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${split.partnerKey} • ${String.format(Locale.US, "%.1f%%", split.royaltyPercent)} Paid to Anika",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = split.partnerName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "$%,.2f", split.allocationUsd),
                            style = MaterialTheme.typography.titleSmall,
                            color = brand.emerald,
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = brand.emeraldContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Total Royalties Paid to Leonard Garcia (leonardg.base.eth)",
                        style = MaterialTheme.typography.labelMedium,
                        color = brand.emerald,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = String.format(Locale.US, "$%,.2f", totalIncomingRoyaltiesUsd),
                        style = MaterialTheme.typography.titleSmall,
                        color = brand.emerald,
                    )
                }
            }

            val calcExport = remember(grossUsd, royaltySplits) {
                RoyaltyProfitExportEngine.fromCalculatorAllocations(
                    grossBaseUsd = grossUsd,
                    allocations = royaltySplits,
                )
            }
            RoyaltyProfitExportCard(
                payload = calcExport,
                filePrefix = "anika_royalty_calculator",
                testTagPrefix = "calc_export",
            )
        }
    }
}
