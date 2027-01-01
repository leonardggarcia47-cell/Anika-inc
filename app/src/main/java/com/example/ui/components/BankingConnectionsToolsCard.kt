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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import com.example.data.model.FinOsRailKind
import com.example.finos.AnikaFinOsUiState
import com.example.finos.BankApiProbeResult
import com.example.finos.BankMoneySkill
import com.example.finos.BankSkillsAndWritePermissionsEngine
import com.example.finos.BankWriteScope
import com.example.finos.BankingConnectionsAndRailsEngine
import com.example.finos.GuardedMoneyMoveResult
import com.example.finos.Iso20022MessageType
import com.example.finos.NachaSecCode
import com.example.finos.PaymentPacketOutput
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

private enum class BankToolsSubTab(val label: String, val tag: String) {
    VALIDATORS("Validators", "bank_sub_validators"),
    ISO_20022("ISO 20022", "bank_sub_iso"),
    NACHA("NACHA ACH", "bank_sub_nacha"),
    RAILS("Rails", "bank_sub_rails"),
    OPEN_BANKING("Open Banking", "bank_sub_fdx"),
    SKILLS_MOVE("Bank Skills & Move", "bank_sub_skills"),
    WRITE_PERMS("Write Permissions", "bank_sub_write_perms"),
}

