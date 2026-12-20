package com.apnakarobar.reactnative

import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.LifecycleEventListener
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.uimanager.SimpleViewManager
import com.facebook.react.uimanager.ThemedReactContext
import com.facebook.react.uimanager.annotations.ReactProp
import com.facebook.react.uimanager.events.RCTEventEmitter
import com.facebook.react.common.MapBuilder
import org.maplibre.android.MapLibre
import org.maplibre.android.WellKnownTileServer
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textOffset
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private const val MAP_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private const val SHOPS_SOURCE_ID = "apna-karobar-shops"
private const val USER_SOURCE_ID = "apna-karobar-user"

class ApnaKarobarMapViewManager : SimpleViewManager<ApnaKarobarMapView>() {
    override fun getName() = "ApnaKarobarMapView"

    override fun createViewInstance(reactContext: ThemedReactContext) =
        ApnaKarobarMapView(reactContext)

    @ReactProp(name = "shops")
    fun setShops(view: ApnaKarobarMapView, shops: ReadableArray?) {
        view.setShops(shops)
    }

    @ReactProp(name = "userLocation")
    fun setUserLocation(view: ApnaKarobarMapView, location: ReadableMap?) {
        view.setUserLocation(location)
    }

    override fun getExportedCustomDirectEventTypeConstants(): MutableMap<String, Any> =
        MapBuilder.builder<String, Any>()
            .put("topMapCoordinateTap", MapBuilder.of("registrationName", "onMapCoordinateTap"))
            .build()
}

class ApnaKarobarMapView(
    private val themedContext: ThemedReactContext
) : FrameLayout(themedContext), LifecycleEventListener {
    private val mapView: MapView
    private var map: MapLibreMap? = null
    private var style: Style? = null
    private var shopFeatures = emptyList<Feature>()
    private var userFeature: Feature? = null
    private var destroyed = false

    init {
        synchronized(ApnaKarobarMapView::class.java) {
            MapLibre.getInstance(context.applicationContext, "", WellKnownTileServer.MapLibre)
        }
        mapView = MapView(context)
        addView(mapView, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        mapView.onCreate(Bundle())
        mapView.onStart()
        mapView.onResume()
        themedContext.addLifecycleEventListener(this)
        mapView.getMapAsync { readyMap ->
            if (destroyed) return@getMapAsync
            map = readyMap
            readyMap.cameraPosition = CameraPosition.Builder()
                .target(LatLng(24.8607, 67.0011))
                .zoom(11.0)
                .build()
            readyMap.addOnMapClickListener { coordinate ->
                val payload = Arguments.createMap().apply {
                    putDouble("latitude", coordinate.latitude)
                    putDouble("longitude", coordinate.longitude)
                }
                themedContext.getJSModule(RCTEventEmitter::class.java)
                    .receiveEvent(id, "topMapCoordinateTap", payload)
                true
            }
            readyMap.setStyle(MAP_STYLE_URL) { loaded ->
                if (destroyed) return@setStyle
                style = loaded
                loaded.addSource(GeoJsonSource(SHOPS_SOURCE_ID, FeatureCollection.fromFeatures(shopFeatures)))
                loaded.addLayer(CircleLayer("apna-karobar-shop-points", SHOPS_SOURCE_ID).withProperties(
                    circleColor("#16784A"), circleRadius(7f),
                    circleStrokeColor("#FFFFFF"), circleStrokeWidth(2f)
                ))
                loaded.addLayer(SymbolLayer("apna-karobar-shop-labels", SHOPS_SOURCE_ID).withProperties(
                    textField("{name}"), textSize(11f), textColor("#18352A"),
                    textOffset(arrayOf(0f, 1.4f))
                ))
                loaded.addSource(GeoJsonSource(USER_SOURCE_ID, FeatureCollection.fromFeatures(emptyList<Feature>())))
                loaded.addLayer(CircleLayer("apna-karobar-user-point", USER_SOURCE_ID).withProperties(
                    circleColor("#2563EB"), circleRadius(8f),
                    circleStrokeColor("#FFFFFF"), circleStrokeWidth(3f)
                ))
                refreshSources()
            }
        }
    }

    fun setShops(values: ReadableArray?) {
        shopFeatures = (0 until (values?.size() ?: 0)).mapNotNull { index ->
            runCatching {
                val item = values!!.getMap(index) ?: return@runCatching null
                val lat = item.getDouble("latitude")
                val lon = item.getDouble("longitude")
                if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return@runCatching null
                Feature.fromGeometry(Point.fromLngLat(lon, lat)).apply {
                    addStringProperty("name", item.getString("name")?.takeIf { it.isNotBlank() } ?: "Shop")
                }
            }.getOrNull()
        }
        refreshSources()
    }

    fun setUserLocation(location: ReadableMap?) {
        userFeature = if (location == null || location.isNull("latitude") || location.isNull("longitude")) null else {
            val lat = location.getDouble("latitude")
            val lon = location.getDouble("longitude")
            if (lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0) {
                Feature.fromGeometry(Point.fromLngLat(lon, lat))
            } else null
        }
        refreshSources()
        val feature = userFeature
        if (feature != null) {
            val latitude = feature.geometry() as Point
            map?.cameraPosition = CameraPosition.Builder()
                .target(LatLng(latitude.latitude(), latitude.longitude()))
                .zoom(14.0)
                .build()
        }
    }

    private fun refreshSources() {
        val loaded = style ?: return
        (loaded.getSource(SHOPS_SOURCE_ID) as? GeoJsonSource)
            ?.setGeoJson(FeatureCollection.fromFeatures(shopFeatures))
        val userSource = loaded.getSource(USER_SOURCE_ID) as? GeoJsonSource
        if (userFeature == null) userSource?.setGeoJson(FeatureCollection.fromFeatures(emptyList<Feature>()))
        else userSource?.setGeoJson(userFeature!!)
    }

    override fun onHostResume() { if (!destroyed) mapView.onResume() }
    override fun onHostPause() { if (!destroyed) mapView.onPause() }
    override fun onHostDestroy() {
        if (!destroyed) {
            destroyed = true
            themedContext.removeLifecycleEventListener(this)
            runCatching { mapView.onPause(); mapView.onStop(); mapView.onDestroy() }
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        if (!destroyed) {
            themedContext.removeLifecycleEventListener(this)
            runCatching { mapView.onPause(); mapView.onStop(); mapView.onDestroy() }
            destroyed = true
        }
    }
}
