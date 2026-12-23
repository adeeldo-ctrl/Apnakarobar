package com.apnakarobar.reactnative

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.widget.FrameLayout
import com.apnakarobar.data.OfflineMapDownloader
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.Arguments
import com.facebook.react.uimanager.events.RCTEventEmitter
import com.facebook.react.uimanager.SimpleViewManager
import com.facebook.react.uimanager.ThemedReactContext
import com.facebook.react.uimanager.annotations.ReactProp
import org.maplibre.android.MapLibre
import org.maplibre.android.WellKnownTileServer
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textOffset
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point as GeoJsonPoint

/** MapLibre-backed React Native view. Shop data is passed from the on-device SQLite bridge. */
class ApnaKarobarMapView(context: Context) : FrameLayout(context) {
    private val mapView: MapView
    private var mapStyle: Style? = null
    private var nativeMap: MapLibreMap? = null
    private var pendingCenter: LatLng? = null
    private var shops: List<ShopPin> = emptyList()
    private var mapReady = false
    private var lastOfflineRequest = 0
    private val pressHandler = Handler(Looper.getMainLooper())
    private var pressStartX = 0f
    private var pressStartY = 0f
    private var longPressTriggered = false
    private var pendingPoint: LatLng? = null
    private val longPressRunnable = Runnable {
        val map = nativeMap ?: return@Runnable
        if (!mapReady) return@Runnable
        val point = map.projection.fromScreenLocation(PointF(pressStartX, pressStartY))
        pendingPoint = point
        (context as? ThemedReactContext)?.getJSModule(RCTEventEmitter::class.java)
            ?.receiveEvent(id, "topMapLongPress", Arguments.createMap().apply {
                putDouble("latitude", point.latitude)
                putDouble("longitude", point.longitude)
            })
        updatePendingPin()
        longPressTriggered = true
    }

    data class ShopPin(val name: String, val category: String, val latitude: Double, val longitude: Double)

