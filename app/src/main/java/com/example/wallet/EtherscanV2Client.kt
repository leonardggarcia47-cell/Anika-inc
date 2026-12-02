package com.example.wallet

import android.content.Context
import com.example.BuildConfig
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class MeshNodeConfig(
    val nodeId: String = LeonardGarciaRegistry.MESH_NODE_ID,
    val customRpcUrl: String = "",
    val etherscanKeyMasked: String = "UNSET • Configure",
    val hasEtherscanKey: Boolean = false,
)

data class BaseMeshTelemetry(
    val nodeId: String = LeonardGarciaRegistry.MESH_NODE_ID,
    val blockNumber: Long = 0L,
    val gasGwei: Double = 0.0,
    val ethUsdPrice: Double = 0.0,
    val rpcEndpoint: String = HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
    val sourceLabel: String = "Base Mainnet RPC",
    val fetchedAtUtc: String = "",
    val isLiveSynced: Boolean = false,
)

data class TokenBalanceSnapshot(
    val spec: IntegratedTokenSpec,
    val rawBalance: String,
    val formattedBalance: String,
    val usdValue: Double?,
    val contractHasBytecode: Boolean,
)

data class ContractVerificationSnapshot(
    val spec: LeonardContractSpec,
    val hasBytecode: Boolean,
    val bytecodeBytesCount: Int,
    val statusLabel: String,
)

data class EtherscanTxSummary(
    val hash: String,
    val from: String,
    val to: String,
    val valueEth: String,
    val methodName: String,
    val timestampEpochSec: Long,
    val isError: Boolean,
) {
    val baseScanUrl: String
        get() = "https://basescan.org/tx/$hash"
}

interface EtherscanAndMeshClient {
    suspend fun fetchMeshTelemetry(
        nodeId: String,
        customRpcUrl: String?,
        etherscanApiKey: String?,
    ): Result<BaseMeshTelemetry>

    suspend fun fetchTokenBalancesAndContracts(
        ownerAddress: String,
        tokens: List<IntegratedTokenSpec>,
        contracts: List<LeonardContractSpec>,
        customRpcUrl: String?,
    ): Result<Pair<List<TokenBalanceSnapshot>, List<ContractVerificationSnapshot>>>

    suspend fun fetchEtherscanV2TxHistory(
        address: String,
        etherscanApiKey: String,
        limit: Int = 15,
    ): Result<List<EtherscanTxSummary>>

    suspend fun fetchEtherscanV2ContractAbi(
        contractAddress: String,
        etherscanApiKey: String,
    ): Result<String>
}

object MeshKeyPrefsStore {
    private const val PREFS_NAME = "anika_mesh_keys_prefs"
    private const val KEY_NODE_ID = "mesh_node_id"
    private const val KEY_CUSTOM_RPC = "custom_rpc_url"
    private const val KEY_ETHERSCAN_V2 = "etherscan_v2_api_key"
    private const val PLACEHOLDER_SENTINEL = "ETHERSCAN_V2_API_KEY_PLACEHOLDER"

    fun maskApiKey(rawKey: String?): String {
        val clean = rawKey?.trim().orEmpty()
        if (clean.isBlank() || clean == PLACEHOLDER_SENTINEL) return "UNSET • Configure"
        return if (clean.length <= 10) {
            "${clean.take(3)}...${clean.takeLast(2)}"
        } else {
            "${clean.take(6)}...${clean.takeLast(4)}"
        }
    }

    fun readBuildConfigEtherscanKey(): String {
        val fromBuildConfig = runCatching { BuildConfig.ETHERSCAN_API_KEY }.getOrDefault("").trim()
        return if (fromBuildConfig == PLACEHOLDER_SENTINEL) "" else fromBuildConfig
    }

    fun loadConfig(context: Context?): Pair<MeshNodeConfig, String> {
        val buildKey = readBuildConfigEtherscanKey()
        if (context == null) {
            return MeshNodeConfig(
                nodeId = LeonardGarciaRegistry.MESH_NODE_ID,
                customRpcUrl = "",
                etherscanKeyMasked = maskApiKey(buildKey),
                hasEtherscanKey = buildKey.isNotBlank(),
            ) to buildKey
        }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nodeId = prefs.getString(KEY_NODE_ID, LeonardGarciaRegistry.MESH_NODE_ID)
            ?.trim()?.ifBlank { LeonardGarciaRegistry.MESH_NODE_ID }
            ?: LeonardGarciaRegistry.MESH_NODE_ID
        val customRpc = prefs.getString(KEY_CUSTOM_RPC, "")?.trim().orEmpty()
        val storedKey = prefs.getString(KEY_ETHERSCAN_V2, "")?.trim().orEmpty()
        val effectiveKey = storedKey.ifBlank { buildKey }
        return MeshNodeConfig(
            nodeId = nodeId,
            customRpcUrl = customRpc,
            etherscanKeyMasked = maskApiKey(effectiveKey),
            hasEtherscanKey = effectiveKey.isNotBlank(),
        ) to effectiveKey
    }

