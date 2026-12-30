package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.contractwriter.ContractSaleItem
import com.example.contractwriter.ContractWriterToolsuiteEngine
import com.example.contractwriter.PodcastFeedItem
import com.example.contractwriter.PoolLiquidityReport
import com.example.contractwriter.PriorArtSnapshot
import com.example.contractwriter.SanctionsReport
import com.example.contractwriter.SplitContributor
import com.example.contractwriter.TrackAuditIssue
import com.example.contractwriter.TreasuryReceipt
import com.example.contractwriter.WaPublicRecordsRequest
import com.example.data.model.LedgerAuditEntry
import com.example.ui.theme.LocalAnikaBrandColors
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.util.Locale

@Composable
fun SmartContractSalePanel(
    onBuyItem: (ContractSaleItem, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var buyerAddress by remember { mutableStateOf("0x389cC9023f7b9D1128A7F68fCf3D6014910E3f33") }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("cw_sale_header_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Tool #1: Smart Contract Sale (Settles to Wallet)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Buyer purchases through Base Mainnet contract (${ContractWriterToolsuiteEngine.SALE_CONTRACT_ADDRESS.take(10)}…). Payment settles directly to your wallet (${ContractWriterToolsuiteEngine.SETTLEMENT_WALLET.take(10)}…), and a formal receipt is written to the ledger.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = buyerAddress,
                    onValueChange = { buyerAddress = it },
                    label = { Text("Buyer Wallet / Proxy Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("cw_sale_buyer_input"),
                )
            }
        }

        ContractWriterToolsuiteEngine.catalogSaleItems.forEach { item ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().testTag("cw_sale_item_${item.id}"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("\$${item.priceUsd.toInt()} (${item.priceEth} ETH)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                    }
                    Text("Category: ${item.category} · Standard: ${item.tokenStandard}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(item.description, style = MaterialTheme.typography.bodySmall)
                    Text("Contract: ${item.contractAddress} → Settles to: ${item.beneficiaryWallet}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = { onBuyItem(item, buyerAddress) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cw_buy_btn_${item.id}"),
                    ) {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buy Through Contract & Write Ledger")
                    }
                }
            }
        }
    }
}

@Composable
fun ContractPaymentQrPanel(
    onRecordSale: (Double, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var amountUsdInput by remember { mutableStateOf("150.0") }
    var selectedItem by remember { mutableStateOf(ContractWriterToolsuiteEngine.catalogSaleItems.first()) }

    val amountEth = (amountUsdInput.toDoubleOrNull() ?: 150.0) / 3000.0
    val qrPayload = remember(selectedItem, amountEth) {
        ContractWriterToolsuiteEngine.buildContractPaymentQrPayload(
            contractAddress = selectedItem.contractAddress,
            amountEth = amountEth,
            itemId = selectedItem.id,
            buyerBeneficiary = ContractWriterToolsuiteEngine.SETTLEMENT_WALLET,
        )
    }

    val qrMatrix = remember(qrPayload) {
        runCatching {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            QRCodeWriter().encode(qrPayload, BarcodeFormat.QR_CODE, 64, 64, hints)
        }.getOrNull()
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth().testTag("cw_qr_panel_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Tool #2: Payment Request & Contract QR", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "QR opens the contract purchase on Base (Chain 8453), not a direct wallet send. The payment routes through the smart contract and records in-app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountUsdInput,
                    onValueChange = { amountUsdInput = it },
                    label = { Text("Amount USD") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("cw_qr_amount_input"),
                )
                Text(
                    text = "≈ ${String.format(Locale.US, "%.4f", amountEth)} ETH",
                    style = MaterialTheme.typography.titleSmall,
                    color = brand.emerald,
                    modifier = Modifier.align(Alignment.CenterVertically),
                )
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(2.dp, brand.cyan),
                    modifier = Modifier.size(180.dp).testTag("cw_qr_canvas"),
                ) {
                    if (qrMatrix != null) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                            val w = qrMatrix.width
                            val h = qrMatrix.height
                            val cellW = size.width / w
                            val cellH = size.height / h
                            for (y in 0 until h) {
                                for (x in 0 until w) {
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

            Text("Contract Call Payload: $qrPayload", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Button(
                onClick = {
                    val usd = amountUsdInput.toDoubleOrNull() ?: 150.0
                    onRecordSale(usd, selectedItem.id)
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cw_qr_record_btn"),
            ) {
                Icon(Icons.Filled.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Confirm Contract Purchase & Write Ledger Receipt")
            }
        }
    }
}
