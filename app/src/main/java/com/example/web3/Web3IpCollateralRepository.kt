package com.example.web3

import android.content.Context
import com.example.wallet.BaseRpcClient
import com.example.wallet.EvmSignatureVerifier
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.LeonardGarciaRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.web3j.crypto.Hash
import org.web3j.crypto.Keys
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

interface IpCollateralWalletStore {
    fun loadRecords(): List<IpCollateralWalletRecord>
    fun saveRecords(records: List<IpCollateralWalletRecord>)
    fun loadWatchAddress(): String
    fun saveWatchAddress(address: String)
    fun loadPaymasterUrl(): String = ""
    fun savePaymasterUrl(url: String) {}
    fun loadCustomGasToken(): Pair<String, String> = "" to "TOKEN"
    fun saveCustomGasToken(address: String, symbol: String) {}
    fun loadAutomationConfig(): AutomationConfig = AutomationConfig()
    fun saveAutomationConfig(config: AutomationConfig) {}
}

class InMemoryIpCollateralWalletStore(
    initialRecords: List<IpCollateralWalletRecord> = emptyList(),
    initialWatchAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
) : IpCollateralWalletStore {
    private var records = initialRecords
    private var watchAddress = initialWatchAddress
    private var paymasterUrl = ""
    private var customToken = "" to "TOKEN"
    private var automationConfig = AutomationConfig()

    override fun loadRecords(): List<IpCollateralWalletRecord> = records
    override fun saveRecords(records: List<IpCollateralWalletRecord>) {
        this.records = records
    }

    override fun loadWatchAddress(): String = watchAddress
    override fun saveWatchAddress(address: String) {
        watchAddress = address
    }

    override fun loadPaymasterUrl(): String = paymasterUrl
    override fun savePaymasterUrl(url: String) {
        paymasterUrl = url
    }

    override fun loadCustomGasToken(): Pair<String, String> = customToken
    override fun saveCustomGasToken(address: String, symbol: String) {
        customToken = address to symbol
    }

    override fun loadAutomationConfig(): AutomationConfig = automationConfig
    override fun saveAutomationConfig(config: AutomationConfig) {
        automationConfig = config
    }
}

