package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Token
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TokenizedAssetEntity
import com.example.nexus.BaseTokenizationUiState
import java.security.MessageDigest
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AssetTokenizationTabSection(
    state: BaseTokenizationUiState,
    onTokenizeAsset: (
        category: String,
        name: String,
        valuation: Double,
        standard: String,
        contractAddr: String,
        metadataUri: String,
        royaltyBps: Int,
        digitalProvenanceSha256: String,
        ownerAddress: String,
        isCollateralEligible: Boolean,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    var selectedStandard by remember { mutableStateOf("ERC-721") }
    var assetCategory by remember { mutableStateOf("IP") }
    var assetName by remember { mutableStateOf("Garcia Master Sound Stem #01") }
    var valuationText by remember { mutableStateOf("250000.00") }
    var metadataUri by remember { mutableStateOf("ipfs://bafybeianika721garciamaster01/metadata.json") }
    var royaltyBpsText by remember { mutableStateOf("500") } // 5.0%
    var provenanceDigest by remember {
        mutableStateOf(
            computeSha256Digest("ANIKA:BASE:8453:GARCIA:STEM:01:${System.currentTimeMillis()}"),
        )
    }
    var targetContract by remember(selectedStandard) {
        mutableStateOf(
            if (selectedStandard == "ERC-721") state.defaultErc721Address else state.defaultErc1155Address,
        )
    }
    var ownerAddress by remember { mutableStateOf(state.validatorAddress) }
    var isCollateralEligible by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
            .testTag("asset_tokenization_section"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Quick preset chips
        Text(
            text = "Quick Tokenization Presets",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = assetName == "Garcia Master Sound Stem #01",
                onClick = {
                    selectedStandard = "ERC-721"
                    assetCategory = "MUSIC"
                    assetName = "Garcia Master Sound Stem #01"
                    valuationText = "250000.00"
                    targetContract = state.defaultErc721Address
                    metadataUri = "ipfs://bafybeianikagarciamaster01/metadata.json"
                    royaltyBpsText = "500"
                    provenanceDigest = computeSha256Digest("GARCIA_SOUNDS_STEM_01")
                },
                label = { Text("Garcia Sound Stem (ERC-721)") },
                modifier = Modifier.testTag("preset_garcia_stem"),
            )
            FilterChip(
                selected = assetName == "Anika Sound Catalog Series A",
                onClick = {
                    selectedStandard = "ERC-1155"
                    assetCategory = "CATALOG"
                    assetName = "Anika Sound Catalog Series A"
                    valuationText = "1200000.00"
                    targetContract = state.defaultErc1155Address
                    metadataUri = "ipfs://bafybeianikacatalog1155/metadata.json"
                    royaltyBpsText = "750"
                    provenanceDigest = computeSha256Digest("ANIKA_SOUND_CATALOG_SERIES_A")
                },
                label = { Text("Sound Catalog (ERC-1155)") },
                modifier = Modifier.testTag("preset_sound_catalog"),
            )
            FilterChip(
                selected = assetName == "2026 Bellevue Hybrid IP Deed",
                onClick = {
                    selectedStandard = "ERC-721"
                    assetCategory = "RWA_VEHICLE"
                    assetName = "2026 Bellevue Hybrid IP Deed"
                    valuationText = "85000.00"
                    targetContract = state.defaultErc721Address
                    metadataUri = "ipfs://bafybeibellevuehybrid2026/metadata.json"
                    royaltyBpsText = "300"
                    provenanceDigest = computeSha256Digest("BELLEVUE_HYBRID_VIN_2026")
                },
                label = { Text("Bellevue Hybrid RWA (ERC-721)") },
                modifier = Modifier.testTag("preset_bellevue_rwa"),
            )
        }

        // Form Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(12.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Base Tokenization Specification",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )

                // Token Standard Toggle
                Text(
                    text = "Select Token Standard:",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilterChip(
                        selected = selectedStandard == "ERC-721",
                        onClick = {
                            selectedStandard = "ERC-721"
                            targetContract = state.defaultErc721Address
                        },
                        label = { Text("ERC-721 (Unique Deed/IP)") },
                        leadingIcon = if (selectedStandard == "ERC-721") {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.weight(1f).testTag("select_standard_erc721"),
                    )
                    FilterChip(
                        selected = selectedStandard == "ERC-1155",
                        onClick = {
                            selectedStandard = "ERC-1155"
                            targetContract = state.defaultErc1155Address
                        },
                        label = { Text("ERC-1155 (Multi-Edition)") },
                        leadingIcon = if (selectedStandard == "ERC-1155") {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.weight(1f).testTag("select_standard_erc1155"),
                    )
                }

                // Category Selector
                Text(
                    text = "Asset Category:",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("IP", "MUSIC", "FILM", "CATALOG", "RWA_VEHICLE", "SOFTWARE", "TRADEMARK").forEach { cat ->
                        FilterChip(
                            selected = assetCategory == cat,
                            onClick = { assetCategory = cat },
                            label = { Text(cat, fontSize = 12.sp) },
                            modifier = Modifier.testTag("category_chip_$cat"),
                        )
                    }
                }

                // Asset Name
                OutlinedTextField(
                    value = assetName,
                    onValueChange = { assetName = it },
                    label = { Text("Asset Title / Title Deed Name") },
                    modifier = Modifier.fillMaxWidth().testTag("asset_name_input"),
                    singleLine = true,
                )

                // Valuation USD
                OutlinedTextField(
                    value = valuationText,
                    onValueChange = { valuationText = it },
                    label = { Text("Valuation (USD)") },
                    prefix = { Text("$ ") },
                    modifier = Modifier.fillMaxWidth().testTag("asset_valuation_input"),
                    singleLine = true,
                )

                // Metadata URI
                OutlinedTextField(
                    value = metadataUri,
                    onValueChange = { metadataUri = it },
                    label = { Text("Metadata URI / IPFS CID") },
                    placeholder = { Text("ipfs://bafybei.../metadata.json") },
                    modifier = Modifier.fillMaxWidth().testTag("asset_metadata_uri_input"),
                    singleLine = true,
                )

                // Royalty BPS & Provenance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = royaltyBpsText,
                        onValueChange = { royaltyBpsText = it },
                        label = { Text("EIP-2981 Royalty BPS") },
                        supportingText = {
                            val bps = royaltyBpsText.toIntOrNull() ?: 0
                            Text("%.2f%%".format(bps / 100.0))
                        },
                        modifier = Modifier.weight(1f).testTag("asset_royalty_bps_input"),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = targetContract,
                        onValueChange = { targetContract = it },
                        label = { Text("Base Contract Address") },
                        modifier = Modifier.weight(1.5f).testTag("asset_contract_input"),
                        singleLine = true,
                    )
                }

                // Digital Provenance SHA-256
                OutlinedTextField(
                    value = provenanceDigest,
                    onValueChange = { provenanceDigest = it },
                    label = { Text("Digital Provenance SHA-256 Hash") },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                provenanceDigest = computeSha256Digest("$assetName:$assetCategory:${System.currentTimeMillis()}")
                            },
                            modifier = Modifier.testTag("recompute_digest_button"),
                        ) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = "Compute Hash")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("asset_provenance_input"),
                    singleLine = true,
                )

                // Owner Treasury Address
                OutlinedTextField(
                    value = ownerAddress,
                    onValueChange = { ownerAddress = it },
                    label = { Text("Owner Treasury Address (Base 8453)") },
                    modifier = Modifier.fillMaxWidth().testTag("asset_owner_input"),
                    singleLine = true,
                )

                // Collateral / UCC Lien Eligible
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = isCollateralEligible,
                        onCheckedChange = { isCollateralEligible = it },
                        modifier = Modifier.testTag("collateral_eligible_checkbox"),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "UCC-1 Lien & Collateral Lending Eligible",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "Registers asset in ANIKA Universal Asset Ledger for instant vaulting",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Submit Button
                Button(
                    onClick = {
                        val valDouble = valuationText.toDoubleOrNull() ?: 100000.0
                        val bpsInt = royaltyBpsText.toIntOrNull() ?: 500
                        onTokenizeAsset(
                            assetCategory,
                            assetName,
                            valDouble,
                            selectedStandard,
                            targetContract,
                            metadataUri,
                            bpsInt,
                            provenanceDigest,
                            ownerAddress,
                            isCollateralEligible,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("tokenize_asset_submit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Filled.Token, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Mint & Tokenize on Base 8453",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun TokenizedPortfolioTabSection(
    state: BaseTokenizationUiState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedFilter by remember { mutableStateOf("ALL") }

    val filteredAssets = remember(state.tokenizedAssets, selectedFilter) {
        when (selectedFilter) {
            "ALL" -> state.tokenizedAssets
            "ERC-721" -> state.tokenizedAssets.filter { it.tokenStandard.contains("721", ignoreCase = true) }
            "ERC-1155" -> state.tokenizedAssets.filter { it.tokenStandard.contains("1155", ignoreCase = true) }
            "MUSIC" -> state.tokenizedAssets.filter { it.assetCategory.equals("MUSIC", ignoreCase = true) }
            "IP" -> state.tokenizedAssets.filter { it.assetCategory.equals("IP", ignoreCase = true) }
            "RWA" -> state.tokenizedAssets.filter { it.assetCategory.contains("VEHICLE", ignoreCase = true) || it.assetCategory.contains("REAL", ignoreCase = true) }
            else -> state.tokenizedAssets
        }
    }

    val totalValuation = remember(state.tokenizedAssets) {
        state.tokenizedAssets.sumOf { it.valuationUsd }
    }
    val count721 = remember(state.tokenizedAssets) {
        state.tokenizedAssets.count { it.tokenStandard.contains("721", ignoreCase = true) }
    }
    val count1155 = remember(state.tokenizedAssets) {
        state.tokenizedAssets.count { it.tokenStandard.contains("1155", ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("tokenized_portfolio_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Metric Banner
        PortfolioMetricsCard(
            totalValuation = totalValuation,
            totalCount = state.tokenizedAssets.size,
            count721 = count721,
            count1155 = count1155,
        )

        // Filter row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("ALL", "ERC-721", "ERC-1155", "MUSIC", "IP", "RWA").forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter) },
                    modifier = Modifier.testTag("filter_chip_$filter"),
                )
            }
        }

        // List of Tokenized Assets
        if (filteredAssets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("empty_portfolio_view"),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.FolderSpecial,
                        contentDescription = null,
                        modifier = Modifier.size(54.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No Tokenized Assets Match Filter",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = "Use the Asset Tokenization tab to mint ERC-721 or ERC-1155 deeds on Base.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("tokenized_assets_lazy_list"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filteredAssets, key = { it.id }) { asset ->
                    TokenizedAssetCard(
                        asset = asset,
                        onCopyAddress = { addr ->
                            clipboard.setText(AnnotatedString(addr))
                        },
                        onOpenBaseScan = { addr ->
                            runCatching {
                                val url = "https://basescan.org/address/$addr"
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun PortfolioMetricsCard(
    totalValuation: Double,
    totalCount: Int,
    count721: Int,
    count1155: Int,
    modifier: Modifier = Modifier,
) {
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale.US)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("portfolio_metrics_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Total Tokenized On-Chain Valuation",
                style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            )
            Text(
                text = currencyFormat.format(totalValuation),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                ),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MetricPill(label = "Total Deeds", value = totalCount.toString())
                MetricPill(label = "ERC-721 NFTs", value = count721.toString())
                MetricPill(label = "ERC-1155 Multi", value = count1155.toString())
                MetricPill(label = "Network", value = "Base 8453")
            }
        }
    }
}

@Composable
fun MetricPill(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            ),
        )
    }
}

@Composable
fun TokenizedAssetCard(
    asset: TokenizedAssetEntity,
    onCopyAddress: (String) -> Unit,
    onOpenBaseScan: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale.US)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tokenized_asset_card_${asset.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(10.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = asset.tokenStandard,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = asset.assetCategory,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = asset.status,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = asset.assetName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = currencyFormat.format(asset.valuationUsd),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                ),
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Contract: ${asset.contractAddress.take(10)}…${asset.contractAddress.takeLast(6)} (Base 8453)",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )

            if (asset.documentationRef.isNotBlank()) {
                Text(
                    text = "Ref: ${asset.documentationRef}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { onCopyAddress(asset.contractAddress) },
                    modifier = Modifier.testTag("copy_contract_${asset.id}"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy", fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onOpenBaseScan(asset.contractAddress) },
                    modifier = Modifier.testTag("asset_basescan_link_${asset.id}"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("BaseScan", fontSize = 12.sp)
                }
            }
        }
    }
}

private fun computeSha256Digest(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
}
