package com.example.ledger

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.export.RoyaltyProfitExportCard
import com.example.export.RoyaltyProfitExportPayload
import com.example.ui.theme.LocalAnikaBrandColors
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun IpLedgerValuationsTab(
    snapshot: AiStudioIpLedgerSnapshot,
    onUpdateOwnerValuation: (entryId: String, valueUsd: Double, method: IpValuationMethod, royaltyPct: Double) -> Boolean,
    onApplyReliefFromRoyalty: (entryId: String, annualRevUsd: Double, royaltyPct: Double, discountPct: Double, years: Int) -> ReliefFromRoyaltyResult?,
) {
    val brand = LocalAnikaBrandColors.current
    val usd = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    var selectedEntryId by rememberSaveable { mutableStateOf(snapshot.entries.firstOrNull()?.id.orEmpty()) }
    val selectedEntry = snapshot.entries.firstOrNull { it.id == selectedEntryId } ?: snapshot.entries.firstOrNull()

    var ownerValueText by rememberSaveable(selectedEntry?.id) {
        mutableStateOf(selectedEntry?.estimatedValueUsd?.let { if (it > 0) it.toString() else "" } ?: "")
    }
    var ownerRoyaltyText by rememberSaveable(selectedEntry?.id) {
        mutableStateOf(selectedEntry?.incomingRoyaltyRatePercent?.toString() ?: "10.0")
    }
    var ownerMethod by rememberSaveable(selectedEntry?.id) {
        mutableStateOf(selectedEntry?.valuationMethod ?: IpValuationMethod.OWNER_DECLARED)
    }

    var annualRevText by rememberSaveable { mutableStateOf("100000") }
    var rfrRoyaltyText by rememberSaveable { mutableStateOf("10.0") }
    var discountText by rememberSaveable { mutableStateOf("12.0") }
    var yearsText by rememberSaveable { mutableStateOf("5") }
    var lastCalc by remember { mutableStateOf<ReliefFromRoyaltyResult?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (snapshot.entries.isEmpty()) {
            Text("Register an IP asset first to assign a valuation.", style = MaterialTheme.typography.bodyMedium)
            return
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Select IP Asset", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                snapshot.entries.forEach { entry ->
                    FilterChip(
                        selected = entry.id == selectedEntry?.id,
                        onClick = { selectedEntryId = entry.id },
                        label = { Text(entry.id) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }
            selectedEntry?.let {
                Text("${it.title} • Current: ${if (it.isValued) usd.format(it.estimatedValueUsd) else "Unappraised"}", style = MaterialTheme.typography.bodySmall, color = brand.cyan)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Set Owner Valuation & Royalty Rate", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ownerValueText,
                        onValueChange = { ownerValueText = it },
                        label = { Text("Value USD") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.3f).testTag("ip_val_owner_input"),
                    )
                    OutlinedTextField(
                        value = ownerRoyaltyText,
                        onValueChange = { ownerRoyaltyText = it },
                        label = { Text("Incoming %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IpValuationMethod.entries.forEach { m ->
                        FilterChip(
                            selected = ownerMethod == m,
                            onClick = { ownerMethod = m },
                            label = { Text(m.label) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                Button(
                    onClick = {
                        selectedEntry?.let {
                            onUpdateOwnerValuation(
                                it.id,
                                ownerValueText.replace(",", "").toDoubleOrNull() ?: 0.0,
                                ownerMethod,
                                ownerRoyaltyText.toDoubleOrNull() ?: 10.0,
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = brand.cyan, contentColor = brand.onCyan),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ip_val_save_owner_btn"),
                ) {
                    Text("Save Declared Valuation", fontWeight = FontWeight.Bold)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.testTag("ip_rfr_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Calculate, contentDescription = null, tint = brand.violet)
                    Column {
                        Text("Relief-from-Royalty Calculator", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("Advisory PV estimate — not a certified appraisal", style = MaterialTheme.typography.labelSmall, color = brand.violet)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = annualRevText,
                        onValueChange = { annualRevText = it },
                        label = { Text("Annual Rev USD") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.3f).testTag("ip_rfr_revenue_input"),
                    )
                    OutlinedTextField(
                        value = rfrRoyaltyText,
                        onValueChange = { rfrRoyaltyText = it },
                        label = { Text("Rate %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = { Text("Discount %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = yearsText,
                        onValueChange = { yearsText = it },
                        label = { Text("Years") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                Button(
                    onClick = {
                        selectedEntry?.let { entry ->
                            lastCalc = onApplyReliefFromRoyalty(
                                entry.id,
                                annualRevText.replace(",", "").toDoubleOrNull() ?: 0.0,
                                rfrRoyaltyText.toDoubleOrNull() ?: 10.0,
                                discountText.toDoubleOrNull() ?: 12.0,
                                yearsText.toIntOrNull() ?: 5,
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = brand.violet, contentColor = brand.onViolet),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ip_rfr_apply_btn"),
                ) {
                    Text("Compute & Apply Valuation", fontWeight = FontWeight.Bold)
                }
                lastCalc?.let { c ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("ip_rfr_output"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Estimated PV: ${usd.format(c.presentValueUsd)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = brand.violet)
                            Text("Annual Royalty Savings: ${usd.format(c.annualRoyaltySavingsUsd)}/yr • 50% Base: ${usd.format(c.borrowingBaseUsd)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun IpLedgerPayoutsTab(
    snapshot: AiStudioIpLedgerSnapshot,
    onRecordEvent: (
        entryId: String,
        counterparty: String,
        type: IpLedgerEventType,
        grossBaseUsd: Double,
        royaltyPct: Double,
        explicitAmountUsd: Double?,
        settlementRail: String,
        txRef: String,
        status: IpPayoutStatus,
        notes: String,
    ) -> Boolean,
) {
    val brand = LocalAnikaBrandColors.current
    val usd = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    var selectedEntryId by rememberSaveable { mutableStateOf(snapshot.entries.firstOrNull()?.id.orEmpty()) }
    val selectedEntry = snapshot.entries.firstOrNull { it.id == selectedEntryId } ?: snapshot.entries.firstOrNull()

    var eventType by rememberSaveable { mutableStateOf(IpLedgerEventType.ROYALTY_ACCRUED) }
    var counterparty by rememberSaveable { mutableStateOf("") }
    var grossText by rememberSaveable { mutableStateOf("10000") }
    var rateText by rememberSaveable(selectedEntry?.id) {
        mutableStateOf(selectedEntry?.incomingRoyaltyRatePercent?.toString() ?: "10.0")
    }
    var explicitText by rememberSaveable { mutableStateOf("") }
    var rail by rememberSaveable { mutableStateOf("Base Mainnet (USDC)") }
    var txRef by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = brand.emerald)
                    Text("Record Royalty or Payout Event", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    snapshot.entries.forEach { entry ->
                        FilterChip(
                            selected = entry.id == selectedEntry?.id,
                            onClick = { selectedEntryId = entry.id },
                            label = { Text(entry.id) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        IpLedgerEventType.ROYALTY_ACCRUED,
                        IpLedgerEventType.PARTNER_PAYOUT_RECEIVED,
                        IpLedgerEventType.CREATOR_PAYOUT_RECORDED,
                    ).forEach { t ->
                        FilterChip(
                            selected = eventType == t,
                            onClick = { eventType = t },
                            label = { Text(t.label) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("ip_event_type_${t.name}"),
                        )
                    }
                }
                OutlinedTextField(
                    value = counterparty,
                    onValueChange = { counterparty = it },
                    label = { Text("Licensee / Partner / Payee") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ip_event_counterparty_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grossText,
                        onValueChange = { grossText = it },
                        label = { Text("Gross Base USD") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.2f).testTag("ip_event_gross_input"),
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("Rate %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.9f),
                    )
                    OutlinedTextField(
                        value = explicitText,
                        onValueChange = { explicitText = it },
                        label = { Text("Override $") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rail, onValueChange = { rail = it }, label = { Text("Rail") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = txRef, onValueChange = { txRef = it }, label = { Text("Tx / Invoice Ref") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Audit Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Button(
                    onClick = {
                        selectedEntry?.let { entry ->
                            val status = when (eventType) {
                                IpLedgerEventType.ROYALTY_ACCRUED -> IpPayoutStatus.PENDING_PARTNER
                                IpLedgerEventType.PARTNER_PAYOUT_RECEIVED ->
                                    if (rail.contains("Base", ignoreCase = true) || txRef.startsWith("0x")) IpPayoutStatus.RECEIVED_ONCHAIN
                                    else IpPayoutStatus.RECEIVED_OFFCHAIN
                                IpLedgerEventType.CREATOR_PAYOUT_RECORDED -> IpPayoutStatus.RECEIVED_OFFCHAIN
                                IpLedgerEventType.VALUATION_ADJUSTMENT -> IpPayoutStatus.WAIVED_0_PERCENT
                            }
                            val ok = onRecordEvent(
                                entry.id,
                                counterparty,
                                eventType,
                                grossText.replace(",", "").toDoubleOrNull() ?: 0.0,
                                rateText.toDoubleOrNull() ?: 10.0,
                                explicitText.replace(",", "").toDoubleOrNull(),
                                rail,
                                txRef,
                                status,
                                notes,
                            )
                            if (ok) {
                                counterparty = ""
                                explicitText = ""
                                txRef = ""
                                notes = ""
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = brand.emerald, contentColor = brand.onEmerald),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ip_event_record_btn"),
                ) {
                    Text("Append Hash-Chained Ledger Event", fontWeight = FontWeight.Bold)
                }
            }
        }

        Text(
            "Append-Only Event History (${snapshot.events.size})",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
        if (snapshot.events.isEmpty()) {
            Text(
                "No royalty accruals or payouts logged yet. Actual received and creator payout totals are honestly $0.00.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            snapshot.events.reversed().forEach { ev ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("ip_ledger_event_${ev.id}"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ev.eventType.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            Badge(containerColor = if (ev.creatorPaidOutUsd > 0) brand.amberContainer else brand.emeraldContainer) {
                                Text(
                                    ev.status.label,
                                    color = if (ev.creatorPaidOutUsd > 0) brand.amber else brand.emerald,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text("${ev.ipTitle} • ${ev.counterparty}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "In: ${usd.format(ev.incomingRoyaltyUsd)} • Creator Out: ${usd.format(ev.creatorPaidOutUsd)} • Base: ${usd.format(ev.grossBaseUsd)} (${ev.royaltyRatePercent}%)",
                            style = MaterialTheme.typography.labelSmall,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            "SHA-256: ${ev.entryHashSha256}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun IpLedgerExportTab(
    payload: RoyaltyProfitExportPayload,
    chainIntegrityValid: Boolean,
    eventCount: Int,
    onStatusMessage: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = if (chainIntegrityValid) brand.emeraldContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, if (chainIntegrityValid) brand.emerald else MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "SHA-256 Audit Chain: ${if (chainIntegrityValid) "VERIFIED" else "MISMATCH"} across $eventCount event(s). Exports include every AI Studio IP valuation, incoming royalty, and creator payout amount.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp),
            )
        }
        RoyaltyProfitExportCard(
            payload = payload,
            filePrefix = "anika_ai_studio_ip_ledger",
            testTagPrefix = "ip_ledger_export",
            onStatusMessage = onStatusMessage,
        )
    }
}
