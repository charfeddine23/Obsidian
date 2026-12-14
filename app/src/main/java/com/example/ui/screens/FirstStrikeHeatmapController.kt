package com.example.ui.screens

import android.content.Context
import android.graphics.PointF
import android.graphics.RectF
import android.view.ViewGroup
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.ui.map.FirstStrikeHotspot
import com.example.ui.map.HeatmapDisplayMode
import com.example.ui.map.HottestRegionTarget
import com.example.ui.map.MapStyleHelper
import com.example.ui.map.MapVisualTheme
import com.example.ui.map.MappedStrikePoint
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

@Stable
class HeatmapMapController(context: Context) {
    private val hostContext: Context = context
    private val appContext: Context = context.applicationContext

    var mapVisualTheme by mutableStateOf(MapVisualTheme.OBSIDIAN_DARK)
    var show3dBuildings by mutableStateOf(true)
    var displayMode by mutableStateOf(HeatmapDisplayMode.HYBRID)
    var userLat by mutableStateOf<Double?>(null)
    var userLng by mutableStateOf<Double?>(null)
    var focusedStrikePerson by mutableStateOf<Individual?>(null)
    var focusedStrikePoint by mutableStateOf<MappedStrikePoint?>(null)

    var mapLibreMap by mutableStateOf<MapLibreMap?>(null)
    var loadedStyle by mutableStateOf<Style?>(null)
    var hasAutoFramed by mutableStateOf(false)
    var hasUserInteracted by mutableStateOf(false)
    var fallbackStyleApplied by mutableStateOf(false)
    var isPopupSelectionOpen by mutableStateOf(false)
    var currentCameraZoom by mutableStateOf(MapStyleHelper.DEFAULT_ZOOM)
    var cameraProjectionEpoch by mutableIntStateOf(0)

    var latestIndividuals: List<Individual> = emptyList()
    var latestStrikeEvents: List<StrikeEvent> = emptyList()
    var latestMappedPoints: List<MappedStrikePoint> = emptyList()
    var latestHotspots: List<FirstStrikeHotspot> = emptyList()
    var latestHottestRegion: HottestRegionTarget? = null
    var onHotspotTapped: ((FirstStrikeHotspot, PointF) -> Unit)? = null
    var onStrikeTapped: ((MappedStrikePoint, FirstStrikeHotspot?, PointF) -> Unit)? = null

    private var cachedMapView: MapView? = null
    private var isStarted = false
    private var isResumed = false
    private var isLoadingStyle = false
    @Volatile
    private var isDestroyed = false
    private var lastCameraSyncStyleIdentity: Int = 0
    private val pendingRefreshRunnables = mutableListOf<Runnable>()

    fun currentMapView(): MapView? = cachedMapView

    private fun clearPendingRepaints(view: MapView? = cachedMapView) {
        if (view != null && pendingRefreshRunnables.isNotEmpty()) {
            pendingRefreshRunnables.forEach { view.removeCallbacks(it) }
        }
        pendingRefreshRunnables.clear()
    }

    fun scheduleHotspotRenderSettle(
        map: MapLibreMap,
        view: MapView,
        forceCameraRefresh: Boolean
    ) {
        clearPendingRepaints(view)
        MapStyleHelper.forceMapRepaint(map, view)
    }

    private fun applyLatestStylingToStyle(
        map: MapLibreMap,
        view: MapView?,
        style: Style
    ) {
        if (isDestroyed) return
        loadedStyle = style
        isLoadingStyle = false
        runCatching {
            MapStyleHelper.applyGoogleGradeStyling(
                style = style,
                theme = mapVisualTheme,
                show3dBuildings = show3dBuildings,
                displayMode = displayMode,
                individuals = latestIndividuals,
                userLat = userLat,
                userLng = userLng,
                strikeEvents = latestStrikeEvents
            )
            if (isResumed) {
                MapStyleHelper.forceMapRepaint(map, view)
            }
        }
    }

