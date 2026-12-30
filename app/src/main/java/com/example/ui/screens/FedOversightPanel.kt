package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ucc.FedOversightEngine
import com.example.ucc.FedOversightTab
import com.example.ucc.FedRssFeedType
import com.example.ucc.FedRssFetchResult
import com.example.ucc.LawPillar
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.PaymentInstrumentKind
import com.example.ucc.Section133Input
import com.example.ucc.UccHttpTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun FedOversightPanel(
    modifier: Modifier = Modifier,
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf(FedOversightTab.RULEBOOK) }
    var selectedPillar by remember { mutableStateOf(LawPillar.ALL) }
    var ruleSearch by remember { mutableStateOf("") }
    var section133Input by remember { mutableStateOf(Section133Input()) }
    var selectedInstrument by remember { mutableStateOf(PaymentInstrumentKind.FEDERAL_RESERVE_NOTE_CASH) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("fed_oversight_panel"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = brand.violetContainer) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = null,
                        tint = brand.violet,
                        modifier = Modifier.padding(8.dp).size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FEDERAL RESERVE OVERSIGHT & STATUTORY TOOLS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Constitution · Federal Reserve Act · UCC / Reg J · Live Feeds",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = brand.amberContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
            ) {
                Text(
                    text = FedOversightEngine.DISCLAIMER,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FedOversightTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.violetContainer,
                            selectedLabelColor = brand.violet,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(tab.tag),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (activeTab) {
                FedOversightTab.RULEBOOK -> FedRulebookTab(
                    selectedPillar = selectedPillar,
                    searchQuery = ruleSearch,
                    onPillarChange = { selectedPillar = it },
                    onSearchChange = { ruleSearch = it },
                    onOpenUrl = { openVerifiedHttps(context, it) },
                )

                FedOversightTab.COMPLIANCE -> FedSection133And412Tab(
                    input = section133Input,
                    onInputChange = { section133Input = it },
                )

                FedOversightTab.PAYMENT_LAW -> FedPaymentLawTab(
                    selected = selectedInstrument,
                    onSelect = { selectedInstrument = it },
                )

                FedOversightTab.LIVE_FEEDS -> FedLiveOversightTab(
                    transport = transport,
                    onOpenUrl = { openVerifiedHttps(context, it) },
                )
            }
        }
    }
}

