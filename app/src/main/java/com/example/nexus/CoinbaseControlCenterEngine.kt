package com.example.nexus

import com.example.data.local.CoinbaseControlDao
import com.example.data.model.AnikaSeedData
import com.example.data.model.CbAccountOrderPreviewEntity
import com.example.data.model.CbAgentKitSecurityPolicyEntity
import com.example.data.model.CbAllowedDestinationEntity
import com.example.data.model.CbBaseAssetLinkEntity
import com.example.data.model.CbControlAuditEventEntity
import com.example.data.model.CbPaymentInvoiceEntity
import com.example.data.model.NftBuilderConnectorEntity
import com.example.data.model.NftMarketplaceConnectorEntity
import com.example.data.model.NftMarketplaceListingEntity
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.CoinbaseInfrastructureClient
import com.example.wallet.CoinbasePairQuote
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.HttpCoinbaseInfrastructureClient
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.TokenCollateralCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class CoinbaseControlTab(val title: String) {
    ACCOUNT_MARKETS("Account & Markets"),
    WALLET_REGISTRY("Wallet & Registry"),
    NFT_MARKETPLACES("NFT & Marketplaces"),
    PAYMENTS_CONTRACTS("Payments & Contracts"),
    AI_SECURITY("AI Analyst & Security"),
}

data class CoinbaseAccountPortfolioSnapshot(
    val authStatus: String, // "CREDENTIALS_REQUIRED", "AUTHENTICATED", "API_ERROR"
    val scopeNote: String,
    val accountRows: List<String> = emptyList(),
    val rawMessage: String,
)

data class StagedWalletTxPreview(
    val id: String,
    val label: String,
    val toAddress: String,
    val valueEthDecimal: String,
    val valueWeiHex: String,
    val calldataHex: String,
    val chainId: Long = LeonardGarciaRegistry.BASE_CHAIN_ID,
    val estimatedUsd: Double,
    val isAllowlisted: Boolean,
    val policyVerdict: String,
    val requiresHumanApproval: Boolean = true,
)

data class CoinbaseControlUiState(
    val activeTab: CoinbaseControlTab = CoinbaseControlTab.ACCOUNT_MARKETS,
    val accountOrders: List<CbAccountOrderPreviewEntity> = emptyList(),
    val baseAssetLinks: List<CbBaseAssetLinkEntity> = emptyList(),
    val paymentInvoices: List<CbPaymentInvoiceEntity> = emptyList(),
    val securityPolicy: CbAgentKitSecurityPolicyEntity? = null,
    val allowedDestinations: List<CbAllowedDestinationEntity> = emptyList(),
    val auditEvents: List<CbControlAuditEventEntity> = emptyList(),
    val marketQuotes: List<CoinbasePairQuote> = emptyList(),
    val accountPortfolio: CoinbaseAccountPortfolioSnapshot? = null,
    val walletTelemetry: BaseAddressRpcTelemetry? = null,
    val inspectedContract: TokenCollateralCheckResult? = null,
    val verifiedTxResult: BaseTxVerificationResult? = null,
    val stagedTxPreview: StagedWalletTxPreview? = null,
    val aiTxAnalysis: AiTxAnalysisReport? = null,
    val aiPortfolioReport: AiPortfolioValuationReport? = null,
    val connectedWalletAddress: String? = null,
    val connectedWalletChainId: Long = LeonardGarciaRegistry.BASE_CHAIN_ID,
    val isWalletInstalled: Boolean = false,
    val nftConnectors: List<NftBuilderConnectorEntity> = emptyList(),
    val marketplaceConnectors: List<NftMarketplaceConnectorEntity> = emptyList(),
    val marketplaceListings: List<NftMarketplaceListingEntity> = emptyList(),
    val nftAuditCount: Int = 0,
    val isLoadingMarkets: Boolean = false,
    val isSyncingWallet: Boolean = false,
    val isAnalyzingAi: Boolean = false,
    val isVerifyingTx: Boolean = false,
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
)

