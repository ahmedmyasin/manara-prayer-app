package com.manara.prayer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.manara.prayer.Prefs
import com.manara.prayer.R
import com.manara.prayer.data.Cities
import com.manara.prayer.prayer.PrayerCalc
import com.manara.prayer.prayer.PrayerKey
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun HomeScreen(
    prefs: Prefs,
    refresh: Int,
    onChange: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(500)
        }
    }

    val today = LocalDate.now()
    val times = remember(refresh, today) { PrayerCalc.times(prefs, today) }
    val tomorrow = remember(refresh, today) { PrayerCalc.times(prefs, today.plusDays(1)) }
    val hour24 = remember(refresh) { prefs.hour24 }
    val arabicDigits = remember(refresh) { prefs.arabicDigits }
    val usingLoc = remember(refresh) { prefs.usingLocation }
    val cityLabel = remember(refresh) { prefs.cityLabel }
    val cityId = remember(refresh) { prefs.cityId }
    val myLocText = stringResource(R.string.location_my)
    val cityName = if (usingLoc) {
        if (cityLabel.isEmpty()) myLocText else cityLabel
    } else {
        Cities.byId(cityId).name
    }
    val hijri = remember(today, arabicDigits, refresh) { hijriDateText(today, arabicDigits) }

    var nextKey: PrayerKey? = null
    var nextAt = 0L
    var prevAt = 0L
    val t = times
    if (t != null) {
        for (key in PrayerCalc.PRAYERS) {
            val at = t.timeFor(key)
            if (at > now) {
                nextKey = key
                nextAt = at
                break
            }
            prevAt = at
        }
        if (nextKey == null && tomorrow != null) {
            nextKey = PrayerKey.FAJR
            nextAt = tomorrow.fajr
            prevAt = t.isha
        }
    }
    val nextKeyFinal = nextKey

    Scaffold(
        topBar = {
            ManaraTopBar(
                title = stringResource(R.string.app_name),
                subtitle = hijri
            )
        },
        bottomBar = {
            ManaraBottomBar(
                current = "home",
                onHome = {},
                onQibla = onOpenQibla,
                onSettings = onOpenSettings
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = cityName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            if (t == null || nextKeyFinal == null) {
                Text(
                    text = stringResource(R.string.times_failed),
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                NextPrayerCard(nextKeyFinal, nextAt, prevAt, now, hour24, arabicDigits)
                Spacer(Modifier.height(12.dp))
                SectionCard(title = stringResource(R.string.today_prayers)) {
                    for (key in PrayerCalc.PRAYERS) {
                        val done = prefs.isDone(today, key.prefKey)
                        PrayerRow(
                            key = key,
                            timeText = formatTime(t.timeFor(key), hour24, arabicDigits),
                            done = done,
                            onToggle = {
                                prefs.setDone(today, key.prefKey, !done)
                                onChange()
                            }
                        )
                    }
                }
                SectionCard(title = stringResource(R.string.other_times)) {
                    InfoRow(
                        label = stringResource(R.string.sunrise_label),
                        value = formatTime(t.sunrise, hour24, arabicDigits)
                    )
                    InfoRow(
                        label = stringResource(R.string.midnight_label),
                        value = formatTime(t.midnight, hour24, arabicDigits)
                    )
                    InfoRow(
                        label = stringResource(R.string.last_third_label),
                        value = formatTime(t.lastThird, hour24, arabicDigits)
                    )
                }
            }
        }
    }
}

@Composable
private fun NextPrayerCard(
    key: PrayerKey,
    at: Long,
    prevAt: Long,
    now: Long,
    hour24: Boolean,
    arabicDigits: Boolean
) {
    val remaining = (at - now).coerceAtLeast(0L)
    val progress = if (at > prevAt) {
        ((now - prevAt).toFloat() / (at - prevAt).toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(R.string.next_prayer),
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = stringResource(key.nameRes),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatTime(at, hour24, arabicDigits),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.remaining, formatCountdown(remaining, arabicDigits)),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
            )
        }
    }
}

@Composable
private fun PrayerRow(
    key: PrayerKey,
    timeText: String,
    done: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(key.nameRes),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = timeText,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (done) {
            FilledTonalButton(onClick = onToggle) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.mark_prayed))
            }
        } else {
            OutlinedButton(onClick = onToggle) {
                Text(stringResource(R.string.mark_prayed))
            }
        }
    }
}
