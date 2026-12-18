package com.manara.prayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            CityChip(cityName)
            Spacer(Modifier.height(12.dp))
            if (t == null || nextKeyFinal == null) {
                Text(
                    text = stringResource(R.string.times_failed),
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                NextPrayerCard(nextKeyFinal, nextAt, prevAt, now, hour24, arabicDigits)
                Spacer(Modifier.height(16.dp))
                SectionCard(title = stringResource(R.string.today_prayers)) {
                    for ((index, key) in PrayerCalc.PRAYERS.withIndex()) {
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
                        if (index < PrayerCalc.PRAYERS.size - 1) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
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
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun CityChip(cityName: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = cityName,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(ManaraHeroTop, ManaraHeroBottom)))
            .padding(horizontal = 22.dp, vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.next_prayer),
                style = MaterialTheme.typography.labelLarge,
                color = ManaraHeroOn.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(key.nameRes),
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = ManaraHeroOn
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = formatTime(at, hour24, arabicDigits),
                style = MaterialTheme.typography.headlineSmall,
                color = ManaraGold,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ManaraHeroOn.copy(alpha = 0.12f))
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    text = stringResource(R.string.remaining, formatCountdown(remaining, arabicDigits)),
                    style = MaterialTheme.typography.titleMedium,
                    color = ManaraHeroOn
                )
            }
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = ManaraGold,
                trackColor = ManaraHeroOn.copy(alpha = 0.16f)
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
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (done) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = if (done) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(key.nameRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (done) {
            FilledTonalButton(
                onClick = onToggle,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.mark_prayed))
            }
        } else {
            OutlinedButton(
                onClick = onToggle,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(stringResource(R.string.mark_prayed))
            }
        }
    }
}
