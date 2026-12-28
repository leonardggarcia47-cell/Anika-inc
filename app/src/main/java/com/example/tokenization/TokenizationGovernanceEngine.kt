package com.example.tokenization

import com.example.lending.IpValuationEngine
import com.example.wallet.EvmSignatureVerifier
import com.example.wallet.LeonardContractSpec
import com.example.web3.Web3IpCollateralProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.web3j.crypto.Hash
import org.web3j.crypto.Keys
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

interface TokenStatusRpcClient {
    suspend fun inspectTokenStatus(
        chain: TokenizationChain,
        tokenAddress: String,
        walletAddress: String? = null,
        customRpcUrl: String? = null,
    ): Result<LiveTokenStatusReport>

    suspend fun auditContract(
        spec: LeonardContractSpec,
        chain: TokenizationChain = TokenizationChain.BASE_MAINNET,
    ): Result<ContractRegistryAuditItem>
}

class HttpTokenStatusRpcClient : TokenStatusRpcClient {

    override suspend fun inspectTokenStatus(
        chain: TokenizationChain,
        tokenAddress: String,
        walletAddress: String?,
        customRpcUrl: String?,
    ): Result<LiveTokenStatusReport> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanToken = TokenizationGovernanceEngine.requireValidNonZeroAddress(tokenAddress, "token address")
            val cleanWallet = walletAddress?.trim()?.takeIf { EvmSignatureVerifier.isValidEvmAddress(it) }
                ?.let { runCatching { Keys.toChecksumAddress(it) }.getOrDefault(it) }
            val rpcUrl = customRpcUrl?.trim()?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                ?: chain.defaultRpcUrl

            val codeHex = rpcCallString(rpcUrl, "eth_getCode", JSONArray().put(cleanToken).put("latest"))
            val cleanCode = codeHex.trim().removePrefix("0x")
            val deployed = cleanCode.isNotEmpty()
            val bytecodeBytes = cleanCode.length / 2

            if (!deployed) {
                return@runCatching LiveTokenStatusReport(
                    chainId = chain.chainId,
                    chainName = chain.displayName,
                    tokenAddress = cleanToken,
                    deployed = false,
                    bytecodeBytes = 0,
                    name = null,
                    symbol = null,
                    decimals = null,
                    totalSupplyRaw = null,
                    totalSupplyFormatted = null,
                    ownerAddress = null,
                    walletBalanceRaw = null,
                    walletBalanceFormatted = null,
                    explorerUrl = "${chain.explorerBaseUrl}/address/$cleanToken",
                    rpcEndpoint = rpcUrl,
                    checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                )
            }

            val supplyHex = runCatching { ethCall(rpcUrl, cleanToken, SELECTOR_TOTAL_SUPPLY) }.getOrNull()
            val decimalsHex = runCatching { ethCall(rpcUrl, cleanToken, SELECTOR_DECIMALS) }.getOrNull()
            val symbolHex = runCatching { ethCall(rpcUrl, cleanToken, SELECTOR_SYMBOL) }.getOrNull()
            val nameHex = runCatching { ethCall(rpcUrl, cleanToken, SELECTOR_NAME) }.getOrNull()
            val ownerHex = runCatching { ethCall(rpcUrl, cleanToken, SELECTOR_OWNER) }.getOrNull()

            val decimals = decimalsHex?.let { parseHexUint(it)?.toInt()?.coerceIn(0, 36) }
            val supplyRaw = supplyHex?.let { parseHexUint(it) }
            val symbol = symbolHex?.let { TokenizationGovernanceEngine.decodeAbiString(it) }?.ifBlank { null }
            val name = nameHex?.let { TokenizationGovernanceEngine.decodeAbiString(it) }?.ifBlank { null }
            val owner = ownerHex?.let { TokenizationGovernanceEngine.decodeAbiAddress(it) }

            val supplyFormatted = if (supplyRaw != null) {
                TokenizationGovernanceEngine.formatRawUnits(supplyRaw, decimals ?: 18, symbol.orEmpty())
            } else {
                null
            }

            val walletBalanceRaw = if (cleanWallet != null) {
                val data = SELECTOR_BALANCE_OF + cleanWallet.removePrefix("0x").lowercase(Locale.US).padStart(64, '0')
                runCatching { ethCall(rpcUrl, cleanToken, data) }.getOrNull()?.let { parseHexUint(it) }
            } else {
                null
            }
            val walletBalanceFormatted = if (walletBalanceRaw != null) {
                TokenizationGovernanceEngine.formatRawUnits(walletBalanceRaw, decimals ?: 18, symbol.orEmpty())
            } else {
                null
            }

