package com.example.wallet

import com.example.data.model.AnikaSeedData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.web3j.crypto.Keys
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.Locale
import java.util.concurrent.TimeUnit

data class BaseAddressInspection(
    val inputAddress: String,
    val isValidHex: Boolean,
    val checksumAddress: String?,
    val isChecksumMatched: Boolean,
    val accountKind: String, // "LIVE_CONTRACT", "EOA_WALLET", "UNCHECKED"
    val bytecodeBytes: Int,
    val ethBalanceFormatted: String,
    val nonce: Long,
    val errorMessage: String? = null,
)

data class BaseErc20BalanceResult(
    val tokenAddress: String,
    val holderAddress: String,
    val symbol: String,
    val decimals: Int,
    val rawUnits: BigInteger,
    val formattedBalance: String,
)

data class BaseGasFeeEstimate(
    val gasLimit: BigInteger,
    val gasPriceWei: BigInteger,
    val maxPriorityFeeWei: BigInteger,
    val gasPriceGwei: String,
    val totalFeeEth: String,
    val estimatedUsd: Double?,
)

data class DecodedCalldataResult(
    val selectorHex: String,
    val knownSignature: String,
    val wordCount: Int,
    val wordsHex: List<String>,
    val decodedSummary: String,
)

enum class BaseCalldataPreset(val label: String, val selector: String, val signature: String) {
    ERC20_TRANSFER("ERC-20 transfer(address,uint256)", "0xa9059cbb", "transfer(address,uint256)"),
    ERC20_APPROVE("ERC-20 approve(address,uint256)", "0x095ea7b3", "approve(address,uint256)"),
    ERC20_BALANCE_OF("ERC-20 balanceOf(address)", "0x70a08231", "balanceOf(address)"),
}

object BaseWalletCodec {

    private val KNOWN_SELECTORS = mapOf(
        "0xa9059cbb" to "transfer(address to, uint256 amount)",
        "0x095ea7b3" to "approve(address spender, uint256 amount)",
        "0x23b872dd" to "transferFrom(address from, address to, uint256 amount)",
        "0x70a08231" to "balanceOf(address owner)",
        "0xdd62ed3e" to "allowance(address owner, address spender)",
        "0x40c10f19" to "mint(address to, uint256 amount)",
        "0xa0712d68" to "mint(uint256 quantity)",
        "0x84bb1e8e" to "claim(address receiver, uint256 quantity)",
        "0xa1448194" to "safeMint(address to, uint256 tokenId)",
    )

    fun isValidEvmAddress(address: String): Boolean {
        val clean = address.trim()
        return clean.matches(Regex("^0x[0-9a-fA-F]{40}$"))
    }

    fun toEip55Checksum(address: String): Result<String> {
        val clean = address.trim()
        if (!isValidEvmAddress(clean)) {
            return Result.failure(IllegalArgumentException("Invalid 20-byte EVM address (expected 0x + 40 hex chars)."))
        }
        return Result.success(Keys.toChecksumAddress(clean))
    }

    fun padAddress32(address: String): Result<String> {
        val clean = address.trim()
        if (!isValidEvmAddress(clean)) {
            return Result.failure(IllegalArgumentException("Invalid address argument: $address"))
        }
        return Result.success(clean.removePrefix("0x").lowercase(Locale.US).padStart(64, '0'))
    }

    fun padUint256(value: BigInteger): Result<String> {
        if (value < BigInteger.ZERO) {
            return Result.failure(IllegalArgumentException("uint256 value cannot be negative."))
        }
        val hex = value.toString(16)
        if (hex.length > 64) {
            return Result.failure(IllegalArgumentException("Value overflows uint256."))
        }
        return Result.success(hex.padStart(64, '0'))
    }

