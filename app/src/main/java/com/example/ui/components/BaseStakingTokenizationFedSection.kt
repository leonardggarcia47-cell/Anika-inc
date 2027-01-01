package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Token
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AnikaSeedData
import com.example.finos.AnikaFinOsUiState
import com.example.finos.BankSkillsAndWritePermissionsEngine
import com.example.finos.FedAbaDistrictLookupResult
import com.example.finos.FedEndpointProbeOutcome
import com.example.finos.FedReserveIorbAnalysis
import com.example.finos.SoCadence
import com.example.finos.SoOfferingCheckResult
import com.example.finos.SoSecurityOfferingRegime
import com.example.finos.SoTargetRail
import com.example.finos.TokenCapTableResult
import com.example.finos.TokenizationSoAndFedReserveEngine
import com.example.tokenization.TokenStandardSpec
import com.example.ui.screens.FinOsKpiPill
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.BaseIpStakingAndRewardsEngine
import com.example.wallet.BaseStakingPoolKind
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.StakingContractDeployBundle
import com.example.wallet.StakingLockTier
import kotlinx.coroutines.launch
import java.math.BigInteger
import java.util.Locale

private enum class BaseStakingFedSubTab(val label: String, val tag: String) {
    STAKING_CONTRACTS("IP Staking", "bstf_tab_staking"),
    CREATOR_REWARDS("Creator Rewards", "bstf_tab_rewards"),
    TOKENIZATION_SO("Tokenization & SO", "bstf_tab_tok_so"),
    FED_RESERVE_BANK("Fed Reserve Bank", "bstf_tab_fed"),
}

