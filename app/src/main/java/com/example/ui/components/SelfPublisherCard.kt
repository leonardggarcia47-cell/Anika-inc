package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.SelfPublisherBundleReport
import com.example.wallet.SelfPublisherConfig
import com.example.wallet.SelfPublisherEngine
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelfPublisherCard(
    config: SelfPublisherConfig,
    bundleReport: SelfPublisherBundleReport,
    portalHtml: String,
    attestationSignatureHex: String?,
    linkedWalletAddress: String?,
    isCloudSignedIn: Boolean,
    isAttesting: Boolean,
    onUpdateConfig: (SelfPublisherConfig) -> Unit,
    onAttestCharter: (String) -> Unit,
    onSyncMasterCharterToCloud: (String) -> Unit,
    onNotifyMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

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

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(portalHtml.toByteArray(Charsets.UTF_8))
                }
            }.fold(
                onSuccess = { onNotifyMessage("Exported ANIKA-SELF-PUBLISHED-PORTAL.html") },
                onFailure = { onNotifyMessage("HTML export failed: ${it.localizedMessage}") },
            )
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("self_publisher_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brand.amberContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Publish,
                        contentDescription = "Autonomous Self-Publisher",
                        tint = brand.amber,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "INDEPENDENT DISTRIBUTION • NON-STUDIO CREDENTIALS",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.amber,
                    )
                    Text(
                        text = "Anika Self-Publisher & Ownership Charter",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Text(
                text = "Publish standalone bundles outside Google AI Studio using your own partnership credentials, live APK signing certificate SHA-256, and verified ownership architecture.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Publish,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Credentials") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pub_tab_credentials"),
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Ownership") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pub_tab_ownership"),
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Hub,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Agent Arch") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pub_tab_architecture"),
                )
            }

            HorizontalDivider(color = brand.cardBorder)

            when (selectedTab) {
                0 -> CredentialsAndPublishPanel(
                    config = config,
                    bundleReport = bundleReport,
                    attestationSignatureHex = attestationSignatureHex,
                    linkedWalletAddress = linkedWalletAddress,
                    isCloudSignedIn = isCloudSignedIn,
                    isAttesting = isAttesting,
                    onUpdateConfig = onUpdateConfig,
                    onAttestCharter = { onAttestCharter(bundleReport.charterSha256Digest) },
                    onExportJson = { exportJsonLauncher.launch("ANIKA-PUBLISHER-CHARTER.json") },
                    onExportHtml = { exportHtmlLauncher.launch("ANIKA-SELF-PUBLISHED-PORTAL.html") },
                    onCopyGradleKit = {
                        copyToClipboard(context, "Anika Standalone Build Kit", bundleReport.standaloneGradleSnippet)
                        onNotifyMessage("Copied standalone keytool/Gradle self-publish kit")
                    },
                    onSyncMasterCharter = { onSyncMasterCharterToCloud(bundleReport.charterSha256Digest) },
                )

                1 -> OwnershipCharterPanel(
                    charterText = bundleReport.ownershipCharterText,
                    onCopyCharter = {
                        copyToClipboard(context, "Anika Ownership Charter", bundleReport.ownershipCharterText)
                        onNotifyMessage("Copied full partnership ownership charter")
                    },
                )

                else -> AgentArchitectureComparisonPanel()
            }
        }
    }
}