    fun decimalToTokenUnits(decimalAmount: String, decimals: Int): Result<BigInteger> {
        val trimmed = decimalAmount.trim()
        val parsed = trimmed.toBigDecimalOrNull()
            ?: return Result.failure(IllegalArgumentException("Enter a valid numeric token amount."))
        if (parsed < BigDecimal.ZERO) {
            return Result.failure(IllegalArgumentException("Token amount must be >= 0."))
        }
        val scaled = parsed.multiply(BigDecimal.TEN.pow(decimals.coerceIn(0, 36)))
        return Result.success(scaled.setScale(0, RoundingMode.DOWN).toBigInteger())
    }

    fun encodeErc20Calldata(
        preset: BaseCalldataPreset,
        targetAddress: String,
        rawAmountUnits: BigInteger = BigInteger.ZERO,
    ): Result<String> {
        val paddedAddr = padAddress32(targetAddress).getOrElse { return Result.failure(it) }
        return when (preset) {
            BaseCalldataPreset.ERC20_BALANCE_OF -> Result.success("${preset.selector}$paddedAddr")
            BaseCalldataPreset.ERC20_TRANSFER,
            BaseCalldataPreset.ERC20_APPROVE -> {
                val paddedAmount = padUint256(rawAmountUnits).getOrElse { return Result.failure(it) }
                Result.success("${preset.selector}$paddedAddr$paddedAmount")
            }
        }
    }

    private val ADDRESS_ARG_INDICES = mapOf(
        "0xa9059cbb" to setOf(0),
        "0x095ea7b3" to setOf(0),
        "0x23b872dd" to setOf(0, 1),
        "0x70a08231" to setOf(0),
        "0xdd62ed3e" to setOf(0, 1),
        "0x40c10f19" to setOf(0),
        "0x84bb1e8e" to setOf(0),
        "0xa1448194" to setOf(0),
    )

    fun decodeCalldata(rawHex: String): Result<DecodedCalldataResult> {
        val trimmed = rawHex.trim()
        if (trimmed == "0x" || trimmed.isEmpty()) {
            return Result.success(
                DecodedCalldataResult(
                    selectorHex = "0x",
                    knownSignature = "Native ETH Transfer (Empty Calldata)",
                    wordCount = 0,
                    wordsHex = emptyList(),
                    decodedSummary = "Plain native value transfer without EVM contract invocation.",
                ),
            )
        }
        val body = trimmed.removePrefix("0x").lowercase(Locale.US)
        if (!body.matches(Regex("^[0-9a-f]+$")) || body.length < 8 || body.length % 2 != 0) {
            return Result.failure(IllegalArgumentException("Calldata must be valid even-length hex with at least 4 selector bytes."))
        }
        val selector = "0x${body.substring(0, 8)}"
        val argsHex = body.substring(8)
        val words = argsHex.chunked(64)
        val known = KNOWN_SELECTORS[selector] ?: "Custom / Unrecognized Selector ($selector)"
        val addressIndices = ADDRESS_ARG_INDICES[selector]
        val summary = buildString {
            append("Selector: $selector -> $known")
            if (words.isNotEmpty()) {
                append(" | ${words.size} ABI word(s)")
                words.forEachIndexed { idx, w ->
                    val hasZeroHighBytes = w.length == 64 && w.startsWith("000000000000000000000000")
                    val expectAddress = addressIndices?.contains(idx) == true
                    if (w.length == 64 && expectAddress && hasZeroHighBytes) {
                        val maybeAddr = Keys.toChecksumAddress("0x${w.substring(24)}")
                        append("\n  arg[$idx] address: $maybeAddr")
                    } else if (w.length == 64 && addressIndices == null && hasZeroHighBytes) {
                        val maybeAddr = Keys.toChecksumAddress("0x${w.substring(24)}")
                        val bi = BigInteger(w, 16)
                        append("\n  arg[$idx] uint256: $bi (or address $maybeAddr)")
                    } else if (w.length == 64) {
                        val bi = BigInteger(w, 16)
                        append("\n  arg[$idx] uint256: $bi")
                    } else {
                        append("\n  arg[$idx] trailing (${w.length / 2}B): 0x$w")
                    }
                }
            }
        }
        return Result.success(
            DecodedCalldataResult(
                selectorHex = selector,
                knownSignature = known,
                wordCount = words.size,
                wordsHex = words,
                decodedSummary = summary,
            ),
        )
    }
}

