package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.rabbitmobility.rabbitai.R
import org.json.JSONArray

/**
 * Modular Liquid Glass Home Screen Widget displaying recent Rabbit AI chats
 * with 1-tap launch into MainActivity (strictly no voice button).
 */
class RabbitChatsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            updateChatsWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        const val PREFS_NAME = "rabbit_widget_cache"
        const val KEY_RECENT_CHATS = "recent_chats_json"

        private data class CachedChatItem(
            val id: String?,
            val title: String,
            val fallbackQuery: String
        )

        private val DEFAULT_ITEMS = listOf(
            CachedChatItem(null, "Find nearest Cairo & Giza hub", "Find nearest Rabbit Mobility hub in Cairo or Giza"),
            CachedChatItem(null, "Estimate battery drain & route", "Estimate scooter battery drain and cost across Cairo"),
            CachedChatItem(null, "Show green parking & safety rules", "Show Rabbit Mobility green parking rules and safety checklist")
        )

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, RabbitChatsWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateChatsWidget(context, manager, id)
                }
            }
        }

        private fun loadCachedChats(context: Context): List<CachedChatItem> {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_RECENT_CHATS, null) ?: return DEFAULT_ITEMS
            return runCatching {
                val array = JSONArray(raw)
                val items = mutableListOf<CachedChatItem>()
                for (i in 0 until minOf(3, array.length())) {
                    val obj = array.getJSONObject(i)
                    val id = obj.optString("id", "").takeIf { it.isNotBlank() }
                    val title = obj.optString("title", "").takeIf { it.isNotBlank() } ?: continue
                    items.add(CachedChatItem(id = id, title = title, fallbackQuery = title))
                }
                if (items.isEmpty()) DEFAULT_ITEMS else {
                    while (items.size < 3) {
                        items.add(DEFAULT_ITEMS[items.size])
                    }
                    items
                }
            }.getOrElse { DEFAULT_ITEMS }
        }

        private fun updateChatsWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_rabbit_recent_chats)
            val items = loadCachedChats(context)

            val newChatIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("extra_open_tab", "ADVISOR")
            }
            val newChatPending = PendingIntent.getActivity(
                context,
                3000 + appWidgetId,
                newChatIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_new_chat_btn, newChatPending)
            views.setOnClickPendingIntent(R.id.widget_chats_root, newChatPending)

            val rowIds = listOf(R.id.widget_chat_row_1, R.id.widget_chat_row_2, R.id.widget_chat_row_3)
            items.take(3).forEachIndexed { idx, item ->
                val rowId = rowIds[idx]
                views.setTextViewText(rowId, item.title)

                val rowIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("extra_open_tab", "ADVISOR")
                    if (!item.id.isNullOrBlank()) {
                        putExtra("extra_restore_session_id", item.id)
                    } else {
                        putExtra("extra_initial_query", item.fallbackQuery)
                    }
                }
                val rowPending = PendingIntent.getActivity(
                    context,
                    4000 + appWidgetId * 10 + idx,
                    rowIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(rowId, rowPending)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