@Composable
fun BankingConnectionsToolsSection(
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    transport: ConnectionHttpTransport = remember { OkHttpConnectionTransport() },
    finOsState: AnikaFinOsUiState = AnikaFinOsUiState(),
    onExecuteTreasuryTransfer: ((String, String, Double, String) -> Unit)? = null,
    onExecutePayment: ((String, String, String, Double, FinOsRailKind, String, String) -> Unit)? = null,
    onPayGarciaRoyalty: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var subTab by remember { mutableStateOf(BankToolsSubTab.VALIDATORS) }

    // Validators
    var abaInput by remember { mutableStateOf("021000021") }
    var ibanInput by remember { mutableStateOf("DE89370400440532013000") }
    var bicInput by remember { mutableStateOf("CHASUS33XXX") }

    // Builders shared fields
    var debtorName by remember { mutableStateOf("Anika Incorporated") }
    var debtorAcct by remember { mutableStateOf("000123456789") }
    var creditorName by remember { mutableStateOf("Vendor Settlement LLC") }
    var creditorAcct by remember { mutableStateOf("000987654321") }
    var creditorRouting by remember { mutableStateOf("121000358") }
    var amountInput by remember { mutableStateOf("12500.00") }
    var memoInput by remember { mutableStateOf("Royalty & IP licensing settlement draft") }
    var isoType by remember { mutableStateOf(Iso20022MessageType.PAIN_001_09) }
    var secCode by remember { mutableStateOf(NachaSecCode.CCD) }
    var activePacket by remember { mutableStateOf<PaymentPacketOutput?>(null) }
    var savedPackets by remember { mutableStateOf(BankingConnectionsAndRailsEngine.loadDraftPackets(context)) }

    // Rails comparator
    var railUrgent by remember { mutableStateOf(true) }

    // Open Banking probes
    var fdicQuery by remember { mutableStateOf("Chase") }
    var fdxHost by remember { mutableStateOf("https://api.example-bank.com") }
    var probing by remember { mutableStateOf(false) }
    var probeResult by remember { mutableStateOf<BankApiProbeResult?>(null) }

    val connectors = remember { BankingConnectionsAndRailsEngine.financialConnectorMatrix() }

    // Bank Skills & Write Permissions state
    var skillBanner by remember { mutableStateOf<String?>(null) }
    var writeGrants by remember { mutableStateOf(BankSkillsAndWritePermissionsEngine.loadWritePermissions(context)) }
    var bwpGrantor by remember { mutableStateOf("Leonard Garcia (CEO / CFO)") }
    var bwpOperator by remember { mutableStateOf("ANIKA Banking & Treasury Agent") }
    var bwpSingleCap by remember { mutableStateOf("25000.00") }
    var bwpDailyCap by remember { mutableStateOf("100000.00") }
    var bwpMemo by remember { mutableStateOf("Authorized corporate banking & disbursement write access") }
    var bwpScopes by remember { mutableStateOf(BankWriteScope.entries.toSet()) }
    var bwpEsign by remember { mutableStateOf(true) }

    var selectedSkill by remember { mutableStateOf(BankMoneySkill.FEDNOW_INSTANT_PACS008) }
    var selectedGrantId by remember(writeGrants) { mutableStateOf(writeGrants.firstOrNull { it.status == "ACTIVE" }?.grantId) }
    var moveSourceAcct by remember(finOsState.treasuryAccounts) {
        mutableStateOf(finOsState.treasuryAccounts.firstOrNull()?.accountId ?: "ACCT-ANIKA-OP-INT")
    }
    var lastMoveResult by remember { mutableStateOf<GuardedMoneyMoveResult?>(null) }
    var moneyMoves by remember { mutableStateOf(BankSkillsAndWritePermissionsEngine.loadMoneyMoves(context)) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("banking_connections_section_root"),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = "Banking Connections", tint = brand.emerald)
                    Column {
                        Text(
                            text = "BANKING CONNECTIONS & PAYMENT RAILS SUITE",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "ABA/IBAN/BIC • ISO 20022 • NACHA • FDIC • FDX",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Text(
                    text = "All generated payment packets are stamped HOLD_FOR_HUMAN_APPROVAL with SHA-256 hashes. Zero banking credentials stored in app.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BankToolsSubTab.entries.forEach { tab ->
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
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("banking_connections_section"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {

        skillBanner?.let { msg ->
            item(key = "bank_skill_banner") {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(msg, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (subTab == BankToolsSubTab.SKILLS_MOVE) {
            bankSkillsAndMoneyMovementItems(
                context = context,
                selectedSkill = selectedSkill,
                onSelectSkill = { selectedSkill = it },
                grants = writeGrants,
                selectedGrantId = selectedGrantId,
                onSelectGrantId = { selectedGrantId = it },
                treasuryAccounts = finOsState.treasuryAccounts,
                royaltyStatements = finOsState.royaltyStatements,
                sourceAccountId = moveSourceAcct,
                onSelectSourceAccount = { moveSourceAcct = it },
                destAccountOrLabel = creditorAcct,
                onDestAccountChange = { creditorAcct = it },
                destRoutingAba = creditorRouting,
                onDestRoutingChange = { creditorRouting = it },
                counterpartyName = creditorName,
                onCounterpartyChange = { creditorName = it },
                amountInput = amountInput,
                onAmountChange = { amountInput = it },
                memoInput = memoInput,
                onMemoChange = { memoInput = it },
                lastMoveResult = lastMoveResult,
                moneyMoves = moneyMoves,
                onMoveResult = { res ->
                    lastMoveResult = res
                    writeGrants = res.updatedGrants
                    moneyMoves = res.updatedMoves
                    res.stagedPacket?.let { activePacket = it }
                },
                onExecuteTreasuryTransfer = onExecuteTreasuryTransfer,
                onExecutePayment = onExecutePayment,
                onPayGarciaRoyalty = onPayGarciaRoyalty,
                onCopyText = onCopyText,
                onBannerMessage = { skillBanner = it },
            )
        } else if (subTab == BankToolsSubTab.WRITE_PERMS) {
            bankWritePermissionItems(
                context = context,
                grantorInput = bwpGrantor,
                onGrantorChange = { bwpGrantor = it },
                operatorInput = bwpOperator,
                onOperatorChange = { bwpOperator = it },
                maxSingleInput = bwpSingleCap,
                onMaxSingleChange = { bwpSingleCap = it },
                dailyLimitInput = bwpDailyCap,
                onDailyLimitChange = { bwpDailyCap = it },
                memoInput = bwpMemo,
                onMemoChange = { bwpMemo = it },
                selectedScopes = bwpScopes,
                onToggleScope = { sc -> bwpScopes = if (sc in bwpScopes) bwpScopes - sc else bwpScopes + sc },
                esignConfirmed = bwpEsign,
                onEsignChange = { bwpEsign = it },
                grants = writeGrants,
                onGrantsUpdated = { updated ->
                    writeGrants = updated
                    if (selectedGrantId == null || updated.none { it.grantId == selectedGrantId && it.status == "ACTIVE" }) {
                        selectedGrantId = updated.firstOrNull { it.status == "ACTIVE" }?.grantId
                    }
                },
                onBannerMessage = { skillBanner = it },
            )
        } else {
        item(key = "bank_body") {
            when (subTab) {
                BankToolsSubTab.SKILLS_MOVE, BankToolsSubTab.WRITE_PERMS -> Unit
                BankToolsSubTab.VALIDATORS -> {
                    val abaRes = remember(abaInput) { BankingConnectionsAndRailsEngine.validateAbaRouting(abaInput) }
                    val ibanRes = remember(ibanInput) { BankingConnectionsAndRailsEngine.validateIban(ibanInput) }
                    val bicRes = remember(bicInput) { BankingConnectionsAndRailsEngine.validateBicSwift(bicInput) }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ValidationBlock("ABA Routing Transit Number (3-7-1)", abaInput, { abaInput = it }, abaRes.valid, abaRes.detail, "bank_aba_input", "bank_aba_status")
                        ValidationBlock("IBAN (ISO 13616 mod-97)", ibanInput, { ibanInput = it }, ibanRes.valid, ibanRes.detail, "bank_iban_input", "bank_iban_status")
                        ValidationBlock("BIC / SWIFT (ISO 9362)", bicInput, { bicInput = it }, bicRes.valid, bicRes.detail, "bank_bic_input", "bank_bic_status")
                    }
                }

                BankToolsSubTab.ISO_20022 -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("ISO 20022 Message Builder", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Iso20022MessageType.entries.forEach { t ->
                                    FilterChip(
                                        selected = isoType == t,
                                        onClick = { isoType = t },
                                        label = { Text(t.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            OutlinedTextField(debtorName, { debtorName = it }, label = { Text("Debtor Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(creditorName, { creditorName = it }, label = { Text("Creditor Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(creditorRouting, { creditorRouting = it }, label = { Text("Creditor ABA / BIC") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(amountInput, { amountInput = it }, label = { Text("Amount (USD)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(memoInput, { memoInput = it }, label = { Text("Remittance Memo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    activePacket = BankingConnectionsAndRailsEngine.buildIso20022Xml(
                                        type = isoType,
                                        debtorName = debtorName,
                                        debtorRoutingOrBic = abaInput,
                                        debtorAccount = debtorAcct,
                                        creditorName = creditorName,
                                        creditorRoutingOrBic = creditorRouting,
                                        creditorAccount = creditorAcct,
                                        amountUsd = amountInput.toDoubleOrNull() ?: 100.0,
                                        remittanceMemo = memoInput,
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bank_build_iso_btn"),
                            ) {
                                Text("Build ${isoType.label} XML Draft")
                            }
                        }
                    }
                }

                BankToolsSubTab.NACHA -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("NACHA ACH 94-Char Batch Builder", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NachaSecCode.entries.forEach { code ->
                                    FilterChip(
                                        selected = secCode == code,
                                        onClick = { secCode = code },
                                        label = { Text(code.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            OutlinedTextField(creditorRouting, { creditorRouting = it }, label = { Text("Receiver ABA (9 digits)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(creditorAcct, { creditorAcct = it }, label = { Text("Receiver Account #") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(amountInput, { amountInput = it }, label = { Text("Amount (USD)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    activePacket = BankingConnectionsAndRailsEngine.buildNachaBatchFile(
                                        originRouting = abaInput,
                                        originCompanyName = debtorName,
                                        originCompanyId = "1000000001",
                                        receiverRouting = creditorRouting,
                                        receiverAccount = creditorAcct,
                                        receiverName = creditorName,
                                        amountUsd = amountInput.toDoubleOrNull() ?: 100.0,
                                        secCode = secCode,
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bank_build_nacha_btn"),
                            ) {
                                Text("Generate 94-Char NACHA Draft")
                            }
                        }
                    }
                }

                BankToolsSubTab.RAILS -> {
                    val amt = amountInput.toDoubleOrNull() ?: 12500.0
                    val quotes = remember(amt, railUrgent) {
                        BankingConnectionsAndRailsEngine.comparePaymentRails(amt, railUrgent)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(amountInput, { amountInput = it }, label = { Text("Transfer Amount (USD)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = railUrgent, onCheckedChange = { railUrgent = it })
                            Text("Urgent / Same-Day or Instant Settlement", style = MaterialTheme.typography.bodySmall)
                        }
                        quotes.forEach { q ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (q.recommended) brand.emeraldContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, if (q.recommended) brand.emerald else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().testTag("rail_quote_${q.id}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${q.railName}${if (q.recommended) " • RECOMMENDED" else ""}${if (!q.eligible) " • OVER CAP" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (q.recommended) brand.emerald else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${q.speedLabel} • ${q.availability} • Est. Fee: $${String.format(Locale.US, "%.3f", q.estimatedFeeUsd)} • ${q.finality}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                    Text(q.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                BankToolsSubTab.OPEN_BANKING -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(fdicQuery, { fdicQuery = it }, label = { Text("FDIC Bank Name Query") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("bank_fdic_input"))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (probing) return@Button
                                    probing = true
                                    scope.launch {
                                        probeResult = BankingConnectionsAndRailsEngine.probeFdicInstitution(fdicQuery, transport)
                                        probing = false
                                    }
                                },
                                enabled = !probing,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bank_probe_fdic_btn"),
                            ) {
                                Text("FDIC Lookup")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (probing) return@OutlinedButton
                                    probing = true
                                    scope.launch {
                                        probeResult = BankingConnectionsAndRailsEngine.probeTreasuryFiscalData(transport)
                                        probing = false
                                    }
                                },
                                enabled = !probing,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bank_probe_treasury_btn"),
                            ) {
                                Text("Treasury MTS")
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (probing) return@Button
                                    probing = true
                                    scope.launch {
                                        probeResult = BankingConnectionsAndRailsEngine.probeNyFedReferenceRates(transport)
                                        probing = false
                                    }
                                },
                                enabled = !probing,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bank_probe_nyfed_btn"),
                            ) {
                                Text("NY Fed SOFR/EFFR")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (probing) return@OutlinedButton
                                    probing = true
                                    scope.launch {
                                        probeResult = BankingConnectionsAndRailsEngine.probeTreasuryAvgInterestRates(transport)
                                        probing = false
                                    }
                                },
                                enabled = !probing,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bank_probe_yields_btn"),
                            ) {
                                Text("Treasury Yields")
                            }
                        }
                        OutlinedTextField(fdxHost, { fdxHost = it }, label = { Text("Open Banking / FDX Host URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedButton(
                            onClick = {
                                if (probing) return@OutlinedButton
                                probing = true
                                scope.launch {
                                    probeResult = BankingConnectionsAndRailsEngine.probeFdxOpenBanking(fdxHost, transport)
                                    probing = false
                                }
                            },
                            enabled = !probing,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bank_probe_fdx_btn"),
                        ) {
                            Text("Probe FDX Configuration")
                        }
                        val ofacCheck = remember(creditorName) {
                            BankingConnectionsAndRailsEngine.screenOfacCounterparty(creditorName)
                        }
                        val camtCheck = remember(amountInput) {
                            val amt = amountInput.toDoubleOrNull() ?: 12500.0
                            BankingConnectionsAndRailsEngine.reconcileCamt053Lines("$amt", amt)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (ofacCheck.clear) brand.emerald.copy(alpha = 0.4f) else brand.amber),
                            modifier = Modifier.fillMaxWidth().testTag("bank_ofac_camt_card"),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("OFAC SDN Pre-Check • ${ofacCheck.riskLabel}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (ofacCheck.clear) brand.emerald else brand.amber)
                                Text("CAMT.053 Statement Reconcile • ${camtCheck.summary}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        probeResult?.let { res ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (res.reachable) brand.emeraldContainer.copy(alpha = 0.25f) else brand.amberContainer.copy(alpha = 0.25f),
                                modifier = Modifier.fillMaxWidth().testTag("bank_probe_result"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${res.sourceName} • ${if (res.reachable) "OK" else "UNREACHABLE"} (${res.latencyMs}ms)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text(res.summary, style = MaterialTheme.typography.bodySmall)
                                    res.institutions.forEach { inst ->
                                        Text("• ${inst.name} (CERT #${inst.certNumber}) · ${inst.cityState} · ${inst.regulator}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                        HorizontalDivider()
                        Text("Financial Connectors (${connectors.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        connectors.forEach { c ->
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${c.name} • ${c.statusLabel}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        Text("${c.standard} · ${c.authMode}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onOpenUrl(c.docsUrl) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open ${c.name}", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        activePacket?.let { pkt ->
            item(key = "bank_packet_preview") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, if (pkt.validationPassed) brand.emerald else brand.amber),
                    modifier = Modifier.fillMaxWidth().testTag("bank_packet_preview"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${pkt.formatLabel} • ${pkt.gateStatus}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (pkt.validationPassed) brand.emerald else brand.amber)
                        Text(pkt.validationNote, style = MaterialTheme.typography.bodySmall)
                        Text(pkt.body, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, maxLines = 14, overflow = TextOverflow.Ellipsis)
                        Text("SHA-256: ${pkt.sha256Digest.take(28)}…", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onCopyText(pkt.formatLabel, pkt.body) },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bank_packet_copy_btn"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy")
                            }
                            Button(
                                onClick = { savedPackets = BankingConnectionsAndRailsEngine.saveDraftPacket(context, pkt) },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bank_packet_save_btn"),
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save (${savedPackets.size})")
                            }
                        }
                    }
                }
            }
        }

        if (savedPackets.isNotEmpty()) {
            item(key = "bank_saved_packets") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Saved Draft Packets (${savedPackets.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    savedPackets.take(4).forEach { p ->
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "${p.formatLabel} • $${String.format(Locale.US, "%,.2f", p.amountUsd)} • ${p.gateStatus} • ${p.sha256Digest.take(12)}…",
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun ValidationBlock(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    valid: Boolean,
    detail: String,
    inputTag: String,
    statusTag: String,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag(inputTag),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.testTag(statusTag)) {
                Icon(
                    imageVector = if (valid) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                    contentDescription = if (valid) "Valid" else "Invalid",
                    tint = if (valid) brand.emerald else brand.amber,
                    modifier = Modifier.size(16.dp),
                )
                Text(detail, style = MaterialTheme.typography.labelSmall, color = if (valid) brand.emerald else brand.amber)
            }
        }
    }
}