class BaseWalletToolsEngine(
    private val rpcUrl: String = HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun inspectAddressOnBase(address: String): BaseAddressInspection = withContext(Dispatchers.IO) {
        val clean = address.trim()
        if (!BaseWalletCodec.isValidEvmAddress(clean)) {
            return@withContext BaseAddressInspection(
                inputAddress = clean,
                isValidHex = false,
                checksumAddress = null,
                isChecksumMatched = false,
                accountKind = "INVALID",
                bytecodeBytes = 0,
                ethBalanceFormatted = "-- ETH",
                nonce = 0L,
                errorMessage = "Invalid EVM address format (expected 0x followed by 40 hex characters).",
            )
        }
        val checksum = Keys.toChecksumAddress(clean)
        val checksumExact = clean == checksum || clean == clean.lowercase(Locale.US)
        try {
            val balanceHex = callRpc("eth_getBalance", JSONArray().put(checksum).put("latest"))
            val nonceHex = callRpc("eth_getTransactionCount", JSONArray().put(checksum).put("latest"))
            val codeHex = callRpc("eth_getCode", JSONArray().put(checksum).put("latest"))
            val byteLen = codeHex.removePrefix("0x").length / 2
            val wei = hexToBigInteger(balanceHex)
            val ethStr = BigDecimal(wei).divide(BigDecimal.TEN.pow(18), 6, RoundingMode.HALF_UP).toPlainString() + " ETH"
            BaseAddressInspection(
                inputAddress = clean,
                isValidHex = true,
                checksumAddress = checksum,
                isChecksumMatched = checksumExact,
                accountKind = if (byteLen > 0) "LIVE_CONTRACT" else "EOA_WALLET",
                bytecodeBytes = byteLen,
                ethBalanceFormatted = ethStr,
                nonce = hexToBigInteger(nonceHex).toLong(),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            BaseAddressInspection(
                inputAddress = clean,
                isValidHex = true,
                checksumAddress = checksum,
                isChecksumMatched = checksumExact,
                accountKind = "RPC_UNREACHABLE",
                bytecodeBytes = 0,
                ethBalanceFormatted = "-- ETH",
                nonce = 0L,
                errorMessage = e.localizedMessage ?: "Base RPC inspection failed.",
            )
        }
    }

    suspend fun queryErc20Balance(
        tokenAddress: String,
        holderAddress: String,
        fallbackSymbol: String = "TOKEN",
        fallbackDecimals: Int = 18,
    ): Result<BaseErc20BalanceResult> = withContext(Dispatchers.IO) {
        try {
            val cleanToken = BaseWalletCodec.toEip55Checksum(tokenAddress).getOrThrow()
            val cleanHolder = BaseWalletCodec.toEip55Checksum(holderAddress).getOrThrow()
            val callData = BaseWalletCodec.encodeErc20Calldata(BaseCalldataPreset.ERC20_BALANCE_OF, cleanHolder).getOrThrow()

            val rawBalanceHex = ethCall(cleanToken, callData)
            val rawBalance = hexToBigInteger(rawBalanceHex)

            val decimals = runCatching {
                val hex = ethCall(cleanToken, "0x313ce567")
                hexToBigInteger(hex).toInt().coerceIn(0, 36)
            }.getOrDefault(fallbackDecimals)

            val symbol = runCatching {
                val hex = ethCall(cleanToken, "0x95d89b41")
                decodeAbiString(hex).ifBlank { fallbackSymbol }
            }.getOrDefault(fallbackSymbol)

            val divisor = BigDecimal.TEN.pow(decimals)
            val human = BigDecimal(rawBalance).divide(divisor, 6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

            Result.success(
                BaseErc20BalanceResult(
                    tokenAddress = cleanToken,
                    holderAddress = cleanHolder,
                    symbol = symbol,
                    decimals = decimals,
                    rawUnits = rawBalance,
                    formattedBalance = "$human $symbol",
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun estimateBaseTransactionFee(
        fromAddress: String,
        toAddress: String,
        valueWeiHex: String,
        dataHex: String,
        ethUsdPrice: Double?,
    ): Result<BaseGasFeeEstimate> = withContext(Dispatchers.IO) {
        try {
            val cleanFrom = BaseWalletCodec.toEip55Checksum(fromAddress).getOrThrow()
            val cleanTo = BaseWalletCodec.toEip55Checksum(toAddress).getOrThrow()
            val txObj = JSONObject().apply {
                put("from", cleanFrom)
                put("to", cleanTo)
                put("value", valueWeiHex.ifBlank { "0x0" })
                if (dataHex.isNotBlank() && dataHex != "0x") {
                    put("data", dataHex)
                }
            }
            val gasHex = callRpc("eth_estimateGas", JSONArray().put(txObj))
            val gasPriceHex = callRpc("eth_gasPrice", JSONArray())
            val priorityHex = runCatching { callRpc("eth_maxPriorityFeePerGas", JSONArray()) }.getOrDefault("0x0")

            val gasLimit = hexToBigInteger(gasHex)
            val gasPriceWei = hexToBigInteger(gasPriceHex)
            val priorityWei = hexToBigInteger(priorityHex)
            val totalWei = gasLimit.multiply(gasPriceWei)
            val totalEthBd = BigDecimal(totalWei).divide(BigDecimal.TEN.pow(18), 8, RoundingMode.HALF_UP)
            val gasPriceGwei = BigDecimal(gasPriceWei).divide(BigDecimal.TEN.pow(9), 4, RoundingMode.HALF_UP)
            val estUsd = ethUsdPrice?.takeIf { it > 0.0 }?.let { totalEthBd.toDouble() * it }

            Result.success(
                BaseGasFeeEstimate(
                    gasLimit = gasLimit,
                    gasPriceWei = gasPriceWei,
                    maxPriorityFeeWei = priorityWei,
                    gasPriceGwei = gasPriceGwei.toPlainString(),
                    totalFeeEth = totalEthBd.toPlainString(),
                    estimatedUsd = estUsd,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun ethCall(to: String, data: String): String {
        val obj = JSONObject().apply {
            put("to", to)
            put("data", data)
        }
        return callRpc("eth_call", JSONArray().put(obj).put("latest"))
    }

    private fun callRpc(method: String, params: JSONArray): String {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", method)
            put("params", params)
        }
        val req = Request.Builder()
            .url(rpcUrl)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Base RPC HTTP ${resp.code} on $method")
            }
            val json = JSONObject(raw)
            if (json.has("error") && !json.isNull("error")) {
                throw IllegalStateException("Base RPC error ($method): ${json.getJSONObject("error").optString("message")}")
            }
            return json.optString("result", "0x0")
        }
    }

    private fun hexToBigInteger(hex: String): BigInteger {
        val clean = hex.removePrefix("0x").ifBlank { "0" }
        return BigInteger(clean, 16)
    }

    private fun decodeAbiString(hex: String): String {
        val clean = hex.removePrefix("0x")
        if (clean.length < 128) return ""
        val lenHex = clean.substring(64, 128)
        val len = BigInteger(lenHex, 16).toInt().coerceIn(0, 64)
        val strHex = clean.substring(128).take(len * 2)
        val bytes = strHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        return String(bytes, Charsets.UTF_8).trim { it <= ' ' || it == '\u0000' }
    }

    companion object {
        val BASE_POPULAR_TOKENS = listOf(
            "ANIKA" to AnikaSeedData.ANIKA_TOKEN_ADDRESS,
            "USDC" to "0x833589fCD6eDb6E08f4c7C32D4f71b54bdA02913",
            "WETH" to "0x4200000000000000000000000000000000000006",
            "cbBTC" to "0xcbB7C0000aB88B473b1f5aFd9ef808440eed33Bf",
            "cbETH" to "0x2Ae3F1Ec7F1F5012CFEab0185bfc7aa3cf0DEc22",
        )
    }
}
