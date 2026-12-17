package com.manara.prayer

import android.content.Context
import android.content.SharedPreferences
import com.manara.prayer.data.City
import java.time.LocalDate

/**
 * Tiny wrapper over SharedPreferences. Every setting is stored locally on the device only.
 */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("manara_prefs", Context.MODE_PRIVATE)

    val onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)

    fun setOnboarded(value: Boolean) {
        sp.edit().putBoolean("onboarded", value).apply()
    }

    var cityId: String
        get() = sp.getString("city_id", "cairo") ?: "cairo"
        set(value) { sp.edit().putString("city_id", value).apply() }

    var cityLabel: String
        get() = sp.getString("city_label", "") ?: ""
        set(value) { sp.edit().putString("city_label", value).apply() }

    var latitude: Float
        get() = sp.getFloat("lat", 30.0444f)
        set(value) { sp.edit().putFloat("lat", value).apply() }

    var longitude: Float
        get() = sp.getFloat("lng", 31.2357f)
        set(value) { sp.edit().putFloat("lng", value).apply() }

    var usingLocation: Boolean
        get() = sp.getBoolean("using_location", false)
        set(value) { sp.edit().putBoolean("using_location", value).apply() }

    var method: String
        get() = sp.getString("method", "egyptian") ?: "egyptian"
        set(value) { sp.edit().putString("method", value).apply() }

    var madhab: String
        get() = sp.getString("madhab", "shafi") ?: "shafi"
        set(value) { sp.edit().putString("madhab", value).apply() }

    var hour24: Boolean
        get() = sp.getBoolean("hour24", false)
        set(value) { sp.edit().putBoolean("hour24", value).apply() }

    var arabicDigits: Boolean
        get() = sp.getBoolean("arabic_digits", true)
        set(value) { sp.edit().putBoolean("arabic_digits", value).apply() }

    var darkMode: String
        get() = sp.getString("dark_mode", "system") ?: "system"
        set(value) { sp.edit().putString("dark_mode", value).apply() }

    var notificationsEnabled: Boolean
        get() = sp.getBoolean("notif_enabled", true)
        set(value) { sp.edit().putBoolean("notif_enabled", value).apply() }

    var preReminderMinutes: Int
        get() = sp.getInt("pre_minutes", 10)
        set(value) { sp.edit().putInt("pre_minutes", value.coerceIn(0, 60)).apply() }

    fun soundFor(key: String): Boolean = sp.getBoolean("sound_$key", true)

    fun setSoundFor(key: String, value: Boolean) {
        sp.edit().putBoolean("sound_$key", value).apply()
    }

    fun offsetFor(key: String): Int = sp.getInt("offset_$key", 0)

    fun setOffsetFor(key: String, value: Int) {
        sp.edit().putInt("offset_$key", value.coerceIn(-30, 30)).apply()
    }

    fun isDone(date: LocalDate, key: String): Boolean =
        sp.getBoolean("done_${date}_$key", false)

    fun setDone(date: LocalDate, key: String, value: Boolean) {
        sp.edit().putBoolean("done_${date}_$key", value).apply()
    }

    fun useCity(city: City) {
        sp.edit()
            .putString("city_id", city.id)
            .putString("city_label", city.name)
            .putFloat("lat", city.lat.toFloat())
            .putFloat("lng", city.lng.toFloat())
            .putBoolean("using_location", false)
            .apply()
    }

    fun useLocation(lat: Double, lng: Double, label: String) {
        sp.edit()
            .putString("city_id", "custom")
            .putString("city_label", label)
            .putFloat("lat", lat.toFloat())
            .putFloat("lng", lng.toFloat())
            .putBoolean("using_location", true)
            .apply()
    }
}
