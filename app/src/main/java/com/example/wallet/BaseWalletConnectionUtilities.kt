package com.example.wallet

import android.content.Context
import android.net.Uri
import com.example.bridge.sha256Hex
import com.example.data.model.AnikaSeedData
import com.example.permissionsbridge.ChainVerificationSummary
import org.json.JSONArray
import org.json.JSONObject
import org.web3j.crypto.Keys
import java.math.BigInteger
import java.util.Locale
import java.util.UUID

private const val WALLET_CONN_PREFS = "anika_base_wallet_connections_v1"
private const val KEY_WALLET_EVENTS = "wallet_connection_events_chain_json"
const val WALLET_CONN_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

data class WalletReadinessReport(
    val isValidAddress: Boolean,
    val checksumAddress: String,
    val matchesAnikaTreasury: Boolean,
    val chainId: Long,
    val isOnBaseMainnet: Boolean,
    val coinbaseWalletInstalled: Boolean,
    val walletConnected: Boolean,
    val readyScorePct: Int,
    val blockingChecks: List<String>,
    val summary: String,
)

data class WalletCallbackDiagnostic(
    val isValidCallback: Boolean,
    val scheme: String,
    val host: String,
    val address: String,
    val chainId: Long?,
    val txHash: String,
    val errorDetail: String,
    val summary: String,
)

enum class WalletConnectionEventType(val label: String) {
    SESSION_CHECK("Session Diagnostic"),
    CHAIN_SWITCH_REQUEST("Switch Base 8453"),
    SIWE_CHALLENGE("EIP-4361 SIWE Challenge"),
    SIWE_VERIFIED("EIP-191 Signature Verified"),
    EIP681_URI_GENERATED("EIP-681 Deep Link Staged"),
    WATCH_ASSET_STAGED("EIP-747 Watch Asset Staged"),
}

