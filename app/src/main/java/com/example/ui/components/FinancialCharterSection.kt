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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.sp
import com.example.charter.CharterChainVerification
import com.example.charter.FinancialCharterEngine
import com.example.charter.FinancialCharterPacket
import com.example.charter.GoogleCloudIntegrationTier
import com.example.charter.InstitutionCharterType
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

private enum class CharterTab(val label: String, val tag: String) {
    CHARTER_SETUP("Charter & Capital", "tab_charter_setup"),
    CLOUD_INTEGRATION("Google Cloud & AI", "tab_charter_cloud"),
    AUDIT_LEDGER("Cryptographic Ledger", "tab_charter_ledger"),
}

@Composable
fun FinancialCharterSection(
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(CharterTab.CHARTER_SETUP) }
    var bannerText by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    var packets by remember { mutableStateOf(FinancialCharterEngine.loadCharterPackets(context)) }
    var chainVerification by remember { mutableStateOf(FinancialCharterEngine.verifyCharterChain(context)) }

    // Form State
    var institutionNameInput by remember { mutableStateOf("ANIKA Federal Depository Trust N.A.") }
    var capitalInput by remember { mutableStateOf("50000000") }
    var selectedCharterType by remember { mutableStateOf(InstitutionCharterType.OCC_NATIONAL_BANK) }
    var selectedGcpTier by remember { mutableStateOf(GoogleCloudIntegrationTier.ENTERPRISE_HIGH_AVAILABILITY) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("financial_charter_section"),
    ) {
        item(key = "fcs_header") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(24.dp))
                        Text(
                            "Financial Institution Charter & Operations Studio",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = FinancialCharterEngine.NOTICE,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        bannerText?.let { msg ->
            item(key = "fcs_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth().testTag("fcs_status_banner"),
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

        item(key = "fcs_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CharterTab.entries.forEach { tab ->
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
            CharterTab.CHARTER_SETUP -> {
                item(key = "fcs_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("New Institution Charter & Capitalization Setup", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(
                                value = institutionNameInput,
                                onValueChange = { institutionNameInput = it },
                                label = { Text("Proposed Institution Name") },
                                modifier = Modifier.fillMaxWidth().testTag("input_fcs_name"),
                            )
                            Text("Charter Classification", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = brand.cyan))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                InstitutionCharterType.entries.forEach { type ->
                                    FilterChip(
                                        selected = selectedCharterType == type,
                                        onClick = { selectedCharterType = type },
                                        label = { Text(type.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = capitalInput,
                                onValueChange = { capitalInput = it },
                                label = { Text("Proposed Initial Capital ($)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth().testTag("input_fcs_capital"),
                            )

                            Button(
                                onClick = {
                                    scope.launch {
                                        isSubmitting = true
                                        val cap = capitalInput.toDoubleOrNull() ?: selectedCharterType.minInitialCapitalUsd
                                        val (packet, updated) = FinancialCharterEngine.submitAndEvaluateCharter(
                                            context = context,
                                            institutionName = institutionNameInput.trim().ifEmpty { "ANIKA Bank N.A." },
                                            charterType = selectedCharterType,
                                            proposedCapitalUsd = cap,
                                            gcpTier = selectedGcpTier,
                                        )
                                        packets = updated
                                        chainVerification = FinancialCharterEngine.verifyCharterChain(context)
                                        isSubmitting = false
                                        bannerText = "Submitted charter packet ${packet.packetId} for ${packet.institutionName}."
                                    }
                                },
                                enabled = !isSubmitting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_submit_charter"),
                            ) {
                                Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isSubmitting) "Evaluating Regulatory & AI Compliance..." else "Submit & Evaluate Charter Application")
                            }
                        }
                    }
                }
            }

            CharterTab.CLOUD_INTEGRATION -> {
                item(key = "fcs_cloud_card") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.CloudDone, contentDescription = null, tint = brand.cyan)
                                Text("Google Cloud & Firebase AI Integration Architecture", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                GoogleCloudIntegrationTier.entries.forEach { tier ->
                                    FilterChip(
                                        selected = selectedGcpTier == tier,
                                        onClick = { selectedGcpTier = tier },
                                        label = { Text(tier.label) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Selected Tier: ${selectedGcpTier.label}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = brand.emerald))
                                    Text("GCP Services: ${selectedGcpTier.gcpServices}", style = MaterialTheme.typography.bodySmall)
                                    Text("Security Standards: ${selectedGcpTier.securityStandard}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                                }
                            }
                        }
                    }
                }
            }

            CharterTab.AUDIT_LEDGER -> {
                item(key = "fcs_chain_card") {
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
                                Text("Cryptographic Charter Ledger Chain", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                OutlinedButton(
                                    onClick = {
                                        chainVerification = FinancialCharterEngine.verifyCharterChain(context)
                                        bannerText = chainVerification.message
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_verify_charter_chain"),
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

                items(packets, key = { it.packetId }) { packet ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("fcs_packet_${packet.packetId}"),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(16.dp))
                                    Text("${packet.packetId} · ${packet.institutionName}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                }
                                Text("Charter Type: ${packet.charterType.label} (${packet.charterStatus})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold, color = brand.emerald))
                                Text("Capital: $${String.format(Locale.US, "%,.2f", packet.proposedCapitalUsd)} · Fed Stock (6%): $${String.format(Locale.US, "%,.2f", packet.fedReserveStockSubscriptionUsd)}", style = MaterialTheme.typography.bodySmall)
                                Text(packet.aiComplianceSummary, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                                Text("SHA-256: ${packet.packetSha256.take(24)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                            }
                            IconButton(
                                onClick = {
                                    onCopyText(packet.packetId, "${packet.packetId}|${packet.institutionName}|${packet.packetSha256}")
                                    bannerText = "Copied charter packet ${packet.packetId} cryptographic proof."
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy packet")
                            }
                        }
                    }
                }
            }
        }
    }
}
