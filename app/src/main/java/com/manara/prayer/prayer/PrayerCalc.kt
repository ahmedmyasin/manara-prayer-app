package com.manara.prayer.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.Qibla
import com.batoulapps.adhan.data.DateComponents
import com.manara.prayer.Prefs
import java.time.LocalDate

/** Absolute epoch-millis times for one local day. */
data class DayTimes(
    val fajr: Long,
    val sunrise: Long,
    val dhuhr: Long,
    val asr: Long,
    val maghrib: Long,
    val isha: Long,
    val midnight: Long,
    val lastThird: Long
) {
    fun timeFor(key: PrayerKey): Long = when (key) {
        PrayerKey.FAJR -> fajr
        PrayerKey.DHUHR -> dhuhr
        PrayerKey.ASR -> asr
        PrayerKey.MAGHRIB -> maghrib
        PrayerKey.ISHA -> isha
    }
}

object PrayerCalc {
    val PRAYERS: List<PrayerKey> =
        listOf(PrayerKey.FAJR, PrayerKey.DHUHR, PrayerKey.ASR, PrayerKey.MAGHRIB, PrayerKey.ISHA)

    fun parameters(prefs: Prefs): CalculationParameters {
        val p: CalculationParameters = when (prefs.method) {
            "umm_al_qura" -> CalculationMethod.UMM_AL_QURA.getParameters()
            "mwl" -> CalculationMethod.MUSLIM_WORLD_LEAGUE.getParameters()
            "isna" -> CalculationMethod.NORTH_AMERICA.getParameters()
            "karachi" -> CalculationMethod.KARACHI.getParameters()
            // Diyanet (Turkey): fajr 18 degrees, isha 17 degrees.
            "diyanet" -> CalculationParameters(18.0, 17.0, CalculationMethod.OTHER)
            // Morocco (Ministry of Habous): fajr 19 degrees, isha 17 degrees.
            "morocco" -> CalculationParameters(19.0, 17.0, CalculationMethod.OTHER)
            else -> CalculationMethod.EGYPTIAN.getParameters()
        }
        p.madhab = if (prefs.madhab == "hanafi") Madhab.HANAFI else Madhab.SHAFI
        p.adjustments.fajr = prefs.offsetFor("fajr")
        p.adjustments.dhuhr = prefs.offsetFor("dhuhr")
        p.adjustments.asr = prefs.offsetFor("asr")
        p.adjustments.maghrib = prefs.offsetFor("maghrib")
        p.adjustments.isha = prefs.offsetFor("isha")
        return p
    }

    private fun rawTimes(coords: Coordinates, params: CalculationParameters, date: LocalDate): DayTimes? {
        val pt = PrayerTimes(coords, DateComponents(date.year, date.monthValue, date.dayOfMonth), params)
        val fajr = pt.fajr ?: return null
        val sunrise = pt.sunrise ?: return null
        val dhuhr = pt.dhuhr ?: return null
        val asr = pt.asr ?: return null
        val maghrib = pt.maghrib ?: return null
        val isha = pt.isha ?: return null
        return DayTimes(
            fajr = fajr.time,
            sunrise = sunrise.time,
            dhuhr = dhuhr.time,
            asr = asr.time,
            maghrib = maghrib.time,
            isha = isha.time,
            midnight = maghrib.time,
            lastThird = maghrib.time
        )
    }

    fun times(prefs: Prefs, date: LocalDate): DayTimes? {
        val coords = Coordinates(prefs.latitude.toDouble(), prefs.longitude.toDouble())
        val params = parameters(prefs)
        val today = rawTimes(coords, params, date) ?: return null
        val tomorrowFajr = rawTimes(coords, params, date.plusDays(1))?.fajr ?: today.fajr
        val night = (tomorrowFajr - today.maghrib).coerceAtLeast(0L)
        return today.copy(
            midnight = today.maghrib + night / 2,
            lastThird = today.maghrib + (night * 2) / 3
        )
    }

    fun qiblaDirection(lat: Double, lng: Double): Double = Qibla(Coordinates(lat, lng)).direction
}