@Composable
private fun FedRulebookTab(
    selectedPillar: LawPillar,
    searchQuery: String,
    onPillarChange: (LawPillar) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val items = remember(selectedPillar, searchQuery) {
        FedOversightEngine.filterRulebook(selectedPillar, searchQuery)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LawPillar.entries.forEach { pillar ->
                FilterChip(
                    selected = selectedPillar == pillar,
                    onClick = { onPillarChange(pillar) },
                    label = { Text(pillar.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("fed_pillar_${pillar.name.lowercase(Locale.US)}"),
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            label = { Text("Search Constitution, 12 U.S.C., 31 U.S.C., or UCC") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("fed_rulebook_search"),
        )

        items.forEach { rule ->
            val accent = when (rule.pillar) {
                LawPillar.CONSTITUTION -> brand.violet
                LawPillar.FEDERAL_RESERVE_ACT -> brand.cyan
                LawPillar.UCC_REG_J -> brand.emerald
                LawPillar.ALL -> brand.amber
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("fed_rule_${rule.id}"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = rule.citation,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                        )
                        Text(
                            text = rule.pillar.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = rule.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = rule.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Oversight: ${rule.oversightScope}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { onOpenUrl(rule.officialUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("fed_rule_open_${rule.id}"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Read Primary Statutory Source")
                    }
                }
            }
        }
    }
}

@Composable
private fun FedSection133And412Tab(
    input: Section133Input,
    onInputChange: (Section133Input) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val eval = remember(input) { FedOversightEngine.evaluateSection133And412(input) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Section 13(3) Emergency Lending Guardrails (12 U.S.C. § 343)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        ToolkitToggleRow(
            label = "Unusual & exigent circumstances finding",
            checked = input.unusualAndExigent,
            testTag = "fed_133_exigent_switch",
            onCheckedChange = { onInputChange(input.copy(unusualAndExigent = it)) },
        )
        ToolkitToggleRow(
            label = "Broad-based (>=5 eligible; bans single-firm bailout)",
            checked = input.broadBasedFivePlusEligible,
            testTag = "fed_133_broad_switch",
            onCheckedChange = { onInputChange(input.copy(broadBasedFivePlusEligible = it)) },
        )
        ToolkitToggleRow(
            label = "Borrowers confirmed solvent",
            checked = input.borrowersAreSolvent,
            testTag = "fed_133_solvent_switch",
            onCheckedChange = { onInputChange(input.copy(borrowersAreSolvent = it)) },
        )
        ToolkitToggleRow(
            label = "Prior Treasury Secretary approval",
            checked = input.treasurySecretaryApproved,
            testTag = "fed_133_treasury_switch",
            onCheckedChange = { onInputChange(input.copy(treasurySecretaryApproved = it)) },
        )
        ToolkitToggleRow(
            label = "Taxpayer-protection collateral pledged",
            checked = input.sufficientTaxpayerCollateral,
            testTag = "fed_133_collateral_switch",
            onCheckedChange = { onInputChange(input.copy(sufficientTaxpayerCollateral = it)) },
        )
        ToolkitToggleRow(
            label = "Congressional disclosure report scheduled",
            checked = input.congressionalDisclosurePlan,
            testTag = "fed_133_disclosure_switch",
            onCheckedChange = { onInputChange(input.copy(congressionalDisclosurePlan = it)) },
        )

        val status133Accent = if (eval.all133ConditionsMet) brand.emerald else brand.amber
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, status133Accent.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("fed_133_status_card"),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (eval.all133ConditionsMet) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = status133Accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (eval.all133ConditionsMet) {
                            "§ 13(3) Statutory Guardrails: ALL MET"
                        } else {
                            "§ 13(3) Non-Compliant (${eval.failed133Items.size} gap(s))"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = status133Accent,
                    )
                }
                eval.failed133Items.forEach { reason ->
                    Text("• $reason", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(
            text = "Section 16 Note Collateral Coverage (12 U.S.C. § 412)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input.notesRequestedUsd,
                onValueChange = { onInputChange(input.copy(notesRequestedUsd = it)) },
                label = { Text("Notes Value (USD)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("fed_412_notes_input"),
            )
            OutlinedTextField(
                value = input.eligibleCollateralUsd,
                onValueChange = { onInputChange(input.copy(eligibleCollateralUsd = it)) },
                label = { Text("Eligible Collateral") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("fed_412_collateral_input"),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolkitMetricTile(
                label = "§ 412 Coverage",
                value = String.format(Locale.US, "%.1f%%", eval.collateralCoveragePct),
                accent = if (eval.collateralSufficient412) brand.emerald else brand.amber,
                modifier = Modifier.weight(1f),
            )
            ToolkitMetricTile(
                label = if (eval.collateralSufficient412) "Surplus" else "Deficit",
                value = String.format(Locale.US, "$%,.0f", kotlin.math.abs(eval.collateralDeltaUsd)),
                accent = if (eval.collateralSufficient412) brand.cyan else brand.amber,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun FedPaymentLawTab(
    selected: PaymentInstrumentKind,
    onSelect: (PaymentInstrumentKind) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Which Rule Governs? (UCC vs. Regulation J / Cash / EFTA)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PaymentInstrumentKind.entries.forEach { kind ->
                FilterChip(
                    selected = selected == kind,
                    onClick = { onSelect(kind) },
                    label = { Text(kind.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("fed_instrument_${kind.name.lowercase(Locale.US)}"),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("fed_payment_law_result"),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(18.dp))
                    Text(selected.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "Governing Authority: ${selected.governingAuthority}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "UCC Interaction: ${selected.uccInteraction}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Preemption (Art. VI, cl. 2): ${selected.preemptionRule}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = selected.keyCitations,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.cyan,
                )
            }
        }
    }
}

@Composable
private fun FedLiveOversightTab(
    transport: UccHttpTransport,
    onOpenUrl: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var selectedFeed by remember { mutableStateOf(FedRssFeedType.MONETARY_POLICY) }
    var isLoading by remember { mutableStateOf(false) }
    var feedResult by remember { mutableStateOf<FedRssFetchResult?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Live federalreserve.gov Oversight Feeds (Zero Key)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FedRssFeedType.entries.forEach { feed ->
                FilterChip(
                    selected = selectedFeed == feed,
                    onClick = {
                        selectedFeed = feed
                        feedResult = null
                    },
                    label = { Text(feed.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("fed_feed_chip_${feed.id.lowercase(Locale.US)}"),
                )
            }
        }

        Button(
            onClick = {
                if (!isLoading) {
                    isLoading = true
                    feedResult = null
                    scope.launch {
                        feedResult = FedOversightEngine.fetchOfficialRssFeed(selectedFeed, transport)
                        isLoading = false
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("fed_feed_fetch_btn"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(8.dp))
                Text("Fetching ${selectedFeed.label}…")
            } else {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Fetch Live ${selectedFeed.label} Feed")
            }
        }

        AnimatedVisibility(visible = feedResult != null) {
            feedResult?.let { result ->
                val accent = if (result.success) brand.emerald else brand.amber
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("fed_feed_result_card"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = if (result.success) Icons.Filled.CloudDone else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(result.summary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                        }
                        if (!result.errorMessage.isNullOrBlank()) {
                            Text(
                                text = "Error: ${result.errorMessage}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        result.items.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(item.pubDate, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                                    if (item.description.isNotBlank()) {
                                        Text(
                                            text = item.description.take(200),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (item.link.startsWith("https://")) {
                                        OutlinedButton(
                                            onClick = { onOpenUrl(item.link) },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Open Release")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = "Official Public Oversight & Audit Portals",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )

        FedOversightEngine.oversightPortals.forEach { portal ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("fed_portal_${portal.id}"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(portal.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text(portal.authority, style = MaterialTheme.typography.labelSmall, color = brand.violet)
                    Text(portal.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(2.dp))
                    OutlinedButton(
                        onClick = { onOpenUrl(portal.url) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("fed_portal_open_${portal.id}"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Official Portal")
                    }
                }
            }
        }
    }
}

private fun openVerifiedHttps(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
