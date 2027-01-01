package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.ui.components.GlassTypeBadge
import com.example.ui.map.FirstStrikeHotspot
import com.example.ui.map.HeatmapDisplayMode
import com.example.ui.map.MapStyleHelper
import com.example.ui.map.MappedStrikePoint
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import java.util.Locale
import org.maplibre.android.maps.MapLibreMap

@Composable
internal fun HeatmapRobolectricPreview(
    isMapDark: Boolean,
    hotspots: List<FirstStrikeHotspot>,
    displayMode: HeatmapDisplayMode,
    rootLayoutCoords: LayoutCoordinates?,
    onHotspotSelected: (FirstStrikeHotspot, MappedStrikePoint?, Pair<Double, Double>, Offset?) -> Unit,
    modifier: Modifier = Modifier
) {
    // High-craft static dark/light tactical canvas preview for Robolectric JVM environment
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(if (isMapDark) Color(0xFF0F172A) else Color(0xFFF8F9FA))
            // Simulated water & grid contours
            drawRect(
                color = if (isMapDark) Color(0xFF0E1626) else Color(0xFFAADAFF),
                topLeft = Offset(0f, 0f),
                size = Size(size.width, size.height * 0.25f)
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
                        val anchorLatLng = (firstPt?.lat ?: hotspot.lat) to (firstPt?.lng ?: hotspot.lng)
                        val anchorFallbackPx = rootLayoutCoords?.let { root ->
                            markerCoords?.let { marker ->
                                root.localPositionOf(
                                    marker,
                                    Offset(marker.size.width / 2f, marker.size.height / 2f)
                                )
                            }
                        }
                        onHotspotSelected(hotspot, firstPt, anchorLatLng, anchorFallbackPx)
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

@Composable
internal fun HeatmapPeopleSearchPanel(
    visible: Boolean,
    allIndividuals: List<Individual>,
    filteredIndividuals: List<Individual>,
    mappedPointsByPersonId: Map<Long, List<MappedStrikePoint>>,
    personSearchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    focusedStrikePerson: Individual?,
    focusedStrikePoint: MappedStrikePoint?,
    activeController: HeatmapMapController,
    mapLibreRef: MapLibreMap?,
    screenMaxHeight: Dp,
    palette: EditorialProfilePalette,
    accentCyan: Color,
    mapAmber: Color,
    textPrimary: Color,
    textSecondary: Color,
    isMapDark: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    onDismiss: () -> Unit,
    onAssignLocation: (Individual) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Top) + scaleIn(initialScale = 0.94f),
        exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Top) + scaleOut(targetScale = 0.94f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 316.dp)
                .fillMaxWidth()
                .mapGlassOrStandardSurface(
                    accentColor = accentCyan,
                    isMapDark = isMapDark,
                    isButton = false,
                    fallbackCornerDp = 24.dp
                )
                .padding(14.dp)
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
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            isAr -> "البحث عن الأفراد (${allIndividuals.size})"
                            isFr -> "Rechercher individus (${allIndividuals.size})"
                            else -> "Search Individuals (${allIndividuals.size})"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.softSurface)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isAr) "إغلاق البحث" else "Close search",
                            tint = palette.inkPrimary,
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
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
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
                            onValueChange = onSearchQueryChange,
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
                            onClick = { onSearchQueryChange("") },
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
                        val rowAccent = if (hasPinnedLocation) mapAmber else palette.sagePillText
                        val placeLabel = when {
                            person.firstStrikePlaceName.isNotBlank() -> person.firstStrikePlaceName
                            primaryPt?.placeName?.isNotBlank() == true -> primaryPt.placeName
                            hasPinnedLocation -> String.format(Locale.US, "%.4f, %.4f", targetLat, targetLng)
                            isAr -> "بدون موقع — اضغط لتعيين الموقع"
                            isFr -> "Sans position — appuyez pour placer"
                            else -> "No location — tap to set pin"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.softSurface)
                                .border(
                                    width = if (isFocused) 1.5.dp else 1.dp,
                                    color = if (isFocused) palette.inkPrimary else palette.cardBorder,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    if (targetLat != null && targetLng != null) {
                                        activeController.hasAutoFramed = true
                                        activeController.focusedStrikePoint = primaryPt
                                        activeController.focusedStrikePerson = person
                                        onDismiss()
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
                                        onAssignLocation(person)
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
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(palette.sagePillBg)
                                        .border(1.dp, palette.cardBorder, CircleShape),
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
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = PlayfairDisplay,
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
                                        fontFamily = PlusJakartaSans,
                                        color = if (isFocused) palette.inkPrimary else textSecondary,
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
                                        tint = palette.inkPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onAssignLocation(person) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("heatmap_assign_location_btn_${person.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(palette.cardBackground)
                                            .border(1.dp, palette.cardBorder, CircleShape),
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
                                            modifier = Modifier.size(17.dp)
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
}
