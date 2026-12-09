package com.aminx.familydocs.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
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
import com.aminx.familydocs.MainActivity
import com.aminx.familydocs.R
import com.aminx.familydocs.data.DocTypes
import com.aminx.familydocs.data.Vault
import com.aminx.familydocs.data.daysLeft
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        Vault.load(ctx)
        val data = Vault.data.value
        data class Hit(val docId: String, val keys: Set<String>, val left: Long)

        val hits = data.docs.mapNotNull { doc ->
            if (doc.archived || doc.expiry == null) return@mapNotNull null
            val left = daysLeft(doc.expiry) ?: return@mapNotNull null
            val keys = mutableSetOf<String>()
            if (left < 0 && "expired" !in doc.notified) keys += "expired"
            doc.reminderDays.filter { left <= it && "d$it" !in doc.notified }.forEach { keys += "d$it" }
            if (keys.isEmpty()) null else Hit(doc.id, keys, left)
        }
        if (hits.isEmpty()) return Result.success()

        Vault.update(ctx) { d ->
            d.copy(docs = d.docs.map { doc ->
                val h = hits.firstOrNull { it.docId == doc.id }
                if (h == null) doc else doc.copy(notified = doc.notified + h.keys)
            })
        }

        val canNotify = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!canNotify) return Result.success()

        val nm = NotificationManagerCompat.from(ctx)
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        hits.forEach { h ->
            val doc = data.doc(h.docId) ?: return@forEach
            val person = data.person(doc.personId)?.fullName ?: ""
            val type = DocTypes.name(ctx, data, doc.type)
            val text = when {
                h.left < 0 -> ctx.getString(R.string.notif_expired, type, person)
                h.left == 0L -> ctx.getString(R.string.notif_today, type, person)
                else -> ctx.getString(R.string.notif_days, type, person, h.left.toInt())
            }
            val n = NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(ctx.getString(R.string.notif_title))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            try {
                nm.notify(doc.id.hashCode(), n)
            } catch (_: SecurityException) {
            }
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL = "reminders"
        private const val PERIODIC = "fd_reminders"
        private const val NOW = "fd_reminders_now"

        fun schedule(ctx: Context, hour: Int, replace: Boolean) {
            val now = LocalDateTime.now()
            var next = now.withHour(hour).withMinute(0).withSecond(0).withNano(0)
            if (!next.isAfter(now)) next = next.plusDays(1)
            val delay = Duration.between(now, next).toMinutes()
            val req = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delay, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                PERIODIC,
                if (replace) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }

        fun runNow(ctx: Context) {
            WorkManager.getInstance(ctx).enqueueUniqueWork(
                NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<ReminderWorker>().build()
            )
        }
    }
}
