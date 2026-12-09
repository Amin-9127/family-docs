package com.aminx.familydocs.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.aminx.familydocs.MainActivity
import com.aminx.familydocs.R
import com.aminx.familydocs.data.DocTypes
import com.aminx.familydocs.data.Status
import com.aminx.familydocs.data.Vault
import com.aminx.familydocs.data.statusOf
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

class ExpiryWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Thread {
            try {
                val views = build(context)
                ids.forEach { manager.updateAppWidget(it, views) }
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        fun refresh(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, ExpiryWidget::class.java))
            if (ids.isEmpty()) return
            val i = Intent(ctx, ExpiryWidget::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            ctx.sendBroadcast(i)
        }

        private fun build(ctx: Context): RemoteViews {
            val v = RemoteViews(ctx.packageName, R.layout.widget_expiry)
            val open = PendingIntent.getActivity(
                ctx, 1, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            v.setOnClickPendingIntent(R.id.widget_root, open)
            val data = runCatching { Vault.loadBlocking(ctx) }.getOrNull()
            val docs = data?.docs?.filter { !it.archived && it.expiry != null }?.sortedBy { it.expiry }?.take(3) ?: emptyList()
            val rows = listOf(
                Triple(R.id.w_row1, R.id.w_dot1, Pair(R.id.w_name1, R.id.w_date1)),
                Triple(R.id.w_row2, R.id.w_dot2, Pair(R.id.w_name2, R.id.w_date2)),
                Triple(R.id.w_row3, R.id.w_dot3, Pair(R.id.w_name3, R.id.w_date3))
            )
            v.setViewVisibility(R.id.w_empty, if (docs.isEmpty()) View.VISIBLE else View.GONE)
            val fmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            rows.forEachIndexed { i, (row, dot, nd) ->
                val doc = docs.getOrNull(i)
                if (doc == null || data == null) {
                    v.setViewVisibility(row, View.GONE)
                } else {
                    v.setViewVisibility(row, View.VISIBLE)
                    val person = data.person(doc.personId)?.fullName ?: ""
                    v.setTextViewText(nd.first, "$person · ${DocTypes.name(ctx, data, doc.type)}")
                    v.setTextViewText(nd.second, doc.expiry?.format(fmt) ?: "")
                    val color = when (statusOf(doc.expiry)) {
                        Status.VALID -> 0xFF7CE9BF.toInt()
                        Status.SOON -> 0xFFF5C56E.toInt()
                        else -> 0xFFF7A3A3.toInt()
                    }
                    v.setTextColor(dot, color)
                }
            }
            return v
        }
    }
}
