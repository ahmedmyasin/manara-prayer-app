package com.manara.prayer.notify

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.manara.prayer.MainActivity
import com.manara.prayer.Prefs
import com.manara.prayer.R
import com.manara.prayer.prayer.PrayerCalc
import com.manara.prayer.prayer.PrayerKey
import com.manara.prayer.ui.AdhanActivity

object Notifications {
    const val CHANNEL_PRE = "manara_pre_reminder"
    private const val TEST_NOTIFICATION_ID = 9999

    fun channelId(key: String, withSound: Boolean): String =
        "manara_adhan_" + key + "_" + (if (withSound) "s" else "q")

    fun adhanNotificationId(key: String, isPre: Boolean): Int {
        val idx = PrayerCalc.PRAYERS.indexOfFirst { it.prefKey == key }.coerceAtLeast(0)
        return if (isPre) 4000 + idx else 3000 + idx
    }

    /** Device alarm sound, falling back to the notification sound. */
    fun soundUri(): Uri {
        return try {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: Settings.System.DEFAULT_NOTIFICATION_URI
        } catch (e: Exception) {
            Settings.System.DEFAULT_NOTIFICATION_URI
        }
    }

    fun hasNotifPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= 33) {
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun ensureChannels(context: Context, prefs: Prefs) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        for (key in PrayerCalc.PRAYERS) {
            val name = context.getString(key.nameRes)

            val loud = NotificationChannel(
                channelId(key.prefKey, true),
                context.getString(R.string.channel_adhan_name, name),
                NotificationManager.IMPORTANCE_HIGH
            )
            loud.description = context.getString(R.string.channel_adhan_desc, name)
            loud.enableVibration(true)
            loud.vibrationPattern = longArrayOf(0, 700, 400, 700, 400, 900)
            loud.setSound(soundUri(), alarmAttrs)
            loud.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            nm.createNotificationChannel(loud)

            val quiet = NotificationChannel(
                channelId(key.prefKey, false),
                context.getString(R.string.channel_quiet_name, name),
                NotificationManager.IMPORTANCE_HIGH
            )
            quiet.description = context.getString(R.string.channel_quiet_desc, name)
            quiet.enableVibration(true)
            quiet.vibrationPattern = longArrayOf(0, 500, 300, 500)
            quiet.setSound(null, null)
            quiet.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            nm.createNotificationChannel(quiet)
        }

        val pre = NotificationChannel(
            CHANNEL_PRE,
            context.getString(R.string.channel_pre_name),
            NotificationManager.IMPORTANCE_HIGH
        )
        pre.description = context.getString(R.string.channel_pre_desc)
        pre.enableVibration(true)
        pre.vibrationPattern = longArrayOf(0, 300, 200, 300)
        pre.setSound(null, null)
        pre.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        nm.createNotificationChannel(pre)
    }

    fun showAdhan(context: Context, prefs: Prefs, key: String, isPre: Boolean) {
        post(context, prefs, key, isPre, test = false)
    }

    fun showTest(context: Context, prefs: Prefs, key: String) {
        post(context, prefs, key, false, test = true)
    }

    private fun post(context: Context, prefs: Prefs, key: String, isPre: Boolean, test: Boolean) {
        if (!hasNotifPermission(context)) return
        if (!test && (!prefs.onboarded || !prefs.notificationsEnabled)) return
        ensureChannels(context, prefs)

        val prayerKey = PrayerKey.fromPrefKey(key) ?: PrayerKey.FAJR
        val prayerName = context.getString(prayerKey.nameRes)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val withSound = if (test) true else prefs.soundFor(key)

        val chanId: String
        val title: String
        val text: String
        val id: Int
        if (test) {
            chanId = channelId(key, true)
            title = context.getString(R.string.test_title, prayerName)
            text = context.getString(R.string.test_text)
            id = TEST_NOTIFICATION_ID
        } else if (isPre) {
            chanId = CHANNEL_PRE
            title = context.getString(R.string.pre_reminder_title, prayerName)
            text = context.getString(R.string.pre_reminder_text, prefs.preReminderMinutes, prayerName)
            id = adhanNotificationId(key, true)
        } else {
            chanId = channelId(key, withSound)
            title = context.getString(R.string.adhan_title, prayerName)
            text = context.getString(R.string.adhan_text)
            id = adhanNotificationId(key, false)
        }

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context, 7000, contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, AdhanReceiver::class.java).apply {
            action = AdhanReceiver.ACTION_MARK_DONE
            putExtra(AdhanReceiver.EXTRA_PRAYER, key)
            putExtra(AdhanReceiver.EXTRA_TEST, test)
        }
        val donePi = PendingIntent.getBroadcast(
            context, 7100, doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, chanId)
            .setSmallIcon(R.drawable.ic_stat_manara)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(
                if (isPre) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_ALARM
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .setShowWhen(false)
            .addAction(
                NotificationCompat.Action.Builder(
                    0,
                    context.getString(R.string.notif_done_action),
                    donePi
                ).build()
            )

        if (!isPre) {
            val fullScreenAllowed = Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent()
            if (fullScreenAllowed) {
                val fsIntent = Intent(context, AdhanActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(AdhanActivity.EXTRA_PRAYER, key)
                }
                val fsPi = PendingIntent.getActivity(
                    context, 7200, fsIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.setFullScreenIntent(fsPi, true)
            }
        }

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (e: SecurityException) {
            // Permission was revoked between the check and the call; nothing else to do.
        }
    }
}
