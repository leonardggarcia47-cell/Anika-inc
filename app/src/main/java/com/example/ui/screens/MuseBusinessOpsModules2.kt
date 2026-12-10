package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BusinessDepartment
import com.example.nexus.MuseBusinessOpsUiState
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

fun LazyListScope.bizFinanceBankTaxSection(
    state: MuseBusinessOpsUiState,
    onPostJournalEntry: (String, String, String, Double, String, String) -> Unit,
    onUpdatePaymentEntry: (String, Boolean, Boolean) -> Unit,
    onRecordQuarterlyTaxEstimate: (Double) -> Unit,
) {
    item(key = "finance_trial_balance_card") {
        val fin = state.financials
        val brand = LocalAnikaBrandColors.current
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_trial_balance_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("DOUBLE-ENTRY ACCOUNTING, BANKING & TAX (SEC 34–36)", style = MaterialTheme.typography.labelMedium, color = brand.cyan, fontWeight = FontWeight.Bold)
                Text(
                    text = "Trial Balance: Debits $${String.format(Locale.US, "%,.2f", fin.trialBalanceDebitsCents / 100.0)} == " +
                        "Credits $${String.format(Locale.US, "%,.2f", fin.trialBalanceCreditsCents / 100.0)} (Balanced=${fin.isDoubleEntryBalanced})",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Income Statement (ACTUAL): Revenue $${String.format(Locale.US, "%,.2f", fin.actualRevenueCents / 100.0)} · " +
                        "Expenses $${String.format(Locale.US, "%,.2f", fin.actualExpenseCents / 100.0)} · " +
                        "Net Income $${String.format(Locale.US, "%,.2f", fin.netIncomeActualCents / 100.0)}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "Tax Provision (ESTIMATED): $${String.format(Locale.US, "%,.2f", fin.estimatedTaxLiabilityCents / 100.0)} · Unreconciled Bank Lines: ${fin.unreconciledBankCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { onRecordQuarterlyTaxEstimate(21.0) },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_compute_tax_estimate_btn"),
                ) { Text("Compute Quarterly Tax Estimate (Tagged ESTIMATED)") }
            }
        }
    }

    item(key = "finance_post_journal") {
        var debitAcct by remember { mutableStateOf("1010 · Operating Treasury Cash / Base ETH") }
        var creditAcct by remember { mutableStateOf("4010 · Software & AI Licensing Revenue") }
        var amountText by remember { mutableStateOf("1500.00") }
        var memo by remember { mutableStateOf("Verified customer settlement posting") }
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("POST BALANCED GENERAL LEDGER ENTRY", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = debitAcct, onValueChange = { debitAcct = it }, label = { Text("Debit Account") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = creditAcct, onValueChange = { creditAcct = it }, label = { Text("Credit Account") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Amount (USD)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = memo, onValueChange = { memo = it }, label = { Text("Memo / Source Ref") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        onPostJournalEntry("JOURNAL", debitAcct, creditAcct, amt, "ANIKA INC Operating", memo)
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_post_gl_entry_btn"),
                ) { Text("Post Balanced Journal Entry") }
            }
        }
    }

    items(items = state.accountingEntries, key = { it.entryId }) { entry ->
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_gl_entry_${entry.entryId}"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${entry.entryId} [${entry.entryCategory} · ${entry.authorityClass}] — $${String.format(Locale.US, "%,.2f", entry.amountCents / 100.0)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("DR: ${entry.debitAccount} | CR: ${entry.creditAccount}", style = MaterialTheme.typography.bodySmall)
                Text("Status: ${entry.status} | BankTier: ${entry.bankPermissionTier} | Reconciled=${entry.isBankReconciled} | Doc=${entry.sourceDocRef}", style = MaterialTheme.typography.labelSmall)
                if (!entry.isBankReconciled) {
                    OutlinedButton(
                        onClick = { onUpdatePaymentEntry(entry.entryId, true, false) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_reconcile_${entry.entryId}"),
                    ) { Text("Mark Reconciled with Statement") }
                }
            }
        }
    }
}

