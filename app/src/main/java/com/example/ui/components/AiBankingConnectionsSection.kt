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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled. Hub
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SmartToy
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
import com.example.bankingsai.AiBankingConnectionsEngine
import com.example.bankingsai.AiBankingDocket
import com.example.bankingsai.AiBankingRail
import com.example.bankingsai.AiLiquidityStressResult
import com.example.bankingsai.SmartRouterDecision
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

private enum class AiBankingTab(val label: String, val tag: String) {
    STRESS_TESTER("AI Stress & CAMELS", "tab_ai_stress"),
    SMART_ROUTER("AI Smart Wire Router", "tab_ai_router"),
    AUDIT_LEDGER("Cryptographic AI Ledger", "tab_ai_ledger"),
}

@Composable
fun AiBankingConnectionsSection(
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(AiBankingTab.STRESS_TESTER) }
    var bannerText by remember { mutableStateOf<String?>(null) }
    var isEvaluating by remember { mutableStateOf(false) }

    var dockets by remember { mutableStateOf(AiBankingConnectionsEngine.loadAiDockets(context)) }
    var chainVerification by remember { mutableStateOf(AiBankingConnectionsEngine.verifyAiChain(context)) }

    // Stress Tester State
    var institutionInput by remember { mutableStateOf("ANIKA Depository Trust N.A.") }
    var assetsInput by remember { mutableStateOf("150000000") }
    var capitalInput by remember { mutableStateOf("21500000") }
    var lastStressResult by remember { mutableStateOf<AiLiquidityStressResult?>(null) }

    // Smart Router State
    var transferAmountInput by remember { mutableStateOf("250000") }
    var urgencyHoursInput by remember { mutableStateOf("1") }
    var recipientNameInput by remember { mutableStateOf("Leonard Garcia Trust") }
    var currentRouterDecision by remember {
        mutableStateOf(AiBankingConnectionsEngine.computeSmartRouterDecision(250000.0, 1))
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("ai_banking_connections_section"),
    ) {
        item(key = "aib_header") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Psychology, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(24.dp))
                        Text(
                            "AI Banking & Real-Time Rail Connections",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = AiBankingConnectionsEngine.NOTICE,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        bannerText?.let { msg ->
            item(key = "aib_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth().testTag("aib_status_banner"),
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

        item(key = "aib_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AiBankingTab.entries.forEach { tab ->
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
            AiBankingTab.STRESS_TESTER -> {
                item(key = "aib_stress_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Firebase.ai Liquidity Stress & CAMELS Predictor", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(
                                value = institutionInput,
                                onValueChange = { institutionInput = it },
                                label = { Text("Depository Institution Name") },
                                modifier = Modifier.fillMaxWidth().testTag("input_aib_institution"),
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = assetsInput,
                                    onValueChange = { assetsInput = it },
                                    label = { Text("Total Assets ($)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("input_aib_assets"),
                                )
                                OutlinedTextField(
                                    value = capitalInput,
                                    onValueChange = { capitalInput = it },
                                    label = { Text("Tier 1 Capital ($)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("input_aib_capital"),
                                )
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        isEvaluating = true
                                        val assets = assetsInput.toDoubleOrNull() ?: 150000000.0
                                        val cap = capitalInput.toDoubleOrNull() ?: 21500000.0
                                        val res = AiBankingConnectionsEngine.evaluateAiLiquidityStress(
                                            context = context,
                                            institutionName = institutionInput.trim().ifEmpty { "ANIKA Trust" },
                                            totalAssetsUsd = assets,
                                            tier1CapitalUsd = cap,
                                        )
                                        lastStressResult = res
                                        isEvaluating = false
                                        bannerText = "Completed AI stress evaluation ${res.evaluationId} (CAMELS Score: ${res.camelsRatingScore})."
                                    }
                                },
                                enabled = !isEvaluating,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_run_ai_stress"),
                            ) {
                                Icon(Icons.Filled.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isEvaluating) "Evaluating via Firebase.ai..." else "Run AI Liquidity & CAMELS Stress Test")
                            }
                        }
                    }
                }

                lastStressResult?.let { res ->
                    item(key = "aib_stress_result") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("aib_stress_card"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("AI Audit ID: ${res.evaluationId}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        "CAMELS Rating: ${res.camelsRatingScore} / 5",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = brand.emerald),
                                    )
                                }
                                Text("Capital Adequacy Ratio: ${String.format(Locale.US, "%.2f", res.liquidityRatioPct)}%", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(res.aiRiskAnalysis, style = MaterialTheme.typography.bodySmall)
                                Text("Recommendation: ${res.recommendedAction}", style = MaterialTheme.typography.labelSmall.copy(color = brand.cyan))
                                Text("SHA-256 Proof: ${res.sha256.take(24)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                            }
                        }
                    }
                }
            }

            AiBankingTab.SMART_ROUTER -> {
                item(key = "aib_router_form") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("AI Intelligent Wire & Real-Time Rail Router", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = transferAmountInput,
                                    onValueChange = {
                                        transferAmountInput = it
                                        val amt = it.toDoubleOrNull() ?: 250000.0
                                        val hrs = urgencyHoursInput.toIntOrNull() ?: 1
                                        currentRouterDecision = AiBankingConnectionsEngine.computeSmartRouterDecision(amt, hrs)
                                    },
                                    label = { Text("Transfer Amount ($)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("input_aib_transfer_amt"),
                                )
                                OutlinedTextField(
                                    value = urgencyHoursInput,
                                    onValueChange = {
                                        urgencyHoursInput = it
                                        val amt = transferAmountInput.toDoubleOrNull() ?: 250000.0
                                        val hrs = it.toIntOrNull() ?: 1
                                        currentRouterDecision = AiBankingConnectionsEngine.computeSmartRouterDecision(amt, hrs)
                                    },
                                    label = { Text("Urgency (Hours)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            OutlinedTextField(
                                value = recipientNameInput,
                                onValueChange = { recipientNameInput = it },
                                label = { Text("Recipient / Counterparty Name") },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().testTag("aib_router_result"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "Recommended Rail: ${currentRouterDecision.selectedRail.label}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = brand.cyan),
                                    )
                                    Text("Estimated Fee: $${String.format(Locale.US, "%,.2f", currentRouterDecision.estimatedFeeUsd)} · Latency: ~${currentRouterDecision.estimatedLatencySec}s", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                    Text(currentRouterDecision.routingRationale, style = MaterialTheme.typography.bodySmall)
                                    Text("Compliance: ${currentRouterDecision.complianceStatus}", style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                                }
                            }

                            Button(
                                onClick = {
                                    val (docket, updated) = AiBankingConnectionsEngine.executeAiBankingDocket(
                                        context = context,
                                        title = "Smart Routed Wire Transfer ($${transferAmountInput})",
                                        rail = currentRouterDecision.selectedRail,
                                        amountUsd = currentRouterDecision.transferAmountUsd,
                                        senderName = "ANIKA Operations LLC",
                                        recipientName = recipientNameInput.trim().ifEmpty { "Counterparty" },
                                    )
                                    dockets = updated
                                    chainVerification = AiBankingConnectionsEngine.verifyAiChain(context)
                                    bannerText = "Executed AI routed transfer docket ${docket.docketId} via ${docket.rail.label}."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("btn_execute_ai_route"),
                            ) {
                                Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Execute AI Routed Transfer")
                            }
                        }
                    }
                }
            }

            AiBankingTab.AUDIT_LEDGER -> {
                item(key = "aib_chain_card") {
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
                                Text("Cryptographic AI Ledger Chain", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                OutlinedButton(
                                    onClick = {
                                        chainVerification = AiBankingConnectionsEngine.verifyAiChain(context)
                                        bannerText = chainVerification.message
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_verify_ai_chain"),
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

                items(dockets, key = { it.docketId }) { docket ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("aib_docket_${docket.docketId}"),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(16.dp))
                                    Text(docket.docketId, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                }
                                Text(docket.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text("${docket.senderName} -> ${docket.recipientName} ($${String.format(Locale.US, "%,.2f", docket.amountUsd)})", style = MaterialTheme.typography.bodySmall)
                                Text("Rail: ${docket.rail.label} · Model: ${docket.aiModelUsed}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                                Text("SHA-256: ${docket.docketSha256.take(24)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                            }
                            IconButton(
                                onClick = {
                                    onCopyText(docket.docketId, "${docket.docketId}|${docket.amountUsd}|${docket.docketSha256}")
                                    bannerText = "Copied AI docket ${docket.docketId} cryptographic proof."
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
