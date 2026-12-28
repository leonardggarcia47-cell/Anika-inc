package com.example.tokenization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.lending.IpValuationEngine
import com.example.platform.InMemoryModulePermissionStore
import com.example.platform.ModulePermissionStore
import com.example.platform.PlatformModuleId
import com.example.wallet.WalletVerificationClient
import com.example.web3.Web3IpCollateralProtocol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class TokenizationStudioViewModel(
    private val store: TokenizationStore = InMemoryTokenizationStore(),
    private val rpcClient: TokenStatusRpcClient = HttpTokenStatusRpcClient(),
    private val walletClient: WalletVerificationClient? = null,
    private val modulePermissionStore: ModulePermissionStore = InMemoryModulePermissionStore(),
) : ViewModel() {

    private val _state = MutableStateFlow(
        TokenizationStudioUiState(
            rightsProposals = store.loadProposals(),
            tokenizedAssets = store.loadTokenizedAssets(),
            isWalletConnected = walletClient?.isConnected() ?: false,
        ),
    )
    val state: StateFlow<TokenizationStudioUiState> = _state.asStateFlow()

    fun selectTab(tab: TokenizationStudioTab) {
        _state.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun selectChain(chain: TokenizationChain) {
        _state.update {
            it.copy(
                selectedChain = chain,
                statusMessage = "Selected network: ${chain.displayName} (Chain ID ${chain.chainId}).",
                errorMessage = null,
            )
        }
    }

    fun setInspectTokenInput(address: String) {
        _state.update { it.copy(inspectTokenInput = address, errorMessage = null) }
    }

    fun setInspectWalletInput(address: String) {
        _state.update { it.copy(inspectWalletInput = address, errorMessage = null) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun setStatusMessage(msg: String) {
        _state.update { it.copy(statusMessage = msg, errorMessage = null) }
    }

    fun reloadFromStore() {
        _state.update {
            it.copy(
                rightsProposals = store.loadProposals(),
                tokenizedAssets = store.loadTokenizedAssets(),
                liveTokenReport = null,
                errorMessage = null,
                statusMessage = "Reloaded Tokenization Studio from local storage.",
            )
        }
    }

    fun ensureWriteAccess(): Boolean = enforceAccess(requiresWrite = true)

    private fun enforceAccess(requiresWrite: Boolean): Boolean {
        val check = modulePermissionStore.ensureModuleAccess(
            moduleId = PlatformModuleId.TOKENIZE,
            requiresWrite = requiresWrite,
        )
        return check.fold(
            onSuccess = { true },
            onFailure = { err ->
                _state.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "Module permission required for Tokenization Studio.",
                    )
                }
                false
            },
        )
    }

    fun inspectLiveToken() {
        if (!enforceAccess(requiresWrite = false)) return
        val current = _state.value
        val chain = current.selectedChain
        val tokenAddr = current.inspectTokenInput.trim()
        val walletAddr = current.inspectWalletInput.trim().ifBlank { null }

        viewModelScope.launch {
            _state.update {
                it.copy(
                    isBusy = true,
                    errorMessage = null,
                    statusMessage = "Inspecting live ${chain.displayName} contract state...",
                )
            }
            rpcClient.inspectTokenStatus(chain, tokenAddr, walletAddr).fold(
                onSuccess = { report ->
                    val summary = if (report.deployed) {
                        "Verified ${report.symbol ?: "Contract"} on ${chain.shortLabel} (${report.bytecodeBytes} bytes bytecode)."
                    } else {
                        "No deployed bytecode found at ${report.tokenAddress} on ${chain.shortLabel}."
                    }
                    _state.update {
                        it.copy(
                            isBusy = false,
                            liveTokenReport = report,
                            statusMessage = summary,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "Live token inspection failed: ${err.message}",
                        )
                    }
                },
            )
        }
    }

    fun auditAllRegistryContracts() {
        if (!enforceAccess(requiresWrite = false)) return
        val items = _state.value.registryAudits
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isBusy = true,
                    errorMessage = null,
                    statusMessage = "Auditing ${items.size} Anika Incorporated Base Mainnet contracts...",
                )
            }
            var deployedCount = 0
            val updated = items.map { item ->
                rpcClient.auditContract(item.spec, TokenizationChain.BASE_MAINNET)
                    .getOrNull()
                    ?.also { if (it.hasBytecode == true) deployedCount++ }
                    ?: item
            }
            _state.update {
                it.copy(
                    isBusy = false,
                    registryAudits = updated,
                    statusMessage = "Registry audit complete: $deployedCount/${updated.size} contracts show deployed bytecode on Base.",
                )
            }
        }
    }

    fun stageCreatorRightsProposal(
        action: ClankerRightsAction,
        tokenAddress: String,
        newAdminAddress: String,
        notes: String = "",
    ): Boolean {
        if (!enforceAccess(requiresWrite = true)) return false
        val chain = _state.value.selectedChain
        return runCatching {
            val cleanToken = TokenizationGovernanceEngine.requireValidNonZeroAddress(tokenAddress, "token address")
            val cleanAdmin = if (action.requiresNewAdmin) {
                TokenizationGovernanceEngine.requireValidNonZeroAddress(newAdminAddress, "new admin address")
            } else {
                ""
            }
            val calldata = TokenizationGovernanceEngine.buildCreatorRightsCalldata(action, cleanToken, cleanAdmin)
            val uri = TokenizationGovernanceEngine.buildCreatorRightsEip681Uri(chain.chainId, cleanToken, calldata)

            val record = CreatorRightsProposalRecord(
                id = "CRV5-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}",
                action = action,
                chainId = chain.chainId,
                tokenAddress = cleanToken,
                newAdminAddress = cleanAdmin,
                calldataHex = calldata,
                eip681Uri = uri,
                status = GovernanceProposalStatus.STAGED_LOCAL,
                createdAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                notes = notes.trim(),
            )
            val next = (listOf(record) + _state.value.rightsProposals).take(100)
            store.saveProposals(next)
            _state.update {
                it.copy(
                    rightsProposals = next,
                    statusMessage = "Staged Clanker V5 '${action.label}' calldata for ${chain.shortLabel}. Review before signing.",
                    errorMessage = null,
                )
            }
        }.onFailure { err ->
            _state.update { it.copy(errorMessage = err.message ?: "Invalid governance input.") }
        }.isSuccess
    }

    fun submitProposalToWallet(proposalId: String) {
        if (!enforceAccess(requiresWrite = true)) return
        val proposal = _state.value.rightsProposals.firstOrNull { it.id == proposalId } ?: return
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled() || !client.isConnected()) {
            _state.update {
                it.copy(errorMessage = "Connect Coinbase Wallet (org.toshi) first, or copy the EIP-681 URI to sign in an external wallet.")
            }
            return
        }
        val fromAddr = _state.value.inspectWalletInput.trim()
        _state.update {
            it.copy(isBusy = true, errorMessage = null, statusMessage = "Opening Coinbase Wallet to sign ${proposal.action.label}...")
        }
        client.sendTransaction(
            fromAddress = fromAddr,
            toAddress = proposal.tokenAddress,
            valueWeiHex = "0x0",
            dataHex = proposal.calldataHex,
            chainId = proposal.chainId,
        ) { result ->
            result.fold(
                onSuccess = { txHash ->
                    val next = _state.value.rightsProposals.map {
                        if (it.id == proposal.id) {
                            it.copy(
                                status = GovernanceProposalStatus.TX_SUBMITTED,
                                walletTxHash = txHash,
                            )
                        } else {
                            it
                        }
                    }
                    store.saveProposals(next)
                    _state.update {
                        it.copy(
                            isBusy = false,
                            rightsProposals = next,
                            statusMessage = "Submitted ${proposal.action.label} tx: $txHash",
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "Wallet rejected transaction: ${err.message}",
                        )
                    }
                },
            )
        }
    }

    fun removeProposal(proposalId: String) {
        val next = _state.value.rightsProposals.filterNot { it.id == proposalId }
        store.saveProposals(next)
        _state.update { it.copy(rightsProposals = next, statusMessage = "Removed governance proposal.") }
    }

    fun createTokenizedAssetDraft(
        title: String,
        category: TokenizedAssetCategory,
        standard: TokenizedAssetStandard,
        contractAddress: String,
        tokenId: String,
        symbol: String,
        valuationUsd: Double,
        incomingRoyaltyPercent: Double,
        notes: String = "",
    ): Boolean {
        if (!enforceAccess(requiresWrite = true)) return false
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            _state.update { it.copy(errorMessage = "Enter an IP asset title.") }
            return false
        }
        if (!valuationUsd.isFinite() || valuationUsd <= 0.0) {
            _state.update { it.copy(errorMessage = "Valuation USD must be greater than $0.00.") }
            return false
        }
        return runCatching {
            val cleanContract = TokenizationGovernanceEngine.requireValidNonZeroAddress(contractAddress, "contract address")
            val cleanOwner = TokenizationGovernanceEngine.requireValidNonZeroAddress(_state.value.inspectWalletInput, "owner wallet address")
            val bps = (incomingRoyaltyPercent.coerceIn(0.0, 50.0) * 100.0).toInt()
            val cleanTokenId = tokenId.trim().ifBlank { "1" }
            val cleanSymbol = symbol.trim().ifBlank { "ANIKA-IP" }.take(11).uppercase(Locale.US)
            val hash = TokenizationGovernanceEngine.computeProvenanceSha256(
                title = cleanTitle,
                category = category,
                standard = standard,
                contractAddress = cleanContract,
                tokenId = cleanTokenId,
                ownerWallet = cleanOwner,
                valuationUsd = valuationUsd,
                royaltyBps = bps,
            )
            val metaJson = TokenizationGovernanceEngine.buildMetadataJson(
                title = cleanTitle,
                category = category,
                standard = standard,
                contractAddress = cleanContract,
                tokenId = cleanTokenId,
                symbol = cleanSymbol,
                ownerWallet = cleanOwner,
                valuationUsd = valuationUsd,
                incomingRoyaltyBps = bps,
                provenanceSha256 = hash,
                notes = notes,
            )
            val draft = TokenizedAssetDraft(
                id = "TOK-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}",
                title = cleanTitle,
                category = category,
                standard = standard,
                contractAddress = cleanContract,
                tokenId = cleanTokenId,
                symbol = cleanSymbol,
                ownerWallet = cleanOwner,
                valuationUsd = valuationUsd,
                borrowingBaseUsd = valuationUsd * IpValuationEngine.BORROWING_BASE_ADVANCE_RATE,
                incomingRoyaltyBps = bps,
                provenanceSha256 = hash,
                metadataJson = metaJson,
                createdAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                notes = notes.trim(),
            )
            val next = (listOf(draft) + _state.value.tokenizedAssets).take(100)
            store.saveTokenizedAssets(next)
            _state.update {
                it.copy(
                    tokenizedAssets = next,
                    statusMessage = "Created tokenized IP manifest '$cleanTitle' with provenance SHA-256 & 0% creator payout.",
                    errorMessage = null,
                )
            }
        }.onFailure { err ->
            _state.update { it.copy(errorMessage = err.message ?: "Failed to create tokenized asset manifest.") }
        }.isSuccess
    }

    fun markSentToCollateralWallet(draftId: String) {
        val next = _state.value.tokenizedAssets.map {
            if (it.id == draftId) it.copy(sentToCollateralWallet = true) else it
        }
        store.saveTokenizedAssets(next)
        _state.update {
            it.copy(
                tokenizedAssets = next,
                statusMessage = "Sent tokenized IP asset to Web3 IP Collateral Wallet for Base RPC check & signing.",
            )
        }
    }

    fun removeAssetDraft(draftId: String) {
        val next = _state.value.tokenizedAssets.filterNot { it.id == draftId }
        store.saveTokenizedAssets(next)
        _state.update { it.copy(tokenizedAssets = next, statusMessage = "Removed tokenized asset draft.") }
    }

    class Factory(
        private val store: TokenizationStore,
        private val rpcClient: TokenStatusRpcClient = HttpTokenStatusRpcClient(),
        private val walletClient: WalletVerificationClient? = null,
        private val modulePermissionStore: ModulePermissionStore = InMemoryModulePermissionStore(),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TokenizationStudioViewModel(
                store = store,
                rpcClient = rpcClient,
                walletClient = walletClient,
                modulePermissionStore = modulePermissionStore,
            ) as T
        }
    }
}