fun LazyListScope.bizSalesProcurementHrSection(
    state: MuseBusinessOpsUiState,
    onCreateCommercialSale: (String, String, Double) -> Unit,
    onRunThreeWayMatch: (String, Double, Double, Double) -> Unit,
    onOnboardWorkforce: (String, String, Boolean) -> Unit,
) {
    item(key = "sales_order_creator") {
        var custName by remember { mutableStateOf("Cascade Sound & Film LLC") }
        var prodTitle by remember { mutableStateOf("Meta Muse Enterprise Sync License") }
        var amountStr by remember { mutableStateOf("3200.00") }
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_sales_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SALES, CRM & COMMERCIAL INVOICING (SEC 37)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = custName, onValueChange = { custName = it }, label = { Text("Customer Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = prodTitle, onValueChange = { prodTitle = it }, label = { Text("Product / License") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("Subtotal USD (+10.1% Sales Tax)") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onCreateCommercialSale(custName, prodTitle, amountStr.toDoubleOrNull() ?: 0.0)
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_create_sale_btn"),
                ) { Text("Create Order, Invoice & Sync AR") }
            }
        }
    }

    item(key = "procurement_three_way_match") {
        var vendorName by remember { mutableStateOf("Studio Gear Supply Co") }
        var poAmount by remember { mutableStateOf("1200.00") }
        var receiptAmount by remember { mutableStateOf("1200.00") }
        var invoiceAmount by remember { mutableStateOf("1200.00") }
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_procurement_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PROCUREMENT 3-WAY MATCH (PO == RECEIPT == INVOICE) (SEC 38)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = vendorName, onValueChange = { vendorName = it }, label = { Text("Vendor") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = poAmount, onValueChange = { poAmount = it }, label = { Text("PO $") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = receiptAmount, onValueChange = { receiptAmount = it }, label = { Text("Rec $") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = invoiceAmount, onValueChange = { invoiceAmount = it }, label = { Text("Inv $") }, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onRunThreeWayMatch(
                            vendorName,
                            poAmount.toDoubleOrNull() ?: 0.0,
                            receiptAmount.toDoubleOrNull() ?: 0.0,
                            invoiceAmount.toDoubleOrNull() ?: 0.0,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_run_3way_match_btn"),
                ) { Text("Validate 3-Way Match & Post AP") }
            }
        }
    }

    item(key = "hr_workforce_onboarding") {
        var fullName by remember { mutableStateOf("Jordan Rivera") }
        var roleTitle by remember { mutableStateOf("Senior Mastering & Audio Engineer") }
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_hr_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("HR & CONFIDENTIAL WORKFORCE ONBOARDING (SEC 39)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Legal Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = roleTitle, onValueChange = { roleTitle = it }, label = { Text("Role / Position") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onOnboardWorkforce(fullName, roleTitle, false) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_onboard_employee_btn"),
                    ) { Text("Onboard Employee") }
                    OutlinedButton(
                        onClick = { onOnboardWorkforce(fullName, roleTitle, true) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_onboard_contractor_btn"),
                    ) { Text("Onboard Contractor") }
                }
            }
        }
    }
}

fun LazyListScope.bizDevCommsSecIntellgusSection(
    state: MuseBusinessOpsUiState,
    onExecuteTool: (String, String) -> Unit,
    onCreateIntellgusOrder: (String, String, String, Double) -> Unit,
    onAuthorizeIntellgusOrder: (String) -> Unit,
) {
    item(key = "reused_dev_comms_sec_summary") {
        val reusedCount = state.tools.count {
            it.sectionNumber in listOf(40, 41, 43) && it.reuseTargetEngine.isNotBlank()
        }
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_dev_sec_summary_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PROJECT DEV, DOCS & SECURITY CONTINUITY (SEC 40, 41, 43)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("Unified $reusedCount reused ANIKA engines (AiDeveloperEngineeringEngine, UniversalSecurityEngine, AnikaGoogleBridgeClient, UniversalConnectEngine).", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onExecuteTool("sec_vuln_scanner", "Audit v4.0") },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_run_sec_audit_btn"),
                    ) { Text("Run Security Audit") }
                    OutlinedButton(
                        onClick = { onExecuteTool("dev_repo_inspector", "Inspect ANIKA Workspace") },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_run_repo_inspect_btn"),
                    ) { Text("Inspect Repo") }
                }
            }
        }
    }

    item(key = "intellgus_order_creator") {
        var serviceTitle by remember { mutableStateOf("Intellgus Virtual CFO & Tax Review") }
        var category by remember { mutableStateOf("Bookkeeping & Tax") }
        var priceStr by remember { mutableStateOf("1250.00") }
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_intellgus_creator_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("INTELLGUS EXTERNAL SERVICE INTEGRATION (SEC 44)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("Strictly recorded as EXTERNAL_PROVIDER — never internally performed by Meta Muse.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = serviceTitle, onValueChange = { serviceTitle = it }, label = { Text("Service Title") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = priceStr, onValueChange = { priceStr = it }, label = { Text("Quoted Fee (USD)") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onCreateIntellgusOrder(category, serviceTitle, "External Intellgus engagement staged via Sec 44", priceStr.toDoubleOrNull() ?: 0.0)
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_stage_intellgus_order_btn"),
                ) { Text("Stage External Intellgus Request") }
            }
        }
    }

    items(items = state.externalServiceOrders, key = { it.orderId }) { order ->
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_external_order_${order.orderId}"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${order.providerName} · ${order.serviceTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${order.serviceCategory} | ExternalProvider=${order.isExternalService} | Quote $${order.quotedPriceUsd}", style = MaterialTheme.typography.bodySmall)
                Text("Availability: ${order.providerAvailabilityStatus} | Authorized=${order.ownerAuthorized}", style = MaterialTheme.typography.labelSmall)
                Text(order.onboardingRequirements, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!order.ownerAuthorized) {
                    OutlinedButton(
                        onClick = { onAuthorizeIntellgusOrder(order.orderId) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_auth_intellgus_${order.orderId}"),
                    ) { Text("Authorize External Scope (Creds Check)") }
                }
            }
        }
    }
}

