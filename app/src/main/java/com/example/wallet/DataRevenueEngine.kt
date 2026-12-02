package com.example.wallet

import android.content.Context
import android.net.TrafficStats
import android.os.Process
import com.example.data.model.AnikaPartnershipTemplates
import com.example.data.model.AnikaSeedData
import com.example.data.model.DataRevenueDisclosure
import com.example.data.model.PartnershipAgreement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

data class DeviceTrafficSnapshot(
    val deviceTotalTxBytes: Long = 0L,
    val deviceTotalRxBytes: Long = 0L,
    val appTxBytes: Long = 0L,
    val appRxBytes: Long = 0L,
    val telemetryAvailable: Boolean = false,
    val capturedAtUtc: String = "",
) {
    val deviceTotalTxMb: Double get() = deviceTotalTxBytes / (1024.0 * 1024.0)
    val deviceTotalRxMb: Double get() = deviceTotalRxBytes / (1024.0 * 1024.0)
    val appTxKb: Double get() = appTxBytes / 1024.0
    val appRxKb: Double get() = appRxBytes / 1024.0
}

data class DataRevenueWalletUiState(
    val walletAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val activePartnerKey: String = "GOOGLE",
    val activePartnerName: String = "Google LLC (Android & Firebase Infrastructure)",
    val activeAgreementId: String = "draft-google-cloud-firebase",
    val activeAgreementStatus: String = "DRAFT_PROPOSAL",
    val activeRoyaltyPercent: Double = 12.5,
    val settlementRail: String = "Base L2 (8453) • USDC • leonardg.base.eth",
    val totalDisclosedDataMb: Double = 0.0,
    val totalGrossPaidUsd: Double = 0.0,
    val totalUserShareUsd: Double = 0.0,
    val transactionCount: Int = 0,
    val partnerFeedUrl: String = "",
    val isSyncingFeed: Boolean = false,
    val lastSyncUtc: String? = null,
    val lastError: String? = null,
    val trafficSnapshot: DeviceTrafficSnapshot = DeviceTrafficSnapshot(),
    val disclosures: List<DataRevenueDisclosure> = emptyList(),
)

interface DataRevenueFeedClient {
    suspend fun fetchDisclosuresFromFeed(
        feedUrl: String,
        activeAgreement: PartnershipAgreement,
        walletAddress: String,
    ): List<DataRevenueDisclosure>
}

class HttpDataRevenueFeedClient : DataRevenueFeedClient {
    private val client: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor { msg ->
            android.util.Log.d("DataRevenueFeed", msg)
        }.apply { level = HttpLoggingInterceptor.Level.BASIC }
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    override suspend fun fetchDisclosuresFromFeed(
        feedUrl: String,
        activeAgreement: PartnershipAgreement,
        walletAddress: String,
    ): List<DataRevenueDisclosure> = withContext(Dispatchers.IO) {
        val cleanUrl = feedUrl.trim()
        require(cleanUrl.startsWith("https://", ignoreCase = true)) {
            "Partner disclosure feed URL must start with https://"
        }
        val req = Request.Builder()
            .url(cleanUrl)
            .get()
            .addHeader("Accept", "application/json")
            .addHeader("X-Anika-Build", "Gemini Anika Inc 7.9")
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Partner feed HTTP ${resp.code}: ${body.take(180)}")
            }
            DataRevenueEngine.parseDisclosureJson(
                jsonText = body,
                activeAgreement = activeAgreement,
                walletAddress = walletAddress,
                disclosureSource = "Partner Webhook Feed",
            )
        }
    }
}

object DataRevenueEngine {

    private const val WIDGET_PREFS = "anika_data_revenue_widget_prefs"
    private const val KEY_WALLET_ADDRESS = "wallet_address"
    private const val KEY_USER_SHARE_USD = "user_share_usd"
    private const val KEY_GROSS_PAID_USD = "gross_paid_usd"
    private const val KEY_DISCLOSED_MB = "disclosed_mb"
    private const val KEY_ROYALTY_PCT = "royalty_pct"
    private const val KEY_TX_COUNT = "tx_count"
    private const val KEY_LATEST_RECIPIENT = "latest_recipient"
    private const val KEY_FEED_URL = "partner_feed_url"

