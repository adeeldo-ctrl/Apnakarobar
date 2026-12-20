package com.apnakarobar.reactnative

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.widget.FrameLayout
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
import org.maplibre.geojson.Point

/** MapLibre-backed React Native view. Shop data is passed from the on-device SQLite bridge. */
class ApnaKarobarMapView(context: Context) : FrameLayout(context) {
    private val mapView: MapView
    private var mapStyle: Style? = null
    private var nativeMap: MapLibreMap? = null
    private var pendingCenter: LatLng? = null
    private var shops: List<ShopPin> = emptyList()
    private var mapReady = false
    private val pressHandler = Handler(Looper.getMainLooper())
    private var pressStartX = 0f
    private var pressStartY = 0f
    private var longPressTriggered = false
    private var pendingPoint: LatLng? = null
    private val longPressRunnable = Runnable {
        val map = nativeMap ?: return@Runnable
        if (!mapReady) return@Runnable
        val point = map.projection.fromScreenLocation(Point(pressStartX.toInt(), pressStartY.toInt()))
        pendingPoint = point
        (context as? ThemedReactContext)?.getJSModule(RCTEventEmitter::class.java)
            ?.receiveEvent(id, "topMapLongPress", Arguments.createMap().apply {
                putDouble("latitude", point.latitude)
                putDouble("longitude", point.longitude)
            })
        updatePendingPin()
        longPressTriggered = true
    }

    data class ShopPin(val name: String, val latitude: Double, val longitude: Double)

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
                style.addImage("ak-shop-icon", createShopIcon())
                style.addLayer(SymbolLayer("ak-shop-points", "ak-shops").withProperties(
                    iconImage("ak-shop-icon"), iconAllowOverlap(true)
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
                ShopPin(item.getString("name") ?: "Shop", lat, lon)
            }.getOrNull()
        }
        updatePins()
    }

    private fun createShopIcon(): Bitmap {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(22, 120, 74); style = Paint.Style.FILL }
        canvas.drawCircle(48f, 45f, 39f, paint)
        paint.color = android.graphics.Color.WHITE
        val roof = Path().apply { moveTo(23f, 43f); lineTo(48f, 23f); lineTo(73f, 43f); close() }
        canvas.drawPath(roof, paint)
        canvas.drawRect(29f, 42f, 67f, 68f, paint)
        paint.color = android.graphics.Color.rgb(22, 120, 74)
        canvas.drawRect(44f, 51f, 53f, 68f, paint)
        return bitmap
    }

    private fun updatePendingPin() {
        val point = pendingPoint ?: return
        val feature = Feature.fromGeometry(Point.fromLngLat(point.longitude, point.latitude))
        (mapStyle?.getSource("ak-pending") as? GeoJsonSource)
            ?.setGeoJson(FeatureCollection.fromFeature(feature))
    }

    private fun updatePins() {
        if (!mapReady) return
        val features = shops.map { shop ->
            Feature.fromGeometry(Point.fromLngLat(shop.longitude, shop.latitude)).apply {
                addStringProperty("name", shop.name)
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
    @ReactProp(name = "userLocation")
    fun setUserLocation(view: ApnaKarobarMapView, location: com.facebook.react.bridge.ReadableMap?) {
        if (location == null || location.isNull("latitude") || location.isNull("longitude")) return
        view.centerOn(location.getDouble("latitude"), location.getDouble("longitude"))
    }
    override fun getExportedCustomDirectEventTypeConstants(): MutableMap<String, Any> = mutableMapOf(
        "topMapCoordinateTap" to mutableMapOf("registrationName" to "onMapCoordinateTap"),
        "topMapLongPress" to mutableMapOf("registrationName" to "onMapLongPress")
    )
    override fun onDropViewInstance(view: ApnaKarobarMapView) {
        view.dispose()
        super.onDropViewInstance(view)
    }
}
