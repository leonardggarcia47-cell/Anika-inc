package com.example.web3

import com.example.data.model.AnikaSeedData
import com.example.wallet.LeonardGarciaRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.web3j.crypto.Hash
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

enum class GasPaymentMode(
    val shortLabel: String,
    val title: String,
    val tokenSymbol: String,
    val requiresEthInWallet: Boolean,
    val description: String,
) {
    USDC_PAYMASTER(
        shortLabel = "USDC Paymaster",
        title = "Pay Gas in USDC (ERC-4337 Paymaster)",
        tokenSymbol = "USDC",
        requiresEthInWallet = false,
        description = "Settle Base gas fees from your Circle USDC balance using an ERC-20 paymaster allowance.",
    ),
    SPONSORED_PAYMASTER(
        shortLabel = "Sponsored (0 ETH)",
        title = "Gasless Sponsored (EIP-7677 Paymaster)",
        tokenSymbol = "SPONSORED",
        requiresEthInWallet = false,
        description = "Route transaction gas through your configured EIP-7677 paymaster RPC URL (no ETH needed).",
    ),
    EIP2612_PERMIT_RELAY(
        shortLabel = "EIP-2612 Permit",
        title = "Gasless Permit Signature (Zero-ETH Approve)",
        tokenSymbol = "USDC",
        requiresEthInWallet = false,
        description = "Sign an off-chain ERC-20 permit authorization so a relayer can pay Base gas instead of you.",
    ),
    ANIKA_GAS_TANK(
        shortLabel = "ANIKA Credit",
        title = "ANIKA Token Gas Credit Relayer",
        tokenSymbol = "ANIKA",
        requiresEthInWallet = false,
        description = "Back gas costs with your verified ANIKA ERC-20 balance via signed relayer authorization.",
    ),
    CUSTOM_ERC20(
        shortLabel = "Custom ERC-20",
        title = "Pay Gas with Any Base ERC-20 Token",
        tokenSymbol = "TOKEN",
        requiresEthInWallet = false,
        description = "Check live balance and build an EIP-681 approve payload for any Base ERC-20 token contract.",
    ),
    ETH_NATIVE(
        shortLabel = "Native ETH",
        title = "Standard Base L2 Native ETH",
        tokenSymbol = "ETH",
        requiresEthInWallet = true,
        description = "Direct EOA gas payment in ETH on Base Mainnet (8453).",
    ),
}

data class GasFeeComparison(
    val gasPriceGwei: Double,
    val estimatedGasUnits: Long,
    val ethPriceUsd: Double,
    val ethCost: Double,
    val usdCost: Double,
    val usdcCostWithBuffer: Double,
    val paymasterBufferPercent: Double,
    val congestionLevel: String,
    val rpcEndpoint: String,
    val checkedAtUtc: String,
) {
    val usdcUnitsRaw: BigInteger
        get() = BigDecimal.valueOf(usdcCostWithBuffer)
            .multiply(BigDecimal.valueOf(1_000_000L))
            .setScale(0, RoundingMode.CEILING)
            .toBigInteger()
}

data class PaymasterProbeResult(
    val endpointUrl: String,
    val reachable: Boolean,
    val chainIdHex: String?,
    val paymasterSupported: Boolean,
    val detail: String,
    val checkedAtUtc: String,
)

object GasPaymentEngine {
    const val BASE_USDC_ADDRESS = "0x833589fCD6eDb6E08f4c7C32D4f71b54bdA02913"
    const val BASE_USDC_DECIMALS = 6
    const val BASE_ANIKA_ADDRESS = AnikaSeedData.ANIKA_TOKEN_ADDRESS
    const val BASE_ANIKA_DECIMALS = 18
    const val ENTRY_POINT_V07_ADDRESS = "0x0000000071727De22E5E9d8BAf0edAc6f37da032"
    const val DEFAULT_ANCHOR_GAS_UNITS = 65_000L
    const val DEFAULT_PAYMASTER_BUFFER_PERCENT = 5.0

    fun parseHexBigInteger(hex: String?): BigInteger {
        val clean = hex?.trim()?.removePrefix("0x").orEmpty()
        if (clean.isEmpty()) return BigInteger.ZERO
        return runCatching { BigInteger(clean, 16) }.getOrDefault(BigInteger.ZERO)
    }

