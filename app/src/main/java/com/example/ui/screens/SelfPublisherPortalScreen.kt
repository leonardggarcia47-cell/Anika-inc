package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AnikaPartnershipTemplates
import com.example.data.model.AnikaSeedData
import com.example.data.model.PartnershipAgreement
import com.example.data.model.TradingSkill
import com.example.ui.CoinbaseInfraUiState
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.AnikaWebPortalBuilder
import com.example.wallet.ArchitectureLayerSpec
import com.example.wallet.OwnershipPillarSpec
import com.example.wallet.SelfPublisherBundleReport
import com.example.wallet.SelfPublisherConfig
import com.example.wallet.SelfPublisherEngine
import java.text.NumberFormat
import java.util.Locale

enum class SelfPublisherPortalTab(val label: String, val testTag: String) {
    OVERVIEW("Overview", "portal_tab_overview"),
    ARCHITECTURE("Architecture", "portal_tab_arch"),
    AGENT_PLATFORM("Agent platform", "portal_tab_agent"),
    PROPOSALS("Proposals", "portal_tab_proposals"),
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SelfPublisherPortalScreen(
    operatorName: String,
    ensName: String = AnikaSeedData.profile.ensName,
    walletAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    publisherConfig: SelfPublisherConfig = SelfPublisherConfig(),
    publisherAttestationHex: String? = null,
    isAttestingPublisher: Boolean = false,
    coinbaseInfraState: CoinbaseInfraUiState = CoinbaseInfraUiState(),
    ethPriceUsd: Double? = null,
    agreements: List<PartnershipAgreement> = emptyList(),
    skills: List<TradingSkill> = emptyList(),
    onRefreshCoinbaseInfra: () -> Unit = {},
    onAttestCharter: (String) -> Unit = {},
    onOpenUrl: (String) -> Unit = {},
    onCopyText: (String, String) -> Unit = { _, _ -> },
    onNotifyMessage: (String) -> Unit = {},
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = SelfPublisherPortalTab.entries
    val activeTab = tabs[selectedTabIndex]

    val activeWallet = walletAddress.ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
    val bundleReport = remember(
        context,
        publisherConfig,
        agreements,
        skills,
        activeWallet,
        publisherAttestationHex,
    ) {
        SelfPublisherEngine.buildBundleReport(
            context = context,
            config = publisherConfig,
            agreements = agreements,
            skills = skills,
            walletAddress = activeWallet,
            attestationSignatureHex = publisherAttestationHex,
        )
    }
    val portalHtml = remember(
        operatorName,
        ensName,
        activeWallet,
        coinbaseInfraState.snapshot,
        ethPriceUsd,
        agreements,
        skills,
        publisherConfig,
        bundleReport,
    ) {
        AnikaWebPortalBuilder.buildPortalHtml(
            operatorName = operatorName.ifBlank { AnikaSeedData.profile.creatorName },
            ensName = ensName,
            walletAddress = activeWallet,
            coinbaseInfra = coinbaseInfraState.snapshot,
            ethPriceUsd = ethPriceUsd,
            agreements = agreements,
            skills = skills,
            publisherConfig = publisherConfig,
            bundleReport = bundleReport,
        )
    }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(portalHtml.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { onNotifyMessage("Exported ANIKA-NEXUS-PORTAL.html") },
                onFailure = { onNotifyMessage("HTML export failed: ${it.localizedMessage}") },
            )
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bundleReport.manifestJson.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { onNotifyMessage("Exported ANIKA-PUBLISHER-CHARTER.json") },
                onFailure = { onNotifyMessage("JSON export failed: ${it.localizedMessage}") },
            )
        }
    }

    val effectiveProposals = remember(agreements) {
        agreements.ifEmpty { AnikaPartnershipTemplates.defaultDrafts("operator") }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("self_publisher_portal_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (onNavigateBack != null) {
                            IconButton(
                                onClick = onNavigateBack,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("portal_back_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "ANIKA INC",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.amber,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "SELF-PUBLISHER PORTAL",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    val isLive = coinbaseInfraState.snapshot != null
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isLive) brand.emeraldContainer else brand.amberContainer,
                        border = BorderStroke(1.dp, if (isLive) brand.emerald else brand.amber),
                    ) {
                        Text(
                            text = if (isLive) "LIVE TELEMETRY" else "NOT LIVE · SNAPSHOT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isLive) brand.emerald else brand.amber,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("portal_telemetry_status_badge"),
                        )
                    }
                }

                PrimaryScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    edgePadding = 0.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    tabs.forEachIndexed { index, tab ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = {
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag(tab.testTag),
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("portal_lazy_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "portal_hero_identity") {
                PortalHeroIdentityCard(
                    operatorName = operatorName.ifBlank { publisherConfig.founderName },
                    ensName = ensName,
                    walletAddress = activeWallet,
                    config = publisherConfig,
                    bundleReport = bundleReport,
                    attestationSignatureHex = publisherAttestationHex,
                    onCopyText = onCopyText,
                    onOpenUrl = onOpenUrl,
                    onSaveHtml = { exportHtmlLauncher.launch("ANIKA-NEXUS-PORTAL.html") },
                    onSaveJson = { exportJsonLauncher.launch("ANIKA-PUBLISHER-CHARTER.json") },
                )
            }

            when (activeTab) {
                SelfPublisherPortalTab.OVERVIEW -> {
                    item(key = "overview_market_snapshot") {
                        PortalMarketSnapshotSection(
                            coinbaseInfraState = coinbaseInfraState,
                            ethPriceUsd = ethPriceUsd,
                            onRefresh = onRefreshCoinbaseInfra,
                        )
                    }
                    item(key = "overview_pillars_header") {
                        PortalSectionHeader(
                            title = "Ownership & partnership architecture",
                            badgeText = "5 PILLARS / 100% ALLOCATION",
                            accentIsEmerald = true,
                        )
                    }
                    itemsIndexed(
                        items = SelfPublisherEngine.ownershipPillars,
                        key = { _, p -> "ov_${p.key}" },
                    ) { idx, pillar ->
                        OwnershipPillarCard(
                            index = idx + 1,
                            pillar = pillar,
                        )
                    }
                    item(key = "overview_quick_links") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { selectedTabIndex = SelfPublisherPortalTab.AGENT_PLATFORM.ordinal },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("portal_jump_agent_btn"),
                            ) {
                                Text("Agent Platform (${SelfPublisherEngine.architectureLayers.size})")
                            }
                            OutlinedButton(
                                onClick = { selectedTabIndex = SelfPublisherPortalTab.PROPOSALS.ordinal },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("portal_jump_proposals_btn"),
                            ) {
                                Text("Proposals (${effectiveProposals.size})")
                            }
                        }
                    }
                }

                SelfPublisherPortalTab.ARCHITECTURE -> {
                    item(key = "arch_header") {
                        PortalSectionHeader(
                            title = "Ownership & partnership architecture",
                            badgeText = "5 PILLARS / 100% ALLOCATION",
                            accentIsEmerald = true,
                        )
                    }
                    itemsIndexed(
                        items = SelfPublisherEngine.ownershipPillars,
                        key = { _, p -> "arch_${p.key}" },
                    ) { idx, pillar ->
                        OwnershipPillarCard(
                            index = idx + 1,
                            pillar = pillar,
                        )
                    }
                    item(key = "arch_actions") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_arch_panel"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onCopyText("Anika Ownership Charter", bundleReport.ownershipCharterText)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("portal_copy_charter_btn"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Full Ownership Charter")
                            }
                            OutlinedButton(
                                onClick = {
                                    onCopyText("Anika Standalone Build Kit", bundleReport.standaloneGradleSnippet)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("portal_copy_gradle_kit_btn"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Standalone Keytool & Gradle Kit")
                            }
                        }
                    }
                }

                SelfPublisherPortalTab.AGENT_PLATFORM -> {
                    item(key = "agent_spec_header") {
                        PortalSectionHeader(
                            title = "Agent-tool platform vs. standard chatbox",
                            badgeText = "PUBLISHED PLATFORM SPEC",
                            accentIsEmerald = false,
                        )
                    }
                    items(
                        items = SelfPublisherEngine.architectureLayers,
                        key = { it.layerName },
                    ) { layer ->
                        AgentComparisonLayerCard(layer = layer)
                    }
                    item(key = "agent_skills_header") {
                        PortalSectionHeader(
                            title = "Gen-5 Coinbase trading skills",
                            badgeText = "${skills.size} PUBLISHED SKILLS",
                            accentIsEmerald = true,
                        )
                    }
                    if (skills.isEmpty()) {
                        item(key = "agent_skills_empty") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, brand.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("portal_skills_empty_card"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "No trading skills synced yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Generate a Gen-5 skill in Gen-5 Cloud from live Coinbase telemetry to convey autonomous rules to your mobile AgentWallet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = skills,
                            key = { it.id },
                        ) { skill ->
                            PortalSkillCard(skill = skill)
                        }
                    }
                }

                SelfPublisherPortalTab.PROPOSALS -> {
                    item(key = "proposals_header") {
                        PortalSectionHeader(
                            title = "Partnership & royalty proposals",
                            badgeText = "SELF-ATTESTED / EIP-191",
                            accentIsEmerald = false,
                        )
                    }
                    item(key = "proposals_disclaimer") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = brand.amberContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("portal_proposals_disclaimer"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = "Proposal Disclaimer",
                                    tint = brand.amber,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Publisher-submitted proposals; not independently verified agreements or endorsements. Platform capabilities above describe the supplied specification, not connected services.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    item(key = "proposals_attest_action") {
                        Button(
                            onClick = { onAttestCharter(bundleReport.charterSha256Digest) },
                            enabled = !isAttestingPublisher,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("portal_attest_charter_btn"),
                        ) {
                            if (isAttestingPublisher) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Self-Attest & Lock Charter SHA-256")
                        }
                    }
                    items(
                        items = effectiveProposals,
                        key = { it.id },
                    ) { agreement ->
                        ProposalAgreementCard(agreement = agreement)
                    }
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortalHeroIdentityCard(
    operatorName: String,
    ensName: String,
    walletAddress: String,
    config: SelfPublisherConfig,
    bundleReport: SelfPublisherBundleReport,
    attestationSignatureHex: String?,
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onSaveHtml: () -> Unit,
    onSaveJson: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.5.dp, brand.amber.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portal_hero_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "ANIKA SELF-PUBLISHER / NEXUS AUTONOMOUS",
                style = MaterialTheme.typography.labelSmall,
                color = brand.emerald,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "NEXUS ENGINE",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "$operatorName / Independent owner & publisher",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PortalTagChip("INDEPENDENT RELEASE", brand.emerald, brand.emeraldContainer)
                PortalTagChip("BASE MAINNET 8453", brand.cyan, brand.cyanContainer)
                PortalTagChip("4-TOOL AGENT PLATFORM", brand.violet, brand.violetContainer)
                PortalTagChip("CREDENTIAL: ${config.publisherCredentialId}", brand.amber, brand.amberContainer)
                PortalTagChip("KEY ALIAS: ${config.keyAlias}", brand.amber, brand.amberContainer)
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$ensName · Base L2 Treasury",
                                style = MaterialTheme.typography.labelMedium,
                                color = brand.cyan,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = walletAddress,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = { onCopyText("Treasury Wallet Address", walletAddress) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("portal_copy_wallet_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy Treasury Wallet Address",
                                tint = brand.cyan,
                            )
                        }
                    }
                    Text(
                        text = "Charter SHA-256: ${bundleReport.charterSha256Digest}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = brand.emerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Host APK Cert SHA-256: ${bundleReport.apkSigningSha256}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!attestationSignatureHex.isNullOrBlank()) {
                        Text(
                            text = "Attestation: ${attestationSignatureHex.take(36)}…",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = brand.emerald,
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onOpenUrl("https://basescan.org/address/$walletAddress") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("portal_basescan_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("BaseScan Explorer")
                }
                OutlinedButton(
                    onClick = { onOpenUrl("https://www.coinbase.com/price/ethereum") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("portal_coinbase_eth_btn"),
                ) {
                    Text("Coinbase ETH Market")
                }
                OutlinedButton(
                    onClick = { onOpenUrl("https://basescan.org/address/${AnikaSeedData.ANIKA_TOKEN_ADDRESS}") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("portal_anika_token_btn"),
                ) {
                    Text("\$ANIKA Token Contract")
                }
                OutlinedButton(
                    onClick = onSaveHtml,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("portal_save_html_btn"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save HTML")
                }
                OutlinedButton(
                    onClick = onSaveJson,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("portal_save_json_btn"),
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Charter JSON")
                }
            }
        }
    }
}

@Composable
private fun PortalTagChip(
    text: String,
    fg: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun PortalSectionHeader(
    title: String,
    badgeText: String,
    accentIsEmerald: Boolean,
) {
    val brand = LocalAnikaBrandColors.current
    val fg = if (accentIsEmerald) brand.emerald else brand.amber
    val bg = if (accentIsEmerald) brand.emeraldContainer else brand.amberContainer
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.uppercase(Locale.US),
            style = MaterialTheme.typography.labelLarge,
            color = brand.amber,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = bg,
            border = BorderStroke(1.dp, fg.copy(alpha = 0.5f)),
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun PortalMarketSnapshotSection(
    coinbaseInfraState: CoinbaseInfraUiState,
    ethPriceUsd: Double?,
    onRefresh: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val snapshot = coinbaseInfraState.snapshot
    val isLive = snapshot != null
    val ethSpot = snapshot?.ethQuote?.spotUsd ?: ethPriceUsd ?: 0.0
    val btcSpot = snapshot?.btcSpotUsd ?: 0.0
    val solSpot = snapshot?.solSpotUsd ?: 0.0
    val blockNum = snapshot?.baseBlockNumber ?: 0L
    val gasGwei = snapshot?.baseGasGwei ?: 0.006
    val quoteSubtitle = if (isLive) "USD / LIVE SPOT QUOTE" else "USD / PUBLISHED SPOT QUOTE"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portal_overview_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MARKET SNAPSHOT",
                    style = MaterialTheme.typography.labelLarge,
                    color = brand.amber,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (snapshot != null) {
                        "LIVE · ${snapshot.fetchedAtUtc}"
                    } else {
                        "NOT LIVE · Published Snapshot"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isLive) brand.emerald else brand.amber,
                )
            }
            OutlinedButton(
                onClick = onRefresh,
                enabled = !coinbaseInfraState.isLoading,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("portal_refresh_market_btn"),
            ) {
                if (coinbaseInfraState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("Refresh")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MarketMetricBox(
                label = "Ξ COINBASE ETH-USD",
                value = if (ethSpot > 0.0) String.format(Locale.US, "$%,.2f", ethSpot) else "Sync Pending",
                subtitle = quoteSubtitle,
                modifier = Modifier.weight(1f),
            )
            MarketMetricBox(
                label = "₿ COINBASE BTC-USD",
                value = if (btcSpot > 0.0) String.format(Locale.US, "$%,.2f", btcSpot) else "Sync Pending",
                subtitle = quoteSubtitle,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MarketMetricBox(
                label = "◎ COINBASE SOL-USD",
                value = if (solSpot > 0.0) String.format(Locale.US, "$%,.2f", solSpot) else "Sync Pending",
                subtitle = quoteSubtitle,
                modifier = Modifier.weight(1f),
            )
            val blockFormatted = if (blockNum > 0L) {
                "#${NumberFormat.getIntegerInstance(Locale.US).format(blockNum)}"
            } else {
                "Sync Pending"
            }
            MarketMetricBox(
                label = "BASE L2 BLOCK & GAS",
                value = blockFormatted,
                subtitle = String.format(Locale.US, "%.3f gwei · BASE MAINNET", gasGwei),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MarketMetricBox(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                fontWeight = FontWeight.ExtraBold,
                color = brand.emerald,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OwnershipPillarCard(
    index: Int,
    pillar: OwnershipPillarSpec,
) {
    val brand = LocalAnikaBrandColors.current
    val isOwner = pillar.key == "ANIKA_CORE"
    val accent = if (isOwner) brand.emerald else brand.amber
    val numLabel = String.format(Locale.US, "%02d", index)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portal_pillar_${pillar.key.lowercase(Locale.US)}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = brand.amberContainer,
                    ) {
                        Text(
                            text = numLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = brand.amber,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = pillar.partnerTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isOwner) brand.emeraldContainer else brand.amberContainer,
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f%%", pillar.royaltyPercent),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = "Ownership: ${pillar.ownershipRetention}",
                style = MaterialTheme.typography.labelMedium,
                color = brand.cyan,
            )
            Text(
                text = pillar.technicalScope,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Settlement Rail: ${pillar.settlementRail}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AgentComparisonLayerCard(layer: ArchitectureLayerSpec) {
    val brand = LocalAnikaBrandColors.current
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
            Text(
                text = layer.layerName,
                style = MaterialTheme.typography.titleSmall,
                color = brand.cyan,
                fontWeight = FontWeight.Bold,
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "STANDARD CHATBOX",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = layer.standardChatbot,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = brand.emeraldContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "ANIKA AGENT PLATFORM",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = layer.anikaAgentPlatform,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun PortalSkillCard(skill: TradingSkill) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = skill.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                PortalTagChip(
                    text = if (skill.conveyedToPhone) "CONVEYED TO PHONE" else skill.riskLevel,
                    fg = brand.emerald,
                    bg = brand.emeraldContainer,
                )
            }
            Text(
                text = "Pair: ${skill.pair} • Cap: $${String.format(Locale.US, "%.0f", skill.maxTradeUsd)} • Slippage: ${skill.maxSlippageBps} bps",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = brand.cyan,
            )
            Text(
                text = skill.strategySummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Coinbase Trigger: ${skill.coinbaseTriggerRule}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Base L2 Condition: ${skill.baseChainCondition}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProposalAgreementCard(agreement: PartnershipAgreement) {
    val brand = LocalAnikaBrandColors.current
    val isSelfAttested = agreement.status.contains("ATTESTED", ignoreCase = true)
    val accent = if (isSelfAttested) brand.emerald else brand.amber
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portal_proposal_${agreement.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = agreement.partnerName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isSelfAttested) brand.emeraldContainer else brand.amberContainer,
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f%% ROYALTY", agreement.royaltyPercent),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = "Status: ${agreement.status} • Beneficiary: ${agreement.beneficiary}",
                style = MaterialTheme.typography.labelSmall,
                color = brand.cyan,
            )
            Text(
                text = agreement.servicesGranted,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Rail: ${agreement.settlementRail}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (agreement.selfSignatureHex.isNotBlank()) {
                Text(
                    text = "EIP-191 Self-Attestation: ${agreement.selfSignatureHex.take(28)}…",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = brand.emerald,
                )
            }
        }
    }
}
