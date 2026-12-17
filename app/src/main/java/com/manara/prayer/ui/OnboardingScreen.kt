package com.manara.prayer.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.manara.prayer.Prefs
import com.manara.prayer.R
import com.manara.prayer.data.Cities
import com.manara.prayer.notify.AdhanScheduler
import com.manara.prayer.notify.Notifications
import com.manara.prayer.prayer.Methods
import com.manara.prayer.prayer.PrayerKey

@Composable
fun OnboardingScreen(prefs: Prefs, refresh: Int, onChange: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    var step by rememberSaveable { mutableStateOf(0) }
    val totalSteps = 5

    var notifGranted by remember { mutableStateOf(Notifications.hasNotifPermission(context)) }
    var exactGranted by remember { mutableStateOf(AdhanScheduler.canScheduleExact(context)) }
    var testRequested by remember { mutableStateOf(false) }
    var testShown by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf<String?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
        if (granted && testRequested) {
            testRequested = false
            Notifications.showTest(context, prefs, PrayerKey.DHUHR.prefKey)
            testShown = true
        }
        onChange()
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!granted) {
            locationMessage = context.getString(R.string.ob_location_denied)
        } else {
            locationMessage = null
            fetchLocation(
                context = context,
                onResult = { lat, lng ->
                    prefs.useLocation(lat, lng, context.getString(R.string.location_my))
                    locationMessage = null
                    onChange()
                },
                onError = { locationMessage = context.getString(R.string.ob_location_unknown) }
            )
        }
    }

    val requestNotif: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 33) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings(context)
        }
    }

    val runTest: () -> Unit = {
        if (Notifications.hasNotifPermission(context)) {
            Notifications.showTest(context, prefs, PrayerKey.DHUHR.prefKey)
            testShown = true
        } else if (Build.VERSION.SDK_INT >= 33) {
            testRequested = true
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            requestNotif()
        }
    }

    val goNext: () -> Unit = {
        if (step < totalSteps - 1) {
            notifGranted = Notifications.hasNotifPermission(context)
            exactGranted = AdhanScheduler.canScheduleExact(context)
            step += 1
        } else {
            prefs.setOnboarded(true)
            Notifications.ensureChannels(context, prefs)
            AdhanScheduler.scheduleAll(context, prefs)
            onDone()
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(R.string.ob_step, step + 1, totalSteps),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (step + 1).toFloat() / totalSteps.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                when (step) {
                    0 -> StepWelcome()
                    1 -> StepCity(
                        prefs = prefs,
                        refresh = refresh,
                        locationMessage = locationMessage,
                        onChange = onChange,
                        onUseLocation = {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    )
                    2 -> StepMethod(prefs = prefs, refresh = refresh, onChange = onChange)
                    3 -> StepNotifications(
                        prefs = prefs,
                        refresh = refresh,
                        onChange = onChange,
                        notifGranted = notifGranted,
                        exactGranted = exactGranted,
                        testShown = testShown,
                        onRequestNotif = requestNotif,
                        onOpenExact = { openExactAlarmSettings(context) },
                        onTest = runTest
                    )
                    else -> StepReady(prefs = prefs, refresh = refresh)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = {
                            if (step > 0) step -= 1
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.ob_back)) }
                    Spacer(Modifier.width(12.dp))
                }
                Button(onClick = goNext, modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(
                            if (step < totalSteps - 1) R.string.ob_next else R.string.ob_finish
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun StepWelcome() {
    Spacer(Modifier.height(24.dp))
    Text(
        text = stringResource(R.string.ob_welcome_title),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.ob_welcome_sub),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun StepCity(
    prefs: Prefs,
    refresh: Int,
    locationMessage: String?,
    onChange: () -> Unit,
    onUseLocation: () -> Unit
) {
    val selectedId = remember(refresh) { prefs.cityId }
    val usingLoc = remember(refresh) { prefs.usingLocation }
    val label = remember(refresh) { prefs.cityLabel }
    val myLocText = stringResource(R.string.location_my)
    val useLocText = stringResource(R.string.ob_use_location)
    val buttonText = if (usingLoc) {
        if (label.isEmpty()) myLocText else label
    } else {
        useLocText
    }

    Text(
        text = stringResource(R.string.ob_city_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.ob_city_sub),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    OutlinedButton(onClick = onUseLocation, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.LocationOn, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text(buttonText)
    }
    if (locationMessage != null) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = locationMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
    Spacer(Modifier.height(8.dp))
    for (city in Cities.all) {
        CityRow(
            city = city,
            selected = !usingLoc && selectedId == city.id,
            onClick = {
                prefs.useCity(city)
                onChange()
            }
        )
    }
}

@Composable
private fun StepMethod(prefs: Prefs, refresh: Int, onChange: () -> Unit) {
    val methodKey = remember(refresh) { prefs.method }
    val madhabKey = remember(refresh) { prefs.madhab }

    Text(
        text = stringResource(R.string.ob_method_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.ob_method_sub),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    for (m in Methods.all) {
        RadioRow(
            title = stringResource(m.nameRes),
            subtitle = stringResource(m.descRes),
            selected = methodKey == m.key,
            onClick = {
                prefs.method = m.key
                onChange()
            }
        )
    }
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.madhab_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
    RadioRow(
        title = stringResource(R.string.madhab_shafi),
        subtitle = stringResource(R.string.madhab_shafi_desc),
        selected = madhabKey == "shafi",
        onClick = {
            prefs.madhab = "shafi"
            onChange()
        }
    )
    RadioRow(
        title = stringResource(R.string.madhab_hanafi),
        subtitle = stringResource(R.string.madhab_hanafi_desc),
        selected = madhabKey == "hanafi",
        onClick = {
            prefs.madhab = "hanafi"
            onChange()
        }
    )
}

@Composable
private fun StepNotifications(
    prefs: Prefs,
    refresh: Int,
    onChange: () -> Unit,
    notifGranted: Boolean,
    exactGranted: Boolean,
    testShown: Boolean,
    onRequestNotif: () -> Unit,
    onOpenExact: () -> Unit,
    onTest: () -> Unit
) {
    val arabicDigits = remember(refresh) { prefs.arabicDigits }
    val preMinutes = remember(refresh) { prefs.preReminderMinutes }

    Text(
        text = stringResource(R.string.ob_notif_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.ob_notif_sub),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    SectionCard(title = stringResource(R.string.ob_notif_title)) {
        if (notifGranted) {
            Text(
                text = stringResource(R.string.ob_notifications_on),
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Button(onClick = onRequestNotif, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.ob_notifications_off))
            }
        }
        Spacer(Modifier.height(8.dp))
        if (exactGranted) {
            Text(
                text = stringResource(R.string.ob_exact_on),
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Text(
                text = stringResource(R.string.ob_exact_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Button(onClick = onOpenExact, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.ob_exact_off))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.ob_pre_label),
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(Modifier.height(6.dp))
        PreReminderChooser(
            current = preMinutes,
            arabicDigits = arabicDigits,
            onPick = {
                prefs.preReminderMinutes = it
                onChange()
            }
        )
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onTest, modifier = Modifier.fillMaxWidth()) {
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
}

@Composable
private fun StepReady(prefs: Prefs, refresh: Int) {
    val arabicDigits = remember(refresh) { prefs.arabicDigits }
    val usingLoc = remember(refresh) { prefs.usingLocation }
    val label = remember(refresh) { prefs.cityLabel }
    val city = remember(refresh) { Cities.byId(prefs.cityId) }
    val methodKey = remember(refresh) { prefs.method }
    val madhabKey = remember(refresh) { prefs.madhab }
    val preMinutes = remember(refresh) { prefs.preReminderMinutes }
    val myLocText = stringResource(R.string.location_my)
    val cityName = if (usingLoc) {
        if (label.isEmpty()) myLocText else label
    } else {
        city.name
    }
    val methodName = stringResource(Methods.byKey(methodKey).nameRes)
    val madhabName = if (madhabKey == "hanafi") {
        stringResource(R.string.madhab_hanafi)
    } else {
        stringResource(R.string.madhab_shafi)
    }
    val preText = if (preMinutes == 0) {
        stringResource(R.string.pre_none)
    } else {
        stringResource(R.string.pre_minutes, localizeDigits(preMinutes.toString(), arabicDigits))
    }

    Text(
        text = stringResource(R.string.ob_ready_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = stringResource(R.string.ob_ready_sub),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    SectionCard(title = stringResource(R.string.ob_ready_title)) {
        InfoRow(label = stringResource(R.string.ob_summary_city), value = cityName)
        InfoRow(label = stringResource(R.string.ob_summary_method), value = methodName)
        InfoRow(label = stringResource(R.string.ob_summary_madhab), value = madhabName)
        InfoRow(label = stringResource(R.string.ob_summary_pre), value = preText)
    }
}
