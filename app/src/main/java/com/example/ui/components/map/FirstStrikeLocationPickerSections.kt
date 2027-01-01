package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.map.GeocodePlace
import com.example.ui.map.MappedStrikePoint
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import java.util.Locale

@Composable
internal fun PickerRobolectricFallbackCanvas(
    existingPersonLocations: List<MappedStrikePoint>,
    isDarkTheme: Boolean,
    onPointClick: (MappedStrikePoint, String) -> Unit
) {
    // Lightweight tactical grid canvas for Robolectric JVM environment
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8F9FA))
            val step = 44.dp.toPx()
            val gridColor = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }

        // Preview all registered strikes for this person on the picker map strictly as plain red dots
        val pureRedDot = Color(0xFFEF4444)
        existingPersonLocations.forEachIndexed { idx, pt ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(
                        start = (14 + ((idx * 58) % 210)).dp,
                        top = (36 + ((idx * 34) % 105)).dp
                    )
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        val place = pt.placeName.ifBlank {
                            String.format(Locale.US, "%.4f, %.4f", pt.lat, pt.lng)
                        }
                        onPointClick(pt, place)
                    }
                    .testTag("picker_existing_pin_${pt.key}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(pureRedDot)
                        .testTag("picker_live_dot_${pt.key}")
                )
            }
        }
    }
}

@Composable
internal fun PickerFitAllPinsButton(
    count: Int,
    panelBg: Color,
    borderColor: Color,
    textPrimary: Color,
    isAr: Boolean,
    isFr: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .padding(4.dp)
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick)
            .testTag("picker_fit_all_pins_btn"),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(panelBg)
                .border(1.dp, borderColor, RoundedCornerShape(50))
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEF4444))
            )
            Text(
                text = when {
                    isAr -> "$count نقاط • عرض الكل"
                    isFr -> "$count pts • Voir tout"
                    else -> "$count Dots • Fit All"
                },
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun PickerCenterPinOverlay(
    allowCategorySelection: Boolean,
    isFirstStrikeSelected: Boolean,
    isCameraDragging: Boolean,
    routineMagenta: Color,
    shadowAlpha: Float,
    pinTranslationY: Dp,
    pinScale: Float,
    isAr: Boolean,
    modifier: Modifier = Modifier
) {
    // Center Pinpoint Overlay (mathematically centered in visible map frame)
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (allowCategorySelection && !isFirstStrikeSelected) {
            // Subtle magenta/violet aura ring around center pin when Routine Strike is selected
            Box(
                modifier = Modifier
                    .offset(y = 10.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(routineMagenta.copy(alpha = 0.22f))
                    .border(1.3.dp, routineMagenta.copy(alpha = 0.72f), CircleShape)
            )
        }
        Box(
            modifier = Modifier
                .offset(y = 14.dp)
                .size(if (isCameraDragging) 12.dp else 8.dp)
                .alpha(shadowAlpha)
                .clip(CircleShape)
                .background(Color.Black)
                .testTag("location_picker_pin_shadow")
        )
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = if (isAr) "موقع الضربة" else "Strike Pin",
            tint = if (allowCategorySelection && !isFirstStrikeSelected) routineMagenta else NeonAmber,
            modifier = Modifier
                .offset(y = (-12).dp + pinTranslationY)
                .scale(pinScale)
                .size(44.dp)
                .testTag("location_picker_pin")
        )
    }
}