class CoinbaseControlCenterEngine(
    private val dao: CoinbaseControlDao,
    private val coinbaseClient: CoinbaseInfrastructureClient = HttpCoinbaseInfrastructureClient(),
    private val baseRpcClient: BaseRpcClient = HttpBaseRpcClient(),
    private val aiAnalystClient: CoinbaseAiAnalystClient = FirebaseCoinbaseAiAnalystClient(),
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
) {
    val accountOrdersFlow: Flow<List<CbAccountOrderPreviewEntity>> = dao.observeAccountOrders()
    val baseAssetLinksFlow: Flow<List<CbBaseAssetLinkEntity>> = dao.observeBaseAssetLinks()
    val paymentInvoicesFlow: Flow<List<CbPaymentInvoiceEntity>> = dao.observePaymentInvoices()
    val securityPolicyFlow: Flow<CbAgentKitSecurityPolicyEntity?> = dao.observeSecurityPolicy()
    val allowedDestinationsFlow: Flow<List<CbAllowedDestinationEntity>> = dao.observeAllowedDestinations()
    val auditEventsFlow: Flow<List<CbControlAuditEventEntity>> = dao.observeControlAuditEvents()

    companion object {
        const val BASE_USDC_ADDRESS = "0x833589fCD6eDb6E08f4c7C32D4f71b54bdA02913"
        const val BASE_WETH_ADDRESS = "0x4200000000000000000000000000000000000006"
        const val UNISWAP_SWAP_ROUTER_BASE = "0x2626664c2603336E57B271c5C0b26F421741e481"
        const val DEFAULT_POLICY_ID = "agentkit-base-policy-v1"
        val DEFAULT_MARKET_PAIRS = listOf("ETH-USD", "ETH-USDC", "BTC-USD", "SOL-USD", "USDC-USD")
    }

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (dao.getSecurityPolicyOnce() == null) {
            dao.upsertSecurityPolicy(
                CbAgentKitSecurityPolicyEntity(
                    id = DEFAULT_POLICY_ID,
                    maxTxUsd = 250.0,
                    dailySpendLimitUsd = 1000.0,
                    spentTodayUsd = 0.0,
                    requireHumanApproval = true,
                    enforceAllowlist = true,
                    separateAccountAndWalletAuth = true,
                    zeroPrivateKeysStored = true,
                    updatedAtEpochMs = now,
                ),
            )
        }

        if (dao.getAllowedDestinationsOnce().isEmpty()) {
            listOf(
                CbAllowedDestinationEntity(
                    id = "dest-anika-treasury",
                    address = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                    label = "ANIKA Validator Treasury (leonardg.base.eth)",
                    category = "TREASURY",
                    chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                    isAllowed = true,
                    createdAtEpochMs = now,
                ),
                CbAllowedDestinationEntity(
                    id = "dest-base-usdc",
                    address = BASE_USDC_ADDRESS,
                    label = "Base Native USDC (ERC-20)",
                    category = "TOKEN_CONTRACT",
                    chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                    isAllowed = true,
                    createdAtEpochMs = now + 1,
                ),
                CbAllowedDestinationEntity(
                    id = "dest-anika-token",
                    address = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                    label = "AnikaToken (\$ANIKA ERC-20)",
                    category = "TOKEN_CONTRACT",
                    chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                    isAllowed = true,
                    createdAtEpochMs = now + 2,
                ),
                CbAllowedDestinationEntity(
                    id = "dest-base-weth",
                    address = BASE_WETH_ADDRESS,
                    label = "Base Wrapped Ether (WETH)",
                    category = "TOKEN_CONTRACT",
                    chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                    isAllowed = true,
                    createdAtEpochMs = now + 3,
                ),
                CbAllowedDestinationEntity(
                    id = "dest-uniswap-v3",
                    address = UNISWAP_SWAP_ROUTER_BASE,
                    label = "Uniswap v3 SwapRouter02 (Base)",
                    category = "DEX_ROUTER",
                    chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                    isAllowed = true,
                    createdAtEpochMs = now + 4,
                ),
            ).forEach { dao.upsertAllowedDestination(it) }
        }

        if (dao.getBaseAssetLinksOnce().isEmpty()) {
            listOf(
                CbBaseAssetLinkEntity(
                    id = "asset-base-usdc",
                    assetSymbol = "USDC",
                    assetName = "USD Coin (Base Mainnet)",
                    standard = "ERC-20",
                    contractAddress = BASE_USDC_ADDRESS,
                    ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                    balanceLabel = "Awaiting Base RPC sync",
                    linkedDivision = "ANIKA Finance & Payments",
                    linkedProjectOrIpTitle = "Treasury Settlement Rail",
                    verificationStatus = "INDEXED",
                    updatedAtEpochMs = now,
                ),
                CbBaseAssetLinkEntity(
                    id = "asset-base-anika",
                    assetSymbol = "\$ANIKA",
                    assetName = "AnikaToken Ecosystem Utility",
                    standard = "ERC-20",
                    contractAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                    ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                    balanceLabel = "850,000,000 ANIKA catalog anchor",
                    linkedDivision = "Garcia Sounds & IP-Liquidator",
                    linkedProjectOrIpTitle = "90s Southern Hip-Hop × West Coast Heavy",
                    verificationStatus = "INDEXED",
                    updatedAtEpochMs = now + 1,
                ),
                CbBaseAssetLinkEntity(
                    id = "asset-base-nft",
                    assetSymbol = "ANIKANFT",
                    assetName = "ANIKA Genesis Vault Collection",
                    standard = "ERC-721",
                    contractAddress = "0x7b95cd086E6eF5920df160f3E0Fcc8D8887212cA",
                    ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                    balanceLabel = "Linked to AI NFT Studio",
                    linkedDivision = "ANIKA NFT Studio & Music Division",
                    linkedProjectOrIpTitle = "ANIKA Genesis Vault",
                    verificationStatus = "INDEXED",
                    updatedAtEpochMs = now + 2,
                ),
            ).forEach { dao.upsertBaseAssetLink(it) }
        }

        if (dao.getPaymentInvoicesOnce().isEmpty()) {
            val defaultRecipient = LeonardGarciaRegistry.VALIDATOR_ADDRESS
            val calldata = encodeErc20TransferCalldata(defaultRecipient, "25.0", 6)
            dao.upsertPaymentInvoice(
                CbPaymentInvoiceEntity(
                    id = "inv-seed-usdc-25",
                    title = "Studio Stem Licensing Fee (USDC)",
                    assetSymbol = "USDC",
                    amountDecimal = "25.0",
                    estimatedUsd = 25.0,
                    recipientAddress = defaultRecipient,
                    contractAddress = BASE_USDC_ADDRESS,
                    eip681Uri = "ethereum:$BASE_USDC_ADDRESS@8453/transfer?address=$defaultRecipient&uint256=25000000",
                    calldataHex = calldata,
                    status = "INVOICE_OPEN",
                    txHash = null,
                    verifiedBlockNumber = null,
                    createdAtEpochMs = now,
                ),
            )
        }

        if (dao.getAccountOrdersOnce().isEmpty()) {
            dao.upsertAccountOrder(
                CbAccountOrderPreviewEntity(
                    id = "ord-seed-preview",
                    orderType = "SPOT_ORDER_PREVIEW",
                    productPair = "ETH-USD",
                    side = "BUY",
                    amountLabel = "0.025 ETH",
                    estimatedUsdValue = 75.0,
                    quotePriceUsd = 3000.0,
                    status = "PREVIEW_STAGED",
                    authBoundaryNote = "Coinbase Account MCP / Advanced Trade scope only. Isolated from self-custody wallet signing.",
                    createdAtEpochMs = now,
                ),
            )
        }

        if (dao.getControlAuditEventsOnce().isEmpty()) {
            recordAudit(
                sourceLayer = "AGENTKIT_POLICY",
                actionType = "CONTROL_CENTER_INITIALIZED",
                targetOrPair = "Base Chain ID 8453",
                amountOrValue = "Cap \$250/tx • \$1,000/day",
                status = "COMPLETED",
                detailSummary = "ANIKA Coinbase Control Center seeded with separated Account/Wallet auth & mandatory human signature approval.",
                txOrOrderRef = DEFAULT_POLICY_ID,
            )
        }
    }

    suspend fun fetchMarketPairs(pairs: List<String> = DEFAULT_MARKET_PAIRS): Result<List<CoinbasePairQuote>> {
        val quotes = mutableListOf<CoinbasePairQuote>()
        var lastError: Throwable? = null
        for (raw in pairs.distinct()) {
            coinbaseClient.fetchPairQuote(raw).fold(
                onSuccess = { quotes += it },
                onFailure = { lastError = it },
            )
        }
        return if (quotes.isNotEmpty()) {
            recordAudit(
                sourceLayer = "COINBASE_ACCOUNT",
                actionType = "MARKET_QUOTES_SYNCED",
                targetOrPair = quotes.joinToString(",") { it.pair },
                amountOrValue = "${quotes.size} pairs",
                status = "COMPLETED",
                detailSummary = "Fetched live Coinbase spot prices for ${quotes.joinToString { "${it.pair}=$${String.format(Locale.US, "%.2f", it.spotUsd)}" }}.",
                txOrOrderRef = "api.coinbase.com/v2/prices",
            )
            Result.success(quotes)
        } else {
            Result.failure(lastError ?: IllegalStateException("Unable to load Coinbase market quotes."))
        }
    }

    suspend fun probeAccountPortfolio(optionalBearerToken: String?): CoinbaseAccountPortfolioSnapshot =
        withContext(Dispatchers.IO) {
            val token = optionalBearerToken?.trim().orEmpty()
            if (token.isBlank()) {
                return@withContext CoinbaseAccountPortfolioSnapshot(
                    authStatus = "CREDENTIALS_REQUIRED",
                    scopeNote = "Coinbase Account Integration uses separate OAuth2/CDP brokerage credentials — never self-custody keys.",
                    rawMessage = "No in-session Coinbase Account OAuth/CDP bearer token supplied. Public market quotes and local order previews remain active without fabricating account balances.",
                ).also {
                    recordAudit(
                        sourceLayer = "COINBASE_ACCOUNT",
                        actionType = "PORTFOLIO_PROBE_CREDENTIALS_NEEDED",
                        targetOrPair = "api.coinbase.com/api/v3/brokerage/accounts",
                        amountOrValue = "0 balances",
                        status = "CREDENTIALS_REQUIRED",
                        detailSummary = "Honest gate: Coinbase Account credentials required to read hosted custodial balances.",
                        txOrOrderRef = "AUTH_GATE",
                    )
                }
            }

            runCatching {
                val request = Request.Builder()
                    .url("https://api.coinbase.com/api/v3/brokerage/accounts?limit=25")
                    .get()
                    .addHeader("Authorization", "Bearer $token")
                    .addHeader("Accept", "application/json")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Coinbase Account HTTP ${response.code}: ${body.take(180)}")
                    }
                    val root = JSONObject(body)
                    val arr = root.optJSONArray("accounts")
                    val rows = mutableListOf<String>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val acct = arr.optJSONObject(i) ?: continue
                            val currency = acct.optString("currency", "UNK")
                            val avail = acct.optJSONObject("available_balance")?.optString("value") ?: "0"
                            rows += "$currency: $avail"
                        }
                    }
                    CoinbaseAccountPortfolioSnapshot(
                        authStatus = "AUTHENTICATED",
                        scopeNote = "Authenticated hosted Coinbase Account brokerage session (isolated from Coinbase Wallet).",
                        accountRows = rows.ifEmpty { listOf("Authenticated — 0 funded accounts returned") },
                        rawMessage = "Synced ${rows.size} Coinbase Account portfolio balance(s).",
                    )
                }
            }.getOrElse { err ->
                CoinbaseAccountPortfolioSnapshot(
                    authStatus = "API_ERROR",
                    scopeNote = "Coinbase Account token check did not authenticate.",
                    rawMessage = err.localizedMessage ?: "Coinbase Account request failed.",
                )
            }
        }

    suspend fun stageAccountOrderPreview(
        pair: String,
        side: String,
        baseAmountDecimal: String,
        optionalBearerToken: String?,
    ): Result<CbAccountOrderPreviewEntity> = runCatching {
        val cleanPair = pair.trim().uppercase(Locale.US).replace("/", "-")
        val cleanSide = if (side.equals("SELL", ignoreCase = true)) "SELL" else "BUY"
        val amount = baseAmountDecimal.trim().toDoubleOrNull()
        require(amount != null && amount > 0.0) { "Enter a valid positive base quantity." }

        val quote = coinbaseClient.fetchPairQuote(cleanPair).getOrElse { err ->
            throw IllegalStateException("Unable to price $cleanPair from Coinbase Spot API: ${err.message}", err)
        }
        val estimatedUsd = amount * quote.spotUsd
        val policy = ensureAndGetPolicy()
        val policyVerdict = evaluatePolicyOrThrow(
            policy = policy,
            destinationOrPair = cleanPair,
            estimatedUsd = estimatedUsd,
            requireAllowlistMatch = false,
        )

        var status = "PREVIEW_STAGED"
        var boundaryNote = "Staged against live spot $${String.format(Locale.US, "%.2f", quote.spotUsd)} ($policyVerdict). " +
            "Supply Coinbase Account OAuth/CDP token to submit live brokerage order preview."

        val cleanToken = optionalBearerToken?.trim().orEmpty()
        if (cleanToken.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val payload = JSONObject().apply {
                        put("product_id", cleanPair)
                        put("side", cleanSide)
                        put(
                            "order_configuration",
                            JSONObject().put(
                                "market_market_ioc",
                                JSONObject().put("base_size", baseAmountDecimal.trim()),
                            ),
                        )
                    }
                    val req = Request.Builder()
                        .url("https://api.coinbase.com/api/v3/brokerage/orders/preview")
                        .post(payload.toString().toRequestBody("application/json".toMediaType()))
                        .addHeader("Authorization", "Bearer $cleanToken")
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            status = "BROKERAGE_PREVIEW_VERIFIED"
                            boundaryNote = "Coinbase Advanced Trade /orders/preview accepted (HTTP ${resp.code}). Human confirmation required to place."
                        } else {
                            status = "CREDENTIALS_REQUIRED"
                            boundaryNote = "Brokerage API HTTP ${resp.code}; preview kept locally without fake submission."
                        }
                    }
                }.onFailure { err ->
                    status = "CREDENTIALS_REQUIRED"
                    boundaryNote = "Brokerage preview probe failed (${err.message}); staged locally only."
                }
            }
        }

        val record = CbAccountOrderPreviewEntity(
            id = "ord-${UUID.randomUUID().toString().take(8)}",
            orderType = "SPOT_ORDER_PREVIEW",
            productPair = cleanPair,
            side = cleanSide,
            amountLabel = "${baseAmountDecimal.trim()} ${quote.baseSymbol}",
            estimatedUsdValue = estimatedUsd,
            quotePriceUsd = quote.spotUsd,
            status = status,
            authBoundaryNote = boundaryNote,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertAccountOrder(record)
        recordAudit(
            sourceLayer = "COINBASE_ACCOUNT",
            actionType = "ORDER_PREVIEW_STAGED",
            targetOrPair = "$cleanSide $cleanPair",
            amountOrValue = "${record.amountLabel} (~$${String.format(Locale.US, "%.2f", estimatedUsd)})",
            status = status,
            detailSummary = boundaryNote,
            txOrOrderRef = record.id,
        )
        record
    }

    suspend fun stageUsdUsdcConversion(
        amountUsdDecimal: String,
        usdToUsdc: Boolean,
    ): Result<CbAccountOrderPreviewEntity> = runCatching {
        val amount = amountUsdDecimal.trim().toDoubleOrNull()
        require(amount != null && amount > 0.0) { "Enter a valid positive USD/USDC amount." }
        val policy = ensureAndGetPolicy()
        val verdict = evaluatePolicyOrThrow(policy, "USD-USDC", amount, requireAllowlistMatch = false)
        val directionLabel = if (usdToUsdc) "USD -> USDC" else "USDC -> USD"
        val record = CbAccountOrderPreviewEntity(
            id = "conv-${UUID.randomUUID().toString().take(8)}",
            orderType = "USD_USDC_CONVERSION",
            productPair = "USD-USDC",
            side = "CONVERT",
            amountLabel = "${String.format(Locale.US, "%.2f", amount)} ($directionLabel)",
            estimatedUsdValue = amount,
            quotePriceUsd = 1.0,
            status = "PREVIEW_STAGED",
            authBoundaryNote = "1:1 USD/USDC conversion preview staged under Coinbase Account scope ($verdict).",
            createdAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertAccountOrder(record)
        recordAudit(
            sourceLayer = "COINBASE_ACCOUNT",
            actionType = "USD_USDC_CONVERSION_STAGED",
            targetOrPair = directionLabel,
            amountOrValue = "$${String.format(Locale.US, "%.2f", amount)}",
            status = "PREVIEW_STAGED",
            detailSummary = record.authBoundaryNote,
            txOrOrderRef = record.id,
        )
        record
    }

    suspend fun stageInternalPortfolioTransfer(
        assetSymbol: String,
        amountDecimal: String,
        fromPortfolio: String,
        toPortfolio: String,
    ): Result<CbAccountOrderPreviewEntity> = runCatching {
        val cleanAsset = assetSymbol.trim().uppercase(Locale.US).ifBlank { "USDC" }
        val amount = amountDecimal.trim().toDoubleOrNull()
        require(amount != null && amount > 0.0) { "Enter a positive transfer quantity." }
        val estUsd = if (cleanAsset == "USDC" || cleanAsset == "USD") {
            amount
        } else {
            coinbaseClient.fetchPairQuote("$cleanAsset-USD").map { it.spotUsd * amount }.getOrDefault(amount)
        }
        val policy = ensureAndGetPolicy()
        val verdict = evaluatePolicyOrThrow(policy, "$cleanAsset PORTFOLIO_TRANSFER", estUsd, requireAllowlistMatch = false)
        val record = CbAccountOrderPreviewEntity(
            id = "xfer-${UUID.randomUUID().toString().take(8)}",
            orderType = "PORTFOLIO_TRANSFER",
            productPair = "${fromPortfolio.trim().ifBlank { "Primary" }} -> ${toPortfolio.trim().ifBlank { "Treasury" }}",
            side = "TRANSFER",
            amountLabel = "${amountDecimal.trim()} $cleanAsset",
            estimatedUsdValue = estUsd,
            quotePriceUsd = if (amount > 0) estUsd / amount else 0.0,
            status = "CREDENTIALS_REQUIRED",
            authBoundaryNote = "Internal Coinbase portfolio transfer preview staged ($verdict). Requires Coinbase Account session auth.",
            createdAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertAccountOrder(record)
        recordAudit(
            sourceLayer = "COINBASE_ACCOUNT",
            actionType = "PORTFOLIO_TRANSFER_STAGED",
            targetOrPair = record.productPair,
            amountOrValue = record.amountLabel,
            status = "CREDENTIALS_REQUIRED",
            detailSummary = record.authBoundaryNote,
            txOrOrderRef = record.id,
        )
        record
    }

    suspend fun cancelAccountOrderPreview(orderId: String): Result<CbAccountOrderPreviewEntity> = runCatching {
        val existing = dao.getAccountOrdersOnce().firstOrNull { it.id == orderId }
            ?: error("Order preview '$orderId' not found.")
        val updated = existing.copy(
            status = "CANCELLED",
            authBoundaryNote = "Cancelled by operator inside ANIKA Coinbase Control Center.",
        )
        dao.upsertAccountOrder(updated)
        recordAudit(
            sourceLayer = "COINBASE_ACCOUNT",
            actionType = "ORDER_PREVIEW_CANCELLED",
            targetOrPair = updated.productPair,
            amountOrValue = updated.amountLabel,
            status = "CANCELLED",
            detailSummary = "Operator cancelled ${updated.orderType} (${updated.id}).",
            txOrOrderRef = updated.id,
        )
        updated
    }

    suspend fun updateAgentKitPolicy(
        maxTxUsd: Double,
        dailySpendLimitUsd: Double,
        enforceAllowlist: Boolean,
        resetSpentToday: Boolean = false,
    ): Result<CbAgentKitSecurityPolicyEntity> = runCatching {
        require(maxTxUsd > 0.0 && maxTxUsd <= 10_000.0) { "Per-tx USD cap must be between $0.01 and $10,000." }
        require(dailySpendLimitUsd >= maxTxUsd) { "Daily limit must be >= per-tx cap." }
        val current = ensureAndGetPolicy()
        val updated = current.copy(
            maxTxUsd = maxTxUsd,
            dailySpendLimitUsd = dailySpendLimitUsd,
            spentTodayUsd = if (resetSpentToday) 0.0 else current.spentTodayUsd,
            requireHumanApproval = true,
            enforceAllowlist = enforceAllowlist,
            separateAccountAndWalletAuth = true,
            zeroPrivateKeysStored = true,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertSecurityPolicy(updated)
        recordAudit(
            sourceLayer = "AGENTKIT_POLICY",
            actionType = "POLICY_UPDATED",
            targetOrPair = "AgentKit Guardrails",
            amountOrValue = String.format(Locale.US, "Max $%.2f/tx • Daily $%.2f", maxTxUsd, dailySpendLimitUsd),
            status = "COMPLETED",
            detailSummary = "Allowlist=${enforceAllowlist}; HumanApproval=LOCKED_TRUE; SeparateAuth=TRUE; ZeroKeys=TRUE.",
            txOrOrderRef = updated.id,
        )
        updated
    }

    suspend fun addAllowedDestination(
        address: String,
        label: String,
        category: String,
    ): Result<CbAllowedDestinationEntity> = runCatching {
        val cleanAddr = address.trim()
        require(Regex("^0x[a-fA-F0-9]{40}$").matches(cleanAddr)) { "Enter a valid 42-character 0x EVM address." }
        val entry = CbAllowedDestinationEntity(
            id = "dest-${UUID.randomUUID().toString().take(8)}",
            address = cleanAddr,
            label = label.trim().ifBlank { "Custom Base Destination" },
            category = category.trim().uppercase(Locale.US).ifBlank { "CONTRACT" },
            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
            isAllowed = true,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertAllowedDestination(entry)
        recordAudit(
            sourceLayer = "AGENTKIT_POLICY",
            actionType = "DESTINATION_ALLOWLISTED",
            targetOrPair = cleanAddr,
            amountOrValue = entry.category,
            status = "ALLOWLISTED",
            detailSummary = "Added '${entry.label}' to Base (8453) destination allowlist.",
            txOrOrderRef = entry.id,
        )
        entry
    }

    suspend fun toggleAllowedDestination(destinationId: String): Result<CbAllowedDestinationEntity> = runCatching {
        val existing = dao.getAllowedDestinationsOnce().firstOrNull { it.id == destinationId }
            ?: error("Allowlist entry not found.")
        val updated = existing.copy(isAllowed = !existing.isAllowed)
        dao.upsertAllowedDestination(updated)
        recordAudit(
            sourceLayer = "AGENTKIT_POLICY",
            actionType = "DESTINATION_TOGGLED",
            targetOrPair = updated.address,
            amountOrValue = if (updated.isAllowed) "ENABLED" else "DISABLED",
            status = "COMPLETED",
            detailSummary = "${updated.label} allowlist status -> ${updated.isAllowed}.",
            txOrOrderRef = updated.id,
        )
        updated
    }

    suspend fun syncBaseWalletBalances(
        ownerAddress: String,
        customRpcUrl: String? = null,
    ): Result<BaseAddressRpcTelemetry> = runCatching {
        val cleanOwner = ownerAddress.trim().ifBlank { LeonardGarciaRegistry.VALIDATOR_ADDRESS }
        require(Regex("^0x[a-fA-F0-9]{40}$").matches(cleanOwner)) { "Invalid EVM address: $cleanOwner" }

        val telemetry = baseRpcClient.fetchAddressTelemetry(cleanOwner, customRpcUrl).getOrThrow()
        val usdcCheck = baseRpcClient.verifyTokenCollateral(
            contractAddress = BASE_USDC_ADDRESS,
            ownerAddress = cleanOwner,
            tokenId = "0",
            standard = "ERC20",
            customRpcUrl = customRpcUrl,
        ).getOrNull()
        val anikaCheck = baseRpcClient.verifyTokenCollateral(
            contractAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
            ownerAddress = cleanOwner,
            tokenId = "0",
            standard = "ERC20",
            customRpcUrl = customRpcUrl,
        ).getOrNull()

        val now = System.currentTimeMillis()
        dao.upsertBaseAssetLink(
            CbBaseAssetLinkEntity(
                id = "asset-base-eth",
                assetSymbol = "ETH",
                assetName = "Base Ether (Native Gas)",
                standard = "NATIVE_ETH",
                contractAddress = "0xEeeeeEeeeEeEeeEeEeEeeEEEeeeeEeeeeeeeEEeE",
                ownerAddress = cleanOwner,
                balanceLabel = "${telemetry.ethBalanceFormatted} (nonce=${telemetry.txCount})",
                linkedDivision = "ANIKA Core Treasury",
                linkedProjectOrIpTitle = "Base L2 Settlement Gas",
                verificationStatus = "RPC_VERIFIED",
                updatedAtEpochMs = now,
            ),
        )
        if (usdcCheck != null) {
            val formattedUsdc = formatSmallestUnits(usdcCheck.balanceRaw, 6, "USDC")
            dao.upsertBaseAssetLink(
                CbBaseAssetLinkEntity(
                    id = "asset-base-usdc",
                    assetSymbol = "USDC",
                    assetName = "USD Coin (Base Mainnet)",
                    standard = "ERC-20",
                    contractAddress = BASE_USDC_ADDRESS,
                    ownerAddress = cleanOwner,
                    balanceLabel = formattedUsdc,
                    linkedDivision = "ANIKA Finance & Payments",
                    linkedProjectOrIpTitle = "Treasury Settlement Rail",
                    verificationStatus = "RPC_VERIFIED",
                    updatedAtEpochMs = now + 1,
                ),
            )
        }
        if (anikaCheck != null) {
            val formattedAnika = formatSmallestUnits(anikaCheck.balanceRaw, 18, "ANIKA")
            dao.upsertBaseAssetLink(
                CbBaseAssetLinkEntity(
                    id = "asset-base-anika",
                    assetSymbol = "\$ANIKA",
                    assetName = "AnikaToken Ecosystem Utility",
                    standard = "ERC-20",
                    contractAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                    ownerAddress = cleanOwner,
                    balanceLabel = formattedAnika,
                    linkedDivision = "Garcia Sounds & IP-Liquidator",
                    linkedProjectOrIpTitle = "90s Southern Hip-Hop × West Coast Heavy",
                    verificationStatus = "RPC_VERIFIED",
                    updatedAtEpochMs = now + 2,
                ),
            )
        }

        recordAudit(
            sourceLayer = "COINBASE_WALLET",
            actionType = "BASE_WALLET_SYNCED",
            targetOrPair = cleanOwner,
            amountOrValue = telemetry.ethBalanceFormatted,
            status = "RPC_VERIFIED",
            detailSummary = "Synced Base Mainnet (8453) telemetry via ${telemetry.rpcEndpoint}. Nonce=${telemetry.txCount}.",
            txOrOrderRef = cleanOwner,
        )
        telemetry
    }

    suspend fun linkBaseAssetToAnika(
        assetSymbol: String,
        assetName: String,
        standard: String,
        contractAddress: String,
        ownerAddress: String,
        linkedDivision: String,
        linkedProjectOrIpTitle: String,
    ): Result<CbBaseAssetLinkEntity> = runCatching {
        val cleanContract = contractAddress.trim()
        require(Regex("^0x[a-fA-F0-9]{40}$").matches(cleanContract)) { "Enter a valid 42-char 0x contract address." }
        val cleanOwner = ownerAddress.trim().ifBlank { LeonardGarciaRegistry.VALIDATOR_ADDRESS }
        val entry = CbBaseAssetLinkEntity(
            id = "asset-${UUID.randomUUID().toString().take(8)}",
            assetSymbol = assetSymbol.trim().uppercase(Locale.US).ifBlank { "TOKEN" },
            assetName = assetName.trim().ifBlank { "Linked Base Asset" },
            standard = standard.trim().ifBlank { "ERC-20" },
            contractAddress = cleanContract,
            ownerAddress = cleanOwner,
            balanceLabel = "Linked in ANIKA Registry",
            linkedDivision = linkedDivision.trim().ifBlank { "ANIKA Studio" },
            linkedProjectOrIpTitle = linkedProjectOrIpTitle.trim().ifBlank { "Registered Asset" },
            verificationStatus = "INDEXED",
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertBaseAssetLink(entry)
        recordAudit(
            sourceLayer = "COINBASE_WALLET",
            actionType = "ASSET_LINKED_TO_REGISTRY",
            targetOrPair = "${entry.assetSymbol} -> ${entry.linkedProjectOrIpTitle}",
            amountOrValue = entry.standard,
            status = "COMPLETED",
            detailSummary = "Linked ${entry.contractAddress} to ${entry.linkedDivision}.",
            txOrOrderRef = entry.id,
        )
        entry
    }

    suspend fun createPaymentInvoice(
        title: String,
        assetSymbol: String,
        amountDecimal: String,
        recipientAddress: String,
    ): Result<CbPaymentInvoiceEntity> = runCatching {
        val cleanRecipient = recipientAddress.trim()
        require(Regex("^0x[a-fA-F0-9]{40}$").matches(cleanRecipient)) { "Recipient must be a valid 42-char Base 0x address." }
        val amount = amountDecimal.trim().toDoubleOrNull()
        require(amount != null && amount > 0.0) { "Enter a valid positive payment amount." }

        val normalizedAsset = assetSymbol.trim().uppercase(Locale.US)
        val (contractAddress, calldata, eip681, estUsd) = when (normalizedAsset) {
            "ETH" -> {
                val wei = toSmallestUnits(amountDecimal.trim(), 18)
                val uri = "ethereum:$cleanRecipient@8453?value=$wei"
                Quad(null, "0x", uri, amount * fetchEthUsdFallback())
            }
            "\$ANIKA", "ANIKA" -> {
                val units = toSmallestUnits(amountDecimal.trim(), 18)
                val data = encodeErc20TransferCalldata(cleanRecipient, amountDecimal.trim(), 18)
                val uri = "ethereum:${AnikaSeedData.ANIKA_TOKEN_ADDRESS}@8453/transfer?address=$cleanRecipient&uint256=$units"
                Quad(AnikaSeedData.ANIKA_TOKEN_ADDRESS, data, uri, amount * 0.01)
            }
            else -> {
                val units = toSmallestUnits(amountDecimal.trim(), 6)
                val data = encodeErc20TransferCalldata(cleanRecipient, amountDecimal.trim(), 6)
                val uri = "ethereum:$BASE_USDC_ADDRESS@8453/transfer?address=$cleanRecipient&uint256=$units"
                Quad(BASE_USDC_ADDRESS, data, uri, amount)
            }
        }

        val policy = ensureAndGetPolicy()
        val policyNote = evaluatePolicyOrThrow(
            policy = policy,
            destinationOrPair = cleanRecipient,
            estimatedUsd = estUsd,
            requireAllowlistMatch = true,
        )

        val invoice = CbPaymentInvoiceEntity(
            id = "inv-${UUID.randomUUID().toString().take(8)}",
            title = title.trim().ifBlank { "ANIKA Base Settlement ($normalizedAsset)" },
            assetSymbol = if (normalizedAsset == "ANIKA") "\$ANIKA" else normalizedAsset,
            amountDecimal = amountDecimal.trim(),
            estimatedUsd = estUsd,
            recipientAddress = cleanRecipient,
            contractAddress = contractAddress,
            eip681Uri = eip681,
            calldataHex = calldata,
            status = "INVOICE_OPEN",
            txHash = null,
            verifiedBlockNumber = null,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertPaymentInvoice(invoice)
        recordAudit(
            sourceLayer = "PAYMENT_ENGINE",
            actionType = "INVOICE_CREATED",
            targetOrPair = cleanRecipient,
            amountOrValue = "${invoice.amountDecimal} ${invoice.assetSymbol}",
            status = "INVOICE_OPEN",
            detailSummary = "Built Base EIP-681 payment request ($policyNote).",
            txOrOrderRef = invoice.id,
        )
        invoice
    }

    suspend fun recordInvoiceWalletDispatch(
        invoiceId: String,
        txHashOrNull: String?,
        errorOrNull: String?,
    ) {
        val existing = dao.getPaymentInvoicesOnce().firstOrNull { it.id == invoiceId } ?: return
        val updated = if (!txHashOrNull.isNullOrBlank()) {
            existing.copy(status = "PENDING_MEMPOOL", txHash = txHashOrNull.trim())
        } else {
            existing.copy(status = "INVOICE_OPEN")
        }
        dao.upsertPaymentInvoice(updated)
        recordAudit(
            sourceLayer = "PAYMENT_ENGINE",
            actionType = if (!txHashOrNull.isNullOrBlank()) "WALLET_TX_DISPATCHED" else "WALLET_SIGN_DECLINED",
            targetOrPair = existing.recipientAddress,
            amountOrValue = "${existing.amountDecimal} ${existing.assetSymbol}",
            status = updated.status,
            detailSummary = txHashOrNull ?: (errorOrNull ?: "Coinbase Wallet signature declined"),
            txOrOrderRef = txHashOrNull ?: invoiceId,
        )
    }

    suspend fun reconcilePaymentTxOnBase(
        invoiceId: String?,
        txHash: String,
        customRpcUrl: String? = null,
    ): Result<BaseTxVerificationResult> = runCatching {
        val res = baseRpcClient.verifyTransaction(txHash.trim(), customRpcUrl).getOrThrow()
        if (!invoiceId.isNullOrBlank()) {
            val inv = dao.getPaymentInvoicesOnce().firstOrNull { it.id == invoiceId }
            if (inv != null) {
                val mappedStatus = when (res.statusLabel) {
                    "CONFIRMED" -> "CONFIRMED_ONCHAIN"
                    "REVERTED" -> "REVERTED"
                    else -> res.statusLabel
                }
                dao.upsertPaymentInvoice(
                    inv.copy(
                        status = mappedStatus,
                        txHash = res.txHash,
                        verifiedBlockNumber = res.blockNumber,
                    ),
                )
            }
        }
        recordAudit(
            sourceLayer = "PAYMENT_ENGINE",
            actionType = "BASE_TX_VERIFIED",
            targetOrPair = res.txHash,
            amountOrValue = res.valueEthFormatted ?: "0 ETH",
            status = res.statusLabel,
            detailSummary = "Base RPC check: ${res.statusLabel} (block=${res.blockNumber ?: "pending"}, to=${res.toAddress ?: "deploy"}).",
            txOrOrderRef = res.txHash,
        )
        res
    }

    suspend fun inspectSmartContract(
        contractAddress: String,
        ownerAddress: String,
        standard: String = "ERC20",
        tokenId: String = "1",
        customRpcUrl: String? = null,
    ): Result<TokenCollateralCheckResult> = runCatching {
        val res = baseRpcClient.verifyTokenCollateral(
            contractAddress = contractAddress.trim(),
            ownerAddress = ownerAddress.trim().ifBlank { LeonardGarciaRegistry.VALIDATOR_ADDRESS },
            tokenId = tokenId,
            standard = standard,
            customRpcUrl = customRpcUrl,
        ).getOrThrow()
        recordAudit(
            sourceLayer = "CONTRACT_WORKBENCH",
            actionType = "CONTRACT_BYTECODE_INSPECTED",
            targetOrPair = res.contractAddress,
            amountOrValue = "bytecode=${res.contractHasBytecode}, bal=${res.balanceRaw}",
            status = if (res.contractHasBytecode) "DEPLOYED" else "NO_BYTECODE",
            detailSummary = "Inspected ${res.standard} contract for ${res.ownerAddress} on ${res.rpcEndpoint}.",
            txOrOrderRef = res.contractAddress,
        )
        res
    }

    suspend fun constructWalletTxPreview(
        label: String,
        toAddress: String,
        ethValueDecimal: String,
        calldataHex: String,
        estimatedUsd: Double,
    ): Result<StagedWalletTxPreview> = runCatching {
        val cleanTo = toAddress.trim()
        require(Regex("^0x[a-fA-F0-9]{40}$").matches(cleanTo)) { "Destination must be a valid 42-char 0x address." }
        val cleanData = calldataHex.trim().let {
            if (it.isBlank()) "0x" else if (it.startsWith("0x")) it else "0x$it"
        }
        val weiHex = LeonardGarciaRegistry.ethDecimalToWeiHex(ethValueDecimal.ifBlank { "0" })
        val policy = ensureAndGetPolicy()
        val allowlisted = isAddressAllowlisted(cleanTo)
        val verdict = evaluatePolicyOrThrow(
            policy = policy,
            destinationOrPair = cleanTo,
            estimatedUsd = estimatedUsd,
            requireAllowlistMatch = true,
        )
        val preview = StagedWalletTxPreview(
            id = "txp-${UUID.randomUUID().toString().take(8)}",
            label = label.trim().ifBlank { "Base Smart Contract Call" },
            toAddress = cleanTo,
            valueEthDecimal = ethValueDecimal.ifBlank { "0" },
            valueWeiHex = weiHex,
            calldataHex = cleanData,
            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
            estimatedUsd = estimatedUsd,
            isAllowlisted = allowlisted,
            policyVerdict = verdict,
            requiresHumanApproval = true,
        )
        recordAudit(
            sourceLayer = "CONTRACT_WORKBENCH",
            actionType = "WALLET_TX_PREVIEW_BUILT",
            targetOrPair = cleanTo,
            amountOrValue = "${preview.valueEthDecimal} ETH (~$${String.format(Locale.US, "%.2f", estimatedUsd)})",
            status = "AWAITING_HUMAN_APPROVAL",
            detailSummary = "${preview.label} | selector=${cleanData.take(10)} | $verdict",
            txOrOrderRef = preview.id,
        )
        preview
    }

    suspend fun analyzeStagedTransaction(preview: StagedWalletTxPreview): Result<AiTxAnalysisReport> {
        val policy = ensureAndGetPolicy()
        val result = aiAnalystClient.analyzeTransactionBeforeApproval(
            txLabel = preview.label,
            toAddress = preview.toAddress,
            ethValueDecimal = preview.valueEthDecimal,
            calldataHex = preview.calldataHex,
            chainId = preview.chainId,
            isAllowlisted = preview.isAllowlisted,
            estimatedUsd = preview.estimatedUsd,
            policyMaxTxUsd = policy.maxTxUsd,
        )
        result.onSuccess { report ->
            recordAudit(
                sourceLayer = "AI_ANALYST",
                actionType = "PRE_SIGNATURE_TX_ANALYZED",
                targetOrPair = preview.toAddress,
                amountOrValue = "Risk: ${report.riskLevel}",
                status = "COMPLETED",
                detailSummary = "${report.modelUsed}: ${report.summary}",
                txOrOrderRef = preview.id,
            )
        }
        return result
    }

    suspend fun analyzePortfolioAndIpValuation(
        marketQuotesSummary: String,
        linkedAssetsSummary: String,
        ipValuationsSummary: String,
    ): Result<AiPortfolioValuationReport> {
        val result = aiAnalystClient.analyzePortfolioAndIpValuation(
            marketQuotesSummary = marketQuotesSummary,
            linkedAssetsSummary = linkedAssetsSummary,
            ipValuationsSummary = ipValuationsSummary,
        )
        result.onSuccess { report ->
            recordAudit(
                sourceLayer = "AI_ANALYST",
                actionType = "INDICATIVE_PORTFOLIO_ANALYSIS",
                targetOrPair = "Coinbase + Base + IP Catalog",
                amountOrValue = report.modelUsed,
                status = "COMPLETED",
                detailSummary = "Indicative AI portfolio synthesis completed (not a certified appraisal).",
                txOrOrderRef = "AI-VAL-${UUID.randomUUID().toString().take(6)}",
            )
        }
        return result
    }

    private suspend fun ensureAndGetPolicy(): CbAgentKitSecurityPolicyEntity {
        dao.getSecurityPolicyOnce()?.let { return it }
        ensureSeeded()
        return dao.getSecurityPolicyOnce() ?: CbAgentKitSecurityPolicyEntity(
            id = DEFAULT_POLICY_ID,
            maxTxUsd = 250.0,
            dailySpendLimitUsd = 1000.0,
            spentTodayUsd = 0.0,
            requireHumanApproval = true,
            enforceAllowlist = true,
            separateAccountAndWalletAuth = true,
            zeroPrivateKeysStored = true,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
    }

    private suspend fun isAddressAllowlisted(address: String): Boolean {
        val clean = address.trim()
        return dao.getAllowedDestinationsOnce().any {
            it.isAllowed && it.address.equals(clean, ignoreCase = true)
        }
    }

    private suspend fun evaluatePolicyOrThrow(
        policy: CbAgentKitSecurityPolicyEntity,
        destinationOrPair: String,
        estimatedUsd: Double,
        requireAllowlistMatch: Boolean,
    ): String {
        if (!policy.requireHumanApproval || !policy.zeroPrivateKeysStored || !policy.separateAccountAndWalletAuth) {
            throw SecurityException("Invariant violation: Human approval, zero-key storage, and Account/Wallet auth separation cannot be disabled.")
        }
        if (estimatedUsd > policy.maxTxUsd) {
            recordAudit(
                sourceLayer = "AGENTKIT_POLICY",
                actionType = "TX_BLOCKED_CAP_EXCEEDED",
                targetOrPair = destinationOrPair,
                amountOrValue = String.format(Locale.US, "$%.2f > $%.2f", estimatedUsd, policy.maxTxUsd),
                status = "BLOCKED_BY_POLICY",
                detailSummary = "Blocked: estimated value $${String.format(Locale.US, "%.2f", estimatedUsd)} exceeds per-tx AgentKit cap $${String.format(Locale.US, "%.2f", policy.maxTxUsd)}.",
                txOrOrderRef = policy.id,
            )
            throw SecurityException("Blocked by AgentKit policy: $${String.format(Locale.US, "%.2f", estimatedUsd)} exceeds per-tx cap $${String.format(Locale.US, "%.2f", policy.maxTxUsd)}.")
        }
        if (policy.spentTodayUsd + estimatedUsd > policy.dailySpendLimitUsd) {
            recordAudit(
                sourceLayer = "AGENTKIT_POLICY",
                actionType = "TX_BLOCKED_DAILY_LIMIT",
                targetOrPair = destinationOrPair,
                amountOrValue = String.format(Locale.US, "$%.2f", estimatedUsd),
                status = "BLOCKED_BY_POLICY",
                detailSummary = "Blocked: daily spend limit $${String.format(Locale.US, "%.2f", policy.dailySpendLimitUsd)} would be exceeded.",
                txOrOrderRef = policy.id,
            )
            throw SecurityException("Blocked by AgentKit policy: daily limit $${String.format(Locale.US, "%.2f", policy.dailySpendLimitUsd)} reached.")
        }
        if (requireAllowlistMatch && policy.enforceAllowlist && !isAddressAllowlisted(destinationOrPair)) {
            recordAudit(
                sourceLayer = "AGENTKIT_POLICY",
                actionType = "TX_BLOCKED_ALLOWLIST",
                targetOrPair = destinationOrPair,
                amountOrValue = String.format(Locale.US, "$%.2f", estimatedUsd),
                status = "BLOCKED_BY_POLICY",
                detailSummary = "Blocked: destination $destinationOrPair is not in the Base allowlist.",
                txOrOrderRef = policy.id,
            )
            throw SecurityException("Blocked by AgentKit allowlist: add & enable $destinationOrPair in Security & Audit Center first.")
        }
        return "Passed AgentKit policy (Human Approval Required)"
    }

    private suspend fun fetchEthUsdFallback(): Double {
        return coinbaseClient.fetchPairQuote("ETH-USD").map { it.spotUsd }.getOrDefault(3000.0)
    }

    private suspend fun recordAudit(
        sourceLayer: String,
        actionType: String,
        targetOrPair: String,
        amountOrValue: String,
        status: String,
        detailSummary: String,
        txOrOrderRef: String,
    ) {
        dao.insertControlAuditEvent(
            CbControlAuditEventEntity(
                id = "audit-${UUID.randomUUID().toString().take(8)}",
                sourceLayer = sourceLayer,
                actionType = actionType,
                targetOrPair = targetOrPair,
                amountOrValue = amountOrValue,
                status = status,
                detailSummary = detailSummary,
                txOrOrderRef = txOrOrderRef,
                timestampEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    private data class Quad(
        val contract: String?,
        val calldata: String,
        val eip681: String,
        val usdEstimate: Double,
    )

    fun toSmallestUnits(amountDecimal: String, decimals: Int): BigInteger {
        val bd = amountDecimal.trim().toBigDecimalOrNull()?.coerceAtLeast(BigDecimal.ZERO) ?: BigDecimal.ZERO
        val factor = BigDecimal.TEN.pow(decimals)
        return bd.multiply(factor).toBigInteger()
    }

    fun encodeErc20TransferCalldata(
        recipientAddress: String,
        amountDecimal: String,
        decimals: Int,
    ): String {
        val cleanRecipient = recipientAddress.trim().removePrefix("0x").lowercase(Locale.US).padStart(64, '0')
        val units = toSmallestUnits(amountDecimal, decimals)
        val encodedAmount = units.toString(16).padStart(64, '0')
        return "0xa9059cbb$cleanRecipient$encodedAmount"
    }

    private fun formatSmallestUnits(raw: String, decimals: Int, symbol: String): String {
        val units = raw.trim().toBigIntegerOrNull() ?: return "0 $symbol"
        val bd = BigDecimal(units).divide(BigDecimal.TEN.pow(decimals), 4, RoundingMode.DOWN).stripTrailingZeros()
        return if (bd.compareTo(BigDecimal.ZERO) == 0) "0 $symbol" else "${bd.toPlainString()} $symbol"
    }
}
