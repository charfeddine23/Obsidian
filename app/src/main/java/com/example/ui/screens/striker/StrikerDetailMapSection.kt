package com.example.ui.screens

import android.util.Log
import android.view.ViewGroup
import com.example.BuildConfig
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.map.HeatmapDisplayMode
import com.example.ui.map.MapStyleHelper
import com.example.ui.map.MapVisualTheme
import com.example.ui.map.MappedStrikePoint
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.DayOrange
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
internal fun ReadOnlyPersonLocationsMap(
    individualId: Long,
    points: List<MappedStrikePoint>,
    focusedPointKey: String?,
    focusFlashNonce: Int,
    zoomLevel: Double,
    onZoomLevelChange: (Double) -> Unit,
    mapHeight: Dp = 240.dp,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    accentCyan: Color,
    accentViolet: Color,
    routineMagenta: Color,
    onMapReady: (MapLibreMap) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapTheme = if (isDarkTheme) MapVisualTheme.OBSIDIAN_DARK else MapVisualTheme.CLASSIC_LIGHT
    val latestPoints by rememberUpdatedState(points)
    val latestFocusedKey by rememberUpdatedState(focusedPointKey)
    val latestZoom by rememberUpdatedState(zoomLevel)
    var mapLibreRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var hasInitialCentered by remember(individualId) { mutableStateOf(false) }
    var projectionTick by remember { mutableIntStateOf(0) }
    var mapSizePx by remember { mutableStateOf(IntSize.Zero) }

    val editorialPalette = rememberEditorialProfilePalette(isDarkTheme)
    val panelBg = editorialPalette.cardBackground.copy(alpha = 0.94f)
    val textPrimary = editorialPalette.inkPrimary
    val firstStrikeDotColor = if (isDarkTheme) NeonAmber else DayOrange

    val cyclePhaseState: State<Float> = key(focusedPointKey, focusFlashNonce) {
        val infiniteBeaconTransition = rememberInfiniteTransition(label = "dossier_location_beacon")
        infiniteBeaconTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dossier_beacon_2s_cycle"
        )
    }
    val hasFocusedPoint = focusedPointKey != null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(mapHeight)
            .onSizeChanged { mapSizePx = it }
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, editorialPalette.cardBorder, RoundedCornerShape(18.dp))
            .clipToBounds()
            .testTag("geospatial_readonly_map_$individualId")
    ) {
        if (!isRobolectricRuntime()) {
            LaunchedEffect(mapLibreRef, points, mapTheme) {
                val map = mapLibreRef ?: return@LaunchedEffect
                map.getStyle { style ->
                    MapStyleHelper.applyPickerPersonLocations(style, mapTheme, points)
                    projectionTick++
                }
                if (!hasInitialCentered && points.isNotEmpty()) {
                    val anchor = points.firstOrNull { it.key == focusedPointKey } ?: points.first()
                    hasInitialCentered = true
                    MapStyleHelper.animateCameraTo(
                        mapLibreMap = map,
                        lat = anchor.lat,
                        lng = anchor.lng,
                        zoom = latestZoom.coerceIn(3.5, 19.0),
                        durationMs = 450
                    )
                }
            }

            val isDestroyed = remember(individualId) { AtomicBoolean(false) }
            val mapView = remember(individualId) {
                MapStyleHelper.createHighPrecisionMapView(context).apply {
                    isClickable = false
                    isFocusable = false
                    setOnTouchListener { _, _ -> true }
                    onCreate(null)
                    getMapAsync { map ->
                        if (isDestroyed.get()) return@getMapAsync
                        mapLibreRef = map
                        onMapReady(map)
                        MapStyleHelper.configureHighPrecisionMap(map, context)
                        map.uiSettings.apply {
                            isScrollGesturesEnabled = false
                            isZoomGesturesEnabled = false
                            isRotateGesturesEnabled = false
                            isTiltGesturesEnabled = false
                            isDoubleTapGesturesEnabled = false
                            isQuickZoomGesturesEnabled = false
                        }
                        val anchor = latestPoints.firstOrNull { it.key == latestFocusedKey } ?: latestPoints.firstOrNull()
                        if (anchor != null) {
                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(anchor.lat, anchor.lng))
                                .zoom(latestZoom.coerceIn(3.5, 19.0))
                                .build()
                        }

                        val syncStyle: (Style) -> Unit = { style ->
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
                                    personLocations = latestPoints
                                )
                                projectionTick++
                            }
                        }

                        this@apply.addOnDidFinishLoadingStyleListener {
                            if (isDestroyed.get()) return@addOnDidFinishLoadingStyleListener
                            map.getStyle { style -> syncStyle(style) }
                        }

                        map.setStyle(Style.Builder().fromUri(MapStyleHelper.OPEN_FREE_MAP_LIBERTY_STYLE_URI)) { style ->
                            if (isDestroyed.get()) return@setStyle
                            syncStyle(style)
                            if (!hasInitialCentered && latestPoints.isNotEmpty()) {
                                val targetAnchor = latestPoints.firstOrNull { it.key == latestFocusedKey }
                                    ?: latestPoints.first()
                                this@apply.post {
                                    if (isDestroyed.get()) return@post
                                    hasInitialCentered = true
                                    MapStyleHelper.animateCameraTo(
                                        mapLibreMap = map,
                                        lat = targetAnchor.lat,
                                        lng = targetAnchor.lng,
                                        zoom = latestZoom.coerceIn(3.5, 19.0),
                                        durationMs = 450
                                    )
                                }
                            }
                        }

                        map.addOnCameraMoveListener {
                            if (!isDestroyed.get()) projectionTick++
                        }
                        map.addOnCameraIdleListener {
                            if (!isDestroyed.get()) projectionTick++
                        }
                    }
                }
            }

            DisposableEffect(lifecycleOwner, mapView) {
                val observer = LifecycleEventObserver { _, event ->
                    if (isDestroyed.get()) return@LifecycleEventObserver
                    when (event) {
                        Lifecycle.Event.ON_START -> runCatching { mapView.onStart() }
                            .onFailure { Log.w("StrikerDetailMap", "mapView.onStart failed", it) }
                        Lifecycle.Event.ON_RESUME -> runCatching { mapView.onResume() }
                            .onFailure { Log.w("StrikerDetailMap", "mapView.onResume failed", it) }
                        Lifecycle.Event.ON_PAUSE -> runCatching { mapView.onPause() }
                            .onFailure { Log.w("StrikerDetailMap", "mapView.onPause failed", it) }
                        Lifecycle.Event.ON_STOP -> runCatching { mapView.onStop() }
                            .onFailure { Log.w("StrikerDetailMap", "mapView.onStop failed", it) }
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
                    mapLibreRef = null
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

            val tick = projectionTick
            val liveMap = mapLibreRef
            if (!isDestroyed.get() && liveMap != null && mapSizePx.width > 0 && mapSizePx.height > 0 && tick >= 0) {
                val density = LocalDensity.current
                val halfDotPx = with(density) { 24.dp.toPx() }
                points.forEach { pt ->
                    val screenPt = try {
                        liveMap.projection.toScreenLocation(LatLng(pt.lat, pt.lng))
                    } catch (t: Throwable) {
                        if (BuildConfig.DEBUG) {
                            Log.d("StrikerDetailMap", "Projection unavailable", t)
                        }
                        null
                    }
                    if (screenPt != null &&
                        screenPt.x.isFinite() &&
                        screenPt.y.isFinite() &&
                        screenPt.x >= -48f &&
                        screenPt.x <= mapSizePx.width + 48f &&
                        screenPt.y >= -48f &&
                        screenPt.y <= mapSizePx.height + 48f
                    ) {
                        val isFocused = focusedPointKey == pt.key
                        val dotColor = if (pt.isFirstStrike) firstStrikeDotColor else routineMagenta
                        val secondaryFlashAccent = if (pt.isFirstStrike) accentCyan else accentViolet
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (screenPt.x - halfDotPx).roundToInt(),
                                        (screenPt.y - halfDotPx).roundToInt()
                                    )
                                }
                                .size(48.dp)
                                .testTag("readonly_map_dot_${pt.key}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isFocused) {
                                LuxuryLocationFlashBeacon(
                                    primaryColor = dotColor,
                                    secondaryAccent = secondaryFlashAccent,
                                    cyclePhaseState = cyclePhaseState,
                                    hasFocusedPoint = hasFocusedPoint,
                                    modifier = Modifier
                                        .requiredSize(116.dp)
                                        .testTag("readonly_map_focus_flash_${pt.key}")
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(dotColor.copy(alpha = 0.18f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .graphicsLayer {
                                        if (isFocused) {
                                            val p = computeBeaconFlashProgress(cyclePhaseState.value, hasFocusedPoint)
                                            val pop = if (p in 0.001f..0.999f) {
                                                1f + 0.48f * kotlin.math.sin((p * Math.PI)).toFloat()
                                            } else {
                                                1f
                                            }
                                            scaleX = pop
                                            scaleY = pop
                                        }
                                    }
                                    .size(if (isFocused) 11.dp else 9.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(1.5.dp, Color.White, CircleShape)
                            )
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val canvasMaxW = maxWidth
                val canvasMaxH = maxHeight
                val zoomScale = 2.0.pow((zoomLevel - 14.8).coerceIn(-4.0, 4.0)).toFloat()
                val focusedPt = points.firstOrNull { it.key == focusedPointKey } ?: points.firstOrNull()

                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8F9FA))
                    val step = (44.dp.toPx() * zoomScale).coerceIn(18.dp.toPx(), 110.dp.toPx())
                    val gridColor = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    var dx = 0f
                    while (dx < size.width / 2f + step) {
                        drawLine(gridColor, Offset(cx + dx, 0f), Offset(cx + dx, size.height), strokeWidth = 1f)
                        if (dx > 0f) {
                            drawLine(gridColor, Offset(cx - dx, 0f), Offset(cx - dx, size.height), strokeWidth = 1f)
                        }
                        dx += step
                    }
                    var dy = 0f
                    while (dy < size.height / 2f + step) {
                        drawLine(gridColor, Offset(0f, cy + dy), Offset(size.width, cy + dy), strokeWidth = 1f)
                        if (dy > 0f) {
                            drawLine(gridColor, Offset(0f, cy - dy), Offset(size.width, cy - dy), strokeWidth = 1f)
                        }
                        dy += step
                    }
                }

                points.forEachIndexed { idx, pt ->
                    val isFocused = focusedPointKey == pt.key
                    val dotColor = if (pt.isFirstStrike) firstStrikeDotColor else routineMagenta
                    val secondaryFlashAccent = if (pt.isFirstStrike) accentCyan else accentViolet

                    val rawCenterX = if (isFocused || focusedPt == null) {
                        canvasMaxW / 2f
                    } else {
                        val dLng = (pt.lng - focusedPt.lng).toFloat()
                        val offsetX = if (kotlin.math.abs(dLng) > 0.0001f) {
                            (dLng * 7500f * zoomScale).dp
                        } else {
                            (((idx + 1) * 58) * zoomScale).dp
                        }
                        (canvasMaxW / 2f + offsetX).coerceIn(28.dp, (canvasMaxW - 28.dp).coerceAtLeast(28.dp))
                    }
                    val rawCenterY = if (isFocused || focusedPt == null) {
                        canvasMaxH / 2f
                    } else {
                        val dLat = (focusedPt.lat - pt.lat).toFloat()
                        val offsetY = if (kotlin.math.abs(dLat) > 0.0001f) {
                            (dLat * 7500f * zoomScale).dp
                        } else {
                            (((idx + 1) * 42) * zoomScale).dp
                        }
                        (canvasMaxH / 2f + offsetY).coerceIn(58.dp, (canvasMaxH - 42.dp).coerceAtLeast(58.dp))
                    }

                    Box(
                        modifier = Modifier
                            .offset(
                                x = rawCenterX - 24.dp,
                                y = rawCenterY - 24.dp
                            )
                            .size(48.dp)
                            .testTag("readonly_map_dot_${pt.key}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isFocused) {
                            LuxuryLocationFlashBeacon(
                                primaryColor = dotColor,
                                secondaryAccent = secondaryFlashAccent,
                                cyclePhaseState = cyclePhaseState,
                                hasFocusedPoint = hasFocusedPoint,
                                modifier = Modifier
                                    .requiredSize(116.dp)
                                    .testTag("readonly_map_focus_flash_${pt.key}")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    if (isFocused) {
                                        val p = computeBeaconFlashProgress(cyclePhaseState.value, hasFocusedPoint)
                                        val pop = if (p in 0.001f..0.999f) {
                                            1f + 0.48f * kotlin.math.sin((p * Math.PI)).toFloat()
                                        } else {
                                            1f
                                        }
                                        scaleX = pop
                                        scaleY = pop
                                    }
                                }
                                .size(if (isFocused) 13.dp else 10.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(1.4.dp, Color.White, CircleShape)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("geospatial_zoom_gesture_surface")
                .pointerInput(individualId) {
                    var activeDragZoom = latestZoom
                    detectVerticalDragGestures(
                        onDragStart = {
                            val liveMap = mapLibreRef
                            val liveZoom = liveMap?.cameraPosition?.zoom?.takeIf { it.isFinite() } ?: latestZoom
                            activeDragZoom = liveZoom.coerceIn(3.5, 19.0)
                            onZoomLevelChange(activeDragZoom)
                            val targetPt = latestPoints.firstOrNull { it.key == latestFocusedKey }
                                ?: latestPoints.firstOrNull()
                            if (liveMap != null && targetPt != null) {
                                liveMap.moveCamera(
                                    CameraUpdateFactory.newCameraPosition(
                                        CameraPosition.Builder()
                                            .target(LatLng(targetPt.lat, targetPt.lng))
                                            .zoom(activeDragZoom)
                                            .bearing(0.0)
                                            .tilt(0.0)
                                            .build()
                                    )
                                )
                                projectionTick++
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val dragDp = dragAmount / density
                            activeDragZoom = (activeDragZoom - dragDp * 0.022).coerceIn(3.5, 19.0)
                            onZoomLevelChange(activeDragZoom)
                            val targetPt = latestPoints.firstOrNull { it.key == latestFocusedKey }
                                ?: latestPoints.firstOrNull()
                            val liveMap = mapLibreRef
                            if (liveMap != null && targetPt != null) {
                                liveMap.moveCamera(
                                    CameraUpdateFactory.newCameraPosition(
                                        CameraPosition.Builder()
                                            .target(LatLng(targetPt.lat, targetPt.lng))
                                            .zoom(activeDragZoom)
                                            .bearing(0.0)
                                            .tilt(0.0)
                                            .build()
                                    )
                                )
                                projectionTick++
                            }
                        }
                    )
                }
        )

        if (points.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(panelBg)
                    .border(1.dp, editorialPalette.cardBorder, RoundedCornerShape(50))
                    .clickable {
                        mapLibreRef?.let { map ->
                            MapStyleHelper.fitCameraToPoints(
                                mapLibreMap = map,
                                points = points,
                                paddingPx = 90,
                                singlePointZoom = 14.8,
                                durationMs = 500
                            )
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("geospatial_fit_all_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(firstStrikeDotColor)
                )
                Text(
                    text = when {
                        isAr -> "${points.size} نقاط • عرض الكل"
                        isFr -> "${points.size} pts • Tout voir"
                        else -> "${points.size} Pins • Fit All"
                    },
                    fontSize = 10.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.ExtraBold,
                    color = textPrimary,
                    maxLines = 1
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(50))
                .background(editorialPalette.sagePillBg.copy(alpha = 0.94f))
                .border(1.dp, editorialPalette.cardBorder, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Visibility,
                contentDescription = null,
                tint = editorialPalette.sagePillText,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = when {
                    isAr -> "خريطة عرض فقط"
                    isFr -> "Carte lecture seule"
                    else -> "Read-Only Map"
                },
                fontSize = 9.5.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                color = editorialPalette.sagePillText
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(50))
                .background(panelBg)
                .border(1.dp, editorialPalette.cardBorder, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .testTag("geospatial_zoom_badge_$individualId"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SwapVert,
                contentDescription = null,
                tint = editorialPalette.inkSecondary,
                modifier = Modifier.size(13.dp)
            )
            val zoomLabel = String.format(Locale.US, "%.1fx", zoomLevel)
            Text(
                text = when {
                    isAr -> "$zoomLabel • اسحب ↑↓ للتقريب/التبعيد"
                    isFr -> "$zoomLabel • Glisser ↑↓ zoom"
                    else -> "$zoomLabel • Drag ↑↓ zoom"
                },
                fontSize = 9.5.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1
            )
        }
    }
}

private fun computeBeaconFlashProgress(cyclePhase: Float, hasFocusedPoint: Boolean): Float =
    if (hasFocusedPoint && cyclePhase < 0.60f) {
        FastOutSlowInEasing.transform((cyclePhase / 0.60f).coerceIn(0f, 1f))
    } else {
        0f
    }

@Composable
private fun LuxuryLocationFlashBeacon(
    primaryColor: Color,
    secondaryAccent: Color,
    cyclePhaseState: State<Float>,
    hasFocusedPoint: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (size.minDimension < 2f) return@Canvas
        val breathingPhase = cyclePhaseState.value
        val flashProgress = computeBeaconFlashProgress(breathingPhase, hasFocusedPoint)
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension * 0.48f

        val idleRadius = 9.dp.toPx() + breathingPhase * 5.5.dp.toPx()
        val idleAlpha = (0.38f - breathingPhase * 0.24f).coerceIn(0.10f, 0.40f)
        val haloRadius = (idleRadius + 5.dp.toPx()).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = idleAlpha),
                    secondaryAccent.copy(alpha = idleAlpha * 0.45f),
                    Color.Transparent
                ),
                center = center,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = center
        )
        drawCircle(
            color = primaryColor.copy(alpha = (idleAlpha + 0.18f).coerceIn(0f, 0.75f)),
            radius = idleRadius,
            center = center,
            style = Stroke(width = 1.4.dp.toPx())
        )

        if (flashProgress in 0.001f..0.999f) {
            val bellPeak = kotlin.math.sin((flashProgress.coerceIn(0f, 1f) * Math.PI)).toFloat()

            val bloomRadius = (10.dp.toPx() + maxR * 0.80f * flashProgress).coerceAtLeast(1f)
            val bloomAlpha = (bellPeak * 0.68f).coerceIn(0f, 0.72f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = bloomAlpha),
                        primaryColor.copy(alpha = bloomAlpha * 0.75f),
                        secondaryAccent.copy(alpha = bloomAlpha * 0.28f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = bloomRadius
                ),
                radius = bloomRadius,
                center = center
            )

            val wave1Radius = 6.dp.toPx() + (maxR - 6.dp.toPx()) * flashProgress
            val wave1Alpha = ((1f - flashProgress) * 0.94f).coerceIn(0f, 1f)
            drawCircle(
                color = primaryColor.copy(alpha = wave1Alpha),
                radius = wave1Radius,
                center = center,
                style = Stroke(
                    width = (3.4.dp.toPx() * (1f - flashProgress * 0.76f)).coerceAtLeast(0.7.dp.toPx())
                )
            )

            val wave2T = ((flashProgress - 0.18f) / 0.82f).coerceIn(0f, 1f)
            if (wave2T > 0.001f) {
                val wave2Radius = 5.dp.toPx() + (maxR * 0.74f - 5.dp.toPx()) * wave2T
                val wave2Alpha = ((1f - wave2T) * 0.86f).coerceIn(0f, 1f)
                drawCircle(
                    color = Color.White.copy(alpha = wave2Alpha * 0.88f),
                    radius = wave2Radius,
                    center = center,
                    style = Stroke(
                        width = (2.2.dp.toPx() * (1f - wave2T * 0.65f)).coerceAtLeast(0.6.dp.toPx())
                    )
                )
            }

            val rayLength = 22.dp.toPx() * bellPeak
            val rayAlpha = (bellPeak * 0.90f).coerceIn(0f, 1f)
            if (rayLength > 2f) {
                val mainStroke = 2.0.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = rayAlpha),
                    start = Offset(center.x - rayLength, center.y),
                    end = Offset(center.x + rayLength, center.y),
                    strokeWidth = mainStroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = rayAlpha),
                    start = Offset(center.x, center.y - rayLength),
                    end = Offset(center.x, center.y + rayLength),
                    strokeWidth = mainStroke,
                    cap = StrokeCap.Round
                )
                val diagLength = rayLength * 0.56f
                drawLine(
                    color = primaryColor.copy(alpha = rayAlpha * 0.85f),
                    start = Offset(center.x - diagLength, center.y - diagLength),
                    end = Offset(center.x + diagLength, center.y + diagLength),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = primaryColor.copy(alpha = rayAlpha * 0.85f),
                    start = Offset(center.x + diagLength, center.y - diagLength),
                    end = Offset(center.x - diagLength, center.y + diagLength),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
