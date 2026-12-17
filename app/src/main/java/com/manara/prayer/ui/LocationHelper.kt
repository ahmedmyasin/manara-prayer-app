package com.manara.prayer.ui

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import android.os.Build

/**
 * Returns the last known location if available, otherwise asks for a single fresh fix (API 30+).
 */
@SuppressLint("MissingPermission")
fun fetchLocation(
    context: Context,
    onResult: (Double, Double) -> Unit,
    onError: () -> Unit
) {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (lm == null) {
        onError()
        return
    }
    try {
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        for (p in providers) {
            if (lm.isProviderEnabled(p)) {
                val loc = lm.getLastKnownLocation(p)
                if (loc != null) {
                    onResult(loc.latitude, loc.longitude)
                    return
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val provider = when {
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                else -> null
            }
            if (provider != null) {
                lm.getCurrentLocation(provider, null, context.mainExecutor) { loc ->
                    if (loc != null) onResult(loc.latitude, loc.longitude) else onError()
                }
                return
            }
        }
        onError()
    } catch (e: SecurityException) {
        onError()
    }
}
