package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.androidtools.AndroidDocumentExportHelper
import com.example.data.model.FinOsRailKind
import com.example.finos.AnikaFinOsUiState
import com.example.finos.BankMoneySkill
import com.example.finos.BankSkillsAndWritePermissionsEngine
import com.example.finos.BankWriteScope
import com.example.finos.BankingConnectionsAndRailsEngine
import com.example.finos.GuardedMoneyMoveResult
import com.example.finos.RoyaltyAndProfitExportEngine
import com.example.finos.RoyaltyProfitFilter
import com.example.ui.screens.FinOsKpiPill
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

private enum class RoyaltyCenterSubTab(val label: String, val tag: String) {
    EXPORT_CENTER("Profit & Royalty Export", "rpe_sub_export"),
    FINANCIAL_TOOLS("Financial Calculators", "rpe_sub_tools"),
    BANK_SKILLS("Bank Skills & Move", "rpe_sub_bank_skills"),
    WRITE_PERMS("Write Permissions", "rpe_sub_write_perms"),
}

@Composable
fun RoyaltyProfitExportSection(
    finOsState: AnikaFinOsUiState,
    onCopyText: (String, String) -> Unit,
    onExecuteTreasuryTransfer: (String, String, Double, String) -> Unit,
    onExecutePayment: (String, String, String, Double, FinOsRailKind, String, String) -> Unit,
    onPayGarciaRoyalty: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current

    var subTab by remember { mutableStateOf(RoyaltyCenterSubTab.EXPORT_CENTER) }
    var activeFilter by remember { mutableStateOf(RoyaltyProfitFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var bannerText by remember { mutableStateOf<String?>(null) }
    var exportPreview by remember { mutableStateOf<String?>(null) }
    var exportAudits by remember { mutableStateOf(RoyaltyAndProfitExportEngine.loadExportAudits(context)) }

    // Write Permissions state
    var grants by remember { mutableStateOf(BankSkillsAndWritePermissionsEngine.loadWritePermissions(context)) }
    var grantorInput by remember { mutableStateOf("Leonard Garcia (CEO / CFO)") }
    var operatorInput by remember { mutableStateOf("ANIKA Treasury AI Agent") }
    var maxSingleInput by remember { mutableStateOf("25000.00") }
    var dailyLimitInput by remember { mutableStateOf("100000.00") }
    var grantMemoInput by remember { mutableStateOf("Royalty disbursements & multi-entity treasury sweep") }
    var selectedScopes by remember {
        mutableStateOf(
            setOf(
                BankWriteScope.TREASURY_TRANSFER_WRITE,
                BankWriteScope.ROYALTY_DISBURSAL_WRITE,
                BankWriteScope.FEDNOW_ISO_WRITE,
                BankWriteScope.NACHA_ACH_WRITE,
                BankWriteScope.ESCROW_ALLOCATE_WRITE,
            ),
        )
    }
    var esignConfirmed by remember { mutableStateOf(true) }

    // Bank Skills & Money Movement state
    var selectedSkill by remember { mutableStateOf(BankMoneySkill.INTERNAL_TREASURY_SWEEP) }
    var selectedGrantId by remember(grants) {
        mutableStateOf(grants.firstOrNull { it.status == "ACTIVE" }?.grantId)
    }
    var sourceAccountId by remember(finOsState.treasuryAccounts) {
        mutableStateOf(finOsState.treasuryAccounts.firstOrNull()?.accountId ?: "ACCT-ANIKA-OP-INT")
    }
    var destAccountOrLabel by remember { mutableStateOf("ACCT-GARCIA-ROY-INT") }
    var destRoutingAba by remember { mutableStateOf("121000358") }
    var counterpartyName by remember { mutableStateOf("Garcia Sounds Publishing & Masters") }
    var moveAmountInput by remember { mutableStateOf("5000.00") }
    var moveMemoInput by remember { mutableStateOf("Royalty settlement & working capital transfer") }
    var lastMoveResult by remember { mutableStateOf<GuardedMoneyMoveResult?>(null) }
    var moneyMoves by remember { mutableStateOf(BankSkillsAndWritePermissionsEngine.loadMoneyMoves(context)) }

    // Financial Tools state
    var calcGrossInput by remember { mutableStateOf("250000.00") }
    var calcOpexInput by remember { mutableStateOf("45000.00") }
    var calcRoyaltyBpsInput by remember { mutableStateOf("1500") }
    var calcPlatformBpsInput by remember { mutableStateOf("250") }
    var calcTaxReserveBpsInput by remember { mutableStateOf("2100") }
    var calcBurnInput by remember { mutableStateOf("18000.00") }
    var calcDebtInput by remember { mutableStateOf("4500.00") }
    var calcInflowInput by remember { mutableStateOf("32000.00") }

    val report = remember(finOsState, activeFilter, searchQuery, grants, moneyMoves) {
        RoyaltyAndProfitExportEngine.buildConsolidatedReport(
            context = context,
            finOsState = finOsState,
            filter = activeFilter,
            searchQuery = searchQuery,
        )
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        if (uri != null) {
            val bytes = AndroidDocumentExportHelper.renderTextToPdfBytes(
                title = "ANIKA Royalty & Profit Export (${report.reportId})",
                bodyText = RoyaltyAndProfitExportEngine.toPdfBodyText(report),
                footerHash = report.reportSha256,
            )
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                true
            }.getOrDefault(false)
            if (saved) {
                RoyaltyAndProfitExportEngine.recordExportAudit(context, "SAF_PDF", report)
                exportAudits = RoyaltyAndProfitExportEngine.loadExportAudits(context)
            }
            bannerText = if (saved) "Saved Royalty & Profit PDF (${bytes.size} bytes)." else "Unable to write PDF file."
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            val csvText = RoyaltyAndProfitExportEngine.toCsvReport(report)
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(csvText.toByteArray(Charsets.UTF_8)) }
                true
            }.getOrDefault(false)
            if (saved) {
                RoyaltyAndProfitExportEngine.recordExportAudit(context, "SAF_CSV", report)
                exportAudits = RoyaltyAndProfitExportEngine.loadExportAudits(context)
            }
            bannerText = if (saved) "Exported RFC 4180 CSV (${report.totalRowsMatched} rows)." else "Unable to write CSV file."
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("royalty_profit_export_section_root"),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Analytics, contentDescription = "Royalty & Profit Export Center", tint = brand.emerald)
                    Column {
                        Text(
                            "ROYALTY & PROFIT EXPORT CENTER",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Revenue Reporting • Financial Tools • Bank Write Skills",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Text(
                    RoyaltyAndProfitExportEngine.NOTICE,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RoyaltyCenterSubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = subTab == tab,
                            onClick = { subTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag(tab.tag),
                        )
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("royalty_profit_export_section"),
        ) {

        bannerText?.let { msg ->
            item(key = "rpe_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth().testTag("rpe_banner_card"),
                ) {
                    Text(msg, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        when (subTab) {
            RoyaltyCenterSubTab.EXPORT_CENTER -> {
                item(key = "rpe_kpi_grid") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().testTag("rpe_kpi_card"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "CONSOLIDATED REVENUE & PROFIT (${report.reportId})",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FinOsKpiPill(
                                    label = "Gross Revenue",
                                    value = "$${String.format(Locale.US, "%,.2f", report.totalGrossRevenueUsd)}",
                                    modifier = Modifier.weight(1f),
                                )
                                FinOsKpiPill(
                                    label = "Net Profit (${String.format(Locale.US, "%.1f", report.profitMarginPct)}%)",
                                    value = "$${String.format(Locale.US, "%,.2f", report.netProfitUsd)}",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FinOsKpiPill(
                                    label = "Royalties In / Payable",
                                    value = "$${String.format(Locale.US, "%,.0f", report.totalRoyaltyRevenueUsd)} / $${String.format(Locale.US, "%,.0f", report.totalRoyaltyPayableUsd)}",
                                    modifier = Modifier.weight(1f),
                                )
                                FinOsKpiPill(
                                    label = "Authorized Moves (${report.activeWriteGrantsCount} grants)",
                                    value = "$${String.format(Locale.US, "%,.2f", report.totalAuthorizedMovesUsd)}",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Text(
                                "Internal Cash: $${String.format(Locale.US, "%,.2f", report.internalOperatingCashUsd)} • GL Balanced: ${report.trialBalanceBalanced} • Exports Logged: ${exportAudits.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }

                item(key = "rpe_filter_bar") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            RoyaltyProfitFilter.entries.forEach { f ->
                                FilterChip(
                                    selected = activeFilter == f,
                                    onClick = { activeFilter = f },
                                    label = { Text(f.label) },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("rpe_filter_${f.name}"),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Search transactions, counterparties, or rails") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("rpe_search_input"),
                        )
                    }
                }

                item(key = "rpe_export_actions_1") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val csv = RoyaltyAndProfitExportEngine.toCsvReport(report)
                                onCopyText("ANIKA Royalty & Profit CSV", csv)
                                RoyaltyAndProfitExportEngine.recordExportAudit(context, "CSV", report)
                                exportAudits = RoyaltyAndProfitExportEngine.loadExportAudits(context)
                                exportPreview = csv
                                bannerText = "Generated & copied CSV (${report.totalRowsMatched} rows)."
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_rpe_export_csv"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export CSV")
                        }
                        OutlinedButton(
                            onClick = {
                                val json = RoyaltyAndProfitExportEngine.toJsonReport(report)
                                onCopyText("ANIKA Royalty & Profit JSON", json)
                                RoyaltyAndProfitExportEngine.recordExportAudit(context, "JSON", report)
                                exportAudits = RoyaltyAndProfitExportEngine.loadExportAudits(context)
                                exportPreview = json
                                bannerText = "Generated & copied SHA-256 JSON report."
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_rpe_export_json"),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export JSON")
                        }
                    }
                }

                item(key = "rpe_export_actions_2") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val md = RoyaltyAndProfitExportEngine.toMarkdownReport(report)
                                onCopyText("ANIKA Royalty & Profit Markdown", md)
                                RoyaltyAndProfitExportEngine.recordExportAudit(context, "MARKDOWN", report)
                                exportAudits = RoyaltyAndProfitExportEngine.loadExportAudits(context)
                                exportPreview = md
                                bannerText = "Generated & copied Markdown (.md) audit report."
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_rpe_export_md"),
                        ) {
                            Text("Export .MD")
                        }
                        OutlinedButton(
                            onClick = {
                                val ok = AndroidDocumentExportHelper.printOrSavePdf(
                                    context = context,
                                    jobName = "ANIKA_Royalty_Profit_${report.reportId}",
                                    title = "ANIKA Royalty & Profit Audit (${report.reportId})",
                                    bodyText = RoyaltyAndProfitExportEngine.toPdfBodyText(report),
                                    footerHash = report.reportSha256,
                                )
                                RoyaltyAndProfitExportEngine.recordExportAudit(context, "PRINT_PDF", report)
                                exportAudits = RoyaltyAndProfitExportEngine.loadExportAudits(context)
                                bannerText = if (ok) "Opened Android Print / Save PDF dialog." else "Print framework unavailable."
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_rpe_print_pdf"),
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Print / PDF")
                        }
                    }
                }

                item(key = "rpe_export_actions_3") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                runCatching { saveCsvLauncher.launch("ANIKA_Royalty_Profit_${report.reportId}.csv") }
                                    .onFailure { bannerText = "Document picker unavailable." }
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_rpe_saf_csv"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save CSV File")
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching { savePdfLauncher.launch("ANIKA_Royalty_Profit_${report.reportId}.pdf") }
                                    .onFailure { bannerText = "Document picker unavailable." }
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_rpe_saf_pdf"),
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save PDF (Drive)")
                        }
                    }
                }

                exportPreview?.let { preview ->
                    item(key = "rpe_export_preview") {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("rpe_export_preview_card"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Export Preview (SHA-256 ${report.reportSha256.take(14)}…)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    OutlinedButton(
                                        onClick = {
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "ANIKA Royalty & Profit Report ${report.reportId}")
                                                putExtra(Intent.EXTRA_TEXT, preview)
                                            }
                                            runCatching { context.startActivity(Intent.createChooser(share, "Share Export")) }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Text("Share")
                                    }
                                }
                                Text(preview.take(900), style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }

                if (report.railBreakdown.isNotEmpty()) {
                    item(key = "rpe_rail_breakdown") {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Rail & Engine Volume Breakdown", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                report.railBreakdown.forEach { rb ->
                                    Text(
                                        "• ${rb.railLabel}: ${rb.txCount} tx • Gross $${String.format(Locale.US, "%,.2f", rb.grossVolumeUsd)} • Net $${String.format(Locale.US, "%,.2f", rb.netImpactUsd)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "rpe_rows_header") {
                    Text(
                        "Consolidated Transaction & Revenue Rows (${report.totalRowsMatched})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                itemsIndexed(report.rows.take(30), key = { _, r -> "rpe_row_${r.sourceSystem}_${r.rowId}" }) { idx, r ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("rpe_tx_row_$idx"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${r.sourceSystem} • ${r.status}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.cyan)
                                Text("Gross $${String.format(Locale.US, "%,.2f", r.grossUsd)}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                            }
                            Text(r.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text(
                                "${r.counterparty} • ${r.railLabel} • Fee/Roy: $${String.format(Locale.US, "%,.2f", r.royaltyOrFeeUsd)} • Net: $${String.format(Locale.US, "%,.2f", r.netProfitImpactUsd)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            RoyaltyCenterSubTab.FINANCIAL_TOOLS -> {
                item(key = "ft_waterfall_card") {
                    val wf = remember(calcGrossInput, calcOpexInput, calcRoyaltyBpsInput, calcPlatformBpsInput, calcTaxReserveBpsInput) {
                        BankSkillsAndWritePermissionsEngine.computeNetProfitAndWithholding(
                            grossRevenueUsd = calcGrossInput.toDoubleOrNull() ?: 0.0,
                            operatingExpenseUsd = calcOpexInput.toDoubleOrNull() ?: 0.0,
                            royaltyRateBps = calcRoyaltyBpsInput.toIntOrNull() ?: 1500,
                            platformFeeBps = calcPlatformBpsInput.toIntOrNull() ?: 250,
                            taxReserveBps = calcTaxReserveBpsInput.toIntOrNull() ?: 2100,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("ft_waterfall_card"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("PROFIT WATERFALL & TAX-RESERVE TOOL", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(calcGrossInput, { calcGrossInput = it }, label = { Text("Gross Rev ($)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f).testTag("calc_gross_input"))
                                OutlinedTextField(calcOpexInput, { calcOpexInput = it }, label = { Text("OpEx ($)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f).testTag("calc_opex_input"))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(calcRoyaltyBpsInput, { calcRoyaltyBpsInput = it }, label = { Text("Royalty bps") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f).testTag("calc_royalty_bps_input"))
                                OutlinedTextField(calcPlatformBpsInput, { calcPlatformBpsInput = it }, label = { Text("Fee bps") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(calcTaxReserveBpsInput, { calcTaxReserveBpsInput = it }, label = { Text("Tax bps") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f).testTag("calc_tax_bps_input"))
                            }
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Royalty Pool: $${String.format(Locale.US, "%,.2f", wf.royaltyPoolUsd)} • Platform Fees: $${String.format(Locale.US, "%,.2f", wf.platformFeeUsd)}", style = MaterialTheme.typography.bodySmall)
                                    Text("Pre-Tax Income: $${String.format(Locale.US, "%,.2f", wf.preTaxProfitUsd)} • Tax Reserve Escrow: $${String.format(Locale.US, "%,.2f", wf.taxReserveUsd)}", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "Net Distributable Profit: $${String.format(Locale.US, "%,.2f", wf.netDistributableProfitUsd)} (${String.format(Locale.US, "%.2f", wf.profitMarginPct)}%)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = brand.emerald,
                                        modifier = Modifier.testTag("calc_net_profit_output"),
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "ft_runway_card") {
                    val runway = remember(report.internalOperatingCashUsd, calcBurnInput, calcDebtInput, calcInflowInput) {
                        BankSkillsAndWritePermissionsEngine.computeTreasuryRunwayAndDscr(
                            liquidCashUsd = report.internalOperatingCashUsd,
                            monthlyOperatingBurnUsd = calcBurnInput.toDoubleOrNull() ?: 0.0,
                            monthlyDebtServiceUsd = calcDebtInput.toDoubleOrNull() ?: 0.0,
                            monthlyNetInflowUsd = calcInflowInput.toDoubleOrNull() ?: 0.0,
                        )
                    }
                    val rails = remember(moveAmountInput) {
                        BankingConnectionsAndRailsEngine.comparePaymentRails(moveAmountInput.toDoubleOrNull() ?: 10000.0, urgent = true)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth().testTag("ft_runway_card"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("TREASURY RUNWAY & DEBT COVERAGE (DSCR)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(calcBurnInput, { calcBurnInput = it }, label = { Text("Mo Burn ($)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(calcDebtInput, { calcDebtInput = it }, label = { Text("Mo Debt ($)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(calcInflowInput, { calcInflowInput = it }, label = { Text("Mo Inflow ($)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                            }
                            Text("${runway.healthStatus} • DSCR=${runway.debtServiceCoverageRatio}x", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = brand.emerald)
                            Text(runway.advisory, style = MaterialTheme.typography.bodySmall)
                            Text("Recommended Instant Rail: ${rails.firstOrNull { it.recommended }?.railName ?: "FedNow"}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            RoyaltyCenterSubTab.BANK_SKILLS -> {
                bankSkillsAndMoneyMovementItems(
                    context = context,
                    selectedSkill = selectedSkill,
                    onSelectSkill = { selectedSkill = it },
                    grants = grants,
                    selectedGrantId = selectedGrantId,
                    onSelectGrantId = { selectedGrantId = it },
                    treasuryAccounts = finOsState.treasuryAccounts,
                    royaltyStatements = finOsState.royaltyStatements,
                    sourceAccountId = sourceAccountId,
                    onSelectSourceAccount = { sourceAccountId = it },
                    destAccountOrLabel = destAccountOrLabel,
                    onDestAccountChange = { destAccountOrLabel = it },
                    destRoutingAba = destRoutingAba,
                    onDestRoutingChange = { destRoutingAba = it },
                    counterpartyName = counterpartyName,
                    onCounterpartyChange = { counterpartyName = it },
                    amountInput = moveAmountInput,
                    onAmountChange = { moveAmountInput = it },
                    memoInput = moveMemoInput,
                    onMemoChange = { moveMemoInput = it },
                    lastMoveResult = lastMoveResult,
                    moneyMoves = moneyMoves,
                    onMoveResult = { res ->
                        lastMoveResult = res
                        grants = res.updatedGrants
                        moneyMoves = res.updatedMoves
                    },
                    onExecuteTreasuryTransfer = onExecuteTreasuryTransfer,
                    onExecutePayment = onExecutePayment,
                    onPayGarciaRoyalty = onPayGarciaRoyalty,
                    onCopyText = onCopyText,
                    onBannerMessage = { bannerText = it },
                )
            }

            RoyaltyCenterSubTab.WRITE_PERMS -> {
                bankWritePermissionItems(
                    context = context,
                    grantorInput = grantorInput,
                    onGrantorChange = { grantorInput = it },
                    operatorInput = operatorInput,
                    onOperatorChange = { operatorInput = it },
                    maxSingleInput = maxSingleInput,
                    onMaxSingleChange = { maxSingleInput = it },
                    dailyLimitInput = dailyLimitInput,
                    onDailyLimitChange = { dailyLimitInput = it },
                    memoInput = grantMemoInput,
                    onMemoChange = { grantMemoInput = it },
                    selectedScopes = selectedScopes,
                    onToggleScope = { sc ->
                        selectedScopes = if (sc in selectedScopes) selectedScopes - sc else selectedScopes + sc
                    },
                    esignConfirmed = esignConfirmed,
                    onEsignChange = { esignConfirmed = it },
                    grants = grants,
                    onGrantsUpdated = { updated ->
                        grants = updated
                        if (selectedGrantId == null || updated.none { it.grantId == selectedGrantId && it.status == "ACTIVE" }) {
                            selectedGrantId = updated.firstOrNull { it.status == "ACTIVE" }?.grantId
                        }
                    },
                    onBannerMessage = { bannerText = it },
                )
            }
        }
        }
    }
}