    fun formatTokenBalance(raw: String?, decimals: Int, symbol: String): String {
        val value = raw?.trim()?.toBigIntegerOrNull() ?: return "0 $symbol"
        if (value == BigInteger.ZERO) return "0 $symbol"
        val divisor = BigDecimal.TEN.pow(decimals.coerceIn(0, 18))
        val scaled = BigDecimal(value).divide(divisor, decimals.coerceAtMost(6), RoundingMode.DOWN)
            .stripTrailingZeros()
            .toPlainString()
        return "$scaled $symbol"
    }

    fun calculateGasComparison(
        rawGasPriceWeiHex: String?,
        ethPriceUsd: Double,
        estimatedGasUnits: Long = DEFAULT_ANCHOR_GAS_UNITS,
        paymasterBufferPercent: Double = DEFAULT_PAYMASTER_BUFFER_PERCENT,
        rpcEndpoint: String = "https://mainnet.base.org",
    ): GasFeeComparison {
        val wei = parseHexBigInteger(rawGasPriceWeiHex)
        val effectiveWei = if (wei > BigInteger.ZERO) wei else BigInteger.valueOf(10_000_000L) // 0.01 gwei fallback if RPC returns 0
        val gwei = BigDecimal(effectiveWei)
            .divide(BigDecimal.valueOf(1_000_000_000L), 6, RoundingMode.HALF_UP)
            .toDouble()
        val ethCost = BigDecimal(effectiveWei)
            .multiply(BigDecimal.valueOf(estimatedGasUnits.coerceAtLeast(21_000L)))
            .divide(BigDecimal("1000000000000000000"), 10, RoundingMode.HALF_UP)
            .toDouble()
        val validEthUsd = if (ethPriceUsd.isFinite() && ethPriceUsd > 0.0) ethPriceUsd else 0.0
        val usdCost = ethCost * validEthUsd
        val bufferMultiplier = 1.0 + (paymasterBufferPercent.coerceIn(0.0, 50.0) / 100.0)
        // Minimum realistic displayable USDC micro-buffer of $0.001 when ethUsd is known
        val usdcBuffered = if (usdCost > 0.0) (usdCost * bufferMultiplier).coerceAtLeast(0.001) else 0.0

        val congestion = when {
            gwei > 0.10 -> "CONGESTED"
            gwei > 0.03 -> "MODERATE"
            else -> "OPTIMAL"
        }
        return GasFeeComparison(
            gasPriceGwei = gwei,
            estimatedGasUnits = estimatedGasUnits,
            ethPriceUsd = validEthUsd,
            ethCost = ethCost,
            usdCost = usdCost,
            usdcCostWithBuffer = usdcBuffered,
            paymasterBufferPercent = paymasterBufferPercent,
            congestionLevel = congestion,
            rpcEndpoint = rpcEndpoint,
            checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
        )
    }

    /**
     * Standard ERC-20 approve(address spender, uint256 amount) selector: 0x095ea7b3
     */
    fun encodeErc20ApproveCalldata(spenderAddress: String, rawAmount: BigInteger): String {
        val cleanSpender = spenderAddress.trim().removePrefix("0x").lowercase(Locale.US).padStart(64, '0')
        val cleanAmount = rawAmount.max(BigInteger.ZERO).toString(16).padStart(64, '0')
        return "0x095ea7b3$cleanSpender$cleanAmount"
    }

    /**
     * Builds an EIP-681 URI invoking ERC-20 approve() so any compliant mobile wallet can open it.
     */
    fun buildErc20ApproveEip681Uri(
        tokenContractAddress: String,
        spenderAddress: String,
        rawAmount: BigInteger,
        chainId: Long = LeonardGarciaRegistry.BASE_CHAIN_ID,
    ): String {
        val amount = rawAmount.max(BigInteger.ZERO).toString()
        return "ethereum:$tokenContractAddress@$chainId/approve?address=$spenderAddress&uint256=$amount"
    }

