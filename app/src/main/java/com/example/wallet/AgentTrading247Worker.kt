package com.example.wallet

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.model.AnikaSeedData
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class Agent247PersistedConfig(
    val isArmed: Boolean = false,
    val autoDispatchToWallet: Boolean = true,
    val connectedWalletAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val payoutAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val volumeTier: AgentVolumeTier = AgentVolumeTier.EXPERT_PRO,
    val strategyMode: ExpertTraderStrategyMode = ExpertTraderStrategyMode.USD_CONVERSION_TURBO,
    val backgroundCyclesCount: Int = 0,
    val lastBackgroundSyncUtc: String? = null,
    val lastBackgroundHeadline: String? = null,
    val lastBackgroundDetails: String? = null,
)

object Agent247PrefsStore {
    private const val PREFS_NAME = "anika_agent_247_prefs"
    private const val KEY_IS_ARMED = "is_247_armed"
    private const val KEY_AUTO_DISPATCH = "auto_dispatch_wallet"
    private const val KEY_CONNECTED_WALLET = "connected_wallet_address"
    private const val KEY_PAYOUT_ADDRESS = "payout_address"
    private const val KEY_VOLUME_TIER = "volume_tier"
    private const val KEY_STRATEGY_MODE = "strategy_mode"
    private const val KEY_BG_CYCLES = "background_cycles_count"
    private const val KEY_LAST_BG_SYNC_UTC = "last_background_sync_utc"
    private const val KEY_LAST_BG_HEADLINE = "last_background_headline"
    private const val KEY_LAST_BG_DETAILS = "last_background_details"

    fun load(context: Context): Agent247PersistedConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val tierName = prefs.getString(KEY_VOLUME_TIER, AgentVolumeTier.EXPERT_PRO.name)
        val tier = AgentVolumeTier.entries.firstOrNull { it.name == tierName } ?: AgentVolumeTier.EXPERT_PRO
        val modeName = prefs.getString(KEY_STRATEGY_MODE, ExpertTraderStrategyMode.USD_CONVERSION_TURBO.name)
        val mode = ExpertTraderStrategyMode.entries.firstOrNull { it.name == modeName }
            ?: ExpertTraderStrategyMode.USD_CONVERSION_TURBO
        val connectedWallet = prefs.getString(KEY_CONNECTED_WALLET, AnikaSeedData.VALIDATOR_TREASURY_ADDRESS)
            ?.trim()?.ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
            ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
        val payout = prefs.getString(KEY_PAYOUT_ADDRESS, AnikaSeedData.VALIDATOR_TREASURY_ADDRESS)
            ?.trim()?.ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
            ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS

        return Agent247PersistedConfig(
            isArmed = prefs.getBoolean(KEY_IS_ARMED, false),
            autoDispatchToWallet = prefs.getBoolean(KEY_AUTO_DISPATCH, true),
            connectedWalletAddress = connectedWallet,
            payoutAddress = payout,
            volumeTier = tier,
            strategyMode = mode,
            backgroundCyclesCount = prefs.getInt(KEY_BG_CYCLES, 0),
            lastBackgroundSyncUtc = prefs.getString(KEY_LAST_BG_SYNC_UTC, null),
            lastBackgroundHeadline = prefs.getString(KEY_LAST_BG_HEADLINE, null),
            lastBackgroundDetails = prefs.getString(KEY_LAST_BG_DETAILS, null),
        )
    }

    fun saveConfig(
        context: Context,
        isArmed: Boolean,
        autoDispatchToWallet: Boolean,
        connectedWalletAddress: String,
        payoutAddress: String,
        volumeTier: AgentVolumeTier,
        strategyMode: ExpertTraderStrategyMode,
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_IS_ARMED, isArmed)
            .putBoolean(KEY_AUTO_DISPATCH, autoDispatchToWallet)
            .putString(KEY_CONNECTED_WALLET, connectedWalletAddress.trim().ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS })
            .putString(KEY_PAYOUT_ADDRESS, payoutAddress.trim().ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS })
            .putString(KEY_VOLUME_TIER, volumeTier.name)
            .putString(KEY_STRATEGY_MODE, strategyMode.name)
            .apply()
    }

    fun recordBackgroundCycle(
        context: Context,
        syncUtc: String,
        headline: String,
        details: String,
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nextCount = prefs.getInt(KEY_BG_CYCLES, 0) + 1
        prefs.edit()
            .putInt(KEY_BG_CYCLES, nextCount)
            .putString(KEY_LAST_BG_SYNC_UTC, syncUtc)
            .putString(KEY_LAST_BG_HEADLINE, headline)
            .putString(KEY_LAST_BG_DETAILS, details)
            .apply()
    }
}

object Agent247AlertNotifier {
    const val CHANNEL_ID = "anika_agent_24_7_trading"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val appContext = context.applicationContext
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "24/7 Autonomous Trading Agent",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Real-time trade signals, Base 8453 balance telemetry, and wallet signature prompts from the 24/7 trading agent."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun notifyTradeSignal(
        context: Context,
        title: String,
        body: String,
    ) {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(appContext)
        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            24701,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(2478453, notification)
        }
    }
}