@Composable
fun BaseStakingTokenizationFedSection(
    finOsState: AnikaFinOsUiState,
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(BaseStakingFedSubTab.STAKING_CONTRACTS) }
    var bannerMsg by remember { mutableStateOf<String?>(null) }

    // --- Tab 1 & 2: Staking & Creator Rewards state ---
    var selectedPoolKind by remember { mutableStateOf(BaseStakingPoolKind.IP_TOKEN_STAKING_VAULT) }
    var selectedTier by remember { mutableStateOf(StakingLockTier.DAYS_90) }
    var stakeAmountInput by remember { mutableStateOf("2500") }
    var stakerAddressInput by remember { mutableStateOf(LeonardGarciaRegistry.VALIDATOR_ADDRESS) }
    var creatorShareBpsInput by remember { mutableStateOf("2000") }
    var deployBundle by remember { mutableStateOf<StakingContractDeployBundle?>(null) }
    var positions by remember { mutableStateOf(BaseIpStakingAndRewardsEngine.loadStakePositions(context)) }
    var stakingChainSummary by remember { mutableStateOf(BaseIpStakingAndRewardsEngine.verifyStakingAndRewardsChain(context)) }
    var notifyRewardCalldata by remember { mutableStateOf<String?>(null) }

    // --- Tab 3: Tokenization & SO state ---
    var capAssetTitle by remember { mutableStateOf("Garcia Master Catalog IP Units") }
    var capSymbol by remember { mutableStateOf("GARCIAIP") }
    var capStandard by remember { mutableStateOf(TokenStandardSpec.ERC_3643) }
    var capSupplyInput by remember { mutableStateOf("1000000") }
    var capValuationInput by remember { mutableStateOf("2500000") }
    var capTableResult by remember { mutableStateOf<TokenCapTableResult?>(null) }

    var soTitleInput by remember { mutableStateOf("Weekly Creator Staking & FedNow SO") }
    var soCadence by remember { mutableStateOf(SoCadence.WEEKLY) }
    var soRail by remember { mutableStateOf(SoTargetRail.FEDNOW_PACS008) }
    var soAmountInput by remember { mutableStateOf("1250.00") }
    var soOrders by remember { mutableStateOf(TokenizationSoAndFedReserveEngine.loadStandingOrders(context)) }
    var offeringRegime by remember { mutableStateOf(SoSecurityOfferingRegime.REG_D_506C) }
    var offeringRaiseInput by remember { mutableStateOf("1500000") }
    var offeringCheckResult by remember { mutableStateOf<SoOfferingCheckResult?>(null) }

    // --- Tab 4: Federal Reserve Bank & Connections state ---
    var fedAbaInput by remember { mutableStateOf("121000358") }
    var fedLookupResult by remember { mutableStateOf<FedAbaDistrictLookupResult?>(null) }
    var fedReserveBalInput by remember { mutableStateOf("1000000") }
    var fedIorbInput by remember { mutableStateOf("4.40") }
    var fedSofrInput by remember { mutableStateOf("4.33") }
    var iorbAnalysis by remember { mutableStateOf<FedReserveIorbAnalysis?>(null) }
    var fedwirePacketPreview by remember { mutableStateOf<String?>(null) }
    var isProbingFed by remember { mutableStateOf(false) }
    val fedProbeResults = remember { mutableStateMapOf<String, FedEndpointProbeOutcome>() }
    var tokFedChainSummary by remember { mutableStateOf(TokenizationSoAndFedReserveEngine.verifyTokenizationSoAndFedChain(context)) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("base_staking_tok_fed_section"),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Token,
                        contentDescription = "Base IP Staking, Tokenization SO & Federal Reserve Console",
                        tint = brand.emerald,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Base IP Staking, Creator Rewards, SO & Fed Reserve",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BaseStakingFedSubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag(tab.tag),
                        )
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("bstf_lazy_list"),
        ) {
            bannerMsg?.let { msg ->
                item(key = "bstf_banner") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.emeraldContainer,
                        modifier = Modifier.fillMaxWidth().testTag("bstf_status_banner"),
                    ) {
                        Text(
                            text = msg,
                            color = brand.emerald,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            when (activeTab) {
                BaseStakingFedSubTab.STAKING_CONTRACTS -> {
                    val principal = stakeAmountInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val creatorBps = creatorShareBpsInput.toIntOrNull()?.coerceIn(0, 5000) ?: 2000
                    val proj = BaseIpStakingAndRewardsEngine.calculateCreatorRewardProjection(
                        principalTokens = principal,
                        lockTier = selectedTier,
                        creatorRoyaltyShareBps = creatorBps,
                    )

                    item(key = "bstf_stake_config") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "BASE MAINNET (8453) • IP TOKEN STAKING CONTRACTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(BaseIpStakingAndRewardsEngine.NOTICE, style = MaterialTheme.typography.bodySmall)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    BaseStakingPoolKind.entries.forEach { pk ->
                                        FilterChip(
                                            selected = selectedPoolKind == pk,
                                            onClick = { selectedPoolKind = pk },
                                            label = { Text(pk.shortCode) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("bstf_pool_${pk.name}"),
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    StakingLockTier.entries.forEach { tier ->
                                        FilterChip(
                                            selected = selectedTier == tier,
                                            onClick = { selectedTier = tier },
                                            label = { Text(tier.label) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("bstf_tier_${tier.name}"),
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = stakeAmountInput,
                                        onValueChange = { stakeAmountInput = it },
                                        label = { Text("Stake \$ANIKA Tokens") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.6f).testTag("bstf_stake_amount_input"),
                                    )
                                    OutlinedTextField(
                                        value = creatorShareBpsInput,
                                        onValueChange = { creatorShareBpsInput = it },
                                        label = { Text("Creator BPS") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.4f).testTag("bstf_creator_bps_input"),
                                    )
                                }
                                OutlinedTextField(
                                    value = stakerAddressInput,
                                    onValueChange = { stakerAddressInput = it },
                                    label = { Text("Staker Wallet Address (Base 8453)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bstf_staker_addr_input"),
                                )
                            }
                        }
                    }

                    item(key = "bstf_stake_projection") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().testTag("bstf_projection_card"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("PROJECTED CREATOR & STAKER YIELD", style = MaterialTheme.typography.labelSmall, color = brand.emerald, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Effective APY: ${proj.effectiveApyPct}% • Daily: ${String.format(Locale.US, "%.2f", proj.dailyRewardTokens)} \$ANIKA",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Staker Net: ${String.format(Locale.US, "%.2f", proj.projectedStakerNetTokens)} • Creator Royalty Pool: ${String.format(Locale.US, "%.2f", proj.projectedCreatorShareTokens)} (~$${String.format(Locale.US, "%.2f", proj.estimatedRewardUsd)})",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }

                    item(key = "bstf_stake_actions") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val bundle = BaseIpStakingAndRewardsEngine.buildStakingDeployBundle(
                                        poolKind = selectedPoolKind,
                                        ownerAddress = stakerAddressInput,
                                        creatorRoyaltyBps = creatorBps,
                                    )
                                    deployBundle = bundle
                                    bannerMsg = "Built ${bundle.contractName} CREATE2=${bundle.predictedCreate2Address}"
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bstf_staking_bundle_btn"),
                            ) {
                                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  Build Staking Solidity + CREATE2 Bundle")
                            }

                            Button(
                                onClick = {
                                    val (rec, all) = BaseIpStakingAndRewardsEngine.createStakePosition(
                                        context = context,
                                        poolKind = selectedPoolKind,
                                        stakerAddress = stakerAddressInput,
                                        lockTier = selectedTier,
                                        stakedTokens = principal.coerceAtLeast(1.0),
                                        creatorRoyaltyShareBps = creatorBps,
                                    )
                                    positions = all
                                    stakingChainSummary = BaseIpStakingAndRewardsEngine.verifyStakingAndRewardsChain(context)
                                    bannerMsg = "Staked ${rec.stakedTokens} \$ANIKA (${rec.positionId}) at ${rec.effectiveApyPct}% APY."
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bstf_stake_create_btn"),
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  Stake IP Tokens & Encode 8453 Calldata")
                            }
                        }
                    }

                    deployBundle?.let { b ->
                        item(key = "bstf_deploy_bundle_preview") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth().testTag("bstf_staking_bundle_card"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${b.contractName} • Base 8453", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        IconButton(onClick = { onCopyText(b.contractName, b.soliditySource) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy staking Solidity")
                                        }
                                    }
                                    Text("CREATE2: ${b.predictedCreate2Address}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                    Text("Gas=${b.estimatedGasUnits} (${b.estimatedEth} ETH)", style = MaterialTheme.typography.bodySmall)
                                    Text(b.soliditySource.take(420), style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }

                BaseStakingFedSubTab.CREATOR_REWARDS -> {
                    val summary = BaseIpStakingAndRewardsEngine.computeCreatorRewardsSummary(positions)

                    item(key = "bstf_rewards_kpi") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().testTag("bstf_rewards_kpi_card"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("CREATOR REWARDS & STAKING POOL OVERVIEW", style = MaterialTheme.typography.labelSmall, color = brand.emerald, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    FinOsKpiPill("Active Staked", "${summary.totalActiveStakedTokens}", Modifier.weight(1f))
                                    FinOsKpiPill("Pending Rew", "${summary.totalPendingRewardTokens}", Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    FinOsKpiPill("Claimed Rew", "${summary.totalClaimedRewardTokens}", Modifier.weight(1f))
                                    FinOsKpiPill("Weighted APY", "${summary.weightedAverageApyPct}%", Modifier.weight(1f))
                                }
                                Button(
                                    onClick = {
                                        val units = BigInteger("50000000000000000000000")
                                        val cd = BaseIpStakingAndRewardsEngine.encodeNotifyRewardCalldata(units)
                                        notifyRewardCalldata = cd
                                        onCopyText("notifyRewardAmount Calldata", cd)
                                        bannerMsg = "Generated notifyRewardAmount(50k) creator funding calldata."
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bstf_notify_reward_btn"),
                                ) {
                                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("  Generate Creator Pool Top-Up Calldata")
                                }
                                notifyRewardCalldata?.let { cd ->
                                    Text("Calldata: $cd", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }

                    if (positions.isEmpty()) {
                        item(key = "bstf_no_positions") {
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No Base 8453 IP staking positions yet. Stake tokens in the IP Staking tab to start accruing creator rewards.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    } else {
                        items(positions, key = { it.positionId }) { pos ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth().testTag("bstf_pos_card_${pos.positionId}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${pos.poolKind.shortCode} • ${pos.positionId} (${pos.status})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    Text("Staked: ${pos.stakedTokens} \$ANIKA (${pos.lockTier.label}) • APY: ${pos.effectiveApyPct}%", style = MaterialTheme.typography.bodySmall)
                                    Text("Pending: ${pos.pendingRewardsTokens} • Claimed: ${pos.claimedRewardsTokens}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text("EIP-681: ${pos.eip681Uri}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = {
                                                positions = BaseIpStakingAndRewardsEngine.claimCreatorRewards(context, pos.positionId)
                                                bannerMsg = "Claimed creator & staking rewards for ${pos.positionId}."
                                            },
                                            enabled = pos.status == "ACTIVE",
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag(
                                                if (pos == positions.first()) "bstf_claim_first_btn" else "bstf_claim_btn_${pos.positionId}",
                                            ),
                                        ) {
                                            Text("Claim Rewards")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                positions = BaseIpStakingAndRewardsEngine.unstakePosition(context, pos.positionId)
                                                bannerMsg = "Unstaked position ${pos.positionId}."
                                            },
                                            enabled = pos.status == "ACTIVE",
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bstf_unstake_btn_${pos.positionId}"),
                                        ) {
                                            Text("Unstake")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                BaseStakingFedSubTab.TOKENIZATION_SO -> {
                    item(key = "bstf_tok_captable_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("TOKENIZATION CAP TABLE & TRANSFER COMPLIANCE GATE", style = MaterialTheme.typography.labelSmall, color = brand.cyan, fontWeight = FontWeight.Bold)
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TokenStandardSpec.entries.forEach { st ->
                                        FilterChip(
                                            selected = capStandard == st,
                                            onClick = { capStandard = st },
                                            label = { Text(st.code) },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = capAssetTitle,
                                    onValueChange = { capAssetTitle = it },
                                    label = { Text("IP Asset Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bstf_cap_title_input"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = capSymbol,
                                        onValueChange = { capSymbol = it },
                                        label = { Text("Symbol") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.35f),
                                    )
                                    OutlinedTextField(
                                        value = capSupplyInput,
                                        onValueChange = { capSupplyInput = it },
                                        label = { Text("Supply") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.35f),
                                    )
                                    OutlinedTextField(
                                        value = capValuationInput,
                                        onValueChange = { capValuationInput = it },
                                        label = { Text("Valuation $") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.30f),
                                    )
                                }
                                Button(
                                    onClick = {
                                        val res = TokenizationSoAndFedReserveEngine.buildIpTokenizationCapTable(
                                            context = context,
                                            assetTitle = capAssetTitle,
                                            tokenSymbol = capSymbol,
                                            standard = capStandard,
                                            totalSupply = capSupplyInput.toLongOrNull() ?: 1_000_000L,
                                            valuationUsd = capValuationInput.toDoubleOrNull() ?: 2_500_000.0,
                                        )
                                        capTableResult = res
                                        tokFedChainSummary = TokenizationSoAndFedReserveEngine.verifyTokenizationSoAndFedChain(context)
                                        bannerMsg = "Built ${res.tokenSymbol} (${res.standard.code}) cap table • Unit=$${res.unitPriceUsd}"
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bstf_captable_btn"),
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("  Build IP Cap Table & CER Control Hash")
                                }
                                capTableResult?.let { cap ->
                                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().testTag("bstf_captable_result")) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("CER Control Hash: ${cap.cerControlHash.take(24)}...", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                            cap.allocations.forEach { line ->
                                                Text("• ${line.bucketLabel}: ${line.shareBps / 100.0}% (${line.tokenUnits} units • $${String.format(Locale.US, "%,.2f", line.impliedValueUsd)})", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "bstf_so_capabilities_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("SO CAPABILITIES: STANDING ORDERS & SECURITY OFFERING CHECKS", style = MaterialTheme.typography.labelSmall, color = brand.amber, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = soTitleInput,
                                    onValueChange = { soTitleInput = it },
                                    label = { Text("Standing Order Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bstf_so_title_input"),
                                )
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SoCadence.entries.forEach { c ->
                                        FilterChip(selected = soCadence == c, onClick = { soCadence = c }, label = { Text(c.label) }, modifier = Modifier.minimumInteractiveComponentSize())
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SoTargetRail.entries.forEach { r ->
                                        FilterChip(selected = soRail == r, onClick = { soRail = r }, label = { Text(r.label) }, modifier = Modifier.minimumInteractiveComponentSize())
                                    }
                                }
                                OutlinedTextField(
                                    value = soAmountInput,
                                    onValueChange = { soAmountInput = it },
                                    label = { Text("Standing Order Amount (USD)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bstf_so_amount_input"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            val activeGrant = BankSkillsAndWritePermissionsEngine.loadWritePermissions(context)
                                                .firstOrNull { it.status == "ACTIVE" }?.grantId ?: ""
                                            val (spec, all) = TokenizationSoAndFedReserveEngine.createStandingOrder(
                                                context = context,
                                                title = soTitleInput,
                                                cadence = soCadence,
                                                targetRail = soRail,
                                                amountUsd = soAmountInput.toDoubleOrNull() ?: 1250.0,
                                                counterpartyName = "Garcia Sounds Creator Pool",
                                                destinationRoutingOrWallet = if (soRail == SoTargetRail.BASE_8453_USDC) LeonardGarciaRegistry.VALIDATOR_ADDRESS else "121000358",
                                                linkedGrantId = activeGrant,
                                            )
                                            soOrders = all
                                            tokFedChainSummary = TokenizationSoAndFedReserveEngine.verifyTokenizationSoAndFedChain(context)
                                            bannerMsg = "Created Standing Order ${spec.orderId}."
                                        },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bstf_so_create_btn"),
                                    ) {
                                        Text("Create SO")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val firstOrder = soOrders.firstOrNull()
                                            if (firstOrder != null) {
                                                val res = TokenizationSoAndFedReserveEngine.executeStandingOrderRun(context, firstOrder.orderId)
                                                soOrders = TokenizationSoAndFedReserveEngine.loadStandingOrders(context)
                                                tokFedChainSummary = TokenizationSoAndFedReserveEngine.verifyTokenizationSoAndFedChain(context)
                                                bannerMsg = "${firstOrder.orderId}: ${res.record.outcomeLabel}"
                                            }
                                        },
                                        enabled = soOrders.isNotEmpty(),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bstf_so_exec_btn"),
                                    ) {
                                        Text("Run Latest SO")
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SoSecurityOfferingRegime.entries.forEach { reg ->
                                        FilterChip(selected = offeringRegime == reg, onClick = { offeringRegime = reg }, label = { Text(reg.label) }, modifier = Modifier.minimumInteractiveComponentSize())
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val res = TokenizationSoAndFedReserveEngine.evaluateSecurityOfferingCompliance(
                                            context = context,
                                            regime = offeringRegime,
                                            targetRaiseUsd = offeringRaiseInput.toDoubleOrNull() ?: 1_500_000.0,
                                            hasAuditedFinancials = true,
                                            usesKycAccreditationGate = true,
                                        )
                                        offeringCheckResult = res
                                        tokFedChainSummary = TokenizationSoAndFedReserveEngine.verifyTokenizationSoAndFedChain(context)
                                        bannerMsg = res.summary
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bstf_offering_eval_btn"),
                                ) {
                                    Text("Evaluate Security Offering (SO) Gate")
                                }
                                offeringCheckResult?.let { chk ->
                                    Text(chk.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.testTag("bstf_offering_result"))
                                }
                            }
                        }
                    }
                }

                BaseStakingFedSubTab.FED_RESERVE_BANK -> {
                    item(key = "bstf_fed_aba_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("FEDERAL RESERVE BANK TOOLS: 12-DISTRICT ROUTING", style = MaterialTheme.typography.labelSmall, color = brand.cyan, fontWeight = FontWeight.Bold)
                                Text(TokenizationSoAndFedReserveEngine.INDEPENDENT_NOTICE, style = MaterialTheme.typography.bodySmall)
                                OutlinedTextField(
                                    value = fedAbaInput,
                                    onValueChange = { fedAbaInput = it },
                                    label = { Text("9-Digit ABA Routing Number") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bstf_fed_aba_input"),
                                )
                                Button(
                                    onClick = {
                                        val res = TokenizationSoAndFedReserveEngine.lookupFederalReserveDistrict(fedAbaInput)
                                        fedLookupResult = res
                                        bannerMsg = res.detail
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bstf_fed_lookup_btn"),
                                ) {
                                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("  Lookup Federal Reserve District")
                                }
                                fedLookupResult?.let { r ->
                                    Text(r.detail, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.testTag("bstf_fed_lookup_result"))
                                }
                            }
                        }
                    }

                    item(key = "bstf_fed_iorb_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("MASTER ACCOUNT IORB, SOFR SPREAD & FEDWIRE ISO 20022", style = MaterialTheme.typography.labelSmall, color = brand.cyan, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = fedReserveBalInput,
                                        onValueChange = { fedReserveBalInput = it },
                                        label = { Text("Master Bal $") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.5f).testTag("bstf_fed_balance_input"),
                                    )
                                    OutlinedTextField(
                                        value = fedIorbInput,
                                        onValueChange = { fedIorbInput = it },
                                        label = { Text("IORB %") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.25f),
                                    )
                                    OutlinedTextField(
                                        value = fedSofrInput,
                                        onValueChange = { fedSofrInput = it },
                                        label = { Text("SOFR %") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.25f),
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            val calc = TokenizationSoAndFedReserveEngine.calculateFedReserveIorbMetrics(
                                                context = context,
                                                fedReserveBalanceUsd = fedReserveBalInput.toDoubleOrNull() ?: 1_000_000.0,
                                                iorbRatePct = fedIorbInput.toDoubleOrNull() ?: 4.40,
                                                sofrRatePct = fedSofrInput.toDoubleOrNull() ?: 4.33,
                                            )
                                            iorbAnalysis = calc
                                            tokFedChainSummary = TokenizationSoAndFedReserveEngine.verifyTokenizationSoAndFedChain(context)
                                            bannerMsg = "Daily IORB=$${calc.dailyIorbInterestUsd} • Spread=${calc.sofrMinusIorbBps} bps"
                                        },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bstf_fed_iorb_btn"),
                                    ) {
                                        Text("Compute IORB & Spread")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val pkt = TokenizationSoAndFedReserveEngine.buildFedwireIso20022TransferPacket(
                                                context = context,
                                                originatorName = "Anika Incorporated",
                                                originatingAba = "021000021",
                                                beneficiaryName = "Garcia Treasury Reserve",
                                                beneficiaryAba = fedAbaInput,
                                                beneficiaryAccount = "000987654321",
                                                amountUsd = 50_000.0,
                                                imadMemo = "Master Reserve Settlement",
                                            )
                                            fedwirePacketPreview = "${pkt.formatLabel} (${pkt.gateStatus})\n${pkt.validationNote}\n${pkt.body.take(400)}"
                                            tokFedChainSummary = TokenizationSoAndFedReserveEngine.verifyTokenizationSoAndFedChain(context)
                                            bannerMsg = "Staged Fedwire packet ${pkt.id}."
                                        },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bstf_fedwire_btn"),
                                    ) {
                                        Text("Stage Fedwire XML")
                                    }
                                }
                            }
                        }
                    }

                    iorbAnalysis?.let { iorb ->
                        item(key = "bstf_fed_iorb_result_item") {
                            Surface(shape = RoundedCornerShape(10.dp), color = brand.emeraldContainer, modifier = Modifier.fillMaxWidth().testTag("bstf_fed_iorb_result")) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Daily IORB: $${String.format(Locale.US, "%,.2f", iorb.dailyIorbInterestUsd)} • Annual: $${String.format(Locale.US, "%,.2f", iorb.annualIorbInterestUsd)}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    Text(iorb.advisory, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    fedwirePacketPreview?.let { fw ->
                        item(key = "bstf_fedwire_card_item") {
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().testTag("bstf_fedwire_card")) {
                                Text(fw, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(10.dp))
                            }
                        }
                    }

                    item(key = "bstf_fed_api_probe_all") {
                        Button(
                            onClick = {
                                isProbingFed = true
                                scope.launch {
                                    TokenizationSoAndFedReserveEngine.officialFedEndpoints.forEach { ep ->
                                        fedProbeResults[ep.id] = TokenizationSoAndFedReserveEngine.probeFedEndpoint(ep)
                                    }
                                    isProbingFed = false
                                    val liveCount = fedProbeResults.values.count { it.reachable }
                                    bannerMsg = "Probed ${TokenizationSoAndFedReserveEngine.officialFedEndpoints.size} Federal Reserve & Treasury links ($liveCount reachable)."
                                }
                            },
                            enabled = !isProbingFed,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bstf_fed_probe_all_btn"),
                        ) {
                            if (isProbingFed) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Text("  Probe Live NY Fed & Treasury Reserve Connections")
                        }
                    }

                    items(TokenizationSoAndFedReserveEngine.officialFedEndpoints, key = { it.id }) { ep ->
                        val probe = fedProbeResults[ep.id]
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(16.dp))
                                    Text(ep.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                }
                                Text("${ep.category} • ${ep.standard}", style = MaterialTheme.typography.bodySmall)
                                probe?.let { pr ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = if (pr.reachable) brand.emerald else MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                        Text(pr.liveMetricSummary, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onOpenUrl(ep.url) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("  Open Official Portal")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "bstf_chain_footer") {
                Text(
                    text = "Audit Chains • Staking: ${stakingChainSummary.message} | Tok/SO/Fed: ${tokFedChainSummary.message}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.testTag("bstf_chain_footer"),
                )
            }
        }
    }
}
