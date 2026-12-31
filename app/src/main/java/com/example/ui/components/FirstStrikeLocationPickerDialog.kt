package com.example.ui.components

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.map.GeocodePlace
import com.example.data.map.NominatimGeocoder
import com.example.ui.map.MapStyleHelper
import com.example.ui.map.MapVisualTheme
import com.example.ui.map.MappedStrikePoint
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.rememberEditorialProfilePalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import java.util.Locale

@Composable
fun FirstStrikeLocationPickerDialog(
    initialLat: Double?,
    initialLng: Double?,
    initialPlaceName: String,
    currentLang: String,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    titleOverride: String? = null,
    confirmLabelOverride: String? = null,
    allowCategorySelection: Boolean = false,
    initialIsFirstStrike: Boolean = true,
    personName: String? = null,
    existingPersonLocations: List<MappedStrikePoint> = emptyList(),
    onConfirmWithCategory: ((lat: Double, lng: Double, placeName: String, isFirstStrike: Boolean) -> Unit)? = null,
    onConfirm: (lat: Double, lng: Double, placeName: String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val firstSavedFallback = remember(existingPersonLocations) { existingPersonLocations.firstOrNull() }
    val hasExplicitInitialLocation = initialLat != null && initialLng != null && initialLat.isFinite() && initialLng.isFinite()
    val defaultLat = initialLat?.takeIf { it.isFinite() } ?: firstSavedFallback?.lat ?: 36.7538
    val defaultLng = initialLng?.takeIf { it.isFinite() } ?: firstSavedFallback?.lng ?: 3.0588
    var isFirstStrikeSelected by remember(initialIsFirstStrike) { mutableStateOf(initialIsFirstStrike) }

    var selectedLat by remember(initialLat, initialLng) { mutableDoubleStateOf(defaultLat) }
    var selectedLng by remember(initialLat, initialLng) { mutableDoubleStateOf(defaultLng) }
    val latestPersonLocations by rememberUpdatedState(existingPersonLocations)
    var selectedPlaceName by remember(initialLat, initialLng, initialPlaceName) {
        mutableStateOf(
            NominatimGeocoder.stripTifinagh(initialPlaceName)
                .ifBlank { String.format(Locale.US, "%.4f, %.4f", defaultLat, defaultLng) }
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<GeocodePlace>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var isReverseGeocoding by remember { mutableStateOf(false) }
    var isCameraDragging by remember { mutableStateOf(false) }
    var hasUserMovedCamera by remember(initialLat, initialLng) { mutableStateOf(false) }
    var hasAutoFittedBounds by remember(initialLat, initialLng) { mutableStateOf(hasExplicitInitialLocation) }
    var cameraProjectionTick by remember { mutableIntStateOf(0) }
    var mapFrameSizePx by remember { mutableStateOf(IntSize.Zero) }
    var mapLibreRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var reverseJob by remember { mutableStateOf<Job?>(null) }

    val pinTranslationY by animateDpAsState(
        targetValue = if (isCameraDragging) (-18).dp else 0.dp,
        animationSpec = if (isCameraDragging) {
            tween(durationMillis = 120)
        } else {
            spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
        },
        label = "picker_pin_lift"
    )
    val pinScale by animateFloatAsState(
        targetValue = if (isCameraDragging) 1.1f else 1.0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "picker_pin_scale"
    )
    val shadowAlpha by animateFloatAsState(
        targetValue = if (isCameraDragging) 0.55f else 0.25f,
        animationSpec = tween(durationMillis = 150),
        label = "picker_shadow_alpha"
    )

    val mapTheme = if (isDarkTheme) MapVisualTheme.OBSIDIAN_DARK else MapVisualTheme.CLASSIC_LIGHT

    fun triggerReverseGeocode(lat: Double, lng: Double) {
        reverseJob?.cancel()
        reverseJob = coroutineScope.launch {
            isReverseGeocoding = true
            val resolved = NominatimGeocoder.reverseGeocode(lat, lng, currentLang)
            if (resolved.isNotBlank()) {
                selectedPlaceName = NominatimGeocoder.stripTifinagh(resolved)
            }
            isReverseGeocoding = false
        }
    }

    fun fetchCurrentGps() {
        resolveBestLocation(context) { lat, lng ->
            selectedLat = lat
            selectedLng = lng
            mapLibreRef?.let { map ->
                MapStyleHelper.animateCameraTo(map, lat, lng, zoom = 15.2, durationMs = 800)
            }
            triggerReverseGeocode(lat, lng)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentGps()
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    LaunchedEffect(Unit) {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    BackHandler { onDismiss() }

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val bgColor = palette.cardBackground
    val panelBg = palette.softSurface
    val accentCyan = palette.inkPrimary
    val accentEmerald = palette.verifiedEmerald
    val routineMagenta = Color(0xFFD946EF)
    val activeAccent = if (allowCategorySelection && !isFirstStrikeSelected) routineMagenta else palette.inkPrimary
    val borderColor = palette.cardBorder
    val textPrimary = palette.inkPrimary
    val textSecondary = palette.inkSecondary

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isDarkTheme) 0.72f else 0.48f))
            .clipToBounds()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val compactMapHeight = when {
            imeVisible -> 135.dp
            allowCategorySelection -> (maxHeight * 0.30f).coerceIn(155.dp, 250.dp)
            existingPersonLocations.isNotEmpty() -> (maxHeight * 0.28f).coerceIn(145.dp, 225.dp)
            else -> (maxHeight * 0.31f).coerceIn(160.dp, 240.dp)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .heightIn(max = maxHeight)
                .pickerGlassOrStandardSurface(
                    accentColor = activeAccent,
                    isDarkTheme = isDarkTheme,
                    fallbackBg = bgColor,
                    fallbackBorder = borderColor,
                    fallbackCornerDp = 24.dp,
                    fallbackBorderWidth = 1.dp
                )
                .padding(14.dp)
                .testTag("first_strike_picker_dialog"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Top Search Bar & Action Row (strictly inside safe frame)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .pickerGlassOrStandardSurface(
                                shape = CircleShape,
                                accentColor = accentCyan,
                                isDarkTheme = isDarkTheme,
                                fallbackBg = panelBg,
                                fallbackBorder = borderColor,
                                isButton = true,
                                cornerRadiusOverrideDp = 24.dp
                            )
                            .testTag("picker_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isAr) "إغلاق" else "Close",
                            tint = accentCyan
                        )
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { q ->
                            searchQuery = q
                            searchJob?.cancel()
                            if (q.trim().length >= 2) {
                                searchJob = coroutineScope.launch {
                                    delay(350)
                                    isSearching = true
                                    searchResults = NominatimGeocoder.searchPlaces(q, currentLang)
                                    isSearching = false
                                }
                            } else {
                                searchResults = emptyList()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 0.dp)
                            .testTag("picker_search_input"),
                        placeholder = {
                            Text(
                                text = when {
                                    isAr -> "ابحث عن مدينة أو حي أو معلم..."
                                    isFr -> "Rechercher une ville ou un lieu..."
                                    else -> "Search city, district, or landmark..."
                                },
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            if (isSearching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = accentCyan
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = accentCyan
                                )
                            }
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        searchQuery = ""
                                        searchResults = emptyList()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear",
                                        tint = textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.inkPrimary,
                            unfocusedBorderColor = borderColor,
                            focusedContainerColor = panelBg,
                            unfocusedContainerColor = panelBg,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        )
                    )

                    IconButton(
                        onClick = {
                            if (hasLocationPermission(context)) {
                                fetchCurrentGps()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .pickerGlassOrStandardSurface(
                                shape = CircleShape,
                                accentColor = accentEmerald,
                                isDarkTheme = isDarkTheme,
                                fallbackBg = palette.sagePillBg,
                                fallbackBorder = accentEmerald.copy(alpha = 0.45f),
                                isButton = true,
                                cornerRadiusOverrideDp = 24.dp
                            )
                            .testTag("picker_gps_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = when {
                                isAr -> "موقعي الحالي"
                                isFr -> "Ma position"
                                else -> "My Location"
                            },
                            tint = accentEmerald
                        )
                    }
                }
            }

            // Sync existing person strike pins whenever data/theme changes on live MapLibre style
            LaunchedEffect(mapLibreRef, existingPersonLocations, mapTheme, initialLat, initialLng) {
                val map = mapLibreRef ?: return@LaunchedEffect
                map.getStyle { style ->
                    MapStyleHelper.applyPickerPersonLocations(style, mapTheme, existingPersonLocations)
                    cameraProjectionTick++
                }
                if (hasExplicitInitialLocation && !hasUserMovedCamera) {
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(defaultLat, defaultLng))
                        .zoom(15.0)
                        .build()
                } else if (!hasAutoFittedBounds && existingPersonLocations.isNotEmpty()) {
                    hasAutoFittedBounds = true
                    MapStyleHelper.fitCameraToPoints(
                        mapLibreMap = map,
                        points = existingPersonLocations,
                        paddingPx = 86,
                        singlePointZoom = 13.4,
                        durationMs = 420
                    )
                }
            }

            // 2. Framed Compact Map Viewport + Floating Search Dropdown Overlay
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(compactMapHeight)
                        .onSizeChanged { mapFrameSizePx = it }
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.1.dp, borderColor, RoundedCornerShape(20.dp))
                        .clipToBounds()
                        .testTag("picker_map_frame")
                ) {
                if (!isRobolectricRuntime()) {
                    PickerLiveMapViewport(
                        defaultLat = defaultLat,
                        defaultLng = defaultLng,
                        hasExplicitInitialLocation = hasExplicitInitialLocation,
                        hasFirstSavedFallback = firstSavedFallback != null,
                        latestPersonLocations = latestPersonLocations,
                        existingPersonLocations = existingPersonLocations,
                        mapTheme = mapTheme,
                        mapLibreRef = mapLibreRef,
                        cameraProjectionTick = cameraProjectionTick,
                        mapFrameSizePx = mapFrameSizePx,
                        getHasAutoFittedBounds = { hasAutoFittedBounds },
                        onAutoFittedBounds = { hasAutoFittedBounds = true },
                        getHasUserMovedCamera = { hasUserMovedCamera },
                        onMapReady = { mapLibreRef = it },
                        onMapDisposed = { mapLibreRef = null },
                        onCameraDraggingChanged = { isCameraDragging = it },
                        onUserMovedCamera = { hasUserMovedCamera = true },
                        onProjectionTick = { cameraProjectionTick++ },
                        onSelectCoordinates = { lat, lng, place ->
                            selectedLat = lat
                            selectedLng = lng
                            if (place != null) selectedPlaceName = place
                        },
                        onReverseGeocode = ::triggerReverseGeocode
                    )
                } else {
                    PickerRobolectricFallbackCanvas(
                        existingPersonLocations = existingPersonLocations,
                        isDarkTheme = isDarkTheme,
                        onPointClick = { pt, place ->
                            selectedLat = pt.lat
                            selectedLng = pt.lng
                            selectedPlaceName = place
                        }
                    )
                }

                if (existingPersonLocations.isNotEmpty()) {
                    PickerFitAllPinsButton(
                        count = existingPersonLocations.size,
                        panelBg = panelBg,
                        borderColor = borderColor,
                        textPrimary = textPrimary,
                        isAr = isAr,
                        isFr = isFr,
                        modifier = Modifier.align(Alignment.TopStart),
                        onClick = {
                            hasAutoFittedBounds = true
                            mapLibreRef?.let { map ->
                                MapStyleHelper.fitCameraToPoints(
                                    mapLibreMap = map,
                                    points = existingPersonLocations,
                                    paddingPx = 86,
                                    singlePointZoom = 13.4,
                                    durationMs = 500
                                )
                            }
                        }
                    )
                }

                PickerCenterPinOverlay(
                    allowCategorySelection = allowCategorySelection,
                    isFirstStrikeSelected = isFirstStrikeSelected,
                    isCameraDragging = isCameraDragging,
                    routineMagenta = routineMagenta,
                    shadowAlpha = shadowAlpha,
                    pinTranslationY = pinTranslationY,
                    pinScale = pinScale,
                    isAr = isAr,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

                PickerSearchResultsDropdown(
                    searchResults = searchResults,
                    compactMapHeight = compactMapHeight,
                    activeAccent = activeAccent,
                    accentCyan = accentCyan,
                    isDarkTheme = isDarkTheme,
                    panelBg = panelBg,
                    borderColor = borderColor,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(6.dp)
                        .zIndex(5f),
                    onSelectPlace = { place ->
                        selectedLat = place.lat
                        selectedLng = place.lng
                        selectedPlaceName = place.shortLabel.ifBlank { place.displayName }
                        searchResults = emptyList()
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        mapLibreRef?.let { map ->
                            MapStyleHelper.animateCameraTo(map, place.lat, place.lng, zoom = 14.5, durationMs = 800)
                        }
                    }
                )
            }

            // 2b + 3a. Scrollable Middle Section (Saved Strikes Strip + Category/Place Preview)
            if (!imeVisible) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (existingPersonLocations.isNotEmpty()) {
                        PickerPersonLocationsStrip(
                            existingPersonLocations = existingPersonLocations,
                            personName = personName,
                            palette = palette,
                            activeAccent = activeAccent,
                            accentCyan = accentCyan,
                            routineMagenta = routineMagenta,
                            panelBg = panelBg,
                            borderColor = borderColor,
                            textPrimary = textPrimary,
                            isDarkTheme = isDarkTheme,
                            isAr = isAr,
                            isFr = isFr,
                            onPointClick = { pt, placeText ->
                                hasUserMovedCamera = true
                                selectedLat = pt.lat
                                selectedLng = pt.lng
                                selectedPlaceName = placeText
                                mapLibreRef?.let { map ->
                                    MapStyleHelper.animateCameraTo(map, pt.lat, pt.lng, zoom = 15.0, durationMs = 550)
                                }
                            }
                        )
                    }

                    PickerCategoryAndPlaceCard(
                        allowCategorySelection = allowCategorySelection,
                        isFirstStrikeSelected = isFirstStrikeSelected,
                        titleOverride = titleOverride,
                        selectedLat = selectedLat,
                        selectedLng = selectedLng,
                        selectedPlaceName = selectedPlaceName,
                        isReverseGeocoding = isReverseGeocoding,
                        palette = palette,
                        activeAccent = activeAccent,
                        routineMagenta = routineMagenta,
                        panelBg = panelBg,
                        borderColor = borderColor,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        isDarkTheme = isDarkTheme,
                        isAr = isAr,
                        isFr = isFr,
                        onCategorySelected = { isFirstStrikeSelected = it }
                    )
                }
            }

            PickerBottomActionBar(
                showClearButton = initialLat != null && initialLng != null,
                allowCategorySelection = allowCategorySelection,
                isFirstStrikeSelected = isFirstStrikeSelected,
                confirmLabelOverride = confirmLabelOverride,
                palette = palette,
                activeAccent = activeAccent,
                panelBg = panelBg,
                borderColor = borderColor,
                isDarkTheme = isDarkTheme,
                isAr = isAr,
                isFr = isFr,
                onClear = onClear,
                onConfirm = {
                    val cleanPlace = NominatimGeocoder.stripTifinagh(selectedPlaceName)
                    if (onConfirmWithCategory != null) {
                        onConfirmWithCategory(selectedLat, selectedLng, cleanPlace, isFirstStrikeSelected)
                    } else {
                        onConfirm(selectedLat, selectedLng, cleanPlace)
                    }
                }
            )
        }
    }
}