data class WalletConnectionAuditRecord(
    val eventId: String,
    val eventType: WalletConnectionEventType,
    val walletAddress: String,
    val chainId: Long,
    val providerName: String,
    val detail: String,
    val payloadSha256: String,
    val createdAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

/**
 * Non-custodial Base Mainnet (Chain ID 8453) wallet connection, EIP-4361 SIWE authentication,
 * EIP-681 payment/contract URI builder, EIP-3085/3326 chain switcher, and EIP-747 asset tracker.
 */
object BaseWalletConnectionUtilities {

    const val BASE_MAINNET_RPC_URL = "https://mainnet.base.org"
    const val BASE_MAINNET_EXPLORER_URL = "https://basescan.org"
    const val BASE_NATIVE_USDC_ADDRESS = "0x833589fCD6eDb6E08f4c7C32D4f71b54bdA02913"
    const val COINBASE_WALLET_DAPP_PREFIX = "https://go.cb-w.com/dapp?cb_url="

    private val ADDRESS_REGEX = Regex("^0x[0-9a-fA-F]{40}$")

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    fun isStrictEvmAddress(raw: String): Boolean = ADDRESS_REGEX.matches(raw.trim())

    fun toChecksumOrNull(raw: String): String? {
        val clean = raw.trim()
        if (!isStrictEvmAddress(clean)) return null
        return runCatching { Keys.toChecksumAddress(clean) }.getOrNull()
    }

    /** Evaluates readiness of a connected wallet for Base Mainnet (8453) contract & royalty operations. */
    fun evaluateWalletSessionReadiness(
        walletAddress: String,
        connectedChainId: Long,
        coinbaseWalletInstalled: Boolean,
        walletConnected: Boolean,
        ethBalanceEth: Double = 0.0,
    ): WalletReadinessReport {
        val checksum = toChecksumOrNull(walletAddress)
        val validAddr = checksum != null &&
            !checksum.equals("0x0000000000000000000000000000000000000000", ignoreCase = true)
        val onBase = connectedChainId == BASE_MAINNET_CHAIN_ID
        val matchesTreasury = checksum?.equals(LeonardGarciaRegistry.VALIDATOR_ADDRESS, ignoreCase = true) == true
        val blockers = mutableListOf<String>()
        if (!validAddr) blockers += "Connect or supply a valid non-zero 0x EVM address."
        if (!onBase) blockers += "Switch wallet network to Base Mainnet (Chain ID 8453 / 0x2105)."
        if (!coinbaseWalletInstalled && !walletConnected) {
            blockers += "Install Coinbase Wallet (org.toshi) or paste EIP-191 signed proof from an external Base signer."
        }
        var score = 0
        if (validAddr) score += 35
        if (onBase) score += 30
        if (walletConnected || coinbaseWalletInstalled) score += 25
        if (ethBalanceEth > 0.0) score += 10

        val status = if (blockers.isEmpty()) {
            "READY FOR BASE 8453 SIGNING (${checksum})"
        } else {
            blockers.joinToString(" ")
        }
        return WalletReadinessReport(
            isValidAddress = validAddr,
            checksumAddress = checksum ?: walletAddress.trim(),
            matchesAnikaTreasury = matchesTreasury,
            chainId = connectedChainId,
            isOnBaseMainnet = onBase,
            coinbaseWalletInstalled = coinbaseWalletInstalled,
            walletConnected = walletConnected,
            readyScorePct = score.coerceIn(0, 100),
            blockingChecks = blockers,
            summary = status,
        )
    }

    /** Builds EIP-3326 (`wallet_switchEthereumChain`) + EIP-3085 (`wallet_addEthereumChain`) JSON bundle for Base 8453. */
    fun buildSwitchOrAddBaseChainRpcJson(): String {
        val addParams = JSONObject().apply {
            put("chainId", BASE_MAINNET_CHAIN_HEX)
            put("chainName", "Base")
            put(
                "nativeCurrency",
                JSONObject()
                    .put("name", "Ether")
                    .put("symbol", "ETH")
                    .put("decimals", 18),
            )
            put("rpcUrls", JSONArray().put(BASE_MAINNET_RPC_URL))
            put("blockExplorerUrls", JSONArray().put(BASE_MAINNET_EXPLORER_URL))
        }
        return JSONObject().apply {
            put(
                "switchChain",
                JSONObject()
                    .put("method", "wallet_switchEthereumChain")
                    .put("params", JSONArray().put(JSONObject().put("chainId", BASE_MAINNET_CHAIN_HEX))),
            )
            put(
                "addEthereumChain",
                JSONObject()
                    .put("method", "wallet_addEthereumChain")
                    .put("params", JSONArray().put(addParams)),
            )
        }.toString(2)
    }

    /** Builds EIP-747 `wallet_watchAsset` JSON for `$ANIKA`, `$ANIKAIP`, USDC, or custom Base ERC-20 IP tokens. */
    fun buildWatchAssetRpcJson(
        contractAddress: String = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
        symbol: String = "ANIKA",
        decimals: Int = 18,
    ): String {
        val safeAddr = BaseIpRoyaltyContractEngine.normalizeAddress(contractAddress)
        val safeSymbol = symbol.trim().uppercase(Locale.US).ifBlank { "ANIKA" }.take(11)
        return JSONObject().apply {
            put("method", "wallet_watchAsset")
            put("chainId", BASE_MAINNET_CHAIN_ID)
            put(
                "params",
                JSONObject()
                    .put("type", "ERC20")
                    .put(
                        "options",
                        JSONObject()
                            .put("address", safeAddr)
                            .put("symbol", safeSymbol)
                            .put("decimals", decimals.coerceIn(0, 18)),
                    ),
            )
        }.toString(2)
    }

    /** Builds a compliant EIP-4361 Sign-In With Ethereum (SIWE) message pinned to Base Mainnet (Chain ID 8453). */
    fun buildEip4361SiweMessage(
        walletAddress: String,
        domain: String = "anika.inc",
        uri: String = "https://anika.inc/finos/base-8453",
        statement: String = "Authorize non-custodial Base Mainnet (8453) IP token, royalty, and treasury session.",
        nonce: String = UUID.randomUUID().toString().replace("-", "").take(16),
        issuedAtUtc: String = nowIso(),
        chainId: Long = BASE_MAINNET_CHAIN_ID,
    ): String {
        val checksumAddr = BaseIpRoyaltyContractEngine.normalizeAddress(walletAddress)
        val cleanDomain = domain.trim().ifBlank { "anika.inc" }
        val cleanUri = uri.trim().ifBlank { "https://anika.inc/finos" }
        val cleanNonce = nonce.trim().filter { it.isLetterOrDigit() }.ifBlank { "anika8453nonce" }
        return buildString {
            appendLine("$cleanDomain wants you to sign in with your Ethereum account:")
            appendLine(checksumAddr)
            appendLine()
            appendLine(statement.trim())
            appendLine()
            appendLine("URI: $cleanUri")
            appendLine("Version: 1")
            appendLine("Chain ID: $chainId")
            appendLine("Nonce: $cleanNonce")
            append("Issued At: $issuedAtUtc")
        }
    }

    fun verifySiwePersonalSignature(
        message: String,
        signatureHex: String,
        expectedAddress: String,
    ): SignatureVerificationResult = EvmSignatureVerifier.verifyPersonalSign(
        message = message,
        signatureHex = signatureHex,
        expectedAddress = expectedAddress,
        treasuryAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    )

    /**
     * Builds an EIP-681 payment or contract-call deep link pinned to Base Mainnet (`@8453`).
     * Supports:
     * - Native ETH transfer: `ethereum:0xRecipient@8453?value=<wei>`
     * - ERC-20 `transfer(address,uint256)`: `ethereum:0xToken@8453/transfer?address=0xRecipient&uint256=<units>`
     * - Custom Royalty/Contract call: `ethereum:0xContract@8453/<fn>?...`
     */
    fun buildEip681Uri(
        targetContractOrRecipient: String,
        chainId: Long = BASE_MAINNET_CHAIN_ID,
        erc20Recipient: String? = null,
        tokenAmountUnits: BigInteger? = null,
        nativeValueWei: BigInteger? = null,
        functionName: String? = null,
    ): String {
        val target = BaseIpRoyaltyContractEngine.normalizeAddress(targetContractOrRecipient)
        if (!erc20Recipient.isNullOrBlank() && tokenAmountUnits != null) {
            val recv = BaseIpRoyaltyContractEngine.normalizeAddress(erc20Recipient)
            val units = if (tokenAmountUnits < BigInteger.ZERO) BigInteger.ZERO else tokenAmountUnits
            return "ethereum:$target@$chainId/transfer?address=$recv&uint256=$units"
        }
        if (!functionName.isNullOrBlank()) {
            val cleanFn = functionName.trim().filter { it.isLetterOrDigit() || it == '_' }
            val valueSuffix = if (nativeValueWei != null && nativeValueWei > BigInteger.ZERO) {
                "?value=$nativeValueWei"
            } else {
                ""
            }
            return "ethereum:$target@$chainId/$cleanFn$valueSuffix"
        }
        val wei = if (nativeValueWei != null && nativeValueWei > BigInteger.ZERO) nativeValueWei else BigInteger.ZERO
        return if (wei > BigInteger.ZERO) {
            "ethereum:$target@$chainId?value=$wei"
        } else {
            "ethereum:$target@$chainId"
        }
    }

    fun buildCoinbaseDappDeepLink(targetUrl: String): String {
        val clean = targetUrl.trim().ifBlank { "$BASE_MAINNET_EXPLORER_URL/address/${LeonardGarciaRegistry.VALIDATOR_ADDRESS}" }
        return "$COINBASE_WALLET_DAPP_PREFIX${Uri.encode(clean)}"
    }

    fun parseWalletCallbackUri(uriString: String): WalletCallbackDiagnostic {
        val trimmed = uriString.trim()
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull()
        if (parsed == null || parsed.scheme.isNullOrBlank()) {
            return WalletCallbackDiagnostic(false, "", "", "", null, "", "Empty or malformed URI.", "Invalid callback URI.")
        }
        val scheme = parsed.scheme.orEmpty()
        val host = parsed.host.orEmpty()
        val addr = parsed.getQueryParameter("address").orEmpty().let {
            if (isStrictEvmAddress(it)) BaseIpRoyaltyContractEngine.normalizeAddress(it) else it
        }
        val chainId = parsed.getQueryParameter("chainId")?.let { raw ->
            if (raw.startsWith("0x", ignoreCase = true)) {
                raw.removePrefix("0x").removePrefix("0X").toLongOrNull(16)
            } else {
                raw.toLongOrNull()
            }
        }
        val txHash = parsed.getQueryParameter("txHash").orEmpty()
        val err = parsed.getQueryParameter("error").orEmpty()
        val valid = scheme == "anikainc" && host == "wallet-callback" && err.isBlank()
        val summary = when {
            err.isNotBlank() -> "Wallet callback returned error: $err"
            valid -> "Valid Anika Wallet callback (chain=${chainId ?: BASE_MAINNET_CHAIN_ID}, addr=${addr.ifBlank { "pending" }})."
            else -> "Unexpected callback scheme/host ($scheme://$host); expected anikainc://wallet-callback."
        }
        return WalletCallbackDiagnostic(valid, scheme, host, addr, chainId, txHash, err, summary)
    }

    private fun canonicalEventBody(
        eventId: String,
        eventType: String,
        walletAddress: String,
        chainId: Long,
        providerName: String,
        payloadSha256: String,
        createdAtUtc: String,
        prevHash: String,
    ): String = listOf(
        eventId,
        eventType,
        walletAddress,
        chainId.toString(),
        providerName,
        payloadSha256,
        createdAtUtc,
        prevHash,
    ).joinToString("|")

    fun recordWalletConnectionEvent(
        context: Context,
        eventType: WalletConnectionEventType,
        walletAddress: String,
        chainId: Long = BASE_MAINNET_CHAIN_ID,
        providerName: String = "Coinbase Wallet (org.toshi)",
        detail: String,
        payloadContent: String = detail,
    ): Pair<WalletConnectionAuditRecord, List<WalletConnectionAuditRecord>> {
        val existing = loadWalletConnectionEvents(context)
        val prevHash = existing.firstOrNull()?.recordSha256 ?: WALLET_CONN_GENESIS_HASH
        val id = "WLC-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val safeAddr = if (isStrictEvmAddress(walletAddress)) {
            BaseIpRoyaltyContractEngine.normalizeAddress(walletAddress)
        } else {
            walletAddress.trim().ifBlank { LeonardGarciaRegistry.VALIDATOR_ADDRESS }
        }
        val ts = nowIso()
        val payloadHash = sha256Hex(payloadContent)
        val sha = sha256Hex(
            canonicalEventBody(
                eventId = id,
                eventType = eventType.name,
                walletAddress = safeAddr,
                chainId = chainId,
                providerName = providerName.trim(),
                payloadSha256 = payloadHash,
                createdAtUtc = ts,
                prevHash = prevHash,
            ),
        )
        val record = WalletConnectionAuditRecord(
            eventId = id,
            eventType = eventType,
            walletAddress = safeAddr,
            chainId = chainId,
            providerName = providerName.trim(),
            detail = detail.trim(),
            payloadSha256 = payloadHash,
            createdAtUtc = ts,
            prevHash = prevHash,
            recordSha256 = sha,
        )
        val updated = listOf(record) + existing
        val arr = JSONArray().apply {
            updated.forEach { e ->
                put(
                    JSONObject()
                        .put("eventId", e.eventId)
                        .put("eventType", e.eventType.name)
                        .put("walletAddress", e.walletAddress)
                        .put("chainId", e.chainId)
                        .put("providerName", e.providerName)
                        .put("detail", e.detail)
                        .put("payloadSha256", e.payloadSha256)
                        .put("createdAtUtc", e.createdAtUtc)
                        .put("prevHash", e.prevHash)
                        .put("recordSha256", e.recordSha256),
                )
            }
        }
        context.applicationContext.getSharedPreferences(WALLET_CONN_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_WALLET_EVENTS, arr.toString()).apply()
        return record to updated
    }

    fun loadWalletConnectionEvents(context: Context): List<WalletConnectionAuditRecord> {
        val raw = context.applicationContext.getSharedPreferences(WALLET_CONN_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_WALLET_EVENTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val type = runCatching { WalletConnectionEventType.valueOf(o.optString("eventType")) }
                    .getOrDefault(WalletConnectionEventType.SESSION_CHECK)
                WalletConnectionAuditRecord(
                    eventId = o.optString("eventId"),
                    eventType = type,
                    walletAddress = o.optString("walletAddress"),
                    chainId = o.optLong("chainId", BASE_MAINNET_CHAIN_ID),
                    providerName = o.optString("providerName"),
                    detail = o.optString("detail"),
                    payloadSha256 = o.optString("payloadSha256"),
                    createdAtUtc = o.optString("createdAtUtc"),
                    prevHash = o.optString("prevHash", WALLET_CONN_GENESIS_HASH),
                    recordSha256 = o.optString("recordSha256"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun verifyWalletConnectionChain(context: Context): ChainVerificationSummary {
        val records = loadWalletConnectionEvents(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(
                totalRecords = 0,
                isIntact = true,
                brokenAtIndex = null,
                headHash = WALLET_CONN_GENESIS_HASH,
                message = "No Base 8453 wallet connection events logged yet (genesis state intact).",
            )
        }
        val chrono = records.reversed()
        var expectedPrev = WALLET_CONN_GENESIS_HASH
        for (idx in chrono.indices) {
            val r = chrono[idx]
            val recomputed = sha256Hex(
                canonicalEventBody(
                    eventId = r.eventId,
                    eventType = r.eventType.name,
                    walletAddress = r.walletAddress,
                    chainId = r.chainId,
                    providerName = r.providerName,
                    payloadSha256 = r.payloadSha256,
                    createdAtUtc = r.createdAtUtc,
                    prevHash = r.prevHash,
                ),
            )
            if (r.prevHash != expectedPrev || r.recordSha256 != recomputed) {
                return ChainVerificationSummary(
                    totalRecords = records.size,
                    isIntact = false,
                    brokenAtIndex = idx,
                    headHash = records.first().recordSha256,
                    message = "Wallet connection chain broken at index $idx (${r.eventId}).",
                )
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.first().recordSha256,
            message = "${records.size} Base 8453 wallet connection event(s) verified intact.",
        )
    }
}
