package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.export.RoyaltyProfitExportCard
import com.example.export.RoyaltyProfitExportEngine
import com.example.finos.AnikaFinOsUiState
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun FinOsTokenizationBaseSection(
    state: AnikaFinOsUiState,
    onTokenizeIp: (String, String, String, String, Double) -> Unit,
    onOpenSettlementLog: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var assetTitle by remember { mutableStateOf("") }
    var valuationUsd by remember { mutableStateOf("250000") }
    var standard by remember { mutableStateOf("ERC-721") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("PRESERVED BASE MAINNET ECOSYSTEM TOKEN", style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                    Text("\$ANIKA Token (Chain 8453 • No Duplicate Platform Token)", fontWeight = FontWeight.Bold)
                    Text(
                        text = state.anikaTokenAddress,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = brand.cyan,
                    )
                    OutlinedButton(
                        onClick = onOpenSettlementLog,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Inspect Base Mainnet Settlement Receipts")
                    }
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TOKENIZE IP / RWA ASSET ON BASE 8453", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = standard == "ERC-721",
                            onClick = { standard = "ERC-721" },
                            label = { Text("ERC-721") },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                        FilterChip(
                            selected = standard == "ERC-1155",
                            onClick = { standard = "ERC-1155" },
                            label = { Text("ERC-1155") },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                    OutlinedTextField(
                        value = assetTitle,
                        onValueChange = { assetTitle = it },
                        label = { Text("IP / Master Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = valuationUsd,
                        onValueChange = { valuationUsd = it },
                        label = { Text("Verified Valuation (USD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            onTokenizeIp(
                                "UA-CUSTOM-${System.currentTimeMillis() % 10000}",
                                assetTitle,
                                "ENT-ANIKA-INC",
                                standard,
                                valuationUsd.toDoubleOrNull() ?: 0.0,
                            )
                            assetTitle = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("finos_tokenize_ip_button"),
                    ) {
                        Text("Register Tokenized IP Collateral Deed")
                    }
                }
            }
        }

        items(state.collateralPledges, key = { it.pledgeId }) { pledge ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${pledge.assetTitle} (${pledge.tokenStandard} #${pledge.tokenId})", fontWeight = FontWeight.Bold)
                    Text(
                        "Contract: ${pledge.tokenContractAddress} • Valuation: ${formatFinOsUsdDouble(pledge.ownerValuationUsd)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text("Status: ${pledge.pledgeStatus} • Escrow: ${pledge.escrowContractAddress}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
fun FinOsCollateralUccSection(
    state: AnikaFinOsUiState,
    onPledgeCollateral: (String) -> Unit,
    onLinkUccFiling: (String, String) -> Unit,
    onReleaseCollateral: (String) -> Unit,
    onOpenUccConnect: () -> Unit,
    onOpenUniversalAssets: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val firstUccId = state.uccFilings.firstOrNull()?.filingId ?: "UCC-FILING-SEED-WA-01"

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenUccConnect,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Text("Open UCC Connect")
                }
                OutlinedButton(
                    onClick = onOpenUniversalAssets,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Text("IP-LIQUIDATOR Registry")
                }
            }
        }

        items(state.collateralPledges, key = { it.pledgeId }) { pledge ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(pledge.assetTitle, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(pledge.pledgeStatus, color = brand.cyan, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Pledge ${pledge.pledgeId} • Value ${formatFinOsUsdDouble(pledge.pledgedValueUsd)} • UCC: ${pledge.uccFilingNumber.ifBlank { "UNLINKED" }}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Security Agreement: ${pledge.securityAgreementRef} • Escrow: ${pledge.escrowContractAddress}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (pledge.pledgeStatus == "UNPLEDGED") {
                            Button(
                                onClick = { onPledgeCollateral(pledge.pledgeId) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("finos_pledge_lock_${pledge.pledgeId}"),
                            ) {
                                Text("Lock Collateral")
                            }
                        }
                        if (pledge.uccFilingId.isBlank()) {
                            OutlinedButton(
                                onClick = { onLinkUccFiling(pledge.pledgeId, firstUccId) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Link UCC-1")
                            }
                        }
                        if (pledge.pledgeStatus == "PLEDGED_LOCKED") {
                            OutlinedButton(
                                onClick = { onReleaseCollateral(pledge.pledgeId) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("finos_release_${pledge.pledgeId}"),
                            ) {
                                Text("Release")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FinOsCapitalGarciaMuseSection(
    state: AnikaFinOsUiState,
    onCreateAssessment: (String, String, Double, Double) -> Unit,
    onApproveFacility: (String) -> Unit,
    onDisburseFacility: (String, Double) -> Unit,
    onRepayFacility: (String, Double) -> Unit,
    onCreateGarciaRoyalty: (String, String, Long, Double, Double) -> Unit,
    onPayGarciaRoyalty: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var borrowerInput by remember { mutableStateOf("ANIKA Growth & Studio Division") }
    var principalInput by remember { mutableStateOf("100000") }
    var selectedPledgeId by remember(state.collateralPledges) {
        mutableStateOf(state.collateralPledges.firstOrNull()?.pledgeId ?: "PLG-GS-CATALOG-01")
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ANIKA CAPITAL — NEW FINANCING ASSESSMENT", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                    Text("Collateral: $selectedPledgeId", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    OutlinedTextField(
                        value = borrowerInput,
                        onValueChange = { borrowerInput = it },
                        label = { Text("Borrower Entity / Division") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = principalInput,
                        onValueChange = { principalInput = it },
                        label = { Text("Requested Principal (USD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Button(
                        onClick = {
                            onCreateAssessment(borrowerInput, selectedPledgeId, principalInput.toDoubleOrNull() ?: 0.0, 9.5)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("finos_create_capital_assessment"),
                    ) {
                        Text("Run LTV Underwriting & Stage Assessment")
                    }
                }
            }
        }

        items(state.capitalFacilities, key = { it.facilityId }) { fac ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${fac.facilityId} • ${fac.borrowerEntityOrCustomer}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(fac.creditAssessmentStatus, color = brand.emerald, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Limit: ${formatFinOsUsd(fac.approvedLimitCents)} • Disbursed: ${formatFinOsUsd(fac.disbursedPrincipalCents)} • Outstanding: ${formatFinOsUsd(fac.outstandingObligationCents)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(fac.underwritingRuleSummary, style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (fac.creditAssessmentStatus == "INTERNAL_ASSESSMENT_ONLY") {
                            Button(
                                onClick = { onApproveFacility(fac.facilityId) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("finos_approve_fac_${fac.facilityId}"),
                            ) {
                                Text("Founder Approve")
                            }
                        }
                        if (fac.creditAssessmentStatus in listOf("FOUNDER_APPROVED", "DISBURSED")) {
                            Button(
                                onClick = { onDisburseFacility(fac.facilityId, 25_000.0) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Disburse $25k")
                            }
                        }
                        if (fac.outstandingObligationCents > 0L) {
                            OutlinedButton(
                                onClick = { onRepayFacility(fac.facilityId, (fac.outstandingObligationCents / 100.0).coerceAtMost(25_000.0)) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Repay $25k")
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("GARCIA SOUNDS ROYALTY ENGINE & META MUSE AGENTS", style = MaterialTheme.typography.labelSmall, color = brand.violet)
                    Text(
                        "Connected to UniversalTransactionEngine + MusicAssetDao • ${state.registeredFinOsToolsCount} FinOS tools active for META MUSE.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(
                        onClick = { onCreateGarciaRoyalty("Southern West Coast Heavy", "New Sync Broadcast Partner", 1000L, 4000.0, 25.0) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Calculate New Sync Royalty Statement ($1,000)")
                    }
                }
            }
        }

        item {
            val garciaExport = remember(state.statements, state.royaltyStatements) {
                RoyaltyProfitExportEngine.fromFinOs(
                    statements = state.statements,
                    royalties = state.royaltyStatements,
                    title = "Garcia Sounds Incoming Royalty & Profit Summary",
                )
            }
            RoyaltyProfitExportCard(
                payload = garciaExport,
                filePrefix = "garcia_sounds_royalties",
                testTagPrefix = "garcia_export",
            )
        }

        items(state.royaltyStatements, key = { it.statementId }) { stmt ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${stmt.assetTitle} (${stmt.payoutStatus})", fontWeight = FontWeight.Bold)
                        Text(formatFinOsUsd(stmt.payableRoyaltyCents), color = brand.emerald, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "${stmt.statementId} • ${stmt.licenseeName} • ${stmt.meteredUsageCount} streams @ ${stmt.royaltyRateBps / 100.0}%",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (stmt.payoutStatus == "CALCULATED") {
                        Button(
                            onClick = { onPayGarciaRoyalty(stmt.statementId) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("finos_pay_royalty_${stmt.statementId}"),
                        ) {
                            Text("Collect Incoming Royalty")
                        }
                    }
                }
            }
        }
    }
}
