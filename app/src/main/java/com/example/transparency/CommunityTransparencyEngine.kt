package com.example.transparency

import com.example.data.model.AnikaSeedData
import com.example.data.model.LedgerAuditEntry
import com.example.data.model.OnchainDeploymentRecord
import com.example.data.model.VerifiedAssetRecord
import com.example.lending.BaseIpCategory
import com.example.lending.BaseIpHierarchySnapshot
import com.example.lending.IpValuationEngine
import com.example.ui.components.IpCollateralUiState
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.EtherscanTxSummary
import com.example.wallet.GoogleWeeklySettlementEngine
import com.example.wallet.HttpBaseRpcClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class ArchitectureLayer(
    val stepNumber: Int,
    val title: String,
    val componentLabel: String,
    val protocolSummary: String,
) {
    CHAIN_INDEXING(
        stepNumber = 1,
        title = "Base 8453 RPC & DEX Feed",
        componentLabel = "eth_call • DexScreener • GeckoTerminal",
        protocolSummary = "Reads live \$ANIKA (0x960B...5bAB) balanceOf, totalSupply, decimals, and Base DEX liquidity pools without mock quotes.",
    ),
    VALUATION_VAULT(
        stepNumber = 2,
        title = "VAULT IP Collateral Engine",
        componentLabel = "IPCollateralVault (0x1acD...5e55) • Room v11",
        protocolSummary = "Verifies VAULT bytecode on Base L2 and computes 50% borrowing base capacity vs. active recorded collateral liens.",
    ),
    PUBLIC_PROVENANCE(
        stepNumber = 3,
        title = "Community Proof & BaseScan",
        componentLabel = "Etherscan V2 • eth_getTransactionReceipt • BaseScan",
        protocolSummary = "Deduplicates treasury & contract hashes into an auditable feed with live RPC receipt checks and BaseScan explorer links.",
    ),
}

enum class AnikaMarketPriceStatus {
    LIVE_DEX_PAIR,
    NO_ACTIVE_MARKET_FEED,
    RPC_ERROR,
    NOT_FETCHED,
}

data class AnikaTokenValuationTelemetry(
    val tokenAddress: String = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
    val treasuryAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val holderBalanceFormatted: String = "Pending Base RPC sync",
    val holderBalanceDecimal: Double = 0.0,
    val totalSupplyDecimal: Double = 0.0,
    val treasurySupplySharePct: Double = 0.0,
    val decimals: Int = 18,
    val contractHasBytecode: Boolean = false,
    val contractBytecodeBytes: Int = 0,
    val spotPriceUsd: Double? = null,
    val holdingValueUsd: Double? = null,
    val fdvUsd: Double? = null,
    val liquidityUsd: Double? = null,
    val dexPairLabel: String? = null,
    val dexPairUrl: String? = null,
    val priceStatus: AnikaMarketPriceStatus = AnikaMarketPriceStatus.NOT_FETCHED,
    val priceStatusMessage: String = "Tap Refresh to query Base Mainnet RPC & live DEX liquidity feeds.",
    val rpcEndpointUsed: String = HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
    val blockNumber: Long = 0L,
) {
    val baseScanTokenUrl: String
        get() = "https://basescan.org/token/$tokenAddress"

    val baseScanHolderUrl: String
        get() = "https://basescan.org/token/$tokenAddress?a=$treasuryAddress"
}

data class VaultCollateralAssetItem(
    val id: String,
    val title: String,
    val identifier: String,
    val categoryLabel: String,
    val valuationUsd: Double,
    val borrowingBaseUsd: Double,
    val encumberedUsd: Double,
    val availableUsd: Double,
    val statusBadge: String,
    val explorerUrl: String? = null,
)

data class VaultTransparencySnapshot(
    val vaultAddress: String = AnikaSeedData.IP_VAULT_ADDRESS,
    val vaultBytecodeVerified: Boolean = false,
    val vaultBytecodeBytes: Int = 0,
    val activeAssetCount: Int = 0,
    val totalCollateralValuationUsd: Double = 0.0,
    val totalBorrowingBaseUsd: Double = 0.0,
    val totalEncumberedLiensUsd: Double = 0.0,
    val availableBorrowingCapacityUsd: Double = 0.0,
    val utilizationPercent: Double = 0.0,
    val activeAssets: List<VaultCollateralAssetItem> = emptyList(),
) {
    val baseScanVaultUrl: String
        get() = "https://basescan.org/address/$vaultAddress"
}

