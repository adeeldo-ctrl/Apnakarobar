package com.apnakarobar.reactnative

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.apnakarobar.data.Shop
import com.apnakarobar.data.ShopDatabase
import com.facebook.react.ReactPackage
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.uimanager.ViewManager

/**
 * Typed JS boundary over the existing on-device SQLite database.
 * Register this package from the React Native host when launcher migration is enabled.
 * Business records remain local and the current SQLite schema is unchanged.
 */
class ApnaKarobarModule(private val appContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(appContext) {

    private val database by lazy { ShopDatabase(appContext.applicationContext) }
    override fun getName(): String = "ApnaKarobar"

    @ReactMethod
    fun getShops(promise: Promise) {
        try {
            val rows = Arguments.createArray()
            database.getShops().forEach { shop ->
                rows.pushMap(Arguments.createMap().apply {
                    putDouble("id", shop.id.toDouble())
                    putString("name", shop.name)
                    putString("owner", shop.owner)
                    putString("phone", shop.phone)
                    putDouble("latitude", shop.latitude)
                    putDouble("longitude", shop.longitude)
                    putString("notes", shop.notes)
                    if (shop.photoPath == null) putNull("photoPath") else putString("photoPath", shop.photoPath)
                    putDouble("totalSales", shop.totalSales)
                    putDouble("totalPaid", shop.totalPaid)
                })
            }
            promise.resolve(rows)
        } catch (error: Exception) { promise.reject("SHOP_READ_FAILED", error.message, error) }
    }

    @ReactMethod
    fun saveShop(values: ReadableMap, promise: Promise) {
        try {
            val shop = values.toShop()
            require(shop.name.isNotBlank()) { "Shop name zaroori hai." }
            validateCoordinates(shop.latitude, shop.longitude)
            promise.resolve(database.insertShop(shop).toDouble())
        } catch (error: Exception) { promise.reject("SHOP_SAVE_FAILED", error.message, error) }
    }

    @ReactMethod
    fun updateShop(values: ReadableMap, promise: Promise) {
        try {
            val shopId = values.getDouble("id").toLong()
            require(shopId > 0) { "Shop ID invalid hai." }
            val existing = database.getShops().firstOrNull { it.id == shopId }
                ?: error("Shop nahi mili.")
            val incoming = values.toShop()
            val shop = incoming.copy(
                id = shopId,
                photoPath = if (values.hasKey("photoPath")) incoming.photoPath else existing.photoPath,
                totalSales = values.optionalDouble("totalSales", existing.totalSales),
                totalPaid = values.optionalDouble("totalPaid", existing.totalPaid)
            )
            require(shop.name.isNotBlank()) { "Shop details invalid hain." }
            validateCoordinates(shop.latitude, shop.longitude)
            check(database.updateShop(shop) == 1) { "Shop update nahi hui." }
            promise.resolve(null)
        } catch (error: Exception) { promise.reject("SHOP_UPDATE_FAILED", error.message, error) }
    }

    @ReactMethod
    fun deleteShop(shopId: Double, promise: Promise) {
        try { database.deleteShop(shopId.toLong()); promise.resolve(null) }
        catch (error: Exception) { promise.reject("SHOP_DELETE_FAILED", error.message, error) }
    }

    @ReactMethod
    fun getCurrentLocation(promise: Promise) {
        try {
            val fine = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (!fine && !coarse) { promise.reject("LOCATION_PERMISSION_REQUIRED", "Location permission pehle allow karein."); return }
            val manager = appContext.getSystemService(LocationManager::class.java)
            val location: Location? = manager.getProviders(true).mapNotNull { provider ->
                runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            }.maxByOrNull { it.time }
            if (location == null) { promise.reject("LOCATION_UNAVAILABLE", "GPS location abhi available nahi."); return }
            promise.resolve(Arguments.createMap().apply {
                putDouble("latitude", location.latitude); putDouble("longitude", location.longitude)
            })
        } catch (error: Exception) { promise.reject("LOCATION_FAILED", error.message, error) }
    }

    @ReactMethod
    fun openNavigation(latitude: Double, longitude: Double, label: String, promise: Promise) {
        try {
            validateCoordinates(latitude, longitude)
            val navigation = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$latitude,$longitude"))
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(label)})"))
            val intent = if (navigation.resolveActivity(appContext.packageManager) != null) navigation else fallback
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            promise.resolve(null)
        } catch (error: Exception) { promise.reject("NAVIGATION_FAILED", error.message, error) }
    }

    private fun ReadableMap.toShop() = Shop(
        name = getString("name") ?: "", owner = getString("owner") ?: "",
        phone = getString("phone") ?: "", latitude = getDouble("latitude"),
        longitude = getDouble("longitude"),
        notes = if (hasKey("notes") && !isNull("notes")) getString("notes") ?: "" else "",
        photoPath = if (hasKey("photoPath") && !isNull("photoPath")) getString("photoPath") else null
    )

    private fun ReadableMap.optionalDouble(key: String, fallback: Double): Double =
        if (hasKey(key) && !isNull(key)) getDouble(key) else fallback

    private fun validateCoordinates(latitude: Double, longitude: Double) {
        require(latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0) {
            "Latitude ya longitude valid nahi."
        }
    }
}

class ApnaKarobarReactPackage : ReactPackage {
    override fun createNativeModules(reactContext: ReactApplicationContext): List<NativeModule> =
        listOf(ApnaKarobarModule(reactContext))
    override fun createViewManagers(reactContext: ReactApplicationContext): List<ViewManager<*, *>> = emptyList()
}