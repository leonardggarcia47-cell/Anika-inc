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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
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
import androidx.core.net.toUri
import com.example.permissionsbridge.AiWritePermissionsEngine
import com.example.permissionsbridge.AnikaPermissionsOccPlayContractsEngine
import com.example.permissionsbridge.ChainVerificationSummary
import com.example.permissionsbridge.OccProbeResult
import com.example.permissionsbridge.OccPublicEndpoint
import com.example.permissionsbridge.PaymentPayoutContract
import com.example.permissionsbridge.PayoutPartyLine
import com.example.permissionsbridge.PermissionGrantType
import com.example.permissionsbridge.PlayBridgeAppSpec
import com.example.permissionsbridge.WritingPermissionInput
import com.example.permissionsbridge.WritingPermissionRecord
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

private enum class PopBridgeTab(val label: String, val tag: String) {
    PERMISSIONS("Writing Permissions", "tab_pop_permissions"),
    BASE_IP_CONTRACTS("Base IP & Royalties", "tab_pop_base_ip"),
    WEBSITE_BUILDER("Website Builder", "tab_pop_web_builder"),
    AI_WRITE_PERMS("AI Write Perms", "tab_pop_ai_write"),
    OCC("OCC Connections", "tab_pop_occ"),
    PLAY_BRIDGE("Google Play Bridge", "tab_pop_play"),
    PAYOUT_CONTRACTS("Payout Contracts", "tab_pop_contracts"),
}

