package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.data.mobility.RabbitZoneCatalog
import com.rabbitmobility.rabbitai.R

/**
 * Modular Liquid Glass Home Screen Widget providing 1-tap access to nearby
 * Cairo & Giza hub status, scooter count, average battery %, and Ask AI (no voice button).
 */
class RabbitHubWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            updateHubWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, RabbitHubWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateHubWidget(context, manager, id)
                }
            }
        }

        private fun updateHubWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val hub = RabbitZoneCatalog.hubs.first()
            val views = RemoteViews(context.packageName, R.layout.widget_rabbit_hub_status)

            views.setTextViewText(R.id.widget_hub_title, hub.name)
            views.setTextViewText(
                R.id.widget_hub_metrics,
                "${hub.activeEscooters} Scooters • ${hub.batteryAvgPercent}% Avg Battery • ${hub.speedLimitKm} km/h"
            )
            views.setTextViewText(
                R.id.widget_hub_zone_badge,
                if (hub.isDesignatedParkingZone) "GREEN ZONE" else "HUB ACTIVE"
            )

            val openHubsIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("extra_open_tab", "ZONES")
            }
            val hubsPending = PendingIntent.getActivity(
                context,
                1001 + appWidgetId,
                openHubsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val openAdvisorIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("extra_open_tab", "ADVISOR")
                putExtra("extra_initial_query", "Show live scooters and parking rules at ${hub.name}")
            }
            val advisorPending = PendingIntent.getActivity(
                context,
                2001 + appWidgetId,
                openAdvisorIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(R.id.widget_hub_root, hubsPending)
            views.setOnClickPendingIntent(R.id.widget_open_hubs_btn, hubsPending)
            views.setOnClickPendingIntent(R.id.widget_open_advisor_btn, advisorPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
