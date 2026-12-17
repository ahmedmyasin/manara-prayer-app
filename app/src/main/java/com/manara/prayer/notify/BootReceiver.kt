package com.manara.prayer.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.manara.prayer.Prefs

/** Re-arms alarms after reboot, app update, clock/timezone change or exact-alarm permission grant. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED" -> {
                val prefs = Prefs(context)
                if (prefs.onboarded) {
                    AdhanScheduler.scheduleAll(context, prefs)
                }
            }
        }
    }
}