    fun saveConfig(
        context: Context,
        nodeId: String,
        customRpcUrl: String,
        etherscanApiKeyInput: String?,
    ): Pair<MeshNodeConfig, String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cleanNode = nodeId.trim().ifBlank { LeonardGarciaRegistry.MESH_NODE_ID }
        val cleanRpc = customRpcUrl.trim()
        val existing = prefs.getString(KEY_ETHERSCAN_V2, "")?.trim().orEmpty()
        val nextKey = when {
            etherscanApiKeyInput == null -> existing
            etherscanApiKeyInput.contains("...") -> existing // unchanged masked display
            else -> etherscanApiKeyInput.trim()
        }
        prefs.edit()
            .putString(KEY_NODE_ID, cleanNode)
            .putString(KEY_CUSTOM_RPC, cleanRpc)
            .putString(KEY_ETHERSCAN_V2, nextKey)
            .apply()
        val effectiveKey = nextKey.ifBlank { readBuildConfigEtherscanKey() }
        return MeshNodeConfig(
            nodeId = cleanNode,
            customRpcUrl = cleanRpc,
            etherscanKeyMasked = maskApiKey(effectiveKey),
            hasEtherscanKey = effectiveKey.isNotBlank(),
        ) to effectiveKey
    }
}

class HttpEtherscanAndMeshClient(
    private val defaultRpcUrl: String = HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
) : EtherscanAndMeshClient {

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    override suspend fun fetchMeshTelemetry(
        nodeId: String,
        customRpcUrl: String?,
        etherscanApiKey: String?,
    ): Result<BaseMeshTelemetry> = withContext(Dispatchers.IO) {
        runCatching {
            val activeRpc = customRpcUrl?.trim()?.takeIf { it.isNotBlank() } ?: defaultRpcUrl
            val blockHex = rpcCallWithFailover(activeRpc, "eth_blockNumber", JSONArray())
            val gasHex = rpcCallWithFailover(activeRpc, "eth_gasPrice", JSONArray())
            val blockNumber = parseHexBigInteger(blockHex).toLong()
            val gasGwei = BigDecimal(parseHexBigInteger(gasHex))
                .divide(WEI_PER_GWEI, 4, RoundingMode.HALF_UP)
                .toDouble()

            var ethUsd = runCatching { fetchCoinbaseSpotEthUsd() }.getOrDefault(0.0)
            var sourceLabel = "Base Mainnet RPC"
            if (!etherscanApiKey.isNullOrBlank()) {
                val esPrice = runCatching { fetchEtherscanEthPrice(etherscanApiKey) }.getOrNull()
                if (esPrice != null && esPrice > 0.0) {
                    if (ethUsd <= 0.0) ethUsd = esPrice
                    sourceLabel = "Base RPC + Etherscan V2 (Chain 8453)"
                }
            }

            BaseMeshTelemetry(
                nodeId = nodeId.ifBlank { LeonardGarciaRegistry.MESH_NODE_ID },
                blockNumber = blockNumber,
                gasGwei = gasGwei,
                ethUsdPrice = ethUsd,
                rpcEndpoint = activeRpc,
                sourceLabel = sourceLabel,
                fetchedAtUtc = currentUtcIso(),
                isLiveSynced = true,
            )
        }
    }

    override suspend fun fetchTokenBalancesAndContracts(
        ownerAddress: String,
        tokens: List<IntegratedTokenSpec>,
        contracts: List<LeonardContractSpec>,
        customRpcUrl: String?,
    ): Result<Pair<List<TokenBalanceSnapshot>, List<ContractVerificationSnapshot>>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOwner = ownerAddress.trim()
            require(Regex("^0x[a-fA-F0-9]{40}$").matches(cleanOwner)) {
                "Invalid EVM address: $ownerAddress"
            }
            val activeRpc = customRpcUrl?.trim()?.takeIf { it.isNotBlank() } ?: defaultRpcUrl
            val ethSpot = runCatching { fetchCoinbaseSpotEthUsd() }.getOrDefault(0.0)

            val tokenSnapshots = tokens.map { token ->
                if (token.isNative) {
                    val balHex = runCatching {
                        rpcCallWithFailover(activeRpc, "eth_getBalance", JSONArray().put(cleanOwner).put("latest"))
                    }.getOrDefault("0x0")
                    val rawWei = parseHexBigInteger(balHex)
                    val formatted = formatTokenAmount(rawWei, 18, 6)
                    val ethFloat = BigDecimal(rawWei).divide(WEI_IN_ETH, 8, RoundingMode.DOWN).toDouble()
                    TokenBalanceSnapshot(
                        spec = token,
                        rawBalance = rawWei.toString(),
                        formattedBalance = "$formatted ETH",
                        usdValue = if (ethSpot > 0.0) ethFloat * ethSpot else null,
                        contractHasBytecode = true,
                    )
                } else {
                    val codeHex = runCatching {
                        rpcCallWithFailover(activeRpc, "eth_getCode", JSONArray().put(token.contractAddress).put("latest"))
                    }.getOrDefault("0x")
                    val hasCode = codeHex.trim().length > 2
                    val callObj = JSONObject().apply {
                        put("to", token.contractAddress)
                        put("data", HttpBaseRpcClient.encodeBalanceOfCalldata(cleanOwner))
                    }
                    val balHex = if (hasCode) {
                        runCatching {
                            rpcCallWithFailover(activeRpc, "eth_call", JSONArray().put(callObj).put("latest"))
                        }.getOrDefault("0x0")
                    } else {
                        "0x0"
                    }
                    val rawBal = parseHexBigInteger(balHex)
                    val formatted = formatTokenAmount(rawBal, token.decimals, 4)
                    val amountDec = if (token.decimals > 0) {
                        BigDecimal(rawBal).divide(BigDecimal.TEN.pow(token.decimals), 6, RoundingMode.DOWN).toDouble()
                    } else {
                        rawBal.toDouble()
                    }
                    val estUsd = when (token.symbol) {
                        "USDC", "USDbC" -> amountDec
                        "WETH" -> if (ethSpot > 0.0) amountDec * ethSpot else null
                        "cbETH" -> if (ethSpot > 0.0) amountDec * ethSpot * 1.07 else null
                        else -> null
                    }
                    TokenBalanceSnapshot(
                        spec = token,
                        rawBalance = rawBal.toString(),
                        formattedBalance = "$formatted ${token.symbol}",
                        usdValue = estUsd,
                        contractHasBytecode = hasCode,
                    )
                }
            }

            val contractSnapshots = contracts.map { contract ->
                val codeHex = runCatching {
                    rpcCallWithFailover(activeRpc, "eth_getCode", JSONArray().put(contract.address).put("latest"))
                }.getOrDefault("0x")
                val cleanCode = codeHex.trim().removePrefix("0x")
                val hasCode = cleanCode.isNotEmpty()
                val byteCount = cleanCode.length / 2
                val statusLabel = when {
                    contract.id == "treasury_identity" && cleanCode.lowercase().startsWith("ef0100") ->
                        "EIP-7702 SMART EOA"
                    hasCode -> "DEPLOYED (${byteCount}B)"
                    else -> "EOA / UNDEPLOYED"
                }
                ContractVerificationSnapshot(
                    spec = contract,
                    hasBytecode = hasCode,
                    bytecodeBytesCount = byteCount,
                    statusLabel = statusLabel,
                )
            }

            tokenSnapshots to contractSnapshots
        }
    }

    override suspend fun fetchEtherscanV2TxHistory(
        address: String,
        etherscanApiKey: String,
        limit: Int,
    ): Result<List<EtherscanTxSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = etherscanApiKey.trim()
            require(cleanKey.isNotBlank()) {
                "Configure your Etherscan V2 API key in Mesh & Keys or Secrets panel first."
            }
            val cleanAddr = address.trim()
            val url =
                "https://api.etherscan.io/v2/api?chainid=${LeonardGarciaRegistry.BASE_CHAIN_ID}&module=account&action=txlist&address=$cleanAddr&page=1&offset=$limit&sort=desc&apikey=$cleanKey"
            val raw = httpGet(url)
            val root = JSONObject(raw)
            val status = root.optString("status", "0")
            val message = root.optString("message", "")
            val resultArr = root.optJSONArray("result")
            if (status != "1" && resultArr == null) {
                val errText = root.optString("result", message)
                if (errText.contains("No transactions found", ignoreCase = true)) {
                    return@runCatching emptyList()
                }
                throw IllegalStateException("Etherscan V2: $errText")
            }
            val list = mutableListOf<EtherscanTxSummary>()
            if (resultArr != null) {
                for (i in 0 until resultArr.length()) {
                    val obj = resultArr.optJSONObject(i) ?: continue
                    val wei = obj.optString("value", "0").toBigIntegerOrNull() ?: BigInteger.ZERO
                    val valueEth = formatTokenAmount(wei, 18, 6) + " ETH"
                    val fnName = obj.optString("functionName", "")
                        .substringBefore("(")
                        .ifBlank {
                            val input = obj.optString("input", "0x")
                            if (input == "0x" || input.isBlank()) "Transfer" else input.take(10)
                        }
                    list += EtherscanTxSummary(
                        hash = obj.optString("hash", ""),
                        from = obj.optString("from", ""),
                        to = obj.optString("to", ""),
                        valueEth = valueEth,
                        methodName = fnName,
                        timestampEpochSec = obj.optString("timeStamp", "0").toLongOrNull() ?: 0L,
                        isError = obj.optString("isError", "0") == "1",
                    )
                }
            }
            list
        }
    }

    override suspend fun fetchEtherscanV2ContractAbi(
        contractAddress: String,
        etherscanApiKey: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = etherscanApiKey.trim()
            require(cleanKey.isNotBlank()) {
                "Configure your Etherscan V2 API key in Mesh & Keys or Secrets panel first."
            }
            val url =
                "https://api.etherscan.io/v2/api?chainid=${LeonardGarciaRegistry.BASE_CHAIN_ID}&module=contract&action=getabi&address=${contractAddress.trim()}&apikey=$cleanKey"
            val root = JSONObject(httpGet(url))
            val result = root.optString("result", "")
            if (root.optString("status") != "1") {
                throw IllegalStateException("Etherscan V2 ABI: $result")
            }
            runCatching { JSONArray(result).toString(2) }.getOrDefault(result)
        }
    }

    private fun fetchEtherscanEthPrice(apiKey: String): Double {
        val url =
            "https://api.etherscan.io/v2/api?chainid=${LeonardGarciaRegistry.BASE_CHAIN_ID}&module=stats&action=ethprice&apikey=$apiKey"
        val root = JSONObject(httpGet(url))
        if (root.optString("status") != "1") return 0.0
        return root.optJSONObject("result")?.optString("ethusd")?.toDoubleOrNull() ?: 0.0
    }

    private fun fetchCoinbaseSpotEthUsd(): Double {
        val raw = httpGet(HttpBaseRpcClient.COINBASE_SPOT_ETH_USD_URL)
        return JSONObject(raw).getJSONObject("data").getString("amount").toDouble()
    }

    private fun rpcCallWithFailover(primaryRpc: String, method: String, params: JSONArray): String {
        val endpoints = (listOf(primaryRpc) + HttpBaseRpcClient.FALLBACK_RPC_ENDPOINTS).distinct()
        var lastErr: Throwable? = null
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
                    .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .addHeader("Accept", "application/json")
                    .build()
                okHttp.newCall(request).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("RPC HTTP ${resp.code}")
                    }
                    val json = JSONObject(body)
                    if (json.has("error")) {
                        throw IllegalStateException(json.optJSONObject("error")?.optString("message") ?: "RPC error")
                    }
                    return json.getString("result")
                }
            } catch (t: Throwable) {
                lastErr = t
            }
        }
        throw IllegalStateException(lastErr?.message ?: "All Base RPC endpoints failed", lastErr)
    }

    private fun httpGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .get()
            .addHeader("Accept", "application/json")
            .build()
        okHttp.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}: $body")
            }
            return body
        }
    }

    companion object {
        private val WEI_PER_GWEI = BigDecimal("1000000000")
        private val WEI_IN_ETH = BigDecimal("1000000000000000000")

        fun parseHexBigInteger(hex: String): BigInteger {
            val clean = hex.trim().removePrefix("0x").ifEmpty { "0" }
            return BigInteger(clean, 16)
        }

        fun formatTokenAmount(raw: BigInteger, decimals: Int, maxScale: Int): String {
            if (raw == BigInteger.ZERO) return "0"
            if (decimals <= 0) return raw.toString()
            val divisor = BigDecimal.TEN.pow(decimals)
            val bd = BigDecimal(raw).divide(divisor, maxScale, RoundingMode.DOWN).stripTrailingZeros()
            return if (bd.compareTo(BigDecimal.ZERO) == 0) "0" else bd.toPlainString()
        }

        private fun currentUtcIso(): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            return sdf.format(Date())
        }
    }
}