    init {
        MapLibre.getInstance(context.applicationContext, "", WellKnownTileServer.MapLibre)
        mapView = MapView(context)
        addView(mapView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        mapView.onCreate(Bundle())
        mapView.onStart()
        mapView.onResume()
        mapView.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    pressStartX = event.x
                    pressStartY = event.y
                    longPressTriggered = false
                    pressHandler.removeCallbacks(longPressRunnable)
                    pressHandler.postDelayed(longPressRunnable, 3000L)
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - pressStartX
                    val dy = event.y - pressStartY
                    if (dx * dx + dy * dy > 24f * 24f) pressHandler.removeCallbacks(longPressRunnable)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> pressHandler.removeCallbacks(longPressRunnable)
            }
            false
        }
        mapView.getMapAsync { map ->
            nativeMap = map
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(24.8607, 67.0011)).zoom(11.0).build()
            map.setStyle("https://tiles.openfreemap.org/styles/liberty") { style ->
                mapStyle = style
                style.addSource(GeoJsonSource("ak-shops", FeatureCollection.fromFeatures(emptyList<Feature>())))
                style.addSource(GeoJsonSource("ak-pending", FeatureCollection.fromFeatures(emptyList<Feature>())))
                categoryIcons.forEach { (category, emoji) -> style.addImage("ak-shop-$category", createCategoryIcon(emoji)) }
                style.addLayer(SymbolLayer("ak-shop-points", "ak-shops").withProperties(
                    iconImage(Expression.get("icon")), iconAllowOverlap(true)
                ))
                style.addLayer(CircleLayer("ak-pending-dot", "ak-pending").withProperties(
                    circleColor("#E53935"), circleRadius(9f),
                    circleStrokeColor("#FFFFFF"), circleStrokeWidth(3f)
                ))
                style.addLayer(SymbolLayer("ak-shop-labels", "ak-shops").withProperties(
                    textField("{name}"), textSize(11f), textColor("#18352A"),
                    textOffset(arrayOf(0f, 1.4f))
                ))
                map.addOnMapClickListener { point ->
                    val payload = Arguments.createMap().apply {
                        putDouble("latitude", point.latitude)
                        putDouble("longitude", point.longitude)
                    }
                    (context as? ThemedReactContext)?.getJSModule(RCTEventEmitter::class.java)
                        ?.receiveEvent(id, "topMapCoordinateTap", payload)
                    true
                }
                mapReady = true
                updatePins()
                pendingCenter?.let { center ->
                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(center, 15.0), 650)
                    pendingCenter = null
                }
            }
        }
    }

    fun requestOfflineMap(requestId: Int) {
        if (requestId <= 0 || requestId == lastOfflineRequest) return
        lastOfflineRequest = requestId
        val map = nativeMap
        if (!mapReady || map == null) {
            emitOfflineStatus("Map abhi load ho raha hai. Thori dair baad dobara try karein.", true)
            return
        }
        val bounds = runCatching { map.projection.visibleRegion.latLngBounds }.getOrNull()
        if (bounds == null) {
            emitOfflineStatus("Map ka selected area read nahi ho saka.", true)
            return
        }
        emitOfflineStatus("Offline map download shuru ho raha hai…", false)
        OfflineMapDownloader.start(context, bounds,
            onProgress = { message -> emitOfflineStatus(message, false) },
            onFinished = { message -> emitOfflineStatus(message, true) }
        )
    }

    private fun emitOfflineStatus(message: String, finished: Boolean) {
        (context as? ThemedReactContext)?.getJSModule(RCTEventEmitter::class.java)
            ?.receiveEvent(id, "topOfflineMapStatus", Arguments.createMap().apply {
                putString("message", message)
                putBoolean("finished", finished)
            })
    }

    fun centerOn(latitude: Double, longitude: Double) {
        if (!latitude.isFinite() || !longitude.isFinite() || latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return
        val target = LatLng(latitude, longitude)
        if (!mapReady || nativeMap == null) { pendingCenter = target; return }
        nativeMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(target, 15.0), 650)
    }

    fun setShopPins(values: ReadableArray?) {
        shops = (0 until (values?.size() ?: 0)).mapNotNull { index ->
            runCatching {
                val item = values!!.getMap(index) ?: return@runCatching null
                val lat = item.getDouble("latitude")
                val lon = item.getDouble("longitude")
                if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return@runCatching null
                ShopPin(item.getString("name") ?: "Shop", item.getString("category") ?: "other", lat, lon)
            }.getOrNull()
        }
        updatePins()
        // Clear the temporary pin only after the newly saved shop appears at that location.
        val pending = pendingPoint
        if (pending != null && shops.any { shop ->
                distanceMeters(shop.latitude, shop.longitude, pending.latitude, pending.longitude) <= 35.0
            }) clearPendingPin()
    }

    private val categoryIcons = mapOf(
        "grocery" to "🛒",
        "supermarket" to "🏬",
        "bakery" to "🥐",
        "sweets" to "🍬",
        "restaurant" to "🍽️",
        "cafe" to "☕",
        "fast-food" to "🍔",
        "fruit" to "🍎",
        "vegetables" to "🥦",
        "meat" to "🥩",
        "fish" to "🐟",
        "dairy" to "🥛",
        "medical" to "💊",
        "clinic" to "🩺",
        "mobile" to "📱",
        "electronics" to "🔌",
        "computer" to "💻",
        "hardware" to "🔧",
        "paint" to "🎨",
        "auto-parts" to "🚗",
        "motorcycle" to "🏍️",
        "tyres" to "🛞",
        "petrol" to "⛽",
        "clothing" to "👕",
        "shoes" to "👟",
        "cosmetics" to "💄",
        "jewellery" to "💍",
        "optical" to "👓",
        "books" to "📚",
        "toys" to "🧸",
        "furniture" to "🛋️",
        "home" to "🏠",
        "plastic" to "🪣",
        "crockery" to "🍽️",
        "construction" to "🧱",
        "sanitary" to "🚿",
        "electric" to "💡",
        "agriculture" to "🌱",
        "feed" to "🐄",
        "florist" to "💐",
        "tailor" to "🧵",
        "laundry" to "🧺",
        "salon" to "✂️",
        "gym" to "🏋️",
        "photography" to "📷",
        "printing" to "🖨️",
        "courier" to "📦",
        "travel" to "✈️",
        "gift" to "🎁",
        "other" to "🏪"
    )

    private fun createCategoryIcon(emoji: String): Bitmap {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; style = Paint.Style.FILL }
        canvas.drawCircle(48f, 48f, 43f, paint)
        paint.color = android.graphics.Color.rgb(22, 120, 74)
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 54f
        canvas.drawText(emoji, 48f, 66f, paint)
        return bitmap
    }

    private fun clearPendingPin() {
        pendingPoint = null
        (mapStyle?.getSource("ak-pending") as? GeoJsonSource)
            ?.setGeoJson(FeatureCollection.fromFeatures(emptyList<Feature>()))
    }

    private fun updatePendingPin() {
        val point = pendingPoint ?: return
        val feature = Feature.fromGeometry(GeoJsonPoint.fromLngLat(point.longitude, point.latitude))
        (mapStyle?.getSource("ak-pending") as? GeoJsonSource)
            ?.setGeoJson(FeatureCollection.fromFeature(feature))
    }

    private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
        return 6_371_000.0 * 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    }

    private fun updatePins() {
        if (!mapReady) return
        val features = shops.map { shop ->
            Feature.fromGeometry(GeoJsonPoint.fromLngLat(shop.longitude, shop.latitude)).apply {
                addStringProperty("name", shop.name)
                val category = shop.category.trim().lowercase().takeIf { categoryIcons.containsKey(it) } ?: "other"
                addStringProperty("icon", "ak-shop-$category")
            }
        }
        (mapStyle?.getSource("ak-shops") as? GeoJsonSource)
            ?.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    fun dispose() {
        pressHandler.removeCallbacks(longPressRunnable)
        runCatching { mapView.onPause() }
        runCatching { mapView.onStop() }
        runCatching { mapView.onDestroy() }
    }
}

class ApnaKarobarMapViewManager : SimpleViewManager<ApnaKarobarMapView>() {
    override fun getName() = "ApnaKarobarMapView"
    override fun createViewInstance(context: ThemedReactContext) = ApnaKarobarMapView(context)
    @ReactProp(name = "shops")
    fun setShops(view: ApnaKarobarMapView, shops: ReadableArray?) = view.setShopPins(shops)
    @ReactProp(name = "offlineDownloadRequest")
    fun setOfflineDownloadRequest(view: ApnaKarobarMapView, requestId: Int) = view.requestOfflineMap(requestId)
    @ReactProp(name = "userLocation")
    fun setUserLocation(view: ApnaKarobarMapView, location: com.facebook.react.bridge.ReadableMap?) {
        if (location == null || location.isNull("latitude") || location.isNull("longitude")) return
        view.centerOn(location.getDouble("latitude"), location.getDouble("longitude"))
    }
    override fun getExportedCustomDirectEventTypeConstants(): MutableMap<String, Any> = mutableMapOf(
        "topMapCoordinateTap" to mutableMapOf("registrationName" to "onMapCoordinateTap"),
        "topMapLongPress" to mutableMapOf("registrationName" to "onMapLongPress"),
        "topOfflineMapStatus" to mutableMapOf("registrationName" to "onOfflineMapStatus")
    )
    override fun onDropViewInstance(view: ApnaKarobarMapView) {
        view.dispose()
        super.onDropViewInstance(view)
    }
}
