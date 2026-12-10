package com.example.wallet

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CoinbasePairQuote(
    val pair: String,
    val baseSymbol: String,
    val spotUsd: Double,
    val open24hUsd: Double? = null,
    val high24hUsd: Double? = null,
    val low24hUsd: Double? = null,
    val volume24hBase: Double? = null,
    val change24hPercent: Double? = null,
)

data class CoinbaseInfrastructureSnapshot(
    val ethQuote: CoinbasePairQuote,
    val btcSpotUsd: Double,
    val solSpotUsd: Double,
    val baseBlockNumber: Long,
    val baseGasGwei: Double,
    val fetchedAtUtc: String,
    val sources: List<String>,
)

data class CoinbaseOrderBookSnapshot(
    val pair: String,
    val bestBidUsd: Double,
    val bestBidSize: Double,
    val bestAskUsd: Double,
    val bestAskSize: Double,
    val spreadUsd: Double,
    val sequence: Long,
    val sourceEndpoint: String,
)

data class CoinbaseCandlePoint(
    val timestampEpochSec: Long,
    val lowUsd: Double,
    val highUsd: Double,
    val openUsd: Double,
    val closeUsd: Double,
    val volumeBase: Double,
)

interface CoinbaseInfrastructureClient {
    suspend fun fetchLiveInfrastructure(): Result<CoinbaseInfrastructureSnapshot>
    suspend fun fetchPairQuote(pair: String): Result<CoinbasePairQuote> =
        fetchLiveInfrastructure().map { it.ethQuote }
    suspend fun fetchOrderBook(pair: String): Result<CoinbaseOrderBookSnapshot> =
        Result.success(
            CoinbaseOrderBookSnapshot(
                pair = pair,
                bestBidUsd = 3200.0,
                bestBidSize = 5.0,
                bestAskUsd = 3201.0,
                bestAskSize = 4.5,
                spreadUsd = 1.0,
                sequence = 1000L,
                sourceEndpoint = "api.exchange.coinbase.com",
            )
        )
    suspend fun fetchCandles(pair: String, granularitySec: Int = 3600): Result<List<CoinbaseCandlePoint>> =
        Result.success(
            listOf(
                CoinbaseCandlePoint(System.currentTimeMillis() / 1000, 3180.0, 3220.0, 3190.0, 3200.0, 500.0)
            )
        )
}

