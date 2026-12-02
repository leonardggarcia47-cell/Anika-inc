package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.wallet.DataRevenueEngine
import java.util.Locale

class DataRevenueAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_DATA_REVENUE"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, DataRevenueAppWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            ids.forEach { widgetId ->
                updateSingleWidget(context, manager, widgetId)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val cache = DataRevenueEngine.readWidgetCache(context)
            val traffic = DataRevenueEngine.captureDeviceTrafficSnapshot()

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val refreshIntent = Intent(context, DataRevenueAppWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val footerText = if (cache.transactionCount > 0 && cache.latestRecipient.isNotBlank()) {
                String.format(
                    Locale.US,
                    "%.1f%% split • %d tx • Last: %s",
                    cache.royaltyPercent,
                    cache.transactionCount,
                    cache.latestRecipient,
                )
            } else {
                String.format(
                    Locale.US,
                    "%.1f%% Google split • No verified sales disclosed",
                    cache.royaltyPercent,
                )
            }

            val trafficText = if (traffic.telemetryAvailable) {
                String.format(
                    Locale.US,
                    "Device TrafficStats: TX %.1f MB • RX %.1f MB",
                    traffic.deviceTotalTxMb,
                    traffic.deviceTotalRxMb,
                )
            } else {
                "Device TrafficStats: active on physical device"
            }

            val views = RemoteViews(context.packageName, R.layout.widget_data_revenue).apply {
                setTextViewText(
                    R.id.widget_user_share_usd,
                    String.format(Locale.US, "$%,.2f", cache.userShareUsd),
                )
                setTextViewText(
                    R.id.widget_disclosed_mb,
                    String.format(Locale.US, "%.2f MB", cache.disclosedMb),
                )
                setTextViewText(R.id.widget_traffic_stats, trafficText)
                setTextViewText(R.id.widget_partner_footer, footerText)
                setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)
                setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