class PrefsIpCollateralWalletStore(context: Context) : IpCollateralWalletStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "anika_web3_ip_collateral",
        Context.MODE_PRIVATE,
    )

    override fun loadWatchAddress(): String =
        prefs.getString("watch_address", LeonardGarciaRegistry.VALIDATOR_ADDRESS)
            ?.takeIf { it.isNotBlank() }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS

    override fun saveWatchAddress(address: String) {
        prefs.edit().putString("watch_address", address.trim()).apply()
    }

    override fun loadPaymasterUrl(): String =
        prefs.getString("paymaster_url", "").orEmpty()

    override fun savePaymasterUrl(url: String) {
        prefs.edit().putString("paymaster_url", url.trim()).apply()
    }

    override fun loadCustomGasToken(): Pair<String, String> =
        prefs.getString("custom_gas_token_addr", "").orEmpty() to
            (prefs.getString("custom_gas_token_sym", "TOKEN")?.ifBlank { "TOKEN" } ?: "TOKEN")

    override fun saveCustomGasToken(address: String, symbol: String) {
        prefs.edit()
            .putString("custom_gas_token_addr", address.trim())
            .putString("custom_gas_token_sym", symbol.trim().ifBlank { "TOKEN" })
            .apply()
    }

    override fun loadAutomationConfig(): AutomationConfig = AutomationConfig(
        autoReceiptPollingEnabled = prefs.getBoolean("auto_receipt_poll", false),
        autoSelectGasRail = prefs.getBoolean("auto_select_gas_rail", true),
        customRpcUrl = prefs.getString("custom_rpc_url", "").orEmpty(),
        webhookUrl = prefs.getString("webhook_url", "").orEmpty(),
    )

    override fun saveAutomationConfig(config: AutomationConfig) {
        prefs.edit()
            .putBoolean("auto_receipt_poll", config.autoReceiptPollingEnabled)
            .putBoolean("auto_select_gas_rail", config.autoSelectGasRail)
            .putString("custom_rpc_url", config.customRpcUrl.trim())
            .putString("webhook_url", config.webhookUrl.trim())
            .apply()
    }

    override fun loadRecords(): List<IpCollateralWalletRecord> {
        val raw = prefs.getString("records_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val category = IpCollateralCategory.entries
                        .firstOrNull { it.name == o.optString("category") }
                        ?: IpCollateralCategory.PATENT
                    val standard = IpTokenStandard.entries
                        .firstOrNull { it.name == o.optString("tokenStandard") }
                        ?: IpTokenStandard.ERC721
                    val status = IpCollateralWalletStatus.entries
                        .firstOrNull { it.name == o.optString("status") }
                        ?: IpCollateralWalletStatus.STAGED_LOCAL
                    add(
                        IpCollateralWalletRecord(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            category = category,
                            walletAddress = o.optString("walletAddress"),
                            chainId = o.optLong("chainId", LeonardGarciaRegistry.BASE_CHAIN_ID),
                            chainName = o.optString("chainName", "Base Mainnet"),
                            contractAddress = o.optString("contractAddress"),
                            tokenStandard = standard,
                            tokenId = o.optString("tokenId", "1"),
                            symbol = o.optString("symbol", "ANIKA-IP"),
                            decimals = o.optInt("decimals", 18),
                            valuationUsd = o.optDouble("valuationUsd", 0.0),
                            advanceRatePercent = o.optInt("advanceRatePercent", 50),
                            borrowingBaseUsd = o.optDouble("borrowingBaseUsd", 0.0),
                            status = status,
                            contractHasBytecode = if (o.has("contractHasBytecode") && !o.isNull("contractHasBytecode")) {
                                o.optBoolean("contractHasBytecode")
                            } else {
                                null
                            },
                            onChainBalanceRaw = o.optString("onChainBalanceRaw").ifBlank { null },
                            ownerOfAddress = o.optString("ownerOfAddress").ifBlank { null },
                            isVerifiedHolder = o.optBoolean("isVerifiedHolder", false),
                            rpcEndpointUsed = o.optString("rpcEndpointUsed").ifBlank { null },
                            attestationMessage = o.optString("attestationMessage").ifBlank { null },
                            eip191SignatureHex = o.optString("eip191SignatureHex").ifBlank { null },
                            signatureVerified = o.optBoolean("signatureVerified", false),
                            walletTxHash = o.optString("walletTxHash").ifBlank { null },
                            txReceiptStatus = o.optString("txReceiptStatus").ifBlank { null },
                            txBlockNumber = if (o.has("txBlockNumber") && !o.isNull("txBlockNumber")) o.optLong("txBlockNumber") else null,
                            txGasUsed = if (o.has("txGasUsed") && !o.isNull("txGasUsed")) o.optLong("txGasUsed") else null,
                            txCheckedAtUtc = o.optString("txCheckedAtUtc").ifBlank { null },
                            gasPaymentMode = GasPaymentMode.entries.firstOrNull { it.name == o.optString("gasPaymentMode") }
                                ?: GasPaymentMode.ETH_NATIVE,
                            gasTokenSymbol = o.optString("gasTokenSymbol").ifBlank { "ETH" },
                            eip681Uri = o.optString("eip681Uri"),
                            notes = o.optString("notes"),
                            updatedAtUtc = o.optString("updatedAtUtc"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    override fun saveRecords(records: List<IpCollateralWalletRecord>) {
        val arr = JSONArray()
        records.take(100).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("category", r.category.name)
                    put("walletAddress", r.walletAddress)
                    put("chainId", r.chainId)
                    put("chainName", r.chainName)
                    put("contractAddress", r.contractAddress)
                    put("tokenStandard", r.tokenStandard.name)
                    put("tokenId", r.tokenId)
                    put("symbol", r.symbol)
                    put("decimals", r.decimals)
                    put("valuationUsd", r.valuationUsd)
                    put("advanceRatePercent", r.advanceRatePercent)
                    put("borrowingBaseUsd", r.borrowingBaseUsd)
                    put("status", r.status.name)
                    if (r.contractHasBytecode != null) {
                        put("contractHasBytecode", r.contractHasBytecode)
                    }
                    put("onChainBalanceRaw", r.onChainBalanceRaw.orEmpty())
                    put("ownerOfAddress", r.ownerOfAddress.orEmpty())
                    put("isVerifiedHolder", r.isVerifiedHolder)
                    put("rpcEndpointUsed", r.rpcEndpointUsed.orEmpty())
                    put("attestationMessage", r.attestationMessage.orEmpty())
                    put("eip191SignatureHex", r.eip191SignatureHex.orEmpty())
                    put("signatureVerified", r.signatureVerified)
                    put("walletTxHash", r.walletTxHash.orEmpty())
                    put("txReceiptStatus", r.txReceiptStatus.orEmpty())
                    if (r.txBlockNumber != null) put("txBlockNumber", r.txBlockNumber)
                    if (r.txGasUsed != null) put("txGasUsed", r.txGasUsed)
                    put("txCheckedAtUtc", r.txCheckedAtUtc.orEmpty())
                    put("gasPaymentMode", r.gasPaymentMode.name)
                    put("gasTokenSymbol", r.gasTokenSymbol)
                    put("eip681Uri", r.eip681Uri)
                    put("notes", r.notes)
                    put("updatedAtUtc", r.updatedAtUtc)
                },
            )
        }
        prefs.edit().putString("records_json", arr.toString()).apply()
    }
}

object Web3IpCollateralProtocol {

    fun nowIsoUtc(epochMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(epochMs))
    }

    fun normalizeAddress(address: String): String? {
        val trimmed = address.trim()
        if (!EvmSignatureVerifier.isValidEvmAddress(trimmed)) return null
        return runCatching { Keys.toChecksumAddress(trimmed) }.getOrDefault(trimmed)
    }

    /**
     * Builds the canonical EIP-191 attestation payload linking an IP collateral record
     * to a Base Mainnet (8453) blockchain wallet address.
     */
    fun buildCollateralAttestationMessage(record: IpCollateralWalletRecord): String = buildString {
        appendLine("ANIKA INC — WEB3 IP COLLATERAL WALLET ATTESTATION")
        appendLine("Network: Base Mainnet (Chain ID ${record.chainId})")
        appendLine("Record ID: ${record.id}")
        appendLine("IP Asset: ${record.title}")
        appendLine("Category: ${record.category.label}")
        appendLine("Wallet Owner: ${record.walletAddress}")
        appendLine("Contract: ${record.contractAddress}")
        appendLine("Standard: ${record.tokenStandard.code} | Token ID: ${record.tokenId}")
        appendLine("Declared Valuation (USD): ${String.format(Locale.US, "%.2f", record.valuationUsd)}")
        appendLine("50% Borrowing Base (USD): ${String.format(Locale.US, "%.2f", record.borrowingBaseUsd)}")
        append("Timestamp (UTC): ${record.updatedAtUtc}")
    }

    /**
     * Encodes the Keccak-256 digest of the canonical attestation message as zero-value
     * Ethereum transaction calldata so the user can anchor a proof hash from their own wallet.
     */
    fun buildAnchorCalldataHex(record: IpCollateralWalletRecord): String {
        val canonical = buildCollateralAttestationMessage(record)
        return Hash.sha3String(canonical)
    }

    /**
     * Builds an EIP-681 payment/interaction URI for external wallet deep-links.
     */
    fun buildEip681AnchorUri(record: IpCollateralWalletRecord): String {
        val dataHash = buildAnchorCalldataHex(record)
        return "ethereum:${record.walletAddress}@${record.chainId}?value=0&data=$dataHash"
    }

    suspend fun verifyRecordOnBase(
        record: IpCollateralWalletRecord,
        rpcClient: BaseRpcClient = HttpBaseRpcClient(),
        customRpcUrl: String? = null,
    ): Result<IpCollateralWalletRecord> {
        val res = rpcClient.verifyTokenCollateral(
            contractAddress = record.contractAddress,
            ownerAddress = record.walletAddress,
            tokenId = record.tokenId,
            standard = record.tokenStandard.code,
            customRpcUrl = customRpcUrl,
        )
        return res.map { check ->
            val nextStatus = when {
                record.walletTxHash != null -> IpCollateralWalletStatus.TX_SUBMITTED
                record.signatureVerified -> IpCollateralWalletStatus.SIGNED_ATTESTATION
                check.contractHasBytecode -> IpCollateralWalletStatus.RPC_VERIFIED
                else -> IpCollateralWalletStatus.RPC_NO_CODE
            }
            record.copy(
                status = nextStatus,
                contractHasBytecode = check.contractHasBytecode,
                onChainBalanceRaw = check.balanceRaw,
                ownerOfAddress = check.ownerOfTokenAddress,
                isVerifiedHolder = check.isVerifiedHolder,
                rpcEndpointUsed = check.rpcEndpoint,
                eip681Uri = buildEip681AnchorUri(record),
                updatedAtUtc = nowIsoUtc(),
            )
        }
    }
}
