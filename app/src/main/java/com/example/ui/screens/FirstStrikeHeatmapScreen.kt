package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.graphics.PointF
import android.graphics.RectF
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.ui.components.ElevatedSwipeUpBeaconPill
import com.example.ui.components.FirstStrikeLocationPickerDialog
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.hasLocationPermission
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.resolveBestLocation
import com.example.ui.map.FirstStrikeHotspot
import com.example.ui.map.HeatmapDisplayMode
import com.example.ui.map.HottestRegionTarget
import com.example.ui.map.MapStyleHelper
import com.example.ui.map.MapVisualTheme
import com.example.ui.map.MappedStrikePoint
import com.example.ui.map.isRobolectricRuntime
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.ui.semantics.Role
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

private enum class HeatmapStrikeKindFilter {
    ALL,
    FIRST_ONLY,
    ROUTINE_ONLY
}

private fun normalizeIndividualType(raw: String): String =
    raw.trim().uppercase(java.util.Locale.US)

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

@Composable
fun FirstStrikeHeatmapScreen(
    viewModel: IndividualViewModel,
    currentLang: String,
    isAppDarkTheme: Boolean = LocalAppDarkTheme.current,
    onEnterApp: () -> Unit,
    onNavigateToPersonProfile: (Long) -> Unit,
    onCurtainDragDelta: ((Float) -> Unit)? = null,
    onCurtainDragEnd: ((Float) -> Unit)? = null,
    mapController: HeatmapMapController? = null,
    isCurtainFullyOpen: Boolean = true,
    hostMapViewInternally: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val activeController = mapController ?: remember { HeatmapMapController(context) }
    val ownsController = mapController == null

    val allIndividuals by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val allStrikeEvents by viewModel.allStrikeEvents.collectAsStateWithLifecycle()

    var selectedStrikeKindFilter by remember { mutableStateOf(HeatmapStrikeKindFilter.ALL) }
    var selectedTypeFilter by remember { mutableStateOf("ALL") }
    var filterCameraFitNonce by remember { mutableIntStateOf(0) }

    val availableTypeFilters = remember(allIndividuals) {
        val base = Individual.VALID_TYPES
        val extras = allIndividuals
            .map { normalizeIndividualType(it.type) }
            .filter { it.isNotBlank() && it !in base }
            .distinct()
            .sorted()
        base + extras
    }

    val mapFilteredIndividuals = remember(allIndividuals, selectedTypeFilter, selectedStrikeKindFilter) {
        val normalizedTarget = normalizeIndividualType(selectedTypeFilter)
        val byType = if (normalizedTarget == "ALL") {
            allIndividuals
        } else {
            allIndividuals.filter { normalizeIndividualType(it.type) == normalizedTarget }
        }
        if (selectedStrikeKindFilter == HeatmapStrikeKindFilter.ROUTINE_ONLY) {
            byType.map { it.copy(firstStrikeLat = null, firstStrikeLng = null) }
        } else {
            byType
        }
    }
    val mapFilteredStrikeEvents = remember(allStrikeEvents, mapFilteredIndividuals, selectedTypeFilter, selectedStrikeKindFilter) {
        val allowedIds = if (normalizeIndividualType(selectedTypeFilter) == "ALL") {
            null
        } else {
            mapFilteredIndividuals.map { it.id }.toSet()
        }
        allStrikeEvents.filter { ev ->
            val typeOk = allowedIds == null || ev.individualId in allowedIds
            val kindOk = when (selectedStrikeKindFilter) {
                HeatmapStrikeKindFilter.ALL -> true
                HeatmapStrikeKindFilter.FIRST_ONLY -> ev.isFirstStrike
                HeatmapStrikeKindFilter.ROUTINE_ONLY -> !ev.isFirstStrike
            }
            typeOk && kindOk
        }
    }

    val hotspots = remember(mapFilteredIndividuals, mapFilteredStrikeEvents) {
        MapStyleHelper.groupHotspots(mapFilteredIndividuals, mapFilteredStrikeEvents)
    }
    val hottestRegion = remember(mapFilteredIndividuals, mapFilteredStrikeEvents) {
        MapStyleHelper.findHottestRegion(mapFilteredIndividuals, mapFilteredStrikeEvents)
    }
    val allMappedPoints = remember(mapFilteredIndividuals, mapFilteredStrikeEvents) {
        MapStyleHelper.collectAllMappedPoints(mapFilteredIndividuals, mapFilteredStrikeEvents)
            .sortedWith(
                compareByDescending<MappedStrikePoint> { it.isFirstStrike }
                    .thenByDescending { it.weight }
                    .thenByDescending { it.boost }
            )
    }
    activeController.latestIndividuals = mapFilteredIndividuals
    activeController.latestStrikeEvents = mapFilteredStrikeEvents
    activeController.latestMappedPoints = allMappedPoints
    activeController.latestHotspots = hotspots
    activeController.latestHottestRegion = hottestRegion

    val mapVisualTheme = activeController.mapVisualTheme
    val show3dBuildings = activeController.show3dBuildings
    val displayMode = activeController.displayMode
    val userLat = activeController.userLat
    val userLng = activeController.userLng
    val focusedStrikePerson = activeController.focusedStrikePerson
    val focusedStrikePoint = activeController.focusedStrikePoint

    var showLayersMenu by remember { mutableStateOf(false) }
    var showPeopleSearchMenu by remember { mutableStateOf(false) }
    var personSearchQuery by remember { mutableStateOf("") }
    var personForLocationPicker by remember { mutableStateOf<Individual?>(null) }

    val mappedPointsByPersonId = remember(allMappedPoints) {
        allMappedPoints.groupBy { it.individualId }
    }
    val filteredIndividuals = remember(allIndividuals, mappedPointsByPersonId, personSearchQuery) {
        val q = personSearchQuery.trim()
        val sorted = allIndividuals.sortedWith(
            compareByDescending<Individual> {
                it.hasFirstStrikeLocation || mappedPointsByPersonId[it.id].orEmpty().isNotEmpty()
            }.thenByDescending { it.strikeCount }
                .thenByDescending { it.boost }
        )
        if (q.isEmpty()) {
            sorted
        } else {
            sorted.filter { person ->
                val mappedPlace = mappedPointsByPersonId[person.id]?.firstOrNull()?.placeName.orEmpty()
                person.fullName.contains(q, ignoreCase = true) ||
                    person.type.contains(q, ignoreCase = true) ||
                    person.firstStrikePlaceName.contains(q, ignoreCase = true) ||
                    mappedPlace.contains(q, ignoreCase = true)
            }
        }
    }

    var selectedHotspot by remember { mutableStateOf<FirstStrikeHotspot?>(null) }
    var selectedStrikePoint by remember { mutableStateOf<MappedStrikePoint?>(null) }
    var selectedAnchorLatLng by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var selectedAnchorFallbackPx by remember { mutableStateOf<Offset?>(null) }
    var rootLayoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val mapLibreRef = activeController.mapLibreMap
    val loadedStyleRef = activeController.loadedStyle

    val requestLocationAndAnimate = {
        if (hasLocationPermission(context)) {
            resolveBestLocation(context) { lat, lng ->
                activeController.userLat = lat
                activeController.userLng = lng
                activeController.mapLibreMap?.let { map ->
                    MapStyleHelper.animateCameraTo(map, lat, lng, zoom = 14.5, durationMs = 800)
                }
            }
        } else {
            val msg = when {
                isAr -> "يرجى السماح بالوصول إلى الموقع لعرض موقعك على الخريطة"
                isFr -> "Veuillez autoriser l'accès à la position"
                else -> "Location permission is needed to center on your position"
            }
            viewModel.notifyMessage(msg)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            requestLocationAndAnimate()
        } else {
            val deniedMsg = when {
                isAr -> "تم رفض إذن الموقع — يمكنك استخدام الخريطة يدوياً"
                isFr -> "Permission de localisation refusée"
                else -> "Location permission denied — pan the map manually"
            }
            viewModel.notifyMessage(deniedMsg)
        }
    }

    val triggerKnowMyLocation: () -> Unit = {
        if (hasLocationPermission(context)) {
            requestLocationAndAnimate()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    // Offline/timeout watchdog: if remote tile style stalls > 4s, switch to embedded offline style so markers & hot zones appear reliably
    LaunchedEffect(mapLibreRef, loadedStyleRef) {
        if (mapLibreRef != null && loadedStyleRef == null && !activeController.fallbackStyleApplied) {
            kotlinx.coroutines.delay(4000L)
            if (activeController.loadedStyle == null && !activeController.fallbackStyleApplied) {
                activeController.applyFallbackOfflineStyleIfNeeded()
            }
        }
    }

    // Keep MapLibre style synced with layer toggles & Room geospatial data (including on every re-mount)
    LaunchedEffect(
        mapLibreRef,
        loadedStyleRef,
        mapVisualTheme,
        show3dBuildings,
        displayMode,
        mapFilteredIndividuals,
        mapFilteredStrikeEvents,
        userLat,
        userLng
    ) {
        val map = mapLibreRef
        val mapView = activeController.currentMapView()
        if (map != null) {
            map.getStyle { style ->
                activeController.loadedStyle = style
                MapStyleHelper.applyGoogleGradeStyling(
                    style = style,
                    theme = mapVisualTheme,
                    show3dBuildings = show3dBuildings,
                    displayMode = displayMode,
                    individuals = mapFilteredIndividuals,
                    userLat = userLat,
                    userLng = userLng,
                    strikeEvents = mapFilteredStrikeEvents
                )
                MapStyleHelper.forceMapRepaint(map, mapView)
            }
        } else if (loadedStyleRef != null) {
            MapStyleHelper.applyGoogleGradeStyling(
                style = loadedStyleRef,
                theme = mapVisualTheme,
                show3dBuildings = show3dBuildings,
                displayMode = displayMode,
                individuals = mapFilteredIndividuals,
                userLat = userLat,
                userLng = userLng,
                strikeEvents = mapFilteredStrikeEvents
            )
        }
    }

    // Flush TextureView once the Home->Heatmap curtain settles without nudging the camera
    LaunchedEffect(isCurtainFullyOpen, mapLibreRef, loadedStyleRef) {
        if (isCurtainFullyOpen && mapLibreRef != null && loadedStyleRef != null) {
            activeController.requestImmediateHotspotSync(forceCameraRefresh = false)
        }
    }

    // Center the camera on the hottest region once style & hotspots are ready (without canceling on jitter)
    LaunchedEffect(mapLibreRef, loadedStyleRef, hottestRegion) {
        val map = mapLibreRef ?: return@LaunchedEffect
        val style = loadedStyleRef ?: return@LaunchedEffect
        val target = hottestRegion ?: return@LaunchedEffect
        if (!activeController.hasAutoFramed && !activeController.hasUserInteracted) {
            MapStyleHelper.animateCameraTo(
                mapLibreMap = map,
                lat = target.lat,
                lng = target.lng,
                zoom = target.recommendedZoom,
                durationMs = 600,
                callback = object : MapLibreMap.CancelableCallback {
                    override fun onCancel() {
                        if (!activeController.hasUserInteracted) {
                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(target.lat, target.lng))
                                .zoom(target.recommendedZoom)
                                .build()
                            activeController.hasAutoFramed = true
                            MapStyleHelper.forceMapRepaint(map, activeController.currentMapView())
                        }
                    }

                    override fun onFinish() {
                        activeController.hasAutoFramed = true
                        MapStyleHelper.forceMapRepaint(map, activeController.currentMapView())
                    }
                }
            )
        }
    }

    // Re-frame camera cleanly whenever the user switches category/kind filters so offscreen types appear immediately
    LaunchedEffect(filterCameraFitNonce, mapLibreRef, loadedStyleRef) {
        if (filterCameraFitNonce <= 0) return@LaunchedEffect
        val map = mapLibreRef ?: return@LaunchedEffect
        val points = allMappedPoints
        if (points.isEmpty()) return@LaunchedEffect

        if (selectedTypeFilter == "ALL" && selectedStrikeKindFilter == HeatmapStrikeKindFilter.ALL && hottestRegion != null) {
            MapStyleHelper.animateCameraTo(
                mapLibreMap = map,
                lat = hottestRegion.lat,
                lng = hottestRegion.lng,
                zoom = hottestRegion.recommendedZoom,
                durationMs = 550
            )
        } else {
            MapStyleHelper.fitCameraToPoints(
                mapLibreMap = map,
                points = points,
                paddingPx = 112,
                singlePointZoom = 13.4,
                durationMs = 550
            )
        }
    }

    val isMapDark = mapVisualTheme == MapVisualTheme.OBSIDIAN_DARK
    val glassConfig = LocalLiquidGlassConfig.current
    val accentCyan = if (isMapDark) NeonCyan else DayCyan
    val mapAmber = if (isMapDark) NeonAmber else DayOrange
    val mapEmerald = if (isMapDark) NeonEmerald else DayEmerald
    val mapViolet = if (isMapDark) NeonViolet else DayPurple
    val textPrimary = if (isMapDark) Color(0xFFF8FAFC) else DayTextPrimary
    val textSecondary = if (isMapDark) Color(0xFF94A3B8) else Color(0xFF475569)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { rootLayoutCoords = it }
            .testTag("first_strike_heatmap_screen")
    ) {
        val containerWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val screenMaxHeight = maxHeight

        // 1. Full-Viewport MapLibre Native Canvas (Robolectric-safe fallback on JVM tests)
        if (!isRobolectricRuntime()) {
            if (hostMapViewInternally) {
                val mapView = remember(activeController) { activeController.getOrCreateMapView() }

                AndroidView(
                    factory = {
                        (mapView.parent as? ViewGroup)?.removeView(mapView)
                        mapView
                    },
                    update = { },
                    onRelease = { view ->
                        runCatching { (view.parent as? ViewGroup)?.removeView(view) }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                DisposableEffect(lifecycleOwner, activeController, mapView) {
                    activeController.onStrikeTapped = { strikePoint, hotspot, screenPt ->
                        selectedStrikePoint = strikePoint
                        selectedHotspot = hotspot ?: hotspots.firstOrNull { hs ->
                            hs.points.any { it.key == strikePoint.key }
                        }
                        selectedAnchorLatLng = strikePoint.lat to strikePoint.lng
                        selectedAnchorFallbackPx = Offset(screenPt.x, screenPt.y)
                    }
                    activeController.onHotspotTapped = { hotspot, screenPt ->
                        selectedStrikePoint = hotspot.points.firstOrNull()
                        selectedHotspot = hotspot
                        selectedAnchorLatLng = hotspot.lat to hotspot.lng
                        selectedAnchorFallbackPx = Offset(screenPt.x, screenPt.y)
                    }
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_START -> activeController.onStart()
                            Lifecycle.Event.ON_RESUME -> activeController.onResume()
                            Lifecycle.Event.ON_PAUSE -> activeController.onPause()
                            Lifecycle.Event.ON_STOP -> activeController.onStop()
                            else -> Unit
                        }
                    }
                    if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                        activeController.onStart()
                    }
                    if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        activeController.onResume()
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        activeController.onStrikeTapped = null
                        activeController.onHotspotTapped = null
                        if (ownsController) {
                            activeController.destroy()
                        } else {
                            activeController.pauseForHiddenCurtain()
                        }
                    }
                }
            } else {
                // MapView is hosted persistently by LiquidGlassApp so TextureView is never detached during Map <-> Home transitions.
                DisposableEffect(activeController) {
                    activeController.onStrikeTapped = { strikePoint, hotspot, screenPt ->
                        selectedStrikePoint = strikePoint
                        selectedHotspot = hotspot ?: hotspots.firstOrNull { hs ->
                            hs.points.any { it.key == strikePoint.key }
                        }
                        selectedAnchorLatLng = strikePoint.lat to strikePoint.lng
                        selectedAnchorFallbackPx = Offset(screenPt.x, screenPt.y)
                    }
                    activeController.onHotspotTapped = { hotspot, screenPt ->
                        selectedStrikePoint = hotspot.points.firstOrNull()
                        selectedHotspot = hotspot
                        selectedAnchorLatLng = hotspot.lat to hotspot.lng
                        selectedAnchorFallbackPx = Offset(screenPt.x, screenPt.y)
                    }
                    onDispose {
                        activeController.onStrikeTapped = null
                        activeController.onHotspotTapped = null
                    }
                }
            }
        } else {
            // High-craft static dark/light tactical canvas preview for Robolectric JVM environment
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(if (isMapDark) Color(0xFF0F172A) else Color(0xFFF8F9FA))
                    // Simulated water & grid contours
                    drawRect(
                        color = if (isMapDark) Color(0xFF0E1626) else Color(0xFFAADAFF),
                        topLeft = Offset(0f, 0f),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.25f)
                    )
                    // Draw crisp static translucent Hot Zones (Blue -> Cyan -> Lime Green -> thin Yellow/Orange -> broad Coral-Red plateau)
                    // and First Strikes strictly as a tight luxurious Obsidian-Gold point glow (no First-Strike heatmap blob)
                    hotspots.forEachIndexed { idx, hotspot ->
                        val cx = size.width * (0.28f + ((idx * 0.21f) % 0.48f))
                        val cy = size.height * (0.38f + ((idx * 0.14f) % 0.28f))
                        if (hotspot.hasRoutineStrikes && displayMode != HeatmapDisplayMode.CLUSTER_PINS) {
                            val outerRadius = 78.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0.00f to Color(0xFFFF5A4E).copy(alpha = 0.86f),
                                    0.18f to Color(0xFFEF4444).copy(alpha = 0.82f),
                                    0.32f to Color(0xFFFB923C).copy(alpha = 0.76f),
                                    0.44f to Color(0xFFFDE047).copy(alpha = 0.72f),
                                    0.58f to Color(0xFF4ADE80).copy(alpha = 0.62f),
                                    0.74f to Color(0xFF22D3EE).copy(alpha = 0.46f),
                                    0.88f to Color(0xFF3B82F6).copy(alpha = 0.24f),
                                    1.00f to Color.Transparent,
                                    center = Offset(cx, cy),
                                    radius = outerRadius
                                ),
                                radius = outerRadius,
                                center = Offset(cx, cy)
                            )
                        }
                        if (hotspot.hasFirstStrikes) {
                            // Subtle, tight ambient gold shimmer around the luxurious First Strike point only
                            val pointAuraRadius = 18.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0.00f to Color(0xFFF59E0B).copy(alpha = 0.34f),
                                    0.65f to Color(0xFFF59E0B).copy(alpha = 0.12f),
                                    1.00f to Color.Transparent,
                                    center = Offset(cx, cy),
                                    radius = pointAuraRadius
                                ),
                                radius = pointAuraRadius,
                                center = Offset(cx, cy)
                            )
                        }
                    }
                }

                // Tappable hotspot indicators in Robolectric preview
                hotspots.forEachIndexed { idx, hotspot ->
                    val isRoutineOnly = hotspot.hasRoutineStrikes && !hotspot.hasFirstStrikes
                    var markerCoords by remember(hotspot.id) { mutableStateOf<LayoutCoordinates?>(null) }
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(
                                start = ((idx % 3) * 32).dp,
                                top = ((idx / 3) * 32).dp
                            )
                            .size(48.dp)
                            .clip(CircleShape)
                            .onGloballyPositioned { markerCoords = it }
                            .semantics { contentDescription = hotspot.placeName }
                            .clickable {
                                val firstPt = hotspot.points.firstOrNull()
                                selectedStrikePoint = firstPt
                                selectedHotspot = hotspot
                                selectedAnchorLatLng = (firstPt?.lat ?: hotspot.lat) to (firstPt?.lng ?: hotspot.lng)
                                selectedAnchorFallbackPx = rootLayoutCoords?.let { root ->
                                    markerCoords?.let { marker ->
                                        root.localPositionOf(
                                            marker,
                                            Offset(marker.size.width / 2f, marker.size.height / 2f)
                                        )
                                    }
                                }
                            }
                            .testTag("heatmap_hotspot_marker_${hotspot.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!isRoutineOnly) {
                            // Luxurious multi-layered Obsidian-Gold jewel dot for First Strike
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0B1221))
                                    .border(2.4.dp, Color(0xFFFBBF24), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFFBEB))
                                )
                            }
                        } else {
                            // Routine pin dot inside thermal cloud
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                                    .border(1.8.dp, Color.White, CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // 2. Floating Top Overlay Buttons (Search Individuals on Left, Filter Strip)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 12.dp, start = 14.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left: Floating People Search & Pin Button (synced with app Liquid Glass settings)
            IconButton(
                onClick = {
                    showPeopleSearchMenu = !showPeopleSearchMenu
                    if (showPeopleSearchMenu) showLayersMenu = false
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .mapGlassOrStandardSurface(
                        shape = CircleShape,
                        accentColor = accentCyan,
                        secondaryColor = NeonViolet,
                        isMapDark = isMapDark,
                        isButton = true,
                        cornerRadiusOverrideDp = 24.dp,
                        selected = showPeopleSearchMenu
                    )
                    .testTag("heatmap_search_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = when {
                        isAr -> "البحث عن الأفراد وتعيين الموقع"
                        isFr -> "Rechercher et localiser"
                        else -> "Search & Pin Individuals"
                    },
                    tint = accentCyan,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Center: Slim Floating Filter Strip (Strike Kind + Person Type)
            LazyRow(
                modifier = Modifier
                    .weight(1f)
                    .testTag("heatmap_filter_strip"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    val allSelected = selectedStrikeKindFilter == HeatmapStrikeKindFilter.ALL && selectedTypeFilter == "ALL"
                    HeatmapFilterPill(
                        label = when {
                            isAr -> "الكل"
                            isFr -> "Tout"
                            else -> "All"
                        },
                        selected = allSelected,
                        accent = accentCyan,
                        isDark = isMapDark,
                        textPrimary = textPrimary,
                        onClick = {
                            selectedStrikeKindFilter = HeatmapStrikeKindFilter.ALL
                            selectedTypeFilter = "ALL"
                            selectedHotspot = null
                            selectedStrikePoint = null
                            selectedAnchorLatLng = null
                            filterCameraFitNonce++
                        },
                        testTag = "heatmap_filter_all"
                    )
                }
                item {
                    HeatmapFilterPill(
                        label = when {
                            isAr -> "الأولى"
                            isFr -> "1ère"
                            else -> "First"
                        },
                        selected = selectedStrikeKindFilter == HeatmapStrikeKindFilter.FIRST_ONLY,
                        accent = mapAmber,
                        isDark = isMapDark,
                        textPrimary = textPrimary,
                        onClick = {
                            selectedStrikeKindFilter = if (selectedStrikeKindFilter == HeatmapStrikeKindFilter.FIRST_ONLY) {
                                HeatmapStrikeKindFilter.ALL
                            } else {
                                HeatmapStrikeKindFilter.FIRST_ONLY
                            }
                            selectedHotspot = null
                            selectedStrikePoint = null
                            selectedAnchorLatLng = null
                            filterCameraFitNonce++
                        },
                        testTag = "heatmap_filter_first"
                    )
                }
                item {
                    HeatmapFilterPill(
                        label = when {
                            isAr -> "روتيني"
                            isFr -> "Routine"
                            else -> "Routine"
                        },
                        selected = selectedStrikeKindFilter == HeatmapStrikeKindFilter.ROUTINE_ONLY,
                        accent = Color(0xFFEF4444),
                        isDark = isMapDark,
                        textPrimary = textPrimary,
                        onClick = {
                            selectedStrikeKindFilter = if (selectedStrikeKindFilter == HeatmapStrikeKindFilter.ROUTINE_ONLY) {
                                HeatmapStrikeKindFilter.ALL
                            } else {
                                HeatmapStrikeKindFilter.ROUTINE_ONLY
                            }
                            selectedHotspot = null
                            selectedStrikePoint = null
                            selectedAnchorLatLng = null
                            filterCameraFitNonce++
                        },
                        testTag = "heatmap_filter_routine"
                    )
                }
                items(availableTypeFilters) { typeCode ->
                    HeatmapFilterPill(
                        label = typeCode,
                        selected = selectedTypeFilter == typeCode,
                        accent = mapEmerald,
                        isDark = isMapDark,
                        textPrimary = textPrimary,
                        onClick = {
                            selectedTypeFilter = if (selectedTypeFilter == typeCode) "ALL" else typeCode
                            selectedHotspot = null
                            selectedStrikePoint = null
                            selectedAnchorLatLng = null
                            filterCameraFitNonce++
                        },
                        testTag = "heatmap_filter_type_$typeCode"
                    )
                }
            }
        }

        // 2b. Floating Liquid Glass People Search & Location Assignment Panel
        AnimatedVisibility(
            visible = showPeopleSearchMenu,
            enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Top) + scaleIn(initialScale = 0.94f),
            exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Top) + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 74.dp, start = 14.dp, end = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 316.dp)
                    .fillMaxWidth()
                    .mapGlassOrStandardSurface(
                        accentColor = accentCyan,
                        secondaryColor = NeonViolet,
                        isMapDark = isMapDark,
                        isButton = false,
                        fallbackCornerDp = 22.dp
                    )
                    .padding(12.dp)
                    .testTag("heatmap_all_strikes_panel"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = accentCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "البحث عن الأفراد (${allIndividuals.size})"
                                isFr -> "Rechercher individus (${allIndividuals.size})"
                                else -> "Search Individuals (${allIndividuals.size})"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { showPeopleSearchMenu = false },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .mapGlassOrStandardSurface(
                                    shape = CircleShape,
                                    accentColor = accentCyan,
                                    isMapDark = isMapDark,
                                    isButton = true,
                                    cornerRadiusOverrideDp = 18.dp
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isAr) "إغلاق البحث" else "Close search",
                                tint = textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                if (allIndividuals.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .mapGlassOrStandardSurface(
                                accentColor = accentCyan,
                                isMapDark = isMapDark,
                                isButton = true,
                                fallbackCornerDp = 14.dp
                            )
                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = accentCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (personSearchQuery.isEmpty()) {
                                Text(
                                    text = when {
                                        isAr -> "ابحث بالاسم أو النوع..."
                                        isFr -> "Rechercher nom ou type..."
                                        else -> "Search by name or type..."
                                    },
                                    fontSize = 11.sp,
                                    color = textSecondary,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = personSearchQuery,
                                onValueChange = { personSearchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = textPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(accentCyan),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("heatmap_strikes_search_input")
                            )
                        }
                        if (personSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { personSearchQuery = "" },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isAr) "مسح البحث" else "Clear search",
                                    tint = textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                if (filteredIndividuals.isEmpty()) {
                    Text(
                        text = when {
                            allIndividuals.isEmpty() -> when {
                                isAr -> "لا يوجد أفراد مسجلون بعد"
                                isFr -> "Aucun individu enregistré"
                                else -> "No individuals registered yet"
                            }
                            else -> when {
                                isAr -> "لا توجد نتائج مطابقة"
                                isFr -> "Aucun résultat correspondant"
                                else -> "No matching individuals"
                            }
                        },
                        fontSize = 11.5.sp,
                        color = textSecondary,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                    )
                } else {
                    val searchListMaxHeight = (screenMaxHeight - 340.dp).coerceIn(120.dp, 280.dp)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = searchListMaxHeight),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredIndividuals, key = { it.id }) { person ->
                            val personPoints = mappedPointsByPersonId[person.id].orEmpty()
                            val primaryPt = personPoints.firstOrNull()
                            val targetLat = if (person.hasFirstStrikeLocation) person.firstStrikeLat else primaryPt?.lat
                            val targetLng = if (person.hasFirstStrikeLocation) person.firstStrikeLng else primaryPt?.lng
                            val hasPinnedLocation = targetLat != null && targetLng != null
                            val isFocused = focusedStrikePerson?.id == person.id ||
                                (focusedStrikePoint != null && focusedStrikePoint.individualId == person.id)
                            val rowAccent = if (hasPinnedLocation) NeonAmber else accentCyan
                            val placeLabel = when {
                                person.firstStrikePlaceName.isNotBlank() -> person.firstStrikePlaceName
                                primaryPt?.placeName?.isNotBlank() == true -> primaryPt.placeName
                                hasPinnedLocation -> String.format(java.util.Locale.US, "%.4f, %.4f", targetLat, targetLng)
                                isAr -> "بدون موقع — اضغط لتعيين الموقع"
                                isFr -> "Sans position — appuyez pour placer"
                                else -> "No location — tap to set pin"
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .mapGlassOrStandardSurface(
                                        accentColor = if (isFocused) accentCyan else rowAccent,
                                        secondaryColor = NeonViolet,
                                        isMapDark = isMapDark,
                                        isButton = true,
                                        fallbackCornerDp = 14.dp,
                                        selected = isFocused
                                    )
                                    .clickable {
                                        if (targetLat != null && targetLng != null) {
                                            activeController.hasAutoFramed = true
                                            activeController.focusedStrikePoint = primaryPt
                                            activeController.focusedStrikePerson = person
                                            showPeopleSearchMenu = false
                                            mapLibreRef?.let { map ->
                                                MapStyleHelper.animateCameraTo(
                                                    mapLibreMap = map,
                                                    lat = targetLat,
                                                    lng = targetLng,
                                                    zoom = 16.0,
                                                    durationMs = 850
                                                )
                                            }
                                        } else {
                                            personForLocationPicker = person
                                        }
                                    }
                                    .minimumInteractiveComponentSize()
                                    .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                                    .testTag("heatmap_strike_list_item_${person.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(rowAccent.copy(alpha = 0.18f))
                                            .border(
                                                width = 1.dp,
                                                color = rowAccent.copy(alpha = 0.7f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (hasPinnedLocation) Icons.Default.LocationOn else Icons.Default.AddLocationAlt,
                                            contentDescription = null,
                                            tint = rowAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = person.fullName,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = PlusJakartaSans,
                                                color = textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            GlassTypeBadge(type = person.type, darkTheme = isMapDark)
                                        }
                                        Text(
                                            text = if (isAr) {
                                                "$placeLabel • ${person.strikeCount} ضربة"
                                            } else {
                                                "$placeLabel • ${person.strikeCount}x"
                                            },
                                            fontSize = 10.5.sp,
                                            color = if (isFocused) accentCyan else textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (hasPinnedLocation) {
                                        Icon(
                                            imageVector = Icons.Default.NearMe,
                                            contentDescription = when {
                                                isAr -> "الانتقال إلى الموقع"
                                                isFr -> "Aller à l'emplacement"
                                                else -> "Go to location"
                                            },
                                            tint = accentCyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { personForLocationPicker = person },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("heatmap_assign_location_btn_${person.id}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .mapGlassOrStandardSurface(
                                                    shape = CircleShape,
                                                    accentColor = if (hasPinnedLocation) accentCyan else mapAmber,
                                                    isMapDark = isMapDark,
                                                    isButton = true,
                                                    cornerRadiusOverrideDp = 19.dp
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AddLocationAlt,
                                                contentDescription = when {
                                                    isAr -> "تعيين الموقع على الخريطة"
                                                    isFr -> "Définir l'emplacement"
                                                    else -> "Set location on map"
                                                },
                                                tint = if (hasPinnedLocation) textSecondary else mapAmber,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Lower HUD & Entry Control: Elevated "Swipe up to hide map" pill centered at bottom
        var bottomDockCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        val latestOnDragDelta by rememberUpdatedState(onCurtainDragDelta)
        val latestOnDragEnd by rememberUpdatedState(onCurtainDragEnd)
        val latestOnEnterApp by rememberUpdatedState(onEnterApp)

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onGloballyPositioned { bottomDockCoords = it }
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val rootDown = bottomDockCoords?.localToRoot(down.position) ?: down.position
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, rootDown)
                        var draggingUp = false
                        var lastRootY = rootDown.y
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (draggingUp) {
                                    val velY = tracker.calculateVelocity().y
                                    val endCb = latestOnDragEnd
                                    if (endCb != null) {
                                        endCb(velY)
                                    } else {
                                        latestOnEnterApp()
                                    }
                                }
                                break
                            }
                            val rootPos = bottomDockCoords?.localToRoot(change.position) ?: change.position
                            tracker.addPosition(change.uptimeMillis, rootPos)
                            val totalDy = rootPos.y - rootDown.y
                            val totalDx = rootPos.x - rootDown.x
                            if (!draggingUp) {
                                if (totalDy < -slop && abs(totalDy) > abs(totalDx) * 1.05f) {
                                    draggingUp = true
                                    val deltaY = rootPos.y - lastRootY
                                    if (deltaY != 0f) {
                                        latestOnDragDelta?.invoke(deltaY)
                                    }
                                    change.consume()
                                } else if (abs(totalDx) > slop && abs(totalDx) > abs(totalDy)) {
                                    break
                                }
                            } else {
                                val deltaY = rootPos.y - lastRootY
                                if (deltaY != 0f) {
                                    latestOnDragDelta?.invoke(deltaY)
                                }
                                change.consume()
                            }
                            lastRootY = rootPos.y
                        }
                    }
                }
                .background(
                    Brush.verticalGradient(
                        colorStops = if (isMapDark) {
                            arrayOf(
                                0.0f to Color.Transparent,
                                0.45f to Color(0x5502050B),
                                1.0f to Color(0xBF020408)
                            )
                        } else {
                            arrayOf(
                                0.0f to Color.Transparent,
                                0.45f to Color(0x48E2E8F0),
                                1.0f to Color(0xB8F8FAFC)
                            )
                        }
                    )
                )
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 16.dp)
                .testTag("heatmap_lower_hud_dock"),
            contentAlignment = Alignment.BottomCenter
        ) {
            ElevatedSwipeUpBeaconPill(
                label = when {
                    isAr -> "اسحب لأعلى لإخفاء الخريطة"
                    isFr -> "Glisser vers le haut"
                    else -> "Swipe up to hide map"
                },
                accentCyan = accentCyan,
                textPrimary = textPrimary,
                isMapDark = isMapDark,
                onClick = onEnterApp
            )
        }

        // 4. Bottom-Right Expandable Map Style & Layers Panel (independent container so action buttons never shift or flee)
        val layersPanelMaxHeight = (screenMaxHeight - 300.dp).coerceIn(180.dp, 420.dp)
        Box(
            modifier = Modifier
                .align(AbsoluteAlignment.BottomRight)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 14.dp, end = 14.dp, bottom = 210.dp),
            contentAlignment = AbsoluteAlignment.BottomRight
        ) {
            AnimatedVisibility(
                visible = showLayersMenu,
                enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Bottom) + scaleIn(initialScale = 0.94f),
                exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Bottom) + scaleOut(targetScale = 0.94f)
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 264.dp)
                        .fillMaxWidth()
                        .heightIn(max = layersPanelMaxHeight)
                        .mapGlassOrStandardSurface(
                            accentColor = accentCyan,
                            secondaryColor = NeonViolet,
                            isMapDark = isMapDark,
                            isButton = false,
                            fallbackCornerDp = 22.dp
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                        .testTag("heatmap_layers_panel"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when {
                                isAr -> "طبقات ومظهر الخريطة"
                                isFr -> "Style & Couches"
                                else -> "Map Style & Layers"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            color = textPrimary
                        )
                        IconButton(
                            onClick = { showLayersMenu = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .mapGlassOrStandardSurface(
                                        shape = CircleShape,
                                        accentColor = accentCyan,
                                        isMapDark = isMapDark,
                                        isButton = true,
                                        cornerRadiusOverrideDp = 17.dp
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close layers",
                                    tint = textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Theme Switcher: Obsidian Dark vs Classic Light
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LayerChipButton(
                            label = when {
                                isAr -> "داكن فاخر"
                                isFr -> "Sombre"
                                else -> "Obsidian Dark"
                            },
                            selected = mapVisualTheme == MapVisualTheme.OBSIDIAN_DARK,
                            accent = accentCyan,
                            isDark = isMapDark,
                            onClick = { activeController.mapVisualTheme = MapVisualTheme.OBSIDIAN_DARK },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("heatmap_theme_dark_btn")
                        )
                        LayerChipButton(
                            label = when {
                                isAr -> "نهاري كلاسيك"
                                isFr -> "Clair"
                                else -> "Classic Light"
                            },
                            selected = mapVisualTheme == MapVisualTheme.CLASSIC_LIGHT,
                            accent = mapAmber,
                            isDark = isMapDark,
                            onClick = { activeController.mapVisualTheme = MapVisualTheme.CLASSIC_LIGHT },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("heatmap_theme_light_btn")
                        )
                    }

                    // 3D Extruded Buildings Toggle (minZoom = 15f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .mapGlassOrStandardSurface(
                                accentColor = accentCyan,
                                isMapDark = isMapDark,
                                isButton = true,
                                fallbackCornerDp = 14.dp
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ViewInAr,
                                contentDescription = null,
                                tint = accentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    isAr -> "مباني ثلاثية الأبعاد"
                                    isFr -> "Bâtiments 3D"
                                    else -> "3D Buildings"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }
                        Switch(
                            checked = show3dBuildings,
                            onCheckedChange = { activeController.show3dBuildings = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = accentCyan,
                                checkedTrackColor = accentCyan.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.testTag("heatmap_3d_buildings_toggle")
                        )
                    }

                    // Display Mode: Hybrid / Heatmap Glow / Cluster Pins
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = when {
                                isAr -> "نمط العرض الحراري"
                                isFr -> "Mode d'affichage"
                                else -> "Visualization Mode"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LayerChipButton(
                                label = if (isAr) "مختلط" else if (isFr) "Hybride" else "Hybrid",
                                selected = displayMode == HeatmapDisplayMode.HYBRID,
                                accent = accentCyan,
                                isDark = isMapDark,
                                onClick = { activeController.displayMode = HeatmapDisplayMode.HYBRID },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("heatmap_mode_hybrid_btn")
                            )
                            LayerChipButton(
                                label = if (isAr) "حراري" else if (isFr) "Chaleur" else "Heat",
                                selected = displayMode == HeatmapDisplayMode.HEATMAP_GLOW,
                                accent = mapAmber,
                                isDark = isMapDark,
                                onClick = { activeController.displayMode = HeatmapDisplayMode.HEATMAP_GLOW },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("heatmap_mode_heat_btn")
                            )
                            LayerChipButton(
                                label = if (isAr) "دبابيس" else if (isFr) "Points" else "Pins",
                                selected = displayMode == HeatmapDisplayMode.CLUSTER_PINS,
                                accent = mapEmerald,
                                isDark = isMapDark,
                                onClick = { activeController.displayMode = HeatmapDisplayMode.CLUSTER_PINS },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("heatmap_mode_pins_btn")
                            )
                        }
                    }

                    // Compact Halo Color Legend: First Strike (Luxury Obsidian-Gold Point) vs Hot Zones (Translucent Spectral Heatmap)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .mapGlassOrStandardSurface(
                                accentColor = mapAmber,
                                secondaryColor = mapEmerald,
                                isMapDark = isMapDark,
                                isButton = true,
                                fallbackCornerDp = 12.dp
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("heatmap_halo_legend"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0B1221))
                                    .border(1.8.dp, Color(0xFFFBBF24), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(3.5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFFBEB))
                                )
                            }
                            Text(
                                text = "First Strike",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            0.00f to Color(0xFFEF3E38),
                                            0.44f to Color(0xFFF43A34),
                                            0.56f to Color(0xFFFBE922),
                                            0.72f to Color(0xFF42F252),
                                            0.88f to Color(0xFF38DEF0),
                                            1.00f to Color(0xFF4080FF)
                                        )
                                    )
                            )
                            Text(
                                text = if (isAr) "المناطق الساخنة" else if (isFr) "Zones chaudes" else "Hot Zones",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = mapEmerald
                            )
                        }
                    }
                }
            }
        }

        // 4b. Stationary Bottom-Right Action Buttons (physical right edge in both LTR & RTL), strictly above "Swipe up to hide map"
        Column(
            modifier = Modifier
                .align(AbsoluteAlignment.BottomRight)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 14.dp, bottom = 92.dp),
            horizontalAlignment = AbsoluteAlignment.Right,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = triggerKnowMyLocation,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .mapGlassOrStandardSurface(
                        shape = CircleShape,
                        accentColor = accentCyan,
                        secondaryColor = mapEmerald,
                        isMapDark = isMapDark,
                        isButton = true,
                        cornerRadiusOverrideDp = 24.dp
                    )
                    .testTag("heatmap_know_location_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = when {
                        isAr -> "موقعي الحالي"
                        isFr -> "Ma position"
                        else -> "Know My Location"
                    },
                    tint = accentCyan,
                    modifier = Modifier.size(21.dp)
                )
            }

            // Map Style & Layers Button positioned directly below Know My Location and above Swipe Up pill (darkened styling)
            IconButton(
                onClick = {
                    showLayersMenu = !showLayersMenu
                    if (showLayersMenu) showPeopleSearchMenu = false
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .mapGlassOrStandardSurface(
                        shape = CircleShape,
                        accentColor = if (showLayersMenu) {
                            if (isMapDark) accentCyan else Color(0xFF38BDF8)
                        } else {
                            if (isMapDark) mapAmber else Color(0xFFFBBF24)
                        },
                        secondaryColor = mapViolet,
                        isMapDark = isMapDark,
                        isButton = true,
                        cornerRadiusOverrideDp = 24.dp,
                        selected = showLayersMenu,
                        isDarkened = true
                    )
                    .testTag("heatmap_layers_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = when {
                        isAr -> "طبقات ومظهر الخريطة"
                        isFr -> "Style & Couches"
                        else -> "Map Style & Layers"
                    },
                    tint = if (isMapDark) accentCyan else Color(0xFF38BDF8),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        // 5. Interactive Compact Circular Striker Popup emerging directly out of & covering the tapped hotspot
        val inspected = selectedHotspot
        val activeStrike = selectedStrikePoint ?: inspected?.points?.firstOrNull()
        val hasPopup = inspected != null || activeStrike != null
        LaunchedEffect(hasPopup) {
            activeController.isPopupSelectionOpen = hasPopup
        }
        if (hasPopup) {
            val matchedPerson = activeStrike?.let { pt ->
                allIndividuals.firstOrNull { it.id == pt.individualId }
            }
            val peopleInHotspot = remember(inspected, matchedPerson, activeStrike) {
                val basePeople = inspected?.individuals.orEmpty()
                when {
                    basePeople.isNotEmpty() -> basePeople
                    matchedPerson != null -> listOf(matchedPerson)
                    activeStrike != null -> listOf(
                        Individual(
                            id = activeStrike.individualId,
                            fullName = activeStrike.individualName,
                            type = activeStrike.individualType,
                            length = 0.0,
                            width = 0.0,
                            size = 0.0,
                            sScore = 0.0,
                            fScore = 0.0,
                            cScore = 0.0,
                            boost = activeStrike.boost,
                            strikeCount = activeStrike.strikeCount,
                            firstStrikeLat = activeStrike.lat,
                            firstStrikeLng = activeStrike.lng,
                            firstStrikePlaceName = activeStrike.placeName
                        )
                    )
                    else -> emptyList()
                }
            }

            if (peopleInHotspot.isNotEmpty()) {
                val initialIndex = remember(peopleInHotspot, activeStrike) {
                    val idx = activeStrike?.let { st ->
                        peopleInHotspot.indexOfFirst { it.id == st.individualId }
                    } ?: 0
                    if (idx >= 0) idx else 0
                }
                var currentIndex by remember(peopleInHotspot, initialIndex) {
                    mutableIntStateOf(initialIndex)
                }
                val safeIndex = currentIndex.coerceIn(0, peopleInHotspot.lastIndex)
                val displayedPerson = peopleInHotspot[safeIndex]
                val isFirstStrikeAccent = activeStrike?.isFirstStrike ?: (inspected?.hasFirstStrikes == true)

                val projectionEpoch = activeController.cameraProjectionEpoch
                val liveProjectedAnchor = remember(
                    mapLibreRef,
                    selectedAnchorLatLng,
                    projectionEpoch,
                    selectedAnchorFallbackPx
                ) {
                    val latLng = selectedAnchorLatLng
                    val map = mapLibreRef
                    if (!isRobolectricRuntime() && map != null && latLng != null) {
                        val pt = map.projection.toScreenLocation(LatLng(latLng.first, latLng.second))
                        Offset(pt.x, pt.y)
                    } else {
                        selectedAnchorFallbackPx
                    }
                } ?: Offset(containerWidthPx / 2f, containerHeightPx / 2f)

                val clearSelection = {
                    selectedHotspot = null
                    selectedStrikePoint = null
                    selectedAnchorLatLng = null
                    selectedAnchorFallbackPx = null
                }

                HotspotCircularStrikerPopup(
                    person = displayedPerson,
                    anchorPx = liveProjectedAnchor,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    anchorKey = activeStrike?.key ?: inspected?.id ?: "${displayedPerson.id}",
                    totalPeople = peopleInHotspot.size,
                    activeIndex = safeIndex,
                    isFirstStrikeAccent = isFirstStrikeAccent,
                    isDark = isMapDark,
                    accentCyan = accentCyan,
                    isAr = isAr,
                    isFr = isFr,
                    onPrevious = {
                        currentIndex = if (safeIndex == 0) peopleInHotspot.lastIndex else safeIndex - 1
                    },
                    onNext = {
                        currentIndex = (safeIndex + 1) % peopleInHotspot.size
                    },
                    onOpenProfile = {
                        val targetId = displayedPerson.id
                        clearSelection()
                        onNavigateToPersonProfile(targetId)
                    },
                    onDismiss = clearSelection
                )
            }
        }
    }

    personForLocationPicker?.let { target ->
        val personMappedPoints = remember(target.id, allStrikeEvents) {
            MapStyleHelper.collectAllMappedPoints(
                listOf(target),
                allStrikeEvents.filter { it.individualId == target.id }
            )
        }
        FirstStrikeLocationPickerDialog(
            initialLat = target.firstStrikeLat,
            initialLng = target.firstStrikeLng,
            initialPlaceName = target.firstStrikePlaceName,
            currentLang = currentLang,
            isDarkTheme = isMapDark,
            personName = target.fullName,
            existingPersonLocations = personMappedPoints,
            onConfirm = { lat, lng, place ->
                viewModel.updatePersonFirstStrikeLocation(target.id, lat, lng, place)
                activeController.hasAutoFramed = true
                activeController.focusedStrikePerson = target.copy(
                    firstStrikeLat = lat,
                    firstStrikeLng = lng,
                    firstStrikePlaceName = place
                )
                activeController.focusedStrikePoint = null
                mapLibreRef?.let { map ->
                    MapStyleHelper.animateCameraTo(
                        mapLibreMap = map,
                        lat = lat,
                        lng = lng,
                        zoom = 15.5,
                        durationMs = 800
                    )
                }
                personForLocationPicker = null
                showPeopleSearchMenu = false
            },
            onClear = {
                viewModel.updatePersonFirstStrikeLocation(target.id, null, null, "")
                personForLocationPicker = null
            },
            onDismiss = { personForLocationPicker = null }
        )
    }
}

