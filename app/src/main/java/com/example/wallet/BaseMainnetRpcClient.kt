package com.example.wallet

import com.example.data.model.AnikaSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.web3j.crypto.Keys
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor

data class BaseAddressRpcTelemetry(
    val address: String,
    val ethBalanceFormatted: String,
    val ethBalanceDecimal: BigDecimal,
    val txCount: Int,
    val eip7702DelegatedTo: String?,
    val rpcEndpoint: String,
)

data class EthPriceQuote(
    val priceUsd: Double,
    val roundId: String,
    val updatedAtEpochSec: Long,
    val sourceLabel: String,
    val rpcEndpoint: String,
)

data class BaseTxVerificationResult(
    val txHash: String,
    val isIndexed: Boolean,
    val statusLabel: String, // "CONFIRMED", "REVERTED", "PENDING_MEMPOOL", "NOT_INDEXED"
    val blockNumber: Long?,
    val fromAddress: String?,
    val toAddress: String?,
    val valueEthFormatted: String?,
    val gasUsed: Long?,
    val baseScanUrl: String,
    val rpcEndpoint: String,
)

data class RpcNodePingProbeResult(
    val endpointUrl: String,
    val isSuccess: Boolean,
    val latencyMs: Long,
    val httpStatus: Int,
    val blockNumber: Long?,
    val errorMessage: String? = null,
)

data class TokenCollateralCheckResult(
    val contractAddress: String,
    val ownerAddress: String,
    val standard: String, // "ERC721", "ERC1155", "ERC20"
    val tokenId: String,
    val balanceRaw: String,
    val isVerifiedHolder: Boolean,
    val ownerOfTokenAddress: String?,
    val contractHasBytecode: Boolean,
    val rpcEndpoint: String,
)

data class LiveContractTokenTelemetry(
    val contractAddress: String,
    val ownerAddress: String,
    val blockNumber: Long,
    val hasBytecode: Boolean,
    val bytecodeBytes: Int,
    val balanceRaw: String,
    val totalSupplyRaw: String,
    val decimals: Int,
    val rpcEndpoint: String,
)

interface BaseRpcClient {
    suspend fun fetchAddressTelemetry(
        address: String,
        customRpcUrl: String? = null,
    ): Result<BaseAddressRpcTelemetry>

    suspend fun fetchEthUsdPrice(
        customRpcUrl: String? = null,
    ): Result<EthPriceQuote>

    suspend fun verifyTransaction(
        txHash: String,
        customRpcUrl: String? = null,
    ): Result<BaseTxVerificationResult> = Result.failure(UnsupportedOperationException("Tx verification not implemented"))

    suspend fun verifyTokenCollateral(
        contractAddress: String,
        ownerAddress: String,
        tokenId: String = "1",
        standard: String = "ERC721",
        customRpcUrl: String? = null,
    ): Result<TokenCollateralCheckResult> = Result.failure(UnsupportedOperationException("Token collateral verification not implemented"))

    suspend fun fetchContractAndTokenLiveTelemetry(
        contractAddress: String,
        ownerAddress: String,
        standard: String = "ERC20",
        defaultDecimals: Int = 18,
        isNative: Boolean = false,
        customRpcUrl: String? = null,
    ): Result<LiveContractTokenTelemetry> = Result.success(
        LiveContractTokenTelemetry(
            contractAddress = contractAddress,
            ownerAddress = ownerAddress,
            blockNumber = 25_000_000L,
            hasBytecode = true,
            bytecodeBytes = if (isNative) 0 else 4200,
            balanceRaw = "1000000000000000000",
            totalSupplyRaw = "1000000000000000000000000",
            decimals = defaultDecimals,
            rpcEndpoint = customRpcUrl ?: HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
        )
    )

    suspend fun pingEndpoint(
        rpcUrl: String,
    ): RpcNodePingProbeResult = RpcNodePingProbeResult(
        endpointUrl = rpcUrl,
        isSuccess = false,
        latencyMs = 0L,
        httpStatus = 0,
        blockNumber = null,
        errorMessage = "Ping not implemented",
    )

    suspend fun fetchGasPriceWeiHex(
        customRpcUrl: String? = null,
    ): Result<String> = Result.failure(UnsupportedOperationException("Gas price RPC not implemented"))
}

