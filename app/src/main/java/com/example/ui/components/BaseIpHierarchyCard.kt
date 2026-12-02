package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AnikaSeedData
import com.example.lending.BaseIpAssetNode
import com.example.lending.BaseIpCategory
import com.example.lending.BaseIpCategoryGroup
import com.example.lending.BaseIpHierarchySnapshot
import com.example.lending.IpExchangeRuntimeConfig
import com.example.ui.WalletVerificationUiState
import com.example.ui.theme.LocalAnikaBrandColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun BaseIpHierarchyCard(
    snapshot: BaseIpHierarchySnapshot,
    collateralState: IpCollateralUiState,
    linkedWalletAddress: String?,
    onSelectAsset: (BaseIpAssetNode) -> Unit,
    onVerifyTokenCollateral: (contractAddress: String, standard: String, tokenId: String) -> Unit,
    onCopyIdentifier: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    walletState: WalletVerificationUiState = WalletVerificationUiState(linkedAddress = linkedWalletAddress),
    onConnectWallet: () -> Unit = {},
    onDisconnectWallet: () -> Unit = {},
    onInstallCoinbaseWallet: () -> Unit = {},
    onSignSelectedIpAsset: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val compactUsd = remember {
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 0
        }
    }
    var expandedCategories by rememberSaveable {
        mutableStateOf(listOf(BaseIpCategory.ONCHAIN_CONTRACTS.key))
    }
    val activeWalletAddr = walletState.linkedAddress ?: linkedWalletAddress
    val isWalletLinked = !activeWalletAddr.isNullOrBlank()
    val matchesAnikaTreasury = activeWalletAddr?.equals(
        AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
        ignoreCase = true,
    ) == true

    // Tier 0: Root Architecture Container
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("base_ip_hierarchy_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = brand.cyanContainer,
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = "Base IP Architecture Tree",
                            tint = brand.cyan,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "BASE IP ARCHITECTURE • HIERARCHY",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.cyan,
                        )
                        Text(
                            text = "Anika / Garcia Unified IP Tree",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Badge(containerColor = brand.emeraldContainer) {
                    Text(
                        text = "${snapshot.totalAssetCount} Assets • 7.9",
                        color = brand.emerald,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            // Runtime Security & Build Identity Pill
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = brand.emerald,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${IpExchangeRuntimeConfig.SYSTEM_BUILD_ID} • ${IpExchangeRuntimeConfig.MASTER_KEY_CIPHER}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = if (IpExchangeRuntimeConfig.ZK_SECURITY_ENVELOPE_ACTIVE) "ZK ENVELOPE" else "STANDARD",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )
                }
            }

            // Coinbase Wallet SDK Integration for Anika Inc Base IP Architecture
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isWalletLinked) brand.emeraldContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isWalletLinked) brand.emerald.copy(alpha = 0.65f) else brand.cyan.copy(alpha = 0.45f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ip_arch_wallet_panel"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "COINBASE WALLET SDK • BASE 8453",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isWalletLinked) brand.emerald else brand.cyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isWalletLinked) {
                                    "Connected: ${activeWalletAddr.orEmpty()}"
                                } else {
                                    "Connect Coinbase Wallet to attest IP rights & verify token collateral"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = if (isWalletLinked) FontFamily.Monospace else FontFamily.Default,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Badge(
                            containerColor = if (isWalletLinked) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = if (isWalletLinked) "CONNECTED" else "UNLINKED",
                                color = if (isWalletLinked) brand.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (isWalletLinked) {
                        Text(
                            text = buildString {
                                append("Network Chain ${walletState.networkId}")
                                if (matchesAnikaTreasury) append(" • Matches leonardg.base.eth")
                                append(" • Active IP: ${collateralState.selectedAssetTitle}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                        )
                    }

                    if (!walletState.lastError.isNullOrBlank()) {
                        Text(
                            text = walletState.lastError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!isWalletLinked) {
                            Button(
                                onClick = onConnectWallet,
                                enabled = !walletState.isConnecting,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("ip_arch_connect_wallet_btn"),
                            ) {
                                if (walletState.isConnecting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Connect Wallet")
                                }
                            }
                            if (!walletState.isCoinbaseWalletInstalled) {
                                OutlinedButton(
                                    onClick = onInstallCoinbaseWallet,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("ip_arch_install_wallet_btn"),
                                ) {
                                    Text("Get Wallet")
                                }
                            }
                        } else {
                            Button(
                                onClick = onSignSelectedIpAsset,
                                enabled = !walletState.isSigning,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("ip_arch_sign_proof_btn"),
                            ) {
                                if (walletState.isSigning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sign IP Proof")
                                }
                            }
                            OutlinedButton(
                                onClick = onDisconnectWallet,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ip_arch_disconnect_wallet_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LinkOff,
                                    contentDescription = "Disconnect Coinbase Wallet",
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Root Rollup Summary Bar
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Root IP Valuation",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = compactUsd.format(snapshot.totalValuationUsd),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = brand.amber,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "50% Borrowing Base",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = compactUsd.format(snapshot.totalBorrowingBaseUsd),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = brand.emerald,
                        )
                    }
                }
            }

            // Tier 1: Nested Category Cards with Child Sub-Cards
            snapshot.groups.forEach { group ->
                val isExpanded = group.category.key in expandedCategories
                val accent = categoryAccentColor(group.category)
                BaseIpCategoryNestedCard(
                    group = group,
                    isExpanded = isExpanded,
                    accentColor = accent,
                    selectedAssetId = collateralState.selectedAssetId,
                    compactUsd = compactUsd,
                    onToggleExpand = {
                        expandedCategories = if (isExpanded) {
                            expandedCategories - group.category.key
                        } else {
                            expandedCategories + group.category.key
                        }
                    },
                    onSelectAsset = onSelectAsset,
                    onVerifyTokenCollateral = onVerifyTokenCollateral,
                    onCopyIdentifier = onCopyIdentifier,
                    onOpenUrl = onOpenUrl,
                )
            }
        }
    }
}

@Composable
private fun BaseIpCategoryNestedCard(
    group: BaseIpCategoryGroup,
    isExpanded: Boolean,
    accentColor: Color,
    selectedAssetId: String,
    compactUsd: NumberFormat,
    onToggleExpand: () -> Unit,
    onSelectAsset: (BaseIpAssetNode) -> Unit,
    onVerifyTokenCollateral: (String, String, String) -> Unit,
    onCopyIdentifier: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ip_category_card_${group.category.key}"),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = group.category.layerBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "• ${group.assets.size} nodes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = group.category.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${compactUsd.format(group.totalValuationUsd)} val • ${compactUsd.format(group.totalBorrowingBaseUsd)} 50% base",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ip_category_toggle_${group.category.key}"),
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse ${group.category.title}" else "Expand ${group.category.title}",
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(top = 10.dp),
                ) {
                    // Vertical hierarchy rail line
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(accentColor.copy(alpha = 0.55f), RoundedCornerShape(2.dp)),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        group.assets.forEach { asset ->
                            NestedIpAssetNodeCard(
                                asset = asset,
                                isSelected = asset.id == selectedAssetId,
                                accentColor = accentColor,
                                compactUsd = compactUsd,
                                onSelectAsset = { onSelectAsset(asset) },
                                onVerifyTokenCollateral = {
                                    asset.contractAddress?.let { addr ->
                                        onVerifyTokenCollateral(addr, asset.tokenStandard ?: "ERC721", "1")
                                    }
                                },
                                onCopyIdentifier = { onCopyIdentifier(asset.title, asset.identifier) },
                                onOpenUrl = { asset.explorerUrl?.let(onOpenUrl) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NestedIpAssetNodeCard(
    asset: BaseIpAssetNode,
    isSelected: Boolean,
    accentColor: Color,
    compactUsd: NumberFormat,
    onSelectAsset: () -> Unit,
    onVerifyTokenCollateral: () -> Unit,
    onCopyIdentifier: () -> Unit,
    onOpenUrl: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) accentColor else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ip_asset_node_${asset.id}"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asset.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = asset.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row {
                    IconButton(
                        onClick = onCopyIdentifier,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "Copy ${asset.title} identifier",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    if (asset.explorerUrl != null) {
                        IconButton(
                            onClick = onOpenUrl,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open ${asset.title} on BaseScan",
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Text(
                text = "${asset.statusBadge} • ${asset.identifier}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = "Val: ${compactUsd.format(asset.valuationUsd)} • 50% Base: ${compactUsd.format(asset.borrowingBaseUsd)} • Net Free: ${compactUsd.format(asset.netAvailableUsd)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onSelectAsset,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("select_collateral_btn_${asset.id}"),
                ) {
                    Text(if (isSelected) "Selected" else "Use Collateral")
                }
                if (asset.contractAddress != null) {
                    OutlinedButton(
                        onClick = onVerifyTokenCollateral,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("verify_collateral_btn_${asset.id}"),
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Verify RPC")
                    }
                }
            }
        }
    }
}

@Composable
private fun categoryAccentColor(category: BaseIpCategory): Color {
    val brand = LocalAnikaBrandColors.current
    return when (category) {
        BaseIpCategory.ONCHAIN_CONTRACTS -> brand.cyan
        BaseIpCategory.PATENTS_ALGORITHMS -> brand.violet
        BaseIpCategory.CREATIVE_CATALOG -> brand.amber
        BaseIpCategory.REAL_ESTATE_RESERVES -> brand.emerald
    }
}
