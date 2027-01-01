package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.ui.components.FirstStrikeLocationPickerDialog
import com.example.ui.map.FirstStrikeHotspot
import com.example.ui.map.MapStyleHelper
import com.example.ui.map.MappedStrikePoint
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.viewmodel.IndividualViewModel
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

@Composable
internal fun HeatmapPopupOverlay(
    selectedHotspot: FirstStrikeHotspot?,
    selectedStrikePoint: MappedStrikePoint?,
    selectedAnchorLatLng: Pair<Double, Double>?,
    selectedAnchorFallbackPx: Offset?,
    allIndividuals: List<Individual>,
    activeController: HeatmapMapController,
    mapLibreRef: MapLibreMap?,
    containerWidthPx: Float,
    containerHeightPx: Float,
    isMapDark: Boolean,
    accentCyan: Color,
    isAr: Boolean,
    isFr: Boolean,
    onClearSelection: () -> Unit,
    onNavigateToPersonProfile: (Long) -> Unit
) {
    val activeStrike = selectedStrikePoint ?: selectedHotspot?.points?.firstOrNull()
    val hasPopup = selectedHotspot != null || activeStrike != null
    LaunchedEffect(hasPopup) {
        activeController.isPopupSelectionOpen = hasPopup
    }
    if (!hasPopup) return

    val matchedPerson = activeStrike?.let { pt ->
        allIndividuals.firstOrNull { it.id == pt.individualId }
    }
    val peopleInHotspot = remember(selectedHotspot, matchedPerson, activeStrike) {
        val basePeople = selectedHotspot?.individuals.orEmpty()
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
    if (peopleInHotspot.isEmpty()) return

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
    val isFirstStrikeAccent = activeStrike?.isFirstStrike ?: (selectedHotspot?.hasFirstStrikes == true)

    val projectionEpoch = activeController.cameraProjectionEpoch
    val liveProjectedAnchor = remember(
        mapLibreRef,
        selectedAnchorLatLng,
        projectionEpoch,
        selectedAnchorFallbackPx
    ) {
        val latLng = selectedAnchorLatLng
        if (!isRobolectricRuntime() && mapLibreRef != null && latLng != null) {
            val pt = mapLibreRef.projection.toScreenLocation(LatLng(latLng.first, latLng.second))
            Offset(pt.x, pt.y)
        } else {
            selectedAnchorFallbackPx
        }
    } ?: Offset(containerWidthPx / 2f, containerHeightPx / 2f)

    HotspotCircularStrikerPopup(
        person = displayedPerson,
        anchorPx = liveProjectedAnchor,
        containerWidthPx = containerWidthPx,
        containerHeightPx = containerHeightPx,
        anchorKey = activeStrike?.key ?: selectedHotspot?.id ?: "${displayedPerson.id}",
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
            onClearSelection()
            onNavigateToPersonProfile(targetId)
        },
        onDismiss = onClearSelection
    )
}

@Composable
internal fun HeatmapLocationPickerHost(
    target: Individual,
    allStrikeEvents: List<StrikeEvent>,
    currentLang: String,
    isMapDark: Boolean,
    viewModel: IndividualViewModel,
    activeController: HeatmapMapController,
    mapLibreRef: MapLibreMap?,
    onConfirmed: () -> Unit,
    onDismiss: () -> Unit
) {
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
            onConfirmed()
        },
        onClear = {
            viewModel.updatePersonFirstStrikeLocation(target.id, null, null, "")
            onDismiss()
        },
        onDismiss = onDismiss
    )
}
