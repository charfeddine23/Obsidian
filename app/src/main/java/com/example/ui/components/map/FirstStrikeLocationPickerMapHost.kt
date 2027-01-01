package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.util.Log
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.ui.map.HeatmapDisplayMode
import com.example.ui.map.MapStyleHelper
import com.example.ui.map.MapVisualTheme
import com.example.ui.map.MappedStrikePoint
import com.example.ui.map.isRobolectricRuntime
import com.google.android.gms.location.LocationServices
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style

@Composable
internal fun PickerLiveMapViewport(
    defaultLat: Double,
    defaultLng: Double,
    hasExplicitInitialLocation: Boolean,
    hasFirstSavedFallback: Boolean,
    latestPersonLocations: List<MappedStrikePoint>,
    existingPersonLocations: List<MappedStrikePoint>,
    mapTheme: MapVisualTheme,
    mapLibreRef: MapLibreMap?,
    cameraProjectionTick: Int,
    mapFrameSizePx: IntSize,
    getHasAutoFittedBounds: () -> Boolean,
    onAutoFittedBounds: () -> Unit,
    getHasUserMovedCamera: () -> Boolean,
    onMapReady: (MapLibreMap) -> Unit,
    onMapDisposed: () -> Unit,
    onCameraDraggingChanged: (Boolean) -> Unit,
    onUserMovedCamera: () -> Unit,
    onProjectionTick: () -> Unit,
    onSelectCoordinates: (lat: Double, lng: Double, placeName: String?) -> Unit,
    onReverseGeocode: (lat: Double, lng: Double) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDestroyed = remember { AtomicBoolean(false) }

    val mapView = remember {
        MapStyleHelper.createHighPrecisionMapView(context).apply {
            onCreate(null)
            getMapAsync { map ->
                if (isDestroyed.get()) return@getMapAsync
                onMapReady(map)
                MapStyleHelper.configureHighPrecisionMap(map, context)
                val hasAnchor = hasExplicitInitialLocation || hasFirstSavedFallback
                val startZoom = when {
                    hasExplicitInitialLocation -> 15.0
                    latestPersonLocations.size >= 2 -> 11.8
                    hasAnchor -> 13.4
                    else -> 5.5
                }
                map.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(defaultLat, defaultLng))
                    .zoom(startZoom)
                    .build()

                val syncPickerStyle: (Style) -> Unit = { style ->
                    if (!isDestroyed.get()) {
                        MapStyleHelper.applyGoogleGradeStyling(
                            style = style,
                            theme = mapTheme,
                            show3dBuildings = false,
                            displayMode = HeatmapDisplayMode.CLUSTER_PINS,
                            individuals = emptyList()
                        )
                        MapStyleHelper.applyPickerPersonLocations(
                            style = style,
                            theme = mapTheme,
                            personLocations = latestPersonLocations
                        )
                        onProjectionTick()
                    }
                }

                this@apply.addOnDidFinishLoadingStyleListener {
                    if (isDestroyed.get()) return@addOnDidFinishLoadingStyleListener
                    map.getStyle { style -> syncPickerStyle(style) }
                }

                map.setStyle(Style.Builder().fromUri(MapStyleHelper.OPEN_FREE_MAP_LIBERTY_STYLE_URI)) { style ->
                    if (isDestroyed.get()) return@setStyle
                    syncPickerStyle(style)
                    if (!hasExplicitInitialLocation && !getHasAutoFittedBounds() && latestPersonLocations.isNotEmpty()) {
                        this@apply.post {
                            if (isDestroyed.get()) return@post
                            onAutoFittedBounds()
                            MapStyleHelper.fitCameraToPoints(
                                mapLibreMap = map,
                                points = latestPersonLocations,
                                paddingPx = 86,
                                singlePointZoom = 13.4,
                                durationMs = 450
                            )
                        }
                    }
                }
                map.addOnMapClickListener { tapPoint ->
                    if (isDestroyed.get()) return@addOnMapClickListener false
                    val candidate = MapStyleHelper.findNearestStrikePoint(
                        tapLat = tapPoint.latitude,
                        tapLng = tapPoint.longitude,
                        points = latestPersonLocations,
                        zoomLevel = map.cameraPosition.zoom
                    )
                    if (candidate != null) {
                        onUserMovedCamera()
                        val place = candidate.placeName.ifBlank {
                            String.format(Locale.US, "%.4f, %.4f", candidate.lat, candidate.lng)
                        }
                        onSelectCoordinates(candidate.lat, candidate.lng, place)
                        MapStyleHelper.animateCameraTo(map, candidate.lat, candidate.lng, zoom = 15.0, durationMs = 550)
                        true
                    } else {
                        false
                    }
                }
                map.addOnCameraMoveStartedListener { reason ->
                    if (isDestroyed.get()) return@addOnCameraMoveStartedListener
                    if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                        onCameraDraggingChanged(true)
                        onUserMovedCamera()
                    }
                }
                map.addOnCameraMoveListener {
                    if (!isDestroyed.get()) {
                        onProjectionTick()
                    }
                }
                map.addOnCameraIdleListener {
                    if (isDestroyed.get()) return@addOnCameraIdleListener
                    onCameraDraggingChanged(false)
                    onProjectionTick()
                    if (getHasUserMovedCamera()) {
                        val target = map.cameraPosition.target ?: return@addOnCameraIdleListener
                        onSelectCoordinates(target.latitude, target.longitude, null)
                        onReverseGeocode(target.latitude, target.longitude)
                    }
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            if (isDestroyed.get()) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_START -> runCatching { mapView.onStart() }
                    .onFailure { Log.w("LocationPicker", "mapView.onStart failed", it) }
                Lifecycle.Event.ON_RESUME -> runCatching { mapView.onResume() }
                    .onFailure { Log.w("LocationPicker", "mapView.onResume failed", it) }
                Lifecycle.Event.ON_PAUSE -> runCatching { mapView.onPause() }
                    .onFailure { Log.w("LocationPicker", "mapView.onPause failed", it) }
                Lifecycle.Event.ON_STOP -> runCatching { mapView.onStop() }
                    .onFailure { Log.w("LocationPicker", "mapView.onStop failed", it) }
                else -> Unit
            }
        }
        if (!isDestroyed.get() && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            runCatching { mapView.onStart() }
        }
        if (!isDestroyed.get() && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            runCatching { mapView.onResume() }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            isDestroyed.set(true)
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mapLibreRef?.cancelTransitions() }
            onMapDisposed()
            runCatching { (mapView.parent as? ViewGroup)?.removeView(mapView) }
            runCatching { mapView.onPause() }
            runCatching { mapView.onStop() }
            runCatching { mapView.onDestroy() }
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = Modifier.fillMaxSize(),
        onRelease = { view ->
            runCatching { (view.parent as? ViewGroup)?.removeView(view) }
        }
    )

    // Live 60-90 FPS Screen-Projected Strike Dots Overlay (plain red dot only, no labels or halos)
    if (!isDestroyed.get() &&
        mapLibreRef != null &&
        existingPersonLocations.isNotEmpty() &&
        mapFrameSizePx.width > 0 &&
        mapFrameSizePx.height > 0 &&
        cameraProjectionTick >= 0
    ) {
        val density = LocalDensity.current
        val halfHitPx = with(density) { 24.dp.toPx() }
        val pureRedDot = Color(0xFFEF4444)
        existingPersonLocations.forEach { pt ->
            val screenPt = try {
                mapLibreRef.projection.toScreenLocation(LatLng(pt.lat, pt.lng))
            } catch (t: Throwable) {
                if (BuildConfig.DEBUG) {
                    Log.d("LocationPicker", "Projection unavailable for picker dot", t)
                }
                null
            }
            if (screenPt != null &&
                screenPt.x.isFinite() &&
                screenPt.y.isFinite() &&
                screenPt.x >= -24f &&
                screenPt.x <= mapFrameSizePx.width + 24f &&
                screenPt.y >= -24f &&
                screenPt.y <= mapFrameSizePx.height + 24f
            ) {
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (screenPt.x - halfHitPx).roundToInt(),
                                (screenPt.y - halfHitPx).roundToInt()
                            )
                        }
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            onUserMovedCamera()
                            val place = pt.placeName.ifBlank {
                                String.format(Locale.US, "%.4f, %.4f", pt.lat, pt.lng)
                            }
                            onSelectCoordinates(pt.lat, pt.lng, place)
                            MapStyleHelper.animateCameraTo(mapLibreRef, pt.lat, pt.lng, zoom = 15.0, durationMs = 550)
                        }
                        .testTag("picker_live_dot_${pt.key}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(pureRedDot)
                    )
                }
            }
        }
    }
}

internal fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
internal fun resolveBestLocation(
    context: Context,
    onResolved: (Double, Double) -> Unit
) {
    if (isRobolectricRuntime() || !hasLocationPermission(context)) return
    try {
        val fused = LocationServices.getFusedLocationProviderClient(context)
        fused.lastLocation
            .addOnSuccessListener { loc ->
                if (loc != null && loc.latitude.isFinite() && loc.longitude.isFinite()) {
                    onResolved(loc.latitude, loc.longitude)
                } else {
                    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                    val gps = runCatching { lm?.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
                    val net = runCatching { lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
                    val best = gps ?: net
                    if (best != null) {
                        onResolved(best.latitude, best.longitude)
                    }
                }
            }
    } catch (t: Throwable) {
        Log.w("LocationPicker", "resolveBestLocation failed", t)
    }
}
