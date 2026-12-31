package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ipexchange.IpRightCategory
import com.example.ipexchange.PublicConstitutionalIpExchangeEngine
import com.example.tokenization.AssetTokenizationInput
import com.example.tokenization.ConnectionProbeResult
import com.example.tokenization.ConstitutionalTokenizationAndBankingEngine
import com.example.tokenization.Iso20022DvpInput
import com.example.tokenization.Iso20022DvpMessage
import com.example.tokenization.OfficialConnectionTarget
import com.example.tokenization.TokenRegistryChainStatus
import com.example.tokenization.TokenStandardSpec
import com.example.tokenization.TokenizedAssetBlueprint
import com.example.tokenization.ValueGenerationMetrics
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

private enum class TokenBankingTab(val label: String, val tag: String) {
    CONNECTIONS("Banking & RPC", "tab_ctb_connections"),
    ISO_DVP("ISO 20022 DvP", "tab_ctb_iso"),
    TOKENIZE("Tokenize Assets", "tab_ctb_tokenize"),
    REGISTRY("Blueprint Ledger", "tab_ctb_registry"),
}

private val DVP_RAILS = listOf("FedNow Instant", "ACH Same-Day", "Fedwire DvP")

@Composable
fun ConstitutionalTokenizationAndBankingSection(
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(TokenBankingTab.CONNECTIONS) }
    var bannerText by remember { mutableStateOf<String?>(null) }

    // Live probes
    val targets = ConstitutionalTokenizationAndBankingEngine.officialTargets
    val probeResults = remember { mutableStateMapOf<String, ConnectionProbeResult>() }
    var isProbingAll by remember { mutableStateOf(false) }

    // Live IP Exchange listings for direct interoperability
    val ipListings = remember { PublicConstitutionalIpExchangeEngine.loadPublicListings(context) }

    // ISO 20022 DvP state
    var isoDebtorName by remember { mutableStateOf("Anika Incorporated Treasury") }
    var isoDebtorRef by remember { mutableStateOf("PARTICIPANT-REF-PENDING") }
    var isoCreditorName by remember { mutableStateOf("IP Licensor Counterparty") }
    var isoCreditorRef by remember { mutableStateOf("COUNTERPARTY-REF-PENDING") }
    var isoAmountInput by remember { mutableStateOf("15000") }
    var isoAssetRef by remember { mutableStateOf("PIP-2026-002") }
    var isoAssetTitle by remember { mutableStateOf("Anika FinOS Constitutional & UCC Rule Schema Library") }
    var isoUccRef by remember { mutableStateOf("UCC Art. 9 / Art. 12 CER") }
    var isoConstRef by remember { mutableStateOf("U.S. Const. art. I, § 8, cls. 3 & 8") }
    var isoRail by remember { mutableStateOf(DVP_RAILS.first()) }
    var isoMessages by remember { mutableStateOf(ConstitutionalTokenizationAndBankingEngine.loadIsoMessages(context)) }

    // Tokenization studio state
    var tokTitle by remember { mutableStateOf("Garcia Sounds — 432 Hz Master Stem Vault") }
    var tokIssuer by remember { mutableStateOf("Anika Incorporated") }
    var tokCategory by remember { mutableStateOf(IpRightCategory.COPYRIGHT_WORK) }
    var tokStandard by remember { mutableStateOf(TokenStandardSpec.ERC_3643) }
    var tokSupplyInput by remember { mutableStateOf("10000") }
    var tokValuationInput by remember { mutableStateOf("250000") }
    var tokRevenueInput by remember { mutableStateOf("42000") }
    var tokFeeBpsInput by remember { mutableStateOf("150") }
    var tokReserveInput by remember { mutableStateOf("10") }
    var tokLtvInput by remember { mutableStateOf("40") }
    var tokRegRef by remember { mutableStateOf("USCO-SR-2026-PENDING") }
    var tokLinkedIsoId by remember { mutableStateOf("") }
    var tokHasWriting by remember { mutableStateOf(true) }
    var tokHasFederal by remember { mutableStateOf(true) }
    var tokHasUcc1 by remember { mutableStateOf(true) }

    val currentInput = remember(
        tokTitle,
        tokIssuer,
        tokCategory,
        tokStandard,
        tokSupplyInput,
        tokValuationInput,
        tokRevenueInput,
        tokFeeBpsInput,
        tokReserveInput,
        tokLtvInput,
        tokRegRef,
        tokHasWriting,
        tokHasFederal,
        tokHasUcc1,
        tokLinkedIsoId,
    ) {
        AssetTokenizationInput(
            assetTitle = tokTitle,
            issuerName = tokIssuer,
            ipCategory = tokCategory,
            tokenStandard = tokStandard,
            totalSupply = tokSupplyInput.toLongOrNull() ?: 10_000L,
            valuationUsd = tokValuationInput.toDoubleOrNull() ?: 250_000.0,
            annualGrossRevenueUsd = tokRevenueInput.toDoubleOrNull() ?: 42_000.0,
            clearingFeeBps = tokFeeBpsInput.toIntOrNull() ?: 150,
            reservePct = tokReserveInput.toDoubleOrNull() ?: 10.0,
            targetLtvPct = tokLtvInput.toDoubleOrNull() ?: 40.0,
            registrationRef = tokRegRef,
            hasSignedWriting = tokHasWriting,
            hasFederalRecordation = tokHasFederal,
            hasUcc1Filing = tokHasUcc1,
            linkedIsoMessageId = tokLinkedIsoId,
        )
    }
    val liveMetrics = remember(currentInput) {
        ConstitutionalTokenizationAndBankingEngine.computeValueMetrics(currentInput)
    }

    var blueprints by remember { mutableStateOf(ConstitutionalTokenizationAndBankingEngine.loadTokenizedBlueprints(context)) }
    var chainStatus by remember { mutableStateOf(ConstitutionalTokenizationAndBankingEngine.verifyTokenRegistryChain(context)) }
    val showSolidityMap = remember { mutableStateMapOf<String, Boolean>() }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("const_token_banking_section"),
    ) {
        item(key = "ctb_header") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Token,
                            contentDescription = "Constitutional tokenization and banking bridge",
                            tint = brand.cyan,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = "Constitutional Tokenization & Banking Bridge",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = ConstitutionalTokenizationAndBankingEngine.NOTICE,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        bannerText?.let { msg ->
            item(key = "ctb_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ctb_status_banner"),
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

        item(key = "ctb_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TokenBankingTab.entries.forEach { tab ->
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
            TokenBankingTab.CONNECTIONS -> {
                item(key = "ctb_probe_action") {
                    Button(
                        onClick = {
                            if (isProbingAll) return@Button
                            isProbingAll = true
                            bannerText = "Probing ${targets.size} official banking, IP registry, and Base Mainnet endpoints…"
                            scope.launch {
                                targets.forEach { target ->
                                    probeResults[target.id] =
                                        ConstitutionalTokenizationAndBankingEngine.probeEndpoint(target)
                                }
                                isProbingAll = false
                                val reachable = probeResults.values.count { it.isReachable }
                                bannerText = "Completed live probe: $reachable/${targets.size} official endpoints responded."
                            }
                        },
                        enabled = !isProbingAll,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("btn_ctb_probe_all"),
                    ) {
                        if (isProbingAll) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(Icons.Filled.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = if (isProbingAll) "Probing Official Endpoints…" else "Probe All Official Connections",
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }

                items(targets, key = { "ctb_target_${it.id}" }) { target ->
                    ConnectionTargetCard(
                        target = target,
                        result = probeResults[target.id],
                        onProbe = {
                            scope.launch {
                                val res = ConstitutionalTokenizationAndBankingEngine.probeEndpoint(target)
                                probeResults[target.id] = res
                                bannerText = "${target.name}: ${res.detail}"
                            }
                        },
                    )
                }
            }

            TokenBankingTab.ISO_DVP -> {
                item(key = "ctb_iso_prefill") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Link from IP Exchange Order Book",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ipListings.forEach { listing ->
                                FilterChip(
                                    selected = isoAssetRef == listing.listingId,
                                    onClick = {
                                        val pf = ConstitutionalTokenizationAndBankingEngine.prefillIsoFromListing(listing, isoRail)
                                        isoCreditorName = pf.creditorName
                                        isoAmountInput = String.format(Locale.US, "%.2f", pf.amountUsd)
                                        isoAssetRef = pf.linkedAssetRef
                                        isoAssetTitle = pf.linkedAssetTitle
                                        isoUccRef = pf.uccAuthorityRef
                                        isoConstRef = pf.constitutionalRef
                                        bannerText = "Linked IP Exchange listing ${listing.listingId} into ISO 20022 DvP builder."
                                    },
                                    label = { Text(listing.listingId) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("chip_ctb_iso_link_${listing.listingId}"),
                                )
                            }
                        }
                    }
                }

                item(key = "ctb_iso_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "ISO 20022 pacs.008.001.08 DvP Message Builder",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DVP_RAILS.forEach { rail ->
                                    FilterChip(
                                        selected = isoRail == rail,
                                        onClick = { isoRail = rail },
                                        label = { Text(rail) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = isoDebtorName,
                                onValueChange = { isoDebtorName = it },
                                label = { Text("Debtor / Payer Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = isoDebtorRef,
                                onValueChange = { isoDebtorRef = it },
                                label = { Text("Debtor Participant Ref (No live account #)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = isoCreditorName,
                                onValueChange = { isoCreditorName = it },
                                label = { Text("Creditor / Payee Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = isoCreditorRef,
                                onValueChange = { isoCreditorRef = it },
                                label = { Text("Creditor Participant Ref (No live account #)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = isoAmountInput,
                                    onValueChange = { isoAmountInput = it },
                                    label = { Text("Amount (USD)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = isoAssetRef,
                                    onValueChange = { isoAssetRef = it },
                                    label = { Text("IP Asset Ref") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            OutlinedTextField(
                                value = isoAssetTitle,
                                onValueChange = { isoAssetTitle = it },
                                label = { Text("Linked IP / Collateral Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    val msg = ConstitutionalTokenizationAndBankingEngine.buildIso20022DvpMessage(
                                        context = context,
                                        input = Iso20022DvpInput(
                                            debtorName = isoDebtorName,
                                            debtorBankRef = isoDebtorRef,
                                            creditorName = isoCreditorName,
                                            creditorBankRef = isoCreditorRef,
                                            amountUsd = isoAmountInput.toDoubleOrNull() ?: 0.0,
                                            linkedAssetRef = isoAssetRef,
                                            linkedAssetTitle = isoAssetTitle,
                                            uccAuthorityRef = isoUccRef,
                                            constitutionalRef = isoConstRef,
                                            railLabel = isoRail,
                                        ),
                                    )
                                    isoMessages = ConstitutionalTokenizationAndBankingEngine.loadIsoMessages(context)
                                    tokLinkedIsoId = msg.messageId
                                    bannerText = "Generated ISO 20022 ${msg.messageId} and linked to Tokenization Studio."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_ctb_build_iso"),
                            ) {
                                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Generate ISO 20022 DvP XML", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }

                items(isoMessages, key = { "ctb_iso_${it.messageId}" }) { msg ->
                    IsoMessageCard(
                        message = msg,
                        onCopy = {
                            onCopyText("ISO 20022 ${msg.messageId}", msg.xmlPayload)
                            statusToast(msg.messageId) { bannerText = "Copied ISO 20022 XML for $it." }
                        },
                        onShare = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "application/xml"
                                putExtra(Intent.EXTRA_SUBJECT, "ISO 20022 pacs.008 — ${msg.messageId}")
                                putExtra(Intent.EXTRA_TEXT, msg.xmlPayload)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(share, "Export ${msg.messageId}.xml"))
                            }
                        },
                    )
                }
            }

            TokenBankingTab.TOKENIZE -> {
                item(key = "ctb_tok_prefill") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Prefill from IP Exchange Listing",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ipListings.forEach { listing ->
                                FilterChip(
                                    selected = tokTitle == listing.title,
                                    onClick = {
                                        val pf = ConstitutionalTokenizationAndBankingEngine.prefillTokenFromListing(listing, tokLinkedIsoId)
                                        tokTitle = pf.assetTitle
                                        tokIssuer = pf.issuerName
                                        tokCategory = pf.ipCategory
                                        tokStandard = pf.tokenStandard
                                        tokSupplyInput = pf.totalSupply.toString()
                                        tokValuationInput = String.format(Locale.US, "%.0f", pf.valuationUsd)
                                        tokRevenueInput = String.format(Locale.US, "%.0f", pf.annualGrossRevenueUsd)
                                        tokFeeBpsInput = pf.clearingFeeBps.toString()
                                        tokRegRef = pf.registrationRef
                                        tokHasFederal = pf.hasFederalRecordation
                                        bannerText = "Prefilled tokenization blueprint from ${listing.listingId}."
                                    },
                                    label = { Text(listing.listingId) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("chip_ctb_prefill_${listing.listingId}"),
                                )
                            }
                        }
                    }
                }

                item(key = "ctb_tok_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Asset Tokenization Studio (Base Mainnet 8453)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            OutlinedTextField(
                                value = tokTitle,
                                onValueChange = { tokTitle = it },
                                label = { Text("Underlying Asset / IP Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("input_ctb_tok_title"),
                            )
                            OutlinedTextField(
                                value = tokIssuer,
                                onValueChange = { tokIssuer = it },
                                label = { Text("Issuer / Rights Holder") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text("Token Standard (UCC & Compliance)", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TokenStandardSpec.entries.forEach { std ->
                                    FilterChip(
                                        selected = tokStandard == std,
                                        onClick = { tokStandard = std },
                                        label = { Text(std.code) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("chip_ctb_std_${std.name.lowercase(Locale.US)}"),
                                    )
                                }
                            }
                            Text(
                                text = "${tokStandard.uccClassification}\n${tokStandard.complianceNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IpRightCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = tokCategory == cat,
                                        onClick = { tokCategory = cat },
                                        label = { Text(cat.label.substringBefore(" (")) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = tokSupplyInput,
                                    onValueChange = { tokSupplyInput = it.filter { c -> c.isDigit() } },
                                    label = { Text("Supply") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = tokValuationInput,
                                    onValueChange = { tokValuationInput = it },
                                    label = { Text("Valuation (USD)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = tokRevenueInput,
                                    onValueChange = { tokRevenueInput = it },
                                    label = { Text("Annual Rev (USD)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = tokFeeBpsInput,
                                    onValueChange = { tokFeeBpsInput = it.filter { c -> c.isDigit() } },
                                    label = { Text("Fee (bps)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = tokReserveInput,
                                    onValueChange = { tokReserveInput = it },
                                    label = { Text("Reserve %") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = tokLtvInput,
                                    onValueChange = { tokLtvInput = it },
                                    label = { Text("Target LTV %") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            OutlinedTextField(
                                value = tokRegRef,
                                onValueChange = { tokRegRef = it },
                                label = { Text("USCO / USPTO / CER Reference") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TokenCheckboxRow(
                                label = "Signed writing / ESIGN instrument executed",
                                checked = tokHasWriting,
                                tag = "chk_ctb_writing",
                                onCheckedChange = { tokHasWriting = it },
                            )
                            TokenCheckboxRow(
                                label = "Federal USCO / USPTO recordation filed",
                                checked = tokHasFederal,
                                tag = "chk_ctb_federal",
                                onCheckedChange = { tokHasFederal = it },
                            )
                            TokenCheckboxRow(
                                label = "State UCC-1 financing statement filed (§ 9-310)",
                                checked = tokHasUcc1,
                                tag = "chk_ctb_ucc1",
                                onCheckedChange = { tokHasUcc1 = it },
                            )
                        }
                    }
                }

                item(key = "ctb_value_model") {
                    ValueGenerationCard(metrics = liveMetrics)
                }

                item(key = "ctb_create_btn") {
                    Button(
                        onClick = {
                            val (created, updated) = ConstitutionalTokenizationAndBankingEngine.createTokenizedAssetBlueprint(
                                context = context,
                                input = currentInput,
                            )
                            blueprints = updated
                            chainStatus = ConstitutionalTokenizationAndBankingEngine.verifyTokenRegistryChain(context)
                            bannerText = "Recorded ${created.recordId} (${created.tokenStandard.code}) in hash-chained registry."
                            selectedTab = TokenBankingTab.REGISTRY
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("btn_ctb_create_blueprint"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Generate & Record Token Blueprint", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }

            TokenBankingTab.REGISTRY -> {
                item(key = "ctb_registry_metrics") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RegistryMetric(
                            label = "Blueprints",
                            value = blueprints.size.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        RegistryMetric(
                            label = "Total Value",
                            value = formatCompactUsd(blueprints.sumOf { it.valuationUsd }),
                            modifier = Modifier.weight(1f),
                        )
                        RegistryMetric(
                            label = "Chain",
                            value = if (chainStatus.isIntact) "INTACT" else "ALERT",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item(key = "ctb_verify_chain") {
                    RegistryChainCard(
                        status = chainStatus,
                        onVerify = {
                            chainStatus = ConstitutionalTokenizationAndBankingEngine.verifyTokenRegistryChain(context)
                            bannerText = chainStatus.message
                        },
                    )
                }

                if (blueprints.isEmpty()) {
                    item(key = "ctb_empty_registry") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "No tokenized asset blueprints yet. Open the Tokenize Assets tab to generate a Constitutional & UCC-backed blueprint.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    items(blueprints.reversed(), key = { "ctb_bp_${it.recordId}" }) { bp ->
                        val showingSol = showSolidityMap[bp.recordId] == true
                        TokenBlueprintCard(
                            blueprint = bp,
                            showingSolidity = showingSol,
                            onToggleCodeView = { showSolidityMap[bp.recordId] = !showingSol },
                            onCopy = {
                                val text = if (showingSol) bp.solidityStub else bp.deploymentManifestJson
                                val label = if (showingSol) "${bp.recordId}.sol" else "${bp.recordId}.json"
                                onCopyText(label, text)
                                bannerText = "Copied $label."
                            },
                            onShare = {
                                val text = if (showingSol) bp.solidityStub else bp.deploymentManifestJson
                                val label = if (showingSol) "${bp.recordId}.sol" else "${bp.recordId}.json"
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "ANIKA Token Blueprint — $label")
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(share, "Export $label"))
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

private inline fun statusToast(id: String, show: (String) -> Unit) = show(id)

private fun formatCompactUsd(amount: Double): String = when {
    amount >= 1_000_000 -> String.format(Locale.US, "$%.2fM", amount / 1_000_000.0)
    amount >= 1_000 -> String.format(Locale.US, "$%.1fK", amount / 1_000.0)
    else -> String.format(Locale.US, "$%.0f", amount)
}

@Composable
private fun ConnectionTargetCard(
    target: OfficialConnectionTarget,
    result: ConnectionProbeResult?,
    onProbe: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val borderColor = when {
        result == null -> MaterialTheme.colorScheme.outlineVariant
        result.isReachable -> brand.emerald.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${target.category} · ${target.governingStandard}",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )
                    Text(
                        text = target.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
                OutlinedButton(
                    onClick = onProbe,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_ctb_probe_${target.id}"),
                ) {
                    Text("Probe")
                }
            }
            Text(
                text = target.url,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            result?.let { r ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (r.isReachable) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                        contentDescription = if (r.isReachable) "Reachable" else "Unreachable",
                        tint = if (r.isReachable) brand.emerald else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = r.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (r.isReachable) brand.emerald else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun IsoMessageCard(
    message: Iso20022DvpMessage,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${message.messageId} · ${message.railLabel}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = brand.emerald,
                    modifier = Modifier.weight(1f),
                )
                Row {
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy XML ${message.messageId}",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share XML ${message.messageId}",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Text(
                text = "$${String.format(Locale.US, "%,.2f", message.amountUsd)} · ${message.debtorName} → ${message.creditorName} (Ref: ${message.linkedAssetRef})",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = message.xmlPayload,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "SHA-256: ${message.sha256}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ValueGenerationCard(metrics: ValueGenerationMetrics) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_ctb_value_model"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Value-Generation & Collateral Model",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = brand.emerald,
            )
            Text(
                text = String.format(
                    Locale.US,
                    "Net Distributable/yr: $%,.2f (after $%,.2f fee & $%,.2f reserve)",
                    metrics.netDistributableAnnualUsd,
                    metrics.clearingFeeUsd,
                    metrics.reserveAllocationUsd,
                ),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = String.format(
                    Locale.US,
                    "Gross Yield: %.2f%% · Net Yield: %.2f%% · Net/Token: $%,.4f",
                    metrics.impliedGrossYieldPct,
                    metrics.impliedNetYieldPct,
                    metrics.netCashflowPerTokenUsd,
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = brand.cyan,
            )
            Text(
                text = String.format(
                    Locale.US,
                    "Max Collateral Advance: $%,.2f · Est. Debt Service: $%,.2f/yr · DSCR: %.2fx",
                    metrics.maxCollateralAdvanceUsd,
                    metrics.estimatedAnnualDebtServiceUsd,
                    metrics.dscrRatio,
                ),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = metrics.disclaimer,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TokenCheckboxRow(
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .testTag(tag),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun RegistryMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RegistryChainCard(
    status: TokenRegistryChainStatus,
    onVerify: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val accent = if (status.isIntact) brand.emerald else MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (status.isIntact) Icons.Filled.VerifiedUser else Icons.Filled.ErrorOutline,
                    contentDescription = "Token registry integrity",
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = status.message,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = accent,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = "Head: ${status.headHash}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onVerify,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("btn_ctb_verify_chain"),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Verify Token Registry Chain", modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun TokenBlueprintCard(
    blueprint: TokenizedAssetBlueprint,
    showingSolidity: Boolean,
    onToggleCodeView: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${blueprint.recordId} · ${blueprint.tokenStandard.code} (${blueprint.tokenSymbol})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = brand.cyan,
                    modifier = Modifier.weight(1f),
                )
                Row {
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy blueprint ${blueprint.recordId}",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share blueprint ${blueprint.recordId}",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Text(blueprint.assetTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(
                text = "Base Mainnet (${blueprint.chainId}) · Supply: ${blueprint.totalSupply} · Valuation: $${String.format(Locale.US, "%,.2f", blueprint.valuationUsd)} · Compliance: ${blueprint.complianceScore}/100",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "Authority: ${blueprint.constitutionalAuthority}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = String.format(
                    Locale.US,
                    "Net Yield: %.2f%% · Max Advance: $%,.2f · DSCR: %.2fx",
                    blueprint.metrics.impliedNetYieldPct,
                    blueprint.metrics.maxCollateralAdvanceUsd,
                    blueprint.metrics.dscrRatio,
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = brand.emerald,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showingSolidity,
                    onClick = { if (showingSolidity) onToggleCodeView() },
                    label = { Text("Manifest JSON") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
                FilterChip(
                    selected = showingSolidity,
                    onClick = { if (!showingSolidity) onToggleCodeView() },
                    label = { Text("Solidity Stub") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = (if (showingSolidity) blueprint.solidityStub else blueprint.deploymentManifestJson).take(2200),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                    ),
                    modifier = Modifier.padding(10.dp),
                )
            }
            Text(
                text = "CER Digest: ${blueprint.cerControlHash}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Chain SHA-256: ${blueprint.recordSha256}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
