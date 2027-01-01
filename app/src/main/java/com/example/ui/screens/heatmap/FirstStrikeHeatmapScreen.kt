package com.example.ui.screens

import android.Manifest
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Individual
import com.example.ui.components.HeatmapOfflineShimmerOverlay
import com.example.ui.components.hasLocationPermission
import com.example.ui.components.resolveBestLocation
import com.example.ui.map.FirstStrikeHotspot
import com.example.ui.map.MapStyleHelper
import com.example.ui.map.MapVisualTheme
import com.example.ui.map.MappedStrikePoint
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import java.util.Locale
import kotlinx.coroutines.delay
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

internal enum class HeatmapStrikeKindFilter {
    ALL,
    FIRST_ONLY,
    ROUTINE_ONLY
}

private fun normalizeIndividualType(raw: String): String =
    raw.trim().uppercase(Locale.US)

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
    val isNetworkOnline by viewModel.isNetworkOnline.collectAsStateWithLifecycle()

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

    val clearPopupSelection = {
        selectedHotspot = null
        selectedStrikePoint = null
        selectedAnchorLatLng = null
        selectedAnchorFallbackPx = null
    }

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

    LaunchedEffect(mapLibreRef, loadedStyleRef) {
        if (mapLibreRef != null && loadedStyleRef == null && !activeController.fallbackStyleApplied) {
            delay(4000L)
            if (activeController.loadedStyle == null && !activeController.fallbackStyleApplied) {
                activeController.applyFallbackOfflineStyleIfNeeded()
            }
        }
    }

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

    LaunchedEffect(isCurtainFullyOpen, mapLibreRef, loadedStyleRef) {
        if (isCurtainFullyOpen && mapLibreRef != null && loadedStyleRef != null) {
            activeController.requestImmediateHotspotSync(forceCameraRefresh = false)
        }
    }

    LaunchedEffect(mapLibreRef, loadedStyleRef, hottestRegion) {
        val map = mapLibreRef ?: return@LaunchedEffect
        val target = hottestRegion ?: return@LaunchedEffect
        if (loadedStyleRef != null && !activeController.hasAutoFramed && !activeController.hasUserInteracted) {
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
    val palette = rememberEditorialProfilePalette(isMapDark)
    val accentCyan = palette.inkPrimary
    val mapAmber = palette.amberAccent
    val mapEmerald = palette.verifiedEmerald
    val textPrimary = palette.inkPrimary
    val textSecondary = palette.inkSecondary

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { rootLayoutCoords = it }
            .testTag("first_strike_heatmap_screen")
    ) {
        val containerWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val screenMaxHeight = maxHeight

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
                        if (ownsController) activeController.destroy() else activeController.pauseForHiddenCurtain()
                    }
                }
            } else {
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
            HeatmapRobolectricPreview(
                isMapDark = isMapDark,
                hotspots = hotspots,
                displayMode = displayMode,
                rootLayoutCoords = rootLayoutCoords,
                onHotspotSelected = { hotspot, firstPt, anchorLatLng, anchorFallbackPx ->
                    selectedStrikePoint = firstPt
                    selectedHotspot = hotspot
                    selectedAnchorLatLng = anchorLatLng
                    selectedAnchorFallbackPx = anchorFallbackPx
                }
            )
        }

        HeatmapTopBarAndFilters(
            showPeopleSearchMenu = showPeopleSearchMenu,
            onToggleSearch = {
                showPeopleSearchMenu = !showPeopleSearchMenu
                if (showPeopleSearchMenu) showLayersMenu = false
            },
            selectedStrikeKindFilter = selectedStrikeKindFilter,
            selectedTypeFilter = selectedTypeFilter,
            availableTypeFilters = availableTypeFilters,
            onSelectAll = {
                selectedStrikeKindFilter = HeatmapStrikeKindFilter.ALL
                selectedTypeFilter = "ALL"
                clearPopupSelection()
                filterCameraFitNonce++
            },
            onToggleFirstOnly = {
                selectedStrikeKindFilter = if (selectedStrikeKindFilter == HeatmapStrikeKindFilter.FIRST_ONLY) {
                    HeatmapStrikeKindFilter.ALL
                } else {
                    HeatmapStrikeKindFilter.FIRST_ONLY
                }
                clearPopupSelection()
                filterCameraFitNonce++
            },
            onToggleRoutineOnly = {
                selectedStrikeKindFilter = if (selectedStrikeKindFilter == HeatmapStrikeKindFilter.ROUTINE_ONLY) {
                    HeatmapStrikeKindFilter.ALL
                } else {
                    HeatmapStrikeKindFilter.ROUTINE_ONLY
                }
                clearPopupSelection()
                filterCameraFitNonce++
            },
            onToggleType = { typeCode ->
                selectedTypeFilter = if (selectedTypeFilter == typeCode) "ALL" else typeCode
                clearPopupSelection()
                filterCameraFitNonce++
            },
            palette = palette,
            accentCyan = accentCyan,
            mapAmber = mapAmber,
            mapEmerald = mapEmerald,
            textPrimary = textPrimary,
            isMapDark = isMapDark,
            isAr = isAr,
            isFr = isFr,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        HeatmapPeopleSearchPanel(
            visible = showPeopleSearchMenu,
            allIndividuals = allIndividuals,
            filteredIndividuals = filteredIndividuals,
            mappedPointsByPersonId = mappedPointsByPersonId,
            personSearchQuery = personSearchQuery,
            onSearchQueryChange = { personSearchQuery = it },
            focusedStrikePerson = focusedStrikePerson,
            focusedStrikePoint = focusedStrikePoint,
            activeController = activeController,
            mapLibreRef = mapLibreRef,
            screenMaxHeight = screenMaxHeight,
            palette = palette,
            accentCyan = accentCyan,
            mapAmber = mapAmber,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            isMapDark = isMapDark,
            isAr = isAr,
            isFr = isFr,
            onDismiss = { showPeopleSearchMenu = false },
            onAssignLocation = { personForLocationPicker = it },
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 74.dp, start = 14.dp, end = 14.dp)
        )

        if (!isNetworkOnline) {
            HeatmapOfflineShimmerOverlay(
                isDarkTheme = isAppDarkTheme,
                modifier = Modifier.fillMaxSize()
            )
        }

        HeatmapLowerHudDock(
            isAr = isAr,
            isFr = isFr,
            isMapDark = isMapDark,
            accentCyan = accentCyan,
            textPrimary = textPrimary,
            onCurtainDragDelta = onCurtainDragDelta,
            onCurtainDragEnd = onCurtainDragEnd,
            onEnterApp = onEnterApp,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        HeatmapLayersPanel(
            visible = showLayersMenu,
            screenMaxHeight = screenMaxHeight,
            mapVisualTheme = mapVisualTheme,
            show3dBuildings = show3dBuildings,
            displayMode = displayMode,
            activeController = activeController,
            palette = palette,
            accentCyan = accentCyan,
            mapAmber = mapAmber,
            mapEmerald = mapEmerald,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            isMapDark = isMapDark,
            isAr = isAr,
            isFr = isFr,
            onDismiss = { showLayersMenu = false },
            modifier = Modifier.align(AbsoluteAlignment.BottomRight)
        )

        HeatmapBottomRightActions(
            showLayersMenu = showLayersMenu,
            palette = palette,
            accentCyan = accentCyan,
            isMapDark = isMapDark,
            isAr = isAr,
            isFr = isFr,
            onKnowMyLocation = triggerKnowMyLocation,
            onToggleLayers = {
                showLayersMenu = !showLayersMenu
                if (showLayersMenu) showPeopleSearchMenu = false
            },
            modifier = Modifier.align(AbsoluteAlignment.BottomRight)
        )

        HeatmapPopupOverlay(
            selectedHotspot = selectedHotspot,
            selectedStrikePoint = selectedStrikePoint,
            selectedAnchorLatLng = selectedAnchorLatLng,
            selectedAnchorFallbackPx = selectedAnchorFallbackPx,
            allIndividuals = allIndividuals,
            activeController = activeController,
            mapLibreRef = mapLibreRef,
            containerWidthPx = containerWidthPx,
            containerHeightPx = containerHeightPx,
            isMapDark = isMapDark,
            accentCyan = accentCyan,
            isAr = isAr,
            isFr = isFr,
            onClearSelection = clearPopupSelection,
            onNavigateToPersonProfile = onNavigateToPersonProfile
        )
    }

    personForLocationPicker?.let { target ->
        HeatmapLocationPickerHost(
            target = target,
            allStrikeEvents = allStrikeEvents,
            currentLang = currentLang,
            isMapDark = isMapDark,
            viewModel = viewModel,
            activeController = activeController,
            mapLibreRef = mapLibreRef,
            onConfirmed = {
                personForLocationPicker = null
                showPeopleSearchMenu = false
            },
            onDismiss = { personForLocationPicker = null }
        )
    }
}