enum class TransparencyTxCategory(val label: String) {
    ALL("All"),
    TOKEN("\$ANIKA"),
    VAULT("VAULT / IP"),
    TREASURY("Treasury"),
    LIVE_INDEXED("Live V2"),
}

enum class TransparencyTxSource(val badge: String) {
    LIVE_ETHERSCAN_V2("LIVE V2"),
    APP_ONCHAIN("APP TX"),
    BASESCAN_VERIFIED("BASESCAN"),
    AUDIT_ANCHOR("LEDGER"),
}

data class TransparencyTxItem(
    val txHash: String,
    val actionTitle: String,
    val category: TransparencyTxCategory,
    val source: TransparencyTxSource,
    val fromAddressOrLabel: String,
    val toAddressOrLabel: String,
    val valueLabel: String,
    val feeOrBlockLabel: String,
    val ageOrTimestampLabel: String,
    val statusLabel: String,
    val baseScanTxUrl: String = "https://basescan.org/tx/$txHash",
) {
    val shortHash: String
        get() = if (txHash.length > 16) "${txHash.take(10)}...${txHash.takeLast(6)}" else txHash
}

data class CommunityTransparencyUiState(
    val isRefreshing: Boolean = false,
    val activeHolderAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val selectedArchitectureLayer: ArchitectureLayer = ArchitectureLayer.CHAIN_INDEXING,
    val selectedTxFilter: TransparencyTxCategory = TransparencyTxCategory.ALL,
    val showArchitectureDiagram: Boolean = true,
    val tokenTelemetry: AnikaTokenValuationTelemetry = AnikaTokenValuationTelemetry(),
    val vaultSnapshot: VaultTransparencySnapshot = VaultTransparencySnapshot(),
    val transactions: List<TransparencyTxItem> = emptyList(),
    val verifyingTxHash: String? = null,
    val verifiedTxReceipt: BaseTxVerificationResult? = null,
    val baseBlockNumber: Long = 0L,
    val etherscanV2Configured: Boolean = false,
    val lastSyncedUtc: String? = null,
    val errorMessage: String? = null,
) {
    val filteredTransactions: List<TransparencyTxItem>
        get() = CommunityTransparencyAggregator.filterTransactions(transactions, selectedTxFilter)
}

interface CommunityTransparencyClient {
    suspend fun fetchLiveTokenValuation(
        holderAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
        customRpcUrl: String? = null,
    ): Result<AnikaTokenValuationTelemetry>

    suspend fun verifyVaultBytecode(
        vaultAddress: String = AnikaSeedData.IP_VAULT_ADDRESS,
        customRpcUrl: String? = null,
    ): Result<Pair<Boolean, Int>>
}