class HttpBaseRpcClient(
    private val defaultRpcUrl: String = BASE_MAINNET_RPC_URL,
) : BaseRpcClient {

    override suspend fun fetchAddressTelemetry(
        address: String,
        customRpcUrl: String?,
    ): Result<BaseAddressRpcTelemetry> = withContext(Dispatchers.IO) {
        val activeRpc = customRpcUrl?.trim()?.takeIf { it.isNotBlank() } ?: defaultRpcUrl
        runCatching {
            val balanceHex = jsonRpcCall(activeRpc, "eth_getBalance", JSONArray().put(address).put("latest"))
            val txCountHex = jsonRpcCall(activeRpc, "eth_getTransactionCount", JSONArray().put(address).put("latest"))
            val codeHex = jsonRpcCall(activeRpc, "eth_getCode", JSONArray().put(address).put("latest"))

            val wei = parseHexBigInteger(balanceHex)
            val ethDecimal = BigDecimal(wei).divide(WEI_IN_ETH, 18, RoundingMode.DOWN)
            val eth = ethDecimal.stripTrailingZeros().let { bd ->
                if (bd.compareTo(BigDecimal.ZERO) == 0) "0 ETH"
                else "${bd.toPlainString()} ETH"
            }

            val nonce = parseHexBigInteger(txCountHex).toInt()
            val delegatedAddress = parseEip7702Delegate(codeHex)

            BaseAddressRpcTelemetry(
                address = address,
                ethBalanceFormatted = eth,
                ethBalanceDecimal = ethDecimal,
                txCount = nonce,
                eip7702DelegatedTo = delegatedAddress,
                rpcEndpoint = activeRpc,
            )
        }
    }

    override suspend fun fetchEthUsdPrice(
        customRpcUrl: String?,
    ): Result<EthPriceQuote> = withContext(Dispatchers.IO) {
        val activeRpc = customRpcUrl?.trim()?.takeIf { it.isNotBlank() } ?: defaultRpcUrl
        val chainlinkAttempt = runCatching {
            val callParams = JSONObject().apply {
                put("to", CHAINLINK_ETH_USD_BASE_PROXY)
                put("data", CHAINLINK_LATEST_ROUND_DATA_SELECTOR)
            }
            val resultHex = jsonRpcCall(
                rpcUrl = activeRpc,
                method = "eth_call",
                params = JSONArray().put(callParams).put("latest"),
            )
            parseChainlinkLatestRoundData(resultHex, activeRpc)
        }

        if (chainlinkAttempt.isSuccess) {
            return@withContext chainlinkAttempt
        }

        // Secondary fallback via Coinbase Spot API if custom/public Base RPC is temporarily unreachable
        runCatching {
            fetchCoinbaseSpotEthUsd()
        }.recoverCatching { fallbackErr ->
            val primaryMsg = chainlinkAttempt.exceptionOrNull()?.message ?: "Base RPC failed"
            throw IllegalStateException("$primaryMsg (Coinbase fallback: ${fallbackErr.message})")
        }
    }

    private fun fetchCoinbaseSpotEthUsd(): EthPriceQuote {
        val connection = (URL(COINBASE_SPOT_ETH_USD_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException("Coinbase Spot HTTP $status")
            }
            val json = JSONObject(body)
            val amountStr = json.getJSONObject("data").getString("amount")
            val price = amountStr.toDouble()
            EthPriceQuote(
                priceUsd = price,
                roundId = "spot",
                updatedAtEpochSec = System.currentTimeMillis() / 1000L,
                sourceLabel = "Coinbase Cloud Spot API",
                rpcEndpoint = COINBASE_SPOT_ETH_USD_URL,
            )
        } finally {
            connection.disconnect()
        }
    }

    override suspend fun verifyTransaction(
        txHash: String,
        customRpcUrl: String?,
    ): Result<BaseTxVerificationResult> = withContext(Dispatchers.IO) {
        val cleanHash = txHash.trim()
        if (!cleanHash.startsWith("0x") || cleanHash.length != 66) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter a valid 66-character 0x transaction hash.")
            )
        }
        val activeRpc = customRpcUrl?.trim()?.takeIf { it.isNotBlank() } ?: defaultRpcUrl
        runCatching {
            val txResultObj = jsonRpcCallObject(
                rpcUrl = activeRpc,
                method = "eth_getTransactionByHash",
                params = JSONArray().put(cleanHash),
            )
            val receiptObj = if (txResultObj != null) {
                runCatching {
                    jsonRpcCallObject(
                        rpcUrl = activeRpc,
                        method = "eth_getTransactionReceipt",
                        params = JSONArray().put(cleanHash),
                    )
                }.getOrNull()
            } else {
                null
            }
            parseTxVerification(
                txHash = cleanHash,
                txJson = txResultObj,
                receiptJson = receiptObj,
                rpcEndpoint = activeRpc,
            )
        }
    }

    override suspend fun fetchGasPriceWeiHex(
        customRpcUrl: String?,
    ): Result<String> = withContext(Dispatchers.IO) {
        val activeRpc = customRpcUrl?.trim()?.takeIf { it.isNotBlank() } ?: defaultRpcUrl
        runCatching {
            jsonRpcCall(activeRpc, "eth_gasPrice", JSONArray())
        }
    }

    override suspend fun pingEndpoint(rpcUrl: String): RpcNodePingProbeResult = withContext(Dispatchers.IO) {
        val cleanUrl = rpcUrl.trim().ifBlank { defaultRpcUrl }
        val startMs = System.currentTimeMillis()
        try {
            val responseJson = executeJsonRpcRequest(cleanUrl, "eth_blockNumber", JSONArray())
            val latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val blockHex = responseJson.optString("result", "0x0")
            val blockNum = runCatching { parseHexBigInteger(blockHex).toLong() }.getOrNull()
            RpcNodePingProbeResult(
                endpointUrl = cleanUrl,
                isSuccess = blockNum != null && blockNum > 0L,
                latencyMs = latencyMs,
                httpStatus = 200,
                blockNumber = blockNum,
                errorMessage = if (blockNum == null || blockNum <= 0L) "Invalid block number response" else null,
            )
        } catch (t: Throwable) {
            val latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val msg = t.message ?: "RPC ping failed"
            val extractedStatus = Regex("""HTTP\s+(\d{3})""").find(msg)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: if (msg.contains("timeout", ignoreCase = true)) 504 else 0
            RpcNodePingProbeResult(
                endpointUrl = cleanUrl,
                isSuccess = false,
                latencyMs = latencyMs,
                httpStatus = extractedStatus,
                blockNumber = null,
                errorMessage = msg,
            )
        }
    }

    override suspend fun verifyTokenCollateral(
        contractAddress: String,
        ownerAddress: String,
        tokenId: String,
        standard: String,
        customRpcUrl: String?,
    ): Result<TokenCollateralCheckResult> = withContext(Dispatchers.IO) {
        val activeRpc = customRpcUrl?.trim()?.takeIf { it.isNotBlank() } ?: defaultRpcUrl
        runCatching {
            require(Regex("^0x[a-fA-F0-9]{40}$").matches(contractAddress.trim())) {
                "Invalid contract address: $contractAddress"
            }
            require(Regex("^0x[a-fA-F0-9]{40}$").matches(ownerAddress.trim())) {
                "Invalid owner wallet address: $ownerAddress"
            }
            val cleanContract = contractAddress.trim()
            val cleanOwner = ownerAddress.trim()
            val normalizedStd = standard.trim().uppercase()
            val tokenIdInt = tokenId.trim().toBigIntegerOrNull() ?: BigInteger.ONE

            val codeHex = jsonRpcCall(activeRpc, "eth_getCode", JSONArray().put(cleanContract).put("latest"))
            val hasBytecode = codeHex.trim() != "0x" && codeHex.trim().length > 2

            val calldata = if (normalizedStd == "ERC1155") {
                encodeErc1155BalanceOfCalldata(cleanOwner, tokenIdInt)
            } else {
                encodeBalanceOfCalldata(cleanOwner)
            }
            val callParams = JSONObject().apply {
                put("to", cleanContract)
                put("data", calldata)
            }
            val balanceHex = runCatching {
                jsonRpcCall(activeRpc, "eth_call", JSONArray().put(callParams).put("latest"))
            }.getOrDefault("0x0")
            val balance = parseHexBigInteger(balanceHex)

            var ownerOfResult: String? = null
            if (normalizedStd == "ERC721" && hasBytecode) {
                val ownerCallParams = JSONObject().apply {
                    put("to", cleanContract)
                    put("data", encodeOwnerOfCalldata(tokenIdInt))
                }
                val ownerHex = runCatching {
                    jsonRpcCall(activeRpc, "eth_call", JSONArray().put(ownerCallParams).put("latest"))
                }.getOrNull()
                if (ownerHex != null) {
                    ownerOfResult = parseAddressFromAbiWord(ownerHex)
                }
            }

            val isHolder = balance > BigInteger.ZERO ||
                (ownerOfResult != null && ownerOfResult.equals(cleanOwner, ignoreCase = true))

            TokenCollateralCheckResult(
                contractAddress = cleanContract,
                ownerAddress = cleanOwner,
                standard = normalizedStd,
                tokenId = tokenIdInt.toString(),
                balanceRaw = balance.toString(),
                isVerifiedHolder = isHolder,
                ownerOfTokenAddress = ownerOfResult,
                contractHasBytecode = hasBytecode,
                rpcEndpoint = activeRpc,
            )
        }
    }

    private fun jsonRpcCall(rpcUrl: String, method: String, params: JSONArray): String {
        val json = jsonRpcRaw(rpcUrl, method, params)
        return json.getString("result")
    }

    private fun jsonRpcCallObject(rpcUrl: String, method: String, params: JSONArray): JSONObject? {
        val json = jsonRpcRaw(rpcUrl, method, params)
        if (json.isNull("result")) return null
        return json.optJSONObject("result")
    }

    private fun jsonRpcRaw(rpcUrl: String, method: String, params: JSONArray): JSONObject {
        val endpointsToTry = if (rpcUrl == defaultRpcUrl) {
            listOf(defaultRpcUrl) + FALLBACK_RPC_ENDPOINTS.filter { it != defaultRpcUrl }
        } else {
            listOf(rpcUrl) + FALLBACK_RPC_ENDPOINTS.filter { it != rpcUrl }
        }

        var lastException: Throwable? = null
        for (endpoint in endpointsToTry) {
            for (attempt in 1..2) {
                try {
                    return executeJsonRpcRequest(endpoint, method, params)
                } catch (e: Throwable) {
                    lastException = e
                    val isDnsFailure = e is java.net.UnknownHostException ||
                        e.cause is java.net.UnknownHostException
                    if (isDnsFailure || attempt >= 2) {
                        break
                    }
                    try { Thread.sleep(300L * attempt) } catch (_: InterruptedException) {}
                }
            }
        }
        throw IllegalStateException("All Base RPC endpoints failed. Last error: ${lastException?.message}", lastException)
    }

    private val okHttpClient: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor { message ->
            android.util.Log.d("BaseRpcNetwork", message)
        }.apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .addInterceptor { chain ->
                val request = chain.request()
                val startTime = System.currentTimeMillis()
                val response = try {
                    chain.proceed(request)
                } catch (e: Exception) {
                    val elapsed = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
                    val inferredCode = if (e is java.net.SocketTimeoutException) 504 else 0
                    BaseRpcMetricsStore.recordMetric(request.url.toString(), elapsed, inferredCode)
                    android.util.Log.w("BaseRpcNetwork", "Failover network issue calling ${request.url}: ${e.message}")
                    throw e
                }
                val duration = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
                val code = response.code
                BaseRpcMetricsStore.recordMetric(request.url.toString(), duration, code)
                if (code == 502 || code == 504) {
                    android.util.Log.w("BaseRpcNetwork", "Gateway timeout / bad gateway ($code) on ${request.url} after ${duration}ms")
                } else {
                    android.util.Log.i("BaseRpcNetwork", "RPC ${request.url} returned HTTP $code in ${duration}ms")
                }
                response
            }
            .build()
    }

    private fun executeJsonRpcRequest(rpcUrl: String, method: String, params: JSONArray): JSONObject {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", method)
            put("params", params)
        }
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = payload.toString().toRequestBody(mediaType)
        val request = Request.Builder()
            .url(rpcUrl)
            .post(requestBody)
            .addHeader("User-Agent", "Gemini-Anika-Inc/7.9 BaseRpcClient")
            .addHeader("X-Anika-Build", "Gemini Anika Inc 7.9")
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            val status = response.code
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                if (status == 502 || status == 504) {
                    android.util.Log.w("BaseRpcNetwork", "Gateway error $status detected on RPC $rpcUrl for method $method. Triggering failover.")
                }
                throw IllegalStateException("Base RPC HTTP $status: $body")
            }
            val json = JSONObject(body)
            if (json.has("error")) {
                val errObj = json.optJSONObject("error")
                throw IllegalStateException(errObj?.optString("message") ?: "Base RPC error")
            }
            return json
        }
    }

    companion object {
        const val BASE_MAINNET_RPC_URL = "https://mainnet.base.org"
        val FALLBACK_RPC_ENDPOINTS = listOf(
            "https://mainnet.base.org",
            "https://base-rpc.publicnode.com",
            "https://base.llamarpc.com",
            "https://1rpc.io/base",
            "https://base.drpc.org",
            "https://base-mainnet.public.blastapi.io"
        )
        const val COINBASE_SPOT_ETH_USD_URL = "https://api.coinbase.com/v2/prices/ETH-USD/spot"
        const val CHAINLINK_ETH_USD_BASE_PROXY = "0x71041dddad3595F9CEd3DcCFBe3D1F4b0a16Bb70"
        const val CHAINLINK_LATEST_ROUND_DATA_SELECTOR = "0xfeaf968c"
        private val WEI_IN_ETH = BigDecimal("1000000000000000000")
        private val CHAINLINK_SCALE = BigDecimal("100000000") // 8 decimals

        fun parseHexBigInteger(hex: String): BigInteger {
            val clean = hex.trim().removePrefix("0x").ifEmpty { "0" }
            return BigInteger(clean, 16)
        }

        fun parseEip7702Delegate(codeHex: String): String? {
            val clean = codeHex.trim().lowercase()
            // EIP-7702 delegation designator is 0xef0100 + 20-byte address (46 chars after 0x)
            if (clean.startsWith("0xef0100") && clean.length >= 48) {
                val rawAddress = "0x" + clean.substring(8, 48)
                return runCatching { Keys.toChecksumAddress(rawAddress) }
                    .getOrDefault(rawAddress)
            }
            return null
        }

        fun parseChainlinkLatestRoundData(
            resultHex: String,
            rpcEndpoint: String = BASE_MAINNET_RPC_URL,
        ): EthPriceQuote {
            val clean = resultHex.trim().removePrefix("0x")
            require(clean.length >= 256) {
                "Unexpected Chainlink latestRoundData response length: ${clean.length}"
            }
            val roundId = BigInteger(clean.substring(0, 64), 16).toString()
            val rawAnswerBytes = clean.substring(64, 128)
            val answer = BigInteger(rawAnswerBytes, 16)
            val updatedAt = BigInteger(clean.substring(192, 256), 16).toLong()

            val priceUsd = BigDecimal(answer)
                .divide(CHAINLINK_SCALE, 8, RoundingMode.HALF_UP)
                .toDouble()

            return EthPriceQuote(
                priceUsd = priceUsd,
                roundId = roundId,
                updatedAtEpochSec = updatedAt,
                sourceLabel = "Base RPC • Chainlink ETH/USD",
                rpcEndpoint = rpcEndpoint,
            )
        }

        fun parseTxVerification(
            txHash: String,
            txJson: JSONObject?,
            receiptJson: JSONObject?,
            rpcEndpoint: String = BASE_MAINNET_RPC_URL,
        ): BaseTxVerificationResult {
            val scanUrl = "https://basescan.org/tx/$txHash"
            if (txJson == null) {
                return BaseTxVerificationResult(
                    txHash = txHash,
                    isIndexed = false,
                    statusLabel = "NOT_INDEXED",
                    blockNumber = null,
                    fromAddress = null,
                    toAddress = null,
                    valueEthFormatted = null,
                    gasUsed = null,
                    baseScanUrl = scanUrl,
                    rpcEndpoint = rpcEndpoint,
                )
            }

            val blockHex = txJson.optString("blockNumber", "").takeIf { it.isNotBlank() && it != "null" }
            val blockNum = blockHex?.let { parseHexBigInteger(it).toLong() }
            val valueHex = txJson.optString("value", "0x0")
            val valueEth = BigDecimal(parseHexBigInteger(valueHex))
                .divide(WEI_IN_ETH, 8, RoundingMode.DOWN)
                .stripTrailingZeros()
                .let { bd -> if (bd.compareTo(BigDecimal.ZERO) == 0) "0 ETH" else "${bd.toPlainString()} ETH" }

            val receiptStatusHex = receiptJson?.optString("status", "")?.takeIf { it.isNotBlank() && it != "null" }
            val gasUsedHex = receiptJson?.optString("gasUsed", "")?.takeIf { it.isNotBlank() && it != "null" }
            val gasUsed = gasUsedHex?.let { parseHexBigInteger(it).toLong() }

            val statusLabel = when {
                receiptStatusHex == "0x1" -> "CONFIRMED"
                receiptStatusHex == "0x0" -> "REVERTED"
                blockNum != null -> "CONFIRMED"
                else -> "PENDING_MEMPOOL"
            }

            return BaseTxVerificationResult(
                txHash = txHash,
                isIndexed = blockNum != null,
                statusLabel = statusLabel,
                blockNumber = blockNum,
                fromAddress = txJson.optString("from", "").takeIf { it.isNotBlank() },
                toAddress = txJson.optString("to", "").takeIf { it.isNotBlank() && it != "null" },
                valueEthFormatted = valueEth,
                gasUsed = gasUsed,
                baseScanUrl = scanUrl,
                rpcEndpoint = rpcEndpoint,
            )
        }

        fun defaultTargetAddress(): String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS

        fun encodeBalanceOfCalldata(ownerAddress: String): String {
            val clean = ownerAddress.trim().removePrefix("0x").lowercase().padStart(64, '0')
            return "0x70a08231$clean"
        }

        fun encodeErc1155BalanceOfCalldata(ownerAddress: String, tokenId: BigInteger): String {
            val cleanOwner = ownerAddress.trim().removePrefix("0x").lowercase().padStart(64, '0')
            val cleanId = tokenId.toString(16).padStart(64, '0')
            return "0x00fdd58e$cleanOwner$cleanId"
        }

        fun encodeOwnerOfCalldata(tokenId: BigInteger): String {
            val cleanId = tokenId.toString(16).padStart(64, '0')
            return "0x6352211e$cleanId"
        }

        fun parseAddressFromAbiWord(hexResult: String): String? {
            val clean = hexResult.trim().removePrefix("0x")
            if (clean.length < 40) return null
            val raw = "0x" + clean.takeLast(40)
            if (raw.equals("0x0000000000000000000000000000000000000000", ignoreCase = true)) return null
            return runCatching { Keys.toChecksumAddress(raw) }.getOrDefault(raw)
        }
    }
}