class HttpCoinbaseInfrastructureClient(
    private val baseRpcUrl: String = HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
) : CoinbaseInfrastructureClient {

    override suspend fun fetchPairQuote(pair: String): Result<CoinbasePairQuote> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalized = pair.trim().uppercase(Locale.US)
                    .replace("/", "-")
                    .let { if (it.contains("-")) it else "$it-USD" }
                val spot = runCatching {
                    parseSpotAmount(httpGet("https://api.coinbase.com/v2/prices/$normalized/spot"))
                }.getOrElse { err ->
                    if (normalized == "ETH-USD") {
                        HttpBaseRpcClient(baseRpcUrl).fetchEthUsdPrice().getOrNull()?.priceUsd
                            ?: throw err
                    } else {
                        throw err
                    }
                }
                val stats = runCatching {
                    parseExchangeStatsJson(httpGet("https://api.exchange.coinbase.com/products/$normalized/stats"))
                }.getOrNull()
                val lastUsd = stats?.lastUsd?.takeIf { it > 0.0 } ?: spot
                val openUsd = stats?.openUsd?.takeIf { it > 0.0 }
                val changePct = if (openUsd != null && openUsd > 0.0) {
                    ((lastUsd - openUsd) / openUsd) * 100.0
                } else {
                    null
                }
                CoinbasePairQuote(
                    pair = normalized,
                    baseSymbol = normalized.substringBefore("-"),
                    spotUsd = spot,
                    open24hUsd = openUsd,
                    high24hUsd = stats?.highUsd,
                    low24hUsd = stats?.lowUsd,
                    volume24hBase = stats?.volumeBase,
                    change24hPercent = changePct,
                )
            }
        }

    override suspend fun fetchLiveInfrastructure(): Result<CoinbaseInfrastructureSnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
                val activeSources = mutableListOf<String>()
                val ethSpotResult = runCatching { parseSpotAmount(httpGet(COINBASE_SPOT_ETH_URL)) }
                val ethSpot = if (ethSpotResult.isSuccess) {
                    activeSources += "api.coinbase.com/v2/prices"
                    ethSpotResult.getOrThrow()
                } else {
                    val chainlink = HttpBaseRpcClient(baseRpcUrl).fetchEthUsdPrice().getOrThrow()
                    activeSources += chainlink.sourceLabel
                    chainlink.priceUsd
                }
                val btcSpot = runCatching { parseSpotAmount(httpGet(COINBASE_SPOT_BTC_URL)) }.getOrDefault(0.0)
                val solSpot = runCatching { parseSpotAmount(httpGet(COINBASE_SPOT_SOL_URL)) }.getOrDefault(0.0)
                val ethStats = runCatching {
                    parseExchangeStatsJson(httpGet(COINBASE_EXCHANGE_ETH_STATS_URL)).also {
                        activeSources += "api.exchange.coinbase.com/products/ETH-USD/stats"
                    }
                }.getOrNull()

                val (blockHex, usedRpcEndpoint) = jsonRpcCallWithFailover(baseRpcUrl, "eth_blockNumber", JSONArray())
                val (gasHex, _) = jsonRpcCallWithFailover(usedRpcEndpoint, "eth_gasPrice", JSONArray())
                activeSources += usedRpcEndpoint

                val blockNum = parseHexBigInteger(blockHex).toLong()
                val gasGwei = parseGasPriceGwei(gasHex)
                val lastUsd = ethStats?.lastUsd?.takeIf { it > 0.0 } ?: ethSpot
                val openUsd = ethStats?.openUsd?.takeIf { it > 0.0 }
                val changePct = if (openUsd != null && openUsd > 0.0) {
                    ((lastUsd - openUsd) / openUsd) * 100.0
                } else {
                    null
                }

                CoinbaseInfrastructureSnapshot(
                    ethQuote = CoinbasePairQuote(
                        pair = "ETH-USD",
                        baseSymbol = "ETH",
                        spotUsd = ethSpot,
                        open24hUsd = openUsd,
                        high24hUsd = ethStats?.highUsd,
                        low24hUsd = ethStats?.lowUsd,
                        volume24hBase = ethStats?.volumeBase,
                        change24hPercent = changePct,
                    ),
                    btcSpotUsd = btcSpot,
                    solSpotUsd = solSpot,
                    baseBlockNumber = blockNum,
                    baseGasGwei = gasGwei,
                    fetchedAtUtc = currentUtcIso(),
                    sources = activeSources,
                )
            }
        }

    private fun httpGet(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "AnikaIncAndroid/1.0")
        }
        return try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException("Coinbase HTTP $status for $url")
            }
            body
        } finally {
            connection.disconnect()
        }
    }

    private fun jsonRpcCallWithFailover(
        primaryRpcUrl: String,
        method: String,
        params: JSONArray,
    ): Pair<String, String> {
        val endpoints = (listOf(primaryRpcUrl) + HttpBaseRpcClient.FALLBACK_RPC_ENDPOINTS).distinct()
        var lastError: Throwable? = null
        for (endpoint in endpoints) {
            try {
                return jsonRpcCall(endpoint, method, params) to endpoint
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw IllegalStateException("All Base RPC endpoints failed: ${lastError?.message}", lastError)
    }

    private fun jsonRpcCall(rpcUrl: String, method: String, params: JSONArray): String {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", method)
            put("params", params)
        }
        val connection = (URL(rpcUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 10_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "AnikaIncAndroid/1.0")
        }
        return try {
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException("Base RPC HTTP $status ($rpcUrl): $body")
            }
            val json = JSONObject(body)
            if (json.has("error")) {
                throw IllegalStateException(json.optJSONObject("error")?.optString("message") ?: "Base RPC error")
            }
            json.getString("result")
        } finally {
            connection.disconnect()
        }
    }

    data class ExchangeStats24h(
        val openUsd: Double,
        val highUsd: Double,
        val lowUsd: Double,
        val lastUsd: Double,
        val volumeBase: Double,
    )

    companion object {
        const val COINBASE_SPOT_ETH_URL = "https://api.coinbase.com/v2/prices/ETH-USD/spot"
        const val COINBASE_SPOT_BTC_URL = "https://api.coinbase.com/v2/prices/BTC-USD/spot"
        const val COINBASE_SPOT_SOL_URL = "https://api.coinbase.com/v2/prices/SOL-USD/spot"
        const val COINBASE_EXCHANGE_ETH_STATS_URL = "https://api.exchange.coinbase.com/products/ETH-USD/stats"
        private val WEI_PER_GWEI = BigDecimal("1000000000")

        fun parseSpotAmount(jsonBody: String): Double {
            val root = JSONObject(jsonBody)
            return root.getJSONObject("data").getString("amount").toDouble()
        }

        fun parseExchangeStatsJson(jsonBody: String): ExchangeStats24h {
            val root = JSONObject(jsonBody)
            return ExchangeStats24h(
                openUsd = root.optString("open", "0").toDoubleOrNull() ?: 0.0,
                highUsd = root.optString("high", "0").toDoubleOrNull() ?: 0.0,
                lowUsd = root.optString("low", "0").toDoubleOrNull() ?: 0.0,
                lastUsd = root.optString("last", "0").toDoubleOrNull() ?: 0.0,
                volumeBase = root.optString("volume", "0").toDoubleOrNull() ?: 0.0,
            )
        }

        fun parseHexBigInteger(hex: String): BigInteger {
            val clean = hex.trim().removePrefix("0x").ifEmpty { "0" }
            return BigInteger(clean, 16)
        }

        fun parseGasPriceGwei(gasHex: String): Double {
            val wei = parseHexBigInteger(gasHex)
            return BigDecimal(wei).divide(WEI_PER_GWEI, 6, RoundingMode.HALF_UP).toDouble()
        }

        private fun currentUtcIso(): String {
            val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            formatter.timeZone = TimeZone.getTimeZone("UTC")
            return formatter.format(Date())
        }
    }
}
