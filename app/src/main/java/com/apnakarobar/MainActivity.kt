package com.apnakarobar

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.location.LocationListener
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import java.io.File
import java.io.FileOutputStream
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.apnakarobar.data.BackupManager
import com.apnakarobar.data.Shop
import com.apnakarobar.data.ShopDatabase
import com.apnakarobar.data.ShopCategories
import com.apnakarobar.data.ShopTransaction
import com.apnakarobar.data.Product
import com.apnakarobar.data.OfflineMapDownloader
import com.apnakarobar.data.OfflineRoadRouter
import com.apnakarobar.data.NavigationEngine
import com.apnakarobar.data.NavigationLocationTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textOffset
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.textHaloColor
import org.maplibre.android.style.layers.PropertyFactory.textHaloWidth
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import org.maplibre.geojson.LineString
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class RouteOption(val points: List<LatLng>, val distanceMeters: Double, val durationSeconds: Double, val isOffline: Boolean = false)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Official MapLibre initialization. OpenFreeMap styles need no API key.
        // Do not swallow initialization errors: surface them during startup.
        MapLibre.getInstance(this)
        setContent { ApnaKarobarApp() }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApnaKarobarApp() {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val database = remember { ShopDatabase(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var shops by remember { mutableStateOf(emptyList<Shop>()) }
    var darkTheme by remember { mutableStateOf(context.getSharedPreferences("apna_karobar_ui", android.content.Context.MODE_PRIVATE).getBoolean("dark_mode", false)) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showAddShopPrompt by remember { mutableStateOf(false) }
    var pendingShopPoint by remember { mutableStateOf<LatLng?>(null) }
    var selectedPoint by remember { mutableStateOf(LatLng(24.8607, 67.0011)) }
    var locationMessage by remember { mutableStateOf("Map par tap karke shop ki location select karein") }
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupMode by remember { mutableStateOf("export") }
    var backupPassword by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf("Customer data sirf is phone mein rahega.") }
    var selectedShop by remember { mutableStateOf<Shop?>(null) }
    var selectedTransactions by remember { mutableStateOf(emptyList<ShopTransaction>()) }
    var showShopDetails by remember { mutableStateOf(false) }
    var showEditShopDialog by remember { mutableStateOf(false) }
    var transactionType by remember { mutableStateOf("SALE") }
    var showTransactionDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var visibleMapBounds by remember { mutableStateOf<LatLngBounds?>(null) }
    var offlineMapStatus by remember { mutableStateOf("Offline map: current area download karein") }
    var offlineMapDownloading by remember { mutableStateOf(false) }
    var photoStatus by remember { mutableStateOf("") }
    var products by remember { mutableStateOf(emptyList<Product>()) }
    var showInventory by remember { mutableStateOf(false) }
    var showMap by remember { mutableStateOf(false) }
    var activeScreen by remember { mutableStateOf("list") }
    var currentLocation by remember { mutableStateOf<LatLng?>(null) }
    var mapInitializationError by remember { mutableStateOf<String?>(null) }
    var mapLoadMessage by remember { mutableStateOf<String?>(null) }
    var mapRefreshTrigger by remember { mutableStateOf(0) }
    var deleteShopTarget by remember { mutableStateOf<Shop?>(null) }
    var focusedShop by remember { mutableStateOf<Shop?>(null) }
    var mapRouteRequest by remember { mutableStateOf<Pair<Shop, Int>?>(null) }
    var mapRouteRequestId by remember { mutableStateOf(0) }
    var pendingDirectionShop by remember { mutableStateOf<Shop?>(null) }
    var navigationRoutePoints by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    var availableRoutes by remember { mutableStateOf<List<RouteOption>>(emptyList()) }
    var selectedRouteIndex by remember { mutableStateOf(0) }
    var navigationDestination by remember { mutableStateOf<Shop?>(null) }
    var navigationActive by remember { mutableStateOf(false) }
    var navigationCompleted by remember { mutableStateOf(false) }
    var navigationInstruction by remember { mutableStateOf("Route tayyar hai") }
    var navigationRemainingMeters by remember { mutableStateOf(0.0) }
    var navigationRouteIndex by remember { mutableStateOf(0) }
    var navigationBearing by remember { mutableStateOf(0.0) }
    var navigationRouteOffline by remember { mutableStateOf(false) }
    var lastNavigationRerouteAt by remember { mutableStateOf(0L) }
    var lastNavigationVoiceCue by remember { mutableStateOf("") }
    var pendingNavigationStart by remember { mutableStateOf(false) }
    val latestNavigationPoints by rememberUpdatedState(navigationRoutePoints)
    val latestNavigationDestination by rememberUpdatedState(navigationDestination)
    val latestNavigationRouteIndex by rememberUpdatedState(navigationRouteIndex)
    val navigationTts = remember(context) { TextToSpeech(context) { } }
    DisposableEffect(navigationTts) {
        onDispose {
            runCatching { navigationTts.stop() }
            navigationTts.shutdown()
        }
    }
    LaunchedEffect(navigationActive, navigationInstruction, navigationCompleted) {
        val message = when {
            navigationCompleted -> "You have arrived at your destination"
            navigationInstruction.contains("left turn", ignoreCase = true) -> "Turn left ahead"
            navigationInstruction.contains("right turn", ignoreCase = true) -> "Turn right ahead"
            navigationInstruction.contains("U-turn", ignoreCase = true) -> "Make a U turn"
            navigationInstruction.contains("Route se hat", ignoreCase = true) -> "Rerouting"
            navigationActive -> "Continue straight"
            else -> null
        }
        if (message != null && message != lastNavigationVoiceCue) runCatching {
            lastNavigationVoiceCue = message
            navigationTts.language = Locale.US
            navigationTts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "apna-navigation")
        }
    }
    DisposableEffect(navigationActive) {
        if (!navigationActive) return@DisposableEffect onDispose { }
        val tracker = NavigationLocationTracker(
            context = context,
            onLocation = { location ->
                val point = LatLng(location.latitude, location.longitude)
                currentLocation = point
                if (location.hasBearing() && location.speed > 1.0f) {
                    navigationBearing = location.bearing.toDouble()
                }
                val progress = NavigationEngine.progress(latestNavigationPoints, point, latestNavigationRouteIndex)
                if (progress != null) {
                    navigationRouteIndex = progress.routeIndex
                    navigationRemainingMeters = progress.remainingMeters
                    navigationInstruction = progress.instruction
                    if (progress.arrived) {
                        navigationActive = false
                        navigationCompleted = true
                    } else if (progress.offRouteMeters > 65.0 &&
                        SystemClock.elapsedRealtime() - lastNavigationRerouteAt > 15000L
                    ) {
                        val destination = latestNavigationDestination
                        if (destination != null) {
                            lastNavigationRerouteAt = SystemClock.elapsedRealtime()
                            navigationInstruction = "Route se hat gaye hain, naya route ban raha hai"
                            mapRouteRequestId++
                            mapRouteRequest = destination to mapRouteRequestId
                        }
                    }
                }
            },
            onError = { message ->
                locationMessage = message
                navigationActive = false
            }
        )
        tracker.start()
        onDispose { tracker.stop() }
    }
    var showMapShopList by remember { mutableStateOf(false) }
    var showSavedShopDialog by remember { mutableStateOf(false) }
    var gpsRecenterTrigger by remember { mutableStateOf(0) }
    val filteredShops = shops.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
        it.owner.contains(searchQuery, ignoreCase = true) ||
        it.phone.contains(searchQuery, ignoreCase = true)
    }

    suspend fun refreshShops() {
        shops = withContext(Dispatchers.IO) { database.getShops() }
    }

    suspend fun refreshProducts() {
        products = withContext(Dispatchers.IO) { database.getProducts() }
    }

    suspend fun persistPhoto(shopId: Long, bytes: ByteArray) {
        val directory = File(context.filesDir, "shop_photos").apply { mkdirs() }
        val destination = File(directory, "shop_$shopId.jpg")
        withContext(Dispatchers.IO) { destination.writeBytes(bytes) }
        withContext(Dispatchers.IO) {
            val shop = database.getShops().firstOrNull { it.id == shopId } ?: error("Shop nahi mili")
            database.updateShop(shop.copy(photoPath = destination.absolutePath))
        }
        refreshShops()
        selectedShop = shops.firstOrNull { it.id == shopId }
        selectedTransactions = withContext(Dispatchers.IO) { database.getTransactions(shopId) }
        showShopDetails = true
        photoStatus = "Shop photo phone mein save ho gayi"
    }

    val cameraPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        val shopId = selectedShop?.id
        if (bitmap != null && shopId != null) {
            val stream = java.io.ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, stream)
            scope.launch { runCatching { persistPhoto(shopId, stream.toByteArray()) }
                .onFailure { photoStatus = "Photo save nahi hui: ${it.message}" } }
        }
    }

    val galleryPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val shopId = selectedShop?.id
        if (uri != null && shopId != null) scope.launch {
            val result = runCatching {
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Photo read nahi ho saki")
                }
                persistPhoto(shopId, bytes)
            }
            result.onFailure { photoStatus = "Photo save nahi hui: ${it.message}" }
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) {
            val password = backupPassword.toCharArray()
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) { BackupManager.export(context, database, uri, password) }
                }
                password.fill('\u0000')
                backupStatus = result.fold(
                    { "Encrypted backup successfully save ho gaya." },
                    { "Backup error: ${it.message ?: "unknown error"}" }
                )
                backupPassword = ""
            }
        }
    }
    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val password = backupPassword.toCharArray()
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) { BackupManager.restore(context, database, uri, password) }
                }
                password.fill('\u0000')
                result.onSuccess { refreshShops() }
                backupStatus = result.fold(
                    { "Backup restore ho gaya. Existing shop IDs update/merge hue hain." },
                    { "Restore error: ${it.message ?: "wrong password or invalid file"}" }
                )
                backupPassword = ""
            }
        }
    }

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val hasFine = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasAny = hasFine || permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (pendingNavigationStart && !hasFine) {
            pendingNavigationStart = false
            locationMessage = "Navigation ke liye Precise location allow karna zaroori hai."
        } else if (hasAny) {
            locationMessage = "GPS satellite se current location mil rahi hai..."
            requestCurrentLocation(context, onLocation = { location ->
                selectedPoint = LatLng(location.latitude, location.longitude)
                currentLocation = LatLng(location.latitude, location.longitude)
                locationMessage = "Current GPS location mil gayi"
                pendingDirectionShop?.let { shop ->
                    mapRouteRequestId++
                    mapRouteRequest = shop to mapRouteRequestId
                    pendingDirectionShop = null
                    locationMessage = "Fresh GPS location se direction calculate ho rahi hai..."
                }
                if (pendingNavigationStart) {
                    pendingNavigationStart = false
                    navigationActive = true
                    navigationInstruction = "Navigation shuru ho gayi. GPS signal ka intezar karein."
                }
            }, onError = { message ->
                pendingNavigationStart = false
                pendingDirectionShop = null
                locationMessage = message
            })
        } else {
            pendingNavigationStart = false
            locationMessage = "Location permission nahi di gayi. App settings mein Location allow karein."
        }
    }


    fun requestShopDirections(shop: Shop) {
        navigationActive = false
        navigationCompleted = false
        navigationRoutePoints = emptyList()
        navigationDestination = shop
        showShopDetails = false
        showMap = true
        activeScreen = "map"
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            pendingDirectionShop = shop
            locationMessage = "Direction ke liye location permission allow karein."
            locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            return
        }

        // Do not make the Direction button wait up to 30 seconds for a new GPS fix.
        // Reuse a reasonably recent/accurate satellite fix and refresh GPS in the
        // background once the route request has been issued.
        val cached = runCatching { getLastKnownLocation(context) }.getOrNull()
        val fix = cached?.takeIf {
            System.currentTimeMillis() - it.time in 0..300000 &&
                (!it.hasAccuracy() || it.accuracy <= 150f)
        } ?: currentLocation?.let {
            Location(LocationManager.GPS_PROVIDER).apply {
                latitude = it.latitude
                longitude = it.longitude
                accuracy = 100f
                time = System.currentTimeMillis()
            }
        }
        if (fix != null) {
            pendingDirectionShop = null
            currentLocation = LatLng(fix.latitude, fix.longitude)
            mapRouteRequestId++
            mapRouteRequest = shop to mapRouteRequestId
            locationMessage = "GPS location mil gayi. Road directions load ho rahi hain..."
        } else {
            pendingDirectionShop = shop
            locationMessage = "GPS location hasil ki ja rahi hai..."
            requestCurrentLocation(context, onLocation = { location ->
                currentLocation = LatLng(location.latitude, location.longitude)
                mapRouteRequestId++
                mapRouteRequest = shop to mapRouteRequestId
                pendingDirectionShop = null
                locationMessage = "GPS mil gaya. Road directions load ho rahi hain..."
            }, onError = { message ->
                pendingDirectionShop = null
                locationMessage = message
            })
        }
    }

    LaunchedEffect(Unit) {
        runCatching {
            withContext(Dispatchers.IO) { database.getShops() to database.getProducts() }
        }.onSuccess { (loadedShops, loadedProducts) ->
            shops = loadedShops
            products = loadedProducts
        }.onFailure { error ->
            locationMessage = "Data load error: ${error.message ?: error.javaClass.simpleName}"
        }
    }


    MaterialTheme(colorScheme = if (darkTheme) darkColorScheme(
        primary = Color(0xFF75D6AA),
        secondary = Color(0xFF8CC7F0),
        background = Color(0xFF101714),
        surface = Color(0xFF19231E),
        surfaceVariant = Color(0xFF29372F)
    ) else lightColorScheme(
        primary = Color(0xFF176B4A),
        secondary = Color(0xFF3979A8),
        background = Color(0xFFF3F6F4),
        surface = Color.White,
        surfaceVariant = Color(0xFFE9F0EC)
    ), shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(24.dp)
    )) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        if (activeScreen == "map") Text("Dukandar Map")
                        else Column {
                            Text("Apna Karobar")
                            Text("Aapka apna business map", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            darkTheme = !darkTheme
                            context.getSharedPreferences("apna_karobar_ui", android.content.Context.MODE_PRIVATE)
                                .edit().putBoolean("dark_mode", darkTheme).apply()
                        }) {
                            Icon(if (darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (darkTheme) "Switch to light mode" else "Switch to dark mode")
                        }
                        if (activeScreen == "map") {
                            TextButton(onClick = { activeScreen = "list"; showMap = false; searchQuery = "" }) {
                                Text("Close")
                            }
                        }
                    }
                )
            },
            floatingActionButton = {
                if (activeScreen != "map") {
                    FloatingActionButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add shop")
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = if (activeScreen == "map") 0.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activeScreen != "map") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (fine || coarse) {
                                locationMessage = "GPS se current location mil rahi hai..."
                                requestCurrentLocation(context, onLocation = { location ->
                                    selectedPoint = LatLng(location.latitude, location.longitude)
                                    currentLocation = LatLng(location.latitude, location.longitude)
                                    locationMessage = "Current GPS location mil gayi"
                                }, onError = { locationMessage = it })
                            } else {
                                locationPermission.launch(arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null)
                        Text(" Current location")
                    }
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text("${shops.size} shops", modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        searchQuery = ""
                        showSavedShopDialog = true
                        scope.launch { refreshShops() }
                    }, modifier = Modifier.weight(1f)) {
                        Text("Dukandar List", maxLines = 1, softWrap = false,
                            style = MaterialTheme.typography.labelLarge)
                    }
                    Button(onClick = {
                        activeScreen = "map"
                        focusedShop = selectedShop
                        mapInitializationError = null
                        mapLoadMessage = "Map view tayar ho raha hai; server response abhi confirm nahi hua."
                        Handler(Looper.getMainLooper()).postDelayed({
                            if (mapLoadMessage == "Map view tayar ho raha hai; server response abhi confirm nahi hua.") {
                                mapLoadMessage = "MapLibre ne 10 seconds mein map loading request start nahi ki. Is liye internet usage 0 hai."
                            }
                        }, 10_000)
                        showMap = true
                        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (fine || coarse) {
                            locationMessage = "GPS se current location mil rahi hai..."
                            requestCurrentLocation(context, onLocation = { location ->
                                currentLocation = LatLng(location.latitude, location.longitude)
                                locationMessage = "Aapki current GPS location map par show ho rahi hai"
                            }, onError = { locationMessage = it })
                        } else {
                            locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        }
                    }, modifier = Modifier.weight(1f)) {
                        Text("Open Map", maxLines = 1, softWrap = false,
                            style = MaterialTheme.typography.labelLarge)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = {
                        backupMode = "export"
                        backupPassword = ""
                        showBackupDialog = true
                    }, modifier = Modifier.weight(1f)) { Text("Create backup", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium) }
                    OutlinedButton(onClick = {
                        backupMode = "restore"
                        backupPassword = ""
                        showBackupDialog = true
                    }, modifier = Modifier.weight(1f)) { Text("Restore backup", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium) }
                }
                OutlinedButton(
                    onClick = { showInventory = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Products & Inventory  •  ${products.size} items  •  ${products.count { it.isLowStock }} low stock",
                    maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge) }
                Text(backupStatus, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(locationMessage, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                if (activeScreen == "map") {
                    if (showMap) {
                        // Keep every saved shop available to the map. A 10 km
                        // GPS filter hid valid saved locations from the map source.
                        val nearbyShops = shops
                        val mapSearchResults = nearbyShops.filter {
                            it.name.contains(searchQuery, ignoreCase = true) ||
                                it.owner.contains(searchQuery, ignoreCase = true) ||
                                it.phone.contains(searchQuery, ignoreCase = true)
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            MapPanel(
                                shops = nearbyShops,
                                onMapError = { message -> mapLoadMessage = "Map error: $message" },
                                onMapRequestStarted = { mapLoadMessage = "Map server se data request shuru ho gayi hai..." },
                                onStyleLoaded = { mapLoadMessage = "Map style load ho gaya; tiles render hone ka intezar..." },
                                onMapRendered = { mapLoadMessage = "Map tiles render ho gaye" },
                                refreshTrigger = mapRefreshTrigger,
                                gpsRecenterTrigger = gpsRecenterTrigger,
                                currentLocation = currentLocation,
                                onBoundsChanged = { visibleMapBounds = it },
                                onMapTap = {
                                    selectedPoint = it
                                    locationMessage = "Location selected. Naya dukandar add karne ke liye map ko 5 seconds hold karein."
                                },
                                onMapLongPress = {
                                    selectedPoint = it
                                    pendingShopPoint = it
                                    showAddShopPrompt = true
                                    locationMessage = "Location pin select ho gayi. Add Dukandar dabayein."
                                },
                                pendingPoint = pendingShopPoint,
                                onShopTap = { shop ->
                                    focusedShop = shop
                                    selectedPoint = LatLng(shop.latitude, shop.longitude)
                                    selectedShop = shop
                                    searchQuery = ""
                                    showShopDetails = false
                                    scope.launch {
                                        selectedTransactions = withContext(Dispatchers.IO) { database.getTransactions(shop.id) }
                                    }
                                },
                                focusedShop = focusedShop,
                                routeRequest = mapRouteRequest,
                                selectedRoutePoints = navigationRoutePoints,
                                onRouteStatus = { locationMessage = it },
                                onRoutesReady = { routes ->
                                    availableRoutes = routes
                                    selectedRouteIndex = 0
                                    navigationRoutePoints = routes.firstOrNull()?.points.orEmpty()
                                    navigationRouteOffline = routes.firstOrNull()?.isOffline ?: false
                                    navigationDestination = mapRouteRequest?.first ?: navigationDestination
                                    navigationRouteIndex = 0
                                    navigationCompleted = false
                                    navigationInstruction = "Route tayyar hai"
                                    mapRouteRequest = null
                                },
                                navigationActive = navigationActive,
                                navigationBearing = navigationBearing,
                                darkMode = darkTheme,
                                modifier = Modifier.fillMaxSize()
                            )
                            OutlinedButton(
                                onClick = {
                                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                    if (fine || coarse) {
                                        locationMessage = "GPS se current location mil rahi hai..."
                                        requestCurrentLocation(context, onLocation = { location ->
                                            focusedShop = null
                                            currentLocation = LatLng(location.latitude, location.longitude)
                                            gpsRecenterTrigger++
                                            locationMessage = "Current GPS location map par show ho rahi hai"
                                        }, onError = { locationMessage = it })
                                    } else {
                                        locationPermission.launch(arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        ))
                                    }
                                },
                                modifier = Modifier.align(Alignment.BottomEnd)
                                    .padding(end = 10.dp, bottom = 135.dp).height(36.dp)
                            ) {
                                Icon(Icons.Default.MyLocation, contentDescription = "My location")
                                Text("Location", maxLines = 1, softWrap = false,
                                    style = MaterialTheme.typography.labelSmall)
                            }
                            Column(
                                modifier = Modifier.align(Alignment.TopStart)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            showMapShopList = !showMapShopList
                                            searchQuery = ""
                                            if (shops.isEmpty()) scope.launch { refreshShops() }
                                        },
                                        modifier = Modifier.height(36.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 0.dp)
                                    ) {
                                        Icon(Icons.Default.Search, contentDescription = "Dukandar list",
                                            modifier = Modifier.height(16.dp))
                                        Text(if (showMapShopList) "Hide list" else "Search shops",
                                            maxLines = 1, softWrap = false,
                                            style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            mapLoadMessage = "Map dobara load karne ki request bheji ja rahi hai..."
                                            Handler(Looper.getMainLooper()).postDelayed({
                                                if (mapLoadMessage == "Map dobara load karne ki request bheji ja rahi hai...") {
                                                    mapLoadMessage = "Refresh request ke 10 seconds baad bhi map server ka response nahi mila."
                                                }
                                            }, 10_000)
                                            mapRefreshTrigger++
                                        },
                                        modifier = Modifier.height(36.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 0.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Refresh map",
                                            modifier = Modifier.height(16.dp))
                                        Text("Refresh", maxLines = 1, softWrap = false,
                                            style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                AnimatedVisibility(
                                    visible = showMapShopList || searchQuery.isNotBlank(),
                                    enter = fadeIn() + slideInVertically { -it / 4 },
                                    exit = fadeOut() + slideOutVertically { -it / 4 }
                                ) {
                                    Card(modifier = Modifier.fillMaxWidth().animateContentSize()) {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            items(mapSearchResults, key = { it.id }) { shop ->
                                                ShopRow(shop = shop, onClick = {
                                                    selectedPoint = LatLng(shop.latitude, shop.longitude)
                                                    selectedShop = shop
                                                    focusedShop = shop
                                                    searchQuery = ""
                                                    showMapShopList = false
                                                    showShopDetails = false
                                                    scope.launch {
                                                        selectedTransactions = withContext(Dispatchers.IO) {
                                                            database.getTransactions(shop.id)
                                                        }
                                                    }
                                                })
                                            }
                                        }
                                    }
                                }
                            }
                            if (navigationRoutePoints.isNotEmpty()) {
                                Card(
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                        .fillMaxWidth().padding(10.dp).animateContentSize(),
                                    shape = RoundedCornerShape(22.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    if (navigationCompleted) "Manzil par pohanch gaye"
                                                    else if (navigationActive) "Navigation chal rahi hai"
                                                    else "Route ready",
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                Text(
                                                    if (navigationRouteOffline) "Offline route • downloaded road data"
                                                    else "Online route • GPS live tracking",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            TextButton(onClick = {
                                                navigationActive = false
                                                navigationCompleted = false
                                                navigationRoutePoints = emptyList()
                                                availableRoutes = emptyList()
                                                selectedRouteIndex = 0
                                                navigationDestination = null
                                                navigationRouteIndex = 0
                                            }) { Text("Close") }
                                        }
                                        if (!navigationActive && !navigationCompleted && availableRoutes.isNotEmpty()) {
                                            Text("Available routes", style = MaterialTheme.typography.titleSmall)
                                            availableRoutes.forEachIndexed { index, route ->
                                                OutlinedButton(onClick = {
                                                    selectedRouteIndex = index
                                                    navigationRoutePoints = route.points
                                                    navigationRouteOffline = route.isOffline
                                                }, modifier = Modifier.fillMaxWidth()) {
                                                    Text((if (selectedRouteIndex == index) "✓ Selected  " else "Select  ") +
                                                        "Route ${index + 1} • ${NavigationEngine.formatDistance(route.distanceMeters)} • ${kotlin.math.ceil(route.durationSeconds / 60.0).toInt()} min")
                                                }
                                            }
                                        }
                                        if (navigationActive) {
                                            Text(navigationInstruction, style = MaterialTheme.typography.titleLarge)
                                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(NavigationEngine.formatDistance(navigationRemainingMeters),
                                                        style = MaterialTheme.typography.titleMedium)
                                                    Text("Remaining", style = MaterialTheme.typography.labelSmall)
                                                }
                                                Column(Modifier.weight(1f)) {
                                                    Text("${NavigationEngine.etaMinutes(navigationRemainingMeters)} min",
                                                        style = MaterialTheme.typography.titleMedium)
                                                    Text("Estimated time", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { navigationActive = false; navigationCompleted = false },
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text("Stop navigation") }
                                        } else if (navigationCompleted) {
                                            Text("Aap apni manzil par pohanch chuke hain.")
                                        } else {
                                            Text("Road route map par ready hai. Start dabayein.",
                                                style = MaterialTheme.typography.bodySmall)
                                            Button(
                                                onClick = {
                                                    navigationCompleted = false
                                                    navigationRouteIndex = 0
                                                    val hasFine = ContextCompat.checkSelfPermission(
                                                        context, Manifest.permission.ACCESS_FINE_LOCATION
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (hasFine) {
                                                        navigationActive = true
                                                        navigationInstruction = "Navigation shuru ho gayi. GPS signal ka intezar karein."
                                                    } else {
                                                        pendingNavigationStart = true
                                                        locationPermission.launch(arrayOf(
                                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                                        ))
                                                    }
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) { Text("Start Navigation") }
                                        }
                                    }
                                }
                            } else if (showAddShopPrompt && pendingShopPoint != null) {
                                Card(
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                        .fillMaxWidth().padding(10.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Location selected", style = MaterialTheme.typography.titleSmall)
                                        Text("%.5f, %.5f".format(pendingShopPoint!!.latitude, pendingShopPoint!!.longitude),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { pendingShopPoint = null; showAddShopPrompt = false },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Cancel") }
                                            Button(
                                                onClick = { selectedPoint = pendingShopPoint!!; showAddShopPrompt = false; showAddDialog = true },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Add Dukandar") }
                                        }
                                    }
                                }
                            } else if (selectedShop != null && focusedShop?.id == selectedShop?.id) {
                                val shop = selectedShop!!
                                Card(
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                        .fillMaxWidth().padding(10.dp).animateContentSize(),
                                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(shop.displayName, style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1)
                                                Text("Shop selected", style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            TextButton(onClick = { focusedShop = null; selectedShop = null }) {
                                                Text("Close", maxLines = 1, softWrap = false)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            OutlinedButton(onClick = { showShopDetails = true },
                                                modifier = Modifier.weight(1f).height(34.dp),
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                                                Text("Details", maxLines = 1, softWrap = false,
                                                    style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(onClick = {
                                                showEditShopDialog = true
                                            }, modifier = Modifier.weight(1f).height(34.dp),
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                                                Text("Edit", maxLines = 1, softWrap = false,
                                                    style = MaterialTheme.typography.labelSmall)
                                            }
                                            Button(onClick = {
                                                transactionType = "SALE"
                                                showTransactionDialog = true
                                            }, modifier = Modifier.weight(1f).height(34.dp),
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                                                Text("Sale", maxLines = 1, softWrap = false,
                                                    style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(onClick = {
                                                transactionType = "PAYMENT"
                                                showTransactionDialog = true
                                            }, modifier = Modifier.weight(1f).height(34.dp),
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                                                Text("Payment", maxLines = 1, softWrap = false,
                                                    style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(onClick = {
                                                requestShopDirections(shop)
                                            }, modifier = Modifier.weight(1f).height(34.dp),
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                                                Text("Direction", maxLines = 1, softWrap = false,
                                                    style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(onClick = { deleteShopTarget = shop },
                                                modifier = Modifier.weight(1f).height(34.dp),
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                                                Text("Delete", maxLines = 1, softWrap = false,
                                                    style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            } else Card(
                                modifier = Modifier.align(Alignment.BottomCenter)
                                    .fillMaxWidth().padding(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Saved dukandar: ${nearbyShops.size}",
                                        style = MaterialTheme.typography.labelMedium)
                                    OutlinedButton(
                                        onClick = {
                                            val bounds = visibleMapBounds
                                            if (bounds == null) {
                                                offlineMapStatus = "Map abhi load ho raha hai; thori dair baad try karein."
                                            } else {
                                                offlineMapDownloading = true
                                                offlineMapStatus = "Offline map download shuru ho raha hai..."
                                                OfflineMapDownloader.start(context, bounds,
                                                    onProgress = { message -> offlineMapStatus = message },
                                                    onFinished = { message ->
                                                        offlineMapStatus = message
                                                        offlineMapDownloading = false
                                                    })
                                            }
                                        },
                                        enabled = !offlineMapDownloading && visibleMapBounds != null,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (offlineMapDownloading) "Downloading map area..."
                                            else "Download offline map area", maxLines = 1, softWrap = false)
                                    }
                                    if (offlineMapDownloading || offlineMapStatus != "Offline map: current area download karein") {
                                        Text(offlineMapStatus, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    } else {
                        Card(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                            Column(Modifier.fillMaxSize().padding(16.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                val errorText = mapInitializationError ?: "Map initialize nahi ho saka."
                                SelectionContainer { Text(errorText) }
                                TextButton(onClick = {
                                    clipboardManager.setText(AnnotatedString(errorText))
                                }) { Text("Copy error") }
                            }
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryValue("Sales", shops.sumOf { it.totalSales }, Modifier.weight(1f))
                        SummaryValue("Received", shops.sumOf { it.totalPaid }, Modifier.weight(1f))
                        SummaryValue("Due", shops.sumOf { it.balance }, Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search shop, owner or phone") },
                        singleLine = true
                    )
                    Text("Saved dukandar", style = MaterialTheme.typography.titleMedium)
                    if (shops.isEmpty()) {
                        Card(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Abhi koi dukandar save nahi hua")
                                Text("Add button se pehle dukandar ki location save karein.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredShops, key = { it.id }) { shop ->
                                ShopRow(shop = shop, onClick = {
                                    selectedPoint = LatLng(shop.latitude, shop.longitude)
                                    selectedShop = shop
                                    focusedShop = shop
                                    activeScreen = "map"
                                    showMap = true
                                    showShopDetails = false
                                    showSavedShopDialog = false
                                    showMapShopList = false
                                    searchQuery = ""
                                    scope.launch {
                                        selectedTransactions = withContext(Dispatchers.IO) { database.getTransactions(shop.id) }
                                    }
                                })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSavedShopDialog) {
        AlertDialog(
            onDismissRequest = { showSavedShopDialog = false },
            title = { Text("Saved Dukandar (${shops.size})") },
            text = {
                if (shops.isEmpty()) {
                    Text("Abhi koi dukandar save nahi hua.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(shops, key = { it.id }) { shop ->
                            ShopRow(shop = shop, onClick = {
                                selectedPoint = LatLng(shop.latitude, shop.longitude)
                                selectedShop = shop
                                focusedShop = shop
                                activeScreen = "map"
                                showMap = true
                                showShopDetails = false
                                showSavedShopDialog = false
                                showMapShopList = false
                                searchQuery = ""
                                scope.launch {
                                    selectedTransactions = withContext(Dispatchers.IO) {
                                        database.getTransactions(shop.id)
                                    }
                                }
                            })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSavedShopDialog = false }) { Text("Close") }
            }
        )
    }

    if (showInventory) {
        InventoryDialog(
            products = products,
            onDismiss = { showInventory = false },
            onSaveProduct = { product ->
                scope.launch {
                    val result = runCatching { withContext(Dispatchers.IO) { database.saveProduct(product) } }
                    if (result.isSuccess) refreshProducts()
                    else locationMessage = "Product save nahi hua: ${result.exceptionOrNull()?.message}"
                }
            },
            onAdjustStock = { productId, quantity, type, note ->
                scope.launch {
                    val result = runCatching {                        withContext(Dispatchers.IO) { database.adjustStock(productId, quantity, type, note) }
                    }
                    if (result.isSuccess) refreshProducts()
                    else locationMessage = "Stock update nahi hua: ${result.exceptionOrNull()?.message}"
                }
            }
        )
    }

    if (showShopDetails && selectedShop != null) {
        ShopDetailDialog(
            shop = selectedShop!!,
            transactions = selectedTransactions,
            onDismiss = { showShopDetails = false },
            onEdit = {
                showShopDetails = false
                showEditShopDialog = true
            },
            onAddSale = {
                transactionType = "SALE"
                showShopDetails = false
                showTransactionDialog = true
            },
            onAddPayment = {
                transactionType = "PAYMENT"
                showShopDetails = false
                showTransactionDialog = true
            },
            onCameraPhoto = {
                showShopDetails = false
                cameraPhotoLauncher.launch(null)
            },
            onGalleryPhoto = {
                showShopDetails = false
                galleryPhotoLauncher.launch("image/*")
            },
            onDirections = {
                selectedShop?.let(::requestShopDirections)
                    ?: run { locationMessage = "Pehle dukandar select karein." }
            },
            onDelete = { deleteShopTarget = selectedShop; showShopDetails = false }
        )
    }

    if (deleteShopTarget != null) {
        val target = deleteShopTarget!!
        AlertDialog(
            onDismissRequest = { deleteShopTarget = null },
            title = { Text("Dukandar delete karein?") },
            text = { Text("${target.displayName} aur is ke sale/payment records is phone se delete ho jayenge. Yeh action wapas nahi hoga.") },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                database.deleteShop(target.id)
                                target.photoPath?.let { File(it).delete() }
                            }
                            refreshShops()
                            selectedShop = null
                            selectedTransactions = emptyList()
                            focusedShop = null
                            deleteShopTarget = null
                            locationMessage = "Dukandar delete ho gaya"
                        }.onFailure {
                            deleteShopTarget = null
                            locationMessage = "Delete nahi hua: ${it.message}"
                        }
                    }
                }) { Text("Delete") }
            },
            dismissButton = { OutlinedButton(onClick = { deleteShopTarget = null }) { Text("Cancel") } }
        )
    }

    if (showEditShopDialog && selectedShop != null) {
        EditShopDialog(
            shop = selectedShop!!,
            onDismiss = { showEditShopDialog = false },
            onSave = { name, owner, phone, notes, categoryKey ->
                val current = selectedShop!!
                scope.launch {
                    withContext(Dispatchers.IO) {
                        database.updateShop(current.copy(name = name, owner = owner, phone = phone, notes = notes, categoryKey = categoryKey))
                    }
                    val updatedShops = withContext(Dispatchers.IO) { database.getShops() }
                    shops = updatedShops
                    selectedShop = updatedShops.firstOrNull { it.id == current.id }
                    showEditShopDialog = false
                    showShopDetails = true
                    locationMessage = "Shop details update ho gayi hain"
                }
            }
        )
    }

    if (showTransactionDialog && selectedShop != null) {
        TransactionEntryDialog(
            type = transactionType,
            onDismiss = { showTransactionDialog = false },
            onSave = { amount, quantity, unitPrice, note ->
                val shopId = selectedShop!!.id
                scope.launch {
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            if (transactionType == "SALE") {
                                database.addSale(shopId, amount, quantity, unitPrice, note)
                            } else {
                                database.addPayment(shopId, amount, note)
                            }
                        }
                    }
                    if (result.isSuccess) {
                        refreshShops()
                        selectedShop = shops.firstOrNull { it.id == shopId }
                        selectedTransactions = withContext(Dispatchers.IO) { database.getTransactions(shopId) }
                        showTransactionDialog = false
                        showShopDetails = true
                        locationMessage = if (transactionType == "SALE") "Sale record save ho gaya" else "Payment record save ho gaya"
                    } else {
                        locationMessage = "Record save nahi hua: ${result.exceptionOrNull()?.message}"
                    }
                }
            }
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text(if (backupMode == "export") "Create encrypted backup" else "Restore backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (backupMode == "export")
                            "Backup file ko doosray mobile mein transfer kar sakte hain. Password yaad rakhein; is ke baghair restore nahi hoga."
                        else
                            "Backup select karne ke baad isi password se unlock hoga. Existing shop IDs merge/update honge; doosri shops rahengi."
                    )
                    OutlinedTextField(
                        value = backupPassword,
                        onValueChange = { backupPassword = it },
                        label = { Text("Backup password (minimum 8 characters)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = backupPassword.length >= 8,
                    onClick = {
                        showBackupDialog = false
                        if (backupMode == "export") {
                            createBackupLauncher.launch("apna-karobar-backup.akb")
                        } else {
                            restoreBackupLauncher.launch(arrayOf("application/octet-stream", "application/zip", "*/*"))
                        }
                    }
                ) { Text(if (backupMode == "export") "Choose save location" else "Choose backup file") }
            },
            dismissButton = { OutlinedButton(onClick = { showBackupDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddDialog) {
        AddShopDialog(
            point = selectedPoint,
            onDismiss = { showAddDialog = false; pendingShopPoint = null },
            onSave = { name, owner, phone, notes, point, categoryKey ->
                scope.launch {
                    withContext(Dispatchers.IO) {
                        database.insertShop(
                            Shop(
                                name = name,
                                owner = owner,
                                phone = phone,
                                latitude = point.latitude,
                                longitude = point.longitude,
                                notes = notes,
                                categoryKey = categoryKey
                            )
                        )
                    }
                    refreshShops()
                    selectedPoint = point
                    locationMessage = "Shop location phone mein save ho gayi"
                    showAddDialog = false
                    pendingShopPoint = null
                    showAddShopPrompt = false
                }
            }
        )
    }
}




@Composable
private fun SummaryValue(label: String, amount: Double, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Rs ${amount.toInt()}", style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun EditShopDialog(
    shop: Shop,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember(shop.id) { mutableStateOf(shop.name) }
    var owner by remember(shop.id) { mutableStateOf(shop.owner) }
    var phone by remember(shop.id) { mutableStateOf(shop.phone) }
    var notes by remember(shop.id) { mutableStateOf(shop.notes) }
    var categoryKey by remember(shop.id) { mutableStateOf(shop.categoryKey) }
    val selectedCategory = ShopCategories.find(categoryKey)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit shop details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("GPS location: %.5f, %.5f".format(shop.latitude, shop.longitude),
                    style = MaterialTheme.typography.labelSmall)
                OutlinedTextField(name, { name = it }, label = { Text("Shop name") }, singleLine = true)
                OutlinedTextField(owner, { owner = it }, label = { Text("Owner name") }, singleLine = true)
                OutlinedTextField(phone, { phone = it }, label = { Text("Phone number") }, singleLine = true)
                Text("Business icon", style = MaterialTheme.typography.labelLarge)
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text("${selectedCategory.icon}  ${selectedCategory.title}",
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        style = MaterialTheme.typography.titleSmall)
                }
                LazyColumn(modifier = Modifier.fillMaxWidth().height(170.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(ShopCategories.all.chunked(2), key = { it.first().key }) { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { category ->
                                val selected = category.key == categoryKey
                                if (selected) Button(
                                    onClick = { categoryKey = category.key },
                                    modifier = Modifier.weight(1f)
                                ) { Text("${category.icon} ${category.title}", style = MaterialTheme.typography.labelSmall) }
                                else OutlinedButton(
                                    onClick = { categoryKey = category.key },
                                    modifier = Modifier.weight(1f)
                                ) { Text("${category.icon} ${category.title}", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Address / notes") })
            }
        },
        confirmButton = { Button(onClick = { onSave(name, owner, phone, notes, categoryKey) }) { Text("Save changes") } },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ShopDetailDialog(
    shop: Shop,
    transactions: List<ShopTransaction>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onAddSale: () -> Unit,
    onAddPayment: () -> Unit,
    onCameraPhoto: () -> Unit,
    onGalleryPhoto: () -> Unit,
    onDirections: () -> Unit,
    onDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(shop.displayName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val photo = remember(shop.photoPath) {
                    shop.photoPath?.let { path -> runCatching { BitmapFactory.decodeFile(path) }.getOrNull() }
                }
                if (photo != null) Image(bitmap = photo.asImageBitmap(), contentDescription = "Shop photo",
                    modifier = Modifier.fillMaxWidth().height(140.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onCameraPhoto, modifier = Modifier.weight(1f)) { Text("Camera") }
                    OutlinedButton(onClick = onGalleryPhoto, modifier = Modifier.weight(1f)) { Text("Gallery") }
                }
                Text("Owner: ${shop.owner.ifBlank { "Not added" }}")
                Text("Phone: ${shop.phone.ifBlank { "Not added" }}")
                Text("Total maal: Rs ${"%.2f".format(shop.totalSales)}")
                Text("Total payment: Rs ${"%.2f".format(shop.totalPaid)}")
                Text(
                    "Baqaya: Rs ${"%.2f".format(shop.balance)}",
                    color = if (shop.balance > 0) Color(0xFFB45309) else Color(0xFF16784A)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDirections, modifier = Modifier.weight(1f).height(38.dp)) {
                        Text("Directions", maxLines = 1, softWrap = false,
                            style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f).height(38.dp)) {
                        Text("Edit details", maxLines = 1, softWrap = false,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onAddSale, modifier = Modifier.weight(1f).height(38.dp)) {
                        Text("Add sale", maxLines = 1, softWrap = false,
                            style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(onClick = onAddPayment, modifier = Modifier.weight(1f).height(38.dp)) {
                        Text("Payment", maxLines = 1, softWrap = false,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) { Text("Delete shop") }
                Text("Transaction history", style = MaterialTheme.typography.titleSmall)
                if (transactions.isEmpty()) {
                    Text("Abhi koi sale ya payment record nahi.", style = MaterialTheme.typography.bodySmall)
                } else {
                    transactions.take(8).forEach { item ->
                        Text(
                            "${item.type}: Rs ${"%.2f".format(item.amount)}  •  ${java.text.SimpleDateFormat("dd MMM yy", java.util.Locale.getDefault()).format(java.util.Date(item.createdAt))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (item.type == "SALE") Color(0xFFB45309) else Color(0xFF16784A)
                        )
                        if (item.note.isNotBlank()) Text(item.note, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = { OutlinedButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun TransactionEntryDialog(
    type: String,
    onDismiss: () -> Unit,
    onSave: (Double, Double, Double, String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var unitPrice by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val parsedAmount = amount.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (type == "SALE") "Add maal / sale" else "Record payment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text(if (type == "SALE") "Total sale amount (Rs)" else "Payment amount (Rs)") },
                    singleLine = true
                )
                if (type == "SALE") {
                    OutlinedTextField(value = quantity, onValueChange = { quantity = it },
                        label = { Text("Quantity (optional)") }, singleLine = true)
                    OutlinedTextField(value = unitPrice, onValueChange = { unitPrice = it },
                        label = { Text("Unit price (optional)") }, singleLine = true)
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") })
            }
        },
        confirmButton = {
            Button(
                enabled = parsedAmount > 0,
                onClick = {
                    onSave(
                        parsedAmount,
                        quantity.toDoubleOrNull() ?: 0.0,
                        unitPrice.toDoubleOrNull() ?: 0.0,
                        note
                    )
                }
            ) { Text("Save record") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun MapPanel(
    shops: List<Shop>,
    onMapError: (String) -> Unit,
    onMapRequestStarted: () -> Unit,
    onStyleLoaded: () -> Unit,
    onMapRendered: () -> Unit,
    refreshTrigger: Int,
    gpsRecenterTrigger: Int,
    currentLocation: LatLng?,
    pendingPoint: LatLng?,
    onBoundsChanged: (LatLngBounds) -> Unit,
    onMapTap: (LatLng) -> Unit,
    onMapLongPress: (LatLng) -> Unit,
    onShopTap: (Shop) -> Unit,
    focusedShop: Shop?,
    routeRequest: Pair<Shop, Int>?,
    selectedRoutePoints: List<LatLng>,
    onRouteStatus: (String) -> Unit,
    onRoutesReady: (List<RouteOption>) -> Unit,
    navigationActive: Boolean,
    navigationBearing: Double,
    darkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // Keep one native MapView for the full lifetime of this map screen.
    // Creating it in AndroidView.factory and then changing Compose state from
    // that factory caused the lifecycle effect to dispose/recreate around the
    // same native view, leaving its renderer without a stable lifecycle.
    val mapView = remember(context) { FiveSecondHoldMapView(context) }
    var loadedStyle by remember { mutableStateOf<Style?>(null) }
    var styleInitialized by remember { mutableStateOf(false) }
    var directionStatus by remember { mutableStateOf("Dukandar select karein, phir Direction dabayein.") }
    var routeLoading by remember { mutableStateOf(false) }
    val mapScope = rememberCoroutineScope()

    AndroidView(
        modifier = modifier,
        factory = {
            mapView.apply {
                onCreate(Bundle())
                addOnWillStartLoadingMapListener { onMapRequestStarted() }
                addOnDidFinishLoadingMapListener { onMapRendered() }
                addOnDidFailLoadingMapListener { message -> onMapError(message) }

                var mapRequestIssued = false
                fun requestMapWhenAttached() {
                    if (mapRequestIssued || !isAttachedToWindow) return
                    mapRequestIssued = true
                    getMapAsync { map ->
                        map.cameraPosition = CameraPosition.Builder()
                            .target(currentLocation ?: LatLng(24.8607, 67.0011))
                            .zoom(if (currentLocation != null) 14.0 else 11.0)
                            .build()
                        map.addOnCameraIdleListener {
                            onBoundsChanged(map.projection.visibleRegion.latLngBounds)
                        }
                        map.setStyle(if (darkMode) "https://tiles.openfreemap.org/styles/dark" else "https://tiles.openfreemap.org/styles/liberty") { style ->
                            loadedStyle = style
                            styleInitialized = true
                            installMapStyleLayers(style, shops)
                            onStyleLoaded()
                            onBoundsChanged(map.projection.visibleRegion.latLngBounds)
                        }
                        var suppressClickUntil = 0L
                        mapView.onFiveSecondHold = { x, y ->
                            val point = map.projection.fromScreenLocation(
                                android.graphics.PointF(x, y)
                            )
                            val existingShop = shops.firstOrNull { shop ->
                                val marker = map.projection.toScreenLocation(
                                    LatLng(shop.latitude, shop.longitude)
                                )
                                kotlin.math.hypot(
                                    (marker.x - x).toDouble(),
                                    (marker.y - y).toDouble()
                                ) <= 48.0
                            }
                            suppressClickUntil = android.os.SystemClock.uptimeMillis() + 900L
                            if (existingShop != null) onShopTap(existingShop)
                            else onMapLongPress(point)
                        }
                        map.addOnMapClickListener { point ->
                            if (android.os.SystemClock.uptimeMillis() < suppressClickUntil) {
                                suppressClickUntil = 0L
                                return@addOnMapClickListener true
                            }
                            val tapped = shops.firstOrNull { shop ->
                                val screen = map.projection.toScreenLocation(LatLng(shop.latitude, shop.longitude))
                                val tap = map.projection.toScreenLocation(point)
                                kotlin.math.hypot((screen.x - tap.x).toDouble(), (screen.y - tap.y).toDouble()) <= 48.0
                            }
                            if (tapped != null) onShopTap(tapped) else onMapTap(point)
                            true
                        }
                    }
                }

                addOnAttachStateChangeListener(object : android.view.View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(view: android.view.View) {
                        view.post { requestMapWhenAttached() }
                    }
                    override fun onViewDetachedFromWindow(view: android.view.View) = Unit
                })
                if (isAttachedToWindow) post { requestMapWhenAttached() }
            }
        },
        update = { }
    )

    LaunchedEffect(refreshTrigger) {
        if (refreshTrigger == 0) return@LaunchedEffect
        loadedStyle = null
        mapView.getMapAsync { map ->
            map.setStyle("https://tiles.openfreemap.org/styles/liberty") { style ->
                loadedStyle = style
                installShopLayers(style, shops)
                style.addSource(
                    GeoJsonSource(
                        "user-location-source",
                        FeatureCollection.fromFeatures(emptyList<Feature>())
                    )
                )
                style.addLayer(
                    CircleLayer("user-location-point", "user-location-source").withProperties(
                        circleColor("#2563EB"),
                        circleRadius(9f),
                        circleStrokeColor("#FFFFFF"),
                        circleStrokeWidth(3f)
                    )
                )
                style.addSource(
                    GeoJsonSource("pending-source", FeatureCollection.fromFeatures(emptyList<Feature>()))
                )
                style.addSource(GeoJsonSource("route-source", FeatureCollection.fromFeatures(emptyList<Feature>())))
                style.addLayer(LineLayer("route-line", "route-source").withProperties(
                    lineColor("#176B4A"), lineWidth(5f)
                ))
                style.addLayer(
                    CircleLayer("pending-location-point", "pending-source").withProperties(
                        circleColor("#E53935"),
                        circleRadius(12f),
                        circleStrokeColor("#FFFFFF"),
                        circleStrokeWidth(3f)
                    )
                )
                onStyleLoaded()
                onBoundsChanged(map.projection.visibleRegion.latLngBounds)
            }
        }
    }

    LaunchedEffect(shops, loadedStyle) {
        val style = loadedStyle ?: return@LaunchedEffect
        ShopCategories.all.forEach { category ->
            val features = shops.filter {
                ShopCategories.find(it.categoryKey).key == category.key &&
                    it.latitude.isFinite() && it.longitude.isFinite() &&
                    it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
            }.map { shop ->
                Feature.fromGeometry(Point.fromLngLat(shop.longitude, shop.latitude)).apply {
                    addStringProperty("name", shop.displayName.ifBlank { "Dukandar" })
                }
            }
            (style.getSource("shops-source-${category.key}") as? GeoJsonSource)
                ?.setGeoJson(FeatureCollection.fromFeatures(features))
        }
    }

    LaunchedEffect(darkMode) {
        if (!styleInitialized) return@LaunchedEffect
        mapView.getMapAsync { map ->
            map.setStyle(
                if (darkMode) "https://tiles.openfreemap.org/styles/dark"
                else "https://tiles.openfreemap.org/styles/liberty"
            ) { style ->
                loadedStyle = style
                installMapStyleLayers(style, shops)
                onStyleLoaded()
                onBoundsChanged(map.projection.visibleRegion.latLngBounds)
            }
        }
    }

    LaunchedEffect(selectedRoutePoints, loadedStyle) {
        val style = loadedStyle ?: return@LaunchedEffect
        val source = style.getSource("route-source") as? GeoJsonSource ?: return@LaunchedEffect
        source.setGeoJson(if (selectedRoutePoints.size >= 2) Feature.fromGeometry(LineString.fromLngLats(selectedRoutePoints.map {
            org.maplibre.geojson.Point.fromLngLat(it.longitude, it.latitude)
        })) else FeatureCollection.fromFeatures(emptyList<Feature>()))
    }

    LaunchedEffect(routeRequest?.second, loadedStyle) {
        val request = routeRequest ?: return@LaunchedEffect
        val destination = request.first
        val origin = currentLocation
        val style = loadedStyle
        if (origin == null) {
            onRouteStatus("Direction ke liye GPS location chahiye. Location permission allow karke GPS on karein.")
            return@LaunchedEffect
        }
        if (style == null) return@LaunchedEffect
        routeLoading = true
        directionStatus = "Road route load ho raha hai..."
        onRouteStatus(directionStatus)
        // Prefer the online road router when internet is available: it covers
        // destinations far outside the downloaded offline graph. If it fails or
        // there is no internet, immediately try the locally downloaded road graph.
        val routeResult = withContext(Dispatchers.IO) {
            runCatching {
                val connectivity = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                val network = connectivity.activeNetwork
                val capabilities = network?.let { connectivity.getNetworkCapabilities(it) }
                val hasInternet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                var onlineFailure: String? = null
                if (hasInternet) {
                    try {
                        val url = URL("https://router.project-osrm.org/route/v1/driving/${origin.longitude},${origin.latitude};${destination.longitude},${destination.latitude}?alternatives=3&overview=full&geometries=geojson")
                        val connection = (url.openConnection() as HttpURLConnection).apply {
                            connectTimeout = 5000
                            readTimeout = 7000
                            requestMethod = "GET"
                        }
                        try {
                            require(connection.responseCode in 200..299) {
                                "Online routing HTTP ${connection.responseCode}"
                            }
                            val body = connection.inputStream.bufferedReader().use { it.readText() }
                            val root = JSONObject(body)
                            require(root.optString("code") == "Ok") {
                                root.optString("message", "Online road route nahi mila")
                            }
                            val routeArray = root.getJSONArray("routes")
                            val alternatives = (0 until routeArray.length()).mapNotNull { routeIndex ->
                                val route = routeArray.getJSONObject(routeIndex)
                                val coordinates = route.getJSONObject("geometry").getJSONArray("coordinates")
                                val points = (0 until coordinates.length()).map { index ->
                                    val pair = coordinates.getJSONArray(index)
                                    LatLng(pair.getDouble(1), pair.getDouble(0))
                                }
                                if (points.size < 2) null else RouteOption(points,
                                    route.optDouble("distance", 0.0), route.optDouble("duration", 0.0))
                            }
                            require(alternatives.isNotEmpty()) { "Router ne valid road route nahi diya" }
                            return@runCatching alternatives to false
                        } finally {
                            connection.disconnect()
                        }
                    } catch (error: Exception) {
                        onlineFailure = error.message ?: "Online route unavailable"
                    }
                }
                val offlinePoints = OfflineRoadRouter.route(
                    context, origin, LatLng(destination.latitude, destination.longitude)
                )
                if (offlinePoints != null) {
                    val distanceMeters = offlinePoints.zipWithNext().sumOf { (a, b) ->
                        val result = FloatArray(1)
                        android.location.Location.distanceBetween(a.latitude, a.longitude, b.latitude, b.longitude, result)
                        result[0].toDouble()
                    }
                    listOf(RouteOption(offlinePoints, distanceMeters, distanceMeters / 8.33, true)) to true
                } else {
                    val reason = if (!hasInternet) {
                        "Offline route nahi mila. Manzil downloaded offline road area se bahar ho sakti hai; internet on karein ya us ilaqay ka road data download karein."
                    } else {
                        "Online route: ${onlineFailure ?: "unavailable"}. Downloaded offline road area mein bhi route nahi mila."
                    }
                    error(reason)
                }
            }
        }
        val routeData = routeResult.onFailure {
            directionStatus = "Direction fail: ${it.message ?: "Downloaded area mein road route nahi mila"}"
            onRouteStatus(directionStatus)
        }.getOrNull()
        if (routeData != null) {
            val routes = routeData.first
            val primary = routes.first()
            mapView.getMapAsync { map ->
                val midpoint = primary.points[primary.points.size / 2]
                map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(midpoint, 14.5))
            }
            directionStatus = if (routeData.second) "Offline road route ready hai."
                else "${routes.size} online route option(s) ready hain."
            onRouteStatus(directionStatus)
            onRoutesReady(routes)
        }
        routeLoading = false
    }

    LaunchedEffect(pendingPoint, loadedStyle) {
        val style = loadedStyle ?: return@LaunchedEffect
        val source = style.getSource("pending-source") as? GeoJsonSource ?: return@LaunchedEffect
        if (pendingPoint == null) {
            source.setGeoJson(FeatureCollection.fromFeatures(emptyList<Feature>()))
        } else {
            source.setGeoJson(Feature.fromGeometry(Point.fromLngLat(
                pendingPoint.longitude, pendingPoint.latitude
            )))
        }
    }

    LaunchedEffect(focusedShop, loadedStyle) {
        val shop = focusedShop ?: return@LaunchedEffect
        loadedStyle ?: return@LaunchedEffect
        mapView.getMapAsync { map ->
            map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLngZoom(
                LatLng(shop.latitude, shop.longitude), 16.0
            ))
        }
    }

    LaunchedEffect(currentLocation, loadedStyle, focusedShop, gpsRecenterTrigger, navigationActive, navigationBearing) {
        val user = currentLocation ?: return@LaunchedEffect
        val style = loadedStyle ?: return@LaunchedEffect
        (style.getSource("user-location-source") as? GeoJsonSource)?.setGeoJson(
            Feature.fromGeometry(Point.fromLngLat(user.longitude, user.latitude))
        )
        if (focusedShop == null || navigationActive) {
            mapView.getMapAsync { map ->
                val camera = if (navigationActive) {
                    CameraPosition.Builder().target(user).zoom(17.0)
                        .bearing(navigationBearing).tilt(45.0).build()
                } else {
                    CameraPosition.Builder().target(user).zoom(15.0).build()
                }
                map.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newCameraPosition(camera))
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        var started = false
        var resumed = false
        var destroyed = false
        fun startView() {
            if (!started && !destroyed) {
                mapView.onStart()
                started = true
            }
        }
        fun resumeView() {
            startView()
            if (!resumed && !destroyed) {
                mapView.onResume()
                resumed = true
            }
        }
        fun pauseView() {
            if (resumed && !destroyed) {
                mapView.onPause()
                resumed = false
            }
        }
        fun stopView() {
            pauseView()
            if (started && !destroyed) {
                mapView.onStop()
                started = false
            }
        }
        fun destroyView() {
            if (!destroyed) {
                stopView()
                destroyed = true
                mapView.onDestroy()
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> startView()
                Lifecycle.Event.ON_RESUME -> resumeView()
                Lifecycle.Event.ON_PAUSE -> pauseView()
                Lifecycle.Event.ON_STOP -> stopView()
                Lifecycle.Event.ON_DESTROY -> destroyView()
                else -> Unit
            }
        }
        // Adding the observer replays the Activity's current state, including
        // START/RESUME when the map screen opens after the Activity is ready.
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            destroyView()
            loadedStyle = null
        }
    }
}

private class FiveSecondHoldMapView(context: android.content.Context) : MapView(context) {
    var onFiveSecondHold: ((Float, Float) -> Unit)? = null
    private val holdHandler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var holdTask: Runnable? = null

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                holdTask?.let(holdHandler::removeCallbacks)
                holdTask = Runnable { onFiveSecondHold?.invoke(downX, downY) }
                    .also { holdHandler.postDelayed(it, 5_000L) }
            }
            MotionEvent.ACTION_MOVE -> {
                if (kotlin.math.hypot(
                        (event.x - downX).toDouble(),
                        (event.y - downY).toDouble()
                    ) > touchSlop.toDouble()
                ) {
                    holdTask?.let(holdHandler::removeCallbacks)
                    holdTask = null
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                holdTask?.let(holdHandler::removeCallbacks)
                holdTask = null
            }
        }
        // Let MapLibre receive the original touch stream so panning and zooming
        // continue to work while the hold timer observes it.
        return super.dispatchTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        holdTask?.let(holdHandler::removeCallbacks)
        holdTask = null
        super.onDetachedFromWindow()
    }
}

private fun installMapStyleLayers(style: Style, shops: List<Shop>) {
    installShopLayers(style, shops)
    style.addSource(GeoJsonSource(
        "user-location-source",
        FeatureCollection.fromFeatures(emptyList<Feature>())
    ))
    style.addLayer(CircleLayer("user-location-point", "user-location-source").withProperties(
        circleColor("#2563EB"), circleRadius(9f),
        circleStrokeColor("#FFFFFF"), circleStrokeWidth(3f)
    ))
    style.addSource(GeoJsonSource("pending-source", FeatureCollection.fromFeatures(emptyList<Feature>())))
    style.addSource(GeoJsonSource("route-source", FeatureCollection.fromFeatures(emptyList<Feature>())))
    style.addLayer(LineLayer("route-line", "route-source").withProperties(
        lineColor("#176B4A"), lineWidth(5f)
    ))
    style.addLayer(CircleLayer("pending-location-point", "pending-source").withProperties(
        circleColor("#E53935"), circleRadius(12f),
        circleStrokeColor("#FFFFFF"), circleStrokeWidth(3f)
    ))
}

private fun installShopLayers(style: Style, shops: List<Shop>) {
    // Every saved shop gets its own persistent red map dot at its stored GPS point.
    // The map click handler resolves the tapped coordinate back to the matching
    // Shop record and opens that shop's existing details dialog.
    ShopCategories.all.forEach { category ->
        val sourceId = "shops-source-${category.key}"
        val layerId = "shops-dot-${category.key}"
        val features = shops.filter {
            ShopCategories.find(it.categoryKey).key == category.key &&
                it.latitude.isFinite() && it.longitude.isFinite() &&
                it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
        }.map { shop ->
            Feature.fromGeometry(Point.fromLngLat(shop.longitude, shop.latitude)).apply {
                addStringProperty("shopId", shop.id.toString())
                addStringProperty("name", shop.displayName.ifBlank { "Dukandar" })
            }
        }
        style.addSource(GeoJsonSource(sourceId, FeatureCollection.fromFeatures(features)))
        style.addLayer(
            CircleLayer(layerId, sourceId).withProperties(
                circleColor("#E53935"),
                circleRadius(5.5f),
                circleStrokeColor("#FFFFFF"),
                circleStrokeWidth(1.5f)
            )
        )
    }
}
@Composable
private fun ShopRow(shop: Shop, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Text(ShopCategories.find(shop.categoryKey).icon, modifier = Modifier.padding(8.dp),
                    style = MaterialTheme.typography.titleMedium)
            }
            Column(Modifier.weight(1f)) {
                Text(shop.displayName, style = MaterialTheme.typography.titleSmall)
                Text("%.5f, %.5f".format(shop.latitude, shop.longitude),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Rs ${shop.balance.toInt()} due", style = MaterialTheme.typography.labelMedium,
                color = if (shop.balance > 0) Color(0xFFB45309) else Color(0xFF16784A))
        }
    }
}

@Composable
private fun AddShopDialog(
    point: LatLng,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, LatLng, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var categoryKey by remember { mutableStateOf("kirana") }
    val selectedCategory = ShopCategories.find(categoryKey)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save shop location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Location: %.5f, %.5f".format(point.latitude, point.longitude),
                    style = MaterialTheme.typography.labelMedium)
                Text("Naam baad mein bhi add kar sakte hain.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(name, { name = it }, label = { Text("Shop name (optional)") }, singleLine = true)
                OutlinedTextField(owner, { owner = it }, label = { Text("Owner name") }, singleLine = true)
                OutlinedTextField(phone, { phone = it }, label = { Text("Phone number") }, singleLine = true)
                Text("Business icon — 50 categories", style = MaterialTheme.typography.labelLarge)
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text("${selectedCategory.icon}  ${selectedCategory.title}",
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        style = MaterialTheme.typography.titleSmall)
                }
                LazyColumn(modifier = Modifier.fillMaxWidth().height(190.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(ShopCategories.all.chunked(2), key = { it.first().key }) { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { category ->
                                val selected = category.key == categoryKey
                                if (selected) Button(
                                    onClick = { categoryKey = category.key },
                                    modifier = Modifier.weight(1f)
                                ) { Text("${category.icon} ${category.title}", style = MaterialTheme.typography.labelSmall) }
                                else OutlinedButton(
                                    onClick = { categoryKey = category.key },
                                    modifier = Modifier.weight(1f)
                                ) { Text("${category.icon} ${category.title}", style = MaterialTheme.typography.labelSmall) }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes") })
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, owner, phone, notes, point, categoryKey) }) {
                Text("Save on this phone")
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Suppress("MissingPermission")
private fun requestCurrentLocation(
    context: android.content.Context,
    onLocation: (Location) -> Unit,
    onError: (String) -> Unit
) {
    val manager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as LocationManager
    // A recent satellite fix is already a valid offline GPS location; reuse it
    // instead of making the user wait for another full cold-start fix.
    val cachedGps = runCatching {
        manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
    }.getOrNull()
    if (cachedGps != null &&
        System.currentTimeMillis() - cachedGps.time in 0..30000 &&
        (!cachedGps.hasAccuracy() || cachedGps.accuracy <= 100f)
    ) {
        onLocation(cachedGps)
        return
    }
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .filter { provider -> runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) }
    if (providers.isEmpty()) {
        onError("GPS band hai. Phone Settings mein Location/GPS on karein.")
        return
    }
    var finished = false
    val mainHandler = Handler(Looper.getMainLooper())
    lateinit var listener: LocationListener
    val timeout = Runnable {
        if (!finished) {
            finished = true
            runCatching { manager.removeUpdates(listener) }
            onError("GPS signal nahi mila. Khuli jagah par ja kar GPS dobara try karein.")
        }
    }
    listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (finished) return
            finished = true
            mainHandler.removeCallbacks(timeout)
            runCatching { manager.removeUpdates(this) }
            onLocation(location)
        }
    }
    mainHandler.postDelayed(timeout, 30000L)
    var requested = false
    providers.forEach { provider ->
        runCatching {
            manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
            requested = true
        }
    }
    if (!requested && !finished) {
        finished = true
        mainHandler.removeCallbacks(timeout)
        onError("GPS location service start nahi ho saki. Phone settings mein Location permission check karein.")
    }
}

@Suppress("MissingPermission")
private fun getLastKnownLocation(context: android.content.Context): Location? {
    val manager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as LocationManager
    val providers = manager.getProviders(true)
    return providers.mapNotNull { provider ->
        runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
    }.maxByOrNull { it.time }
}


@Composable
private fun InventoryDialog(
    products: List<Product>,
    onDismiss: () -> Unit,
    onSaveProduct: (Product) -> Unit,
    onAdjustStock: (Long, Double, String, String) -> Unit
) {
    var showProductForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Product?>(null) }
    var stockTarget by remember { mutableStateOf<Product?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Products & Inventory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${products.size} products  •  ${products.count { it.isLowStock }} low stock")
                Button(onClick = { editing = null; showProductForm = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Add product")
                }
                if (products.isEmpty()) Text("Abhi product catalogue khali hai.")
                else LazyColumn(modifier = Modifier.height(360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(products, key = { it.id }) { product ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(product.name, style = MaterialTheme.typography.titleSmall)
                                Text("SKU: ${product.sku.ifBlank { "—" }}  •  ${product.stockQuantity} ${product.unit}",
                                    style = MaterialTheme.typography.bodySmall)
                                Text("Purchase Rs ${product.purchasePrice}  |  Sale Rs ${product.salePrice}",
                                    style = MaterialTheme.typography.bodySmall)
                                Text(if (product.isLowStock) "LOW STOCK (minimum ${product.lowStockLevel})" else "Stock available",                                    color = if (product.isLowStock) Color(0xFFB45309) else Color(0xFF16784A),
                                    style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { editing = product; showProductForm = true }) { Text("Edit") }
                                    Button(onClick = { stockTarget = product }) { Text("Stock in/out") }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { OutlinedButton(onClick = onDismiss) { Text("Close") } }
    )
    if (showProductForm) {
        ProductFormDialog(product = editing, onDismiss = { showProductForm = false },
            onSave = { product -> onSaveProduct(product); showProductForm = false })
    }
    if (stockTarget != null) {
        StockAdjustDialog(product = stockTarget!!, onDismiss = { stockTarget = null },
            onSave = { quantity, type, note ->
                onAdjustStock(stockTarget!!.id, quantity, type, note)
                stockTarget = null
            })
    }
}

@Composable
private fun ProductFormDialog(product: Product?, onDismiss: () -> Unit, onSave: (Product) -> Unit) {
    var name by remember(product?.id) { mutableStateOf(product?.name ?: "") }
    var sku by remember(product?.id) { mutableStateOf(product?.sku ?: "") }
    var unit by remember(product?.id) { mutableStateOf(product?.unit ?: "pcs") }
    var purchase by remember(product?.id) { mutableStateOf(product?.purchasePrice?.toString() ?: "0") }
    var sale by remember(product?.id) { mutableStateOf(product?.salePrice?.toString() ?: "0") }
    var stock by remember(product?.id) { mutableStateOf(product?.stockQuantity?.toString() ?: "0") }
    var low by remember(product?.id) { mutableStateOf(product?.lowStockLevel?.toString() ?: "0") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (product == null) "Add product" else "Edit product") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Product name") }, singleLine = true)
                OutlinedTextField(sku, { sku = it }, label = { Text("SKU / barcode (optional)") }, singleLine = true)
                OutlinedTextField(unit, { unit = it }, label = { Text("Unit (pcs, kg, litre...)") }, singleLine = true)
                OutlinedTextField(purchase, { purchase = it }, label = { Text("Purchase cost (Rs)") }, singleLine = true)
                OutlinedTextField(sale, { sale = it }, label = { Text("Sale price (Rs)") }, singleLine = true)
                OutlinedTextField(stock, { stock = it }, label = { Text("Opening stock") }, singleLine = true, enabled = product == null)
                OutlinedTextField(low, { low = it }, label = { Text("Low-stock alert at") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank() && (purchase.toDoubleOrNull() ?: -1.0) >= 0 &&
                (sale.toDoubleOrNull() ?: -1.0) >= 0 && (stock.toDoubleOrNull() ?: -1.0) >= 0 &&
                (low.toDoubleOrNull() ?: -1.0) >= 0,
                onClick = {
                    onSave(Product(id = product?.id ?: 0, name = name, sku = sku, unit = unit,
                        purchasePrice = purchase.toDouble(), salePrice = sale.toDouble(),
                        stockQuantity = if (product == null) stock.toDouble() else product.stockQuantity,
                        lowStockLevel = low.toDouble(), createdAt = product?.createdAt ?: System.currentTimeMillis()))
                }) { Text("Save product") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun StockAdjustDialog(product: Product, onDismiss: () -> Unit, onSave: (Double, String, String) -> Unit) {
    var type by remember { mutableStateOf("IN") }
    var quantity by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Stock: ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Current stock: ${product.stockQuantity} ${product.unit}")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { type = "IN" }) { Text(if (type == "IN") "✓ Stock in" else "Stock in") }
                    OutlinedButton(onClick = { type = "OUT" }) { Text(if (type == "OUT") "✓ Stock out" else "Stock out") }
                }
                OutlinedTextField(quantity, { quantity = it }, label = { Text("Quantity") }, singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("Reason / note (optional)") })
            }
        },
        confirmButton = {
            Button(enabled = (quantity.toDoubleOrNull() ?: 0.0) > 0 &&
                (type != "OUT" || (quantity.toDoubleOrNull() ?: 0.0) <= product.stockQuantity),
                onClick = { onSave(quantity.toDouble(), type, note) }) { Text("Update stock") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } }
    )
}