class AgentTrading247Worker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val cfg = Agent247PrefsStore.load(applicationContext)
        if (!cfg.isArmed) {
            return Result.success()
        }

        return try {
            val coinbaseClient = HttpCoinbaseInfrastructureClient()
            val baseRpcClient = HttpBaseRpcClient()
            val etherscanClient = HttpEtherscanAndMeshClient()

            val infra = coinbaseClient.fetchLiveInfrastructure().getOrThrow()
            val ethPrice = infra.ethQuote.spotUsd.takeIf { it > 0.0 } ?: 2500.0

            val policy = AgentWalletPolicy(
                payoutAddress = cfg.payoutAddress,
                strategyMode = cfg.strategyMode,
            ).withVolumeTier(cfg.volumeTier)

            val walletTarget = cfg.connectedWalletAddress.ifBlank { cfg.payoutAddress }
            val telemetry = baseRpcClient.fetchAddressTelemetry(walletTarget).getOrNull()
            val ethBal = telemetry?.ethBalanceDecimal?.toDouble()?.takeIf { it > 0.0 } ?: 0.5

            val usdcToken = LeonardGarciaRegistry.integratedTokens.firstOrNull { it.symbol == "USDC" }
            val usdcSnapshot = if (usdcToken != null) {
                etherscanClient.fetchTokenBalancesAndContracts(
                    ownerAddress = walletTarget,
                    tokens = listOf(usdcToken),
                    contracts = emptyList(),
                    customRpcUrl = null,
                ).getOrNull()?.first?.firstOrNull()
            } else {
                null
            }
            val liveUsdcBalance = usdcSnapshot?.rawBalance?.toBigDecimalOrNull()
                ?.divide(BigDecimal.TEN.pow(6), 4, RoundingMode.DOWN)
                ?.toDouble()
            val workingUsdcReserve = liveUsdcBalance?.takeIf { it >= 25.0 }
                ?: maxOf(500.0, policy.dailySpendLimitUsd * 0.5)

            val analysis = AgentTradingStrategyEngine.analyzeExpertMarketTrend(
                quote = infra.ethQuote,
                policy = policy,
                portfolioUsdcBalance = workingUsdcReserve,
                portfolioEthBalance = ethBal,
                ethUsdPrice = ethPrice,
                baseGasGwei = infra.baseGasGwei,
            )
            val plan = AgentTradingStrategyEngine.buildRebalancePlan(
                analysis = analysis,
                policy = policy,
                ethUsdPrice = ethPrice,
            )

            val nowUtc = currentUtcIso()
            val shortWallet = "${walletTarget.take(6)}…${walletTarget.takeLast(4)}"
            if (plan != null) {
                val evaluation = AgentWalletEngine.evaluate(
                    input = plan.tradeInput,
                    policy = policy,
                    ethUsdPrice = ethPrice,
                    spentTodayUsd = 0.0,
                    liveMode = true,
                )
                val headline = "24/7 Background Signal (${analysis.recommendedAction})"
                val details = String.format(
                    Locale.US,
                    "%s %s -> %s (~$%,.2f) • Confidence %d%% • Wallet %s • Base #%d (%s)",
                    analysis.pair,
                    plan.tradeInput.amount,
                    plan.tradeInput.tokenOut,
                    evaluation.estimatedUsd,
                    (analysis.confidenceScore * 100).toInt(),
                    shortWallet,
                    infra.baseBlockNumber,
                    evaluation.status,
                )
                Agent247PrefsStore.recordBackgroundCycle(applicationContext, nowUtc, headline, details)
                if (evaluation.allowed && analysis.confidenceScore >= 0.80) {
                    Agent247AlertNotifier.notifyTradeSignal(
                        context = applicationContext,
                        title = "24/7 Agent Signal Ready ($shortWallet)",
                        body = details,
                    )
                }
            } else {
                val headline = "24/7 Background Scan • Hold"
                val details = String.format(
                    Locale.US,
                    "ETH $%,.2f (%+.2f%%) • %s • Wallet %s • Base #%d",
                    ethPrice,
                    analysis.change24hPercent,
                    analysis.trendSignal,
                    shortWallet,
                    infra.baseBlockNumber,
                )
                Agent247PrefsStore.recordBackgroundCycle(applicationContext, nowUtc, headline, details)
            }

            Result.success()
        } catch (err: Exception) {
            Log.w(TAG, "24/7 trading background scan deferred: ${err.message}")
            Result.retry()
        }
    }

    private fun currentUtcIso(): String {
        val sdf = SimpleDateFormat("HH:mm:ss 'UTC'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    companion object {
        private const val TAG = "AgentTrading247Worker"
    }
}

object AgentTrading247Scheduler {
    const val WORK_NAME = "anika_agent_24_7_trading"

    fun schedule247Trading(context: Context, intervalMinutes: Long = 15L) {
        val safeInterval = intervalMinutes.coerceAtLeast(15L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<AgentTrading247Worker>(safeInterval, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .addTag(WORK_NAME)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancel247Trading(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME)
    }
}