    fun resolveGoogleOrPrimaryAgreement(
        agreements: List<PartnershipAgreement>,
    ): PartnershipAgreement {
        val googleMatch = agreements.firstOrNull {
            it.partnerKey.equals("GOOGLE", ignoreCase = true) ||
                it.partnerName.contains("Google", ignoreCase = true)
        }
        if (googleMatch != null) return googleMatch
        return agreements.firstOrNull()
            ?: AnikaPartnershipTemplates.defaultDrafts("local-device").first()
    }

    fun computeUserShareUsd(grossPaidUsd: Double, royaltyPercent: Double): Double {
        val safeGross = grossPaidUsd.coerceAtLeast(0.0)
        val safePct = royaltyPercent.coerceIn(0.0, 100.0)
        val raw = safeGross * (safePct / 100.0)
        return (raw * 100.0).roundToLong() / 100.0
    }

    fun captureDeviceTrafficSnapshot(): DeviceTrafficSnapshot {
        val uid = Process.myUid()
        val totalTx = runCatching { TrafficStats.getTotalTxBytes() }.getOrDefault(-1L)
        val totalRx = runCatching { TrafficStats.getTotalRxBytes() }.getOrDefault(-1L)
        val uidTx = runCatching { TrafficStats.getUidTxBytes(uid) }.getOrDefault(-1L)
        val uidRx = runCatching { TrafficStats.getUidRxBytes(uid) }.getOrDefault(-1L)

        val unsupported = TrafficStats.UNSUPPORTED.toLong()
        val available = totalTx != unsupported && totalRx != unsupported && totalTx >= 0L && totalRx >= 0L

        return DeviceTrafficSnapshot(
            deviceTotalTxBytes = if (totalTx > 0L) totalTx else 0L,
            deviceTotalRxBytes = if (totalRx > 0L) totalRx else 0L,
            appTxBytes = if (uidTx > 0L) uidTx else 0L,
            appRxBytes = if (uidRx > 0L) uidRx else 0L,
            telemetryAvailable = available,
            capturedAtUtc = utcNow(),
        )
    }

    fun createDisclosureRecord(
        recipientEntity: String,
        dataVolumeMb: Double,
        grossPaidUsd: Double,
        dataCategory: String,
        txReference: String,
        disclosureSource: String,
        activeAgreement: PartnershipAgreement,
        walletAddress: String,
        overrideSharePercent: Double? = null,
        timestampUtc: String? = null,
        id: String? = null,
    ): DataRevenueDisclosure {
        val cleanRecipient = recipientEntity.trim()
        require(cleanRecipient.isNotEmpty()) { "Recipient / buyer name is required." }
        require(dataVolumeMb.isFinite() && dataVolumeMb > 0.0) {
            "Data volume (MB) must be greater than 0."
        }
        require(grossPaidUsd.isFinite() && grossPaidUsd >= 0.0) {
            "Gross amount paid (USD) must be 0 or greater."
        }
        val sharePct = (overrideSharePercent ?: activeAgreement.royaltyPercent).coerceIn(0.0, 100.0)
        val shareUsd = computeUserShareUsd(grossPaidUsd, sharePct)
        val nowMs = System.currentTimeMillis()
        val cleanUtc = timestampUtc?.takeIf { it.isNotBlank() } ?: utcNow()
        val cleanRef = txReference.trim().ifBlank {
            "GGL-REV-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        }
        return DataRevenueDisclosure(
            id = id?.takeIf { it.isNotBlank() } ?: "disc-${UUID.randomUUID().toString().take(12)}",
            partnerKey = activeAgreement.partnerKey.ifBlank { "GOOGLE" },
            partnerName = activeAgreement.partnerName.ifBlank { "Google LLC (Android & Firebase Infrastructure)" },
            recipientEntity = cleanRecipient,
            dataCategory = dataCategory.trim().ifBlank { "Device Telemetry & Attribution" },
            dataVolumeMb = dataVolumeMb,
            grossPaidUsd = grossPaidUsd,
            userSharePercent = sharePct,
            userShareUsd = shareUsd,
            settlementWalletAddress = walletAddress,
            settlementRail = activeAgreement.settlementRail.ifBlank { "Base L2 (8453) • USDC" },
            agreementId = activeAgreement.id.ifBlank { "draft-google-cloud-firebase" },
            disclosureSource = disclosureSource.trim().ifBlank { "Partner Statement" },
            txReference = cleanRef,
            timestampUtc = cleanUtc,
            createdAtEpochMs = nowMs,
        )
    }

    fun parseDisclosureJson(
        jsonText: String,
        activeAgreement: PartnershipAgreement,
        walletAddress: String,
        disclosureSource: String = "Partner JSON Receipt",
    ): List<DataRevenueDisclosure> {
        val trimmed = jsonText.trim()
        require(trimmed.isNotEmpty()) { "Disclosure JSON payload cannot be empty." }

        val itemsArray: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                when {
                    root.has("transactions") -> root.getJSONArray("transactions")
                    root.has("disclosures") -> root.getJSONArray("disclosures")
                    root.has("events") -> root.getJSONArray("events")
                    else -> JSONArray().put(root)
                }
            }
            else -> throw IllegalArgumentException("Expected a JSON object or JSON array.")
        }