            LiveTokenStatusReport(
                chainId = chain.chainId,
                chainName = chain.displayName,
                tokenAddress = cleanToken,
                deployed = true,
                bytecodeBytes = bytecodeBytes,
                name = name,
                symbol = symbol,
                decimals = decimals,
                totalSupplyRaw = supplyRaw?.toString(),
                totalSupplyFormatted = supplyFormatted,
                ownerAddress = owner,
                walletBalanceRaw = walletBalanceRaw?.toString(),
                walletBalanceFormatted = walletBalanceFormatted,
                explorerUrl = "${chain.explorerBaseUrl}/token/$cleanToken",
                rpcEndpoint = rpcUrl,
                checkedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
            )
        }
    }

    override suspend fun auditContract(
        spec: LeonardContractSpec,
        chain: TokenizationChain,
    ): Result<ContractRegistryAuditItem> = withContext(Dispatchers.IO) {
        runCatching {
            val rpcUrl = chain.defaultRpcUrl
            val codeHex = rpcCallString(rpcUrl, "eth_getCode", JSONArray().put(spec.address).put("latest"))
            val cleanCode = codeHex.trim().removePrefix("0x")
            val hasBytecode = cleanCode.isNotEmpty()
            val owner = if (hasBytecode) {
                runCatching { ethCall(rpcUrl, spec.address, SELECTOR_OWNER) }
                    .getOrNull()
                    ?.let { TokenizationGovernanceEngine.decodeAbiAddress(it) }
            } else {
                null
            }
            ContractRegistryAuditItem(
                spec = spec,
                hasBytecode = hasBytecode,
                bytecodeBytes = cleanCode.length / 2,
                ownerAddress = owner,
                lastCheckedUtc = Web3IpCollateralProtocol.nowIsoUtc(),
            )
        }
    }

    private fun ethCall(rpcUrl: String, to: String, data: String): String {
        val callObj = JSONObject().put("to", to).put("data", data)
        return rpcCallString(rpcUrl, "eth_call", JSONArray().put(callObj).put("latest"))
    }

    private fun rpcCallString(rpcUrl: String, method: String, params: JSONArray): String {
        val body = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", method)
            put("params", params)
        }.toString()
        val conn = (URL(rpcUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 9_000
            readTimeout = 9_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            conn.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            val json = JSONObject(text)
            if (json.has("error") && !json.isNull("error")) {
                throw IllegalStateException(json.getJSONObject("error").optString("message", "RPC error"))
            }
            json.optString("result", "0x")
        } finally {
            conn.disconnect()
        }
    }

    private fun parseHexUint(hex: String): BigInteger? {
        val clean = hex.trim().removePrefix("0x")
        if (clean.isEmpty()) return null
        return runCatching { BigInteger(clean, 16) }.getOrNull()
    }

    companion object {
        const val SELECTOR_TOTAL_SUPPLY = "0x18160ddd"
        const val SELECTOR_DECIMALS = "0x313ce567"
        const val SELECTOR_SYMBOL = "0x95d89b41"
        const val SELECTOR_NAME = "0x06fdde03"
        const val SELECTOR_OWNER = "0x8da5cb5b"
        const val SELECTOR_BALANCE_OF = "0x70a08231"
    }
}

object TokenizationGovernanceEngine {
    const val ZERO_ADDRESS = "0x0000000000000000000000000000000000000000"

    fun requireValidNonZeroAddress(raw: String, label: String): String {
        val trimmed = raw.trim()
        require(EvmSignatureVerifier.isValidEvmAddress(trimmed)) {
            "Enter a valid 42-character 0x $label."
        }
        require(!trimmed.equals(ZERO_ADDRESS, ignoreCase = true)) {
            "Zero burn address (0x0000...0000) is blocked for $label."
        }
        return runCatching { Keys.toChecksumAddress(trimmed) }.getOrDefault(trimmed)
    }

    fun functionSelectorHex(signature: String): String =
        Hash.sha3String(signature).take(10) // "0x" + 8 hex chars

    /**
     * Encodes Clanker V5 creator rights governance calldata for signing in Coinbase Wallet or any EIP-681 wallet.
     */
    fun buildCreatorRightsCalldata(
        action: ClankerRightsAction,
        tokenAddress: String,
        newAdminAddress: String = "",
    ): String {
        val cleanToken = requireValidNonZeroAddress(tokenAddress, "token address")
        val selector = functionSelectorHex(action.functionSignature)
        val tokenWord = cleanToken.removePrefix("0x").lowercase(Locale.US).padStart(64, '0')
        return if (action.requiresNewAdmin) {
            val cleanAdmin = requireValidNonZeroAddress(newAdminAddress, "new admin address")
            val adminWord = cleanAdmin.removePrefix("0x").lowercase(Locale.US).padStart(64, '0')
            "$selector$tokenWord$adminWord"
        } else {
            "$selector$tokenWord"
        }
    }

    fun buildCreatorRightsEip681Uri(
        chainId: Long,
        tokenAddress: String,
        calldataHex: String,
    ): String = "ethereum:$tokenAddress@$chainId?value=0&data=$calldataHex"