@Composable
internal fun PickerSearchResultsDropdown(
    searchResults: List<GeocodePlace>,
    compactMapHeight: Dp,
    activeAccent: Color,
    accentCyan: Color,
    isDarkTheme: Boolean,
    panelBg: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    modifier: Modifier = Modifier,
    onSelectPlace: (GeocodePlace) -> Unit
) {
    AnimatedVisibility(
        visible = searchResults.isNotEmpty(),
        modifier = modifier
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = (compactMapHeight - 12.dp).coerceAtLeast(110.dp))
                .pickerGlassOrStandardSurface(
                    accentColor = activeAccent,
                    isDarkTheme = isDarkTheme,
                    fallbackBg = panelBg,
                    fallbackBorder = borderColor,
                    fallbackCornerDp = 16.dp
                )
                .testTag("picker_search_results"),
            contentPadding = PaddingValues(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(searchResults) { place ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectPlace(place) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = accentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = place.shortLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = place.displayName,
                            fontSize = 11.sp,
                            color = textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PickerPersonLocationsStrip(
    existingPersonLocations: List<MappedStrikePoint>,
    personName: String?,
    palette: EditorialProfilePalette,
    activeAccent: Color,
    accentCyan: Color,
    routineMagenta: Color,
    panelBg: Color,
    borderColor: Color,
    textPrimary: Color,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    onPointClick: (MappedStrikePoint, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pickerGlassOrStandardSurface(
                accentColor = activeAccent,
                isDarkTheme = isDarkTheme,
                fallbackBg = panelBg,
                fallbackBorder = borderColor.copy(alpha = 0.65f),
                fallbackCornerDp = 14.dp,
                fallbackBorderWidth = 0.9.dp
            )
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag("picker_person_locations_strip"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        val ownerLabel = personName?.takeIf { it.isNotBlank() }
        Text(
            text = when {
                isAr && ownerLabel != null -> "سترايكات $ownerLabel المسجلة على الخريطة (${existingPersonLocations.size})"
                isAr -> "السترايكات المسجلة على الخريطة (${existingPersonLocations.size})"
                isFr && ownerLabel != null -> "Strikes enregistrés de $ownerLabel (${existingPersonLocations.size})"
                ownerLabel != null -> "$ownerLabel's Map Strikes (${existingPersonLocations.size})"
                else -> "Registered Map Strikes (${existingPersonLocations.size})"
            },
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = accentCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(existingPersonLocations, key = { it.key }) { pt ->
                val chipColor = if (pt.isFirstStrike) NeonAmber else routineMagenta
                val placeText = pt.placeName.ifBlank {
                    String.format(Locale.US, "%.3f, %.3f", pt.lat, pt.lng)
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { onPointClick(pt, placeText) }
                        .testTag("picker_saved_loc_chip_${pt.key}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.cardBackground)
                            .border(1.dp, chipColor.copy(alpha = 0.55f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(chipColor)
                        )
                        Text(
                            text = if (pt.date.isNotBlank()) "$placeText • ${pt.date}" else placeText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PlusJakartaSans,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PickerCategoryAndPlaceCard(
    allowCategorySelection: Boolean,
    isFirstStrikeSelected: Boolean,
    titleOverride: String?,
    selectedLat: Double,
    selectedLng: Double,
    selectedPlaceName: String,
    isReverseGeocoding: Boolean,
    palette: EditorialProfilePalette,
    activeAccent: Color,
    routineMagenta: Color,
    panelBg: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    onCategorySelected: (Boolean) -> Unit
) {
    // 3a. Category & Resolved Place Preview Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pickerGlassOrStandardSurface(
                accentColor = activeAccent,
                isDarkTheme = isDarkTheme,
                fallbackBg = panelBg,
                fallbackBorder = borderColor,
                fallbackCornerDp = 18.dp,
                fallbackBorderWidth = 1.dp
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (allowCategorySelection) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val firstSelected = isFirstStrikeSelected
                val firstBg = if (firstSelected) palette.amberAccent.copy(alpha = 0.16f) else palette.cardBackground
                val firstBorder = if (firstSelected) palette.amberAccent else borderColor
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(firstBg)
                        .border(if (firstSelected) 1.3.dp else 1.dp, firstBorder, RoundedCornerShape(50))
                        .clickable { onCategorySelected(true) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("picker_category_first_strike"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            isAr -> "ضربة أولى (First)"
                            isFr -> "Premier Strike"
                            else -> "First Strike"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = if (firstSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = if (firstSelected) palette.amberAccent else textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val routineSelected = !isFirstStrikeSelected
                val routineBg = if (routineSelected) routineMagenta.copy(alpha = 0.16f) else palette.cardBackground
                val routineBorder = if (routineSelected) routineMagenta else borderColor
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(routineBg)
                        .border(if (routineSelected) 1.3.dp else 1.dp, routineBorder, RoundedCornerShape(50))
                        .clickable { onCategorySelected(false) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("picker_category_routine_strike"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            isAr -> "سترايك روتيني"
                            isFr -> "Strike routinier"
                            else -> "Routine Strike"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = if (routineSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = if (routineSelected) routineMagenta else textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = titleOverride ?: when {
                        allowCategorySelection && !isFirstStrikeSelected -> when {
                            isAr -> "موقع السترايك الروتيني المحدد"
                            isFr -> "Lieu du strike routinier"
                            else -> "Selected Routine Strike Location"
                        }
                        isAr -> "موقع الضربة الأولى المحدد"
                        isFr -> "Lieu du premier strike sélectionné"
                        else -> "Selected First-Strike Location"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = activeAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = String.format(Locale.US, "%.4f, %.4f", selectedLat, selectedLng),
                    fontSize = 10.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = textSecondary,
                    maxLines = 1
                )
            }
            Text(
                text = if (isReverseGeocoding) {
                    when {
                        isAr -> "جاري تحديد اسم الموقع..."
                        isFr -> "Résolution de l'adresse..."
                        else -> "Resolving address..."
                    }
                } else {
                    selectedPlaceName
                },
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                color = textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("picker_resolved_place_name")
            )
        }
    }
}

@Composable
internal fun PickerBottomActionBar(
    showClearButton: Boolean,
    allowCategorySelection: Boolean,
    isFirstStrikeSelected: Boolean,
    confirmLabelOverride: String?,
    palette: EditorialProfilePalette,
    activeAccent: Color,
    panelBg: Color,
    borderColor: Color,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    onClear: () -> Unit,
    onConfirm: () -> Unit
) {
    // 3b. Pinned Bottom Action Bar (Clear & Confirm always reachable)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pickerGlassOrStandardSurface(
                accentColor = activeAccent,
                isDarkTheme = isDarkTheme,
                fallbackBg = panelBg,
                fallbackBorder = borderColor,
                fallbackCornerDp = 20.dp,
                fallbackBorderWidth = 1.dp
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showClearButton) {
                GlassOutlinedButton(
                    onClick = onClear,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("picker_clear_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = if (isAr) "مسح" else "Clear",
                        tint = palette.crimsonAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            GlassButton(
                onClick = onConfirm,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ctaBackground,
                    contentColor = palette.ctaContent
                ),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .testTag("picker_confirm_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = confirmLabelOverride ?: when {
                        allowCategorySelection && !isFirstStrikeSelected -> when {
                            isAr -> "تأكيد موقع السترايك"
                            isFr -> "Confirmer le lieu du strike"
                            else -> "Confirm Strike Location"
                        }
                        isAr -> "تأكيد موقع الضربة الأولى"
                        isFr -> "Confirmer le lieu"
                        else -> "Confirm First-Strike Location"
                    },
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun Modifier.pickerGlassOrStandardSurface(
    shape: Shape? = null,
    accentColor: Color,
    isDarkTheme: Boolean,
    fallbackBg: Color,
    fallbackBorder: Color,
    isButton: Boolean = false,
    cornerRadiusOverrideDp: Dp? = null,
    fallbackCornerDp: Dp = 18.dp,
    fallbackBorderWidth: Dp = 1.dp
): Modifier {
    val stdShape = shape ?: RoundedCornerShape(cornerRadiusOverrideDp ?: fallbackCornerDp)
    return this
        .clip(stdShape)
        .background(fallbackBg)
        .border(fallbackBorderWidth, fallbackBorder, stdShape)
}
