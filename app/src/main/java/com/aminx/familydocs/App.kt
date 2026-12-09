package com.aminx.familydocs

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.aminx.familydocs.data.Prefs
import com.aminx.familydocs.reminders.ReminderWorker
import com.aminx.familydocs.share.Exporter

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(
                ReminderWorker.CHANNEL,
                getString(R.string.channel_reminders),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
        ReminderWorker.schedule(this, prefs.reminderHour, replace = false)
        Exporter.clear(this)
    }

    companion object {
        lateinit var prefs: Prefs
            private set
    }
}
