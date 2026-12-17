package com.manara.prayer.ui

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

private val HIJRI_MONTHS = arrayOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
    "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
)

fun toArabicDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        if (ch in '0'..'9') sb.append(('٠' + (ch - '0'))) else sb.append(ch)
    }
    return sb.toString()
}

fun localizeDigits(input: String, arabic: Boolean): String =
    if (arabic) toArabicDigits(input) else input

fun signedNumber(value: Int, arabic: Boolean): String {
    val num = localizeDigits(abs(value).toString(), arabic)
    return when {
        value > 0 -> "+$num"
        value < 0 -> "−$num"
        else -> localizeDigits("0", arabic)
    }
}

/** Formats an epoch-millis timestamp in the device time zone. */
fun formatTime(epochMs: Long, hour24: Boolean, arabicDigits: Boolean): String {
    val cal = Calendar.getInstance()
    cal.timeInMillis = epochMs
    val h = cal.get(Calendar.HOUR_OF_DAY)
    val m = cal.get(Calendar.MINUTE)
    val base: String = if (hour24) {
        String.format(Locale.US, "%02d:%02d", h, m)
    } else {
        val h12 = if (h % 12 == 0) 12 else h % 12
        val suffix = if (h < 12) "ص" else "م"
        String.format(Locale.US, "%d:%02d %s", h12, m, suffix)
    }
    return localizeDigits(base, arabicDigits)
}

fun formatCountdown(millis: Long, arabicDigits: Boolean): String {
    val total = if (millis < 0) 0L else millis / 1000L
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    val text = if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
    return localizeDigits(text, arabicDigits)
}

fun hijriDateText(date: LocalDate, arabicDigits: Boolean): String {
    return try {
        val hd = HijrahDate.from(date)
        val day = hd.get(ChronoField.DAY_OF_MONTH).toInt()
        val month = hd.get(ChronoField.MONTH_OF_YEAR).toInt()
        val year = hd.get(ChronoField.YEAR).toInt()
        val monthName = HIJRI_MONTHS[(month - 1).coerceIn(0, 11)]
        localizeDigits("$day $monthName $year هـ", arabicDigits)
    } catch (e: Exception) {
        ""
    }
}
