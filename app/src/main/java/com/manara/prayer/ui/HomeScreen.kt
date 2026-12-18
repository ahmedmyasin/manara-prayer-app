package com.manara.prayer.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
    var doneCount = 0
    for (key in PrayerCalc.PRAYERS) {
        if (prefs.isDone(today, key.prefKey)) doneCount += 1
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(ManaraGold)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = hijri,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                CityChip(cityName)
            }
            Spacer(Modifier.height(18.dp))
            if (t == null || nextKeyFinal == null) {
                Text(
                    text = stringResource(R.string.times_failed),
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                NextPrayerCard(nextKeyFinal, nextAt, prevAt, now, hour24, arabicDigits)
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.today_prayers),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = localizeDigits(doneCount.toString(), arabicDigits) + " / " +
                            localizeDigits("5", arabicDigits),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                ManaraCard {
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
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = stringResource(R.string.other_times),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                ManaraCard {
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
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ManaraCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            content()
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
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.verticalGradient(listOf(ManaraHeroTop, ManaraHeroBottom)))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stroke = 1.5.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.92f, size.height * 0.08f),
                style = Stroke(stroke)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.92f, size.height * 0.08f),
                style = Stroke(stroke)
            )
            drawCircle(
                color = ManaraGold.copy(alpha = 0.10f),
                radius = size.width * 0.3f,
                center = Offset(size.width * 0.05f, size.height * 0.95f)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.next_prayer),
                style = MaterialTheme.typography.labelLarge,
                color = ManaraHeroOn.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(key.nameRes),
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = ManaraHeroOn
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = formatTime(at, hour24, arabicDigits),
                style = MaterialTheme.typography.headlineSmall,
                color = ManaraGold,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ManaraHeroOn.copy(alpha = 0.12f))
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatCountdown(remaining, arabicDigits),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = ManaraHeroOn
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.remaining, "").trim(),
                        style = MaterialTheme.typography.labelLarge,
                        color = ManaraHeroOn.copy(alpha = 0.8f)
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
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
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    if (done) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHighest
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = if (done) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(key.nameRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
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
