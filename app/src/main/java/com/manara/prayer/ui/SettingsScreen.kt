package com.manara.prayer.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.manara.prayer.Prefs
import com.manara.prayer.R
import com.manara.prayer.data.Cities
import com.manara.prayer.notify.AdhanScheduler
import com.manara.prayer.notify.Notifications
import com.manara.prayer.prayer.Methods
import com.manara.prayer.prayer.PrayerCalc
import com.manara.prayer.prayer.PrayerKey

private const val APP_VERSION = "0.1.0"

@Composable
fun SettingsScreen(
    prefs: Prefs,
    refresh: Int,
    onChange: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenQibla: () -> Unit
) {
    val context = LocalContext.current
    val hour24 = remember(refresh) { prefs.hour24 }
    val arabicDigits = remember(refresh) { prefs.arabicDigits }
    val darkMode = remember(refresh) { prefs.darkMode }
    val notificationsEnabled = remember(refresh) { prefs.notificationsEnabled }
    val preMinutes = remember(refresh) { prefs.preReminderMinutes }
    val methodKey = remember(refresh) { prefs.method }
    val madhabKey = remember(refresh) { prefs.madhab }
    val usingLoc = remember(refresh) { prefs.usingLocation }
    val cityLabel = remember(refresh) { prefs.cityLabel }
    val cityId = remember(refresh) { prefs.cityId }
    val notifPerm = remember(refresh) { Notifications.hasNotifPermission(context) }
    val exactOk = remember(refresh) { AdhanScheduler.canScheduleExact(context) }

    var showCityDialog by remember { mutableStateOf(false) }
    var cityError by remember { mutableStateOf<String?>(null) }
    var testShown by remember { mutableStateOf(false) }

    val myLocText = stringResource(R.string.location_my)
    val cityName = if (usingLoc) {
        if (cityLabel.isEmpty()) myLocText else cityLabel
    } else {
        Cities.byId(cityId).name
    }

    val reschedule: () -> Unit = {
        AdhanScheduler.scheduleAll(context, prefs)
        onChange()
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            prefs.notificationsEnabled = true
            AdhanScheduler.scheduleAll(context, prefs)
        }
        onChange()
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!granted) {
            cityError = context.getString(R.string.ob_location_denied)
        } else {
            cityError = null
            fetchLocation(
                context = context,
                onResult = { lat, lng ->
                    prefs.useLocation(lat, lng, context.getString(R.string.location_my))
                    showCityDialog = false
                    AdhanScheduler.scheduleAll(context, prefs)
                    onChange()
                },
                onError = { cityError = context.getString(R.string.ob_location_unknown) }
            )
        }
    }

    val runTest: () -> Unit = {
        if (Notifications.hasNotifPermission(context)) {
            Notifications.showTest(context, prefs, PrayerKey.DHUHR.prefKey)
            testShown = true
        } else if (Build.VERSION.SDK_INT >= 33) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings(context)
        }
    }

    Scaffold(
        topBar = { ManaraTopBar(title = stringResource(R.string.settings_title)) },
        bottomBar = {
            ManaraBottomBar(
                current = "settings",
                onHome = onOpenHome,
                onQibla = onOpenQibla,
                onSettings = {}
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
            SectionCard(title = stringResource(R.string.set_time_format)) {
                SwitchRow(
                    title = stringResource(R.string.set_hour24),
                    subtitle = stringResource(R.string.set_hour24_sub),
                    checked = hour24,
                    onCheckedChange = {
                        prefs.hour24 = it
                        onChange()
                    }
                )
                SwitchRow(
                    title = stringResource(R.string.set_arabic_digits),
                    subtitle = stringResource(R.string.set_arabic_digits_sub),
                    checked = arabicDigits,
                    onCheckedChange = {
                        prefs.arabicDigits = it
                        onChange()
                    }
                )
            }

            SectionCard(title = stringResource(R.string.set_appearance)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val options = listOf(
                        "system" to R.string.set_theme_system,
                        "light" to R.string.set_theme_light,
                        "dark" to R.string.set_theme_dark
                    )
                    for (opt in options) {
                        val label = stringResource(opt.second)
                        if (darkMode == opt.first) {
                            Button(
                                onClick = {
                                    prefs.darkMode = opt.first
                                    onChange()
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(label, maxLines = 1) }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    prefs.darkMode = opt.first
                                    onChange()
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(label, maxLines = 1) }
                        }
                    }
                }
            }

            SectionCard(title = stringResource(R.string.set_adhan)) {
                SwitchRow(
                    title = stringResource(R.string.set_notifications),
                    subtitle = if (notificationsEnabled && !notifPerm) {
                        stringResource(R.string.ob_notifications_off)
                    } else {
                        null
                    },
                    checked = notificationsEnabled,
                    onCheckedChange = { enabled ->
                        prefs.notificationsEnabled = enabled
                        if (enabled && Build.VERSION.SDK_INT >= 33 &&
                            !Notifications.hasNotifPermission(context)
                        ) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            AdhanScheduler.scheduleAll(context, prefs)
                        }
                        onChange()
                    }
                )
                if (!exactOk) {
                    Text(
                        text = stringResource(R.string.ob_exact_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { openExactAlarmSettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.ob_exact_off)) }
                } else {
                    Text(
                        text = stringResource(R.string.ob_exact_on),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.set_sounds),
                    style = MaterialTheme.typography.titleSmall
                )
                for (key in PrayerCalc.PRAYERS) {
                    val prayerName = stringResource(key.nameRes)
                    SwitchRow(
                        title = stringResource(R.string.set_sound_prayer, prayerName),
                        checked = prefs.soundFor(key.prefKey),
                        onCheckedChange = {
                            prefs.setSoundFor(key.prefKey, it)
                            onChange()
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.set_pre_reminder),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(6.dp))
                PreReminderChooser(
                    current = preMinutes,
                    arabicDigits = arabicDigits,
                    onPick = {
                        prefs.preReminderMinutes = it
                        reschedule()
                    }
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = runTest, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Notifications, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.ob_test_adhan))
                }
                if (testShown) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.ob_test_done),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            SectionCard(title = stringResource(R.string.set_offsets)) {
                Text(
                    text = stringResource(R.string.set_offsets_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                for (key in PrayerCalc.PRAYERS) {
                    OffsetRow(
                        label = stringResource(key.nameRes),
                        value = prefs.offsetFor(key.prefKey),
                        arabicDigits = arabicDigits,
                        onChange = { newValue ->
                            prefs.setOffsetFor(key.prefKey, newValue)
                            reschedule()
                        }
                    )
                }
            }

            SectionCard(title = stringResource(R.string.set_method)) {
                for (m in Methods.all) {
                    RadioRow(
                        title = stringResource(m.nameRes),
                        subtitle = stringResource(m.descRes),
                        selected = methodKey == m.key,
                        onClick = {
                            prefs.method = m.key
                            reschedule()
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.set_madhab),
                    style = MaterialTheme.typography.titleSmall
                )
                RadioRow(
                    title = stringResource(R.string.madhab_shafi),
                    subtitle = stringResource(R.string.madhab_shafi_desc),
                    selected = madhabKey == "shafi",
                    onClick = {
                        prefs.madhab = "shafi"
                        reschedule()
                    }
                )
                RadioRow(
                    title = stringResource(R.string.madhab_hanafi),
                    subtitle = stringResource(R.string.madhab_hanafi_desc),
                    selected = madhabKey == "hanafi",
                    onClick = {
                        prefs.madhab = "hanafi"
                        reschedule()
                    }
                )
            }

            SectionCard(title = stringResource(R.string.set_city)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cityName,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    TextButton(onClick = {
                        cityError = null
                        showCityDialog = true
                    }) { Text(stringResource(R.string.set_city_change)) }
                }
            }

            SectionCard(title = stringResource(R.string.set_about)) {
                Text(
                    text = stringResource(R.string.about_body, APP_VERSION),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showCityDialog) {
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text(stringResource(R.string.set_city_dialog_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    OutlinedButton(
                        onClick = {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.ob_use_location)) }
                    val err = cityError
                    if (err != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    for (city in Cities.all) {
                        CityRow(
                            city = city,
                            selected = !usingLoc && cityId == city.id,
                            onClick = {
                                prefs.useCity(city)
                                showCityDialog = false
                                AdhanScheduler.scheduleAll(context, prefs)
                                onChange()
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }
}
