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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.ipexchange.IpClearanceInput
import com.example.ipexchange.IpClearanceReport
import com.example.ipexchange.IpExchangeDealType
import com.example.ipexchange.IpExchangeSettlement
import com.example.ipexchange.IpRightCategory
import com.example.ipexchange.IpSettlementChainStatus
import com.example.ipexchange.OfficialPlatformWebsiteBundle
import com.example.ipexchange.PublicConstitutionalIpExchangeEngine
import com.example.ipexchange.PublicConstitutionalSkill
import com.example.ipexchange.PublicIpListing
import com.example.ipexchange.PublicSkillReceipt
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

private enum class PublicIpPlatformTab(val label: String, val tag: String) {
    IP_TOOLS("IP Tools", "tab_pip_tools"),
    IP_EXCHANGE("IP Exchange", "tab_pip_exchange"),
    PUBLIC_SKILLS("Public Skills", "tab_pip_skills"),
    OFFICIAL_WEBSITE("Official Website", "tab_pip_website"),
}

private enum class WebsiteBundleFile(val filename: String, val mimeType: String, val tag: String) {
    INDEX_HTML("index.html", "text/html", "pip_file_index_html"),
    SKILLS_JSON("skills.json", "application/json", "pip_file_skills_json"),
    EXCHANGE_JSON("exchange-catalog.json", "application/json", "pip_file_exchange_json"),
    SITEMAP_XML("sitemap.xml", "application/xml", "pip_file_sitemap_xml"),
    ROBOTS_TXT("robots.txt", "text/plain", "pip_file_robots_txt"),
}

