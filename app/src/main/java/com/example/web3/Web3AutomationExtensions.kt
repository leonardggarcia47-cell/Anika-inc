package com.example.web3

import android.net.Uri
import com.example.wallet.BaseRpcClient
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.RpcNodePingProbeResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

enum class PipelineStepState(val label: String) {
    PENDING("PENDING"),
    RUNNING("RUNNING"),
    DONE("DONE"),
    AWAITING_WALLET("NEEDS WALLET"),
    SKIPPED("SKIPPED"),
    FAILED("FAILED"),
}

data class AutomationStepResult(
    val id: String,
    val label: String,
    val state: PipelineStepState,
    val detail: String,
)

data class AutomationConfig(
    val autoReceiptPollingEnabled: Boolean = false,
    val autoSelectGasRail: Boolean = true,
    val customRpcUrl: String = "",
    val webhookUrl: String = "",
)

data class GasRailRecommendation(
    val mode: GasPaymentMode,
    val reason: String,
)

data class WebhookPushResult(
    val url: String,
    val success: Boolean,
    val httpStatus: Int,
    val detail: String,
    val pushedAtUtc: String,
)

data class MultiRpcSelectionResult(
    val bestEndpoint: String,
    val bestLatencyMs: Long,
    val bestBlockNumber: Long?,
    val healthyCount: Int,
    val totalProbed: Int,
    val probes: List<RpcNodePingProbeResult>,
)

object GasRailAutoSelector {

    fun parseDecimalFromFormatted(formatted: String?): BigDecimal {
        if (formatted.isNullOrBlank()) return BigDecimal.ZERO
        val numericToken = formatted.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
        return runCatching { BigDecimal(numericToken.replace(",", "")) }.getOrDefault(BigDecimal.ZERO)
    }

    /**
     * Picks the lowest-friction Base gas rail from live wallet balances and paymaster probes.
     */
    fun chooseBestMode(
        ethBalanceFormatted: String?,
        usdcBalanceFormatted: String?,
        anikaBalanceFormatted: String?,
        customTokenBalanceFormatted: String?,
        customTokenSymbol: String,
        gasComparison: GasFeeComparison?,
        paymasterProbe: PaymasterProbeResult?,
    ): GasRailRecommendation {
        if (paymasterProbe?.paymasterSupported == true) {
            return GasRailRecommendation(
                mode = GasPaymentMode.SPONSORED_PAYMASTER,
                reason = "EIP-7677 paymaster endpoint is live and verified — zero ETH required.",
            )
        }

        val usdcBal = parseDecimalFromFormatted(usdcBalanceFormatted)
        val requiredUsdc = BigDecimal.valueOf(gasComparison?.usdcCostWithBuffer ?: 0.01)
        if (usdcBal > BigDecimal.ZERO && usdcBal >= requiredUsdc) {
            return GasRailRecommendation(
                mode = GasPaymentMode.USDC_PAYMASTER,
                reason = "Wallet holds $usdcBal USDC, enough to cover estimated Base gas (~${String.format(Locale.US, "%.4f", requiredUsdc.toDouble())} USDC w/ buffer).",
            )
        }

        val anikaBal = parseDecimalFromFormatted(anikaBalanceFormatted)
        if (anikaBal > BigDecimal.ZERO) {
            return GasRailRecommendation(
                mode = GasPaymentMode.ANIKA_GAS_TANK,
                reason = "Wallet holds $anikaBal ANIKA — staged for ANIKA gas credit relayer authorization.",
            )
        }

        val customBal = parseDecimalFromFormatted(customTokenBalanceFormatted)
        if (customBal > BigDecimal.ZERO) {
            return GasRailRecommendation(
                mode = GasPaymentMode.CUSTOM_ERC20,
                reason = "Wallet holds $customBal $customTokenSymbol — ready for ERC-20 gas approval URI.",
            )
        }

        val ethBal = parseDecimalFromFormatted(ethBalanceFormatted)
        val requiredEth = BigDecimal.valueOf(gasComparison?.ethCost ?: 0.00001)
        if (ethBal > BigDecimal.ZERO && ethBal >= requiredEth) {
            return GasRailRecommendation(
                mode = GasPaymentMode.ETH_NATIVE,
                reason = "No sponsored paymaster or stablecoin gas balance found; wallet holds $ethBal ETH for direct Base L2 gas.",
            )
        }

        return GasRailRecommendation(
            mode = GasPaymentMode.EIP2612_PERMIT_RELAY,
            reason = "No ETH or gas token balance detected — defaulting to 0-ETH off-chain EIP-2612 permit signature.",
        )
    }
}

object MultiRpcFailoverEngine {

