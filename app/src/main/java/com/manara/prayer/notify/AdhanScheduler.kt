package com.manara.prayer.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.manara.prayer.Prefs
import com.manara.prayer.prayer.PrayerCalc
import com.manara.prayer.prayer.PrayerKey
import java.time.LocalDate

object AdhanScheduler {
    private const val DAYS_AHEAD = 7
    private const val REQ_ADHAN = 1000
    private const val REQ_PRE = 5000

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    /** Cancels every alarm we know about and re-arms the next [DAYS_AHEAD] days. */
    fun scheduleAll(context: Context, prefs: Prefs) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelAll(context, am)
        if (!prefs.onboarded || !prefs.notificationsEnabled) return

        val now = System.currentTimeMillis()
        val today = LocalDate.now()
        val preMinutes = prefs.preReminderMinutes

        for (dayOffset in 0 until DAYS_AHEAD) {
            val date = today.plusDays(dayOffset.toLong())
            val times = PrayerCalc.times(prefs, date) ?: continue
            for ((idx, key) in PrayerCalc.PRAYERS.withIndex()) {
                val at = times.timeFor(key)
                if (at <= now) continue
                setAlarm(context, am, at, key, false, REQ_ADHAN + dayOffset * 10 + idx)
                if (preMinutes > 0) {
                    val preAt = at - preMinutes * 60_000L
                    if (preAt > now) {
                        setAlarm(context, am, preAt, key, true, REQ_PRE + dayOffset * 10 + idx)
                    }
                }
            }
        }
    }

    private fun baseIntent(context: Context): Intent =
        Intent(context, AdhanReceiver::class.java).apply {
            action = AdhanReceiver.ACTION_ALARM
        }

    private fun alarmIntent(context: Context, key: PrayerKey, isPre: Boolean): Intent =
        baseIntent(context).apply {
            putExtra(AdhanReceiver.EXTRA_PRAYER, key.prefKey)
            putExtra(AdhanReceiver.EXTRA_PRE, isPre)
        }

    private fun setAlarm(
        context: Context,
        am: AlarmManager,
        at: Long,
        key: PrayerKey,
        isPre: Boolean,
        req: Int
    ) {
        val pi = PendingIntent.getBroadcast(
            context,
            req,
            alarmIntent(context, key, isPre),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val exactAllowed = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        try {
            if (exactAllowed) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancelAll(
        context: Context,
        am: AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    ) {
        for (dayOffset in 0 until DAYS_AHEAD) {
            for (idx in 0 until PrayerCalc.PRAYERS.size) {
                for (base in intArrayOf(REQ_ADHAN, REQ_PRE)) {
                    val req = base + dayOffset * 10 + idx
                    val pi = PendingIntent.getBroadcast(
                        context,
                        req,
                        baseIntent(context),
                        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                    )
                    if (pi != null) {
                        am.cancel(pi)
                        pi.cancel()
                    }
                }
            }
        }
    }
}
