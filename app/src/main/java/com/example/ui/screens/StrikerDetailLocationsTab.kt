package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.ui.map.MapStyleHelper
import com.example.ui.map.MappedStrikePoint
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.PlusJakartaSans
import com.example.util.HapticHelper
import org.maplibre.android.maps.MapLibreMap
import java.util.Locale

@Composable
internal fun StrikerDetailLocationsTab(
    individual: Individual,
    personStrikeEvents: List<StrikeEvent>,
    pinnedLocationEvents: List<StrikeEvent>,
    availableViewportHeight: Dp,
    palette: EditorialProfilePalette,
    editorialAccent: Color,
    accentAmber: Color,
    accentViolet: Color,
    routineMagenta: Color,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    context: Context,
    isHapticFeedbackEnabled: Boolean,
    onNavigateToEditLocations: (Long) -> Unit
) {
    val firstEventFallback = remember(pinnedLocationEvents) {
        pinnedLocationEvents.firstOrNull { it.isFirstStrike }
    }
    val hasFirstLoc = individual.hasFirstStrikeLocation || firstEventFallback != null
    val allMappedPoints = remember(individual, personStrikeEvents) {
        MapStyleHelper.collectAllMappedPoints(listOf(individual), personStrikeEvents)
    }
    var focusedLocationKey by remember(individual.id, allMappedPoints) {
        mutableStateOf(allMappedPoints.firstOrNull()?.key)
    }
    var focusFlashNonce by remember(individual.id) { mutableIntStateOf(0) }
    var mapZoomLevel by remember(individual.id) { mutableDoubleStateOf(14.8) }
    var readonlyMapRef by remember { mutableStateOf<MapLibreMap?>(null) }

    val focusedIdx = remember(allMappedPoints, focusedLocationKey) {
        val idx = allMappedPoints.indexOfFirst { it.key == focusedLocationKey }
        if (idx >= 0) idx else 0
    }
    val focusedPoint = allMappedPoints.getOrNull(focusedIdx)
    val focusPointAction: (MappedStrikePoint) -> Unit = { pt ->
        focusedLocationKey = pt.key
        focusFlashNonce++
        val targetZoom = mapZoomLevel.coerceIn(3.5, 19.0)
        readonlyMapRef?.let { map ->
            MapStyleHelper.animateCameraTo(
                map,
                pt.lat,
                pt.lng,
                zoom = targetZoom,
                durationMs = 520
            )
        }
    }

    // Balanced fixed map height with quick-step switcher bar anchored directly beneath
    val mapPreviewHeight = (availableViewportHeight * 0.44f).coerceIn(240.dp, 360.dp)

    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("person_first_strike_location_panel_${individual.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Read-Only Header (Pinned)
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = if (hasFirstLoc) accentAmber else editorialAccent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = when {
                            isAr -> "مواقع الشخص والخريطة"
                            isFr -> "Localisations sur la carte"
                            else -> "Geospatial Locations"
                        },
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.sagePillBg)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("badge_geospatial_view_only_${individual.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = palette.sagePillText,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = when {
                            isAr -> "للعرض فقط"
                            isFr -> "Lecture seule"
                            else -> "View Only"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.sagePillText
                    )
                }
            }

            // Pinned Touch-Locked Read-Only Live Map Preview + Right/Left Switcher Controls ONLY
            if (allMappedPoints.isNotEmpty()) {
                ReadOnlyPersonLocationsMap(
                    individualId = individual.id,
                    points = allMappedPoints,
                    focusedPointKey = focusedLocationKey,
                    focusFlashNonce = focusFlashNonce,
                    zoomLevel = mapZoomLevel,
                    onZoomLevelChange = { mapZoomLevel = it },
                    mapHeight = mapPreviewHeight,
                    isDarkTheme = isDarkTheme,
                    isAr = isAr,
                    isFr = isFr,
                    accentCyan = editorialAccent,
                    accentViolet = accentViolet,
                    routineMagenta = routineMagenta,
                    onMapReady = { map -> readonlyMapRef = map }
                )

                // Active Point Quick-Step Bar (ONLY Prev / Next buttons below map switch locations)
                if (focusedPoint != null) {
                    val activeColor = if (focusedPoint.isFirstStrike) accentAmber else editorialAccent
                    val coordsText = String.format(Locale.US, "%.4f, %.4f", focusedPoint.lat, focusedPoint.lng)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.softSurface)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(activeColor)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = focusedPoint.placeName.ifBlank { coordsText },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitleParts = buildList {
                                    add("${focusedIdx + 1}/${allMappedPoints.size}")
                                    add(if (focusedPoint.isFirstStrike) "First Strike" else if (isAr) "روتيني" else "Routine")
                                    if (focusedPoint.regionName.isNotBlank()) add(focusedPoint.regionName)
                                    if (focusedPoint.placeName.isNotBlank()) add(coordsText)
                                }
                                Text(
                                    text = subtitleParts.joinToString(" • "),
                                    fontSize = 10.sp,
                                    color = palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (allMappedPoints.size > 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(palette.cardBackground)
                                        .border(1.dp, palette.cardBorder, CircleShape)
                                        .clickable {
                                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                            val prevIdx = (focusedIdx - 1 + allMappedPoints.size) % allMappedPoints.size
                                            focusPointAction(allMappedPoints[prevIdx])
                                        }
                                        .testTag("geospatial_prev_point_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = if (isAr) "السابق" else "Previous",
                                        tint = palette.inkPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(palette.ctaBackground)
                                        .clickable {
                                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                            val nextIdx = (focusedIdx + 1) % allMappedPoints.size
                                            focusPointAction(allMappedPoints[nextIdx])
                                        }
                                        .testTag("geospatial_next_point_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = if (isAr) "التالي" else "Next",
                                        tint = palette.ctaContent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Empty State when no locations are pinned yet
                EditorialInnerPanel(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.sagePillBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                tint = editorialAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = when {
                                isAr -> "لا توجد مواقع مسجلة — يمكن إضافة المواقع من تعديل المواقع"
                                isFr -> "Aucun lieu enregistré — ajoutez-en via Edit locations"
                                else -> "No locations pinned yet — tap Edit locations below"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkPrimary
                        )
                    }
                }
            }

            // Dedicated "Edit locations" Button directly below the map
            Button(
                onClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                    onNavigateToEditLocations(individual.id)
                },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ctaBackground,
                    contentColor = palette.ctaContent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("btn_edit_locations_page_${individual.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.EditLocationAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Edit locations",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    maxLines = 1
                )
            }
        }
    }
}
