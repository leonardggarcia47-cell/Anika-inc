package com.example.tokenization

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AnikaSeedData
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.web3.IpCollateralCategory
import com.example.web3.IpTokenStandard
import java.text.NumberFormat
import java.util.Locale

@Composable
fun TokenizationStudioScreen(
    viewModel: TokenizationStudioViewModel,
    onBack: () -> Unit,
    onSendToCollateralWallet: ((title: String, category: IpCollateralCategory, contract: String, standard: IpTokenStandard, tokenId: String, symbol: String, valuationUsd: Double, notes: String) -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    BackHandler(onBack = onBack)

    val copyText: (String, String) -> Unit = { label, text ->
        clipboard.setText(AnnotatedString(text))
        viewModel.setStatusMessage("Copied $label to clipboard.")
    }

    val openUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            viewModel.setStatusMessage("Unable to open link: $url")
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tokenization_studio_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("token_studio_back_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Anika Tokenization Studio",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Live Tokens • Base Registry • Clanker V5 Rights • IP Metadata",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.violet,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Badge(
                            containerColor = brand.violetContainer,
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Text(
                                text = state.selectedChain.shortLabel,
                                color = brand.violet,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    ScrollableTabRow(
                        selectedTabIndex = state.activeTab.ordinal,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        edgePadding = 12.dp,
                    ) {
                        TokenizationStudioTab.entries.forEach { tab ->
                            Tab(
                                selected = state.activeTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                text = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag("token_tab_${tab.name}"),
                            )
                        }
                    }

                    if (state.isBusy) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = brand.violet,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .testTag("token_studio_list"),
            ) {
                item(key = "status_banner") {
                    val isErr = !state.errorMessage.isNullOrBlank()
                    Surface(
                        color = if (isErr) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (isErr) MaterialTheme.colorScheme.error else brand.violet.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isErr) state.errorMessage.orEmpty() else state.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isErr) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (isErr) {
                                IconButton(onClick = { viewModel.clearError() }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Dismiss error")
                                }
                            }
                        }
                    }
                }

                when (state.activeTab) {
                    TokenizationStudioTab.LIVE_STATUS -> {
                        item(key = "live_token_inspector") {
                            LiveTokenInspectorCard(
                                state = state,
                                onSelectChain = { viewModel.selectChain(it) },
                                onTokenChange = { viewModel.setInspectTokenInput(it) },
                                onWalletChange = { viewModel.setInspectWalletInput(it) },
                                onInspect = { viewModel.inspectLiveToken() },
                                onOpenExplorer = openUrl,
                                onCopy = copyText,
                            )
                        }
                    }

                    TokenizationStudioTab.REGISTRY -> {
                        item(key = "audit_all_header") {
                            Button(
                                onClick = { viewModel.auditAllRegistryContracts() },
                                enabled = !state.isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = brand.cyan,
                                    contentColor = brand.onCyan,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("token_audit_all_btn"),
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Audit All ${state.registryAudits.size} Anika Base Contracts", fontWeight = FontWeight.Bold)
                            }
                        }
                        items(state.registryAudits, key = { it.spec.id }) { item ->
                            RegistryAuditCard(
                                item = item,
                                onInspectToken = {
                                    viewModel.selectChain(TokenizationChain.BASE_MAINNET)
                                    viewModel.setInspectTokenInput(item.spec.address)
                                    viewModel.selectTab(TokenizationStudioTab.LIVE_STATUS)
                                    viewModel.inspectLiveToken()
                                },
                                onOpenBaseScan = { openUrl(item.spec.baseScanUrl) },
                                onCopyAddr = { copyText(item.spec.name, item.spec.address) },
                            )
                        }
                    }

                    TokenizationStudioTab.CLANKER_RIGHTS -> {
                        item(key = "clanker_form") {
                            ClankerRightsGovernanceCard(
                                state = state,
                                onSelectChain = { viewModel.selectChain(it) },
                                onStageProposal = { action, token, admin, notes ->
                                    viewModel.stageCreatorRightsProposal(action, token, admin, notes)
                                },
                            )
                        }
                        items(state.rightsProposals, key = { it.id }) { proposal ->
                            ProposalCard(
                                proposal = proposal,
                                onSubmitWallet = { viewModel.submitProposalToWallet(proposal.id) },
                                onCopyCalldata = { copyText("ABI calldata", proposal.calldataHex) },
                                onCopyEip681 = { copyText("EIP-681 URI", proposal.eip681Uri) },
                                onRemove = { viewModel.removeProposal(proposal.id) },
                            )
                        }
                    }

                    TokenizationStudioTab.TOKENIZE_IP -> {
                        item(key = "tokenize_form") {
                            TokenizeIpAssetCard(
                                ownerWallet = state.inspectWalletInput,
                                onCreateDraft = { title, cat, std, contract, tokenId, sym, valUsd, royPct, notes ->
                                    viewModel.createTokenizedAssetDraft(title, cat, std, contract, tokenId, sym, valUsd, royPct, notes)
                                },
                            )
                        }
                        items(state.tokenizedAssets, key = { it.id }) { draft ->
                            TokenizedAssetDraftCard(
                                draft = draft,
                                onCopyMetadata = { copyText("ERC-721/1155 metadata JSON", draft.metadataJson) },
                                onSendToCollateral = if (onSendToCollateralWallet != null) {
                                    {
                                        val mappedCat = when (draft.category) {
                                            TokenizedAssetCategory.AUDIO_MASTER -> IpCollateralCategory.AUDIO_MASTER
                                            TokenizedAssetCategory.PATENT_DOCKET -> IpCollateralCategory.PATENT
                                            TokenizedAssetCategory.VISUAL_WORLD -> IpCollateralCategory.COPYRIGHT
                                            TokenizedAssetCategory.AUTOMOTIVE_RWA -> IpCollateralCategory.BRAND_DEED
                                            TokenizedAssetCategory.LICENSING_DEED -> IpCollateralCategory.COPYRIGHT
                                            TokenizedAssetCategory.BRAND_EQUITY -> IpCollateralCategory.BRAND_DEED
                                        }
                                        val mappedStd = when (draft.standard) {
                                            TokenizedAssetStandard.ERC721 -> IpTokenStandard.ERC721
                                            TokenizedAssetStandard.ERC1155 -> IpTokenStandard.ERC1155
                                            TokenizedAssetStandard.ERC20 -> IpTokenStandard.ERC20
                                        }
                                        onSendToCollateralWallet(
                                            draft.title,
                                            mappedCat,
                                            draft.contractAddress,
                                            mappedStd,
                                            draft.tokenId,
                                            draft.symbol,
                                            draft.valuationUsd,
                                            "Provenance ${draft.provenanceSha256.take(16)}... | Incoming Royalty ${draft.incomingRoyaltyBps / 100.0}% (0% paid by creator)",
                                        )
                                        viewModel.markSentToCollateralWallet(draft.id)
                                    }
                                } else {
                                    null
                                },
                                onRemove = { viewModel.removeAssetDraft(draft.id) },
                            )
                        }
                    }

                    TokenizationStudioTab.TOOLS_BUILDER -> {
                        item(key = "tools_builder") {
                            TokenizationAdvancedToolsCard(
                                defaultOwnerWallet = state.inspectWalletInput,
                                chainId = state.selectedChain.chainId,
                                onCopy = copyText,
                                onStatusMessage = { viewModel.setStatusMessage(it) },
                                onEnsureWriteAccess = { viewModel.ensureWriteAccess() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTokenInspectorCard(
    state: TokenizationStudioUiState,
    onSelectChain: (TokenizationChain) -> Unit,
    onTokenChange: (String) -> Unit,
    onWalletChange: (String) -> Unit,
    onInspect: () -> Unit,
    onOpenExplorer: (String) -> Unit,
    onCopy: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = brand.violet)
                Text("Live Token Status Inspector", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TokenizationChain.entries.forEach { chain ->
                    FilterChip(
                        selected = state.selectedChain == chain,
                        onClick = { onSelectChain(chain) },
                        label = { Text(chain.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.violetContainer,
                            selectedLabelColor = brand.violet,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("token_chain_${chain.name}"),
                    )
                }
            }

            OutlinedTextField(
                value = state.inspectTokenInput,
                onValueChange = onTokenChange,
                label = { Text("Token Contract Address (0x...)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("token_inspect_address_input"),
            )
            OutlinedTextField(
                value = state.inspectWalletInput,
                onValueChange = onWalletChange,
                label = { Text("Holder Wallet Address (for balanceOf)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("token_inspect_wallet_input"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onInspect,
                    enabled = !state.isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = brand.violet, contentColor = brand.onViolet),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("token_inspect_btn"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Inspect On-Chain", fontWeight = FontWeight.Bold)
                }
            }

            state.liveTokenReport?.let { r ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (r.deployed) brand.emerald.copy(alpha = 0.5f) else brand.amber.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("token_live_report_panel"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (r.deployed) "DEPLOYED CONTRACT (${r.bytecodeBytes} bytes)" else "NO BYTECODE FOUND",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (r.deployed) brand.emerald else brand.amber,
                        )
                        Text("Network: ${r.chainName} (${r.chainId})", style = MaterialTheme.typography.bodySmall)
                        if (!r.name.isNullOrBlank() || !r.symbol.isNullOrBlank()) {
                            Text("Token: ${r.name ?: "—"} (${r.symbol ?: "—"}) • Decimals: ${r.decimals ?: "—"}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Total Supply: ${r.totalSupplyFormatted ?: r.totalSupplyRaw ?: "—"}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                        Text("Wallet Balance: ${r.walletBalanceFormatted ?: "—"}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                        if (!r.ownerAddress.isNullOrBlank()) {
                            Text("Owner: ${r.ownerAddress}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onOpenExplorer(r.explorerUrl) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Explorer")
                            }
                            OutlinedButton(
                                onClick = { onCopy("token address", r.tokenAddress) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegistryAuditCard(
    item: ContractRegistryAuditItem,
    onInspectToken: () -> Unit,
    onOpenBaseScan: () -> Unit,
    onCopyAddr: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val spec = item.spec
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(spec.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text("${spec.standard} • ${spec.tag}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                }
                if (item.hasBytecode != null) {
                    Badge(containerColor = if (item.hasBytecode) brand.emeraldContainer else brand.amberContainer) {
                        Text(
                            text = if (item.hasBytecode) "${item.bytecodeBytes}B" else "EOA/EMPTY",
                            color = if (item.hasBytecode) brand.emerald else brand.amber,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(spec.address, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(spec.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onInspectToken, modifier = Modifier.heightIn(min = 48.dp)) { Text("Inspect") }
                OutlinedButton(onClick = onOpenBaseScan, modifier = Modifier.heightIn(min = 48.dp)) { Text("BaseScan") }
                OutlinedButton(onClick = onCopyAddr, modifier = Modifier.heightIn(min = 48.dp)) { Text("Copy") }
            }
        }
    }
}

@Composable
private fun ClankerRightsGovernanceCard(
    state: TokenizationStudioUiState,
    onSelectChain: (TokenizationChain) -> Unit,
    onStageProposal: (ClankerRightsAction, String, String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var action by rememberSaveable { mutableStateOf(ClankerRightsAction.PROPOSE_TRANSFER) }
    var tokenAddr by rememberSaveable { mutableStateOf(AnikaSeedData.ANIKA_TOKEN_ADDRESS) }
    var newAdminAddr by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Gavel, contentDescription = null, tint = brand.amber)
                Text("Clanker V5 Creator Rights Governance", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            Text(
                text = "2-step safe transfer helper (propose → accept / cancel / safeTransfer). Zero burn address is blocked to protect creator ownership.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ClankerRightsAction.entries.forEach { option ->
                    FilterChip(
                        selected = action == option,
                        onClick = { action = option },
                        label = { Text(option.label) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clanker_action_${option.name}"),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TokenizationChain.entries.forEach { chain ->
                    FilterChip(
                        selected = state.selectedChain == chain,
                        onClick = { onSelectChain(chain) },
                        label = { Text(chain.shortLabel) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }

            OutlinedTextField(
                value = tokenAddr,
                onValueChange = { tokenAddr = it },
                label = { Text("Token Contract (0x...)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clanker_token_input"),
            )
            if (action.requiresNewAdmin) {
                OutlinedTextField(
                    value = newAdminAddr,
                    onValueChange = { newAdminAddr = it },
                    label = { Text("Proposed New Admin Address (0x...)") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clanker_admin_input"),
                )
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Governance Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onStageProposal(action, tokenAddr, newAdminAddr, notes) },
                colors = ButtonDefaults.buttonColors(containerColor = brand.amber, contentColor = brand.onAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("clanker_stage_btn"),
            ) {
                Text("Stage ${action.label} Calldata", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ProposalCard(
    proposal: CreatorRightsProposalRecord,
    onSubmitWallet: () -> Unit,
    onCopyCalldata: () -> Unit,
    onCopyEip681: () -> Unit,
    onRemove: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.testTag("clanker_proposal_${proposal.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(proposal.action.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Badge(containerColor = if (proposal.status == GovernanceProposalStatus.TX_SUBMITTED) brand.emeraldContainer else brand.amberContainer) {
                    Text(
                        proposal.status.label,
                        color = if (proposal.status == GovernanceProposalStatus.TX_SUBMITTED) brand.emerald else brand.amber,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text("Token: ${proposal.tokenAddress}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (proposal.newAdminAddress.isNotBlank()) {
                Text("New Admin: ${proposal.newAdminAddress}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("Calldata: ${proposal.calldataHex.take(26)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = brand.cyan)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onSubmitWallet, modifier = Modifier.heightIn(min = 48.dp)) { Text("Sign in Wallet") }
                OutlinedButton(onClick = onCopyCalldata, modifier = Modifier.heightIn(min = 48.dp)) { Text("Calldata") }
                OutlinedButton(onClick = onCopyEip681, modifier = Modifier.heightIn(min = 48.dp)) { Text("EIP-681") }
                OutlinedButton(onClick = onRemove, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove proposal", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TokenizeIpAssetCard(
    ownerWallet: String,
    onCreateDraft: (String, TokenizedAssetCategory, TokenizedAssetStandard, String, String, String, Double, Double, String) -> Boolean,
) {
    val brand = LocalAnikaBrandColors.current
    var title by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(TokenizedAssetCategory.AUDIO_MASTER) }
    var standard by rememberSaveable { mutableStateOf(TokenizedAssetStandard.ERC721) }
    var contractAddr by rememberSaveable { mutableStateOf(AnikaSeedData.IP_VAULT_ADDRESS) }
    var tokenId by rememberSaveable { mutableStateOf("1") }
    var symbol by rememberSaveable { mutableStateOf("ANIKA-IP") }
    var valuation by rememberSaveable { mutableStateOf("100000") }
    var royaltyPct by rememberSaveable { mutableStateOf("10.0") }
    var notes by rememberSaveable { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Token, contentDescription = null, tint = brand.emerald)
                Text("Tokenize IP Asset & Build Metadata", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            Text("Owner: $ownerWallet • Royalties flow incoming to creator (0% paid by creator).", style = MaterialTheme.typography.labelSmall, color = brand.emerald)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("IP Asset Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tokenize_title_input"),
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TokenizedAssetCategory.entries.forEach { c ->
                    FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) }, modifier = Modifier.minimumInteractiveComponentSize())
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TokenizedAssetStandard.entries.forEach { s ->
                    FilterChip(selected = standard == s, onClick = { standard = s }, label = { Text(s.label) }, modifier = Modifier.minimumInteractiveComponentSize())
                }
            }
            OutlinedTextField(
                value = contractAddr,
                onValueChange = { contractAddr = it },
                label = { Text("Base Contract Address (0x...)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = tokenId, onValueChange = { tokenId = it }, label = { Text("Token ID") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = symbol, onValueChange = { symbol = it }, label = { Text("Symbol") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = valuation,
                    onValueChange = { valuation = it },
                    label = { Text("Valuation USD") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = royaltyPct,
                    onValueChange = { royaltyPct = it },
                    label = { Text("Incoming Royalty %") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Description / Docket Note") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val ok = onCreateDraft(
                        title,
                        category,
                        standard,
                        contractAddr,
                        tokenId,
                        symbol,
                        valuation.replace(",", "").toDoubleOrNull() ?: 0.0,
                        royaltyPct.toDoubleOrNull() ?: 10.0,
                        notes,
                    )
                    if (ok) {
                        title = ""
                        notes = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = brand.emerald, contentColor = brand.onEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tokenize_create_btn"),
            ) {
                Text("Generate Metadata & Provenance Hash", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TokenizedAssetDraftCard(
    draft: TokenizedAssetDraft,
    onCopyMetadata: () -> Unit,
    onSendToCollateral: (() -> Unit)?,
    onRemove: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val usd = NumberFormat.getCurrencyInstance(Locale.US)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.testTag("tokenized_draft_${draft.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(draft.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Badge(containerColor = if (draft.sentToCollateralWallet) brand.cyanContainer else brand.emeraldContainer) {
                    Text(
                        if (draft.sentToCollateralWallet) "IN WALLET" else draft.standard.code,
                        color = if (draft.sentToCollateralWallet) brand.cyan else brand.emerald,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text("Value: ${usd.format(draft.valuationUsd)} • 50% Base: ${usd.format(draft.borrowingBaseUsd)} • Royalty In: ${draft.incomingRoyaltyBps / 100.0}%", style = MaterialTheme.typography.bodySmall)
            Text("SHA-256: ${draft.provenanceSha256}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onSendToCollateral != null) {
                    Button(
                        onClick = onSendToCollateral,
                        colors = ButtonDefaults.buttonColors(containerColor = brand.cyan, contentColor = brand.onCyan),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("send_to_collateral_${draft.id}"),
                    ) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add to IP Wallet")
                    }
                }
                OutlinedButton(onClick = onCopyMetadata, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Metadata JSON")
                }
                OutlinedButton(onClick = onRemove, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove draft", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