    /**
     * Builds a transparent, human-readable EIP-2612 / relayer gas-payment authorization payload
     * signed off-chain with zero ETH required for the approval step.
     */
    fun buildGasPermitAuthorizationMessage(
        ownerWallet: String,
        mode: GasPaymentMode,
        tokenContract: String,
        tokenSymbol: String,
        maxAmountDisplay: String,
        spenderOrRelayer: String,
        deadlineEpochSec: Long = (System.currentTimeMillis() / 1000L) + 3600L,
        chainId: Long = LeonardGarciaRegistry.BASE_CHAIN_ID,
    ): String = buildString {
        appendLine("ANIKA INC — GASLESS / ALTERNATIVE GAS AUTHORIZATION")
        appendLine("Chain: Base Mainnet (Chain ID $chainId)")
        appendLine("Mode: ${mode.title}")
        appendLine("Owner Wallet: $ownerWallet")
        appendLine("Gas Token: $tokenSymbol ($tokenContract)")
        appendLine("Max Gas Allowance: $maxAmountDisplay")
        appendLine("Spender / Relayer: $spenderOrRelayer")
        appendLine("Deadline (Epoch Sec): $deadlineEpochSec")
        appendLine("Digest Hint: ${Hash.sha3String("$ownerWallet|$tokenContract|$maxAmountDisplay|$deadlineEpochSec")}")
        append("Note: Off-chain signature only; external paymaster/relayer required for on-chain execution.")
    }

    /**
     * Probes a user-supplied EIP-7677 / bundler paymaster RPC URL with real HTTP JSON-RPC calls.
     * Never invents sponsorship approval or hardcodes API keys.
     */
    suspend fun probePaymasterEndpoint(
        endpointUrl: String,
        chainId: Long = LeonardGarciaRegistry.BASE_CHAIN_ID,
    ): PaymasterProbeResult = withContext(Dispatchers.IO) {
        val clean = endpointUrl.trim()
        val now = Web3IpCollateralProtocol.nowIsoUtc()
        if (!clean.startsWith("https://") && !clean.startsWith("http://")) {
            return@withContext PaymasterProbeResult(
                endpointUrl = clean,
                reachable = false,
                chainIdHex = null,
                paymasterSupported = false,
                detail = "Enter a valid https:// paymaster RPC URL (e.g., Coinbase CDP Paymaster or Pimlico endpoint).",
                checkedAtUtc = now,
            )
        }

        val chainResult = runCatching {
            postJsonRpc(clean, "eth_chainId", JSONArray())
        }
        if (chainResult.isFailure) {
            return@withContext PaymasterProbeResult(
                endpointUrl = clean,
                reachable = false,
                chainIdHex = null,
                paymasterSupported = false,
                detail = "Unreachable: ${chainResult.exceptionOrNull()?.message ?: "Connection failed"}",
                checkedAtUtc = now,
            )
        }
        val chainObj = chainResult.getOrThrow()
        val chainHex = chainObj.optString("result").takeIf { it.startsWith("0x") }

        val supportedMethodsObj = runCatching {
            postJsonRpc(
                clean,
                "pm_getPaymasterStubData",
                JSONArray()
                    .put(JSONObject().put("sender", "0x0000000000000000000000000000000000000000"))
                    .put(ENTRY_POINT_V07_ADDRESS)
                    .put("0x" + chainId.toString(16))
                    .put(JSONObject()),
            )
        }.getOrNull()

        val errorMsg = supportedMethodsObj?.optJSONObject("error")?.optString("message").orEmpty()
        val hasResult = supportedMethodsObj?.has("result") == true && !supportedMethodsObj.isNull("result")
        // Method-not-found (-32601) means plain RPC, not an EIP-7677 paymaster.
        val errCode = supportedMethodsObj?.optJSONObject("error")?.optInt("code", 0) ?: 0
        val paymasterDetected = hasResult || (supportedMethodsObj != null && errCode != -32601 && errCode != 0)

        val detail = when {
            hasResult -> "EIP-7677 paymaster responded with stub data."
            paymasterDetected -> "Paymaster endpoint active (rejected dummy UserOp as expected: ${errorMsg.ifBlank { "code $errCode" }})."
            chainHex != null -> "Reachable JSON-RPC (chainId=$chainHex), but pm_getPaymasterStubData returned -32601 (not an EIP-7677 paymaster)."
            else -> "Endpoint responded, but no chainId or EIP-7677 paymaster method was detected."
        }

        PaymasterProbeResult(
            endpointUrl = clean,
            reachable = true,
            chainIdHex = chainHex,
            paymasterSupported = paymasterDetected,
            detail = detail,
            checkedAtUtc = now,
        )
    }

    private fun postJsonRpc(url: String, method: String, params: JSONArray): JSONObject {
        val body = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", method)
            put("params", params)
        }.toString()

        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8_000
            readTimeout = 8_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299 && text.isBlank()) {
                throw IllegalStateException("HTTP $code")
            }
            JSONObject(text.ifBlank { "{}" })
        } finally {
            conn.disconnect()
        }
    }
}
