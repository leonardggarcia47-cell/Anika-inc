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
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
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
import com.example.finos.IpBankAssetClass
import com.example.finos.IpBankControl
import com.example.finos.IpBankControlStatus
import com.example.finos.IpBankingSystemEngine
import com.example.finos.IpTermSheetRecord
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

private enum class IpBankSubTab(val label: String, val tag: String) {
    VALUATION("Valuation", "ipb_sub_valuation"),
    WATERFALL("Waterfall", "ipb_sub_waterfall"),
    PERFECTION("Perfection", "ipb_sub_perfection"),
    LEDGER("Term Sheets", "ipb_sub_ledger"),
}

@Composable
fun IpBankingSystemSection(
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current

    var subTab by remember { mutableStateOf(IpBankSubTab.VALUATION) }
    var bannerText by remember { mutableStateOf<String?>(null) }
    var bannerIsError by remember { mutableStateOf(false) }

    // Valuation state
    var assetClass by remember { mutableStateOf(IpBankAssetClass.MUSIC_CATALOG) }
    var annualRevInput by remember { mutableStateOf("250000") }
    var royaltyRateInput by remember { mutableStateOf("18.0") }
    var usefulLifeInput by remember { mutableStateOf("7") }
    var growthInput by remember { mutableStateOf("3.0") }
    var taxInput by remember { mutableStateOf("21.0") }
    var waccInput by remember { mutableStateOf("12.0") }
    var obsolescenceInput by remember { mutableStateOf("10.0") }

    // Waterfall state
    var principalInput by remember { mutableStateOf("100000") }
    var loanRateInput by remember { mutableStateOf("9.5") }
    var termMonthsInput by remember { mutableStateOf("60") }
    var annualRoyaltyCfInput by remember { mutableStateOf("45000") }
    var servicingFeeInput by remember { mutableStateOf("3.0") }
    var reserveSweepInput by remember { mutableStateOf("25.0") }

    // Dual perfection state
    var ucc1Filed by remember { mutableStateOf(true) }
    var uscoRecorded by remember { mutableStateOf(false) }
    var usptoRecorded by remember { mutableStateOf(false) }
    var lodExecuted by remember { mutableStateOf(false) }

    // Controls & Term Sheets
    var controls by remember { mutableStateOf(IpBankingSystemEngine.loadControls(context)) }
    var termSheetTitle by remember { mutableStateOf("") }
    var termSheets by remember { mutableStateOf(IpBankingSystemEngine.loadTermSheets(context)) }

    fun setBanner(msg: String, isError: Boolean = false) {
        bannerText = msg
        bannerIsError = isError
    }

    val valuation = remember(
        assetClass, annualRevInput, royaltyRateInput, usefulLifeInput, growthInput, taxInput, waccInput, obsolescenceInput,
    ) {
        IpBankingSystemEngine.calculateReliefFromRoyalty(
            assetClass = assetClass,
            annualAttributableRevenueUsd = annualRevInput.toDoubleOrNull() ?: 0.0,
            royaltyRatePct = royaltyRateInput.toDoubleOrNull() ?: assetClass.defaultRoyaltyRatePct,
            usefulLifeYears = usefulLifeInput.toIntOrNull() ?: 5,
            growthRatePct = growthInput.toDoubleOrNull() ?: 0.0,
            taxRatePct = taxInput.toDoubleOrNull() ?: 21.0,
            waccDiscountRatePct = waccInput.toDoubleOrNull() ?: 12.0,
            obsolescenceHaircutPct = obsolescenceInput.toDoubleOrNull() ?: 0.0,
        )
    }

    val waterfall = remember(
        principalInput, loanRateInput, termMonthsInput, annualRoyaltyCfInput, servicingFeeInput, reserveSweepInput,
    ) {
        IpBankingSystemEngine.calculateRoyaltyFacilityWaterfall(
            principalUsd = principalInput.toDoubleOrNull() ?: 0.0,
            annualInterestRatePct = loanRateInput.toDoubleOrNull() ?: 9.5,
            termMonths = termMonthsInput.toIntOrNull() ?: 60,
            expectedAnnualRoyaltyUsd = annualRoyaltyCfInput.toDoubleOrNull() ?: 0.0,
            servicingFeePctOfRoyalty = servicingFeeInput.toDoubleOrNull() ?: 0.0,
            reserveSweepPctOfExcess = reserveSweepInput.toDoubleOrNull() ?: 0.0,
        )
    }

    val perfection = remember(assetClass, ucc1Filed, uscoRecorded, usptoRecorded, lodExecuted) {
        IpBankingSystemEngine.evaluateDualPerfection(
            assetClass = assetClass,
            ucc1Filed = ucc1Filed,
            uscoRecorded = uscoRecorded,
            usptoRecorded = usptoRecorded,
            proLockboxLodExecuted = lodExecuted,
        )
    }

    val passCount = controls.count { it.status == IpBankControlStatus.PASS }
    val readiness = if (controls.isEmpty()) 0f else passCount.toFloat() / controls.size.toFloat()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("ip_banking_section"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "ipb_header") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(22.dp))
                        Text(
                            text = "IP Banking & Royalty Underwriting",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = "ISO 10668 / WIPO Relief-from-Royalty DCF valuation, DSCR cash-sweep waterfall, UCC-1 vs. USCO/USPTO dual-perfection audits & hash-chained term sheets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IpBankSubTab.entries.forEach { tab ->
                            FilterChip(
                                selected = subTab == tab,
                                onClick = { subTab = tab },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag(tab.tag),
                            )
                        }
                    }
                }
            }
        }

        bannerText?.let { msg ->
            item(key = "ipb_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (bannerIsError) MaterialTheme.colorScheme.errorContainer else brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth().testTag("ipb_status_banner"),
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
            IpBankSubTab.VALUATION -> {
                item(key = "ipb_val_inputs") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("1. IP Collateral Class & LTV Band", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                IpBankAssetClass.entries.forEach { ac ->
                                    FilterChip(
                                        selected = assetClass == ac,
                                        onClick = {
                                            assetClass = ac
                                            royaltyRateInput = ac.defaultRoyaltyRatePct.toString()
                                        },
                                        label = { Text(ac.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Text(
                                text = "Typical LTV: ${pct(assetClass.typicalLtvMinPct)}–${pct(assetClass.typicalLtvMaxPct)} · ${assetClass.federalCitation}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                NumField(annualRevInput, { annualRevInput = it }, "Annual Rev ($)", Modifier.weight(1f).testTag("ipb_rev_input"))
                                NumField(royaltyRateInput, { royaltyRateInput = it }, "Royalty (%)", Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                NumField(usefulLifeInput, { usefulLifeInput = it }, "Life (Yrs)", Modifier.weight(1f))
                                NumField(growthInput, { growthInput = it }, "Growth (%)", Modifier.weight(1f))
                                NumField(taxInput, { taxInput = it }, "Tax (%)", Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                NumField(waccInput, { waccInput = it }, "WACC (%)", Modifier.weight(1f))
                                NumField(obsolescenceInput, { obsolescenceInput = it }, "Haircut (%)", Modifier.weight(1f))
                            }
                        }
                    }
                }

                item(key = "ipb_val_result") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("ipb_val_result_card"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Indicated Fair Value: ${usd(valuation.indicatedFairValueUsd)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = brand.emerald,
                            )
                            Text(
                                text = "Conservative Max Loan (${pct(valuation.conservativeLtvPct)} LTV): ${usd(valuation.maxBankableLoanUsd)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                text = "SHA-256: ${valuation.valuationSha256.take(24)}...",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider()
                            valuation.yearlyFlows.take(5).forEach { y ->
                                Text(
                                    text = "Yr ${y.year}: Rev ${usd(y.attributableRevenueUsd)} → After-tax ${usd(y.afterTaxRoyaltySavingsUsd)} → PV ${usd(y.presentValueUsd)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                )
                            }
                        }
                    }
                }
            }

            IpBankSubTab.WATERFALL -> {
                item(key = "ipb_wf_inputs") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Royalty-Backed Facility & DSCR Waterfall", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                NumField(principalInput, { principalInput = it }, "Facility ($)", Modifier.weight(1f).testTag("ipb_principal_input"))
                                NumField(loanRateInput, { loanRateInput = it }, "APR (%)", Modifier.weight(1f))
                                NumField(termMonthsInput, { termMonthsInput = it }, "Months", Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                NumField(annualRoyaltyCfInput, { annualRoyaltyCfInput = it }, "Annual Royalty ($)", Modifier.weight(1f))
                                NumField(servicingFeeInput, { servicingFeeInput = it }, "Fee (%)", Modifier.weight(1f))
                                NumField(reserveSweepInput, { reserveSweepInput = it }, "Sweep (%)", Modifier.weight(1f))
                            }
                        }
                    }
                }

                item(key = "ipb_wf_result") {
                    val accent = when {
                        waterfall.dscrRatio >= 1.50 -> brand.emerald
                        waterfall.dscrRatio >= 1.20 -> brand.cyan
                        waterfall.dscrRatio >= 1.00 -> brand.amber
                        else -> MaterialTheme.colorScheme.error
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, accent),
                        modifier = Modifier.fillMaxWidth().testTag("ipb_wf_result_card"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "DSCR: ${String.format(Locale.US, "%.2fx", waterfall.dscrRatio)} · ${waterfall.dscrRating}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                            )
                            Text("Monthly P&I Payment: ${usd(waterfall.monthlyPaymentUsd)} (Annual: ${usd(waterfall.annualDebtServiceUsd)})", style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider()
                            Text("1. Lockbox Servicing Fee: ${usd(waterfall.monthlyServicingFeeUsd)} / mo", style = MaterialTheme.typography.labelSmall)
                            Text("2. Senior Interest: ${usd(waterfall.monthlyInterestUsd)} / mo", style = MaterialTheme.typography.labelSmall)
                            Text("3. Scheduled Principal: ${usd(waterfall.monthlyPrincipalUsd)} / mo", style = MaterialTheme.typography.labelSmall)
                            Text("4. Reserve Escrow Sweep: ${usd(waterfall.monthlyReserveSweepUsd)} / mo", style = MaterialTheme.typography.labelSmall)
                            Text("5. Borrower Residual Cash: ${usd(waterfall.monthlyBorrowerResidualUsd)} / mo", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = brand.emerald)
                        }
                    }
                }
            }

            IpBankSubTab.PERFECTION -> {
                item(key = "ipb_perfection_card") {
                    val accent = if (perfection.isFullyPerfected) brand.emerald else MaterialTheme.colorScheme.error
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("ipb_perfection_card"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = accent)
                                Text("Dual Perfection Audit: ${assetClass.label}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            Text(assetClass.perfectionSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            CheckRow("State UCC-1 financing statement filed (general intangibles/accounts)", ucc1Filed) { ucc1Filed = it }
                            CheckRow("U.S. Copyright Office (USCO) recorded (17 U.S.C. § 205)", uscoRecorded) { uscoRecorded = it }
                            CheckRow("USPTO Assignment Center recorded (35 U.S.C. § 261 / § 1060)", usptoRecorded) { usptoRecorded = it }
                            CheckRow("PRO / Distributor Letter of Direction (LOD) lockbox executed", lodExecuted) { lodExecuted = it }
                            HorizontalDivider()
                            Text("Risk Rating: ${perfection.riskRating}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = accent)
                            perfection.missingSteps.forEach { m -> Text("• $m", style = MaterialTheme.typography.bodySmall) }
                            Text(perfection.recommendation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                item(key = "ipb_dd_summary") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Due Diligence Checklist ($passCount/${controls.size} PASS)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            LinearProgressIndicator(progress = { readiness }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                items(controls, key = { it.id }) { ctrl ->
                    IpBankControlCard(ctrl) {
                        controls = IpBankingSystemEngine.cycleControlStatus(context, ctrl.id)
                    }
                }

                items(IpBankingSystemEngine.officialLinks, key = { it.url }) { link ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        onClick = { onOpenUrl(link.url) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(link.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(link.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open ${link.title}", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            IpBankSubTab.LEDGER -> {
                item(key = "ipb_save_card") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Record Draft IP Banking Term Sheet", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(
                                value = termSheetTitle,
                                onValueChange = { termSheetTitle = it },
                                label = { Text("Term Sheet Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("ipb_termsheet_title_input"),
                            )
                            Text(
                                text = "Snapshot: ${assetClass.label} · FV ${usd(valuation.indicatedFairValueUsd)} · Max Loan ${usd(valuation.maxBankableLoanUsd)} · DSCR ${String.format(Locale.US, "%.2fx", waterfall.dscrRatio)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        termSheets = IpBankingSystemEngine.saveTermSheet(context, termSheetTitle, valuation, waterfall, perfection)
                                        setBanner("Saved draft term sheet ${termSheets.last().id}.")
                                        termSheetTitle = ""
                                    },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ipb_save_termsheet_btn"),
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save Sheet")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val (ok, msg) = IpBankingSystemEngine.verifyTermSheetChain(context)
                                        setBanner(msg, isError = !ok)
                                    },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ipb_verify_chain_btn"),
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Verify Chain")
                                }
                            }
                        }
                    }
                }

                items(termSheets.reversed(), key = { it.id }) { sheet ->
                    TermSheetRowCard(sheet) {
                        onCopyText(
                            sheet.title,
                            "ID: ${sheet.id}\nTitle: ${sheet.title}\nClass: ${sheet.assetClass.label}\nFair Value: ${usd(sheet.fairValueUsd)}\nMax Loan: ${usd(sheet.maxLoanUsd)}\nProposed Facility: ${usd(sheet.proposedFacilityUsd)}\nDSCR: ${String.format(Locale.US, "%.2fx", sheet.dscrRatio)}\nPerfection: ${sheet.perfectionStatus}\nSHA-256: ${sheet.entryHash}",
                        )
                        setBanner("Copied ${sheet.id}.")
                    }
                }
            }
        }
    }
}

@Composable
private fun NumField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun IpBankControlCard(ctrl: IpBankControl, onCycle: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    val (color, icon) = when (ctrl.status) {
        IpBankControlStatus.PASS -> brand.emerald to Icons.Filled.CheckCircle
        IpBankControlStatus.PENDING -> brand.amber to Icons.Filled.WarningAmber
        IpBankControlStatus.DEFICIENT -> MaterialTheme.colorScheme.error to Icons.Filled.WarningAmber
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = ctrl.status.label, tint = color, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(ctrl.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(ctrl.standard, style = MaterialTheme.typography.labelSmall, color = color)
                Text(ctrl.requirement, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = onCycle, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(ctrl.status.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun TermSheetRowCard(sheet: IpTermSheetRecord, onCopy: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${sheet.title} (${sheet.id})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Text("${sheet.assetClass.label} · FV ${usd(sheet.fairValueUsd)} · Max ${usd(sheet.maxLoanUsd)} · DSCR ${String.format(Locale.US, "%.2fx", sheet.dscrRatio)}", style = MaterialTheme.typography.bodySmall)
                Text("${sheet.perfectionStatus} · hash=${sheet.entryHash.take(16)}..", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onCopy, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy term sheet ${sheet.id}")
            }
        }
    }
}

private fun usd(v: Double): String = String.format(Locale.US, "$%,.2f", v)
private fun pct(v: Double): String = String.format(Locale.US, "%.1f%%", v)
