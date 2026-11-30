package com.example.foodomer.ui.components.map

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.foodomer.database.entities.Food
import com.example.foodomer.utils.capitalize
import com.example.foodomer.utils.thousandGroupByDot
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.infowindow.InfoWindow
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File

private const val DEFAULT_CENTER_LAT = 10.7769
private const val DEFAULT_CENTER_LNG = 106.7009
private const val OSM_USER_AGENT = "Foodomer/1.0"
private const val OSM_CACHE_SENTINEL = ".osm_ua_foodomer_1_0"

private fun ensureOsmConfigured(context: Context) {
    val config = Configuration.getInstance()
    config.userAgentValue = OSM_USER_AGENT
    val baseDir = File(context.cacheDir, "osmdroid").apply { mkdirs() }
    val tileDir = File(baseDir, "tiles")
    val sentinel = File(baseDir, OSM_CACHE_SENTINEL)
    if (!sentinel.exists()) {
        // Purge any legacy tiles (e.g., cached Mapnik "Access denied" PNGs from com.example.*) once.
        tileDir.deleteRecursively()
        sentinel.createNewFile()
    }
    tileDir.mkdirs()
    config.osmdroidBasePath = baseDir
    config.osmdroidTileCache = tileDir
}

@Composable
fun rememberConfiguredOsmMapView(): MapView {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val mapView = remember(context) {
        ensureOsmConfigured(context.applicationContext)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(14.5)
            controller.setCenter(GeoPoint(DEFAULT_CENTER_LAT, DEFAULT_CENTER_LNG))
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            InfoWindow.closeAllInfoWindowsOn(mapView)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    return mapView
}

@Composable
private fun rememberMyLocationOverlay(
    mapView: MapView,
    enabled: Boolean
): MyLocationNewOverlay? {
    val context = LocalContext.current
    val overlay = remember(mapView, enabled) {
        if (enabled) {
            MyLocationNewOverlay(GpsMyLocationProvider(context.applicationContext), mapView)
        } else {
            null
        }
    }

    DisposableEffect(overlay) {
        overlay?.enableMyLocation()
        onDispose {
            overlay?.disableMyLocation()
        }
    }

    return overlay
}

@Composable
fun OsmFoodMapView(
    foods: List<Food>,
    selectedFood: Food?,
    onSelectFood: (Food) -> Unit,
    userLocation: Pair<Double, Double>? = null,
    centerOnUserNonce: Int = 0,
    showMyLocationOverlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    val mapView = rememberConfiguredOsmMapView()
    val myLocationOverlay = rememberMyLocationOverlay(mapView, showMyLocationOverlay)
    val latestOnSelect by rememberUpdatedState(onSelectFood)

    var lastRenderedFoods by remember { mutableStateOf<List<Food>?>(null) }
    var lastInfoFoodId by remember { mutableStateOf<Int?>(null) }
    var lastHasLocationOverlay by remember { mutableStateOf(false) }
    var lastCenteredFoodId by remember { mutableStateOf<Int?>(null) }
    var lastHandledUserNonce by remember { mutableStateOf(0) }
    var hasInitializedCenter by remember { mutableStateOf(false) }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            val currentSelectedId = selectedFood?.id
            val hasOverlay = myLocationOverlay != null
            val needsOverlayRebuild = lastRenderedFoods != foods ||
                lastInfoFoodId != currentSelectedId ||
                lastHasLocationOverlay != hasOverlay

            if (needsOverlayRebuild) {
                InfoWindow.closeAllInfoWindowsOn(view)
                view.overlays.clear()
                view.overlays.add(CopyrightOverlay(view.context))

                foods.forEach { food ->
                    if (!food.hasCoordinates) return@forEach
                    val marker = Marker(view).apply {
                        position = GeoPoint(food.latitude!!, food.longitude!!)
                        title = food.name.capitalize()
                        snippet = buildString {
                            if (food.restaurantName.isNotBlank()) {
                                append(food.restaurantName)
                                append(" • ")
                            }
                            append("${food.price.thousandGroupByDot()} đ")
                        }
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        setOnMarkerClickListener { clickedMarker, _ ->
                            clickedMarker.showInfoWindow()
                            latestOnSelect(food)
                            true
                        }
                    }
                    view.overlays.add(marker)
                    if (currentSelectedId == food.id) {
                        marker.showInfoWindow()
                    }
                }
                myLocationOverlay?.let { view.overlays.add(it) }
                lastRenderedFoods = foods
                lastInfoFoodId = currentSelectedId
                lastHasLocationOverlay = hasOverlay
                view.invalidate()
            }

            if (centerOnUserNonce > lastHandledUserNonce && userLocation != null) {
                if (view.zoomLevelDouble < 15.5) {
                    view.controller.setZoom(16.0)
                }
                view.controller.animateTo(GeoPoint(userLocation.first, userLocation.second))
                lastHandledUserNonce = centerOnUserNonce
                hasInitializedCenter = true
            } else if (selectedFood != null && selectedFood.hasCoordinates) {
                if (selectedFood.id != lastCenteredFoodId) {
                    view.controller.animateTo(GeoPoint(selectedFood.latitude!!, selectedFood.longitude!!))
                    lastCenteredFoodId = selectedFood.id
                    hasInitializedCenter = true
                }
            } else if (!hasInitializedCenter && foods.isNotEmpty() && foods.first().hasCoordinates) {
                val first = foods.first()
                view.controller.setCenter(GeoPoint(first.latitude!!, first.longitude!!))
                hasInitializedCenter = true
            }
        }
    )
}

