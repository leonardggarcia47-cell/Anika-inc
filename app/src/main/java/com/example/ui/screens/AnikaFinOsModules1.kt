package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FinOsRailKind
import com.example.export.RoyaltyProfitExportCard
import com.example.export.RoyaltyProfitExportEngine
import com.example.finos.AnikaFinOsUiState
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun FinOsBankingEntitiesSection(
    state: AnikaFinOsUiState,
    onCreateEntity: (String, String, String) -> Unit,
    onExecuteTransfer: (String, String, Double, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var newLegalName by remember { mutableStateOf("") }
    var newEntityType by remember { mutableStateOf("LLC") }
    var newJurisdiction by remember { mutableStateOf("US-WA") }

    var transferSrc by remember(state.treasuryAccounts) {
        mutableStateOf(state.treasuryAccounts.firstOrNull { it.railKind == FinOsRailKind.INTERNAL_LEDGER.name }?.accountId.orEmpty())
    }
    var transferDst by remember(state.treasuryAccounts) {
        mutableStateOf(state.treasuryAccounts.getOrNull(1)?.accountId ?: "ACCT-GARCIA-ROY-INT")
    }
    var transferAmount by remember { mutableStateOf("2500.00") }
    var transferMemo by remember { mutableStateOf("Intercompany operating allocation") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "TREASURY TRANSFER ENGINE (FOUNDER MFA GATED)",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )
                    Text(
                        text = "Source: $transferSrc  →  Destination: $transferDst",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    OutlinedTextField(
                        value = transferAmount,
                        onValueChange = { transferAmount = it },
                        label = { Text("Transfer Amount (USD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = transferMemo,
                        onValueChange = { transferMemo = it },
                        label = { Text("Transfer Memo") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            val amt = transferAmount.toDoubleOrNull() ?: 0.0
                            onExecuteTransfer(transferSrc, transferDst, amt, transferMemo)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("finos_execute_transfer_button"),
                    ) {
                        Text("Authorize & Execute Treasury Transfer")
                    }
                }
            }
        }

        items(state.treasuryAccounts, key = { it.accountId }) { acct ->
            val isExternal = acct.railKind != FinOsRailKind.INTERNAL_LEDGER.name
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, if (isExternal) brand.amber.copy(alpha = 0.5f) else brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(acct.accountName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = formatFinOsUsd(acct.balanceCents),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isExternal) brand.amber else brand.emerald,
                        )
                    }
                    Text(
                        text = "${acct.entityId} • ${acct.maskedAccountRef} • Status: ${acct.connectionStatus}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { transferSrc = acct.accountId },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text("Set Source")
                        }
                        OutlinedButton(
                            onClick = { transferDst = acct.accountId },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text("Set Dest")
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "CREATE MULTI-ENTITY SUBSIDIARY / TRUST",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )
                    OutlinedTextField(
                        value = newLegalName,
                        onValueChange = { newLegalName = it },
                        label = { Text("Legal Entity Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newEntityType,
                            onValueChange = { newEntityType = it },
                            label = { Text("Type") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = newJurisdiction,
                            onValueChange = { newJurisdiction = it },
                            label = { Text("Jurisdiction") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
                    Button(
                        onClick = {
                            onCreateEntity(newLegalName, newEntityType, newJurisdiction)
                            newLegalName = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("finos_create_entity_button"),
                    ) {
                        Text("Register Entity & Internal Ledger Account")
                    }
                }
            }
        }

        items(state.entities, key = { it.entityId }) { ent ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${ent.legalName} (${ent.entityType})", fontWeight = FontWeight.SemiBold)
                    Text(
                        "${ent.entityId} • ${ent.jurisdictionCode} • ${ent.taxIdStatus}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun FinOsCommerceBillingSection(
    state: AnikaFinOsUiState,
    onCreateCustomer: (String, String, String) -> Unit,
    onRecordUsageAndSettle: (String, Long, Boolean) -> Unit,
    onRecognizeDeferred: (String) -> Unit,
    onRefundInvoice: (String, Double) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var custName by remember { mutableStateOf("") }
    var custEmail by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("ADD COMMERCE CUSTOMER / LICENSEE", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                    OutlinedTextField(
                        value = custName,
                        onValueChange = { custName = it },
                        label = { Text("Customer / Company Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = custEmail,
                        onValueChange = { custEmail = it },
                        label = { Text("Billing Email") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            onCreateCustomer(custName, custEmail, "ENT-ANIKA-INC")
                            custName = ""
                            custEmail = ""
                        },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    ) {
                        Text("Create Customer")
                    }
                }
            }
        }

        items(state.subscriptions, key = { it.subscriptionId }) { sub ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(sub.planName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${sub.customerName} • Base ${formatFinOsUsd(sub.basePriceCents)}/mo • Metered: ${sub.meteredUnitsCurrentPeriod} ${sub.usageUnitLabel}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        text = "Recognized: ${formatFinOsUsd(sub.recognizedRevenueCents)} • Deferred: ${formatFinOsUsd(sub.deferredRevenueCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.emerald,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onRecordUsageAndSettle(sub.subscriptionId, 50L, true) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("finos_settle_sub_${sub.subscriptionId}"),
                        ) {
                            Text("+50 Usage & Settle")
                        }
                        OutlinedButton(
                            onClick = { onRecordUsageAndSettle(sub.subscriptionId, 0L, false) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Text("Bill as Deferred")
                        }
                    }
                }
            }
        }

        items(state.invoices, key = { it.invoiceId }) { inv ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${inv.invoiceNumber} (${inv.status})", fontWeight = FontWeight.Bold)
                        Text(formatFinOsUsd(inv.totalCents), color = brand.emerald, fontWeight = FontWeight.Bold)
                    }
                    Text(inv.description, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Recognized: ${formatFinOsUsd(inv.revenueRecognizedCents)} • Deferred: ${formatFinOsUsd(inv.deferredRevenueCents)} • Refunded: ${formatFinOsUsd(inv.refundedCents)}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (inv.deferredRevenueCents > 0L) {
                            Button(
                                onClick = { onRecognizeDeferred(inv.invoiceId) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Recognize Deferred")
                            }
                        }
                        if (inv.totalCents - inv.refundedCents > 0L) {
                            OutlinedButton(
                                onClick = { onRefundInvoice(inv.invoiceId, ((inv.totalCents - inv.refundedCents) / 100.0).coerceAtMost(50.0)) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Partial Refund")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FinOsPaymentsTransactionsSection(
    state: AnikaFinOsUiState,
    onExecutePayment: (String, String, String, Double, FinOsRailKind, String, String) -> Unit,
    onReconcileTx: (String) -> Unit,
    onRecoverTx: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var counterparty by remember { mutableStateOf("Studio Vendor / Partner") }
    var amountStr by remember { mutableStateOf("500.00") }
    var direction by remember { mutableStateOf("PAYOUT") }
    var selectedRail by remember { mutableStateOf(FinOsRailKind.INTERNAL_LEDGER) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("UNIVERSAL PAYMENT EXECUTION ROUTER", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = direction == "PAYOUT",
                            onClick = { direction = "PAYOUT" },
                            label = { Text("Payout") },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                        FilterChip(
                            selected = direction == "COLLECTION",
                            onClick = { direction = "COLLECTION" },
                            label = { Text("Collection") },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            FinOsRailKind.INTERNAL_LEDGER to "Internal Ledger",
                            FinOsRailKind.BASE_CHAIN_8453 to "Base 8453",
                            FinOsRailKind.EXTERNAL_BANK_RAIL to "External Bank (Secrets)",
                            FinOsRailKind.COINBASE_PAY_RAIL to "Coinbase Pay",
                        ).forEach { (rail, label) ->
                            FilterChip(
                                selected = selectedRail == rail,
                                onClick = { selectedRail = rail },
                                label = { Text(label) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = counterparty,
                        onValueChange = { counterparty = it },
                        label = { Text("Counterparty") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Amount (USD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            onExecutePayment(
                                direction,
                                "ENT-ANIKA-INC",
                                counterparty,
                                amountStr.toDoubleOrNull() ?: 0.0,
                                selectedRail,
                                "ACCT-ANIKA-OP-INT",
                                "",
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("finos_route_payment_button"),
                    ) {
                        Text("Execute via Universal Transaction Engine")
                    }
                }
            }
        }

        items(state.universalTransactions, key = { it.txId }) { tx ->
            val failed = tx.settlementStatus == "FAILED_RECOVERABLE"
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, if (failed) MaterialTheme.colorScheme.error else brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${tx.txCategory} • ${tx.settlementStatus}", fontWeight = FontWeight.Bold)
                        Text(formatFinOsUsd(tx.amountCents), fontWeight = FontWeight.Bold, color = brand.cyan)
                    }
                    Text(
                        "${tx.txId} • ${tx.counterparty} • Provider: ${tx.executionProvider}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Gate: ${tx.authorizationGateId.ifBlank { "NONE" }} • GL: ${tx.accountingEntryIdsCsv.ifBlank { "NOT_POSTED" }} • Recon: ${tx.reconciliationStatus}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    if (tx.lastError.isNotBlank()) {
                        Text(tx.lastError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (tx.settlementStatus == "SETTLED" && tx.reconciliationStatus != "RECONCILED") {
                            Button(
                                onClick = { onReconcileTx(tx.txId) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Reconcile GL")
                            }
                        }
                        if (failed) {
                            OutlinedButton(
                                onClick = { onRecoverTx(tx.txId, "MANUAL-CONFIRMED-${tx.txId.takeLast(6)}") },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Retry / Settle Internal Clearing")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FinOsAccountingLedgerSection(state: AnikaFinOsUiState) {
    val brand = LocalAnikaBrandColors.current
    val stmts = state.statements

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, if (stmts.isTrialBalanceBalanced) brand.emerald else MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("TRIAL BALANCE & CONSOLIDATED STATEMENTS", style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                    Text(
                        "Total Debits: ${formatFinOsUsd(stmts.trialBalanceDebitsCents)}  |  Total Credits: ${formatFinOsUsd(stmts.trialBalanceCreditsCents)}",
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Royalties Collected: ${formatFinOsUsd(stmts.royaltyRevenueCollectedCents)} • Refunds: ${formatFinOsUsd(stmts.refundExpenseCents)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        item {
            val finOsExport = remember(state.statements, state.royaltyStatements) {
                RoyaltyProfitExportEngine.fromFinOs(
                    statements = state.statements,
                    royalties = state.royaltyStatements,
                )
            }
            RoyaltyProfitExportCard(
                payload = finOsExport,
                filePrefix = "anika_finos_royalty_profit",
                testTagPrefix = "finos_gl_export",
            )
        }

        items(stmts.ledgerLines, key = { it.accountName }) { line ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(line.accountName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "DR ${formatFinOsUsd(line.debitTotalCents)} • CR ${formatFinOsUsd(line.creditTotalCents)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    Text(
                        formatFinOsUsd(line.netBalanceCents),
                        fontWeight = FontWeight.Bold,
                        color = if (line.netBalanceCents >= 0) brand.cyan else brand.amber,
                    )
                }
            }
        }

        items(state.accountingEntries.take(25), key = { it.entryId }) { gl ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${gl.entryCategory} (${gl.status})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(formatFinOsUsd(gl.amountCents), fontWeight = FontWeight.Bold)
                    }
                    Text("DR: ${gl.debitAccount}  |  CR: ${gl.creditAccount}", style = MaterialTheme.typography.bodySmall)
                    Text("${gl.entryId} • ${gl.sourceDocRef} • Reconciled: ${gl.isBankReconciled}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
