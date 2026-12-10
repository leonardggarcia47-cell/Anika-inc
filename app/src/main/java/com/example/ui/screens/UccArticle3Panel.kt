package com.example.ui.screens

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
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AnikaSeedData
import com.example.data.model.BusinessContractEntity
import com.example.data.model.OnchainDeploymentRecord
import com.example.nexus.UccArticle3DraftInput
import com.example.nexus.UccArticle3Engine
import com.example.nexus.UccArticle3InstrumentType
import com.example.nexus.UccBillSubtype
import com.example.nexus.UccMaturitySchedulerEngine
import com.example.nexus.UccNegotiationForm
import com.example.nexus.UccPaymentTiming
import com.example.nexus.UccPromissoryNoteTemplate
import com.example.ui.theme.LocalAnikaBrandColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun UccArticle3Panel(
    onStageUccContract: (
        contractType: String,
        title: String,
        counterpartyName: String,
        valueUsd: Double,
        obligationsCsv: String,
    ) -> Unit,
    trackedContracts: List<BusinessContractEntity> = emptyList(),
    trackedOnchainTxs: List<OnchainDeploymentRecord> = emptyList(),
    linkedWalletAddress: String? = null,
    ethUsdPrice: Double = 2500.0,
    onAdvanceContract: (String, Boolean) -> Unit = { _, _ -> },
    onDispatchLiveTx: (
        draftInput: UccArticle3DraftInput,
        recipientAddress: String,
        ethAmountDecimal: String,
        title: String,
        counterpartyName: String,
        valueUsd: Double,
        obligationsCsv: String,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    autoMaturityMonitorEnabled: Boolean = true,
    calendarSyncedContractIds: Set<String> = emptySet(),
    lastMaturityScanSummary: String? = null,
    onToggleAutoMaturityMonitor: (Boolean) -> Unit = {},
    onScanMaturitiesNow: () -> Unit = {},
    onCalendarSynced: (String?, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    var draftInput by remember { mutableStateOf(UccArticle3DraftInput()) }
    var showFullDraftText by remember { mutableStateOf(false) }
    var settlementRecipient by remember { mutableStateOf(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS) }
    var settlementEthAmount by remember { mutableStateOf("0.001") }

    val evaluation = remember(draftInput) {
        UccArticle3Engine.evaluateInstrument(draftInput)
    }
    val uccTrackedContracts = remember(trackedContracts) {
        trackedContracts.filter { it.contractType.startsWith("UCC Art. 3", ignoreCase = true) }
    }
    val maturityScheduleItems = remember(trackedContracts, calendarSyncedContractIds) {
        UccMaturitySchedulerEngine.extractMaturityScheduleItems(
            contracts = trackedContracts,
            syncedContractIds = calendarSyncedContractIds,
        )
    }
    val defaultMaturityIso = remember(
        draftInput.instrumentType,
        draftInput.noteTemplate,
        draftInput.billSubtype,
        draftInput.termMonths,
    ) {
        UccMaturitySchedulerEngine.computeDefaultMaturityIso(
            instrumentType = draftInput.instrumentType,
            noteTemplate = draftInput.noteTemplate,
            billSubtype = draftInput.billSubtype,
            termMonthsText = draftInput.termMonths,
        )
    }
    val uccOnchainRecords = remember(trackedOnchainTxs) {
        trackedOnchainTxs.filter { it.recordType == "UCC_ART3_SETTLEMENT" }
    }
    val liveTxSpecResult = remember(draftInput, settlementRecipient, settlementEthAmount, ethUsdPrice) {
        UccArticle3Engine.buildLiveSettlementTxSpec(
            input = draftInput,
            recipientAddress = settlementRecipient,
            ethAmountDecimal = settlementEthAmount,
            ethUsdPrice = ethUsdPrice,
        )
    }
    val currencyFmt = remember { NumberFormat.getCurrencyInstance(Locale.US) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ucc_article_3_panel"),
        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Gavel,
                        contentDescription = "UCC Article 3 Negotiable Instruments",
                        tint = brand.violet,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "UCC ARTICLE 3 — NEGOTIABLE INSTRUMENTS & LIVE SETTLEMENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.violet,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Promissory Note Templates · Bills of Exchange · Federal Reserve Notes",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Instrument Category Selector Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UccArticle3InstrumentType.entries.forEach { type ->
                    FilterChip(
                        selected = draftInput.instrumentType == type,
                        onClick = { draftInput = draftInput.copy(instrumentType = type) },
                        label = { Text(type.shortTitle) },
                        modifier = Modifier.testTag("ucc3_tab_${type.name.lowercase(Locale.US)}"),
                    )
                }
            }

            // Promissory Note Comprehensive Templates
            if (draftInput.instrumentType == UccArticle3InstrumentType.PROMISSORY_NOTE) {
                Text(
                    text = "PROMISSORY NOTE TEMPLATES (5 COMMERCIAL & STATUTORY MODELS)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = brand.cyan,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UccPromissoryNoteTemplate.entries.forEach { tmpl ->
                        FilterChip(
                            selected = draftInput.noteTemplate == tmpl,
                            onClick = {
                                draftInput = draftInput.copy(
                                    noteTemplate = tmpl,
                                    paymentTiming = tmpl.defaultTiming,
                                    interestRatePct = tmpl.defaultInterestPct,
                                    termMonths = tmpl.defaultTermMonths.toString(),
                                    maturityDateOrTerm = tmpl.defaultMaturityLabel,
                                )
                            },
                            label = { Text(tmpl.label) },
                            modifier = Modifier.testTag("ucc3_template_${tmpl.name.lowercase(Locale.US)}"),
                        )
                    }
                }
            }

            // Statutory Reference Banner
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = draftInput.instrumentType.statutoryTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = draftInput.instrumentType.primaryCitations,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = brand.cyan,
                    )
                    Text(
                        text = draftInput.instrumentType.legalSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Dynamic Form Inputs
            OutlinedTextField(
                value = draftInput.makerOrDrawer,
                onValueChange = { draftInput = draftInput.copy(makerOrDrawer = it) },
                label = {
                    Text(
                        when (draftInput.instrumentType) {
                            UccArticle3InstrumentType.PROMISSORY_NOTE -> "Maker (Obligor)"
                            UccArticle3InstrumentType.BILL_OF_EXCHANGE -> "Drawer (Issuer of Order)"
                            UccArticle3InstrumentType.FEDERAL_RESERVE_NOTE -> "Payor / Tendering Party"
                        },
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("ucc3_maker_input"),
            )

            if (draftInput.instrumentType == UccArticle3InstrumentType.BILL_OF_EXCHANGE) {
                OutlinedTextField(
                    value = draftInput.draweeName,
                    onValueChange = { draftInput = draftInput.copy(draweeName = it) },
                    label = { Text("Drawee (Ordered Party / Bank — UCC § 3-409 Acceptance)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ucc3_drawee_input"),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UccBillSubtype.entries.forEach { subtype ->
                        FilterChip(
                            selected = draftInput.billSubtype == subtype,
                            onClick = { draftInput = draftInput.copy(billSubtype = subtype) },
                            label = { Text(subtype.label) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = draftInput.payeeName,
                onValueChange = { draftInput = draftInput.copy(payeeName = it) },
                label = { Text("Payee / Holder (or Counterparty)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("ucc3_payee_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draftInput.principalAmountUsd,
                    onValueChange = { draftInput = draftInput.copy(principalAmountUsd = it) },
                    label = { Text("Fixed Sum (USD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("ucc3_principal_input"),
                )
                if (draftInput.instrumentType == UccArticle3InstrumentType.PROMISSORY_NOTE) {
                    OutlinedTextField(
                        value = draftInput.interestRatePct,
                        onValueChange = { draftInput = draftInput.copy(interestRatePct = it) },
                        label = { Text("Interest %") },
                        singleLine = true,
                        modifier = Modifier.weight(0.65f).testTag("ucc3_interest_input"),
                    )
                    OutlinedTextField(
                        value = draftInput.termMonths,
                        onValueChange = { draftInput = draftInput.copy(termMonths = it) },
                        label = { Text("Months") },
                        singleLine = true,
                        modifier = Modifier.weight(0.55f).testTag("ucc3_term_months_input"),
                    )
                }
            }

            if (draftInput.instrumentType == UccArticle3InstrumentType.PROMISSORY_NOTE && evaluation.amortization != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = brand.cyanContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("ucc3_amortization_summary"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "AMORTIZATION & REPAYMENT SCHEDULE PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = brand.cyan,
                        )
                        Text(
                            text = evaluation.amortization.scheduleSummary,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            text = "Total Scheduled Repayment: ${currencyFmt.format(evaluation.amortization.totalScheduledRepaymentUsd)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (draftInput.instrumentType != UccArticle3InstrumentType.FEDERAL_RESERVE_NOTE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    UccNegotiationForm.entries.forEach { form ->
                        FilterChip(
                            selected = draftInput.negotiationForm == form,
                            onClick = { draftInput = draftInput.copy(negotiationForm = form) },
                            label = { Text(form.label) },
                        )
                    }
                    UccPaymentTiming.entries.forEach { timing ->
                        FilterChip(
                            selected = draftInput.paymentTiming == timing,
                            onClick = { draftInput = draftInput.copy(paymentTiming = timing) },
                            label = { Text(timing.label) },
                        )
                    }
                }

                if (draftInput.paymentTiming == UccPaymentTiming.DEFINITE_TIME) {
                    OutlinedTextField(
                        value = draftInput.maturityDateOrTerm,
                        onValueChange = { draftInput = draftInput.copy(maturityDateOrTerm = it) },
                        label = { Text("Maturity / Definite Time Term (UCC § 3-108(b))") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = draftInput.maturityDateIso,
                        onValueChange = { draftInput = draftInput.copy(maturityDateIso = it) },
                        label = { Text("Target Maturity Date ($defaultMaturityIso)") },
                        placeholder = { Text(defaultMaturityIso) },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f).testTag("ucc3_maturity_date_input"),
                    )
                    OutlinedTextField(
                        value = draftInput.alertLeadDays,
                        onValueChange = { draftInput = draftInput.copy(alertLeadDays = it) },
                        label = { Text("Alert Lead (d)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f).testTag("ucc3_alert_lead_days_input"),
                    )
                }
            } else {
                OutlinedTextField(
                    value = draftInput.reserveDistrictNote,
                    onValueChange = { draftInput = draftInput.copy(reserveDistrictNote = it) },
                    label = { Text("Federal Reserve District / Tender Classification Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ucc3_frn_district_input"),
                )
            }

            OutlinedTextField(
                value = draftInput.paymentMedium,
                onValueChange = { draftInput = draftInput.copy(paymentMedium = it) },
                label = { Text("Medium of Payment (12 U.S.C. § 411 / 31 U.S.C. § 5103 / UCC § 3-107)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = draftInput.governingJurisdiction,
                onValueChange = { draftInput = draftInput.copy(governingJurisdiction = it) },
                label = { Text("Governing State UCC Jurisdiction") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            HorizontalDivider()

            // Statutory & Negotiability Checklist
            Text(
                text = if (evaluation.isExcludedMoneyRecord) {
                    "STATUTORY CLASSIFICATION & SCOPE AUDIT"
                } else {
                    "UCC § 3-104 NEGOTIABILITY ELEMENT CHECK (${evaluation.checklist.count { it.satisfied }}/${evaluation.checklist.size})"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (evaluation.isExcludedMoneyRecord || evaluation.isNegotiableArt3Candidate) brand.emerald else brand.amber,
            )

            evaluation.checklist.forEach { check ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = if (check.satisfied) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = if (check.satisfied) brand.emerald else brand.amber,
                        modifier = Modifier.size(16.dp).padding(top = 2.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${check.requirement} (${check.citation})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = check.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Honest Status Disclosure Notice
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = brand.amberContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = brand.amber, modifier = Modifier.size(16.dp))
                    Text(
                        text = evaluation.legalStatusNotice,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }

            if (showFullDraftText) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("ucc3_draft_preview"),
                ) {
                    Text(
                        text = evaluation.fullDraftText,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { showFullDraftText = !showFullDraftText },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ucc3_toggle_draft_btn"),
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showFullDraftText) "Hide Draft" else "Preview Text")
                }
                Button(
                    onClick = {
                        onStageUccContract(
                            draftInput.instrumentType.contractTypeLabel,
                            evaluation.formalSummaryTitle,
                            draftInput.payeeName.ifBlank { "Bearer / Designated Holder" },
                            evaluation.principalUsd,
                            evaluation.obligationsCsv,
                        )
                    },
                    modifier = Modifier.weight(1.2f).minimumInteractiveComponentSize().testTag("ucc3_stage_draft_btn"),
                ) {
                    Text("Stage UCC Draft")
                }
            }

            if (draftInput.instrumentType != UccArticle3InstrumentType.FEDERAL_RESERVE_NOTE) {
                OutlinedButton(
                    onClick = {
                        val lead = draftInput.alertLeadDays.trim().toIntOrNull() ?: 7
                        val spec = UccMaturitySchedulerEngine.buildCalendarEventSpecFromDraft(
                            input = draftInput,
                            evaluation = evaluation,
                            maturityDateIso = draftInput.maturityDateIso.ifBlank { defaultMaturityIso },
                            leadDays = lead,
                        )
                        val insertIntent = UccMaturitySchedulerEngine.buildCalendarInsertIntent(spec).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        val launched = runCatching { context.startActivity(insertIntent) }.isSuccess
                        if (!launched) {
                            runCatching {
                                val share = Intent.createChooser(
                                    UccMaturitySchedulerEngine.buildIcsShareIntent(spec),
                                    "Add UCC Maturity Event to Calendar",
                                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                context.startActivity(share)
                            }
                        }
                        onCalendarSynced(null, evaluation.formalSummaryTitle)
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("ucc3_sync_draft_calendar_btn"),
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Active ${draftInput.instrumentType.shortTitle} to Calendar (${draftInput.maturityDateIso.ifBlank { defaultMaturityIso }})")
                }
            }

            // Live Transaction Execution with Promissory Note or Bill of Exchange
            if (draftInput.instrumentType != UccArticle3InstrumentType.FEDERAL_RESERVE_NOTE) {
                HorizontalDivider()
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("ucc3_live_tx_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = "RUN LIVE BASE 8453 TRANSACTION (${draftInput.instrumentType.shortTitle.uppercase(Locale.US)})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.emerald,
                            )
                        }
                        Text(
                            text = "Signer: ${linkedWalletAddress ?: "Not connected (connect Coinbase Wallet in Wallet Manager)"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = if (linkedWalletAddress.isNullOrBlank()) brand.amber else brand.emerald,
                        )
                        OutlinedTextField(
                            value = settlementRecipient,
                            onValueChange = { settlementRecipient = it },
                            label = { Text("Base Mainnet Settlement Recipient (0x...)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("ucc3_live_tx_recipient_input"),
                        )
                        OutlinedTextField(
                            value = settlementEthAmount,
                            onValueChange = { settlementEthAmount = it },
                            label = { Text("ETH Settlement Value (0.0 for anchor only)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("ucc3_live_tx_eth_input"),
                        )
                        liveTxSpecResult.fold(
                            onSuccess = { spec ->
                                Text(
                                    text = "Payload Ready: ${spec.summaryLabel} (~${currencyFmt.format(spec.estimatedUsd)}) • Calldata ${spec.calldataHex.take(24)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = brand.cyan,
                                )
                            },
                            onFailure = { err ->
                                Text(
                                    text = err.message ?: "Invalid transaction fields.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                        )
                        Button(
                            onClick = {
                                onDispatchLiveTx(
                                    draftInput,
                                    settlementRecipient,
                                    settlementEthAmount,
                                    evaluation.formalSummaryTitle,
                                    draftInput.payeeName.ifBlank { "Bearer / Designated Holder" },
                                    evaluation.principalUsd,
                                    evaluation.obligationsCsv,
                                )
                            },
                            enabled = liveTxSpecResult.isSuccess,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = brand.emerald,
                                contentColor = brand.onEmerald,
                            ),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("ucc3_run_live_tx_btn"),
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Execute Live ${draftInput.instrumentType.shortTitle} Tx via Coinbase Wallet")
                        }
                    }
                }
            }

            // Active UCC Article 3 Tracking Ledger (Contracts + Onchain Settlements)
            if (uccTrackedContracts.isNotEmpty() || uccOnchainRecords.isNotEmpty()) {
                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = brand.violet, modifier = Modifier.size(18.dp))
                    Text(
                        text = "UCC ARTICLE 3 INSTRUMENT & SETTLEMENT TRACKER (${uccTrackedContracts.size} Instruments • ${uccOnchainRecords.size} Live Txs)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = brand.violet,
                    )
                }

                uccOnchainRecords.forEach { tx ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = brand.emeraldContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("ucc3_tracked_tx_${tx.id}"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${tx.title} • ${tx.amountLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Tx Hash: ${tx.txHashOrSignature} • Status: ${tx.status}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = brand.emerald,
                            )
                        }
                    }
                }

                uccTrackedContracts.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("ucc3_tracked_contract_${item.contractId}"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${item.title} (${item.contractType})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Stage: ${item.lifecycleStage} • Counterparty: ${item.counterpartyName} • Value ${currencyFmt.format(item.valueUsd)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Obligations: ${item.obligationsCsv}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            OutlinedButton(
                                onClick = { onAdvanceContract(item.contractId, true) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Approve & Advance UCC Stage")
                            }
                        }
                    }
                }
            }

            UccMaturityAlertsAndCalendarSection(
                scheduleItems = maturityScheduleItems,
                autoMonitorEnabled = autoMaturityMonitorEnabled,
                lastScanSummary = lastMaturityScanSummary,
                onToggleAutoMonitor = onToggleAutoMaturityMonitor,
                onScanMaturitiesNow = onScanMaturitiesNow,
                onCalendarSynced = onCalendarSynced,
            )
        }
    }
}
