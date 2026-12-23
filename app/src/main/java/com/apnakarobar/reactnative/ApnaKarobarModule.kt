package com.apnakarobar.reactnative

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.apnakarobar.data.Shop
import com.apnakarobar.data.ShopDatabase
import com.apnakarobar.data.Product
import com.apnakarobar.data.ShopTransaction
import com.facebook.react.ReactPackage
import com.apnakarobar.data.BackupManager
import com.facebook.react.bridge.ActivityEventListener
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.NativeModule
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.uimanager.ViewManager
import java.util.concurrent.Executors

/**
 * Typed JS boundary over the existing on-device SQLite database.
 * Register this package from the React Native host when launcher migration is enabled.
 * Business records remain local and the current SQLite schema is unchanged.
 */
class ApnaKarobarModule(private val appContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(appContext), ActivityEventListener {

    private var pendingPhotoPromise: Promise? = null
    private var pendingBackupPromise: Promise? = null
    private var pendingBackupPassword: CharArray? = null
    private var pendingBackupIsRestore = false

    init { appContext.addActivityEventListener(this) }

    companion object {
        private const val REQUEST_PICK_SHOP_PHOTO = 9410
        private const val REQUEST_CREATE_BACKUP = 9411
        private const val REQUEST_RESTORE_BACKUP = 9412
        private val backupExecutor = Executors.newSingleThreadExecutor()
    }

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
                    putString("category", shop.category)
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
    fun getShopTransactions(shopId: Double, promise: Promise) {
        try {
            require(shopId > 0 && shopId % 1.0 == 0.0) { "Shop ID invalid hai." }
            val rows = Arguments.createArray()
            database.getTransactions(shopId.toLong()).forEach { transaction ->
                rows.pushMap(Arguments.createMap().apply {
                    putDouble("id", transaction.id.toDouble())
                    putDouble("shopId", transaction.shopId.toDouble())
                    putString("type", transaction.type)
                    putDouble("amount", transaction.amount)
                    putDouble("quantity", transaction.quantity)
                    putDouble("unitPrice", transaction.unitPrice)
                    putString("note", transaction.note)
                    putDouble("createdAt", transaction.createdAt.toDouble())
                })
            }
            promise.resolve(rows)
        } catch (error: Exception) { promise.reject("TRANSACTION_READ_FAILED", error.message, error) }
    }

    @ReactMethod
    fun addShopSale(shopId: Double, amount: Double, quantity: Double, unitPrice: Double, note: String, promise: Promise) {
        try {
            require(shopId > 0 && amount.isFinite() && amount > 0 && quantity.isFinite() && quantity >= 0 && unitPrice.isFinite() && unitPrice >= 0)
            database.addSale(shopId.toLong(), amount, quantity, unitPrice, note)
            promise.resolve(null)
        } catch (error: Exception) { promise.reject("SALE_SAVE_FAILED", error.message, error) }
    }

    @ReactMethod
    fun addShopPayment(shopId: Double, amount: Double, note: String, promise: Promise) {
        try {
            require(shopId > 0 && amount.isFinite() && amount > 0) { "Payment amount valid hona chahiye." }
            database.addPayment(shopId.toLong(), amount, note)
            promise.resolve(null)
        } catch (error: Exception) { promise.reject("PAYMENT_SAVE_FAILED", error.message, error) }
    }

    @ReactMethod
    fun getProducts(promise: Promise) {
        try {
            val rows = Arguments.createArray()
            database.getProducts().forEach { product ->
                rows.pushMap(Arguments.createMap().apply {
                    putDouble("id", product.id.toDouble())
                    putString("name", product.name)
                    putString("sku", product.sku)
                    putString("unit", product.unit)
                    putDouble("purchasePrice", product.purchasePrice)
                    putDouble("salePrice", product.salePrice)
                    putDouble("stockQuantity", product.stockQuantity)
                    putDouble("lowStockLevel", product.lowStockLevel)
                    putDouble("createdAt", product.createdAt.toDouble())
                    putBoolean("isLowStock", product.isLowStock)
                })
            }
            promise.resolve(rows)
        } catch (error: Exception) { promise.reject("PRODUCT_READ_FAILED", error.message, error) }
    }

    @ReactMethod
    fun saveProduct(values: ReadableMap, promise: Promise) {
        try {
            val product = Product(
                id = values.optionalDouble("id", 0.0).toLong(),
                name = values.getString("name")?.trim() ?: "",
                sku = values.getString("sku")?.trim() ?: "",
                unit = values.getString("unit")?.trim().orEmpty().ifBlank { "pcs" },
                purchasePrice = values.optionalDouble("purchasePrice", 0.0),
                salePrice = values.optionalDouble("salePrice", 0.0),
                stockQuantity = values.optionalDouble("stockQuantity", 0.0),
                lowStockLevel = values.optionalDouble("lowStockLevel", 0.0),
                createdAt = values.optionalDouble("createdAt", System.currentTimeMillis().toDouble()).toLong()
            )
            require(product.name.isNotBlank()) { "Product name zaroori hai." }
            require(product.purchasePrice.isFinite() && product.purchasePrice >= 0 &&
                product.salePrice.isFinite() && product.salePrice >= 0 &&
                product.stockQuantity.isFinite() && product.stockQuantity >= 0 &&
                product.lowStockLevel.isFinite() && product.lowStockLevel >= 0) {
                "Product prices aur stock valid honay chahiye."
            }
            promise.resolve(database.saveProduct(product).toDouble())
        } catch (error: Exception) { promise.reject("PRODUCT_SAVE_FAILED", error.message, error) }
    }

    @ReactMethod
    fun adjustStock(productId: Double, quantity: Double, type: String, note: String, promise: Promise) {
        try {
            require(productId > 0 && productId % 1.0 == 0.0) { "Product ID invalid hai." }
            require(quantity.isFinite() && quantity > 0) { "Quantity zero se zyada honi chahiye." }
            require(type == "IN" || type == "OUT") { "Stock movement type invalid hai." }
            database.adjustStock(productId.toLong(), quantity, type, note)
            promise.resolve(null)
        } catch (error: Exception) { promise.reject("STOCK_ADJUST_FAILED", error.message, error) }
    }

    @ReactMethod
    fun pickShopPhoto(promise: Promise) {
        try {
            val activity = appContext.currentActivity ?: error("Photo select karne ke liye app activity available nahi.")
            check(pendingPhotoPromise == null) { "Pehli photo selection complete karein." }
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            pendingPhotoPromise = promise
            activity.runOnUiThread {
                try { activity.startActivityForResult(intent, REQUEST_PICK_SHOP_PHOTO) }
                catch (error: Exception) { pendingPhotoPromise = null; promise.reject("PHOTO_PICKER_FAILED", error.message, error) }
            }
        } catch (error: Exception) { pendingPhotoPromise = null; promise.reject("PHOTO_PICKER_FAILED", error.message, error) }
    }

    @ReactMethod
    fun exportBackup(password: String, promise: Promise) {
        launchBackupPicker(password, promise, restore = false)
    }

    @ReactMethod
    fun restoreBackup(password: String, promise: Promise) {
        launchBackupPicker(password, promise, restore = true)
    }

    private fun launchBackupPicker(password: String, promise: Promise, restore: Boolean) {
        try {
            require(password.length >= 8) { "Password kam az kam 8 characters ka hona chahiye." }
            val activity = appContext.currentActivity ?: error("File picker kholne ke liye app activity available nahi.")
            check(pendingBackupPromise == null) { "Pehle wali backup request complete karein." }
            val intent = if (restore) {
                Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/octet-stream"
                    putExtra(Intent.EXTRA_TITLE, "apna-karobar-backup.akb")
                    addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                }
            }
            pendingBackupPromise = promise
            pendingBackupPassword = password.toCharArray()
            pendingBackupIsRestore = restore
            activity.runOnUiThread {
                try {
                    activity.startActivityForResult(intent, if (restore) REQUEST_RESTORE_BACKUP else REQUEST_CREATE_BACKUP)
                } catch (error: Exception) {
                    clearPendingBackup()
                    promise.reject("BACKUP_PICKER_FAILED", error.message, error)
                }
            }
        } catch (error: Exception) {
            clearPendingBackup()
            promise.reject("BACKUP_PICKER_FAILED", error.message, error)
        }
    }

    override fun onActivityResult(activity: Activity, requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == REQUEST_PICK_SHOP_PHOTO) {
            val photoPromise = pendingPhotoPromise ?: return
            pendingPhotoPromise = null
            val uri = if (resultCode == Activity.RESULT_OK) data?.data else null
            if (uri == null) { photoPromise.reject("PHOTO_PICK_CANCELLED", "Photo selection cancel kar di gayi."); return }
            try {
                activity?.contentResolver?.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                photoPromise.resolve(uri.toString())
            } catch (error: Exception) { photoPromise.reject("PHOTO_PICK_FAILED", error.message, error) }
            return
        }
        if (requestCode != REQUEST_CREATE_BACKUP && requestCode != REQUEST_RESTORE_BACKUP) return
        val promise = pendingBackupPromise ?: return
        val password = pendingBackupPassword
        val restore = pendingBackupIsRestore
        if (resultCode != Activity.RESULT_OK || data?.data == null) {
            promise.reject("BACKUP_CANCELLED", "File selection cancel kar di gayi.")
            clearPendingBackup()
            return
        }
        val uri = data.data!!
        if (password == null) {
            promise.reject("BACKUP_FAILED", "Backup password unavailable.")
            clearPendingBackup()
            return
        }
        backupExecutor.execute {
            try {
                if (restore) BackupManager.restore(appContext, database, uri, password)
                else BackupManager.export(appContext, database, uri, password)
                promise.resolve(null)
            } catch (error: Exception) {
                promise.reject(if (restore) "BACKUP_RESTORE_FAILED" else "BACKUP_EXPORT_FAILED", error.message, error)
            } finally {
                clearPendingBackup()
            }
        }
    }

    override fun onNewIntent(intent: Intent) = Unit

    private fun clearPendingBackup() {
        pendingBackupPassword?.fill(0.toChar())
        pendingBackupPassword = null
        pendingBackupPromise = null
        pendingBackupIsRestore = false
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
        photoPath = if (hasKey("photoPath") && !isNull("photoPath")) getString("photoPath") else null,
        category = if (hasKey("category") && !isNull("category")) getString("category") ?: "other" else "other"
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
    override fun createViewManagers(reactContext: ReactApplicationContext): List<ViewManager<*, *>> =
        listOf(ApnaKarobarMapViewManager())
}