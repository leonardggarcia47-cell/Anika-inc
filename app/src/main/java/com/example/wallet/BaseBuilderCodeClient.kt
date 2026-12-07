package com.example.wallet

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BuilderCodeRegistrationResult(
    val builderCode: String,
    val walletAddress: String,
    val endpointUrl: String,
)

data class BuilderCodeAttributionCheck(
    val isAttributed: Boolean,
    val builderCode: String?,
    val suffixHex: String?,
    val estimatedCalldataGasOverhead: Int,
    val details: String,
)

/**
 * Base Builder Codes & ERC-8021 Transaction Attribution client.
 * Registers agent EVM wallets with https://api.base.dev/v1/agents/builder-codes
 * and encodes/verifies ERC-8021 calldata suffixes.
 */
object BaseBuilderCodeClient {

    const val BASE_BUILDER_CODES_ENDPOINT = "https://api.base.dev/v1/agents/builder-codes"
    const val ERC8021_MARKER_HEX = "80218021802180218021802180218021" // 16 repeating bytes of 0x8021

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Registers or retrieves the deterministic Builder Code for an EVM wallet address on Base.dev.
     */
    suspend fun registerBuilderCode(
        walletAddress: String,
        endpointUrl: String = BASE_BUILDER_CODES_ENDPOINT,
        client: OkHttpClient = httpClient,
    ): Result<BuilderCodeRegistrationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanAddress = walletAddress.trim()
            require(cleanAddress.startsWith("0x") && cleanAddress.length == 42) {
                "Invalid EVM wallet address for Base Builder Code registration."
            }

            val payload = JSONObject().apply {
                put("walletAddress", cleanAddress)
            }.toString()

            val request = Request.Builder()
                .url(endpointUrl)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("Base Builder Code API returned HTTP ${response.code}: ${body.take(180)}")
                }
                val json = JSONObject(body)
                val code = json.optString("builderCode").trim()
                val addr = json.optString("walletAddress", cleanAddress).trim()
                require(code.isNotBlank()) { "Response missing builderCode." }
                BuilderCodeRegistrationResult(
                    builderCode = code,
                    walletAddress = addr,
                    endpointUrl = endpointUrl,
                )
            }
        }
    }

    /**
     * Encodes an ERC-8021 schema-0 attribution data suffix:
     * <ascii bytes of builderCode> + <1-byte code length> + <1-byte schemaId=0x00> + <16-byte 0x8021 marker>
     */
    fun encodeErc8021DataSuffix(builderCode: String): String {
        val codeBytes = builderCode.trim().toByteArray(Charsets.UTF_8)
        require(codeBytes.isNotEmpty() && codeBytes.size <= 255) {
            "Builder code must be 1..255 bytes."
        }
        val codeHex = codeBytes.joinToString("") { "%02x".format(it) }
        val lenHex = "%02x".format(codeBytes.size)
        val schemaIdHex = "00"
        return "$codeHex$lenHex$schemaIdHex$ERC8021_MARKER_HEX"
    }

    /**
     * Appends the ERC-8021 Builder Code data suffix onto existing EVM transaction calldata.
     */
    fun appendErc8021BuilderCodeSuffix(calldataHex: String, builderCode: String): String {
        val cleanData = calldataHex.trim().removePrefix("0x").lowercase()
        val suffix = encodeErc8021DataSuffix(builderCode)
        // Avoid double-appending if already attributed with the exact marker
        if (cleanData.endsWith(ERC8021_MARKER_HEX)) {
            return "0x$cleanData"
        }
        return "0x$cleanData$suffix"
    }

    /**
     * Verifies and decodes an ERC-8021 Builder Code suffix from transaction calldata.
     */
    fun verifyBuilderCodeAttribution(calldataHex: String): BuilderCodeAttributionCheck {
        val clean = calldataHex.trim().removePrefix("0x").lowercase()
        if (!clean.endsWith(ERC8021_MARKER_HEX)) {
            return BuilderCodeAttributionCheck(
                isAttributed = false,
                builderCode = null,
                suffixHex = null,
                estimatedCalldataGasOverhead = 0,
                details = "Missing trailing 16-byte 8021 repeating marker.",
            )
        }
        // Minimum length: 1 byte code + 1 byte len + 1 byte schema + 16 byte marker = 19 bytes = 38 hex chars
        if (clean.length < 38) {
            return BuilderCodeAttributionCheck(
                isAttributed = false,
                builderCode = null,
                suffixHex = null,
                estimatedCalldataGasOverhead = 0,
                details = "Calldata too short for valid ERC-8021 suffix.",
            )
        }
        val withoutMarker = clean.dropLast(ERC8021_MARKER_HEX.length)
        val schemaHex = withoutMarker.takeLast(2)
        val lenHex = withoutMarker.dropLast(2).takeLast(2)
        val codeLen = lenHex.toIntOrNull(16) ?: 0
        val beforeMeta = withoutMarker.dropLast(4)
        if (codeLen <= 0 || beforeMeta.length < codeLen * 2) {
            return BuilderCodeAttributionCheck(
                isAttributed = false,
                builderCode = null,
                suffixHex = null,
                estimatedCalldataGasOverhead = 0,
                details = "Invalid ERC-8021 length field ($codeLen).",
            )
        }
        val codeHex = beforeMeta.takeLast(codeLen * 2)
        val codeBytes = codeHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val decodedCode = String(codeBytes, Charsets.UTF_8)
        val fullSuffixHex = "$codeHex$lenHex$schemaHex$ERC8021_MARKER_HEX"
        val gasOverhead = fullSuffixHex.chunked(2).sumOf { byteHex ->
            if (byteHex == "00") 4 else 16
        }
        return BuilderCodeAttributionCheck(
            isAttributed = true,
            builderCode = decodedCode,
            suffixHex = "0x$fullSuffixHex",
            estimatedCalldataGasOverhead = gasOverhead,
            details = "Verified ERC-8021 schema 0x$schemaHex Builder Code '$decodedCode' ($gasOverhead gas overhead).",
        )
    }
}
