package com.manara.prayer.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.manara.prayer.Prefs
import java.time.LocalDate

class AdhanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = Prefs(context)
        when (intent.action) {
            ACTION_ALARM -> {
                val key = intent.getStringExtra(EXTRA_PRAYER) ?: return
                val isPre = intent.getBooleanExtra(EXTRA_PRE, false)
                if (!prefs.onboarded || !prefs.notificationsEnabled) return
                Notifications.showAdhan(context, prefs, key, isPre)
                if (!isPre) {
                    // Rolling horizon: keep the next days armed.
                    AdhanScheduler.scheduleAll(context, prefs)
                }
            }
            ACTION_MARK_DONE -> {
                val key = intent.getStringExtra(EXTRA_PRAYER) ?: return
                val isTest = intent.getBooleanExtra(EXTRA_TEST, false)
                if (!isTest) {
                    prefs.setDone(LocalDate.now(), key, true)
                }
                NotificationManagerCompat.from(context)
                    .cancel(Notifications.adhanNotificationId(key, false))
            }
        }
    }

    companion object {
        const val ACTION_ALARM = "com.manara.prayer.action.ADHAN_ALARM"
        const val ACTION_MARK_DONE = "com.manara.prayer.action.MARK_DONE"
        const val EXTRA_PRAYER = "prayer"
        const val EXTRA_PRE = "pre"
        const val EXTRA_TEST = "test"
    }
}
