package com.example.nexus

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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.MainActivity
import com.example.R
import com.example.data.local.AnikaDatabase
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

object UccMaturityNotifier {
    const val CHANNEL_ID = "ucc_article_3_maturity_alerts"

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context.applicationContext,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val appContext = context.applicationContext
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "UCC Article 3 Maturity Alerts",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Automated alerts when Promissory Notes or Bills of Exchange are maturing or overdue."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun notifyMaturingInstruments(
        context: Context,
        dueItems: List<UccMaturityScheduleItem>,
    ): Int {
        if (dueItems.isEmpty()) return 0
        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) return 0

        ensureChannel(appContext)
        val currencyFmt = NumberFormat.getCurrencyInstance(Locale.US)
        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            3041,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        var posted = 0
        dueItems.take(8).forEach { item ->
            val timingLabel = when {
                item.daysRemaining < 0L -> "OVERDUE by ${-item.daysRemaining}d"
                item.daysRemaining == 0L -> "MATURES TODAY (${item.maturityDateIso})"
                else -> "Matures in ${item.daysRemaining}d (${item.maturityDateIso})"
            }
            val title = "[UCC Art. 3 ${item.urgency.label}] ${item.instrumentKind.shortTitle}"
            val body = "$timingLabel • ${currencyFmt.format(item.valueUsd)} due to ${item.counterpartyName} (${item.title})"

            val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            val succeeded = runCatching {
                NotificationManagerCompat.from(appContext)
                    .notify("ucc3_maturity_${item.contractId}".hashCode(), notification)
            }.isSuccess
            if (succeeded) posted++
        }
        return posted
    }
}

class UccMaturityAlertWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val dao = AnikaDatabase.getInstance(applicationContext).museBusinessOpsDao()
            val contracts = dao.getAllContractsSnapshot()
            val scheduleItems = UccMaturitySchedulerEngine.extractMaturityScheduleItems(contracts)
            val dueItems = UccMaturitySchedulerEngine.filterDueAlertItems(scheduleItems)
            val notifiedCount = UccMaturityNotifier.notifyMaturingInstruments(applicationContext, dueItems)
            Log.i(TAG, "UCC Art. 3 maturity scan: total=${scheduleItems.size}, due=${dueItems.size}, notified=$notifiedCount")
            Result.success(
                workDataOf(
                    KEY_TOTAL_SCANNED to scheduleItems.size,
                    KEY_DUE_COUNT to dueItems.size,
                    KEY_NOTIFIED_COUNT to notifiedCount,
                ),
            )
        } catch (e: Exception) {
            Log.w(TAG, "UCC maturity worker failed: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "UccMaturityAlertWorker"
        const val KEY_TOTAL_SCANNED = "total_scanned"
        const val KEY_DUE_COUNT = "due_count"
        const val KEY_NOTIFIED_COUNT = "notified_count"
    }
}

object UccMaturityWorkScheduler {
    const val PERIODIC_WORK_NAME = "anika_ucc3_maturity_monitor"
    const val IMMEDIATE_WORK_NAME = "anika_ucc3_maturity_immediate"

    fun schedulePeriodicMaturityMonitor(context: Context, intervalHours: Long = 12L) {
        val safeHours = intervalHours.coerceAtLeast(1L)
        val request = PeriodicWorkRequestBuilder<UccMaturityAlertWorker>(safeHours, TimeUnit.HOURS)
            .addTag(PERIODIC_WORK_NAME)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun triggerImmediateMaturityScan(context: Context) {
        val request = OneTimeWorkRequestBuilder<UccMaturityAlertWorker>()
            .addTag(IMMEDIATE_WORK_NAME)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelPeriodicMaturityMonitor(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(PERIODIC_WORK_NAME)
    }
}