@Composable
fun PublicConstitutionalIpExchangeSection(
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current

    var selectedTab by remember { mutableStateOf(PublicIpPlatformTab.IP_TOOLS) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // IP Clearance Tool state
    var clearanceTitle by remember { mutableStateOf("ANIKA Harmony Master Work") }
    var clearanceCategory by remember { mutableStateOf(IpRightCategory.COPYRIGHT_WORK) }
    var clearanceDealType by remember { mutableStateOf(IpExchangeDealType.EXCLUSIVE_LICENSE) }
    var clearanceYearInput by remember { mutableStateOf("2026") }
    var isWorkMadeForHire by remember { mutableStateOf(true) }
    var hasSignedWriting by remember { mutableStateOf(true) }
    var includesGoodwill by remember { mutableStateOf(true) }
    var hasFederalRecordation by remember { mutableStateOf(true) }
    var hasUcc1Filing by remember { mutableStateOf(true) }
    var includesDtsaNotice by remember { mutableStateOf(true) }
    var hasElectronicControl by remember { mutableStateOf(true) }

    val clearanceReport: IpClearanceReport = remember(
        clearanceTitle,
        clearanceCategory,
        clearanceDealType,
        clearanceYearInput,
        isWorkMadeForHire,
        hasSignedWriting,
        includesGoodwill,
        hasFederalRecordation,
        hasUcc1Filing,
        includesDtsaNotice,
        hasElectronicControl,
    ) {
        PublicConstitutionalIpExchangeEngine.evaluateIpClearance(
            IpClearanceInput(
                assetTitle = clearanceTitle,
                category = clearanceCategory,
                dealType = clearanceDealType,
                originOrFilingYear = clearanceYearInput.toIntOrNull() ?: 2026,
                isWorkMadeForHire = isWorkMadeForHire,
                hasSignedWriting = hasSignedWriting,
                includesGoodwillForTrademark = includesGoodwill,
                hasFederalRecordation = hasFederalRecordation,
                hasUcc1Filing = hasUcc1Filing,
                includesDtsaImmunityNotice = includesDtsaNotice,
                hasExclusiveElectronicControl = hasElectronicControl,
            ),
        )
    }

    // Exchange state
    var listings by remember { mutableStateOf(PublicConstitutionalIpExchangeEngine.loadPublicListings(context)) }
    var settlements by remember { mutableStateOf(PublicConstitutionalIpExchangeEngine.loadSettlements(context)) }
    var chainStatus by remember { mutableStateOf(PublicConstitutionalIpExchangeEngine.verifySettlementChain(context)) }
    var newListingTitle by remember { mutableStateOf("Garcia Sounds — Acoustic Cue Library") }
    var newListingOwner by remember { mutableStateOf("Anika Incorporated") }
    var newListingPrice by remember { mutableStateOf("8500") }
    var newListingRoyalty by remember { mutableStateOf("6.5") }
    var newListingRegRef by remember { mutableStateOf("USCO-2026-NEW") }
    var newListingCategory by remember { mutableStateOf(IpRightCategory.COPYRIGHT_WORK) }
    var newListingDealType by remember { mutableStateOf(IpExchangeDealType.NON_EXCLUSIVE_LICENSE) }
    var buyerNameInput by remember { mutableStateOf("Public Licensee Partner LLC") }

    // Public Skills state
    val allSkills = PublicConstitutionalIpExchangeEngine.publicSkills
    var selectedSkill by remember { mutableStateOf(allSkills.first()) }
    var skillInput by remember { mutableStateOf(allSkills.first().defaultInput) }
    var latestReceipt by remember { mutableStateOf<PublicSkillReceipt?>(null) }
    var skillReceipts by remember { mutableStateOf(PublicConstitutionalIpExchangeEngine.loadSkillReceipts(context)) }

    // Official Website state
    var websiteBundle by remember {
        mutableStateOf(PublicConstitutionalIpExchangeEngine.buildOfficialPlatformWebsite(context))
    }
    var selectedWebsiteFile by remember { mutableStateOf(WebsiteBundleFile.INDEX_HTML) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("public_ip_exchange_section"),
    ) {
        item(key = "pip_header") {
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
                            imageVector = Icons.Filled.Gavel,
                            contentDescription = "Constitutional and UCC IP platform",
                            tint = brand.cyan,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = "Public Constitutional & UCC IP Platform",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = PublicConstitutionalIpExchangeEngine.NOTICE,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        statusBanner?.let { bannerMsg ->
            item(key = "pip_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pip_status_banner"),
                ) {
                    Text(
                        text = bannerMsg,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = brand.emerald,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        item(key = "pip_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PublicIpPlatformTab.entries.forEach { tab ->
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
            PublicIpPlatformTab.IP_TOOLS -> {
                item(key = "pip_tools_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Public IP Clearance & Statutory Rights Tool",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            OutlinedTextField(
                                value = clearanceTitle,
                                onValueChange = { clearanceTitle = it },
                                label = { Text("IP Asset Title") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_pip_clearance_title"),
                            )
                            OutlinedTextField(
                                value = clearanceYearInput,
                                onValueChange = { clearanceYearInput = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = { Text("Origin / Filing Year") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_pip_clearance_year"),
                            )
                            Text(
                                text = "IP Right Classification",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IpRightCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = clearanceCategory == cat,
                                        onClick = { clearanceCategory = cat },
                                        label = { Text(cat.label.substringBefore(" (")) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("chip_pip_cat_${cat.name.lowercase(Locale.US)}"),
                                    )
                                }
                            }
                            Text(
                                text = "${clearanceCategory.constitutionalClause} · ${clearanceCategory.federalStatute}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = brand.cyan,
                            )
                            Text(
                                text = "Deal / Transfer Type",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IpExchangeDealType.entries.forEach { dt ->
                                    FilterChip(
                                        selected = clearanceDealType == dt,
                                        onClick = { clearanceDealType = dt },
                                        label = { Text(dt.label) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("chip_pip_deal_${dt.name.lowercase(Locale.US)}"),
                                    )
                                }
                            }
                            ComplianceCheckboxRow(
                                label = "Work made for hire (95/120-yr copyright term)",
                                checked = isWorkMadeForHire,
                                tag = "chk_pip_wfh",
                                onCheckedChange = { isWorkMadeForHire = it },
                            )
                            ComplianceCheckboxRow(
                                label = "Signed writing executed (17 U.S.C. § 204 / 35 U.S.C. § 261)",
                                checked = hasSignedWriting,
                                tag = "chk_pip_writing",
                                onCheckedChange = { hasSignedWriting = it },
                            )
                            ComplianceCheckboxRow(
                                label = "Associated goodwill included for trademark (15 U.S.C. § 1060)",
                                checked = includesGoodwill,
                                tag = "chk_pip_goodwill",
                                onCheckedChange = { includesGoodwill = it },
                            )
                            ComplianceCheckboxRow(
                                label = "Federal USCO / USPTO recordation completed",
                                checked = hasFederalRecordation,
                                tag = "chk_pip_recordation",
                                onCheckedChange = { hasFederalRecordation = it },
                            )
                            ComplianceCheckboxRow(
                                label = "State UCC-1 financing statement filed (§ 9-310)",
                                checked = hasUcc1Filing,
                                tag = "chk_pip_ucc1",
                                onCheckedChange = { hasUcc1Filing = it },
                            )
                            ComplianceCheckboxRow(
                                label = "DTSA whistleblower immunity notice included (18 U.S.C. § 1833(b))",
                                checked = includesDtsaNotice,
                                tag = "chk_pip_dtsa",
                                onCheckedChange = { includesDtsaNotice = it },
                            )
                            ComplianceCheckboxRow(
                                label = "Exclusive electronic control verified (UCC Art. 12)",
                                checked = hasElectronicControl,
                                tag = "chk_pip_control",
                                onCheckedChange = { hasElectronicControl = it },
                            )
                        }
                    }
                }

                item(key = "pip_clearance_report") {
                    ClearanceReportCard(
                        report = clearanceReport,
                        onCopy = {
                            val summary = buildString {
                                appendLine("ANIKA Public IP Clearance Report (${clearanceReport.reportId})")
                                appendLine("Asset: ${clearanceReport.assetTitle}")
                                appendLine("Category: ${clearanceReport.category.label}")
                                appendLine("Deal: ${clearanceReport.dealType.label}")
                                appendLine("Term: ${clearanceReport.estimatedExpirationYear}")
                                appendLine("Score: ${clearanceReport.publicReadyScore}/100")
                                appendLine("Summary: ${clearanceReport.summary}")
                                clearanceReport.checks.forEach { c ->
                                    appendLine("- [${if (c.passed) "PASS" else "ACTION"}] ${c.ruleName} (${c.citation}): ${c.guidance}")
                                }
                                append("SHA-256: ${clearanceReport.sha256}")
                            }
                            onCopyText("IP Clearance Report", summary)
                            statusBanner = "Copied clearance report ${clearanceReport.reportId}."
                        },
                    )
                }
            }

            PublicIpPlatformTab.IP_EXCHANGE -> {
                item(key = "pip_exchange_metrics") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExchangeMetricCard(
                            label = "Listings",
                            value = listings.size.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        ExchangeMetricCard(
                            label = "Open",
                            value = listings.count { it.status == "OPEN" }.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        ExchangeMetricCard(
                            label = "Settled",
                            value = settlements.size.toString(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item(key = "pip_exchange_chain") {
                    ChainStatusCard(
                        status = chainStatus,
                        onVerify = {
                            chainStatus = PublicConstitutionalIpExchangeEngine.verifySettlementChain(context)
                            statusBanner = chainStatus.message
                        },
                    )
                }

                item(key = "pip_publish_form") {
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
                                text = "Publish Public IP Listing",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            OutlinedTextField(
                                value = newListingTitle,
                                onValueChange = { newListingTitle = it },
                                label = { Text("Listing Title") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_pip_listing_title"),
                            )
                            OutlinedTextField(
                                value = newListingOwner,
                                onValueChange = { newListingOwner = it },
                                label = { Text("Owner / Licensor") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = newListingPrice,
                                    onValueChange = { newListingPrice = it },
                                    label = { Text("Price (USD)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = newListingRoyalty,
                                    onValueChange = { newListingRoyalty = it },
                                    label = { Text("Royalty %") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            OutlinedTextField(
                                value = newListingRegRef,
                                onValueChange = { newListingRegRef = it },
                                label = { Text("USCO / USPTO / CER Ref") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IpRightCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = newListingCategory == cat,
                                        onClick = { newListingCategory = cat },
                                        label = { Text(cat.label.substringBefore(" (")) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IpExchangeDealType.entries.forEach { dt ->
                                    FilterChip(
                                        selected = newListingDealType == dt,
                                        onClick = { newListingDealType = dt },
                                        label = { Text(dt.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    val price = newListingPrice.toDoubleOrNull() ?: 0.0
                                    val royalty = newListingRoyalty.toDoubleOrNull() ?: 0.0
                                    val (created, updated) = PublicConstitutionalIpExchangeEngine.publishPublicListing(
                                        context = context,
                                        title = newListingTitle,
                                        ownerName = newListingOwner,
                                        category = newListingCategory,
                                        dealType = newListingDealType,
                                        askingPriceUsd = price,
                                        royaltyRatePct = royalty,
                                        registrationRef = newListingRegRef,
                                    )
                                    listings = updated
                                    websiteBundle = PublicConstitutionalIpExchangeEngine.buildOfficialPlatformWebsite(context)
                                    statusBanner = "Published ${created.listingId} to the public exchange order book."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_pip_publish"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Publish Listing (150 bps Clearing Fee)", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }

                item(key = "pip_buyer_field") {
                    OutlinedTextField(
                        value = buyerNameInput,
                        onValueChange = { buyerNameInput = it },
                        label = { Text("Counterparty / Licensee Name for Settlement") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_pip_buyer_name"),
                    )
                }

                items(listings, key = { "pip_listing_${it.listingId}" }) { listing ->
                    PublicListingCard(
                        listing = listing,
                        onSettle = {
                            val (settlement, updatedSettlements) =
                                PublicConstitutionalIpExchangeEngine.executeExchangeTransfer(
                                    context = context,
                                    listingId = listing.listingId,
                                    buyerName = buyerNameInput,
                                )
                            listings = PublicConstitutionalIpExchangeEngine.loadPublicListings(context)
                            settlements = updatedSettlements
                            chainStatus = PublicConstitutionalIpExchangeEngine.verifySettlementChain(context)
                            websiteBundle = PublicConstitutionalIpExchangeEngine.buildOfficialPlatformWebsite(context)
                            statusBanner = "Settled ${settlement.settlementId} — net $${String.format(Locale.US, "%,.2f", settlement.netToSellerUsd)} to seller."
                        },
                        onCopy = {
                            onCopyText(
                                "IP Listing ${listing.listingId}",
                                "${listing.listingId} | ${listing.title} | ${listing.dealType.label} | $${listing.askingPriceUsd} | SHA-256: ${listing.listingSha256}",
                            )
                            statusBanner = "Copied listing ${listing.listingId}."
                        },
                    )
                }

                if (settlements.isNotEmpty()) {
                    item(key = "pip_settlements_header") {
                        Text(
                            text = "Hash-Chained Exchange Settlements",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(settlements.reversed(), key = { "pip_settle_${it.settlementId}" }) { s ->
                        SettlementDocketCard(
                            settlement = s,
                            onCopy = {
                                onCopyText(
                                    "Settlement ${s.settlementId}",
                                    "${s.settlementId} | ${s.assetTitle} | Buyer: ${s.buyerName} | Gross: $${s.grossPriceUsd} | Fee: $${s.clearingFeeUsd} | Net: $${s.netToSellerUsd} | SHA-256: ${s.settlementSha256}",
                                )
                                statusBanner = "Copied settlement receipt ${s.settlementId}."
                            },
                        )
                    }
                }
            }

            PublicIpPlatformTab.PUBLIC_SKILLS -> {
                item(key = "pip_skills_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Public Constitutional & UCC Skills (${allSkills.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            allSkills.forEach { skill ->
                                FilterChip(
                                    selected = selectedSkill.skillId == skill.skillId,
                                    onClick = {
                                        selectedSkill = skill
                                        skillInput = skill.defaultInput
                                    },
                                    label = { Text(skill.code) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("chip_pip_skill_${skill.skillId}"),
                                )
                            }
                        }
                    }
                }

                item(key = "pip_skill_runner") {
                    SkillRunnerCard(
                        skill = selectedSkill,
                        input = skillInput,
                        onInputChange = { skillInput = it },
                        onRun = {
                            val receipt = PublicConstitutionalIpExchangeEngine.executePublicSkill(
                                context = context,
                                skillId = selectedSkill.skillId,
                                rawInput = skillInput,
                            )
                            latestReceipt = receipt
                            skillReceipts = PublicConstitutionalIpExchangeEngine.loadSkillReceipts(context)
                            statusBanner = "Executed ${receipt.skillCode} — receipt ${receipt.receiptId}."
                        },
                    )
                }

                latestReceipt?.let { receipt ->
                    item(key = "pip_skill_latest") {
                        SkillReceiptCard(
                            receipt = receipt,
                            isHighlighted = true,
                            onCopy = {
                                onCopyText(
                                    "Skill Receipt ${receipt.receiptId}",
                                    "${receipt.skillCode}: ${receipt.outputText}\nCitation: ${receipt.citation}\nSHA-256: ${receipt.sha256}",
                                )
                                statusBanner = "Copied receipt ${receipt.receiptId}."
                            },
                        )
                    }
                }

                if (skillReceipts.isNotEmpty()) {
                    item(key = "pip_receipts_header") {
                        Text(
                            text = "Persisted Execution Receipts (${skillReceipts.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(skillReceipts, key = { "pip_receipt_${it.receiptId}" }) { receipt ->
                        SkillReceiptCard(
                            receipt = receipt,
                            isHighlighted = false,
                            onCopy = {
                                onCopyText(
                                    "Skill Receipt ${receipt.receiptId}",
                                    "${receipt.skillCode}: ${receipt.outputText}\nCitation: ${receipt.citation}\nSHA-256: ${receipt.sha256}",
                                )
                                statusBanner = "Copied receipt ${receipt.receiptId}."
                            },
                        )
                    }
                }
            }

            PublicIpPlatformTab.OFFICIAL_WEBSITE -> {
                item(key = "pip_website_meta") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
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
                                Icon(
                                    imageVector = Icons.Filled.Public,
                                    contentDescription = "Official public website bundle",
                                    tint = brand.cyan,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = websiteBundle.siteTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Text(
                                text = "Android Build: ${websiteBundle.androidPackageId} · v${websiteBundle.androidVersionLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Zero-JS static HTML5 + JSON + XML + robots.txt generated live from this Android build.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Manifest SHA-256: ${websiteBundle.manifestSha256}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = brand.emerald,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        websiteBundle = PublicConstitutionalIpExchangeEngine.buildOfficialPlatformWebsite(context)
                                        statusBanner = "Rebuilt official website bundle from Android build."
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("btn_pip_build_site"),
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("Rebuild", modifier = Modifier.padding(start = 6.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val content = websiteBundle.contentFor(selectedWebsiteFile)
                                        onCopyText(selectedWebsiteFile.filename, content)
                                        statusBanner = "Copied ${selectedWebsiteFile.filename} (${content.length} chars)."
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("btn_pip_copy_site"),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("Copy", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val content = websiteBundle.contentFor(selectedWebsiteFile)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = selectedWebsiteFile.mimeType
                                        putExtra(Intent.EXTRA_SUBJECT, "ANIKA Official Website — ${selectedWebsiteFile.filename}")
                                        putExtra(Intent.EXTRA_TEXT, content)
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "Export ${selectedWebsiteFile.filename}"),
                                        )
                                    }
                                    statusBanner = "Opened share sheet for ${selectedWebsiteFile.filename}."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_pip_share_site"),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Export / Share ${selectedWebsiteFile.filename}", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }

                item(key = "pip_website_files") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WebsiteBundleFile.entries.forEach { file ->
                            FilterChip(
                                selected = selectedWebsiteFile == file,
                                onClick = { selectedWebsiteFile = file },
                                label = { Text(file.filename) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag(file.tag),
                            )
                        }
                    }
                }

                item(key = "pip_website_preview") {
                    val activeContent = websiteBundle.contentFor(selectedWebsiteFile)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${selectedWebsiteFile.filename} (${activeContent.length} bytes · preview)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = brand.cyan,
                            )
                            Text(
                                text = activeContent.take(3600) +
                                    if (activeContent.length > 3600) "\n\n... [truncated preview — use Copy or Export for full file]" else "",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun OfficialPlatformWebsiteBundle.contentFor(file: WebsiteBundleFile): String = when (file) {
    WebsiteBundleFile.INDEX_HTML -> indexHtml
    WebsiteBundleFile.SKILLS_JSON -> skillsCatalogJson
    WebsiteBundleFile.EXCHANGE_JSON -> exchangeCatalogJson
    WebsiteBundleFile.SITEMAP_XML -> sitemapXml
    WebsiteBundleFile.ROBOTS_TXT -> robotsTxt
}

@Composable
private fun ComplianceCheckboxRow(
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
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .testTag(tag),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun ClearanceReportCard(
    report: IpClearanceReport,
    onCopy: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val accent = if (report.overallCompliant) brand.emerald else MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_pip_clearance_report"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (report.overallCompliant) Icons.Filled.VerifiedUser else Icons.Filled.ErrorOutline,
                        contentDescription = if (report.overallCompliant) "Compliant" else "Action required",
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Public Readiness: ${report.publicReadyScore}/100",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                    )
                }
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("btn_pip_copy_report"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy IP clearance report",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(report.summary, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Estimated Term: ${report.estimatedExpirationYear}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = brand.cyan,
            )
            report.checks.forEach { check ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (check.passed) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                            contentDescription = if (check.passed) "Passed" else "Failed",
                            tint = if (check.passed) brand.emerald else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${check.ruleName} (${check.citation})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                    Text(
                        text = check.guidance,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 22.dp),
                    )
                }
            }
            Text(
                text = "SHA-256: ${report.sha256}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExchangeMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ChainStatusCard(
    status: IpSettlementChainStatus,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (status.isIntact) Icons.Filled.VerifiedUser else Icons.Filled.ErrorOutline,
                    contentDescription = "Settlement chain status",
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
                    .testTag("btn_pip_verify_chain"),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Verify Settlement Chain", modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun PublicListingCard(
    listing: PublicIpListing,
    onSettle: () -> Unit,
    onCopy: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isOpen = listing.status == "OPEN"
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (isOpen) brand.cyan.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${listing.listingId} · ${listing.status}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isOpen) brand.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy listing ${listing.listingId}",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(listing.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(
                text = "${listing.category.label} · ${listing.dealType.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Ask: $${String.format(Locale.US, "%,.2f", listing.askingPriceUsd)} · Royalty: ${listing.royaltyRatePct}% · Fee: ${listing.clearingFeeBps} bps",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = brand.cyan,
            )
            Text(
                text = "${listing.ownerName} · Ref: ${listing.registrationRef}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isOpen) {
                Button(
                    onClick = onSettle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("btn_pip_settle_${listing.listingId}"),
                ) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Execute Exchange Transfer", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun SettlementDocketCard(
    settlement: IpExchangeSettlement,
    onCopy: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = settlement.settlementId,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = brand.emerald,
                )
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy settlement ${settlement.settlementId}",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(settlement.assetTitle, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
            Text(
                text = "Buyer: ${settlement.buyerName} · Gross: $${String.format(Locale.US, "%,.2f", settlement.grossPriceUsd)} · Fee: $${String.format(Locale.US, "%,.2f", settlement.clearingFeeUsd)} · Net: $${String.format(Locale.US, "%,.2f", settlement.netToSellerUsd)}",
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                text = "Authority: ${settlement.governingAuthority}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "SHA-256: ${settlement.settlementSha256}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SkillRunnerCard(
    skill: PublicConstitutionalSkill,
    input: String,
    onInputChange: (String) -> Unit,
    onRun: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "${skill.code} · ${skill.name}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "${skill.domain.label} · ${skill.publicAccessBadge}",
                style = MaterialTheme.typography.labelSmall,
                color = brand.emerald,
            )
            Text(
                text = skill.citation,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = brand.cyan,
            )
            Text(
                text = skill.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                label = { Text("Skill Input") },
                supportingText = { Text(skill.inputHint) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_pip_skill"),
            )
            Button(
                onClick = onRun,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("btn_pip_run_skill"),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Run Public Skill", modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun SkillReceiptCard(
    receipt: PublicSkillReceipt,
    isHighlighted: Boolean,
    onCopy: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isHighlighted) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (isHighlighted) brand.emerald.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${receipt.skillCode} · ${receipt.receiptId}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isHighlighted) brand.emerald else brand.cyan,
                )
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy skill receipt ${receipt.receiptId}",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(receipt.outputText, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Input: ${receipt.inputSummary}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "SHA-256: ${receipt.sha256}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
