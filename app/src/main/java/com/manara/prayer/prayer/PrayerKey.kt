package com.manara.prayer.prayer

import com.manara.prayer.R

enum class PrayerKey(val prefKey: String, val nameRes: Int) {
    FAJR("fajr", R.string.prayer_fajr),
    DHUHR("dhuhr", R.string.prayer_dhuhr),
    ASR("asr", R.string.prayer_asr),
    MAGHRIB("maghrib", R.string.prayer_maghrib),
    ISHA("isha", R.string.prayer_isha);

    companion object {
        fun fromPrefKey(key: String): PrayerKey? = values().firstOrNull { it.prefKey == key }
    }
}
