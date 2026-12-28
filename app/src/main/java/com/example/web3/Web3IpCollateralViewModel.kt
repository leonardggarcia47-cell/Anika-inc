package com.example.web3

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.export.IpCollateralExportEntry
import com.example.export.RoyaltyProfitExportEngine
import com.example.export.RoyaltyProfitExportPayload
import com.example.lending.IpValuationEngine
import com.example.platform.InMemoryModulePermissionStore
import com.example.platform.ModulePermissionStore
import com.example.platform.PlatformModuleId
import com.example.wallet.BaseRpcClient
import com.example.wallet.EvmSignatureVerifier
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.WalletVerificationClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigInteger
import java.util.Locale
import java.util.UUID

class Web3IpCollateralViewModel(
    private val store: IpCollateralWalletStore = InMemoryIpCollateralWalletStore(),
    private val walletClient: WalletVerificationClient? = null,
    private val rpcClient: BaseRpcClient = HttpBaseRpcClient(),
    private val modulePermissionStore: ModulePermissionStore = InMemoryModulePermissionStore(),
) : ViewModel() {

    private val savedCustomToken = store.loadCustomGasToken()
    private val _state = MutableStateFlow(
        Web3IpCollateralUiState(
            isCoinbaseWalletInstalled = walletClient?.isCoinbaseWalletInstalled() ?: false,
            isWalletConnected = walletClient?.isConnected() ?: false,
            watchAddressInput = store.loadWatchAddress(),
            records = store.loadRecords(),
            paymasterUrlInput = store.loadPaymasterUrl(),
            customGasTokenAddress = savedCustomToken.first,
            customGasTokenSymbol = savedCustomToken.second,
            automationConfig = store.loadAutomationConfig(),
        ),
    )
    val state: StateFlow<Web3IpCollateralUiState> = _state.asStateFlow()

    fun setWatchAddress(address: String) {
        _state.update { it.copy(watchAddressInput = address, errorMessage = null) }
        if (Web3IpCollateralProtocol.normalizeAddress(address) != null) {
            store.saveWatchAddress(address)
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun setStatusMessage(msg: String) {
        _state.update { it.copy(statusMessage = msg, errorMessage = null) }
    }

    private fun enforceAccess(requiresWrite: Boolean): Boolean {
        val check = modulePermissionStore.ensureModuleAccess(
            moduleId = PlatformModuleId.COLLATERAL,
            requiresWrite = requiresWrite,
        )
        return check.fold(
            onSuccess = { true },
            onFailure = { err ->
                _state.update {
                    it.copy(
                        isBusy = false,
                        isPipelineRunning = false,
                        errorMessage = err.message ?: "Module permission required for Web3 IP Collateral Wallet.",
                    )
                }
                false
            },
        )
    }

    fun reloadFromStore() {
        val customToken = store.loadCustomGasToken()
        _state.update {
            it.copy(
                records = store.loadRecords(),
                automationConfig = store.loadAutomationConfig(),
                paymasterUrlInput = store.loadPaymasterUrl(),
                customGasTokenAddress = customToken.first,
                customGasTokenSymbol = customToken.second,
                errorMessage = null,
                statusMessage = "Reloaded IP collateral wallet from local storage.",
            )
        }
    }

    fun connectCoinbaseWallet() {
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _state.update {
                it.copy(
                    isCoinbaseWalletInstalled = false,
                    errorMessage = "Coinbase Wallet (org.toshi) is not installed on this device. You can still enter any Base 0x address below to run live RPC verification and stage IP collateral.",
                )
            }
            return
        }
        _state.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Opening Coinbase Wallet handshake...") }
        client.connectWallet { result ->
            result.fold(
                onSuccess = { account ->
                    val normalized = Web3IpCollateralProtocol.normalizeAddress(account.address) ?: account.address
                    store.saveWatchAddress(normalized)
                    _state.update {
                        it.copy(
                            isBusy = false,
                            isWalletConnected = true,
                            connectedWalletAddress = normalized,
                            watchAddressInput = normalized,
                            chainId = if (account.networkId > 0L) account.networkId else LeonardGarciaRegistry.BASE_CHAIN_ID,
                            statusMessage = "Connected wallet $normalized via Coinbase Wallet SDK.",
                            errorMessage = null,
                        )
                    }
                    refreshWalletTelemetry()
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "Coinbase Wallet connection failed.",
                        )
                    }
                },
            )
        }
    }

    fun disconnectWallet() {
        walletClient?.disconnect()
        _state.update {
            it.copy(
                isWalletConnected = false,
                connectedWalletAddress = "",
                statusMessage = "Disconnected Coinbase Wallet session. Read-only Base RPC verification remains active.",
                errorMessage = null,
            )
        }
    }

    fun refreshWalletTelemetry() {
        if (!enforceAccess(requiresWrite = false)) return
        val addr = Web3IpCollateralProtocol.normalizeAddress(_state.value.activeWalletAddress)
        if (addr == null) {
            _state.update { it.copy(errorMessage = "Enter a valid 0x EVM wallet address (42 characters).") }
            return
        }
        store.saveWatchAddress(addr)
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Reading live Base Mainnet (8453) state...") }
            rpcClient.fetchAddressTelemetry(addr).fold(
                onSuccess = { telemetry ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            ethBalanceFormatted = telemetry.ethBalanceFormatted,
                            txCount = telemetry.txCount,
                            eip7702Delegate = telemetry.eip7702DelegatedTo,
                            activeRpcEndpoint = telemetry.rpcEndpoint,
                            statusMessage = "Base RPC synced: ${telemetry.ethBalanceFormatted} • ${telemetry.txCount} tx(s).",
                            errorMessage = null,
                        )
                    }
                    refreshGasAndTokenBalances()
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "Base RPC failed: ${err.message ?: "Network unreachable"}",
                        )
                    }
                },
            )
        }
    }

    fun selectGasMode(mode: GasPaymentMode) {
        _state.update {
            it.copy(
                selectedGasMode = mode,
                statusMessage = "Selected gas payment mode: ${mode.title}",
                errorMessage = null,
            )
        }
    }

    fun setPaymasterUrl(url: String) {
        _state.update { it.copy(paymasterUrlInput = url, errorMessage = null) }
        store.savePaymasterUrl(url)
    }

    fun setCustomGasToken(address: String, symbol: String) {
        val cleanSym = symbol.trim().ifBlank { "TOKEN" }.take(11).uppercase(Locale.US)
        _state.update {
            it.copy(
                customGasTokenAddress = address.trim(),
                customGasTokenSymbol = cleanSym,
                errorMessage = null,
            )
        }
        store.saveCustomGasToken(address, cleanSym)
    }

    fun refreshGasAndTokenBalances() {
        val addr = Web3IpCollateralProtocol.normalizeAddress(_state.value.activeWalletAddress)
        viewModelScope.launch {
            val gasPriceHex = rpcClient.fetchGasPriceWeiHex().getOrNull()
            val ethPriceUsd = rpcClient.fetchEthUsdPrice().getOrNull()?.priceUsd ?: 0.0
            val comparison = GasPaymentEngine.calculateGasComparison(
                rawGasPriceWeiHex = gasPriceHex,
                ethPriceUsd = ethPriceUsd,
                rpcEndpoint = _state.value.activeRpcEndpoint,
            )

            var usdcBal: String? = _state.value.usdcBalanceFormatted
            var anikaBal: String? = _state.value.anikaBalanceFormatted
            var customBal: String? = _state.value.customGasTokenBalanceFormatted
            var customDec: Int = _state.value.customGasTokenDecimals

            if (addr != null) {
                rpcClient.fetchContractAndTokenLiveTelemetry(
                    contractAddress = GasPaymentEngine.BASE_USDC_ADDRESS,
                    ownerAddress = addr,
                    standard = "ERC20",
                    defaultDecimals = GasPaymentEngine.BASE_USDC_DECIMALS,
                ).getOrNull()?.let { tel ->
                    usdcBal = GasPaymentEngine.formatTokenBalance(tel.balanceRaw, tel.decimals, "USDC")
                }

                rpcClient.fetchContractAndTokenLiveTelemetry(
                    contractAddress = GasPaymentEngine.BASE_ANIKA_ADDRESS,
                    ownerAddress = addr,
                    standard = "ERC20",
                    defaultDecimals = GasPaymentEngine.BASE_ANIKA_DECIMALS,
                ).getOrNull()?.let { tel ->
                    anikaBal = GasPaymentEngine.formatTokenBalance(tel.balanceRaw, tel.decimals, "ANIKA")
                }

                val customAddr = Web3IpCollateralProtocol.normalizeAddress(_state.value.customGasTokenAddress)
                if (customAddr != null) {
                    val sym = _state.value.customGasTokenSymbol.ifBlank { "TOKEN" }
                    rpcClient.fetchContractAndTokenLiveTelemetry(
                        contractAddress = customAddr,
                        ownerAddress = addr,
                        standard = "ERC20",
                        defaultDecimals = customDec,
                    ).getOrNull()?.let { tel ->
                        customDec = tel.decimals
                        customBal = GasPaymentEngine.formatTokenBalance(tel.balanceRaw, tel.decimals, sym)
                    }
                }
            }

            val usdcText = if (comparison.usdcCostWithBuffer > 0.0) {
                String.format(Locale.US, "$%.4f USDC", comparison.usdcCostWithBuffer)
            } else {
                "ETH/USD unavailable"
            }
            _state.update {
                it.copy(
                    gasComparison = comparison,
                    usdcBalanceFormatted = usdcBal,
                    anikaBalanceFormatted = anikaBal,
                    customGasTokenDecimals = customDec,
                    customGasTokenBalanceFormatted = customBal,
                    statusMessage = "Live Base gas synced: ${String.format(Locale.US, "%.4f", comparison.gasPriceGwei)} gwei (~$usdcText with ${comparison.paymasterBufferPercent.toInt()}% buffer).",
                    errorMessage = null,
                )
            }
        }
    }

    fun probePaymasterEndpoint() {
        val url = _state.value.paymasterUrlInput.trim()
        if (url.isBlank()) {
            _state.update {
                it.copy(errorMessage = "Enter an https:// EIP-7677 paymaster RPC URL (for example Coinbase CDP Paymaster or Pimlico) before probing.")
            }
            return
        }
        store.savePaymasterUrl(url)
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Probing paymaster endpoint...") }
            val result = GasPaymentEngine.probePaymasterEndpoint(url, _state.value.chainId)
            _state.update {
                it.copy(
                    isBusy = false,
                    paymasterProbeResult = result,
                    statusMessage = result.detail,
                    errorMessage = if (!result.reachable) result.detail else null,
                )
            }
        }
    }

    fun signGasPermitAuthorization() {
        if (!enforceAccess(requiresWrite = true)) return
        val client = walletClient
        val current = _state.value
        val wallet = Web3IpCollateralProtocol.normalizeAddress(current.activeWalletAddress)
        if (wallet == null) {
            _state.update { it.copy(errorMessage = "Enter or connect a valid 0x Base wallet address first.") }
            return
        }
        if (client == null || !client.isCoinbaseWalletInstalled() || !current.isWalletConnected) {
            _state.update {
                it.copy(errorMessage = "Connect Coinbase Wallet (org.toshi) first to sign a zero-ETH gas permit authorization.")
            }
            return
        }

        val (tokenContract, tokenSymbol) = activeGasTokenInfo(current)
        val maxAllowance = current.gasComparison?.usdcCostWithBuffer
            ?.takeIf { it > 0.0 }
            ?.let { String.format(Locale.US, "%.4f %s", it, tokenSymbol) }
            ?: "1.00 $tokenSymbol"

        val permitMessage = GasPaymentEngine.buildGasPermitAuthorizationMessage(
            ownerWallet = wallet,
            mode = current.selectedGasMode,
            tokenContract = tokenContract,
            tokenSymbol = tokenSymbol,
            maxAmountDisplay = maxAllowance,
            spenderOrRelayer = GasPaymentEngine.ENTRY_POINT_V07_ADDRESS,
            chainId = current.chainId,
        )

        _state.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Requesting off-chain gas permit signature (0 ETH gas)...") }
        client.signPersonalMessage(address = wallet, message = permitMessage) { result ->
            result.fold(
                onSuccess = { sigHex ->
                    val check = EvmSignatureVerifier.verifyPersonalSign(
                        message = permitMessage,
                        signatureHex = sigHex,
                        expectedAddress = wallet,
                    )
                    _state.update {
                        it.copy(
                            isBusy = false,
                            gasPermitMessage = permitMessage,
                            gasPermitSignatureHex = sigHex,
                            gasPermitSignatureVerified = check.isValid,
                            statusMessage = if (check.isValid) {
                                "Gasless permit authorization signed & verified locally (0 ETH spent)!"
                            } else {
                                "Permit signature recovery check failed: ${check.errorMessage}"
                            },
                            errorMessage = if (check.isValid) null else check.errorMessage,
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "Gas permit signature rejected: ${err.message}",
                        )
                    }
                },
            )
        }
    }

    fun buildGasApproveEip681Uri(): String {
        val current = _state.value
        val (tokenContract, _) = activeGasTokenInfo(current)
        val rawUnits = if (current.selectedGasMode == GasPaymentMode.USDC_PAYMASTER) {
            current.gasComparison?.usdcUnitsRaw?.max(BigInteger.valueOf(10_000L))
                ?: BigInteger.valueOf(100_000L) // $0.10 USDC minimum cap preview
        } else {
            BigInteger.TEN.pow(current.customGasTokenDecimals.coerceIn(0, 18))
        }
        return GasPaymentEngine.buildErc20ApproveEip681Uri(
            tokenContractAddress = tokenContract,
            spenderAddress = GasPaymentEngine.ENTRY_POINT_V07_ADDRESS,
            rawAmount = rawUnits,
            chainId = current.chainId,
        )
    }

    private fun activeGasTokenInfo(state: Web3IpCollateralUiState): Pair<String, String> = when (state.selectedGasMode) {
        GasPaymentMode.USDC_PAYMASTER,
        GasPaymentMode.EIP2612_PERMIT_RELAY,
        -> GasPaymentEngine.BASE_USDC_ADDRESS to "USDC"
        GasPaymentMode.ANIKA_GAS_TANK -> GasPaymentEngine.BASE_ANIKA_ADDRESS to "ANIKA"
        GasPaymentMode.CUSTOM_ERC20 -> {
            val addr = Web3IpCollateralProtocol.normalizeAddress(state.customGasTokenAddress)
                ?: GasPaymentEngine.BASE_USDC_ADDRESS
            addr to state.customGasTokenSymbol.ifBlank { "TOKEN" }
        }
        GasPaymentMode.SPONSORED_PAYMASTER -> GasPaymentEngine.ENTRY_POINT_V07_ADDRESS to "SPONSORED"
        GasPaymentMode.ETH_NATIVE -> GasPaymentEngine.ENTRY_POINT_V07_ADDRESS to "ETH"
    }

    fun addIpCollateralAndVerify(
        title: String,
        category: IpCollateralCategory,
        contractAddress: String,
        tokenStandard: IpTokenStandard,
        tokenId: String,
        symbol: String,
        decimals: Int,
        valuationUsd: Double,
        notes: String = "",
    ): Boolean {
        if (!enforceAccess(requiresWrite = true)) return false
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            _state.update { it.copy(errorMessage = "Enter an IP collateral asset title.") }
            return false
        }
        val normalizedWallet = Web3IpCollateralProtocol.normalizeAddress(_state.value.activeWalletAddress)
        if (normalizedWallet == null) {
            _state.update { it.copy(errorMessage = "Enter or connect a valid 0x Base wallet address first.") }
            return false
        }
        val normalizedContract = Web3IpCollateralProtocol.normalizeAddress(contractAddress)
        if (normalizedContract == null) {
            _state.update { it.copy(errorMessage = "Enter a valid 0x smart contract address on Base Mainnet.") }
            return false
        }
        if (!valuationUsd.isFinite() || valuationUsd <= 0.0) {
            _state.update { it.copy(errorMessage = "Declared IP valuation must be greater than $0.00.") }
            return false
        }

        val nowUtc = Web3IpCollateralProtocol.nowIsoUtc()
        val draft = IpCollateralWalletRecord(
            id = "IPW-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}",
            title = cleanTitle,
            category = category,
            walletAddress = normalizedWallet,
            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
            chainName = "Base Mainnet",
            contractAddress = normalizedContract,
            tokenStandard = tokenStandard,
            tokenId = tokenId.trim().ifBlank { "1" },
            symbol = symbol.trim().ifBlank { "ANIKA-IP" }.take(11).uppercase(Locale.US),
            decimals = decimals.coerceIn(0, 18),
            valuationUsd = valuationUsd,
            advanceRatePercent = IpValuationEngine.ADVANCE_RATE_PERCENT,
            borrowingBaseUsd = valuationUsd * IpValuationEngine.BORROWING_BASE_ADVANCE_RATE,
            status = IpCollateralWalletStatus.STAGED_LOCAL,
            gasPaymentMode = _state.value.selectedGasMode,
            gasTokenSymbol = activeGasTokenInfo(_state.value).second,
            notes = notes.trim(),
            updatedAtUtc = nowUtc,
        )
        val withMeta = draft.copy(
            attestationMessage = Web3IpCollateralProtocol.buildCollateralAttestationMessage(draft),
            eip681Uri = Web3IpCollateralProtocol.buildEip681AnchorUri(draft),
        )

        val updated = (listOf(withMeta) + _state.value.records).take(100)
        store.saveRecords(updated)
        _state.update {
            it.copy(
                records = updated,
                errorMessage = null,
                statusMessage = "Added '$cleanTitle' to wallet queue. Checking live Base Mainnet contract bytecode...",
            )
        }
        verifyRecordOnBase(withMeta.id)
        return true
    }

    fun verifyRecordOnBase(recordId: String) {
        if (!enforceAccess(requiresWrite = false)) return
        val target = _state.value.records.firstOrNull { it.id == recordId } ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, errorMessage = null) }
            Web3IpCollateralProtocol.verifyRecordOnBase(target, rpcClient).fold(
                onSuccess = { verified ->
                    updateRecord(verified)
                    val summary = if (verified.contractHasBytecode == true) {
                        "Verified bytecode on Base for ${verified.title} (holder=${verified.isVerifiedHolder}, balance=${verified.onChainBalanceRaw})."
                    } else {
                        "Checked Base RPC for ${verified.title}: no deployed bytecode found at ${verified.contractAddress}."
                    }
                    _state.update {
                        it.copy(
                            isBusy = false,
                            activeRpcEndpoint = verified.rpcEndpointUsed ?: it.activeRpcEndpoint,
                            statusMessage = summary,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "Base RPC check failed for ${target.title}: ${err.message}",
                        )
                    }
                },
            )
        }
    }

    fun watchAssetInCoinbaseWallet(recordId: String) {
        if (!enforceAccess(requiresWrite = true)) return
        val target = _state.value.records.firstOrNull { it.id == recordId } ?: return
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _state.update {
                it.copy(errorMessage = "Coinbase Wallet (org.toshi) is required to run wallet_watchAsset directly.")
            }
            return
        }
        if (target.tokenStandard != IpTokenStandard.ERC20) {
            _state.update {
                it.copy(
                    statusMessage = "ERC-20 assets use wallet_watchAsset directly. For ${target.tokenStandard.code} NFT deeds, use 'Sign EIP-191' or 'Send Anchor Tx'.",
                    errorMessage = null,
                )
            }
            return
        }
        _state.update { it.copy(isBusy = true, errorMessage = null) }
        client.watchAsset(
            contractAddress = target.contractAddress,
            symbol = target.symbol,
            decimals = target.decimals,
        ) { result ->
            result.fold(
                onSuccess = {
                    val updated = target.copy(
                        status = IpCollateralWalletStatus.WATCHED_IN_WALLET,
                        updatedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                    )
                    updateRecord(updated)
                    _state.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "Sent wallet_watchAsset for ${target.symbol} to Coinbase Wallet.",
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "wallet_watchAsset failed: ${err.message}",
                        )
                    }
                },
            )
        }
    }

    fun signCollateralAttestation(recordId: String) {
        if (!enforceAccess(requiresWrite = true)) return
        val target = _state.value.records.firstOrNull { it.id == recordId } ?: return
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled() || !_state.value.isWalletConnected) {
            _state.update {
                it.copy(errorMessage = "Connect Coinbase Wallet (org.toshi) first to sign the EIP-191 IP collateral attestation.")
            }
            return
        }
        val msg = target.attestationMessage ?: Web3IpCollateralProtocol.buildCollateralAttestationMessage(target)
        _state.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Requesting EIP-191 signature in Coinbase Wallet...") }
        client.signPersonalMessage(
            address = target.walletAddress,
            message = msg,
        ) { result ->
            result.fold(
                onSuccess = { sigHex ->
                    val check = EvmSignatureVerifier.verifyPersonalSign(
                        message = msg,
                        signatureHex = sigHex,
                        expectedAddress = target.walletAddress,
                    )
                    val updated = target.copy(
                        attestationMessage = msg,
                        eip191SignatureHex = sigHex,
                        signatureVerified = check.isValid,
                        status = if (check.isValid) IpCollateralWalletStatus.SIGNED_ATTESTATION else target.status,
                        updatedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                    )
                    updateRecord(updated)
                    _state.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = if (check.isValid) {
                                "EIP-191 signature verified locally for ${target.title}!"
                            } else {
                                "Signature received but recovery check failed: ${check.errorMessage}"
                            },
                            errorMessage = if (check.isValid) null else check.errorMessage,
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "Signature rejected: ${err.message}",
                        )
                    }
                },
            )
        }
    }

    fun sendAnchorTxToWallet(recordId: String) {
        if (!enforceAccess(requiresWrite = true)) return
        val target = _state.value.records.firstOrNull { it.id == recordId } ?: return
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled() || !_state.value.isWalletConnected) {
            _state.update {
                it.copy(errorMessage = "Connect Coinbase Wallet (org.toshi) first to submit a zero-value Base anchor transaction, or copy the EIP-681 URI.")
            }
            return
        }
        val calldata = Web3IpCollateralProtocol.buildAnchorCalldataHex(target)
        val activeMode = _state.value.selectedGasMode
        val activeSymbol = activeGasTokenInfo(_state.value).second
        _state.update {
            it.copy(
                isBusy = true,
                errorMessage = null,
                statusMessage = "Opening Coinbase Wallet for Base (8453) anchor tx (${activeMode.shortLabel})...",
            )
        }
        client.sendTransaction(
            fromAddress = target.walletAddress,
            toAddress = target.walletAddress,
            valueWeiHex = "0x0",
            dataHex = calldata,
            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
        ) { result ->
            result.fold(
                onSuccess = { txHash ->
                    val updated = target.copy(
                        walletTxHash = txHash,
                        txReceiptStatus = "PENDING_MEMPOOL",
                        gasPaymentMode = activeMode,
                        gasTokenSymbol = activeSymbol,
                        status = IpCollateralWalletStatus.TX_SUBMITTED,
                        updatedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                    )
                    updateRecord(updated)
                    _state.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "Submitted anchor transaction to wallet: $txHash",
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "Transaction not submitted: ${err.message}",
                        )
                    }
                },
            )
        }
    }

    fun verifyTransactionReceipt(recordId: String) {
        if (!enforceAccess(requiresWrite = false)) return
        val target = _state.value.records.firstOrNull { it.id == recordId } ?: return
        val txHash = target.walletTxHash?.trim().orEmpty()
        if (!txHash.startsWith("0x") || txHash.length != 66) {
            _state.update {
                it.copy(errorMessage = "Submit an anchor transaction first before checking its Base receipt.")
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Checking Base receipt for ${txHash.take(12)}...") }
            rpcClient.verifyTransaction(txHash).fold(
                onSuccess = { receipt ->
                    val nextStatus = when (receipt.statusLabel) {
                        "CONFIRMED" -> IpCollateralWalletStatus.TX_CONFIRMED
                        "REVERTED" -> IpCollateralWalletStatus.TX_REVERTED
                        else -> target.status
                    }
                    val updated = target.copy(
                        status = nextStatus,
                        txReceiptStatus = receipt.statusLabel,
                        txBlockNumber = receipt.blockNumber,
                        txGasUsed = receipt.gasUsed,
                        txCheckedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                        updatedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                    )
                    updateRecord(updated)
                    val blockText = receipt.blockNumber?.let { " • block $it" }.orEmpty()
                    val gasText = receipt.gasUsed?.let { " • gasUsed $it" }.orEmpty()
                    _state.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "Receipt ${receipt.statusLabel}$blockText$gasText (${receipt.rpcEndpoint}).",
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "Receipt check failed: ${err.message}",
                        )
                    }
                },
            )
        }
    }

    fun buildCombinedExportPayload(
        basePayload: RoyaltyProfitExportPayload? = null,
    ): RoyaltyProfitExportPayload {
        val current = _state.value
        val ipEntries = current.records.map { r ->
            IpCollateralExportEntry(
                id = r.id,
                title = r.title,
                category = r.category.label,
                tokenStandard = r.tokenStandard.code,
                tokenId = r.tokenId,
                contractAddress = r.contractAddress,
                walletAddress = r.walletAddress,
                chainId = r.chainId,
                valuationUsd = r.valuationUsd,
                borrowingBaseUsd = r.borrowingBaseUsd,
                status = r.status.label,
                verifiedHolder = r.isVerifiedHolder,
                signatureVerified = r.signatureVerified,
                walletTxHash = r.walletTxHash,
                txReceiptStatus = r.txReceiptStatus,
                txBlockNumber = r.txBlockNumber,
                txGasUsed = r.txGasUsed,
                gasPaymentMode = r.gasPaymentMode.name,
                gasTokenSymbol = r.gasTokenSymbol,
                baseScanUrl = r.baseScanTxUrl ?: r.baseScanContractUrl,
            )
        }
        val gasNote = buildString {
            append("Preferred mode: ${current.selectedGasMode.title}")
            current.gasComparison?.let { g ->
                append(" | Live Base gas: ${String.format(Locale.US, "%.4f", g.gasPriceGwei)} gwei (~$${String.format(Locale.US, "%.4f", g.usdcCostWithBuffer)} USDC w/ ${g.paymasterBufferPercent.toInt()}% buffer)")
            }
            if (current.paymasterUrlInput.isNotBlank()) {
                append(" | Paymaster URL configured")
            }
            if (current.gasPermitSignatureVerified) {
                append(" | EIP-2612/permit signature verified locally")
            }
        }
        return if (basePayload != null) {
            basePayload.copy(
                reportTitle = "Combined Royalty, Profit & Web3 IP Collateral Bundle",
                ipCollateralLogs = ipEntries,
                gasPaymentNote = gasNote,
                disclosureNote = "${basePayload.disclosureNote} On-chain gas sponsorship/ERC-20 paymaster execution requires an external bundler or wallet signature.",
            )
        } else {
            RoyaltyProfitExportPayload(
                reportTitle = "Web3 IP Collateral & Alternative Gas Audit Bundle",
                profitUnitLabel = "USD",
                totalGrossRevenueUsd = current.totalValuationUsd,
                totalIncomingRoyaltiesUsd = 0.0,
                totalCreatorPaidOutUsd = 0.0,
                totalProfitAmount = current.totalBorrowingBaseUsd,
                totalLossAmount = 0.0,
                netProfitAmount = current.totalBorrowingBaseUsd,
                ipCollateralLogs = ipEntries,
                gasPaymentNote = gasNote,
                disclosureNote = "Local audit export only. On-chain signing, paymaster sponsorship, and ERC-20 gas settlement require Coinbase Wallet (org.toshi) or an external EIP-7677 bundler.",
            )
        }
    }

    fun syncFromStore() {
        _state.update {
            it.copy(
                records = store.loadRecords(),
                automationConfig = store.loadAutomationConfig(),
                paymasterUrlInput = store.loadPaymasterUrl(),
            )
        }
    }

    fun setCustomRpcUrl(url: String) {
        val next = _state.value.automationConfig.copy(customRpcUrl = url.trim())
        store.saveAutomationConfig(next)
        _state.update { it.copy(automationConfig = next, errorMessage = null) }
    }

    fun setWebhookUrl(url: String) {
        val next = _state.value.automationConfig.copy(webhookUrl = url.trim())
        store.saveAutomationConfig(next)
        _state.update { it.copy(automationConfig = next, errorMessage = null) }
    }

    fun setAutoReceiptPolling(enabled: Boolean) {
        val next = _state.value.automationConfig.copy(autoReceiptPollingEnabled = enabled)
        store.saveAutomationConfig(next)
        _state.update {
            it.copy(
                automationConfig = next,
                statusMessage = if (enabled) {
                    "Auto background sync enabled (checks RPC bytecode & receipts every 15 min)."
                } else {
                    "Auto background sync paused."
                },
            )
        }
    }

    fun setAutoSelectGasRail(enabled: Boolean) {
        val next = _state.value.automationConfig.copy(autoSelectGasRail = enabled)
        store.saveAutomationConfig(next)
        _state.update { it.copy(automationConfig = next) }
    }

    fun switchWalletToBaseChain() {
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _state.update {
                it.copy(errorMessage = "Coinbase Wallet (org.toshi) is not installed on this device.")
            }
            return
        }
        _state.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Requesting switch to Base Mainnet (8453)...") }
        client.switchToBaseChain { result ->
            result.fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            isBusy = false,
                            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                            statusMessage = "Switched connected wallet to Base Mainnet (8453).",
                        )
                    }
                },
                onFailure = { err ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = "Chain switch failed: ${err.message}",
                        )
                    }
                },
            )
        }
    }

    fun generateUserOpDraft() {
        val topRecord = _state.value.records.firstOrNull()
        if (topRecord == null) {
            _state.update { it.copy(errorMessage = "Add an IP collateral record first to build an ERC-4337 v0.7 UserOperation draft.") }
            return
        }
        val json = Eip7677UserOpBuilder.buildUnsignedUserOpJson(
            record = topRecord,
            gasComparison = _state.value.gasComparison,
            paymasterUrl = _state.value.paymasterUrlInput,
        )
        _state.update {
            it.copy(
                userOpDraftJson = json,
                statusMessage = "Generated unsigned ERC-4337 v0.7 UserOperation draft for ${topRecord.title}.",
                errorMessage = null,
            )
        }
    }

    fun pushBundleToWebhook(basePayload: RoyaltyProfitExportPayload? = null) {
        val url = _state.value.automationConfig.webhookUrl.trim()
        if (url.isBlank()) {
            _state.update { it.copy(errorMessage = "Enter an https:// webhook URL (Zapier, Make, n8n, Apps Script, or Cloud Run) first.") }
            return
        }
        val payload = buildCombinedExportPayload(basePayload)
        val json = RoyaltyProfitExportEngine.formatJson(payload)
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Pushing JSON audit bundle to webhook...") }
            val result = AutomationWebhookClient.pushJsonBundle(url, json)
            _state.update {
                it.copy(
                    isBusy = false,
                    lastWebhookResult = result,
                    statusMessage = result.detail,
                    errorMessage = if (!result.success) result.detail else null,
                )
            }
        }
    }

    fun runFullAutomationPipeline(basePayload: RoyaltyProfitExportPayload? = null) {
        if (!enforceAccess(requiresWrite = true)) return
        if (_state.value.isPipelineRunning) return
        viewModelScope.launch {
            val steps = mutableListOf<AutomationStepResult>()
            fun pushStep(step: AutomationStepResult) {
                val idx = steps.indexOfFirst { it.id == step.id }
                if (idx >= 0) steps[idx] = step else steps.add(step)
                _state.update { it.copy(pipelineSteps = steps.toList()) }
            }

            _state.update {
                it.copy(
                    isPipelineRunning = true,
                    isBusy = true,
                    errorMessage = null,
                    pipelineSteps = emptyList(),
                    statusMessage = "Running automated Web3 IP collateral & gas pipeline...",
                )
            }

            // Step 1: Multi-RPC Failover
            pushStep(AutomationStepResult("rpc", "1. Base RPC Failover", PipelineStepState.RUNNING, "Pinging Base endpoints..."))
            val failover = MultiRpcFailoverEngine.selectFastestHealthyRpc(
                rpcClient = rpcClient,
                customRpcUrl = _state.value.automationConfig.customRpcUrl,
            )
            val activeRpc = failover.bestEndpoint
            val rpcSummary = "${failover.healthyCount}/${failover.totalProbed} healthy • ${activeRpc} (${failover.bestLatencyMs}ms)"
            _state.update {
                it.copy(
                    activeRpcEndpoint = activeRpc,
                    rpcFailoverSummary = rpcSummary,
                )
            }
            pushStep(
                AutomationStepResult(
                    "rpc",
                    "1. Base RPC Failover",
                    if (failover.healthyCount > 0) PipelineStepState.DONE else PipelineStepState.FAILED,
                    rpcSummary,
                ),
            )

            // Step 2: Wallet Telemetry, Gas Fee & Token Balances
            val walletAddr = Web3IpCollateralProtocol.normalizeAddress(_state.value.activeWalletAddress)
            pushStep(AutomationStepResult("telemetry", "2. Wallet & Gas Telemetry", PipelineStepState.RUNNING, "Reading ETH, USDC, ANIKA & gasPrice..."))
            if (walletAddr != null) {
                rpcClient.fetchAddressTelemetry(walletAddr, customRpcUrl = activeRpc).getOrNull()?.let { tel ->
                    _state.update {
                        it.copy(
                            ethBalanceFormatted = tel.ethBalanceFormatted,
                            txCount = tel.txCount,
                            eip7702Delegate = tel.eip7702DelegatedTo,
                        )
                    }
                }
            }
            val gasPriceHex = rpcClient.fetchGasPriceWeiHex(customRpcUrl = activeRpc).getOrNull()
            val ethPriceUsd = rpcClient.fetchEthUsdPrice(customRpcUrl = activeRpc).getOrNull()?.priceUsd ?: 0.0
            val gasComparison = GasPaymentEngine.calculateGasComparison(
                rawGasPriceWeiHex = gasPriceHex,
                ethPriceUsd = ethPriceUsd,
                rpcEndpoint = activeRpc,
            )
            var usdcBal = _state.value.usdcBalanceFormatted
            var anikaBal = _state.value.anikaBalanceFormatted
            var customBal = _state.value.customGasTokenBalanceFormatted
            var customDec = _state.value.customGasTokenDecimals
            if (walletAddr != null) {
                rpcClient.fetchContractAndTokenLiveTelemetry(
                    contractAddress = GasPaymentEngine.BASE_USDC_ADDRESS,
                    ownerAddress = walletAddr,
                    standard = "ERC20",
                    defaultDecimals = GasPaymentEngine.BASE_USDC_DECIMALS,
                    customRpcUrl = activeRpc,
                ).getOrNull()?.let { usdcBal = GasPaymentEngine.formatTokenBalance(it.balanceRaw, it.decimals, "USDC") }

                rpcClient.fetchContractAndTokenLiveTelemetry(
                    contractAddress = GasPaymentEngine.BASE_ANIKA_ADDRESS,
                    ownerAddress = walletAddr,
                    standard = "ERC20",
                    defaultDecimals = GasPaymentEngine.BASE_ANIKA_DECIMALS,
                    customRpcUrl = activeRpc,
                ).getOrNull()?.let { anikaBal = GasPaymentEngine.formatTokenBalance(it.balanceRaw, it.decimals, "ANIKA") }

                val customAddr = Web3IpCollateralProtocol.normalizeAddress(_state.value.customGasTokenAddress)
                if (customAddr != null) {
                    rpcClient.fetchContractAndTokenLiveTelemetry(
                        contractAddress = customAddr,
                        ownerAddress = walletAddr,
                        standard = "ERC20",
                        defaultDecimals = customDec,
                        customRpcUrl = activeRpc,
                    ).getOrNull()?.let {
                        customDec = it.decimals
                        customBal = GasPaymentEngine.formatTokenBalance(it.balanceRaw, it.decimals, _state.value.customGasTokenSymbol)
                    }
                }
            }
            _state.update {
                it.copy(
                    gasComparison = gasComparison,
                    usdcBalanceFormatted = usdcBal,
                    anikaBalanceFormatted = anikaBal,
                    customGasTokenDecimals = customDec,
                    customGasTokenBalanceFormatted = customBal,
                )
            }
            pushStep(
                AutomationStepResult(
                    "telemetry",
                    "2. Wallet & Gas Telemetry",
                    PipelineStepState.DONE,
                    "${String.format(Locale.US, "%.4f", gasComparison.gasPriceGwei)} gwei • USDC=${usdcBal ?: "—"} • ANIKA=${anikaBal ?: "—"}",
                ),
            )

            // Step 3: EIP-7677 Paymaster Probe (if configured)
            val paymasterUrl = _state.value.paymasterUrlInput.trim()
            var probeResult: PaymasterProbeResult? = _state.value.paymasterProbeResult
            if (paymasterUrl.isNotBlank()) {
                pushStep(AutomationStepResult("paymaster", "3. EIP-7677 Paymaster Probe", PipelineStepState.RUNNING, "Probing $paymasterUrl..."))
                probeResult = GasPaymentEngine.probePaymasterEndpoint(paymasterUrl, _state.value.chainId)
                _state.update { it.copy(paymasterProbeResult = probeResult) }
                pushStep(
                    AutomationStepResult(
                        "paymaster",
                        "3. EIP-7677 Paymaster Probe",
                        if (probeResult.paymasterSupported) PipelineStepState.DONE else PipelineStepState.SKIPPED,
                        probeResult.detail,
                    ),
                )
            } else {
                pushStep(AutomationStepResult("paymaster", "3. EIP-7677 Paymaster Probe", PipelineStepState.SKIPPED, "No paymaster URL configured."))
            }

            // Step 4: Smart Gas Rail Auto-Select
            if (_state.value.automationConfig.autoSelectGasRail) {
                val rec = GasRailAutoSelector.chooseBestMode(
                    ethBalanceFormatted = _state.value.ethBalanceFormatted,
                    usdcBalanceFormatted = usdcBal,
                    anikaBalanceFormatted = anikaBal,
                    customTokenBalanceFormatted = customBal,
                    customTokenSymbol = _state.value.customGasTokenSymbol,
                    gasComparison = gasComparison,
                    paymasterProbe = probeResult,
                )
                _state.update { it.copy(selectedGasMode = rec.mode, gasRailRecommendation = rec) }
                pushStep(AutomationStepResult("gas_rail", "4. Gas Rail Auto-Select", PipelineStepState.DONE, "${rec.mode.shortLabel}: ${rec.reason}"))
            } else {
                pushStep(AutomationStepResult("gas_rail", "4. Gas Rail Auto-Select", PipelineStepState.SKIPPED, "Auto-select disabled (keeping ${_state.value.selectedGasMode.shortLabel})."))
            }

            // Step 5: Batch IP Collateral Bytecode Verification
            val currentRecords = _state.value.records
            if (currentRecords.isEmpty()) {
                pushStep(AutomationStepResult("verify_ip", "5. Batch IP Bytecode Verify", PipelineStepState.SKIPPED, "No IP collateral records queued."))
            } else {
                pushStep(AutomationStepResult("verify_ip", "5. Batch IP Bytecode Verify", PipelineStepState.RUNNING, "Checking ${currentRecords.size} contract(s)..."))
                var okCount = 0
                val verifiedList = currentRecords.map { rec ->
                    Web3IpCollateralProtocol.verifyRecordOnBase(rec, rpcClient, customRpcUrl = activeRpc)
                        .getOrNull()?.also { if (it.contractHasBytecode == true) okCount++ }
                        ?: rec
                }
                store.saveRecords(verifiedList)
                _state.update { it.copy(records = verifiedList) }
                pushStep(AutomationStepResult("verify_ip", "5. Batch IP Bytecode Verify", PipelineStepState.DONE, "Verified $okCount/${verifiedList.size} deployed contract(s) on Base."))
            }

            // Step 6: Batch Transaction Receipt Poll
            val txRecords = _state.value.records.filter { !it.walletTxHash.isNullOrBlank() }
            if (txRecords.isEmpty()) {
                pushStep(AutomationStepResult("receipts", "6. Base Receipt Auto-Check", PipelineStepState.SKIPPED, "No submitted transaction hashes yet."))
            } else {
                pushStep(AutomationStepResult("receipts", "6. Base Receipt Auto-Check", PipelineStepState.RUNNING, "Polling ${txRecords.size} receipt(s)..."))
                var confirmedCount = 0
                val updatedWithReceipts = _state.value.records.map { rec ->
                    val hash = rec.walletTxHash?.trim().orEmpty()
                    if (hash.startsWith("0x") && hash.length == 66) {
                        rpcClient.verifyTransaction(hash, customRpcUrl = activeRpc).getOrNull()?.let { r ->
                            val nextStatus = when (r.statusLabel) {
                                "CONFIRMED" -> {
                                    confirmedCount++
                                    IpCollateralWalletStatus.TX_CONFIRMED
                                }
                                "REVERTED" -> IpCollateralWalletStatus.TX_REVERTED
                                else -> rec.status
                            }
                            rec.copy(
                                status = nextStatus,
                                txReceiptStatus = r.statusLabel,
                                txBlockNumber = r.blockNumber,
                                txGasUsed = r.gasUsed,
                                txCheckedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                                updatedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                            )
                        } ?: rec
                    } else {
                        rec
                    }
                }
                store.saveRecords(updatedWithReceipts)
                _state.update { it.copy(records = updatedWithReceipts) }
                pushStep(AutomationStepResult("receipts", "6. Base Receipt Auto-Check", PipelineStepState.DONE, "Checked ${txRecords.size} tx(s) • $confirmedCount confirmed."))
            }

            // Step 7: Unsigned ERC-4337 v0.7 UserOp Draft
            val firstRecord = _state.value.records.firstOrNull()
            if (firstRecord != null) {
                val draftJson = Eip7677UserOpBuilder.buildUnsignedUserOpJson(
                    record = firstRecord,
                    gasComparison = gasComparison,
                    paymasterUrl = paymasterUrl,
                )
                _state.update { it.copy(userOpDraftJson = draftJson) }
                pushStep(AutomationStepResult("userop", "7. ERC-4337 Draft & Wallet", PipelineStepState.AWAITING_WALLET, "Unsigned UserOp draft ready for ${firstRecord.title}. Sign via Coinbase Wallet (org.toshi) or deep link."))
            } else {
                pushStep(AutomationStepResult("userop", "7. ERC-4337 Draft & Wallet", PipelineStepState.SKIPPED, "Add an IP collateral record to generate a UserOp draft."))
            }

            // Step 8: Optional HTTPS Webhook Sync
            val webhookUrl = _state.value.automationConfig.webhookUrl.trim()
            if (webhookUrl.startsWith("https://")) {
                pushStep(AutomationStepResult("webhook", "8. Webhook Export Push", PipelineStepState.RUNNING, "Sending JSON bundle..."))
                val json = RoyaltyProfitExportEngine.formatJson(buildCombinedExportPayload(basePayload))
                val hookRes = AutomationWebhookClient.pushJsonBundle(webhookUrl, json)
                _state.update { it.copy(lastWebhookResult = hookRes) }
                pushStep(
                    AutomationStepResult(
                        "webhook",
                        "8. Webhook Export Push",
                        if (hookRes.success) PipelineStepState.DONE else PipelineStepState.FAILED,
                        hookRes.detail,
                    ),
                )
            } else {
                pushStep(AutomationStepResult("webhook", "8. Webhook Export Push", PipelineStepState.SKIPPED, "No https:// webhook URL configured."))
            }

            _state.update {
                it.copy(
                    isPipelineRunning = false,
                    isBusy = false,
                    statusMessage = "Automation pipeline finished (${steps.count { s -> s.state == PipelineStepState.DONE }} done, ${steps.count { s -> s.state == PipelineStepState.AWAITING_WALLET }} awaiting wallet).",
                )
            }
        }
    }

    fun removeRecord(recordId: String) {
        if (!enforceAccess(requiresWrite = true)) return
        val updated = _state.value.records.filterNot { it.id == recordId }
        store.saveRecords(updated)
        _state.update {
            it.copy(
                records = updated,
                statusMessage = "Removed IP collateral record from local wallet queue.",
            )
        }
    }

    private fun updateRecord(updatedRecord: IpCollateralWalletRecord) {
        val nextList = _state.value.records.map {
            if (it.id == updatedRecord.id) updatedRecord else it
        }
        store.saveRecords(nextList)
        _state.update { it.copy(records = nextList) }
    }

    class Factory(
        private val store: IpCollateralWalletStore,
        private val walletClient: WalletVerificationClient?,
        private val rpcClient: BaseRpcClient = HttpBaseRpcClient(),
        private val modulePermissionStore: ModulePermissionStore = InMemoryModulePermissionStore(),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return Web3IpCollateralViewModel(
                store = store,
                walletClient = walletClient,
                rpcClient = rpcClient,
                modulePermissionStore = modulePermissionStore,
            ) as T
        }
    }
}