        val parsed = mutableListOf<DataRevenueDisclosure>()
        for (idx in 0 until itemsArray.length()) {
            val obj = itemsArray.getJSONObject(idx)
            val recipient = obj.optString("recipient").ifBlank {
                obj.optString("recipientEntity").ifBlank {
                    obj.optString("buyer").ifBlank { obj.optString("to") }
                }
            }
            val dataMb = when {
                obj.has("dataVolumeMb") -> obj.optDouble("dataVolumeMb", 0.0)
                obj.has("dataMb") -> obj.optDouble("dataMb", 0.0)
                obj.has("data_mb") -> obj.optDouble("data_mb", 0.0)
                obj.has("bytes") -> obj.optDouble("bytes", 0.0) / (1024.0 * 1024.0)
                else -> 0.0
            }
            val grossUsd = when {
                obj.has("grossPaidUsd") -> obj.optDouble("grossPaidUsd", 0.0)
                obj.has("gross_paid_usd") -> obj.optDouble("gross_paid_usd", 0.0)
                obj.has("amountPaidUsd") -> obj.optDouble("amountPaidUsd", 0.0)
                obj.has("paidUsd") -> obj.optDouble("paidUsd", 0.0)
                else -> 0.0
            }
            val pct = if (obj.has("userSharePercent")) {
                obj.optDouble("userSharePercent", activeAgreement.royaltyPercent)
            } else if (obj.has("royaltyPercent")) {
                obj.optDouble("royaltyPercent", activeAgreement.royaltyPercent)
            } else {
                activeAgreement.royaltyPercent
            }
            val category = obj.optString("dataCategory").ifBlank {
                obj.optString("category").ifBlank { "Device Telemetry & Attribution" }
            }
            val txRef = obj.optString("txReference").ifBlank {
                obj.optString("tx_ref").ifBlank { obj.optString("transactionId") }
            }
            val ts = obj.optString("timestampUtc").ifBlank { obj.optString("timestamp") }
            val recordId = obj.optString("id").ifBlank { null }

            parsed.add(
                createDisclosureRecord(
                    recipientEntity = recipient,
                    dataVolumeMb = dataMb,
                    grossPaidUsd = grossUsd,
                    dataCategory = category,
                    txReference = txRef,
                    disclosureSource = obj.optString("source").ifBlank { disclosureSource },
                    activeAgreement = activeAgreement,
                    walletAddress = walletAddress,
                    overrideSharePercent = pct,
                    timestampUtc = ts.ifBlank { null },
                    id = recordId,
                ),
            )
        }
        return parsed
    }

    fun buildWalletState(
        disclosures: List<DataRevenueDisclosure>,
        agreements: List<PartnershipAgreement>,
        walletAddress: String,
        trafficSnapshot: DeviceTrafficSnapshot,
        partnerFeedUrl: String,
        isSyncingFeed: Boolean,
        lastSyncUtc: String?,
        lastError: String?,
    ): DataRevenueWalletUiState {
        val activeAgreement = resolveGoogleOrPrimaryAgreement(agreements)
        return DataRevenueWalletUiState(
            walletAddress = walletAddress,
            activePartnerKey = activeAgreement.partnerKey,
            activePartnerName = activeAgreement.partnerName,
            activeAgreementId = activeAgreement.id,
            activeAgreementStatus = activeAgreement.status,
            activeRoyaltyPercent = activeAgreement.royaltyPercent.coerceIn(0.0, 100.0),
            settlementRail = activeAgreement.settlementRail,
            totalDisclosedDataMb = disclosures.sumOf { it.dataVolumeMb },
            totalGrossPaidUsd = disclosures.sumOf { it.grossPaidUsd },
            totalUserShareUsd = disclosures.sumOf { it.userShareUsd },
            transactionCount = disclosures.size,
            partnerFeedUrl = partnerFeedUrl,
            isSyncingFeed = isSyncingFeed,
            lastSyncUtc = lastSyncUtc,
            lastError = lastError,
            trafficSnapshot = trafficSnapshot,
            disclosures = disclosures,
        )
    }

    fun persistWidgetCache(context: Context, state: DataRevenueWalletUiState) {
        val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_WALLET_ADDRESS, state.walletAddress)
            .putFloat(KEY_USER_SHARE_USD, state.totalUserShareUsd.toFloat())
            .putFloat(KEY_GROSS_PAID_USD, state.totalGrossPaidUsd.toFloat())
            .putFloat(KEY_DISCLOSED_MB, state.totalDisclosedDataMb.toFloat())
            .putFloat(KEY_ROYALTY_PCT, state.activeRoyaltyPercent.toFloat())
            .putInt(KEY_TX_COUNT, state.transactionCount)
            .putString(KEY_LATEST_RECIPIENT, state.disclosures.firstOrNull()?.recipientEntity.orEmpty())
            .putString(KEY_FEED_URL, state.partnerFeedUrl)
            .apply()
    }

    fun readWidgetCache(context: Context): WidgetCacheSummary {
        val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
        return WidgetCacheSummary(
            walletAddress = prefs.getString(KEY_WALLET_ADDRESS, AnikaSeedData.VALIDATOR_TREASURY_ADDRESS)
                ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            userShareUsd = prefs.getFloat(KEY_USER_SHARE_USD, 0f).toDouble(),
            grossPaidUsd = prefs.getFloat(KEY_GROSS_PAID_USD, 0f).toDouble(),
            disclosedMb = prefs.getFloat(KEY_DISCLOSED_MB, 0f).toDouble(),
            royaltyPercent = prefs.getFloat(KEY_ROYALTY_PCT, 12.5f).toDouble(),
            transactionCount = prefs.getInt(KEY_TX_COUNT, 0),
            latestRecipient = prefs.getString(KEY_LATEST_RECIPIENT, "").orEmpty(),
            partnerFeedUrl = prefs.getString(KEY_FEED_URL, "").orEmpty(),
        )
    }

    fun savePartnerFeedUrl(context: Context, url: String) {
        context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FEED_URL, url.trim())
            .apply()
    }

    data class WidgetCacheSummary(
        val walletAddress: String,
        val userShareUsd: Double,
        val grossPaidUsd: Double,
        val disclosedMb: Double,
        val royaltyPercent: Double,
        val transactionCount: Int,
        val latestRecipient: String,
        val partnerFeedUrl: String,
    )

    private fun utcNow(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}
