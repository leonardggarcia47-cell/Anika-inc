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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.OkHttpConnectionTransport
import com.example.finos.BicSubmissionMode
import com.example.finos.DiscountCollateralClass
import com.example.finos.DiscountCreditProgram
import com.example.finos.DiscountWindowAndInstrumentsEngine
import com.example.finos.FedRateProbeResult
import com.example.finos.GoverningInstrumentRegime
import com.example.finos.IndorsementOrTransferType
import com.example.finos.InstrumentChainVerification
import com.example.finos.InstrumentDiscountConvention
import com.example.finos.InstrumentExchangeEvalInput
import com.example.finos.InstrumentTransferEntry
import com.example.finos.Oc10ControlStatus
import com.example.finos.Oc10ReadinessControl
import com.example.finos.SavedDiscountPledgePacket
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

private enum class DwSubTab(val label: String, val tag: String) {
    WINDOW_CALC("Window Calc", "dw_sub_calc"),
    OC10_BIC("OC-10 / BIC", "dw_sub_bic"),
    NOTE_EXCHANGE("Note Exchange", "dw_sub_exchange"),
    CHAIN_LEDGER("Chain Ledger", "dw_sub_ledger"),
}

@Composable
fun DiscountWindowAndInstrumentsSection(
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    transport: ConnectionHttpTransport = remember { OkHttpConnectionTransport() },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var subTab by remember { mutableStateOf(DwSubTab.WINDOW_CALC) }
    var bannerText by remember { mutableStateOf<String?>(null) }
    var bannerIsError by remember { mutableStateOf(false) }

    // Discount Window calculator state
    var collateralClass by remember { mutableStateOf(DiscountCollateralClass.BIC_CI_LOAN) }
    var creditProgram by remember { mutableStateOf(DiscountCreditProgram.PRIMARY_CREDIT) }
    var bicMode by remember { mutableStateOf(BicSubmissionMode.AUTOMATED_LOAN_DETAIL) }
    var fmvInput by remember { mutableStateOf("1000000") }
    var drawInput by remember { mutableStateOf("650000") }
    var rateInput by remember { mutableStateOf("4.25") }
    var termDaysInput by remember { mutableStateOf("30") }
    var packetTitleInput by remember { mutableStateOf("") }
    var savedPackets by remember { mutableStateOf(DiscountWindowAndInstrumentsEngine.loadSavedPackets(context)) }

    // OC-10 / BIC checklist & live probe
    var controls by remember { mutableStateOf(DiscountWindowAndInstrumentsEngine.loadOc10Controls(context)) }
    var probeResult by remember { mutableStateOf<FedRateProbeResult?>(null) }
    var probeLoading by remember { mutableStateOf(false) }

    // Negotiable instrument discount & Art. 3 / Art. 12 evaluator state
    var instFaceInput by remember { mutableStateOf("50000") }
    var instRateInput by remember { mutableStateOf("6.50") }
    var instDaysInput by remember { mutableStateOf("90") }
    var instConvention by remember { mutableStateOf(InstrumentDiscountConvention.BANK_DISCOUNT_ACT_360) }

    var evalTitle by remember { mutableStateOf("Series A Promissory Note") }
    var isPaperWriting by remember { mutableStateOf(true) }
    var isUnconditional by remember { mutableStateOf(true) }
    var isFixedMoney by remember { mutableStateOf(true) }
    var isOrderOrBearer by remember { mutableStateOf(true) }
    var hasChoiceOfLaw by remember { mutableStateOf(true) }
    var hasElectronicControl by remember { mutableStateOf(false) }
    var paidForValue by remember { mutableStateOf(true) }
    var inGoodFaith by remember { mutableStateOf(true) }
    var withoutNotice by remember { mutableStateOf(true) }
    var waivedDefenses by remember { mutableStateOf(false) }

    // Transfer chain ledger state
    var transferChain by remember { mutableStateOf(DiscountWindowAndInstrumentsEngine.loadTransferChain(context)) }
    var chainVerification by remember { mutableStateOf<InstrumentChainVerification?>(null) }
    var txRefInput by remember { mutableStateOf("NOTE-2026-001") }
    var txType by remember { mutableStateOf(IndorsementOrTransferType.SPECIAL) }
    var txFromInput by remember { mutableStateOf("Anika Inc.") }
    var txToInput by remember { mutableStateOf("Sponsor Bank FBO") }
    var txUsdInput by remember { mutableStateOf("49187.50") }
    var txMemoInput by remember { mutableStateOf("Exchanged for value") }

    fun setBanner(msg: String, isError: Boolean = false) {
        bannerText = msg
        bannerIsError = isError
    }

    val liveCalc = remember(collateralClass, creditProgram, bicMode, fmvInput, drawInput, rateInput, termDaysInput) {
        DiscountWindowAndInstrumentsEngine.calculateDiscountWindowDraw(
            collateralClass = collateralClass,
            program = creditProgram,
            bicMode = bicMode,
            fairMarketValueUsd = fmvInput.toDoubleOrNull() ?: 0.0,
            requestedDrawUsd = drawInput.toDoubleOrNull() ?: 0.0,
            annualRatePct = rateInput.toDoubleOrNull() ?: creditProgram.defaultAnnualRatePct,
            termDays = termDaysInput.toIntOrNull() ?: 1,
        )
    }

    val liveDisc = remember(instFaceInput, instRateInput, instDaysInput, instConvention) {
        DiscountWindowAndInstrumentsEngine.calculateInstrumentDiscount(
            faceValueUsd = instFaceInput.toDoubleOrNull() ?: 0.0,
            annualRatePct = instRateInput.toDoubleOrNull() ?: 0.0,
            daysToMaturity = instDaysInput.toIntOrNull() ?: 1,
            convention = instConvention,
        )
    }

    val liveEval = remember(
        evalTitle, isPaperWriting, isUnconditional, isFixedMoney, isOrderOrBearer,
        hasChoiceOfLaw, hasElectronicControl, paidForValue, inGoodFaith, withoutNotice, waivedDefenses,
    ) {
        DiscountWindowAndInstrumentsEngine.evaluateExchangeAndHdc(
            InstrumentExchangeEvalInput(
                instrumentTitle = evalTitle,
                isPhysicalSignedWriting = isPaperWriting,
                hasUnconditionalPromiseOrOrder = isUnconditional,
                fixedAmountOfMoney = isFixedMoney,
                payableOrderOrBearer = isOrderOrBearer,
                includesChoiceOfLawOrForum = hasChoiceOfLaw,
                hasElectronicControl = hasElectronicControl,
                paidForValue = paidForValue,
                inGoodFaith = inGoodFaith,
                withoutNoticeOfDefects = withoutNotice,
                accountDebtorWaivedDefenses = waivedDefenses,
            ),
        )
    }

    val passCount = controls.count { it.status == Oc10ControlStatus.PASS }
    val readiness = if (controls.isEmpty()) 0f else passCount.toFloat() / controls.size.toFloat()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("discount_instruments_section"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "dw_header") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(22.dp))
                        Text(
                            text = "Discount Window & Negotiable Exchange",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = "OC-10 / BIC July 2026 margin benchmarks, ACT/360 borrowing simulator, and UCC Article 3 vs. 2022 Article 12 CER instrument exchange tools. Draft simulations require Reserve Bank & human approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DwSubTab.entries.forEach { tab ->
                            FilterChip(
                                selected = subTab == tab,
                                onClick = { subTab = tab },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag(tab.tag),
                            )
                        }
                    }
                }
            }
        }

        bannerText?.let { msg ->
            item(key = "dw_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (bannerIsError) MaterialTheme.colorScheme.errorContainer else brand.emeraldContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dw_status_banner"),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = if (bannerIsError) MaterialTheme.colorScheme.onErrorContainer else brand.emerald,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        when (subTab) {
            DwSubTab.WINDOW_CALC -> {
                item(key = "dw_calc_inputs") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("1. Credit Facility & BIC Mode", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                DiscountCreditProgram.entries.forEach { p ->
                                    FilterChip(
                                        selected = creditProgram == p,
                                        onClick = {
                                            creditProgram = p
                                            rateInput = String.format(Locale.US, "%.2f", p.defaultAnnualRatePct)
                                        },
                                        label = { Text(p.label) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("dw_program_${p.name.lowercase(Locale.US)}"),
                                    )
                                }
                            }
                            Text(creditProgram.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BicSubmissionMode.entries.forEach { m ->
                                    FilterChip(
                                        selected = bicMode == m,
                                        onClick = { bicMode = m },
                                        label = { Text(m.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            HorizontalDivider()
                            Text("2. Collateral Class (July 1, 2026 Reference)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                DiscountCollateralClass.entries.forEach { c ->
                                    FilterChip(
                                        selected = collateralClass == c,
                                        onClick = { collateralClass = c },
                                        label = { Text(c.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Text(
                                text = "Channel: ${collateralClass.pledgeChannel} · Benchmark haircuts: min ${collateralClass.minHaircutPct}% / avg ${collateralClass.weightedAvgHaircutPct}% / max ${collateralClass.maxHaircutPct}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = fmvInput,
                                    onValueChange = { fmvInput = it },
                                    label = { Text("Collateral FMV ($)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f).testTag("dw_fmv_input"),
                                )
                                OutlinedTextField(
                                    value = drawInput,
                                    onValueChange = { drawInput = it },
                                    label = { Text("Requested Draw ($)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f).testTag("dw_draw_input"),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = rateInput,
                                    onValueChange = { rateInput = it },
                                    label = { Text("Rate (%)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = termDaysInput,
                                    onValueChange = { termDaysInput = it },
                                    label = { Text("Term (Days)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                item(key = "dw_calc_result") {
                    val accent = if (liveCalc.isCollateralSufficient) brand.emerald else MaterialTheme.colorScheme.error
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dw_calc_result_card"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Lendable Value: ${usd(liveCalc.lendableCollateralUsd)} (Advance ${pct(liveCalc.advanceRatePct)})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                            )
                            Text(
                                text = "Haircut: ${pct(liveCalc.baseHaircutPct)} base + ${pct(liveCalc.secondaryAddOnPct)} secondary = ${pct(liveCalc.effectiveHaircutPct)} total",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = "Surplus / Deficit: ${usd(liveCalc.surplusOrDeficitUsd)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = accent,
                            )
                            Text(
                                text = "ACT/360 Interest (${liveCalc.termDays}d @ ${pct(liveCalc.annualRatePct)}): ${usd(liveCalc.interestAct360Usd)} · Total Repay: ${usd(liveCalc.totalRepaymentUsd)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = liveCalc.statusNotice,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = packetTitleInput,
                                onValueChange = { packetTitleInput = it },
                                label = { Text("Draft Pledge Packet Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("dw_packet_title_input"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        savedPackets = DiscountWindowAndInstrumentsEngine.savePledgePacket(context, packetTitleInput, liveCalc)
                                        setBanner("Saved draft pledge packet (${savedPackets.first().id}).")
                                        packetTitleInput = ""
                                    },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dw_save_packet_button"),
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save Draft")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onCopyText("Discount Window Draft", liveCalc.packetJson)
                                        setBanner("Copied JSON draft (SHA-256 ${liveCalc.packetSha256.take(12)}...).")
                                    },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dw_copy_packet_button"),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy JSON")
                                }
                            }
                        }
                    }
                }
            }

            DwSubTab.OC10_BIC -> {
                item(key = "dw_bic_summary") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("OC-10 & Sept 2026 BIC Readiness", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            LinearProgressIndicator(progress = { readiness }, modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "$passCount/${controls.size} PASS · Tap any status chip to update.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = {
                                    probeLoading = true
                                    scope.launch {
                                        val res = DiscountWindowAndInstrumentsEngine.probeTreasuryAverageRates(transport)
                                        probeResult = res
                                        probeLoading = false
                                        setBanner(res.summary, isError = !res.ok)
                                    }
                                },
                                enabled = !probeLoading,
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("dw_probe_rates_button"),
                            ) {
                                Text(if (probeLoading) "Probing Treasury API..." else "Probe Live Treasury Benchmark Rate")
                            }
                            probeResult?.let { pr ->
                                Text(
                                    text = pr.summary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pr.ok) brand.emerald else MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }

                items(controls, key = { it.id }) { ctrl ->
                    Oc10ControlCard(
                        control = ctrl,
                        onCycle = {
                            controls = DiscountWindowAndInstrumentsEngine.cycleOc10ControlStatus(context, ctrl.id)
                        },
                    )
                }

                item(key = "dw_official_links_header") {
                    Text("Official Federal Reserve Links", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }

                items(DiscountWindowAndInstrumentsEngine.officialFedLinks, key = { it.url }) { link ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        onClick = { onOpenUrl(link.url) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(link.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(link.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open ${link.title}", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            DwSubTab.NOTE_EXCHANGE -> {
                item(key = "dw_note_discount_card") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.SyncAlt, contentDescription = null, tint = brand.amber)
                                Text("Discount & Settlement Exchange Calculator", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                InstrumentDiscountConvention.entries.forEach { conv ->
                                    FilterChip(
                                        selected = instConvention == conv,
                                        onClick = { instConvention = conv },
                                        label = { Text(conv.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = instFaceInput,
                                    onValueChange = { instFaceInput = it },
                                    label = { Text("Face Value ($)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f).testTag("inst_face_input"),
                                )
                                OutlinedTextField(
                                    value = instRateInput,
                                    onValueChange = { instRateInput = it },
                                    label = { Text("Rate (%)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = instDaysInput,
                                    onValueChange = { instDaysInput = it },
                                    label = { Text("Days") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().testTag("inst_discount_result"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "Net Exchange Proceeds: ${usd(liveDisc.netProceedsUsd)}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = brand.emerald,
                                    )
                                    Text("Discount: ${usd(liveDisc.discountAmountUsd)} · Effective Yield (365d): ${pct(liveDisc.effectiveAnnualYieldPct)}", style = MaterialTheme.typography.bodySmall)
                                    Text("Bank Payor Notice: ${liveDisc.bankPayorNoticeDeadline}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Non-Bank Payor Notice: ${liveDisc.nonBankPayorNoticeDeadline}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                item(key = "dw_hdc_evaluator_card") {
                    val accent = if (liveEval.qualifiesForHdcOrTakeFree) brand.emerald else brand.amber
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("dw_hdc_evaluator_card"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Gavel, contentDescription = null, tint = accent)
                                Text("Art. 3 Paper vs. 2022 Art. 12 CER Evaluator", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            OutlinedTextField(
                                value = evalTitle,
                                onValueChange = { evalTitle = it },
                                label = { Text("Instrument Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            EvalCheckRow("Physical signed writing (UCC § 3-104 paper)", isPaperWriting) { isPaperWriting = it }
                            EvalCheckRow("Electronic exclusive control (2022 Art. 12 CER)", hasElectronicControl) { hasElectronicControl = it }
                            EvalCheckRow("Unconditional promise or order (§ 3-106)", isUnconditional) { isUnconditional = it }
                            EvalCheckRow("Fixed amount of money (§ 3-107)", isFixedMoney) { isFixedMoney = it }
                            EvalCheckRow("Payable to order or bearer (§ 3-109)", isOrderOrBearer) { isOrderOrBearer = it }
                            EvalCheckRow("Includes choice-of-law/forum clause (safe under 2022 § 3-104)", hasChoiceOfLaw) { hasChoiceOfLaw = it }
                            EvalCheckRow("Taken for value (§ 3-303)", paidForValue) { paidForValue = it }
                            EvalCheckRow("Taken in good faith", inGoodFaith) { inGoodFaith = it }
                            EvalCheckRow("Without notice of overdue/dishonor/defense", withoutNotice) { withoutNotice = it }
                            if (liveEval.regime == GoverningInstrumentRegime.UCC_ARTICLE_12_CER_ELECTRONIC) {
                                EvalCheckRow("Account debtor waived defenses (§ 9-403 / § 12-104)", waivedDefenses) { waivedDefenses = it }
                            }
                            HorizontalDivider()
                            Text(
                                text = "Regime: ${liveEval.regime.label}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                            )
                            Text(liveEval.summary, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "SHA-256: ${liveEval.reportSha256.take(24)}...",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            DwSubTab.CHAIN_LEDGER -> {
                item(key = "dw_append_transfer_card") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Append Indorsement or Art. 12 Control Transfer", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                IndorsementOrTransferType.entries.forEach { t ->
                                    FilterChip(
                                        selected = txType == t,
                                        onClick = { txType = t },
                                        label = { Text(t.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Text(txType.citation, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                            OutlinedTextField(
                                value = txRefInput,
                                onValueChange = { txRefInput = it },
                                label = { Text("Instrument Ref #") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("tx_ref_input"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = txFromInput,
                                    onValueChange = { txFromInput = it },
                                    label = { Text("From Party") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = if (txType == IndorsementOrTransferType.BLANK) "Bearer" else txToInput,
                                    onValueChange = { txToInput = it },
                                    enabled = txType != IndorsementOrTransferType.BLANK,
                                    label = { Text("To Party") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = txUsdInput,
                                    onValueChange = { txUsdInput = it },
                                    label = { Text("Consideration ($)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = txMemoInput,
                                    onValueChange = { txMemoInput = it },
                                    label = { Text("Memo") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        val res = DiscountWindowAndInstrumentsEngine.appendTransferEvent(
                                            context = context,
                                            instrumentRef = txRefInput,
                                            transferType = txType,
                                            fromParty = txFromInput,
                                            toParty = txToInput,
                                            considerationUsd = txUsdInput.toDoubleOrNull() ?: 0.0,
                                            memo = txMemoInput,
                                        )
                                        res.onSuccess { entry ->
                                            transferChain = DiscountWindowAndInstrumentsEngine.loadTransferChain(context)
                                            setBanner("Recorded ${entry.transferId} (${entry.transferType.label}).")
                                        }.onFailure { err ->
                                            setBanner(err.message ?: "Failed to record transfer.", isError = true)
                                        }
                                    },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("tx_append_button"),
                                ) {
                                    Text("Record Transfer")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val v = DiscountWindowAndInstrumentsEngine.verifyTransferChain(context)
                                        chainVerification = v
                                        setBanner(v.message, isError = !v.isIntact)
                                    },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("tx_verify_button"),
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Verify Chain")
                                }
                            }
                            chainVerification?.let { v ->
                                Text(
                                    text = "${v.message} (head=${v.headHash.take(14)}...)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = if (v.isIntact) brand.emerald else MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }

                if (savedPackets.isNotEmpty()) {
                    item(key = "dw_saved_packets_header") {
                        Text("Saved Discount Window Drafts (${savedPackets.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    items(savedPackets, key = { it.id }) { p ->
                        SavedPacketCard(p) {
                            onCopyText(p.title, p.packetJson)
                            setBanner("Copied draft packet ${p.id}.")
                        }
                    }
                }

                item(key = "dw_chain_header") {
                    Text("Indorsement & Control Chain (${transferChain.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                items(transferChain.reversed(), key = { "tr_${it.index}_${it.transferId}" }) { e ->
                    TransferEntryCard(e)
                }
            }
        }
    }
}

@Composable
private fun Oc10ControlCard(
    control: Oc10ReadinessControl,
    onCycle: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val (color, icon) = when (control.status) {
        Oc10ControlStatus.PASS -> brand.emerald to Icons.Filled.CheckCircle
        Oc10ControlStatus.PENDING -> brand.amber to Icons.Filled.WarningAmber
        Oc10ControlStatus.DEFICIENT -> MaterialTheme.colorScheme.error to Icons.Filled.WarningAmber
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = control.status.label, tint = color, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(control.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(control.reference, style = MaterialTheme.typography.labelSmall, color = color)
                Text(control.requirement, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(
                onClick = onCycle,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("oc10_cycle_${control.id}"),
            ) {
                Text(control.status.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun EvalCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SavedPacketCard(
    packet: SavedDiscountPledgePacket,
    onCopy: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${packet.title} (${packet.id})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Text("${packet.programLabel} · ${packet.collateralLabel} · Draw ${usd(packet.requestedDrawUsd)}", style = MaterialTheme.typography.bodySmall)
                Text("SHA-256: ${packet.sha256.take(24)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onCopy, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy draft packet ${packet.id}")
            }
        }
    }
}

@Composable
private fun TransferEntryCard(entry: InstrumentTransferEntry) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "#${entry.index} ${entry.transferId} · ${entry.transferType.label} (${entry.transferType.citation})",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = brand.cyan,
            )
            Text("${entry.instrumentRef}: ${entry.fromParty} → ${entry.toParty} (${usd(entry.considerationUsd)})", style = MaterialTheme.typography.bodySmall)
            if (entry.memo.isNotBlank()) {
                Text(entry.memo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("prev=${entry.prevHash.take(12)}.. hash=${entry.entryHash.take(12)}..", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun usd(v: Double): String = String.format(Locale.US, "$%,.2f", v)
private fun pct(v: Double): String = String.format(Locale.US, "%.2f%%", v)
