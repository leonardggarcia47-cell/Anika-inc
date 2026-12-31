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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bridge.sha256Hex
import com.example.noteexchange.BilateralSwapEvaluation
import com.example.noteexchange.ExecutedExchangeDocket
import com.example.noteexchange.NoteExchangeEngine
import com.example.noteexchange.NoteExchangeListing
import com.example.noteexchange.NoteExchangeType
import com.example.noteexchange.RepoFacilityCalculation
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale
import java.util.UUID

private enum class NoteExchangeTab(val label: String, val tag: String) {
    LISTINGS_ORDERBOOK("Listings & Order Book", "tab_nex_listings"),
    SWAP_AND_REPO("Swap & Repo Facility", "tab_nex_swap"),
    SETTLEMENT_LEDGER("Settlement Chain", "tab_nex_ledger"),
}

@Composable
fun NoteExchangeSection(
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current

    var selectedTab by remember { mutableStateOf(NoteExchangeTab.LISTINGS_ORDERBOOK) }
    var bannerText by remember { mutableStateOf<String?>(null) }

    var listings by remember { mutableStateOf(NoteExchangeEngine.loadListings(context)) }
    var dockets by remember { mutableStateOf(NoteExchangeEngine.loadExecutedDockets(context)) }
    var chainVerification by remember { mutableStateOf(NoteExchangeEngine.verifyExchangeChain(context)) }

    // New Listing Form State
    var newListingTitle by remember { mutableStateOf("Goldman Sachs 90-Day Commercial Note") }
    var newIssuerInput by remember { mutableStateOf("Goldman Sachs Bank USA") }
    var newFaceValueInput by remember { mutableStateOf("500000") }
    var newTermDaysInput by remember { mutableStateOf("90") }
    var newDiscountRateInput by remember { mutableStateOf("4.20") }
    var newExchangeType by remember { mutableStateOf(NoteExchangeType.BILATERAL_SWAP) }

    // Swap Facility State
    var swapFaceAInput by remember { mutableStateOf("500000") }
    var swapRateAInput by remember { mutableStateOf("4.35") }
    var swapDaysAInput by remember { mutableStateOf("90") }
    var swapFaceBInput by remember { mutableStateOf("515000") }
    var swapRateBInput by remember { mutableStateOf("4.85") }
    var swapDaysBInput by remember { mutableStateOf("120") }

    // Repo Facility State
    var repoFaceInput by remember { mutableStateOf("1000000") }
    var repoHaircutInput by remember { mutableStateOf("2.0") }
    var repoTermInput by remember { mutableStateOf("30") }
    var repoRateInput by remember { mutableStateOf("4.50") }

    val liveSwapEval: BilateralSwapEvaluation = remember(
        swapFaceAInput, swapRateAInput, swapDaysAInput,
        swapFaceBInput, swapRateBInput, swapDaysBInput,
    ) {
        val fA = swapFaceAInput.toDoubleOrNull() ?: 500000.0
        val rA = swapRateAInput.toDoubleOrNull() ?: 4.35
        val dA = swapDaysAInput.toIntOrNull() ?: 90
        val fB = swapFaceBInput.toDoubleOrNull() ?: 515000.0
        val rB = swapRateBInput.toDoubleOrNull() ?: 4.85
        val dB = swapDaysBInput.toIntOrNull() ?: 120
        NoteExchangeEngine.evaluateBilateralSwap(fA, rA, dA, fB, rB, dB)
    }

    val liveRepoCalc: RepoFacilityCalculation = remember(
        repoFaceInput, repoHaircutInput, repoTermInput, repoRateInput,
    ) {
        val f = repoFaceInput.toDoubleOrNull() ?: 1000000.0
        val h = repoHaircutInput.toDoubleOrNull() ?: 2.0
        val t = repoTermInput.toIntOrNull() ?: 30
        val r = repoRateInput.toDoubleOrNull() ?: 4.50
        NoteExchangeEngine.calculateRepoFacility(f, h, t, r)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("note_exchange_section"),
    ) {
        item(key = "nex_header") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.CurrencyExchange, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(24.dp))
                        Text(
                            "Secondary Note Exchange & Liquidity Facility",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = NoteExchangeEngine.NOTICE,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        bannerText?.let { msg ->
            item(key = "nex_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth().testTag("nex_status_banner"),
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

        item(key = "nex_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NoteExchangeTab.entries.forEach { tab ->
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
            NoteExchangeTab.LISTINGS_ORDERBOOK -> {
                // Metric Row
                item(key = "nex_metrics") {
                    val totalVolume = listings.sumOf { it.faceValueUsd }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricCard(
                            title = "Secondary Volume",
                            value = "$${String.format(Locale.US, "%,.0f", totalVolume)}",
                            subtitle = "${listings.size} Notes in Market",
                            modifier = Modifier.weight(1f),
                        )
                        MetricCard(
                            title = "Open Listings",
                            value = "${listings.count { it.status == "OPEN" }}",
                            subtitle = "Ready for Swap / Discount",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // New Note Exchange Listing Form
                item(key = "nex_create_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Create Secondary Note Exchange Listing", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(
                                value = newListingTitle,
                                onValueChange = { newListingTitle = it },
                                label = { Text("Note Title / Facility Name") },
                                modifier = Modifier.fillMaxWidth().testTag("input_nex_title"),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                NoteExchangeType.entries.forEach { type ->
                                    FilterChip(
                                        selected = newExchangeType == type,
                                        onClick = { newExchangeType = type },
                                        label = { Text(type.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newIssuerInput,
                                    onValueChange = { newIssuerInput = it },
                                    label = { Text("Issuer Institution") },
                                    modifier = Modifier.weight(1f).testTag("input_nex_issuer"),
                                )
                                OutlinedTextField(
                                    value = newFaceValueInput,
                                    onValueChange = { newFaceValueInput = it },
                                    label = { Text("Face Value USD") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("input_nex_face"),
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newTermDaysInput,
                                    onValueChange = { newTermDaysInput = it },
                                    label = { Text("Maturity Days") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("input_nex_days"),
                                )
                                OutlinedTextField(
                                    value = newDiscountRateInput,
                                    onValueChange = { newDiscountRateInput = it },
                                    label = { Text("Discount Rate %") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("input_nex_discount"),
                                )
                            }
                            Button(
                                onClick = {
                                    val fv = newFaceValueInput.toDoubleOrNull() ?: 250000.0
                                    val days = newTermDaysInput.toIntOrNull() ?: 90
                                    val disc = newDiscountRateInput.toDoubleOrNull() ?: 4.25
                                    val asking = (fv * (1.0 - (disc / 100.0) * (days / 360.0))).coerceAtLeast(0.0)
                                    val id = "NEX-${UUID.randomUUID().toString().take(6).uppercase(Locale.US)}"

                                    val listing = NoteExchangeListing(
                                        listingId = id,
                                        noteTitle = newListingTitle.trim().ifEmpty { "Commercial Note Facility" },
                                        underlyingNoteId = null,
                                        issuerInstitution = newIssuerInput.trim().ifEmpty { "Chartered Bank" },
                                        faceValueUsd = fv,
                                        annualInterestRatePct = 4.75,
                                        maturityDaysRemaining = days,
                                        exchangeType = newExchangeType,
                                        askingDiscountRatePct = disc,
                                        askingPriceUsd = asking,
                                        holderPartyName = "ANIKA INCORPORATED",
                                        status = "OPEN",
                                        listedAtUtc = "2026-12-30T18:20:00Z",
                                        listingSha256 = sha256Hex("$id|$fv|$asking|OPEN"),
                                    )
                                    listings = NoteExchangeEngine.saveListing(context, listing)
                                    bannerText = "Listed note ${listing.listingId} ($${String.format(Locale.US, "%,.0f", fv)} face) in exchange order book."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_publish_nex_listing"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Publish Note to Exchange")
                            }
                        }
                    }
                }

                // Listings Stream
                items(listings, key = { it.listingId }) { item ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (item.status == "OPEN") brand.cyan.copy(alpha = 0.4f) else brand.cardBorder),
                        modifier = Modifier.fillMaxWidth().testTag("listing_card_${item.listingId}"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(item.listingId, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    item.status,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.status == "OPEN") brand.emerald else MaterialTheme.colorScheme.outline,
                                    ),
                                )
                            }
                            Text(item.noteTitle, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text("Type: ${item.exchangeType.label}", style = MaterialTheme.typography.bodySmall, color = brand.cyan)
                            Text("Issuer: ${item.issuerInstitution} · Term: ${item.maturityDaysRemaining} Days", style = MaterialTheme.typography.bodySmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("Face: $${String.format(Locale.US, "%,.2f", item.faceValueUsd)}", style = MaterialTheme.typography.bodySmall)
                                    Text("Asking: $${String.format(Locale.US, "%,.2f", item.askingPriceUsd)} (${item.askingDiscountRatePct}% Disc)", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = brand.emerald))
                                }
                                if (item.status == "OPEN") {
                                    Button(
                                        onClick = {
                                            val (docket, updatedDockets) = NoteExchangeEngine.executeNoteExchange(
                                                context = context,
                                                listingId = item.listingId,
                                                exchangeType = item.exchangeType,
                                                sellerParty = item.holderPartyName,
                                                buyerParty = "ANIKA Secondary Treasury Desk",
                                                noteSummary = "${item.noteTitle} ($${String.format(Locale.US, "%,.0f", item.faceValueUsd)})",
                                                settlementAmountUsd = item.askingPriceUsd,
                                                cashBootUsd = 0.0,
                                                settlementRail = "FedNow Instant Credit",
                                                governingLaw = item.exchangeType.statutoryBasis,
                                            )
                                            dockets = updatedDockets
                                            listings = NoteExchangeEngine.loadListings(context)
                                            chainVerification = NoteExchangeEngine.verifyExchangeChain(context)
                                            bannerText = "Settled exchange docket ${docket.docketId} for ${item.listingId}."
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_execute_${item.listingId}"),
                                    ) {
                                        Icon(Icons.Filled.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Execute Exchange", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            NoteExchangeTab.SWAP_AND_REPO -> {
                // Bilateral Swap Section
                item(key = "nex_bilateral_swap") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.SyncAlt, contentDescription = null, tint = brand.cyan)
                                Text("Bilateral Note Swap Evaluator (UCC § 3-201)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            Text("Note A Parameters", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = brand.cyan))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = swapFaceAInput,
                                    onValueChange = { swapFaceAInput = it },
                                    label = { Text("Note A Face ($)") },
                                    modifier = Modifier.weight(1f).testTag("input_swap_face_a"),
                                )
                                OutlinedTextField(
                                    value = swapRateAInput,
                                    onValueChange = { swapRateAInput = it },
                                    label = { Text("Rate (%)") },
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = swapDaysAInput,
                                    onValueChange = { swapDaysAInput = it },
                                    label = { Text("Days") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Text("Note B Parameters", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = brand.emerald))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = swapFaceBInput,
                                    onValueChange = { swapFaceBInput = it },
                                    label = { Text("Note B Face ($)") },
                                    modifier = Modifier.weight(1f).testTag("input_swap_face_b"),
                                )
                                OutlinedTextField(
                                    value = swapRateBInput,
                                    onValueChange = { swapRateBInput = it },
                                    label = { Text("Rate (%)") },
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = swapDaysBInput,
                                    onValueChange = { swapDaysBInput = it },
                                    label = { Text("Days") },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().testTag("swap_eval_card"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "Cash Boot Required: $${String.format(Locale.US, "%,.2f", liveSwapEval.presentValueDifferentialUsd)}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = brand.emerald),
                                    )
                                    Text("Payer: ${liveSwapEval.cashBootPayingParty}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                    Text("Note A PV: $${String.format(Locale.US, "%,.2f", liveSwapEval.noteAPresentValueUsd)} · Note B PV: $${String.format(Locale.US, "%,.2f", liveSwapEval.noteBPresentValueUsd)}", style = MaterialTheme.typography.bodySmall)
                                    Text("Settlement Spread: ${liveSwapEval.settlementSpreadBps} bps · Mutual Negotiability: UCC Article 3 Verified", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                                    liveSwapEval.statutoryNotes.forEach { note ->
                                        Text("• $note", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                // Repo Facility Section
                item(key = "nex_repo_facility") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.LockReset, contentDescription = null, tint = brand.amber)
                                Text("Institutional Note Repurchase (Repo) Facility", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = repoFaceInput,
                                    onValueChange = { repoFaceInput = it },
                                    label = { Text("Collateral Face ($)") },
                                    modifier = Modifier.weight(1f).testTag("input_repo_face"),
                                )
                                OutlinedTextField(
                                    value = repoHaircutInput,
                                    onValueChange = { repoHaircutInput = it },
                                    label = { Text("Haircut %") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = repoTermInput,
                                    onValueChange = { repoTermInput = it },
                                    label = { Text("Term (Days)") },
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = repoRateInput,
                                    onValueChange = { repoRateInput = it },
                                    label = { Text("Repo Rate %") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().testTag("repo_calc_card"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "Immediate Cash Proceeds: $${String.format(Locale.US, "%,.2f", liveRepoCalc.purchasePriceUsd)}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = brand.emerald),
                                    )
                                    Text("Repurchase Due: $${String.format(Locale.US, "%,.2f", liveRepoCalc.repurchasePriceUsd)} (Repo Interest: $${String.format(Locale.US, "%,.2f", liveRepoCalc.repoInterestUsd)})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                    Text("Settlement Date: ${liveRepoCalc.repurchaseDateIso} · Haircut: ${liveRepoCalc.haircutPct}% · SIFMA MRA Rules", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                    }
                }
            }

            NoteExchangeTab.SETTLEMENT_LEDGER -> {
                // Chain Health
                item(key = "nex_chain_card") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (chainVerification.isIntact) brand.emerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Cryptographic Settlement Chain", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                OutlinedButton(
                                    onClick = {
                                        chainVerification = NoteExchangeEngine.verifyExchangeChain(context)
                                        bannerText = chainVerification.message
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_verify_chain"),
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Verify Chain", fontSize = 12.sp)
                                }
                            }
                            Text(
                                text = chainVerification.message,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (chainVerification.isIntact) brand.emerald else MaterialTheme.colorScheme.error,
                                ),
                            )
                            Text("Head Hash: ${chainVerification.headHash.take(24)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                        }
                    }
                }

                // Dockets Stream
                items(dockets, key = { it.docketId }) { docket ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("docket_card_${docket.docketId}"),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(16.dp))
                                    Text(docket.docketId, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                }
                                Text("${docket.sellerParty} -> ${docket.buyerParty}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(docket.noteSummary, style = MaterialTheme.typography.bodySmall)
                                Text("Settlement: $${String.format(Locale.US, "%,.2f", docket.settlementAmountUsd)} · Rail: ${docket.settlementRail}", style = MaterialTheme.typography.bodySmall.copy(color = brand.emerald, fontWeight = FontWeight.Bold))
                                Text("Governing Law: ${docket.governingLaw}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                                Text("SHA-256: ${docket.docketSha256.take(24)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                            }
                            IconButton(
                                onClick = {
                                    onCopyText(docket.docketId, "${docket.docketId}|${docket.settlementAmountUsd}|${docket.docketSha256}")
                                    bannerText = "Copied docket ${docket.docketId} cryptographic proof."
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy docket")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = brand.emerald))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
        }
    }
}
