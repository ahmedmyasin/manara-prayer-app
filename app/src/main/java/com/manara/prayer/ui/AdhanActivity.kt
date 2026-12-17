package com.manara.prayer.ui

import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.manara.prayer.Prefs
import com.manara.prayer.R
import com.manara.prayer.notify.Notifications
import com.manara.prayer.prayer.PrayerKey

/** Full-screen adhan screen shown over the lock screen when an alarm fires. */
class AdhanActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        setVolumeControlStream(AudioManager.STREAM_ALARM)

        val prayerKey = PrayerKey.fromPrefKey(
            intent.getStringExtra(EXTRA_PRAYER) ?: PrayerKey.FAJR.prefKey
        ) ?: PrayerKey.FAJR
        val prefs = Prefs(this)

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ManaraTheme(darkMode = "light") {
                    val prayerName = stringResource(prayerKey.nameRes)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.adhan_screen_prayer, prayerName),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = formatTime(System.currentTimeMillis(), prefs.hour24, prefs.arabicDigits),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 60.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.adhan_text),
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 18.sp
                        )
                        Spacer(Modifier.height(36.dp))
                        Button(
                            onClick = { dismissAdhan() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onPrimary,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(stringResource(R.string.dismiss_adhan))
                        }
                    }
                }
            }
        }
    }

    private fun dismissAdhan() {
        val key = intent.getStringExtra(EXTRA_PRAYER) ?: PrayerKey.FAJR.prefKey
        NotificationManagerCompat.from(this).cancel(Notifications.adhanNotificationId(key, false))
        finish()
    }

    companion object {
        const val EXTRA_PRAYER = "prayer_key"
    }
}