    fun computeProvenanceSha256(
        title: String,
        category: TokenizedAssetCategory,
        standard: TokenizedAssetStandard,
        contractAddress: String,
        tokenId: String,
        ownerWallet: String,
        valuationUsd: Double,
        royaltyBps: Int,
    ): String {
        val canonical = buildString {
            append(title.trim()).append('|')
            append(category.name).append('|')
            append(standard.code).append('|')
            append(contractAddress.lowercase(Locale.US)).append('|')
            append(tokenId.trim()).append('|')
            append(ownerWallet.lowercase(Locale.US)).append('|')
            append(String.format(Locale.US, "%.2f", valuationUsd)).append('|')
            append(royaltyBps)
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(StandardCharsets.UTF_8))
        return "0x" + digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Generates OpenSea / ERC-721 / ERC-1155 compatible JSON metadata with incoming creator royalty terms.
     */
    fun buildMetadataJson(
        title: String,
        category: TokenizedAssetCategory,
        standard: TokenizedAssetStandard,
        contractAddress: String,
        tokenId: String,
        symbol: String,
        ownerWallet: String,
        valuationUsd: Double,
        incomingRoyaltyBps: Int,
        provenanceSha256: String,
        notes: String,
    ): String {
        val borrowingBase = valuationUsd * IpValuationEngine.BORROWING_BASE_ADVANCE_RATE
        val attrs = JSONArray()
            .put(JSONObject().put("trait_type", "Organization").put("value", "Anika Incorporated"))
            .put(JSONObject().put("trait_type", "Category").put("value", category.label))
            .put(JSONObject().put("trait_type", "Standard").put("value", standard.code))
            .put(JSONObject().put("trait_type", "Symbol").put("value", symbol))
            .put(JSONObject().put("trait_type", "Declared Valuation USD").put("value", String.format(Locale.US, "%.2f", valuationUsd)))
            .put(JSONObject().put("trait_type", "50% Borrowing Base USD").put("value", String.format(Locale.US, "%.2f", borrowingBase)))
            .put(JSONObject().put("trait_type", "Incoming Creator Royalty (%)").put("value", String.format(Locale.US, "%.2f", incomingRoyaltyBps / 100.0)))
            .put(JSONObject().put("trait_type", "Creator Paid Out (%)").put("value", "0.00"))
            .put(JSONObject().put("trait_type", "Provenance SHA-256").put("value", provenanceSha256))
            .put(JSONObject().put("trait_type", "Chain ID").put("value", 8453))

        return JSONObject().apply {
            put("name", title.trim())
            put("description", notes.trim().ifBlank { "Anika Incorporated tokenized ${category.label} anchored on Base Mainnet (8453). Royalties flow incoming to creator (0% paid out by creator)." })
            put("external_url", "https://basescan.org/address/$contractAddress")
            put("token_id", tokenId.trim())
            put("owner", ownerWallet)
            put("seller_fee_basis_points", incomingRoyaltyBps)
            put("fee_recipient", ownerWallet)
            put("attributes", attrs)
        }.toString(2)
    }

    fun decodeAbiString(hex: String): String {
        val clean = hex.trim().removePrefix("0x")
        if (clean.length < 64) return ""
        return runCatching {
            if (clean.length >= 128) {
                val lenHex = clean.substring(64, 128)
                val len = BigInteger(lenHex, 16).toInt()
                if (len in 1..256 && clean.length >= 128 + len * 2) {
                    val strHex = clean.substring(128, 128 + len * 2)
                    val bytes = ByteArray(len) { i ->
                        strHex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                    }
                    return String(bytes, StandardCharsets.UTF_8).trim('\u0000', ' ')
                }
            }
            // Fallback for bytes32 string tokens
            val rawBytes = ByteArray(clean.length.coerceAtMost(64) / 2) { i ->
                clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
            String(rawBytes, StandardCharsets.UTF_8).trim('\u0000', ' ')
        }.getOrDefault("")
    }

    fun decodeAbiAddress(hex: String): String? {
        val clean = hex.trim().removePrefix("0x")
        if (clean.length < 40) return null
        val raw = "0x" + clean.takeLast(40)
        if (raw.equals(ZERO_ADDRESS, ignoreCase = true)) return null
        return runCatching { Keys.toChecksumAddress(raw) }.getOrDefault(raw)
    }

    fun formatRawUnits(raw: BigInteger, decimals: Int, symbol: String): String {
        if (raw == BigInteger.ZERO) return if (symbol.isBlank()) "0" else "0 $symbol"
        val divisor = BigDecimal.TEN.pow(decimals.coerceIn(0, 36))
        val scaled = BigDecimal(raw).divide(divisor, decimals.coerceAtMost(4), RoundingMode.DOWN)
            .stripTrailingZeros()
            .toPlainString()
        return if (symbol.isBlank()) scaled else "$scaled $symbol"
    }
}