@Composable
private fun CredentialsAndPublishPanel(
    config: SelfPublisherConfig,
    bundleReport: SelfPublisherBundleReport,
    attestationSignatureHex: String?,
    linkedWalletAddress: String?,
    isCloudSignedIn: Boolean,
    isAttesting: Boolean,
    onUpdateConfig: (SelfPublisherConfig) -> Unit,
    onAttestCharter: () -> Unit,
    onExportJson: () -> Unit,
    onExportHtml: () -> Unit,
    onCopyGradleKit: () -> Unit,
    onSyncMasterCharter: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "LIVE SIGNING & DIGEST PROVENANCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.cyan,
                )
                Text(
                    text = "Studio Host App ID: ${bundleReport.hostApplicationId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Host APK Cert SHA-256: ${bundleReport.apkSigningSha256}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("apk_signing_sha256_text"),
                )
                Text(
                    text = "Charter SHA-256: ${bundleReport.charterSha256Digest}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = brand.emerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("publisher_charter_digest_text"),
                )
                if (!attestationSignatureHex.isNullOrBlank()) {
                    Text(
                        text = "EIP-191 Signed Proof: ${attestationSignatureHex.take(30)}…",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                        modifier = Modifier.testTag("publisher_eip191_sig_text"),
                    )
                }
            }
        }

        OutlinedTextField(
            value = config.publisherCredentialId,
            onValueChange = { onUpdateConfig(config.copy(publisherCredentialId = it)) },
            label = { Text("Partnership Publisher Credential ID") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("publisher_cred_id_input"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = config.independentBundleId,
                onValueChange = { onUpdateConfig(config.copy(independentBundleId = it)) },
                label = { Text("Target Package ID") },
                singleLine = true,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("publisher_bundle_id_input"),
            )
            OutlinedTextField(
                value = config.keyAlias,
                onValueChange = { onUpdateConfig(config.copy(keyAlias = it)) },
                label = { Text("Key Alias") },
                singleLine = true,
                modifier = Modifier
                    .weight(0.8f)
                    .testTag("publisher_key_alias_input"),
            )
        }

        OutlinedTextField(
            value = config.independentDomain,
            onValueChange = { onUpdateConfig(config.copy(independentDomain = it)) },
            label = { Text("Self-Hosted Domain / ENS Endpoint") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("publisher_domain_input"),
        )

        Button(
            onClick = onAttestCharter,
            enabled = !isAttesting,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("attest_publisher_charter_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                if (!linkedWalletAddress.isNullOrBlank()) {
                    "Sign Charter with Linked Coinbase Wallet (EIP-191)"
                } else {
                    "Lock Credential Charter SHA-256 Digest"
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onExportJson,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("export_publisher_json_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Charter JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onExportHtml,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("export_publisher_html_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Standalone HTML", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        OutlinedButton(
            onClick = onCopyGradleKit,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("copy_gradle_kit_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Copy Standalone Keytool & Gradle Release Kit")
        }

        if (isCloudSignedIn) {
            Button(
                onClick = onSyncMasterCharter,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("sync_master_charter_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudUpload,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sync Master Ownership Charter to Firestore")
            }
        }
    }
}

@Composable
private fun OwnershipCharterPanel(
    charterText: String,
    onCopyCharter: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ownership_charter_pillars"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Structural ownership map defining 100% creator control by Leonard Garcia & Anika Incorporated, and how each partner infrastructure pillar receives metered royalties on Base L2 (8453):",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SelfPublisherEngine.ownershipPillars.forEach { pillar ->
            val isOwner = pillar.key == "ANIKA_CORE"
            val accent = if (isOwner) brand.emerald else brand.amber
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = pillar.partnerTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isOwner) brand.emeraldContainer else brand.amberContainer,
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f%%", pillar.royaltyPercent),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Text(
                        text = "Ownership: ${pillar.ownershipRetention}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                    Text(
                        text = pillar.technicalScope,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Rail: ${pillar.settlementRail}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onCopyCharter,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("copy_ownership_charter_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Copy Full Ownership Charter (${charterText.length} chars)")
        }
    }
}

@Composable
private fun AgentArchitectureComparisonPanel() {
    val brand = LocalAnikaBrandColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agent_architecture_map"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Why Anika runs as an autonomous, tool-equipped platform separate from a standard chat box:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SelfPublisherEngine.architectureLayers.forEach { layer ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = layer.layerName,
                        style = MaterialTheme.typography.titleSmall,
                        color = brand.cyan,
                    )
                    Text(
                        text = "Standard Chatbox: ${layer.standardChatbot}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Anika Platform: ${layer.anikaAgentPlatform}",
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.emerald,
                    )
                }
            }
        }
    }
}
