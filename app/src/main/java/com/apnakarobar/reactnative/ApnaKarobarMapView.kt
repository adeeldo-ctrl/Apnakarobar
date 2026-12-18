package com.apnakarobar.reactnative

import android.content.Context
import android.os.Bundle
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

    data class ShopPin(val name: String, val latitude: Double, val longitude: Double)

    init {
        MapLibre.getInstance(context.applicationContext, "", WellKnownTileServer.MapLibre)
        mapView = MapView(context)
        addView(mapView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        mapView.onCreate(Bundle())
        mapView.onStart()
        mapView.onResume()
        mapView.getMapAsync { map ->
            nativeMap = map
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(24.8607, 67.0011)).zoom(11.0).build()
            map.setStyle("https://tiles.openfreemap.org/styles/liberty") { style ->
                mapStyle = style
                style.addSource(GeoJsonSource("ak-shops", FeatureCollection.fromFeatures(emptyList<Feature>())))
                style.addLayer(CircleLayer("ak-shop-points", "ak-shops").withProperties(
                    circleColor("#16784A"), circleRadius(7f),
                    circleStrokeColor("#FFFFFF"), circleStrokeWidth(2f)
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
        "topMapCoordinateTap" to mutableMapOf("registrationName" to "onMapCoordinateTap")
    )
    override fun onDropViewInstance(view: ApnaKarobarMapView) {
        view.dispose()
        super.onDropViewInstance(view)
    }
}
