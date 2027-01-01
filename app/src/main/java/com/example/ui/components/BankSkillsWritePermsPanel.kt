package com.example.ui.components

import android.content.Context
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FinOsRailKind
import com.example.data.model.FinOsRoyaltyStatementEntity
import com.example.data.model.FinOsTreasuryAccountEntity
import com.example.finos.BankMoneySkill
import com.example.finos.BankSkillsAndWritePermissionsEngine
import com.example.finos.BankWritePermissionGrant
import com.example.finos.BankWritePermissionInput
import com.example.finos.BankWriteScope
import com.example.finos.GuardedMoneyMoveResult
import com.example.finos.MoneyMoveExecutionRecord
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

fun LazyListScope.bankWritePermissionItems(
    context: Context,
    grantorInput: String,
    onGrantorChange: (String) -> Unit,
    operatorInput: String,
    onOperatorChange: (String) -> Unit,
    maxSingleInput: String,
    onMaxSingleChange: (String) -> Unit,
    dailyLimitInput: String,
    onDailyLimitChange: (String) -> Unit,
    memoInput: String,
    onMemoChange: (String) -> Unit,
    selectedScopes: Set<BankWriteScope>,
    onToggleScope: (BankWriteScope) -> Unit,
    esignConfirmed: Boolean,
    onEsignChange: (Boolean) -> Unit,
    grants: List<BankWritePermissionGrant>,
    onGrantsUpdated: (List<BankWritePermissionGrant>) -> Unit,
    onBannerMessage: (String) -> Unit,
) {
    item(key = "bwp_header_card") {
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = "Bank Write Permissions", tint = brand.cyan)
                    Text(
                        "BANK MONEY-MOVEMENT WRITE PERMISSIONS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    "Grant explicit, SHA-256 chained authority before operators or automated bank skills can move money across FinOS GL, FedNow ISO 20022, NACHA ACH, or Base USDC rails.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = grantorInput,
                    onValueChange = onGrantorChange,
                    label = { Text("Authorizing Officer / Grantor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bwp_grantor_input"),
                )
                OutlinedTextField(
                    value = operatorInput,
                    onValueChange = onOperatorChange,
                    label = { Text("Authorized Operator / Bank Agent") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bwp_operator_input"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = maxSingleInput,
                        onValueChange = onMaxSingleChange,
                        label = { Text("Max Single Tx ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("bwp_single_cap_input"),
                    )
                    OutlinedTextField(
                        value = dailyLimitInput,
                        onValueChange = onDailyLimitChange,
                        label = { Text("Daily Limit ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("bwp_daily_cap_input"),
                    )
                }
                OutlinedTextField(
                    value = memoInput,
                    onValueChange = onMemoChange,
                    label = { Text("Mandate Scope Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("bwp_memo_input"),
                )
                Text("Select Granted Bank Scopes:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BankWriteScope.entries.forEach { scope ->
                        FilterChip(
                            selected = scope in selectedScopes,
                            onClick = { onToggleScope(scope) },
                            label = { Text(scope.shortLabel) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("bwp_scope_${scope.name}"),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = esignConfirmed,
                        onCheckedChange = onEsignChange,
                        modifier = Modifier.testTag("bwp_esign_checkbox"),
                    )
                    Text(
                        "ESIGN (15 U.S.C. § 7001) & UCC Art. 4A Write Authorization Confirmed",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }

    item(key = "bwp_grant_button_row") {
        Button(
            onClick = {
                val res = BankSkillsAndWritePermissionsEngine.createWritePermission(
                    context = context,
                    input = BankWritePermissionInput(
                        grantorName = grantorInput,
                        granteeOrAgentName = operatorInput,
                        allowedScopes = selectedScopes,
                        maxSingleTransferUsd = maxSingleInput.toDoubleOrNull() ?: 0.0,
                        dailyLimitUsd = dailyLimitInput.toDoubleOrNull() ?: 0.0,
                        esignIntentConfirmed = esignConfirmed,
                        dualControlRequired = true,
                        memoNote = memoInput,
                    ),
                )
                res.fold(
                    onSuccess = { created ->
                        onGrantsUpdated(BankSkillsAndWritePermissionsEngine.loadWritePermissions(context))
                        onBannerMessage("Issued write grant ${created.grantId} (SHA-256 ${created.recordSha256.take(12)}…).")
                    },
                    onFailure = { err ->
                        onBannerMessage(err.message ?: "Unable to issue write permission.")
                    },
                )
            },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_bwp_grant_permission"),
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Grant Bank Write Permission")
        }
    }

    if (grants.isEmpty()) {
        item(key = "bwp_empty_notice") {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "No active write permissions yet. Issue a grant above to authorize money movement skills.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        items(grants, key = { "bwp_grant_${it.grantId}" }) { g ->
            val brand = LocalAnikaBrandColors.current
            val isActive = g.status == "ACTIVE"
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isActive) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, if (isActive) brand.emerald.copy(alpha = 0.6f) else brand.amber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("bwp_grant_card_${g.grantId}"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${g.grantId} • ${g.status}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) brand.emerald else brand.amber,
                        )
                        Text(
                            "Remaining: $${String.format(Locale.US, "%,.2f", g.remainingDailyUsd)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    Text("${g.grantorName} -> ${g.granteeOrAgentName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Cap: $${String.format(Locale.US, "%,.2f", g.maxSingleTransferUsd)}/tx • Daily: $${String.format(Locale.US, "%,.2f", g.dailyLimitUsd)} • Spent: $${String.format(Locale.US, "%,.2f", g.spentTodayUsd)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        "Scopes: ${g.allowedScopes.joinToString(", ") { it.shortLabel }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "SHA-256: ${g.recordSha256.take(24)}…",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    if (isActive) {
                        OutlinedButton(
                            onClick = {
                                val updated = BankSkillsAndWritePermissionsEngine.revokeWritePermission(context, g.grantId)
                                onGrantsUpdated(updated)
                                onBannerMessage("Revoked write grant ${g.grantId}.")
                            },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_bwp_revoke_${g.grantId}"),
                        ) {
                            Text("Revoke Write Permission")
                        }
                    }
                }
            }
        }
    }
}

fun LazyListScope.bankSkillsAndMoneyMovementItems(
    context: Context,
    selectedSkill: BankMoneySkill,
    onSelectSkill: (BankMoneySkill) -> Unit,
    grants: List<BankWritePermissionGrant>,
    selectedGrantId: String?,
    onSelectGrantId: (String?) -> Unit,
    treasuryAccounts: List<FinOsTreasuryAccountEntity>,
    royaltyStatements: List<FinOsRoyaltyStatementEntity>,
    sourceAccountId: String,
    onSelectSourceAccount: (String) -> Unit,
    destAccountOrLabel: String,
    onDestAccountChange: (String) -> Unit,
    destRoutingAba: String,
    onDestRoutingChange: (String) -> Unit,
    counterpartyName: String,
    onCounterpartyChange: (String) -> Unit,
    amountInput: String,
    onAmountChange: (String) -> Unit,
    memoInput: String,
    onMemoChange: (String) -> Unit,
    lastMoveResult: GuardedMoneyMoveResult?,
    moneyMoves: List<MoneyMoveExecutionRecord>,
    onMoveResult: (GuardedMoneyMoveResult) -> Unit,
    onExecuteTreasuryTransfer: ((String, String, Double, String) -> Unit)? = null,
    onExecutePayment: ((String, String, String, Double, FinOsRailKind, String, String) -> Unit)? = null,
    onPayGarciaRoyalty: ((String) -> Unit)? = null,
    onCopyText: (String, String) -> Unit,
    onBannerMessage: (String) -> Unit,
) {
    item(key = "bsk_catalog_header") {
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = "Bank Skills", tint = brand.emerald)
                    Text("BANK SKILLS & MONEY-MOVEMENT ENGINE", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Select a banking skill capability and bind an ACTIVE Write Permission Grant to execute FinOS GL transfers, royalty disbursements, or authorized FedNow/NACHA packets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BankMoneySkill.entries.forEach { sk ->
                        FilterChip(
                            selected = selectedSkill == sk,
                            onClick = { onSelectSkill(sk) },
                            label = { Text(sk.title) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("skill_chip_${sk.skillId}"),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(selectedSkill.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = brand.emerald)
                        Text(selectedSkill.subtitle, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Required Scope: ${selectedSkill.requiredScope.shortLabel} • Rail: ${selectedSkill.railName} • ${selectedSkill.finalityLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
    }

    item(key = "bsk_move_form") {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Write Permission Grant:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = selectedGrantId == null,
                        onClick = { onSelectGrantId(null) },
                        label = { Text("No Grant (Enforce Block)") },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("move_grant_chip_NONE"),
                    )
                    grants.forEach { g ->
                        FilterChip(
                            selected = selectedGrantId == g.grantId,
                            onClick = { onSelectGrantId(g.grantId) },
                            label = { Text("${g.grantId} (${g.status})") },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("move_grant_chip_${g.grantId}"),
                        )
                    }
                }

                if (treasuryAccounts.isNotEmpty()) {
                    Text("Source FinOS Treasury Account:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        treasuryAccounts.forEach { acct ->
                            FilterChip(
                                selected = sourceAccountId == acct.accountId,
                                onClick = { onSelectSourceAccount(acct.accountId) },
                                label = { Text("${acct.maskedAccountRef} ($${String.format(Locale.US, "%,.0f", acct.balanceCents / 100.0)})") },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = destAccountOrLabel,
                    onValueChange = onDestAccountChange,
                    label = { Text("Destination Account ID or External Acct #") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("move_dest_input"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = counterpartyName,
                        onValueChange = onCounterpartyChange,
                        label = { Text("Counterparty / Payee") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("move_counterparty_input"),
                    )
                    OutlinedTextField(
                        value = destRoutingAba,
                        onValueChange = onDestRoutingChange,
                        label = { Text("ABA / BIC") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("move_routing_input"),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = onAmountChange,
                        label = { Text("Transfer Amount ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("move_amount_input"),
                    )
                    OutlinedTextField(
                        value = memoInput,
                        onValueChange = onMemoChange,
                        label = { Text("Remittance Memo") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("move_memo_input"),
                    )
                }
            }
        }
    }

    item(key = "bsk_execute_btn_row") {
        Button(
            onClick = {
                val srcAcct = treasuryAccounts.firstOrNull { it.accountId == sourceAccountId }
                val amt = amountInput.toDoubleOrNull() ?: 0.0
                val res = BankSkillsAndWritePermissionsEngine.executeGuardedMoneyMove(
                    context = context,
                    grantId = selectedGrantId,
                    skill = selectedSkill,
                    sourceLabel = srcAcct?.accountId ?: sourceAccountId.ifBlank { "ACCT-ANIKA-OP-INT" },
                    destinationLabel = destAccountOrLabel.ifBlank { "ACCT-GARCIA-ROY-INT" },
                    destinationRoutingOrBic = destRoutingAba,
                    destinationAccount = destAccountOrLabel.ifBlank { "000987654321" },
                    counterpartyName = counterpartyName,
                    amountUsd = amt,
                    memo = memoInput,
                )
                onMoveResult(res)
                if (res.authorized) {
                    val internalDest = treasuryAccounts.firstOrNull {
                        it.accountId == destAccountOrLabel || it.maskedAccountRef == destAccountOrLabel
                    } ?: treasuryAccounts.firstOrNull { it.accountId != (srcAcct?.accountId ?: "") }
                    when (selectedSkill) {
                        BankMoneySkill.INTERNAL_TREASURY_SWEEP,
                        BankMoneySkill.RESERVE_ESCROW_ALLOCATION -> {
                            if (srcAcct != null && internalDest != null) {
                                onExecuteTreasuryTransfer?.invoke(srcAcct.accountId, internalDest.accountId, amt, memoInput)
                            }
                        }
                        BankMoneySkill.ROYALTY_WATERFALL_PAYOUT -> {
                            val unpaid = royaltyStatements.firstOrNull { !it.payoutStatus.equals("PAID", ignoreCase = true) }
                            if (unpaid != null && onPayGarciaRoyalty != null) {
                                onPayGarciaRoyalty(unpaid.statementId)
                            } else if (srcAcct != null && internalDest != null) {
                                onExecutePayment?.invoke(
                                    srcAcct.entityId,
                                    counterpartyName.ifBlank { "Royalty Beneficiary" },
                                    "ROYALTY_DISBURSEMENT",
                                    amt,
                                    FinOsRailKind.INTERNAL_LEDGER,
                                    srcAcct.accountId,
                                    internalDest.accountId,
                                )
                            }
                        }
                        else -> Unit
                    }
                }
                onBannerMessage(res.record.outcome.label + ": " + res.record.reason)
            },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_execute_guarded_move"),
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Execute Permission-Gated Money Move")
        }
    }

    lastMoveResult?.let { res ->
        item(key = "bsk_outcome_card") {
            val brand = LocalAnikaBrandColors.current
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (res.authorized) brand.emeraldContainer.copy(alpha = 0.25f) else brand.amberContainer.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, if (res.authorized) brand.emerald else brand.amber),
                modifier = Modifier.fillMaxWidth().testTag("move_outcome_card"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (res.authorized) Icons.Filled.CheckCircle else Icons.Filled.Block,
                            contentDescription = res.record.outcome.label,
                            tint = if (res.authorized) brand.emerald else brand.amber,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            res.record.outcome.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (res.authorized) brand.emerald else brand.amber,
                        )
                    }
                    Text(res.record.reason, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Move ${res.record.moveId} • $${String.format(Locale.US, "%,.2f", res.record.amountUsd)} • Net $${String.format(Locale.US, "%,.2f", res.record.netDeliveredUsd)} • SHA-256 ${res.record.recordSha256.take(18)}…",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    res.stagedPacket?.let { pkt ->
                        OutlinedButton(
                            onClick = { onCopyText(pkt.formatLabel, pkt.body) },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_copy_staged_packet"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Staged ${pkt.formatLabel}")
                        }
                    }
                }
            }
        }
    }

    if (moneyMoves.isNotEmpty()) {
        item(key = "bsk_moves_title") {
            Text(
                "Permission-Gated Money Movement Ledger (${moneyMoves.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        items(moneyMoves.take(12), key = { "move_row_${it.moveId}" }) { m ->
            val brand = LocalAnikaBrandColors.current
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, if (m.outcome.isAuthorized) brand.emerald.copy(alpha = 0.4f) else brand.amber.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("move_history_${m.moveId}"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "${m.moveId} • ${m.skill.title} • ${m.outcome.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (m.outcome.isAuthorized) brand.emerald else brand.amber,
                    )
                    Text(
                        "$${String.format(Locale.US, "%,.2f", m.amountUsd)} -> ${m.counterpartyName} (${m.railLabel})",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(m.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
