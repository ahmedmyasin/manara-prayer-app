package com.manara.prayer.ui

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.manara.prayer.Prefs
import com.manara.prayer.R
import com.manara.prayer.data.Cities
import com.manara.prayer.prayer.PrayerCalc
import kotlin.math.roundToInt

@Composable
fun QiblaScreen(
    prefs: Prefs,
    refresh: Int,
    onOpenHome: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val lat = remember(refresh) { prefs.latitude }
    val lng = remember(refresh) { prefs.longitude }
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

    val qibla = remember(lat, lng) {
        PrayerCalc.qiblaDirection(lat.toDouble(), lng.toDouble()).toFloat()
    }
    val declination = remember(lat, lng) {
        GeomagneticField(lat, lng, 50f, System.currentTimeMillis()).declination
    }
    val qiblaDegreesText = remember(qibla, arabicDigits) {
        localizeDigits(qibla.roundToInt().toString(), arabicDigits)
    }

    var azimuth by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }
    var accuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (sm == null) {
            hasSensor = false
            onDispose { }
        } else {
            val rotationSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            val accelSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val magSensor = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            val rotationMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            var accelValues: FloatArray? = null
            var magValues: FloatArray? = null

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        }
                        Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_MAGNETIC_FIELD -> {
                            if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                                accelValues = event.values.clone()
                            } else {
                                magValues = event.values.clone()
                            }
                            if (rotationSensor == null) {
                                val a = accelValues
                                val m = magValues
                                if (a != null && m != null &&
                                    SensorManager.getRotationMatrix(rotationMatrix, null, a, m)
                                ) {
                                    SensorManager.getOrientation(rotationMatrix, orientation)
                                    azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
                                }
                            }
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracyValue: Int) {
                    accuracy = accuracyValue
                }
            }

            var registered = false
            if (rotationSensor != null) {
                registered = sm.registerListener(
                    listener, rotationSensor, SensorManager.SENSOR_DELAY_UI
                )
            }
            if (!registered && accelSensor != null && magSensor != null) {
                val r1 = sm.registerListener(
                    listener, accelSensor, SensorManager.SENSOR_DELAY_UI
                )
                val r2 = sm.registerListener(
                    listener, magSensor, SensorManager.SENSOR_DELAY_UI
                )
                registered = r1 && r2
            }
            hasSensor = registered
            onDispose { sm.unregisterListener(listener) }
        }
    }

    val trueAzimuth = azimuth + declination
    val needleRotation = qibla - trueAzimuth

    Scaffold(
        topBar = {
            ManaraTopBar(
                title = stringResource(R.string.qibla_title),
                subtitle = cityName
            )
        },
        bottomBar = {
            ManaraBottomBar(
                current = "qibla",
                onHome = onOpenHome,
                onQibla = {},
                onSettings = onOpenSettings
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.qibla_direction, qiblaDegreesText),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            if (hasSensor) {
                CompassRose(rotationDegrees = needleRotation)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.qibla_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
                    Spacer(Modifier.height(8.dp))
                    val warn = if (accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) {
                        stringResource(R.string.qibla_accuracy_unreliable)
                    } else {
                        stringResource(R.string.qibla_accuracy_low)
                    }
                    Text(
                        text = warn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.qibla_calibration),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = stringResource(R.string.qibla_no_sensor, qiblaDegreesText),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun CompassRose(rotationDegrees: Float) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val ring = MaterialTheme.colorScheme.outline
    val face = MaterialTheme.colorScheme.surfaceVariant

    Canvas(modifier = Modifier.size(280.dp)) {
        val c = center
        val r = size.minDimension / 2f

        drawCircle(color = face, radius = r, center = c)
        drawCircle(color = ring, radius = r, center = c, style = Stroke(width = 3.dp.toPx()))

        for (i in 0 until 72) {
            val angle = Math.toRadians(i * 5.0)
            val isMajor = i % 18 == 0
            val inner = when {
                isMajor -> r * 0.84f
                i % 6 == 0 -> r * 0.90f
                else -> r * 0.94f
            }
            val outer = r - 6.dp.toPx()
            val x1 = c.x + (Math.sin(angle) * inner).toFloat()
            val y1 = c.y - (Math.cos(angle) * inner).toFloat()
            val x2 = c.x + (Math.sin(angle) * outer).toFloat()
            val y2 = c.y - (Math.cos(angle) * outer).toFloat()
            drawLine(
                color = if (isMajor) primary else ring,
                start = Offset(x1, y1),
                end = Offset(x2, y2),
                strokeWidth = if (isMajor) 3.dp.toPx() else 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        rotate(degrees = rotationDegrees, pivot = c) {
            val tip = Offset(c.x, c.y - r * 0.70f)
            val tail = Offset(c.x, c.y + r * 0.45f)
            drawLine(
                color = primary,
                start = tail,
                end = tip,
                strokeWidth = 8.dp.toPx(),
                cap = StrokeCap.Round
            )
            val headHalf = 15.dp.toPx()
            val headLen = 32.dp.toPx()
            val head = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(tip.x - headHalf, tip.y + headLen)
                lineTo(tip.x + headHalf, tip.y + headLen)
                close()
            }
            drawPath(head, color = primary)
            drawCircle(
                color = gold,
                radius = 11.dp.toPx(),
                center = Offset(c.x, c.y - r * 0.86f)
            )
        }

        drawCircle(color = primary, radius = 9.dp.toPx(), center = c)
    }
}
