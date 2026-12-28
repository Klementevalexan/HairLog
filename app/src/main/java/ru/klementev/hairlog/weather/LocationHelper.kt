package ru.klementev.hairlog.weather

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import ru.klementev.hairlog.ui.HOUR_MILLIS
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Получает приблизительные координаты для прогноза погоды без Google Play Services. */
object LocationHelper {

    private const val PREFS = "weather"
    private const val KEY_LAT = "lat"
    private const val KEY_LON = "lon"
    private const val FRESH_LOCATION_MILLIS = 3 * HOUR_MILLIS

    @SuppressLint("MissingPermission")
    fun getLocation(context: Context): Pair<Double, Double>? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

        if (manager != null) {
            val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            val candidates = providers.mapNotNull { provider ->
                try {
                    if (!manager.isProviderEnabled(provider)) null
                    else manager.getLastKnownLocation(provider)
                } catch (e: Exception) {
                    null
                }
            }
            var best = candidates.maxByOrNull { it.time }
            if (best == null || System.currentTimeMillis() - best.time > FRESH_LOCATION_MILLIS) {
                val provider = when {
                    best != null && manager.isProviderEnabled(best.provider ?: "") -> best.provider
                    else -> providers.firstOrNull { manager.isProviderEnabled(it) }
                }
                if (provider != null) {
                    val fresh = requestSingle(manager, provider)
                    if (fresh != null && (best == null || fresh.time >= best.time)) best = fresh
                }
            }
            if (best != null) {
                prefs.edit()
                    .putString(KEY_LAT, best.latitude.toString())
                    .putString(KEY_LON, best.longitude.toString())
                    .apply()
                return best.latitude to best.longitude
            }
        }

        val lat = prefs.getString(KEY_LAT, null)?.toDoubleOrNull()
        val lon = prefs.getString(KEY_LON, null)?.toDoubleOrNull()
        return if (lat != null && lon != null) lat to lon else null
    }

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    private fun requestSingle(manager: LocationManager, provider: String): Location? {
        val latch = CountDownLatch(1)
        val holder = arrayOfNulls<Location>(1)
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                holder[0] = location
                latch.countDown()
            }

            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

            override fun onProviderEnabled(provider: String) {}

            override fun onProviderDisabled(provider: String) {}

            override fun onLocationChanged(locations: MutableList<Location>) {
                if (locations.isNotEmpty()) onLocationChanged(locations.last())
            }
        }
        return try {
            manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            latch.await(8, TimeUnit.SECONDS)
            holder[0]
        } catch (e: Exception) {
            null
        } finally {
            try {
                manager.removeUpdates(listener)
            } catch (e: Exception) {
                // Игнорируем: подписка могла не успеть оформиться.
            }
        }
    }
}
