package com.example.data.repository

import com.example.data.local.VerifiedAssetDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class Web3jCollateralMonitorRepository(
    private val verifiedAssetDao: VerifiedAssetDao,
    private val rpcUrl: String = "https://mainnet.base.org",
) {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun monitorAndVerifyCollateralLock(
        txHash: String,
        assetId: String,
        maxRetries: Int = 10,
        delayMs: Long = 3000L,
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val cleanHash = txHash.trim()
        if (!cleanHash.startsWith("0x") || cleanHash.length != 66) {
            return@withContext Result.failure(IllegalArgumentException("Invalid 66-character 0x transaction hash: $cleanHash"))
        }

        var attempts = 0
        while (attempts < maxRetries) {
            attempts++
            val receiptResult = runCatching { fetchTransactionReceipt(cleanHash) }
            if (receiptResult.isSuccess) {
                val receipt = receiptResult.getOrNull()
                if (receipt != null) {
                    val statusHex = receipt.optString("status", "0x0")
                    val isSuccess = statusHex.equals("0x1", ignoreCase = true) || statusHex.equals("1", ignoreCase = true)
                    if (isSuccess) {
                        verifiedAssetDao.updateAssetStatusAndHash(
                            id = assetId,
                            status = "Verified",
                            txHash = cleanHash,
                        )
                        return@withContext Result.success(true)
                    } else {
                        return@withContext Result.failure(IllegalStateException("Transaction reverted on Base L2 (status: $statusHex)"))
                    }
                }
            }
            if (attempts < maxRetries) {
                delay(delayMs)
            }
        }
        Result.failure(TimeoutException("Transaction receipt not indexed within retry window for $cleanHash"))
    }

    private fun fetchTransactionReceipt(txHash: String): JSONObject? {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "eth_getTransactionReceipt")
            put("params", JSONArray().put(txHash))
        }
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val request = Request.Builder()
            .url(rpcUrl)
            .post(payload.toString().toRequestBody(mediaType))
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            val json = JSONObject(body)
            if (json.isNull("result")) return null
            return json.optJSONObject("result")
        }
    }
}

class TimeoutException(message: String) : Exception(message)