@Composable
fun OsmLocationPickerView(
    pickedLatitude: Double?,
    pickedLongitude: Double?,
    onPickLocation: (Double, Double) -> Unit,
    userLocation: Pair<Double, Double>? = null,
    centerOnUserNonce: Int = 0,
    showMyLocationOverlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    val mapView = rememberConfiguredOsmMapView()
    val myLocationOverlay = rememberMyLocationOverlay(mapView, showMyLocationOverlay)
    val latestOnPick by rememberUpdatedState(onPickLocation)

    var hasInitializedOverlays by remember { mutableStateOf(false) }
    var lastRenderedPin by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var lastHasLocationOverlay by remember { mutableStateOf(false) }
    var lastCenteredPin by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var lastHandledUserNonce by remember { mutableStateOf(0) }

    AndroidView(
        factory = {
            mapView.apply {
                if (pickedLatitude != null && pickedLongitude != null) {
                    controller.setCenter(GeoPoint(pickedLatitude, pickedLongitude))
                    controller.setZoom(16.0)
                    lastCenteredPin = pickedLatitude to pickedLongitude
                }
            }
        },
        modifier = modifier,
        update = { view ->
            val currentPin = if (pickedLatitude != null && pickedLongitude != null) {
                pickedLatitude to pickedLongitude
            } else {
                null
            }
            val hasOverlay = myLocationOverlay != null

            if (!hasInitializedOverlays || lastRenderedPin != currentPin || lastHasLocationOverlay != hasOverlay) {
                InfoWindow.closeAllInfoWindowsOn(view)
                view.overlays.clear()
                view.overlays.add(CopyrightOverlay(view.context))

                val eventsOverlay = MapEventsOverlay(
                    object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                            latestOnPick(p.latitude, p.longitude)
                            return true
                        }

                        override fun longPressHelper(p: GeoPoint): Boolean = false
                    }
                )
                view.overlays.add(eventsOverlay)

                if (currentPin != null) {
                    val point = GeoPoint(currentPin.first, currentPin.second)
                    val marker = Marker(view).apply {
                        position = point
                        title = "Selected Place"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    view.overlays.add(marker)
                }

                myLocationOverlay?.let { view.overlays.add(it) }
                hasInitializedOverlays = true
                lastRenderedPin = currentPin
                lastHasLocationOverlay = hasOverlay
                view.invalidate()
            }

            if (centerOnUserNonce > lastHandledUserNonce && userLocation != null) {
                if (view.zoomLevelDouble < 15.5) {
                    view.controller.setZoom(16.0)
                }
                view.controller.animateTo(GeoPoint(userLocation.first, userLocation.second))
                lastHandledUserNonce = centerOnUserNonce
                lastCenteredPin = currentPin
            } else if (currentPin != null && currentPin != lastCenteredPin) {
                view.controller.animateTo(GeoPoint(currentPin.first, currentPin.second))
                lastCenteredPin = currentPin
            }
        }
    )
}