class HttpCommunityTransparencyClient(
    private val defaultRpcUrl: String = HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build(),
) : CommunityTransparencyClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun fetchLiveTokenValuation(
        holderAddress: String,
        customRpcUrl: String?,
    ): Result<AnikaTokenValuationTelemetry> = withContext(Dispatchers.IO) {
        try {
            val cleanHolder = holderAddress.trim().ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
            require(Regex("^0x[a-fA-F0-9]{40}$").matches(cleanHolder)) {
                "Invalid EVM holder address: $cleanHolder"
            }
            val tokenAddr = AnikaSeedData.ANIKA_TOKEN_ADDRESS

            val (blockHex, endpointUsed) = rpcCallWithFailover(
                primaryRpc = customRpcUrl,
                method = "eth_blockNumber",
                params = JSONArray(),
            )
            val blockNum = parseHexBigInteger(blockHex).toLong()

            val (codeHex, _) = rpcCallWithFailover(
                primaryRpc = customRpcUrl,
                method = "eth_getCode",
                params = JSONArray().put(tokenAddr).put("latest"),
            )
            val cleanCode = codeHex.trim().removePrefix("0x")
            val bytecodeLen = cleanCode.length / 2
            val hasCode = bytecodeLen > 0

            val decimalsHex = if (hasCode) {
                runCatching {
                    rpcCallWithFailover(
                        primaryRpc = customRpcUrl,
                        method = "eth_call",
                        params = JSONArray()
                            .put(JSONObject().put("to", tokenAddr).put("data", ERC20_DECIMALS_SELECTOR))
                            .put("latest"),
                    ).first
                }.getOrDefault("0x12")
            } else {
                "0x12"
            }
            val decimals = parseHexBigInteger(decimalsHex).toInt().coerceIn(0, 36).let {
                if (it == 0 && decimalsHex == "0x") 18 else it
            }

            val balHex = if (hasCode) {
                runCatching {
                    rpcCallWithFailover(
                        primaryRpc = customRpcUrl,
                        method = "eth_call",
                        params = JSONArray()
                            .put(
                                JSONObject()
                                    .put("to", tokenAddr)
                                    .put("data", HttpBaseRpcClient.encodeBalanceOfCalldata(cleanHolder)),
                            )
                            .put("latest"),
                    ).first
                }.getOrDefault("0x0")
            } else {
                "0x0"
            }

            val supplyHex = if (hasCode) {
                runCatching {
                    rpcCallWithFailover(
                        primaryRpc = customRpcUrl,
                        method = "eth_call",
                        params = JSONArray()
                            .put(JSONObject().put("to", tokenAddr).put("data", ERC20_TOTAL_SUPPLY_SELECTOR))
                            .put("latest"),
                    ).first
                }.getOrDefault("0x0")
            } else {
                "0x0"
            }

            val rawBalance = parseHexBigInteger(balHex)
            val rawSupply = parseHexBigInteger(supplyHex)
            val divisor = BigDecimal.TEN.pow(decimals)

            val holderDec = BigDecimal(rawBalance).divide(divisor, 4, RoundingMode.DOWN).toDouble()
            val supplyDec = BigDecimal(rawSupply).divide(divisor, 4, RoundingMode.DOWN).toDouble()
            val sharePct = if (supplyDec > 0.0) {
                ((holderDec / supplyDec) * 100.0).coerceIn(0.0, 100.0)
            } else {
                0.0
            }

            val numberFmt = NumberFormat.getNumberInstance(Locale.US).apply {
                maximumFractionDigits = 2
            }
            val formattedBalance = "${numberFmt.format(holderDec)} \$ANIKA"

            val dexQuote = fetchDexScreenerBaseQuote(tokenAddr)
                ?: fetchGeckoTerminalBaseQuote(tokenAddr)

            val (priceStatus, statusMsg, holdingValUsd, fdvValUsd) = if (dexQuote != null && dexQuote.priceUsd > 0.0) {
                val hVal = holderDec * dexQuote.priceUsd
                val fdv = dexQuote.fdvUsd ?: if (supplyDec > 0.0) supplyDec * dexQuote.priceUsd else null
                Quadruple(
                    AnikaMarketPriceStatus.LIVE_DEX_PAIR,
                    "Live Base DEX feed via ${dexQuote.pairLabel} at Base block #$blockNum",
                    hVal,
                    fdv,
                )
            } else {
                Quadruple(
                    AnikaMarketPriceStatus.NO_ACTIVE_MARKET_FEED,
                    "Verified ${numberFmt.format(holderDec)} \$ANIKA on Base L2 (#$blockNum). No active USD DEX liquidity pool returned by DexScreener or GeckoTerminal.",
                    null,
                    null,
                )
            }

            Result.success(
                AnikaTokenValuationTelemetry(
                    tokenAddress = tokenAddr,
                    treasuryAddress = cleanHolder,
                    holderBalanceFormatted = formattedBalance,
                    holderBalanceDecimal = holderDec,
                    totalSupplyDecimal = supplyDec,
                    treasurySupplySharePct = sharePct,
                    decimals = decimals,
                    contractHasBytecode = hasCode,
                    contractBytecodeBytes = bytecodeLen,
                    spotPriceUsd = dexQuote?.priceUsd,
                    holdingValueUsd = holdingValUsd,
                    fdvUsd = fdvValUsd,
                    liquidityUsd = dexQuote?.liquidityUsd,
                    dexPairLabel = dexQuote?.pairLabel,
                    dexPairUrl = dexQuote?.pairUrl,
                    priceStatus = priceStatus,
                    priceStatusMessage = statusMsg,
                    rpcEndpointUsed = endpointUsed,
                    blockNumber = blockNum,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun verifyVaultBytecode(
        vaultAddress: String,
        customRpcUrl: String?,
    ): Result<Pair<Boolean, Int>> = withContext(Dispatchers.IO) {
        try {
            val cleanAddr = vaultAddress.trim()
            require(Regex("^0x[a-fA-F0-9]{40}$").matches(cleanAddr)) {
                "Invalid vault address: $cleanAddr"
            }
            val (codeHex, _) = rpcCallWithFailover(
                primaryRpc = customRpcUrl,
                method = "eth_getCode",
                params = JSONArray().put(cleanAddr).put("latest"),
            )
            val stripped = codeHex.trim().removePrefix("0x")
            val byteLen = stripped.length / 2
            Result.success((byteLen > 0) to byteLen)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchDexScreenerBaseQuote(tokenAddress: String): DexPoolQuote? {
        return runCatching {
            val url = "https://api.dexscreener.com/latest/dex/tokens/$tokenAddress"
            val raw = httpGet(url)
            parseDexScreenerQuote(raw)
        }.getOrNull()
    }

    private fun fetchGeckoTerminalBaseQuote(tokenAddress: String): DexPoolQuote? {
        return runCatching {
            val url = "https://api.geckoterminal.com/api/v2/networks/base/tokens/$tokenAddress"
            val raw = httpGet(url)
            parseGeckoTerminalQuote(raw)
        }.getOrNull()
    }

    private fun rpcCallWithFailover(
        primaryRpc: String?,
        method: String,
        params: JSONArray,
    ): Pair<String, String> {
        val cleanPrimary = primaryRpc?.trim()?.takeIf { it.isNotBlank() } ?: defaultRpcUrl
        val endpoints = (listOf(cleanPrimary) + HttpBaseRpcClient.FALLBACK_RPC_ENDPOINTS).distinct()
        var lastError: Throwable? = null
        for (endpoint in endpoints) {
            try {
                val payload = JSONObject().apply {
                    put("jsonrpc", "2.0")
                    put("id", 1)
                    put("method", method)
                    put("params", params)
                }
                val request = Request.Builder()
                    .url(endpoint)
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .addHeader("Accept", "application/json")
                    .build()
                okHttpClient.newCall(request).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Base RPC HTTP ${resp.code} on $method")
                    }
                    val json = JSONObject(body)
                    if (json.has("error") && !json.isNull("error")) {
                        throw IllegalStateException(json.optJSONObject("error")?.optString("message") ?: "RPC error")
                    }
                    return json.optString("result", "0x0") to endpoint
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw IllegalStateException("All Base RPC endpoints failed: ${lastError?.message}", lastError)
    }

    private fun httpGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("Accept", "application/json")
            .build()
        okHttpClient.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            return body
        }
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    data class DexPoolQuote(
        val priceUsd: Double,
        val liquidityUsd: Double?,
        val fdvUsd: Double?,
        val pairLabel: String,
        val pairUrl: String?,
    )

    companion object {
        const val ERC20_TOTAL_SUPPLY_SELECTOR = "0x18160ddd"
        const val ERC20_DECIMALS_SELECTOR = "0x313ce567"

        fun parseHexBigInteger(hex: String): BigInteger {
            val clean = hex.trim().removePrefix("0x").ifBlank { "0" }
            return runCatching { BigInteger(clean, 16) }.getOrDefault(BigInteger.ZERO)
        }

        fun parseDexScreenerQuote(rawJson: String): DexPoolQuote? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val pairs = root.optJSONArray("pairs") ?: return null
            var bestPair: JSONObject? = null
            var bestLiquidity = -1.0
            for (i in 0 until pairs.length()) {
                val pair = pairs.optJSONObject(i) ?: continue
                val chainId = pair.optString("chainId", "")
                if (!chainId.equals("base", ignoreCase = true)) continue
                val priceUsd = pair.optString("priceUsd", "").toDoubleOrNull() ?: continue
                if (priceUsd <= 0.0) continue
                val liq = pair.optJSONObject("liquidity")?.optDouble("usd", 0.0) ?: 0.0
                if (bestPair == null || liq > bestLiquidity) {
                    bestPair = pair
                    bestLiquidity = liq
                }
            }
            val selected = bestPair ?: return null
            val price = selected.optString("priceUsd", "").toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null
            val dexId = selected.optString("dexId", "Base DEX").replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
            }
            val quoteSym = selected.optJSONObject("quoteToken")?.optString("symbol").orEmpty()
            val pairLabel = if (quoteSym.isNotBlank()) "$dexId (\$ANIKA/$quoteSym)" else dexId
            val liqUsd = selected.optJSONObject("liquidity")?.optDouble("usd", Double.NaN)
                ?.takeIf { !it.isNaN() && it >= 0.0 }
            val fdv = selected.optDouble("fdv", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
            val url = selected.optString("url", "").takeIf { it.isNotBlank() }
            return DexPoolQuote(
                priceUsd = price,
                liquidityUsd = liqUsd,
                fdvUsd = fdv,
                pairLabel = pairLabel,
                pairUrl = url,
            )
        }

        fun parseGeckoTerminalQuote(rawJson: String): DexPoolQuote? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            val attrs = root.optJSONObject("data")?.optJSONObject("attributes") ?: return null
            val price = attrs.optString("price_usd", "").toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null
            val fdv = attrs.optString("fdv_usd", "").toDoubleOrNull()?.takeIf { it > 0.0 }
            val reserveUsd = attrs.optString("total_reserve_in_usd", "").toDoubleOrNull()?.takeIf { it >= 0.0 }
            return DexPoolQuote(
                priceUsd = price,
                liquidityUsd = reserveUsd,
                fdvUsd = fdv,
                pairLabel = "GeckoTerminal Base Index",
                pairUrl = "https://www.geckoterminal.com/base/tokens/${AnikaSeedData.ANIKA_TOKEN_ADDRESS}",
            )
        }
    }
}

object CommunityTransparencyAggregator {

    fun buildVaultSnapshot(
        ipCollateralState: IpCollateralUiState,
        verifiedAssets: List<VerifiedAssetRecord>,
        baseIpHierarchy: BaseIpHierarchySnapshot,
        vaultBytecodeVerified: Boolean,
        vaultBytecodeBytes: Int,
    ): VaultTransparencySnapshot {
        val vaultItemList = buildList {
            // Primary verified docket/anchored IP assets from Room
            verifiedAssets
                .filter { it.isVisible && !it.docketOrReceipt.startsWith("SR-") }
                .forEach { rec ->
                    val valUsd = rec.valuationUsd.toDouble().coerceAtLeast(0.0)
                    val bbUsd = valUsd * IpValuationEngine.BORROWING_BASE_ADVANCE_RATE
                    val activeLienMatching = if (
                        ipCollateralState.ledgerState.selectedAssetId == "verified_${rec.id}" ||
                        ipCollateralState.ledgerState.selectedAssetId.contains("IPCollateralVault", ignoreCase = true)
                    ) {
                        ipCollateralState.ledgerState.drawnAmountUsd
                    } else {
                        0.0
                    }
                    add(
                        VaultCollateralAssetItem(
                            id = "vault_verified_${rec.id}",
                            title = rec.title,
                            identifier = rec.docketOrReceipt,
                            categoryLabel = "USPTO / Base L2 Docket",
                            valuationUsd = valUsd,
                            borrowingBaseUsd = bbUsd,
                            encumberedUsd = activeLienMatching,
                            availableUsd = (bbUsd - activeLienMatching).coerceAtLeast(0.0),
                            statusBadge = rec.statusBadge,
                            explorerUrl = rec.explorerUrl ?: "https://basescan.org/address/${AnikaSeedData.IP_VAULT_ADDRESS}",
                        ),
                    )
                }

            // Creative IP & Media Vault items (432/528 Hz audio masters & animated arcs)
            baseIpHierarchy.groups
                .firstOrNull { it.category == BaseIpCategory.CREATIVE_CATALOG }
                ?.assets
                ?.forEach { node ->
                    add(
                        VaultCollateralAssetItem(
                            id = "vault_creative_${node.id}",
                            title = node.title,
                            identifier = node.identifier,
                            categoryLabel = node.category.layerBadge,
                            valuationUsd = node.valuationUsd,
                            borrowingBaseUsd = node.borrowingBaseUsd,
                            encumberedUsd = node.encumberedUsd,
                            availableUsd = node.netAvailableUsd,
                            statusBadge = node.statusBadge,
                            explorerUrl = node.explorerUrl,
                        ),
                    )
                }
        }

        // If operator manually computed a higher/active valuation in the Vault lending ledger, reflect those liens cleanly
        val summedValuation = vaultItemList.sumOf { it.valuationUsd }
        val baseBorrowingSum = vaultItemList.sumOf { it.borrowingBaseUsd }
        val activeVaultBorrowingBase = maxOf(baseBorrowingSum, ipCollateralState.ledgerState.creditLimitUsd)
        val totalLiens = maxOf(
            vaultItemList.sumOf { it.encumberedUsd },
            ipCollateralState.ledgerState.drawnAmountUsd,
        )
        val availableCapacity = (activeVaultBorrowingBase - totalLiens).coerceAtLeast(0.0)
        val utilizationPct = if (activeVaultBorrowingBase > 0.0) {
            ((totalLiens / activeVaultBorrowingBase) * 100.0).coerceIn(0.0, 100.0)
        } else {
            0.0
        }

        return VaultTransparencySnapshot(
            vaultAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            vaultBytecodeVerified = vaultBytecodeVerified,
            vaultBytecodeBytes = vaultBytecodeBytes,
            activeAssetCount = vaultItemList.size,
            totalCollateralValuationUsd = summedValuation,
            totalBorrowingBaseUsd = activeVaultBorrowingBase,
            totalEncumberedLiensUsd = totalLiens,
            availableBorrowingCapacityUsd = availableCapacity,
            utilizationPercent = utilizationPct,
            activeAssets = vaultItemList,
        )
    }

    fun aggregateTransactions(
        liveEtherscanTxs: List<EtherscanTxSummary>,
        onchainDeployments: List<OnchainDeploymentRecord>,
        ledgerEntries: List<LedgerAuditEntry>,
        baseScanSnapshotTxs: List<com.example.data.model.BaseScanTxEntry> = AnikaSeedData.baseScanLatest25Txs,
    ): List<TransparencyTxItem> {
        val seenHashes = HashSet<String>()
        val items = mutableListOf<TransparencyTxItem>()

        // 1. Live Etherscan V2 indexed Base Mainnet transactions (highest priority)
        liveEtherscanTxs.forEach { tx ->
            val key = tx.hash.trim().lowercase(Locale.US)
            if (isValidEvmTxHash(key) && seenHashes.add(key)) {
                items += TransparencyTxItem(
                    txHash = tx.hash.trim(),
                    actionTitle = tx.methodName.ifBlank { "Contract Interaction" },
                    category = classifyAddressCategory(tx.to, tx.from, tx.methodName),
                    source = TransparencyTxSource.LIVE_ETHERSCAN_V2,
                    fromAddressOrLabel = shortenAddressOrLabel(tx.from),
                    toAddressOrLabel = resolveNamedContractOrShort(tx.to),
                    valueLabel = tx.valueEth,
                    feeOrBlockLabel = if (tx.isError) "Reverted • Base 8453" else "Confirmed • Base 8453",
                    ageOrTimestampLabel = formatEpochSec(tx.timestampEpochSec),
                    statusLabel = if (tx.isError) "REVERTED" else "CONFIRMED",
                    baseScanTxUrl = tx.baseScanUrl,
                )
            }
        }

        // 2. Real app-dispatched onchain transactions / deployments stored in Room
        onchainDeployments.forEach { rec ->
            val key = rec.txHashOrSignature.trim().lowercase(Locale.US)
            if (isValidEvmTxHash(key) && seenHashes.add(key)) {
                items += TransparencyTxItem(
                    txHash = rec.txHashOrSignature.trim(),
                    actionTitle = rec.title.ifBlank { rec.recordType },
                    category = classifyAddressCategory(rec.contractOrTokenAddress, "", rec.title),
                    source = TransparencyTxSource.APP_ONCHAIN,
                    fromAddressOrLabel = "leonardg.base.eth",
                    toAddressOrLabel = resolveNamedContractOrShort(rec.contractOrTokenAddress),
                    valueLabel = rec.amountLabel.ifBlank { "0 ETH" },
                    feeOrBlockLabel = "Chain ID ${rec.chainId}",
                    ageOrTimestampLabel = rec.timestampUtc.take(19).replace("T", " "),
                    statusLabel = rec.status,
                )
            }
        }

        // 3. BaseScan verified treasury snapshot hashes
        baseScanSnapshotTxs.forEach { tx ->
            val key = tx.txHash.trim().lowercase(Locale.US)
            if (isValidEvmTxHash(key) && seenHashes.add(key)) {
                items += TransparencyTxItem(
                    txHash = tx.txHash.trim(),
                    actionTitle = tx.action,
                    category = classifyAddressCategory(tx.toAddressOrLabel, tx.fromLabel, tx.action),
                    source = TransparencyTxSource.BASESCAN_VERIFIED,
                    fromAddressOrLabel = tx.fromLabel,
                    toAddressOrLabel = resolveNamedContractOrShort(tx.toAddressOrLabel),
                    valueLabel = tx.amountLabel,
                    feeOrBlockLabel = "Fee ${tx.txnFeeEth} ETH",
                    ageOrTimestampLabel = tx.age,
                    statusLabel = "INDEXED",
                    baseScanTxUrl = tx.baseScanTxUrl,
                )
            }
        }

        // 4. Verified Base L2 audit ledger entries with valid 0x hashes
        ledgerEntries
            .filter { it.rail.contains("BASE", ignoreCase = true) || it.category.contains("IP", ignoreCase = true) }
            .forEach { entry ->
                val key = entry.txHash.trim().lowercase(Locale.US)
                if (isValidEvmTxHash(key) && seenHashes.add(key)) {
                    items += TransparencyTxItem(
                        txHash = entry.txHash.trim(),
                        actionTitle = entry.category.replace('_', ' '),
                        category = if (entry.category.contains("IP", ignoreCase = true)) {
                            TransparencyTxCategory.VAULT
                        } else {
                            TransparencyTxCategory.TREASURY
                        },
                        source = TransparencyTxSource.AUDIT_ANCHOR,
                        fromAddressOrLabel = entry.sourceNode,
                        toAddressOrLabel = entry.targetNode,
                        valueLabel = NumberFormat.getCurrencyInstance(Locale.US).apply {
                            maximumFractionDigits = 0
                        }.format(entry.amountUsd),
                        feeOrBlockLabel = "Block #${entry.block}",
                        ageOrTimestampLabel = entry.timestamp,
                        statusLabel = entry.status,
                    )
                }
            }

        return items
    }

    fun filterTransactions(
        items: List<TransparencyTxItem>,
        category: TransparencyTxCategory,
    ): List<TransparencyTxItem> = when (category) {
        TransparencyTxCategory.ALL -> items
        TransparencyTxCategory.LIVE_INDEXED -> items.filter {
            it.source == TransparencyTxSource.LIVE_ETHERSCAN_V2 || it.source == TransparencyTxSource.APP_ONCHAIN
        }
        else -> items.filter { it.category == category }
    }

    fun classifyAddressCategory(
        toAddress: String,
        fromAddress: String,
        actionLabel: String,
    ): TransparencyTxCategory {
        val toLower = toAddress.trim().lowercase(Locale.US)
        val fromLower = fromAddress.trim().lowercase(Locale.US)
        val actionLower = actionLabel.lowercase(Locale.US)
        val anikaToken = AnikaSeedData.ANIKA_TOKEN_ADDRESS.lowercase(Locale.US)
        val vaultAddr = AnikaSeedData.IP_VAULT_ADDRESS.lowercase(Locale.US)

        return when {
            toLower == anikaToken || fromLower == anikaToken ||
                actionLower.contains("anika") || actionLower.contains("approve") ||
                actionLower.contains("swap") -> TransparencyTxCategory.TOKEN
            toLower == vaultAddr || fromLower == vaultAddr ||
                actionLower.contains("vault") || actionLower.contains("collateral") ||
                actionLower.contains("ip") -> TransparencyTxCategory.VAULT
            else -> TransparencyTxCategory.TREASURY
        }
    }

    private fun resolveNamedContractOrShort(addrOrLabel: String): String {
        val clean = addrOrLabel.trim()
        val matched = AnikaSeedData.anikaBaseContracts.firstOrNull {
            it.address.equals(clean, ignoreCase = true)
        }
        if (matched != null) return "${matched.name} (${matched.tag})"
        if (clean.equals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)) {
            return "leonardg.base.eth"
        }
        return shortenAddressOrLabel(clean)
    }

    private fun shortenAddressOrLabel(value: String): String {
        val clean = value.trim()
        return if (clean.startsWith("0x") && clean.length == 42) {
            "${clean.take(6)}...${clean.takeLast(4)}"
        } else {
            clean
        }
    }

    private fun isValidEvmTxHash(hashLower: String): Boolean {
        return hashLower.startsWith("0x") &&
            hashLower.length == 66 &&
            hashLower.drop(2).all { it in '0'..'9' || it in 'a'..'f' }
    }

    private fun formatEpochSec(epochSec: Long): String {
        if (epochSec <= 0L) return "Recent"
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(epochSec * 1000L))
    }

    fun currentUtcTimestampIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
}