    fun applyFallbackOfflineStyleIfNeeded() {
        if (isDestroyed) return
        val map = mapLibreMap ?: return
        if (loadedStyle != null || fallbackStyleApplied) return
        fallbackStyleApplied = true
        isLoadingStyle = true
        val view = cachedMapView
        runCatching {
            map.setStyle(
                Style.Builder().fromJson(MapStyleHelper.buildFallbackMapStyleJson(mapVisualTheme))
            ) { style ->
                if (!isDestroyed && cachedMapView === view && mapLibreMap === map) {
                    applyLatestStylingToStyle(map, view, style)
                }
            }
        }
    }

    fun requestImmediateHotspotSync(forceCameraRefresh: Boolean = true) {
        if (isDestroyed) return
        val map = mapLibreMap ?: return
        val view = cachedMapView ?: return
        runCatching {
            map.getStyle { style ->
                if (!isDestroyed && cachedMapView === view && mapLibreMap === map) {
                    applyLatestStylingToStyle(map, view, style)
                }
            }
        }
    }

    fun getOrCreateMapView(): MapView {
        isDestroyed = false
        cachedMapView?.let { existing ->
            existing.post {
                if (isDestroyed || cachedMapView !== existing) return@post
                existing.getMapAsync { map ->
                    if (isDestroyed || cachedMapView !== existing) return@getMapAsync
                    mapLibreMap = map
                    currentCameraZoom = map.cameraPosition.zoom
                    val activeStyle = map.style
                    if (activeStyle != null && activeStyle.isFullyLoaded) {
                        applyLatestStylingToStyle(map, existing, activeStyle)
                    } else if (!isLoadingStyle) {
                        isLoadingStyle = true
                        val builder = if (fallbackStyleApplied) {
                            Style.Builder().fromJson(MapStyleHelper.buildFallbackMapStyleJson(mapVisualTheme))
                        } else {
                            Style.Builder().fromUri(MapStyleHelper.OPEN_FREE_MAP_LIBERTY_STYLE_URI)
                        }
                        map.setStyle(builder) { style ->
                            if (!isDestroyed && cachedMapView === existing) {
                                applyLatestStylingToStyle(map, existing, style)
                            }
                        }
                    }
                }
            }
            return existing
        }

        val created = MapStyleHelper.createHighPrecisionMapView(hostContext).apply {
            onCreate(null)
            getMapAsync { map ->
                if (isDestroyed || cachedMapView !== this@apply) return@getMapAsync
                mapLibreMap = map
                MapStyleHelper.configureHighPrecisionMap(map, appContext)
                val initialHot = latestHottestRegion
                val startLatLng = if (initialHot != null) {
                    hasAutoFramed = true
                    LatLng(initialHot.lat, initialHot.lng)
                } else {
                    MapStyleHelper.DEFAULT_CENTER
                }
                val startZoom = initialHot?.recommendedZoom ?: MapStyleHelper.DEFAULT_ZOOM
                currentCameraZoom = startZoom
                map.cameraPosition = CameraPosition.Builder()
                    .target(startLatLng)
                    .zoom(startZoom)
                    .build()
                map.addOnCameraMoveStartedListener { reason ->
                    if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                        hasUserInteracted = true
                    }
                }
                map.addOnCameraMoveListener {
                    currentCameraZoom = map.cameraPosition.zoom
                    if (isPopupSelectionOpen) {
                        cameraProjectionEpoch++
                    }
                }
                map.addOnCameraIdleListener {
                    currentCameraZoom = map.cameraPosition.zoom
                    if (isPopupSelectionOpen) {
                        cameraProjectionEpoch++
                    }
                }

                val applyCurrentStyle: (Style) -> Unit = { style ->
                    if (!isDestroyed && cachedMapView === this@apply) {
                        val styleIdentity = System.identityHashCode(style)
                        lastCameraSyncStyleIdentity = styleIdentity
                        applyLatestStylingToStyle(map, this@apply, style)
                    }
                }

                this@apply.addOnDidFinishLoadingStyleListener {
                    if (isDestroyed || cachedMapView !== this@apply) return@addOnDidFinishLoadingStyleListener
                    map.getStyle { style ->
                        applyCurrentStyle(style)
                    }
                }
                this@apply.addOnDidFailLoadingMapListener { _ ->
                    if (isDestroyed || cachedMapView !== this@apply) return@addOnDidFailLoadingMapListener
                    if (loadedStyle == null && !fallbackStyleApplied) {
                        applyFallbackOfflineStyleIfNeeded()
                    }
                }
                this@apply.addOnSourceChangedListener { sourceId ->
                    if (isDestroyed || !isResumed) return@addOnSourceChangedListener
                    if (
                        sourceId == MapStyleHelper.FIRST_STRIKE_SOURCE_ID ||
                        sourceId == MapStyleHelper.ROUTINE_STRIKE_SOURCE_ID
                    ) {
                        if (cachedMapView === this@apply && mapLibreMap === map) {
                            MapStyleHelper.forceMapRepaint(map, this@apply)
                        }
                    }
                }

                isLoadingStyle = true
                map.setStyle(Style.Builder().fromUri(MapStyleHelper.OPEN_FREE_MAP_LIBERTY_STYLE_URI)) { style ->
                    applyCurrentStyle(style)
                }

                map.addOnMapClickListener { point ->
                    val currentHotspots = latestHotspots
                    val currentPoints = latestMappedPoints
                    val screenPt = map.projection.toScreenLocation(point)
                    val hitBox = RectF(
                        screenPt.x - 28f,
                        screenPt.y - 28f,
                        screenPt.x + 28f,
                        screenPt.y + 28f
                    )
                    val rendered = map.queryRenderedFeatures(
                        hitBox,
                        MapStyleHelper.FIRST_STRIKE_CORE_SPARK_LAYER_ID,
                        MapStyleHelper.CIRCLE_LAYER_ID,
                        MapStyleHelper.FIRST_STRIKE_AURA_LAYER_ID,
                        MapStyleHelper.SYMBOL_LAYER_ID,
                        MapStyleHelper.ROUTINE_CIRCLE_LAYER_ID,
                        MapStyleHelper.ROUTINE_INNER_HALO_LAYER_ID,
                        MapStyleHelper.ROUTINE_HALO_LAYER_ID,
                        MapStyleHelper.ROUTINE_SYMBOL_LAYER_ID,
                        MapStyleHelper.ROUTINE_HEAT_VECTOR_CORE_LAYER_ID,
                        MapStyleHelper.ROUTINE_HEAT_RED_LAYER_ID,
                        MapStyleHelper.ROUTINE_HEAT_YELLOW_LAYER_ID,
                        MapStyleHelper.ROUTINE_HEAT_GREEN_LAYER_ID,
                        MapStyleHelper.ROUTINE_HEAT_CYAN_LAYER_ID,
                        MapStyleHelper.ROUTINE_HEAT_OUTER_BLUE_LAYER_ID,
                        MapStyleHelper.ROUTINE_HEATMAP_LAYER_ID
                    )

                    var hitStrike: MappedStrikePoint? = null
                    for (feature in rendered) {
                        val keyProp = feature.getStringProperty("key")?.takeIf { it.isNotBlank() }
                        if (keyProp != null) {
                            val exactByKey = currentPoints.firstOrNull { it.key == keyProp }
                            if (exactByKey != null) {
                                hitStrike = exactByKey
                                break
                            }
                        }
                        val eventIdProp = feature.getNumberProperty("eventId")?.toLong() ?: -1L
                        if (eventIdProp > 0L) {
                            val exactByEvent = currentPoints.firstOrNull { it.eventId == eventIdProp }
                            if (exactByEvent != null) {
                                hitStrike = exactByEvent
                                break
                            }
                        }
                        val idProp = feature.getNumberProperty("id")?.toLong()
                        if (idProp != null) {
                            val personPoints = currentPoints.filter { it.individualId == idProp }
                            val nearestForPerson = personPoints.minByOrNull { pt ->
                                val dLat = pt.lat - point.latitude
                                val dLng = pt.lng - point.longitude
                                dLat * dLat + dLng * dLng
                            }
                            if (nearestForPerson != null) {
                                hitStrike = nearestForPerson
                                break
                            }
                        }
                    }

                    val zoom = map.cameraPosition.zoom
                    if (hitStrike == null) {
                        hitStrike = MapStyleHelper.findNearestStrikePoint(
                            tapLat = point.latitude,
                            tapLng = point.longitude,
                            points = currentPoints,
                            zoomLevel = zoom
                        )
                    }

                    val hitHotspot = if (hitStrike != null) {
                        currentHotspots.firstOrNull { hs -> hs.points.any { it.key == hitStrike.key } }
                            ?: MapStyleHelper.findNearestHotspot(
                                tapLat = hitStrike.lat,
                                tapLng = hitStrike.lng,
                                hotspots = currentHotspots,
                                zoomLevel = zoom
                            )
                    } else {
                        MapStyleHelper.findNearestHotspot(
                            tapLat = point.latitude,
                            tapLng = point.longitude,
                            hotspots = currentHotspots,
                            zoomLevel = zoom
                        )
                    }

                    val resolvedStrike = hitStrike ?: hitHotspot?.points?.firstOrNull()
                    if (resolvedStrike != null && onStrikeTapped != null) {
                        val projected = map.projection.toScreenLocation(LatLng(resolvedStrike.lat, resolvedStrike.lng))
                        onStrikeTapped?.invoke(resolvedStrike, hitHotspot, projected)
                        true
                    } else if (hitHotspot != null) {
                        val projected = map.projection.toScreenLocation(LatLng(hitHotspot.lat, hitHotspot.lng))
                        onHotspotTapped?.invoke(hitHotspot, projected)
                        true
                    } else {
                        false
                    }
                }
            }
        }
        cachedMapView = created
        return created
    }

    fun onStart() {
        if (isDestroyed) return
        val view = cachedMapView ?: return
        if (!isStarted) {
            isStarted = true
            runCatching { view.onStart() }
        }
    }

    fun onResume() {
        if (isDestroyed) return
        val view = cachedMapView ?: return
        onStart()
        if (!isResumed) {
            isResumed = true
            runCatching { view.onResume() }
        }
        mapLibreMap?.let { map ->
            runCatching {
                map.getStyle { style ->
                    if (!isDestroyed && cachedMapView === view && mapLibreMap === map) {
                        applyLatestStylingToStyle(map, view, style)
                    }
                }
            }
        }
    }

    fun onPause() {
        val view = cachedMapView ?: return
        clearPendingRepaints(view)
        if (isResumed) {
            isResumed = false
            runCatching { view.onPause() }
        }
    }

    fun pauseForHiddenCurtain() {
        runCatching { mapLibreMap?.cancelTransitions() }
        onPause()
    }

    fun onStop() {
        val view = cachedMapView ?: return
        onPause()
        if (isStarted) {
            isStarted = false
            runCatching { view.onStop() }
        }
    }

    fun destroy() {
        isDestroyed = true
        onHotspotTapped = null
        onStrikeTapped = null
        val view = cachedMapView
        cachedMapView = null
        val map = mapLibreMap
        mapLibreMap = null
        loadedStyle = null
        isLoadingStyle = false
        fallbackStyleApplied = false
        if (map != null) {
            runCatching { map.cancelTransitions() }
        }
        if (view != null) {
            clearPendingRepaints(view)
            runCatching {
                if (isResumed) {
                    isResumed = false
                    view.onPause()
                }
            }
            runCatching {
                if (isStarted) {
                    isStarted = false
                    view.onStop()
                }
            }
            runCatching { (view.parent as? ViewGroup)?.removeView(view) }
            runCatching { view.onDestroy() }
        } else {
            isResumed = false
            isStarted = false
        }
    }
}