@Composable
private fun HotspotCircularStrikerPopup(
    person: Individual,
    anchorPx: Offset,
    containerWidthPx: Float,
    containerHeightPx: Float,
    anchorKey: String,
    totalPeople: Int,
    activeIndex: Int,
    isFirstStrikeAccent: Boolean,
    isDark: Boolean,
    accentCyan: Color,
    isAr: Boolean,
    isFr: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenProfile: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(enabled = true) { onDismiss() }

    val popupScale = remember(anchorKey) { Animatable(0.08f) }
    val popupAlpha = remember(anchorKey) { Animatable(0f) }
    val rippleProgress = remember(anchorKey) { Animatable(0f) }

    LaunchedEffect(anchorKey) {
        launch {
            popupScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 380f
                )
            )
        }
        launch {
            popupAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 150)
            )
        }
        launch {
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420)
            )
        }
    }

    val primaryAccent = if (isFirstStrikeAccent) NeonAmber else accentCyan
    val secondaryAccent = if (isFirstStrikeAccent) Color(0xFFFDE68A) else NeonEmerald
    val textPrimary = if (isDark) Color(0xFFF8FAFC) else DayTextPrimary
    val textSecondary = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    val strikeUnitLabel = when {
        isAr -> when (person.strikeCount) {
            1 -> "ضربة"
            2 -> "ضربتان"
            in 3..10 -> "ضربات"
            else -> "ضربة"
        }
        isFr -> if (person.strikeCount == 1) "strike" else "strikes"
        else -> if (person.strikeCount == 1) "Strike" else "Strikes"
    }

    val density = LocalDensity.current
    val circleDiameterDp = 152.dp
    val haloSizeDp = 176.dp

    val haloSizePx = with(density) { haloSizeDp.toPx() }
    val edgePaddingPx = with(density) { 10.dp.toPx() }
    val statusTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val navBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val topSafePx = statusTopPx + with(density) { 74.dp.toPx() }
    val bottomSafePx = navBottomPx + with(density) { 98.dp.toPx() }

    val leftPx = (anchorPx.x - haloSizePx / 2f)
        .coerceIn(edgePaddingPx, (containerWidthPx - haloSizePx - edgePaddingPx).coerceAtLeast(edgePaddingPx))
    val topPx = (anchorPx.y - haloSizePx / 2f)
        .coerceIn(topSafePx, (containerHeightPx - haloSizePx - bottomSafePx).coerceAtLeast(topSafePx))

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle scrim behind the circle to dismiss when tapping elsewhere on the map
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.24f * popupAlpha.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                .size(haloSizeDp)
                .graphicsLayer {
                    scaleX = popupScale.value
                    scaleY = popupScale.value
                    alpha = popupAlpha.value
                    transformOrigin = TransformOrigin.Center
                }
                .then(
                    if (totalPeople > 1) {
                        Modifier.pointerInput(totalPeople, activeIndex) {
                            var totalDrag = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { totalDrag = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    totalDrag += dragAmount
                                    change.consume()
                                },
                                onDragEnd = {
                                    if (totalDrag > 36f) onPrevious()
                                    else if (totalDrag < -36f) onNext()
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .testTag("heatmap_hotspot_sheet"),
            contentAlignment = Alignment.Center
        ) {
            // Ambient jewel halo + expanding burst ring emerging from the hotspot
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to primaryAccent.copy(alpha = if (isDark) 0.40f else 0.28f),
                        0.58f to secondaryAccent.copy(alpha = if (isDark) 0.16f else 0.12f),
                        0.86f to primaryAccent.copy(alpha = 0.06f),
                        1.00f to Color.Transparent,
                        center = center,
                        radius = size.minDimension / 2f
                    ),
                    radius = size.minDimension / 2f,
                    center = center
                )
                val pulseAlpha = (1f - rippleProgress.value).coerceIn(0f, 1f) * 0.65f
                if (pulseAlpha > 0.01f) {
                    drawCircle(
                        color = primaryAccent.copy(alpha = pulseAlpha),
                        radius = (size.minDimension * 0.34f) + (size.minDimension * 0.16f * rippleProgress.value),
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            val glassConfig = LocalLiquidGlassConfig.current
            // Compact Circular Striker Window covering the hotspot (synced with app Liquid Glass settings)
            Box(
                modifier = Modifier
                    .size(circleDiameterDp)
                    .mapGlassOrStandardSurface(
                        shape = CircleShape,
                        accentColor = primaryAccent,
                        secondaryColor = secondaryAccent,
                        isMapDark = isDark,
                        isButton = true,
                        cornerRadiusOverrideDp = 76.dp,
                        selected = true
                    )
                    .then(
                        if (!glassConfig.customGlassEnabled) {
                            Modifier.border(
                                width = 1.8.dp,
                                brush = Brush.sweepGradient(
                                    listOf(
                                        primaryAccent,
                                        Color.White.copy(alpha = if (isDark) 0.72f else 0.95f),
                                        secondaryAccent,
                                        primaryAccent.copy(alpha = 0.65f),
                                        primaryAccent
                                    )
                                ),
                                shape = CircleShape
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable(onClick = onOpenProfile)
                    .testTag("hotspot_person_item_${person.id}"),
                contentAlignment = Alignment.Center
            ) {
                // Subtle crystal specular highlight & inner hairline ring
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.00f to Color.White.copy(alpha = if (isDark) 0.14f else 0.65f),
                            0.55f to Color.Transparent,
                            center = Offset(size.width * 0.30f, size.height * 0.20f),
                            radius = size.minDimension * 0.48f
                        ),
                        radius = size.minDimension * 0.48f,
                        center = Offset(size.width * 0.30f, size.height * 0.20f)
                    )
                    drawCircle(
                        color = primaryAccent.copy(alpha = if (isDark) 0.26f else 0.32f),
                        radius = (size.minDimension / 2f) - 7.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Strictly ONLY Striker Name and Strike Count below it
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = person.fullName,
                        fontSize = 15.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSans,
                        color = textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(7.dp))

                    Box(
                        modifier = Modifier
                            .width(30.dp)
                            .height(1.5.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        primaryAccent,
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "${person.strikeCount}",
                        fontSize = 25.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PlusJakartaSans,
                        color = primaryAccent,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = strikeUnitLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                if (totalPeople > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(totalPeople.coerceAtMost(8)) { dotIdx ->
                            val isCurrent = dotIdx == (activeIndex % totalPeople.coerceAtMost(8))
                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 6.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCurrent) primaryAccent
                                        else textSecondary.copy(alpha = 0.35f)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LayerChipButton(
    label: String,
    selected: Boolean,
    accent: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor = when {
        selected -> accent
        isDark -> Color(0xFFE2E8F0)
        else -> Color(0xFF1E293B)
    }

    Box(
        modifier = modifier
            .sizeIn(minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .mapGlassOrStandardSurface(
                    accentColor = accent,
                    secondaryColor = if (selected) accent else NeonViolet,
                    isMapDark = isDark,
                    isButton = true,
                    fallbackCornerDp = 12.dp,
                    selected = selected
                )
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeatmapFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    isDark: Boolean,
    textPrimary: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(36.dp)
                .mapGlassOrStandardSurface(
                    accentColor = if (selected) accent else (if (isDark) NeonCyan else DayCyan),
                    secondaryColor = if (selected) accent else NeonViolet,
                    isMapDark = isDark,
                    isButton = true,
                    selected = selected
                )
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                fontFamily = PlusJakartaSans,
                color = if (selected) accent else textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun Modifier.mapGlassOrStandardSurface(
    shape: Shape? = null,
    accentColor: Color,
    secondaryColor: Color = NeonViolet,
    isMapDark: Boolean,
    isButton: Boolean = false,
    cornerRadiusOverrideDp: Dp? = null,
    fallbackCornerDp: Dp = 16.dp,
    selected: Boolean = false,
    isDarkened: Boolean = false
): Modifier {
    val glassConfig = LocalLiquidGlassConfig.current
    if (glassConfig.customGlassEnabled) {
        val resolvedShape = shape ?: RoundedCornerShape(
            cornerRadiusOverrideDp ?: if (isButton) {
                (glassConfig.cornerRadiusDp * 0.72f).coerceIn(10f, 24f).dp
            } else {
                glassConfig.cornerRadiusDp.dp
            }
        )
        return this.liquidGlassSurface(
            shape = resolvedShape,
            accentColor = accentColor,
            secondaryColor = secondaryColor,
            isDarkTheme = isMapDark,
            isButton = isButton,
            selected = selected,
            configOverride = glassConfig,
            cornerRadiusOverrideDp = cornerRadiusOverrideDp,
            isDarkened = isDarkened
        )
    }

    val stdShape = shape ?: RoundedCornerShape(cornerRadiusOverrideDp ?: fallbackCornerDp)
    val stdBg = when {
        isDarkened && selected -> accentColor.copy(alpha = 0.28f).compositeOver(Color(0xFF040914))
        isDarkened -> Color(0xEB040914)
        selected -> accentColor.copy(alpha = if (isMapDark) 0.24f else 0.16f)
        isMapDark -> Color(0xDC0B1324)
        else -> Color(0xF0FFFFFF)
    }
    val stdBorder = if (selected) {
        accentColor
    } else {
        accentColor.copy(alpha = if (isDarkened) 0.58f else if (isMapDark) 0.48f else 0.42f)
    }
    return this
        .clip(stdShape)
        .background(stdBg)
        .border(if (selected) 1.35.dp else 1.dp, stdBorder, stdShape)
}