@Composable
fun AnikaPermissionsOccPlayContractsSection(
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(PopBridgeTab.PERMISSIONS) }
    var bannerText by remember { mutableStateOf<String?>(null) }

    // 1. Writing Permissions State
    var permTitle by remember { mutableStateOf("ANIKA Animated Episode & Audio Master") }
    var permGrantor by remember { mutableStateOf("Lead Creator / Rights Holder") }
    var permGrantee by remember { mutableStateOf("Anika Incorporated") }
    var permType by remember { mutableStateOf(PermissionGrantType.EXCLUSIVE_COPYRIGHT_LICENSE) }
    var permTerritory by remember { mutableStateOf("Worldwide") }
    var permYears by remember { mutableStateOf("10") }
    var permFee by remember { mutableStateOf("35% net royalty share per Payout Agreement") }
    var permIntent by remember { mutableStateOf(true) }
    var permAssoc by remember { mutableStateOf(true) }
    var permRetrievable by remember { mutableStateOf(true) }
    var permGoodwill by remember { mutableStateOf(true) }
    var permConfidentiality by remember { mutableStateOf(true) }
    var permBaseContract by remember { mutableStateOf("") }
    var permWebsiteDomain by remember { mutableStateOf("") }
    var permFilterMode by remember { mutableStateOf("ALL") } // ALL, IP_PLAY, LEGAL
    var permissions by remember { mutableStateOf(AnikaPermissionsOccPlayContractsEngine.loadWritingPermissions(context)) }
    var permChain by remember { mutableStateOf(AnikaPermissionsOccPlayContractsEngine.verifyPermissionsChain(context)) }

    // 1a. Base Mainnet (8453) IP & Royalty Contracts + Website Builder State
    var baseIpState by remember { mutableStateOf(createInitialBaseIpRoyaltyState(context)) }
    var websiteState by remember { mutableStateOf(createInitialWebsiteBuilderState(context)) }

    // 1b. AI Write Permissions State
    var aiWriteState by remember {
        mutableStateOf(
            AiWritePermsUiState(
                grants = AiWritePermissionsEngine.loadGrants(context),
                auditEvents = AiWritePermissionsEngine.loadAuditEvents(context),
                chainSummary = AiWritePermissionsEngine.verifyAiPermissionsChain(context),
            ),
        )
    }

    // 2. OCC Connections State
    val occEndpoints = AnikaPermissionsOccPlayContractsEngine.occPublicEndpoints
    val occResults = remember { mutableStateMapOf<String, OccProbeResult>() }
    var isProbingOcc by remember { mutableStateOf(false) }
    var occCheckedIds by remember { mutableStateOf(AnikaPermissionsOccPlayContractsEngine.loadOccCheckedIds(context)) }

    // 3. Google Play Bridge State
    var playApps by remember { mutableStateOf(AnikaPermissionsOccPlayContractsEngine.loadPlayBridgeApps(context)) }
    var newAppTitle by remember { mutableStateOf("Anika Studio Companion") }
    var newAppPkg by remember { mutableStateOf("com.aistudio.anikastudio.companion") }
    var newAppCat by remember { mutableStateOf("Entertainment") }
    var newAppRole by remember { mutableStateOf("Partner streaming & royalty tracking companion") }
    var newAppSha by remember { mutableStateOf("") }
    val assetLinksJson = remember(playApps) {
        AnikaPermissionsOccPlayContractsEngine.generateAssetLinksJson(playApps)
    }

    // 4. Multi-Party Payout Contracts State
    var contractTitle by remember { mutableStateOf("Anika Inc. Suite Revenue & Royalty Payout Agreement") }
    var contractGross by remember { mutableStateOf("100000") }
    var selectedPermId by remember { mutableStateOf("") }
    var selectedPlayPkg by remember { mutableStateOf(playApps.firstOrNull()?.packageName.orEmpty()) }
    var parties by remember { mutableStateOf(AnikaPermissionsOccPlayContractsEngine.defaultPayoutParties()) }
    var newPartyName by remember { mutableStateOf("") }
    var newPartyRole by remember { mutableStateOf("Partner / Collaborator") }
    var newPartyBps by remember { mutableStateOf("500") }
    var contracts by remember { mutableStateOf(AnikaPermissionsOccPlayContractsEngine.loadPaymentContracts(context)) }
    var contractChain by remember { mutableStateOf(AnikaPermissionsOccPlayContractsEngine.verifyContractsChain(context)) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("pop_bridge_section"),
    ) {
        item(key = "pop_header") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = "Writing permissions, OCC, Play bridge, and payout contracts",
                            tint = brand.cyan,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = "Permissions, OCC, Play Bridge & Contracts",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = AnikaPermissionsOccPlayContractsEngine.NOTICE,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        bannerText?.let { msg ->
            item(key = "pop_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pop_status_banner"),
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

        item(key = "pop_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PopBridgeTab.entries.forEach { tab ->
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
            PopBridgeTab.PERMISSIONS -> {
                item(key = "pop_perm_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Writing Permission Builder (17 U.S.C. § 204(a) & ESIGN)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("ALL" to "All (${PermissionGrantType.entries.size})", "IP_PLAY" to "IP & Play", "LEGAL" to "Legal Capabilities").forEach { (key, label) ->
                                    FilterChip(
                                        selected = permFilterMode == key,
                                        onClick = { permFilterMode = key },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("chip_pop_perm_filter_${key.lowercase(Locale.US)}"),
                                    )
                                }
                            }
                            val visibleGrantTypes = remember(permFilterMode) {
                                when (permFilterMode) {
                                    "LEGAL" -> PermissionGrantType.entries.filter { it.isLegalCapability }
                                    "IP_PLAY" -> PermissionGrantType.entries.filter { !it.isLegalCapability }
                                    else -> PermissionGrantType.entries
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                visibleGrantTypes.forEach { gt ->
                                    FilterChip(
                                        selected = permType == gt,
                                        onClick = { permType = gt },
                                        label = { Text(gt.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Text(
                                text = permType.primaryCitation,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = brand.cyan,
                            )
                            OutlinedTextField(
                                value = permTitle,
                                onValueChange = { permTitle = it },
                                label = { Text("Protected Work / Asset Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("input_pop_perm_title"),
                            )
                            OutlinedTextField(
                                value = permGrantor,
                                onValueChange = { permGrantor = it },
                                label = { Text("Grantor (Rights Holder)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = permGrantee,
                                onValueChange = { permGrantee = it },
                                label = { Text("Grantee (Authorized Party)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = permTerritory,
                                    onValueChange = { permTerritory = it },
                                    label = { Text("Territory") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f),
                                )
                                OutlinedTextField(
                                    value = permYears,
                                    onValueChange = { permYears = it.filter { c -> c.isDigit() }.take(3) },
                                    label = { Text("Term (Yrs)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(0.8f),
                                )
                            }
                            OutlinedTextField(
                                value = permFee,
                                onValueChange = { permFee = it },
                                label = { Text("Fee / Royalty Consideration Summary") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = permBaseContract,
                                    onValueChange = { permBaseContract = it },
                                    label = { Text("Base 8453 Contract (opt.)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("input_pop_perm_base_contract"),
                                )
                                OutlinedTextField(
                                    value = permWebsiteDomain,
                                    onValueChange = { permWebsiteDomain = it },
                                    label = { Text("Website Domain (opt.)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("input_pop_perm_web_domain"),
                                )
                            }
                            BridgeCheckboxRow("ESIGN Intent to Sign confirmed (15 U.S.C. § 7001)", permIntent) { permIntent = it }
                            BridgeCheckboxRow("Logical association to electronic record confirmed", permAssoc) { permAssoc = it }
                            BridgeCheckboxRow("Retrievable & reproducible by all parties", permRetrievable) { permRetrievable = it }
                            if (permType.requiresGoodwill) {
                                BridgeCheckboxRow("Associated business goodwill included (15 U.S.C. § 1060)", permGoodwill) { permGoodwill = it }
                            }
                            if (permType.requiresConfidentialityReview) {
                                BridgeCheckboxRow("Confidentiality & PII redaction reviewed (Rule 1.6 / FRCP 5.2)", permConfidentiality) { permConfidentiality = it }
                            }
                            Button(
                                onClick = {
                                    val (created, updated) = AnikaPermissionsOccPlayContractsEngine.createWritingPermission(
                                        context = context,
                                        input = WritingPermissionInput(
                                            workTitle = permTitle,
                                            grantorName = permGrantor,
                                            granteeName = permGrantee,
                                            grantType = permType,
                                            territory = permTerritory,
                                            termYears = permYears.toIntOrNull() ?: 5,
                                            feeOrRoyaltySummary = permFee,
                                            hasIntentToSign = permIntent,
                                            hasLogicalAssociation = permAssoc,
                                            isRetrievableByParties = permRetrievable,
                                            includesGoodwill = permGoodwill,
                                            hasConfidentialityReview = permConfidentiality,
                                            linkedBaseContract = permBaseContract,
                                            linkedWebsiteDomain = permWebsiteDomain,
                                        ),
                                    )
                                    permissions = updated
                                    selectedPermId = created.permissionId
                                    permChain = AnikaPermissionsOccPlayContractsEngine.verifyPermissionsChain(context)
                                    bannerText = "Issued ${created.permissionId} and linked to Payout Contracts."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_pop_create_permission"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Generate Written Permission Instrument", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }

                item(key = "pop_perm_chain") {
                    BridgeChainCard(
                        summary = permChain,
                        buttonTag = "btn_pop_verify_perms",
                        buttonLabel = "Verify Permissions Chain",
                        onVerify = {
                            permChain = AnikaPermissionsOccPlayContractsEngine.verifyPermissionsChain(context)
                            bannerText = permChain.message
                        },
                    )
                }

                items(permissions.reversed(), key = { "pop_perm_${it.permissionId}" }) { rec ->
                    PermissionRecordCard(
                        record = rec,
                        onCopy = {
                            onCopyText(rec.permissionId, rec.documentText)
                            bannerText = "Copied written permission ${rec.permissionId}."
                        },
                        onCopyMarkdown = {
                            val md = AnikaPermissionsOccPlayContractsEngine.formatPermissionMarkdown(rec)
                            onCopyText("${rec.permissionId}.md", md)
                            bannerText = "Copied Markdown (.md) instrument for ${rec.permissionId}."
                        },
                        onShare = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Written Permission — ${rec.permissionId}")
                                putExtra(Intent.EXTRA_TEXT, rec.documentText)
                            }
                            runCatching { context.startActivity(Intent.createChooser(share, "Share ${rec.permissionId}")) }
                        },
                    )
                }
            }

            PopBridgeTab.BASE_IP_CONTRACTS -> {
                baseIpRoyaltyItems(
                    state = baseIpState,
                    onStateChange = { baseIpState = it },
                    scope = scope,
                    onCopyText = onCopyText,
                    onBanner = { msg -> bannerText = msg },
                    onSendToWebsiteBuilder = { contractAddr, royaltySummary, permId ->
                        websiteState = websiteState.copy(
                            linkedBaseContract = contractAddr,
                            royaltySummary = royaltySummary,
                            linkedPermissionId = permId.ifBlank { selectedPermId },
                        )
                        selectedTab = PopBridgeTab.WEBSITE_BUILDER
                        bannerText = "Loaded Base 8453 contract into Website Builder."
                    },
                )
            }

            PopBridgeTab.WEBSITE_BUILDER -> {
                websiteBuilderItems(
                    state = websiteState,
                    onStateChange = { websiteState = it },
                    onCopyText = onCopyText,
                    onBanner = { msg -> bannerText = msg },
                )
            }

            PopBridgeTab.AI_WRITE_PERMS -> {
                aiWritePermissionsItems(
                    state = aiWriteState,
                    onStateChange = { aiWriteState = it },
                    onCopyText = onCopyText,
                    onBanner = { msg -> bannerText = msg },
                )
            }

            PopBridgeTab.OCC -> {
                item(key = "pop_occ_disclaimer") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.AccountBalance, contentDescription = "OCC public reference notice", modifier = Modifier.size(20.dp))
                            Text(
                                text = "Read-only public OCC/FFIEC references. Anika Incorporated is an independent private company and is not affiliated with, chartered by, or endorsed by the OCC.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                item(key = "pop_occ_probe_btn") {
                    Button(
                        onClick = {
                            if (isProbingOcc) return@Button
                            isProbingOcc = true
                            scope.launch {
                                occEndpoints.forEach { ep ->
                                    occResults[ep.id] = AnikaPermissionsOccPlayContractsEngine.probeOccEndpoint(ep)
                                }
                                isProbingOcc = false
                                val ok = occResults.values.count { it.isReachable }
                                bannerText = "OCC/FFIEC public probe complete: $ok/${occEndpoints.size} endpoints reachable."
                            }
                        },
                        enabled = !isProbingOcc,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("btn_pop_probe_occ"),
                    ) {
                        if (isProbingOcc) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Icon(Icons.Filled.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = if (isProbingOcc) "Probing Public OCC References…" else "Probe All Public OCC References",
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }

                items(occEndpoints, key = { "pop_occ_${it.id}" }) { ep ->
                    OccEndpointCard(
                        endpoint = ep,
                        result = occResults[ep.id],
                        onProbe = {
                            scope.launch {
                                val r = AnikaPermissionsOccPlayContractsEngine.probeOccEndpoint(ep)
                                occResults[ep.id] = r
                                bannerText = "${ep.name}: ${r.detail}"
                            }
                        },
                        onOpen = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, ep.url.toUri()))
                            }
                        },
                    )
                }

                item(key = "pop_occ_checklist") {
                    val itemsList = AnikaPermissionsOccPlayContractsEngine.occTprmChecklist
                    val scorePct = ((occCheckedIds.intersect(itemsList.map { it.id }.toSet()).size.toDouble() / itemsList.size) * 100).toInt()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "OCC Bulletin 2023-17 TPRM Checklist ($scorePct%)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = brand.cyan,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = {
                                    val report = buildString {
                                        appendLine("Anika Inc. — OCC Bulletin 2023-17 TPRM Readiness ($scorePct%)")
                                        itemsList.forEach { item ->
                                            val done = item.id in occCheckedIds
                                            appendLine("[${if (done) "DONE" else "TODO"}] ${item.stage} — ${item.title} (${item.citation})")
                                        }
                                    }
                                    onCopyText("OCC TPRM Readiness", report)
                                    bannerText = "Copied OCC TPRM checklist summary ($scorePct%)."
                                }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy OCC checklist summary", modifier = Modifier.size(18.dp))
                                }
                            }
                            itemsList.forEach { item ->
                                val checked = item.id in occCheckedIds
                                Column {
                                    BridgeCheckboxRow("${item.stage}: ${item.title}", checked) { nowChecked ->
                                        val next = if (nowChecked) occCheckedIds + item.id else occCheckedIds - item.id
                                        occCheckedIds = next
                                        AnikaPermissionsOccPlayContractsEngine.saveOccCheckedIds(context, next)
                                    }
                                    Text(
                                        text = "${item.description} (${item.citation})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 40.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            PopBridgeTab.PLAY_BRIDGE -> {
                item(key = "pop_play_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Apps, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Register Companion Google Play App Bridge",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                            OutlinedTextField(
                                value = newAppTitle,
                                onValueChange = { newAppTitle = it },
                                label = { Text("Play Store Title (max 30 chars)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = newAppPkg,
                                onValueChange = { newAppPkg = it },
                                label = { Text("Android Package ID (reverse-DNS)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newAppCat,
                                    onValueChange = { newAppCat = it },
                                    label = { Text("Category") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = newAppSha,
                                    onValueChange = { newAppSha = it },
                                    label = { Text("Play SHA-256 (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            OutlinedTextField(
                                value = newAppRole,
                                onValueChange = { newAppRole = it },
                                label = { Text("Bridge Role / Revenue Link") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    val (app, updated) = AnikaPermissionsOccPlayContractsEngine.registerPlayBridgeApp(
                                        context = context,
                                        displayTitle = newAppTitle,
                                        packageName = newAppPkg,
                                        category = newAppCat,
                                        roleSummary = newAppRole,
                                        sha256Fingerprint = newAppSha,
                                    )
                                    playApps = updated
                                    selectedPlayPkg = app.packageName
                                    bannerText = "Added ${app.displayTitle} (${app.packageName}) to Play Bridge & assetlinks.json."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_pop_add_play_app"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Add Bridged Play App Spec", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }

                items(playApps, key = { "pop_app_${it.appId}" }) { app ->
                    PlayBridgeAppCard(
                        app = app,
                        onOpenStore = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, app.playStoreUrl.toUri()))
                            }
                        },
                        onSelectForContract = {
                            selectedPlayPkg = app.packageName
                            selectedTab = PopBridgeTab.PAYOUT_CONTRACTS
                            bannerText = "Selected ${app.packageName} for Payout Contract."
                        },
                    )
                }

                item(key = "pop_assetlinks") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Android App Links: /.well-known/assetlinks.json",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = brand.emerald,
                            )
                            Text(
                                text = "Host this JSON array at https://<yourdomain>/.well-known/assetlinks.json and replace placeholder fingerprints with your Google Play App Signing SHA-256 keys from Play Console.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        onCopyText("assetlinks.json", assetLinksJson)
                                        bannerText = "Copied assetlinks.json for ${playApps.size} bridged apps."
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("btn_pop_copy_assetlinks"),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Copy JSON", modifier = Modifier.padding(start = 6.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/json"
                                            putExtra(Intent.EXTRA_SUBJECT, "Anika Inc. assetlinks.json")
                                            putExtra(Intent.EXTRA_TEXT, assetLinksJson)
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(share, "Export assetlinks.json")) }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("btn_pop_share_assetlinks"),
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Export", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = assetLinksJson.take(2400),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp,
                                    ),
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }

            PopBridgeTab.PAYOUT_CONTRACTS -> {
                item(key = "pop_contract_form") {
                    val totalBps = parties.sumOf { it.shareBps }
                    val balanced = totalBps == 10_000
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (balanced) brand.emerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Multi-Party Payment Agreement & Payout Contract",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            OutlinedTextField(
                                value = contractTitle,
                                onValueChange = { contractTitle = it },
                                label = { Text("Agreement Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = contractGross,
                                onValueChange = { contractGross = it },
                                label = { Text("Gross Pool Amount (USD)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (permissions.isNotEmpty()) {
                                Text("Link Writing Permission", style = MaterialTheme.typography.labelSmall)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    permissions.forEach { p ->
                                        FilterChip(
                                            selected = selectedPermId == p.permissionId,
                                            onClick = { selectedPermId = p.permissionId },
                                            label = { Text(p.permissionId) },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        )
                                    }
                                }
                            }
                            Text("Link Bridged Play App", style = MaterialTheme.typography.labelSmall)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                playApps.forEach { app ->
                                    FilterChip(
                                        selected = selectedPlayPkg == app.packageName,
                                        onClick = { selectedPlayPkg = app.packageName },
                                        label = { Text(app.displayTitle) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Text(
                                text = "Allocation Total: $totalBps / 10,000 bps (${String.format(Locale.US, "%.2f%%", totalBps / 100.0)}) — ${if (balanced) "BALANCED" else "ADJUST TO 10,000 BPS"}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (balanced) brand.emerald else MaterialTheme.colorScheme.error,
                            )
                            parties.forEachIndexed { idx, party ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(party.partyName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                        Text(
                                            "${party.role} · ${party.shareBps} bps (${String.format(Locale.US, "%.2f%%", party.shareBps / 100.0)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (parties.size > 1) {
                                        IconButton(onClick = { parties = parties.filterIndexed { i, _ -> i != idx } }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Remove ${party.partyName}", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = newPartyName,
                                    onValueChange = { newPartyName = it },
                                    label = { Text("Add Party") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.2f),
                                )
                                OutlinedTextField(
                                    value = newPartyBps,
                                    onValueChange = { newPartyBps = it.filter { c -> c.isDigit() }.take(5) },
                                    label = { Text("bps") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(0.6f),
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val bps = newPartyBps.toIntOrNull() ?: 0
                                        if (newPartyName.isNotBlank() && bps > 0) {
                                            parties = parties + PayoutPartyLine(
                                                partyName = newPartyName.trim(),
                                                role = newPartyRole,
                                                shareBps = bps,
                                                paymentRail = "ACH / Direct Deposit",
                                                taxFormHint = "IRS W-9 / W-8BEN",
                                            )
                                            newPartyName = ""
                                        }
                                    },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                ) {
                                    Text("Add Party")
                                }
                                OutlinedButton(
                                    onClick = { parties = AnikaPermissionsOccPlayContractsEngine.defaultPayoutParties() },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                ) {
                                    Text("Reset 100%")
                                }
                            }
                            Button(
                                onClick = {
                                    val (created, updated) = AnikaPermissionsOccPlayContractsEngine.createPaymentPayoutContract(
                                        context = context,
                                        contractTitle = contractTitle,
                                        grossAmountUsd = contractGross.toDoubleOrNull() ?: 0.0,
                                        parties = parties,
                                        linkedPermissionId = selectedPermId,
                                        linkedPlayPackage = selectedPlayPkg,
                                    )
                                    contracts = updated
                                    contractChain = AnikaPermissionsOccPlayContractsEngine.verifyContractsChain(context)
                                    bannerText = "Generated contract ${created.contractId} (${if (created.isBalanced) "100% balanced" else "needs split balancing"})."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_pop_create_contract"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Generate Payment Agreement & Contract", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }

                item(key = "pop_contract_chain") {
                    BridgeChainCard(
                        summary = contractChain,
                        buttonTag = "btn_pop_verify_contracts",
                        buttonLabel = "Verify Contracts Chain",
                        onVerify = {
                            contractChain = AnikaPermissionsOccPlayContractsEngine.verifyContractsChain(context)
                            bannerText = contractChain.message
                        },
                    )
                }

                items(contracts.reversed(), key = { "pop_contract_${it.contractId}" }) { c ->
                    PayoutContractCard(
                        contract = c,
                        onCopy = {
                            onCopyText(c.contractId, c.contractText)
                            bannerText = "Copied contract ${c.contractId}."
                        },
                        onShare = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Payment Agreement — ${c.contractId}")
                                putExtra(Intent.EXTRA_TEXT, c.contractText)
                            }
                            runCatching { context.startActivity(Intent.createChooser(share, "Share ${c.contractId}")) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun BridgeCheckboxRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun BridgeChainCard(
    summary: ChainVerificationSummary,
    buttonTag: String,
    buttonLabel: String,
    onVerify: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val accent = if (summary.isIntact) brand.emerald else MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (summary.isIntact) Icons.Filled.VerifiedUser else Icons.Filled.ErrorOutline,
                    contentDescription = "Chain integrity status",
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(summary.message, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = accent)
            }
            Text(
                text = "Head: ${summary.headHash}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onVerify,
                modifier = Modifier.minimumInteractiveComponentSize().testTag(buttonTag),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(buttonLabel, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun PermissionRecordCard(
    record: WritingPermissionRecord,
    onCopy: () -> Unit,
    onCopyMarkdown: () -> Unit,
    onShare: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val accent = if (record.statutoryCompliant) brand.emerald else MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${record.permissionId} · ${record.grantType.label}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent, modifier = Modifier.weight(1f))
                Row {
                    IconButton(onClick = onCopy) { Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${record.permissionId}", modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = onCopyMarkdown) { Icon(Icons.Filled.Description, contentDescription = "Copy ${record.permissionId} as Markdown", modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = "Share ${record.permissionId}", modifier = Modifier.size(18.dp)) }
                }
            }
            Text("${record.workTitle} (${record.grantorName} → ${record.granteeName})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
            if (record.linkedBaseContract.isNotBlank() || record.linkedWebsiteDomain.isNotBlank()) {
                val links = listOfNotNull(
                    record.linkedBaseContract.takeIf { it.isNotBlank() }?.let { "Base: ${it.take(12)}…" },
                    record.linkedWebsiteDomain.takeIf { it.isNotBlank() }?.let { "Web: $it" },
                ).joinToString(" · ")
                Text(links, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.cyan)
            }
            Text(record.complianceNotes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("SHA-256: ${record.recordSha256}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun OccEndpointCard(
    endpoint: OccPublicEndpoint,
    result: OccProbeResult?,
    onProbe: () -> Unit,
    onOpen: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (result?.isReachable == true) brand.emerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(endpoint.citation, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
            Text(endpoint.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(endpoint.purpose, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onProbe, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Probe") }
                OutlinedButton(onClick = onOpen, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Open Public Page", modifier = Modifier.padding(start = 6.dp))
                }
            }
            result?.let { r ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (r.isReachable) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                        contentDescription = if (r.isReachable) "Reachable" else "Unreachable",
                        tint = if (r.isReachable) brand.emerald else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(r.detail, style = MaterialTheme.typography.labelSmall, color = if (r.isReachable) brand.emerald else MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun PlayBridgeAppCard(
    app: PlayBridgeAppSpec,
    onOpenStore: () -> Unit,
    onSelectForContract: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val validation = remember(app) { AnikaPermissionsOccPlayContractsEngine.validatePlayBridgeApp(app) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${app.displayTitle} · Readiness ${validation.readyScore}%",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (validation.readyScore == 100) brand.emerald else brand.cyan,
            )
            Text(app.packageName, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
            Text("${app.category} · v${app.versionName} · targetSdk ${app.targetSdk}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(app.roleSummary, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSelectForContract, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Text("Use in Contract")
                }
                OutlinedButton(onClick = onOpenStore, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Play URL", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun PayoutContractCard(
    contract: PaymentPayoutContract,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val accent = if (contract.isBalanced) brand.emerald else MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${contract.contractId} · $${String.format(Locale.US, "%,.2f", contract.grossAmountUsd)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.weight(1f),
                )
                Row {
                    IconButton(onClick = onCopy) { Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${contract.contractId}", modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = "Share ${contract.contractId}", modifier = Modifier.size(18.dp)) }
                }
            }
            Text(contract.contractTitle, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
            contract.payouts.forEach { line ->
                Text(
                    text = String.format(Locale.US, "• %s: %.2f%% = $%,.2f (%s)", line.partyName, line.sharePct, line.payoutUsd, line.paymentRail),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Text("SHA-256: ${contract.contractSha256}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
