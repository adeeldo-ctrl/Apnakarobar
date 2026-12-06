package com.apnakarobar.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import org.maplibre.android.geometry.LatLng
import kotlin.math.*

/** GPS-only tracker: does not depend on mobile data or the network location provider. */
class NavigationLocationTracker(
    private val context: Context,
    private val onLocation: (Location) -> Unit,
    private val onError: (String) -> Unit
) {
    private val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var listener: LocationListener? = null

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine) {
            onError("Navigation ke liye Precise location permission zaroori hai.")
            return false
        }
        if (!runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
            onError("Phone settings mein Location/GPS on karein.")
            return false
        }
        val gpsListener = object : LocationListener {
            override fun onLocationChanged(location: Location) = onLocation(location)
        }
        listener = gpsListener
        return runCatching {
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 2f, gpsListener, Looper.getMainLooper())
            true
        }.getOrElse {
            listener = null
            onError("GPS tracking start nahi hui: ${it.message ?: "GPS error"}")
            false
        }
    }

    fun stop() {
        listener?.let { runCatching { manager.removeUpdates(it) } }
        listener = null
    }
}

data class NavigationProgress(
    val routeIndex: Int,
    val offRouteMeters: Double,
    val remainingMeters: Double,
    val distanceToManeuverMeters: Double,
    val instruction: String,
    val arrived: Boolean
)

object NavigationEngine {
    private data class Maneuver(val index: Int, val instruction: String)

    fun progress(points: List<LatLng>, location: LatLng, previousIndex: Int = 0): NavigationProgress? {
        if (points.size < 2) return null
        val start = (previousIndex - 8).coerceAtLeast(0)
        val nearestIndex = (start until points.size).minByOrNull { distance(location, points[it]) } ?: 0
        val offRoute = distance(location, points[nearestIndex])
        val maneuvers = buildManeuvers(points)
        val next = maneuvers.firstOrNull { it.index > nearestIndex + 2 }
        val remaining = pathDistance(points, nearestIndex, points.lastIndex)
        if (remaining < 22.0) {
            return NavigationProgress(nearestIndex, offRoute, remaining, 0.0, "Aap manzil par pohanch gaye", true)
        }
        val nextDistance = next?.let { pathDistance(points, nearestIndex, it.index) } ?: remaining
        val instruction = when {
            next == null -> "Seedha chalte rahein"
            nextDistance < 35.0 -> next.instruction
            else -> "${formatDistance(nextDistance)} baad ${next.instruction.lowercase()}"
        }
        return NavigationProgress(nearestIndex, offRoute, remaining, nextDistance, instruction, false)
    }

    fun formatDistance(meters: Double): String =
        if (meters >= 1000.0) String.format(java.util.Locale.US, "%.1f km", meters / 1000.0)
        else "${meters.roundToInt().coerceAtLeast(0)} m"

    fun etaMinutes(meters: Double): Int = ceil(meters / 8.33 / 60.0).toInt().coerceAtLeast(1)

    private fun buildManeuvers(points: List<LatLng>): List<Maneuver> {
        if (points.size < 3) return emptyList()
        val result = mutableListOf<Maneuver>()
        var lastTurnIndex = 0
        var traveled = 0.0
        for (i in 1 until points.lastIndex) {
            traveled += distance(points[i - 1], points[i])
            if (i - lastTurnIndex < 2 || traveled < 45.0) continue
            val incoming = bearing(points[i - 1], points[i])
            val outgoing = bearing(points[i], points[i + 1])
            val delta = ((outgoing - incoming + 540.0) % 360.0) - 180.0
            if (abs(delta) >= 42.0) {
                val turn = when {
                    abs(delta) >= 145.0 -> "U-turn lein"
                    delta > 0 -> "right turn lein"
                    else -> "left turn lein"
                }
                result.add(Maneuver(i, turn))
                lastTurnIndex = i
                traveled = 0.0
            }
        }
        return result
    }

    private fun pathDistance(points: List<LatLng>, from: Int, to: Int): Double {
        if (to <= from) return 0.0
        var total = 0.0
        for (i in from until to) total += distance(points[i], points[i + 1])
        return total
    }

    private fun distance(a: LatLng, b: LatLng): Double {
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val dLat = lat2 - lat1
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        return 6371000.0 * 2.0 * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    private fun bearing(a: LatLng, b: LatLng): Double {
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }
}
