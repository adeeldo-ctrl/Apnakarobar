package com.apnakarobar.data

import android.content.Context
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sin

/** User-triggered offline downloads, capped below OpenFreeMap public limits. */
object OfflineMapDownloader {
    private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
    private const val MAX_ESTIMATED_TILES = 2_500L
    private const val MAX_COMPLETED_TILES = 2_700L
    private const val MAX_BYTES = 45L * 1024L * 1024L
    private const val MIN_ZOOM = 10

    fun start(context: Context, bounds: LatLngBounds, onProgress: (String) -> Unit, onFinished: (String) -> Unit) {
        val maxZoom = (14 downTo MIN_ZOOM).firstOrNull { estimateTileCount(bounds, MIN_ZOOM, it) <= MAX_ESTIMATED_TILES }
        if (maxZoom == null) {
            onFinished("Yeh area bara hai. Map ko zoom in karke chhota area select karein.")
            return
        }
        val estimate = estimateTileCount(bounds, MIN_ZOOM, maxZoom)
        onProgress("Offline map download tayyar ho raha hai: taqreeban $estimate tiles, zoom $MIN_ZOOM–$maxZoom.")
        val manager = OfflineManager.getInstance(context.applicationContext)
        val definition = OfflineTilePyramidRegionDefinition(STYLE_URL, bounds, MIN_ZOOM.toDouble(), maxZoom.toDouble(), 1.0f)
        manager.createOfflineRegion(definition, "Apna Karobar - Saved map area".toByteArray(Charsets.UTF_8),
            object : OfflineManager.CreateOfflineRegionCallback {
                override fun onCreate(offlineRegion: OfflineRegion) {
                    offlineRegion.setObserver(object : OfflineRegion.OfflineRegionObserver {
                        override fun onStatusChanged(status: OfflineRegionStatus) {
                            val sizeMb = status.completedResourceSize / (1024.0 * 1024.0)
                            if (status.completedTileCount > MAX_COMPLETED_TILES || status.completedResourceSize > MAX_BYTES) {
                                offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                onFinished("Safety limit par download rok diya. Download hua map hissa phone mein available hai.")
                                return
                            }
                            if (status.isComplete) {
                                offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                onFinished("Offline map save ho gaya: ${status.completedTileCount} tiles, %.1f MB.".format(sizeMb))
                            } else {
                                val total = if (status.isRequiredResourceCountPrecise) status.requiredResourceCount else 0L
                                val progress = if (total > 0) " (${status.completedResourceCount}/$total resources)" else ""
                                onProgress("Offline map: ${status.completedTileCount} tiles, %.1f MB$progress".format(sizeMb))
                            }
                        }
                        override fun onError(error: OfflineRegionError) {
                            offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                            onFinished("Map download mein masla aaya: $error")
                        }
                        override fun mapboxTileCountLimitExceeded(limit: Long) {
                            offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                            onFinished("Offline tile limit $limit par download rok diya gaya.")
                        }
                    })
                    offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
                }
                override fun onError(error: String) { onFinished("Offline map start nahi ho saka: $error") }
            })
    }

    private fun estimateTileCount(bounds: LatLngBounds, minZoom: Int, maxZoom: Int): Long {
        val north = bounds.northEast.latitude
        val south = bounds.southWest.latitude
        val east = bounds.northEast.longitude
        val west = bounds.southWest.longitude
        var total = 0L
        for (zoom in minZoom..maxZoom) {
            val dimension = 1 shl zoom
            val x1 = tileX(west, dimension).coerceIn(0, dimension - 1)
            val x2 = tileX(east, dimension).coerceIn(0, dimension - 1)
            val y1 = tileY(north, dimension).coerceIn(0, dimension - 1)
            val y2 = tileY(south, dimension).coerceIn(0, dimension - 1)
            total += (kotlin.math.abs(x2 - x1) + 1L) * (kotlin.math.abs(y2 - y1) + 1L)
        }
        return total
    }

    private fun tileX(longitude: Double, dimension: Int) = floor((longitude + 180.0) / 360.0 * dimension).toInt()
    private fun tileY(latitude: Double, dimension: Int): Int {
        val radians = Math.toRadians(latitude.coerceIn(-85.05112878, 85.05112878))
        val mercator = ln((1.0 + sin(radians)) / cos(radians))
        return floor((1.0 - mercator / PI) / 2.0 * dimension).toInt()
    }
}