    suspend fun selectFastestHealthyRpc(
        rpcClient: BaseRpcClient,
        customRpcUrl: String? = null,
        fallbackEndpoints: List<String> = HttpBaseRpcClient.FALLBACK_RPC_ENDPOINTS,
    ): MultiRpcSelectionResult {
        val candidates = buildList {
            val cleanCustom = customRpcUrl?.trim().orEmpty()
            if (cleanCustom.startsWith("https://") || cleanCustom.startsWith("http://")) {
                add(cleanCustom)
            }
            addAll(fallbackEndpoints)
        }.distinct()

        val probes = candidates.map { url -> rpcClient.pingEndpoint(url) }
        val healthy = probes.filter { it.isSuccess }
        val best = healthy.minByOrNull { it.latencyMs }
        val fallbackUrl = candidates.firstOrNull() ?: HttpBaseRpcClient.BASE_MAINNET_RPC_URL

        return MultiRpcSelectionResult(
            bestEndpoint = best?.endpointUrl ?: fallbackUrl,
            bestLatencyMs = best?.latencyMs ?: 0L,
            bestBlockNumber = best?.blockNumber,
            healthyCount = healthy.size,
            totalProbed = probes.size,
            probes = probes,
        )
    }
}

object Eip7677UserOpBuilder {

    /**
     * Generates an unsigned ERC-4337 v0.7 UserOperation draft JSON preview for bundling/paymaster submission.
     * Clearly marked unsigned — requires external wallet signature & bundler eth_sendUserOperation.
     */
    fun buildUnsignedUserOpJson(
        record: IpCollateralWalletRecord,
        gasComparison: GasFeeComparison?,
        paymasterUrl: String,
    ): String {
        val calldata = Web3IpCollateralProtocol.buildAnchorCalldataHex(record)
        val maxFeeWei = ((gasComparison?.gasPriceGwei ?: 0.05) * 1_200_000_000.0).toLong().coerceAtLeast(1_000_000L)
        val priorityWei = 10_000_000L // 0.01 gwei tip on Base
        val obj = JSONObject().apply {
            put("schema", "erc4337.v0.7.unsigned_draft")
            put("entryPoint", GasPaymentEngine.ENTRY_POINT_V07_ADDRESS)
            put("chainId", record.chainId)
            put("gasPaymentMode", record.gasPaymentMode.name)
            put("paymasterEndpointConfigured", paymasterUrl.isNotBlank())
            put("unsigned", true)
            put(
                "userOperation",
                JSONObject().apply {
                    put("sender", record.walletAddress)
                    put("nonce", "0x0")
                    put("callData", calldata)
                    put("callGasLimit", "0x15f90") // 90,000
                    put("verificationGasLimit", "0x249f0") // 150,000
                    put("preVerificationGas", "0xc350") // 50,000
                    put("maxFeePerGas", "0x" + maxFeeWei.toString(16))
                    put("maxPriorityFeePerGas", "0x" + priorityWei.toString(16))
                    put("signature", "0x_REQUIRES_WALLET_SIGNATURE")
                },
            )
            put(
                "disclosure",
                "Unsigned draft only. Sign via smart wallet/Coinbase Wallet and submit via an external EIP-7677 bundler.",
            )
        }
        return obj.toString(2)
    }
}

object Web3WalletConnectorRouter {

    fun coinbaseDappUrl(targetUrl: String): String =
        "https://go.cb-w.com/dapp?cb_url=${Uri.encode(targetUrl.trim())}"

    fun metamaskDappUrl(targetUrl: String): String {
        val stripped = targetUrl.trim().removePrefix("https://").removePrefix("http://")
        return "https://metamask.app.link/dapp/$stripped"
    }

    fun trustWalletDappUrl(targetUrl: String): String =
        "https://link.trustwallet.com/open_url?coin_id=${LeonardGarciaRegistry.BASE_CHAIN_ID}&url=${Uri.encode(targetUrl.trim())}"
}

object AutomationWebhookClient {

    suspend fun pushJsonBundle(
        webhookUrl: String,
        payloadJson: String,
    ): WebhookPushResult = withContext(Dispatchers.IO) {
        val clean = webhookUrl.trim()
        val now = Web3IpCollateralProtocol.nowIsoUtc()
        if (!clean.startsWith("https://")) {
            return@withContext WebhookPushResult(
                url = clean,
                success = false,
                httpStatus = 0,
                detail = "Webhook URL must use https:// (supports Zapier, Make, n8n, Apps Script, or Cloud Run).",
                pushedAtUtc = now,
            )
        }
        runCatching {
            val conn = (URL(clean).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 10_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json, text/plain, */*")
            }
            try {
                conn.outputStream.use { it.write(payloadJson.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val ok = code in 200..299
                WebhookPushResult(
                    url = clean,
                    success = ok,
                    httpStatus = code,
                    detail = if (ok) "Webhook accepted export bundle (HTTP $code)." else "Webhook returned HTTP $code.",
                    pushedAtUtc = now,
                )
            } finally {
                conn.disconnect()
            }
        }.getOrElse { err ->
            WebhookPushResult(
                url = clean,
                success = false,
                httpStatus = 0,
                detail = "Webhook push failed: ${err.message ?: "Network error"}",
                pushedAtUtc = now,
            )
        }
    }
}
