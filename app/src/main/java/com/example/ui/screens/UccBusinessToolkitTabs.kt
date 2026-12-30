package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ucc.Article2SalesInput
import com.example.ucc.Article9ChecklistInput
import com.example.ucc.BusinessDocsInput
import com.example.ucc.TradeCreditInput
import com.example.ucc.UccBusinessToolkitEngine
import com.example.ucc.UccDeliveryTerm
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

@Composable
internal fun Article2SalesTabContent(
    input: Article2SalesInput,
    onInputChange: (Article2SalesInput) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onStageContract: ((title: String, counterparty: String, valueUsd: Double, obligations: String) -> Unit)?,
) {
    val brand = LocalAnikaBrandColors.current
    val eval = remember(input) { UccBusinessToolkitEngine.evaluateArticle2Sales(input) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Article 2 · Sales of Goods & Battle-of-the-Forms",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        OutlinedTextField(
            value = input.sellerName,
            onValueChange = { onInputChange(input.copy(sellerName = it)) },
            label = { Text("Seller Legal Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("art2_seller_input"),
        )
        OutlinedTextField(
            value = input.buyerName,
            onValueChange = { onInputChange(input.copy(buyerName = it)) },
            label = { Text("Buyer Legal Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("art2_buyer_input"),
        )
        OutlinedTextField(
            value = input.goodsDescription,
            onValueChange = { onInputChange(input.copy(goodsDescription = it)) },
            label = { Text("Goods Description & Quantity") },
            modifier = Modifier.fillMaxWidth().testTag("art2_goods_input"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.orderTotalUsd,
                onValueChange = { onInputChange(input.copy(orderTotalUsd = it)) },
                label = { Text("Order Total (USD)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("art2_total_input"),
            )
            OutlinedTextField(
                value = input.governingState,
                onValueChange = { onInputChange(input.copy(governingState = it.take(2).uppercase(Locale.US))) },
                label = { Text("State") },
                singleLine = true,
                modifier = Modifier.weight(0.5f).testTag("art2_state_input"),
            )
        }

        Text(
            text = "Delivery & Risk of Loss (UCC §§ 2-319 / 2-320 / 2-509)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            UccDeliveryTerm.entries.forEach { term ->
                FilterChip(
                    selected = input.deliveryTerm == term,
                    onClick = { onInputChange(input.copy(deliveryTerm = term)) },
                    label = { Text(term.code) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("art2_delivery_${term.name.lowercase(Locale.US)}"),
                )
            }
        }

        ToolkitToggleRow(
            label = "Signed / authenticated writing confirmed (§ 2-201)",
            checked = input.signedWritingConfirmed,
            testTag = "art2_signed_writing_switch",
            onCheckedChange = { onInputChange(input.copy(signedWritingConfirmed = it)) },
        )
        ToolkitToggleRow(
            label = "Both parties are merchants (§ 2-207(2))",
            checked = input.bothMerchants,
            testTag = "art2_merchants_switch",
            onCheckedChange = { onInputChange(input.copy(bothMerchants = it)) },
        )
        ToolkitToggleRow(
            label = "Acceptance adds different/extra terms",
            checked = input.acceptanceHasAdditionalTerms,
            testTag = "art2_extra_terms_switch",
            onCheckedChange = { onInputChange(input.copy(acceptanceHasAdditionalTerms = it)) },
        )
        if (input.acceptanceHasAdditionalTerms) {
            ToolkitToggleRow(
                label = "Extra terms materially alter risk",
                checked = input.materiallyAltersRisk,
                testTag = "art2_material_alter_switch",
                onCheckedChange = { onInputChange(input.copy(materiallyAltersRisk = it)) },
            )
            ToolkitToggleRow(
                label = "Acceptance expressly conditional on assent",
                checked = input.acceptanceExpresslyConditional,
                testTag = "art2_conditional_switch",
                onCheckedChange = { onInputChange(input.copy(acceptanceExpresslyConditional = it)) },
            )
        }
        ToolkitToggleRow(
            label = "Include conspicuous warranty disclaimer (§ 2-316)",
            checked = input.includeWarrantyDisclaimer,
            testTag = "art2_disclaimer_switch",
            onCheckedChange = { onInputChange(input.copy(includeWarrantyDisclaimer = it)) },
        )
        ToolkitToggleRow(
            label = "Include \"AS IS / WITH ALL FAULTS\" clause",
            checked = input.includeAsIsClause,
            testTag = "art2_as_is_switch",
            onCheckedChange = { onInputChange(input.copy(includeAsIsClause = it)) },
        )

        eval.checklist.forEach { ToolkitChecklistRow(it) }

        ToolkitDraftBox(
            title = "GENERATED PO / SALES CONFIRMATION DRAFT",
            draftText = eval.draftText,
            digestSha256 = eval.digestSha256,
            accentColor = brand.emerald,
            copyTag = "art2_copy_btn",
            shareTag = "art2_share_btn",
            onCopy = onCopy,
            onShare = onShare,
            stageActionLabel = "Stage Draft in Contract Lifecycle Suite",
            stageActionTag = "art2_stage_contract_btn",
            onStageAction = onStageContract?.let { stage ->
                {
                    stage(
                        "Art. 2 PO: ${input.goodsDescription.take(40)}",
                        input.buyerName.ifBlank { "Counterparty" },
                        eval.orderTotalUsd,
                        "${input.deliveryTerm.label},${input.paymentTermsLabel}",
                    )
                }
            },
        )
    }
}

@Composable
internal fun Article9PerfectionTabContent(
    input: Article9ChecklistInput,
    onInputChange: (Article9ChecklistInput) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val eval = remember(input) { UccBusinessToolkitEngine.evaluateArticle9Checklist(input) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Article 9 · Perfection, Name & Continuation Linter",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        OutlinedTextField(
            value = input.debtorLegalName,
            onValueChange = { onInputChange(input.copy(debtorLegalName = it)) },
            label = { Text("Exact Debtor Legal Name (§ 9-503)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("art9_debtor_input"),
        )
        OutlinedTextField(
            value = input.securedPartyName,
            onValueChange = { onInputChange(input.copy(securedPartyName = it)) },
            label = { Text("Secured Party Legal Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("art9_secured_party_input"),
        )
        OutlinedTextField(
            value = input.collateralDescription,
            onValueChange = { onInputChange(input.copy(collateralDescription = it)) },
            label = { Text("Collateral Description (§ 9-108 / § 9-504)") },
            modifier = Modifier.fillMaxWidth().testTag("art9_collateral_input"),
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.filingDateIso,
                onValueChange = { onInputChange(input.copy(filingDateIso = it)) },
                label = { Text("Filing Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("art9_filing_date_input"),
            )
            OutlinedTextField(
                value = input.possessionDateIso,
                onValueChange = { onInputChange(input.copy(possessionDateIso = it)) },
                label = { Text("Possession Date") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("art9_possession_date_input"),
            )
        }

        ToolkitToggleRow(
            label = "Value given by secured party (§ 9-203(b)(1))",
            checked = input.valueGiven,
            testTag = "art9_value_switch",
            onCheckedChange = { onInputChange(input.copy(valueGiven = it)) },
        )
        ToolkitToggleRow(
            label = "Debtor has rights in collateral (§ 9-203(b)(2))",
            checked = input.debtorHasRights,
            testTag = "art9_rights_switch",
            onCheckedChange = { onInputChange(input.copy(debtorHasRights = it)) },
        )
        ToolkitToggleRow(
            label = "Authenticated security agreement (§ 9-203(b)(3))",
            checked = input.authenticatedAgreement,
            testTag = "art9_auth_sa_switch",
            onCheckedChange = { onInputChange(input.copy(authenticatedAgreement = it)) },
        )
        ToolkitToggleRow(
            label = "Purchase-Money (PMSI) 20-day clock (§ 9-324)",
            checked = input.isPmsiNonInventory,
            testTag = "art9_pmsi_switch",
            onCheckedChange = { onInputChange(input.copy(isPmsiNonInventory = it)) },
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolkitMetricTile(
                label = "Continuation Opens",
                value = eval.continuationOpensIso,
                accent = brand.cyan,
                modifier = Modifier.weight(1f),
            )
            ToolkitMetricTile(
                label = "5-Year Lapse",
                value = eval.lapseDateIso,
                accent = brand.violet,
                modifier = Modifier.weight(1f),
            )
        }

        eval.checklist.forEach { ToolkitChecklistRow(it) }

        ToolkitDraftBox(
            title = "ARTICLE 9 PERFECTION READINESS PACKET",
            draftText = eval.draftText,
            digestSha256 = eval.digestSha256,
            accentColor = brand.cyan,
            copyTag = "art9_copy_btn",
            shareTag = "art9_share_btn",
            onCopy = onCopy,
            onShare = onShare,
        )
    }
}

@Composable
internal fun TradeCreditTabContent(
    input: TradeCreditInput,
    onInputChange: (TradeCreditInput) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val eval = remember(input) { UccBusinessToolkitEngine.evaluateTradeCredit(input) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Trade Credit & Commercial Invoice Terms",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.invoiceAmountUsd,
                onValueChange = { onInputChange(input.copy(invoiceAmountUsd = it)) },
                label = { Text("Invoice USD") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("credit_amount_input"),
            )
            OutlinedTextField(
                value = input.invoiceDateIso,
                onValueChange = { onInputChange(input.copy(invoiceDateIso = it)) },
                label = { Text("Invoice Date") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("credit_date_input"),
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.discountPct,
                onValueChange = { onInputChange(input.copy(discountPct = it)) },
                label = { Text("Disc %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("credit_disc_pct_input"),
            )
            OutlinedTextField(
                value = input.discountDays,
                onValueChange = { onInputChange(input.copy(discountDays = it)) },
                label = { Text("Disc Days") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("credit_disc_days_input"),
            )
            OutlinedTextField(
                value = input.netDays,
                onValueChange = { onInputChange(input.copy(netDays = it)) },
                label = { Text("Net Days") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("credit_net_days_input"),
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.lateFeeAprPct,
                onValueChange = { onInputChange(input.copy(lateFeeAprPct = it)) },
                label = { Text("Late Fee APR %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("credit_late_apr_input"),
            )
            OutlinedTextField(
                value = input.daysPastDue,
                onValueChange = { onInputChange(input.copy(daysPastDue = it)) },
                label = { Text("Days Past Due") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("credit_past_due_input"),
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolkitMetricTile(
                label = "Early-Pay APR",
                value = String.format(Locale.US, "%.2f%%", eval.effectiveDiscountAprPct),
                accent = brand.emerald,
                modifier = Modifier.weight(1f),
            )
            ToolkitMetricTile(
                label = "Discounted Payoff",
                value = String.format(Locale.US, "$%,.2f", eval.discountedPayoffUsd),
                accent = brand.cyan,
                modifier = Modifier.weight(1f),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolkitMetricTile(
                label = "Late Fee Accrued",
                value = String.format(Locale.US, "$%,.2f", eval.lateFeeAccruedUsd),
                accent = brand.amber,
                modifier = Modifier.weight(1f),
            )
            ToolkitMetricTile(
                label = "Total Due (${eval.netDueDateIso})",
                value = String.format(Locale.US, "$%,.2f", eval.totalBalanceDueUsd),
                accent = brand.violet,
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            text = eval.recommendation,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ToolkitDraftBox(
            title = "INVOICE PAYMENT TERMS CLAUSE (${eval.termsNotation})",
            draftText = eval.clauseDraft,
            accentColor = brand.amber,
            copyTag = "credit_copy_btn",
            shareTag = "credit_share_btn",
            onCopy = onCopy,
            onShare = onShare,
        )
    }
}

@Composable
internal fun BusinessDocsTabContent(
    input: BusinessDocsInput,
    onInputChange: (BusinessDocsInput) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val eval = remember(input) { UccBusinessToolkitEngine.evaluateBusinessDocs(input) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Doing Business · Authority, Vendor & Nexus Checklist",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        OutlinedTextField(
            value = input.entityLegalName,
            onValueChange = { onInputChange(input.copy(entityLegalName = it)) },
            label = { Text("Entity Legal Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("docs_entity_input"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.homeState,
                onValueChange = { onInputChange(input.copy(homeState = it.take(2).uppercase(Locale.US))) },
                label = { Text("Home State") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("docs_home_state_input"),
            )
            OutlinedTextField(
                value = input.targetQualificationState,
                onValueChange = { onInputChange(input.copy(targetQualificationState = it.take(2).uppercase(Locale.US))) },
                label = { Text("Target State") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("docs_target_state_input"),
            )
            OutlinedTextField(
                value = input.maxTransactionLimitUsd,
                onValueChange = { onInputChange(input.copy(maxTransactionLimitUsd = it)) },
                label = { Text("Limit USD") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1.2f).testTag("docs_limit_input"),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.authorizedOfficerName,
                onValueChange = { onInputChange(input.copy(authorizedOfficerName = it)) },
                label = { Text("Authorized Officer") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("docs_officer_input"),
            )
            OutlinedTextField(
                value = input.authorizedOfficerTitle,
                onValueChange = { onInputChange(input.copy(authorizedOfficerTitle = it)) },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("docs_title_input"),
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolkitMetricTile(
                label = "Vendor Readiness",
                value = "${eval.vendorReadyCount}/${eval.vendorTotalCount}",
                accent = brand.emerald,
                modifier = Modifier.weight(1f),
            )
            ToolkitMetricTile(
                label = "Foreign Qual. (${input.targetQualificationState})",
                value = if (eval.foreignQualLikelyRequired) "Review (${eval.foreignQualScore})" else "Low Risk",
                accent = if (eval.foreignQualLikelyRequired) brand.amber else brand.cyan,
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            text = "Foreign Qualification Triggers (${input.targetQualificationState})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
        ToolkitToggleRow(
            label = "Physical office or leased space in ${input.targetQualificationState}",
            checked = input.hasOutOfStateOffice,
            testTag = "docs_office_switch",
            onCheckedChange = { onInputChange(input.copy(hasOutOfStateOffice = it)) },
        )
        ToolkitToggleRow(
            label = "Employees working inside ${input.targetQualificationState}",
            checked = input.hasOutOfStateEmployees,
            testTag = "docs_employees_switch",
            onCheckedChange = { onInputChange(input.copy(hasOutOfStateEmployees = it)) },
        )
        ToolkitToggleRow(
            label = "Recurring commercial revenue in ${input.targetQualificationState}",
            checked = input.hasRecurringInStateRevenue,
            testTag = "docs_revenue_switch",
            onCheckedChange = { onInputChange(input.copy(hasRecurringInStateRevenue = it)) },
        )
        ToolkitToggleRow(
            label = "Inventory stored in ${input.targetQualificationState}",
            checked = input.hasInStateInventory,
            testTag = "docs_inventory_switch",
            onCheckedChange = { onInputChange(input.copy(hasInStateInventory = it)) },
        )

        eval.vendorChecklist.forEach { ToolkitChecklistRow(it) }

        ToolkitDraftBox(
            title = "CORPORATE SIGNATORY RESOLUTION DRAFT",
            draftText = eval.resolutionDraftText,
            digestSha256 = eval.digestSha256,
            accentColor = brand.violet,
            copyTag = "docs_copy_btn",
            shareTag = "docs_share_btn",
            onCopy = onCopy,
            onShare = onShare,
        )
    }
}