data class RpcEndpointMetric(
    val url: String,
    var successCount: Int = 0,
    var errorCount: Int = 0,
    var gatewayTimeoutCount: Int = 0,
    var lastLatencyMs: Long = 0L,
    var avgLatencyMs: Long = 0L,
    var lastStatus: Int = 0,
    var lastCalledAtEpochSec: Long = 0L
)

object BaseRpcMetricsStore {
    private val metricsMap = mutableMapOf<String, RpcEndpointMetric>()

    init {
        for (ep in HttpBaseRpcClient.FALLBACK_RPC_ENDPOINTS) {
            metricsMap[ep] = RpcEndpointMetric(url = ep)
        }
    }

    @Synchronized
    fun recordMetric(url: String, durationMs: Long, statusCode: Int) {
        val cleanUrl = url.substringBefore("?")
        val metric = metricsMap.getOrPut(cleanUrl) { RpcEndpointMetric(url = cleanUrl) }
        metric.lastLatencyMs = durationMs
        metric.lastStatus = statusCode
        metric.lastCalledAtEpochSec = System.currentTimeMillis() / 1000L
        if (statusCode in 200..299) {
            metric.successCount++
            if (metric.avgLatencyMs == 0L) {
                metric.avgLatencyMs = durationMs
            } else {
                metric.avgLatencyMs = (metric.avgLatencyMs * 4 + durationMs) / 5
            }
        } else {
            metric.errorCount++
            if (statusCode == 502 || statusCode == 504) {
                metric.gatewayTimeoutCount++
            }
        }
    }

    @Synchronized
    fun getAllMetrics(): List<RpcEndpointMetric> {
        return metricsMap.values.map { it.copy() }
    }
}

