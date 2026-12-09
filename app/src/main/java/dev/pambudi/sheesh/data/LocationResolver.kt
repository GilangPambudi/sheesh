package dev.pambudi.sheesh.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class ResolvedLocation(
    val lat: Double,
    val lng: Double,
    val cityName: String,
)

class LocationResolver(private val context: Context) {
    fun hasCoarsePermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun resolveCoarseLocation(forceFresh: Boolean = false): ResolvedLocation? {
        if (!hasCoarsePermission()) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val cached = getBestLastKnown(manager)
        val location = if (!forceFresh && cached != null && isFreshEnough(cached)) {
            cached
        } else {
            requestSingleCoarseFix(manager) ?: cached
        } ?: return null
        val city = resolveCityName(location.latitude, location.longitude)
        return ResolvedLocation(
            lat = location.latitude,
            lng = location.longitude,
            cityName = city,
        )
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnown(manager: LocationManager): Location? {
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        return providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    private fun isFreshEnough(location: Location): Boolean =
        (System.currentTimeMillis() - location.time) < FRESH_CACHE_MILLIS

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleCoarseFix(manager: LocationManager): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val provider = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                manager.allProviders.contains(LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> return null
        }
        return withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                runCatching {
                    manager.getCurrentLocation(
                        provider,
                        signal,
                        context.mainExecutor,
                    ) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }

    private suspend fun resolveCityName(lat: Double, lng: Double): String = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext formatCoords(lat, lng)
        val geocoder = Geocoder(context, Locale.Builder().setLanguage("id").setRegion("ID").build())
        val address = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(GEOCODE_TIMEOUT_MS) {
                    suspendCancellableCoroutine<Address?> { cont ->
                        geocoder.getFromLocation(lat, lng, 1) { list ->
                            if (cont.isActive) cont.resume(list.firstOrNull())
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
            }
        }.getOrNull()
        val label = address?.subAdminArea?.takeIf { it.isNotBlank() }
            ?: address?.locality?.takeIf { it.isNotBlank() }
            ?: address?.adminArea?.takeIf { it.isNotBlank() }
        label ?: formatCoords(lat, lng)
    }

    private fun formatCoords(lat: Double, lng: Double): String =
        String.format(Locale.US, "%.2f, %.2f", lat, lng)

    companion object {
        private const val FRESH_CACHE_MILLIS = 6L * 60L * 60L * 1000L
        private const val LOCATION_TIMEOUT_MS = 8_000L
        private const val GEOCODE_TIMEOUT_MS = 4_000L

        fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
            val out = FloatArray(1)
            Location.distanceBetween(lat1, lng1, lat2, lng2, out)
            return out[0]
        }
    }
}
