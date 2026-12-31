package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.banknotes.BankNoteAuditReport
import com.example.banknotes.BankNoteInstrument
import com.example.banknotes.BankNoteKind
import com.example.banknotes.BankNotesAndPayoutEngine
import com.example.banknotes.FedReserveDistrict
import com.example.banknotes.Iso20022Pacs008Message
import com.example.banknotes.PayoutBatch
import com.example.banknotes.PayoutCategory
import com.example.banknotes.PayoutItem
import com.example.banknotes.PayoutRail
import com.example.banknotes.PayoutStatus
import com.example.bridge.sha256Hex
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale
import java.util.UUID

private enum class BankNotesTab(val label: String, val tag: String) {
    BANK_NOTES("Bank Notes Vault", "tab_bank_notes"),
    PAYOUT_BATCHES("Payout Batches & Rails", "tab_payout_batches"),
    ISO20022_MESSAGING("ISO 20022 pacs.008", "tab_iso20022"),
}

@Composable
fun BankNotesAndPayoutSection(
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current

    var selectedTab by remember { mutableStateOf(BankNotesTab.BANK_NOTES) }
    var bannerText by remember { mutableStateOf<String?>(null) }

    var bankNotes by remember { mutableStateOf(BankNotesAndPayoutEngine.loadBankNotes(context)) }
    var batches by remember { mutableStateOf(BankNotesAndPayoutEngine.loadPayoutBatches(context)) }
    var payoutItems by remember { mutableStateOf(BankNotesAndPayoutEngine.loadPayoutItems(context, null)) }
    var activeAuditReport by remember { mutableStateOf<BankNoteAuditReport?>(null) }
    var activeIsoMessage by remember { mutableStateOf<Iso20022Pacs008Message?>(null) }

    // New Note Form State
    var newNoteKind by remember { mutableStateOf(BankNoteKind.COMMERCIAL_BANK_PROMISSORY_NOTE) }
    var newFaceValueInput by remember { mutableStateOf("150000") }
    var newIssuerBankInput by remember { mutableStateOf("Citibank, N.A.") }
    var newSerialNumberInput by remember { mutableStateOf("CITI-NY-90182") }

    // New Payout Batch State
    var newBatchTitle by remember { mutableStateOf("Vendor & Royalty Weekly Settlement") }
    var selectedRail by remember { mutableStateOf(PayoutRail.FEDNOW_INSTANT) }
    var recipientNameInput by remember { mutableStateOf("Garcia Sounds Lab") }
    var recipientAccInput by remember { mutableStateOf("RTN: 021000021 / ACC: 44109283") }
    var grossAmountInput by remember { mutableStateOf("25000") }
    var withholdingRateInput by remember { mutableStateOf("5.0") }
    var memoInput by remember { mutableStateOf("Q4 Master Licensing & Audio Royalty Distribution") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("bank_notes_payout_section"),
    ) {
        item(key = "bnp_header") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(24.dp))
                        Text(
                            "Payouts & Bank Notes Orchestration Suite",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = BankNotesAndPayoutEngine.NOTICE,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        bannerText?.let { msg ->
            item(key = "bnp_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth().testTag("bnp_status_banner"),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = brand.emerald,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        item(key = "bnp_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BankNotesTab.entries.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(tab.tag),
                    )
                }
            }
        }

        when (selectedTab) {
            BankNotesTab.BANK_NOTES -> {
                // Bank Notes Metric Row
                item(key = "bn_metrics") {
                    val totalFaceValue = bankNotes.sumOf { it.faceValueUsd }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricCard(
                            title = "Total Vault Face Value",
                            value = "$${String.format(Locale.US, "%,.0f", totalFaceValue)}",
                            subtitle = "${bankNotes.size} Active Bank Notes",
                            modifier = Modifier.weight(1f),
                        )
                        MetricCard(
                            title = "Pledged as Collateral",
                            value = "$${String.format(Locale.US, "%,.0f", bankNotes.filter { it.status == "PLEDGED" }.sumOf { it.faceValueUsd })}",
                            subtitle = "Funding Payout Runs",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                activeAuditReport?.let { audit ->
                    item(key = "bn_audit_result") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("bn_audit_card"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Statutory Bank Note Audit: ${audit.noteId}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        if (audit.isLegallyNegotiable) "UCC § 3-104 NEGOTIABLE" else "NON-NEGOTIABLE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (audit.isLegallyNegotiable) brand.emerald else MaterialTheme.colorScheme.error,
                                        ),
                                    )
                                }
                                HorizontalDivider()
                                Text("Present Value: $${String.format(Locale.US, "%,.2f", audit.presentValueUsd)} (Discount Margin: $${String.format(Locale.US, "%,.2f", audit.discountMarginUsd)})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                audit.complianceFindings.forEach { finding ->
                                    Text("• $finding", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("Statutory Citations: ${audit.statutoryCitations.joinToString(" | ")}", style = MaterialTheme.typography.labelSmall.copy(color = brand.cyan))
                                Text("Report SHA-256: ${audit.reportSha256.take(24)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                            }
                        }
                    }
                }

                // New Bank Note Registration Form
                item(key = "bn_new_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Register Institutional Bank Note / Instrument", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                BankNoteKind.entries.forEach { kind ->
                                    FilterChip(
                                        selected = newNoteKind == kind,
                                        onClick = { newNoteKind = kind },
                                        label = { Text(kind.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newFaceValueInput,
                                    onValueChange = { newFaceValueInput = it },
                                    label = { Text("Face Value USD") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("input_note_face_value"),
                                )
                                OutlinedTextField(
                                    value = newSerialNumberInput,
                                    onValueChange = { newSerialNumberInput = it },
                                    label = { Text("Serial Number") },
                                    modifier = Modifier.weight(1f).testTag("input_note_serial"),
                                )
                            }
                            OutlinedTextField(
                                value = newIssuerBankInput,
                                onValueChange = { newIssuerBankInput = it },
                                label = { Text("Issuer Depository Institution") },
                                modifier = Modifier.fillMaxWidth().testTag("input_note_issuer"),
                            )
                            Button(
                                onClick = {
                                    val fv = newFaceValueInput.toDoubleOrNull() ?: 100000.0
                                    val id = "NOTE-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
                                    val newNote = BankNoteInstrument(
                                        id = id,
                                        noteKind = newNoteKind,
                                        seriesYear = "2026",
                                        serialNumber = newSerialNumberInput.trim().ifEmpty { "SER-0091" },
                                        district = FedReserveDistrict.NEW_YORK_2B,
                                        faceValueUsd = fv,
                                        issuerBankName = newIssuerBankInput.trim().ifEmpty { "Chartered Bank" },
                                        payeeOrBearer = "ANIKA INCORPORATED",
                                        annualInterestRatePct = 4.5,
                                        issueDateIso = "2026-12-30",
                                        maturityDateIso = "2027-12-30",
                                        isNegotiable = true,
                                        status = "ACTIVE",
                                        provenanceSha256 = sha256Hex("$id|$fv|${newNoteKind.name}"),
                                    )
                                    bankNotes = BankNotesAndPayoutEngine.saveBankNote(context, newNote)
                                    bannerText = "Registered Bank Note ${newNote.id} ($${String.format(Locale.US, "%,.0f", fv)})."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_register_bank_note"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Register Bank Note")
                            }
                        }
                    }
                }

                // Bank Notes List
                items(bankNotes, key = { it.id }) { note ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(note.id, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "$${String.format(Locale.US, "%,.2f", note.faceValueUsd)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = brand.emerald),
                                )
                            }
                            Text(note.noteKind.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                            Text("Issuer: ${note.issuerBankName} · Series ${note.seriesYear} · Serial: ${note.serialNumber}", style = MaterialTheme.typography.bodySmall)
                            Text("District: ${note.district.bankName} (${note.district.code})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Text(note.noteKind.legalCharacter, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                            Text("SHA-256: ${note.provenanceSha256.take(24)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                OutlinedButton(
                                    onClick = {
                                        val audit = BankNotesAndPayoutEngine.auditBankNote(note)
                                        activeAuditReport = audit
                                        bannerText = "Audited bank note ${note.id}."
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_audit_${note.id}"),
                                ) {
                                    Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Audit & Price Note", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            BankNotesTab.PAYOUT_BATCHES -> {
                // Payout Batches Summary
                item(key = "pb_metrics") {
                    val totalSettled = batches.filter { it.status == PayoutStatus.SETTLED }.sumOf { it.totalNetUsd }
                    val totalPending = batches.filter { it.status != PayoutStatus.SETTLED }.sumOf { it.totalNetUsd }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricCard(
                            title = "Settled Disbursements",
                            value = "$${String.format(Locale.US, "%,.0f", totalSettled)}",
                            subtitle = "FedNow / Wire / Base",
                            modifier = Modifier.weight(1f),
                        )
                        MetricCard(
                            title = "Pending Authorization",
                            value = "$${String.format(Locale.US, "%,.0f", totalPending)}",
                            subtitle = "Maker-Checker Controls",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // New Payout Batch Creator Form
                item(key = "pb_create_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Create Multi-Rail Payout Run (Dual-Sign)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(
                                value = newBatchTitle,
                                onValueChange = { newBatchTitle = it },
                                label = { Text("Batch Purpose / Title") },
                                modifier = Modifier.fillMaxWidth().testTag("input_batch_title"),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                PayoutRail.entries.forEach { rail ->
                                    FilterChip(
                                        selected = selectedRail == rail,
                                        onClick = { selectedRail = rail },
                                        label = { Text(rail.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = recipientNameInput,
                                    onValueChange = { recipientNameInput = it },
                                    label = { Text("Primary Recipient Name") },
                                    modifier = Modifier.weight(1f).testTag("input_recipient_name"),
                                )
                                OutlinedTextField(
                                    value = grossAmountInput,
                                    onValueChange = { grossAmountInput = it },
                                    label = { Text("Gross USD") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("input_gross_amount"),
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = recipientAccInput,
                                    onValueChange = { recipientAccInput = it },
                                    label = { Text("Routing/Account / 0x Address") },
                                    modifier = Modifier.weight(1.5f).testTag("input_recipient_acc"),
                                )
                                OutlinedTextField(
                                    value = withholdingRateInput,
                                    onValueChange = { withholdingRateInput = it },
                                    label = { Text("Withholding %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("input_withholding_rate"),
                                )
                            }
                            OutlinedTextField(
                                value = memoInput,
                                onValueChange = { memoInput = it },
                                label = { Text("Remittance Purpose Memo") },
                                modifier = Modifier.fillMaxWidth().testTag("input_payout_memo"),
                            )

                            Button(
                                onClick = {
                                    val gross = grossAmountInput.toDoubleOrNull() ?: 10000.0
                                    val withRate = withholdingRateInput.toDoubleOrNull() ?: 0.0
                                    val (_, withholding, net) = BankNotesAndPayoutEngine.calculateNetPayout(gross, withRate)

                                    val item = PayoutItem(
                                        id = "PAY-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}",
                                        batchId = "",
                                        recipientName = recipientNameInput.trim().ifEmpty { "Beneficiary" },
                                        recipientAccountOrAddress = recipientAccInput.trim().ifEmpty { "RTN: 021000021" },
                                        rail = selectedRail,
                                        category = PayoutCategory.CREATOR_ROYALTY,
                                        grossAmountUsd = gross,
                                        withholdingUsd = withholding,
                                        netAmountUsd = net,
                                        purposeMemo = memoInput.trim().ifEmpty { "Disbursement" },
                                        iso20022MessageId = "ISO-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}",
                                        status = PayoutStatus.PENDING_APPROVAL,
                                        settledAtUtc = null,
                                        receiptSha256 = sha256Hex("$gross|$net|PENDING"),
                                    )

                                    val newBatch = BankNotesAndPayoutEngine.createPayoutBatch(
                                        context = context,
                                        title = newBatchTitle.trim().ifEmpty { "Scheduled Settlement" },
                                        fundingNoteId = bankNotes.firstOrNull()?.id,
                                        rail = selectedRail,
                                        items = listOf(item),
                                        makerUserId = "leonard@anikainc.com",
                                    )
                                    batches = BankNotesAndPayoutEngine.loadPayoutBatches(context)
                                    payoutItems = BankNotesAndPayoutEngine.loadPayoutItems(context, null)
                                    bannerText = "Created batch ${newBatch.batchId} ($${String.format(Locale.US, "%,.2f", net)} net) awaiting checker authorization."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_create_payout_batch"),
                            ) {
                                Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Initiate Payout Batch (Maker Sign)")
                            }
                        }
                    }
                }

                // Batches List
                items(batches, key = { it.batchId }) { batch ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (batch.status == PayoutStatus.SETTLED) brand.emerald.copy(alpha = 0.5f) else brand.cyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("batch_card_${batch.batchId}"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(batch.batchId, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    batch.status.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (batch.status == PayoutStatus.SETTLED) brand.emerald else brand.cyan,
                                    ),
                                )
                            }
                            Text(batch.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text("Rail: ${batch.rail.label} (${batch.rail.settlementSpeed})", style = MaterialTheme.typography.bodySmall, color = brand.cyan)
                            Text("Gross: $${String.format(Locale.US, "%,.2f", batch.totalGrossUsd)} · Withholding: $${String.format(Locale.US, "%,.2f", batch.totalWithholdingUsd)} · Net: $${String.format(Locale.US, "%,.2f", batch.totalNetUsd)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                            Text("Funding Note: ${batch.fundingNoteId ?: "Direct Treasury Balance"}", style = MaterialTheme.typography.labelSmall)
                            Text("Maker: ${batch.makerUserId} · Checker: ${batch.checkerUserId ?: "Pending Sign"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)

                            if (batch.status == PayoutStatus.PENDING_APPROVAL) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = {
                                        val (settled, items) = BankNotesAndPayoutEngine.authorizeAndSettleBatch(
                                            context = context,
                                            batchId = batch.batchId,
                                            checkerUserId = "compliance-officer@anikainc.com",
                                        )
                                        batches = BankNotesAndPayoutEngine.loadPayoutBatches(context)
                                        payoutItems = BankNotesAndPayoutEngine.loadPayoutItems(context, null)
                                        bannerText = "Authorized and settled batch ${settled.batchId} (${items.size} payments disbursed)."
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("btn_authorize_${batch.batchId}"),
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Authorize & Disburse Settlement (Checker Dual-Sign)")
                                }
                            }
                        }
                    }
                }
            }

            BankNotesTab.ISO20022_MESSAGING -> {
                item(key = "iso_header") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("ISO 20022 pacs.008.001.08 Credit Transfer Generator", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "Generates standardized financial messaging payloads used by FedNow and RTP networks for real-time customer credit transfers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                activeIsoMessage?.let { msg ->
                    item(key = "iso_active_view") {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("iso_message_preview"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(msg.messageId, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    IconButton(
                                        onClick = {
                                            onCopyText(msg.messageId, msg.xmlPayloadSnippet)
                                            bannerText = "Copied ISO 20022 pacs.008 XML payload."
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy XML")
                                    }
                                }
                                Text("${msg.debtorName} -> ${msg.creditorName} ($${String.format(Locale.US, "%,.2f", msg.amountUsd)})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                Text(msg.xmlPayloadSnippet, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = brand.emerald)
                                Text("Payload SHA-256: ${msg.sha256.take(24)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                            }
                        }
                    }
                }

                items(payoutItems, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${item.id} · ${item.recipientName}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Text("Net: $${String.format(Locale.US, "%,.2f", item.netAmountUsd)} (${item.category.label})", style = MaterialTheme.typography.bodySmall.copy(color = brand.emerald))
                                Text("${item.rail.label} · ${item.purposeMemo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(
                                onClick = {
                                    val msg = BankNotesAndPayoutEngine.generateIso20022Pacs008(item)
                                    activeIsoMessage = msg
                                    bannerText = "Generated ISO 20022 message for ${item.id}."
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_iso_${item.id}"),
                            ) {
                                Text("ISO Msg", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = brand.emerald))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
        }
    }
}