fun LazyListScope.bizWorkflowsAndSharedDataSection(
    state: MuseBusinessOpsUiState,
    onStartWorkflow: (String, String) -> Unit,
    onAdvanceWorkflow: (String, Boolean, Boolean) -> Unit,
    onRecoverWorkflow: (String) -> Unit,
) {
    item(key = "workflow_orchestrator_launcher") {
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_workflow_launcher_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("UNIVERSAL BUSINESS WORKFLOW ORCHESTRATOR (SEC 45)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onStartWorkflow("NEW_BUSINESS_FORMATION", "") },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_start_formation_wf_btn"),
                    ) { Text("14-Step Formation") }
                    OutlinedButton(
                        onClick = { onStartWorkflow("CUSTOMER_SALE", "") },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_start_sale_wf_btn"),
                    ) { Text("13-Step Sale") }
                }
            }
        }
    }

    items(items = state.workflows, key = { it.workflowId }) { wf ->
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_workflow_card_${wf.workflowId}"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${wf.title} [${wf.status}]", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Step ${wf.currentStepIndex}/${wf.totalSteps}: ${wf.currentStepLabel}", style = MaterialTheme.typography.bodySmall)
                Text("Agents: ${wf.assignedAgentsCsv} | Linked: ${wf.linkedRecordIdsCsv}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                if (wf.lastError.isNotBlank()) {
                    Text("Error: ${wf.lastError}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (wf.status == "RECOVERABLE_ERROR") {
                        Button(
                            onClick = { onRecoverWorkflow(wf.workflowId) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_recover_wf_${wf.workflowId}"),
                        ) { Text("Recover & Retry") }
                    } else if (wf.status != "COMPLETED") {
                        Button(
                            onClick = { onAdvanceWorkflow(wf.workflowId, true, false) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_advance_wf_${wf.workflowId}"),
                        ) { Text("Approve & Next Step") }
                    }
                }
            }
        }
    }

    item(key = "shared_master_records_header") {
        Text(
            text = "UNIVERSAL BUSINESS DATA MODEL (${state.masterRecords.size} LINKED RECORDS · SEC 46)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }

    items(items = state.masterRecords.take(25), key = { it.recordId }) { rec ->
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_master_record_${rec.recordId}"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${rec.recordId} [${rec.recordType}] · ${rec.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(rec.subtitle, style = MaterialTheme.typography.bodySmall)
                Text("Dept: ${rec.department} | Status: ${rec.status} | Linked: ${rec.linkedRecordIdsCsv} | v${rec.version}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    item(key = "audit_events_header") {
        Text(
            text = "ENTERPRISE AUDIT TRAIL (${state.auditEvents.size} EVENTS · SEC 48)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }

    items(items = state.auditEvents.take(15), key = { it.auditId }) { ev ->
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text("${ev.actionType} [${ev.status}] · ${ev.targetId}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(ev.detail, style = MaterialTheme.typography.bodySmall)
                Text("${ev.timestampUtc} · ${ev.department}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
