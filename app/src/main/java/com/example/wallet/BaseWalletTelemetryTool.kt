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
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.concurrent.TimeUnit

data class BaseContractVerificationReport(
    val contractName: String,
    val tag: String,
    val address: String,
    val hasLiveBytecode: Boolean,
    val bytecodeSizeBytes: Int,
)

data class BaseWalletAuditSnapshot(
    val walletAddress: String,
    val ensName: String,
    val ethBalance: BigDecimal,
    val transactionNonce: Long,
    val blockNumber: Long,
    val contractReports: List<BaseContractVerificationReport>,
    val auditedAtUtc: String,
)

interface BaseWalletTelemetryClient {
    suspend fun runFullWalletAndContractAudit(
        walletAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    ): Result<BaseWalletAuditSnapshot>
}

class BaseWalletTelemetryTool(
    private val rpcUrl: String = "https://mainnet.base.org",
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
) : BaseWalletTelemetryClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun runFullWalletAndContractAudit(
        walletAddress: String,
    ): Result<BaseWalletAuditSnapshot> = withContext(Dispatchers.IO) {
        try {
            val cleanAddr = walletAddress.trim()
            require(cleanAddr.startsWith("0x") && cleanAddr.length == 42) {
                "Invalid EVM address: $cleanAddr"
            }

            val blockHex = callRpc("eth_blockNumber", JSONArray())
            val balanceHex = callRpc("eth_getBalance", JSONArray().put(cleanAddr).put("latest"))
            val nonceHex = callRpc("eth_getTransactionCount", JSONArray().put(cleanAddr).put("latest"))

            val wei = hexToBigInteger(balanceHex)
            val eth = BigDecimal(wei).divide(BigDecimal.TEN.pow(18), 8, RoundingMode.HALF_UP)

            val contractReports = AnikaSeedData.anikaBaseContracts.map { spec ->
                val codeHex = runCatching {
                    callRpc("eth_getCode", JSONArray().put(spec.address).put("latest"))
                }.getOrDefault("0x")
                val stripped = codeHex.removePrefix("0x")
                val byteLen = stripped.length / 2
                BaseContractVerificationReport(
                    contractName = spec.name,
                    tag = spec.tag,
                    address = spec.address,
                    hasLiveBytecode = byteLen > 0,
                    bytecodeSizeBytes = byteLen,
                )
            }

            Result.success(
                BaseWalletAuditSnapshot(
                    walletAddress = cleanAddr,
                    ensName = AnikaSeedData.profile.ensName,
                    ethBalance = eth,
                    transactionNonce = hexToBigInteger(nonceHex).toLong(),
                    blockNumber = hexToBigInteger(blockHex).toLong(),
                    contractReports = contractReports,
                    auditedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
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
                throw IllegalStateException("Base RPC error on $method: ${json.getJSONObject("error")}")
            }
            return json.optString("result", "0x0")
        }
    }

    private fun hexToBigInteger(hex: String): BigInteger {
        val clean = hex.removePrefix("0x").ifBlank { "0" }
        return BigInteger(clean, 16)
    }
}
