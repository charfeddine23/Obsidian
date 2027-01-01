package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ElevatedSwipeUpBeaconPill
import com.example.ui.map.HeatmapDisplayMode
import com.example.ui.map.MapVisualTheme
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import kotlin.math.abs

@Composable
internal fun HeatmapLowerHudDock(
    isAr: Boolean,
    isFr: Boolean,
    isMapDark: Boolean,
    accentCyan: Color,
    textPrimary: Color,
    onCurtainDragDelta: ((Float) -> Unit)?,
    onCurtainDragEnd: ((Float) -> Unit)?,
    onEnterApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    var bottomDockCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestOnDragDelta by rememberUpdatedState(onCurtainDragDelta)
    val latestOnDragEnd by rememberUpdatedState(onCurtainDragEnd)
    val latestOnEnterApp by rememberUpdatedState(onEnterApp)

    Box(
        modifier = modifier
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
}

@Composable
internal fun HeatmapLayersPanel(
    visible: Boolean,
    screenMaxHeight: Dp,
    mapVisualTheme: MapVisualTheme,
    show3dBuildings: Boolean,
    displayMode: HeatmapDisplayMode,
    activeController: HeatmapMapController,
    palette: EditorialProfilePalette,
    accentCyan: Color,
    mapAmber: Color,
    mapEmerald: Color,
    textPrimary: Color,
    textSecondary: Color,
    isMapDark: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val layersPanelMaxHeight = (screenMaxHeight - 300.dp).coerceIn(180.dp, 420.dp)
    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 14.dp, end = 14.dp, bottom = 210.dp),
        contentAlignment = AbsoluteAlignment.BottomRight
    ) {
        AnimatedVisibility(
            visible = visible,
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
                        isMapDark = isMapDark,
                        isButton = false,
                        fallbackCornerDp = 24.dp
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
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = textPrimary
                    )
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
                                contentDescription = "Close layers",
                                tint = palette.inkPrimary,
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
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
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
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "مباني ثلاثية الأبعاد"
                                isFr -> "Bâtiments 3D"
                                else -> "3D Buildings"
                            },
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            color = textPrimary
                        )
                    }
                    Switch(
                        checked = show3dBuildings,
                        onCheckedChange = { activeController.show3dBuildings = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.ctaContent,
                            checkedTrackColor = palette.ctaBackground,
                            uncheckedThumbColor = palette.inkMuted,
                            uncheckedTrackColor = palette.cardBackground,
                            uncheckedBorderColor = palette.cardBorder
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
                        fontFamily = PlusJakartaSans,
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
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
}

@Composable
internal fun HeatmapTopBarAndFilters(
    showPeopleSearchMenu: Boolean,
    onToggleSearch: () -> Unit,
    selectedStrikeKindFilter: HeatmapStrikeKindFilter,
    selectedTypeFilter: String,
    availableTypeFilters: List<String>,
    onSelectAll: () -> Unit,
    onToggleFirstOnly: () -> Unit,
    onToggleRoutineOnly: () -> Unit,
    onToggleType: (String) -> Unit,
    palette: EditorialProfilePalette,
    accentCyan: Color,
    mapAmber: Color,
    mapEmerald: Color,
    textPrimary: Color,
    isMapDark: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 12.dp, start = 14.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(
            onClick = onToggleSearch,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .mapGlassOrStandardSurface(
                    shape = CircleShape,
                    accentColor = accentCyan,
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
                tint = if (showPeopleSearchMenu) palette.ctaContent else palette.inkPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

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
                    onClick = onSelectAll,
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
                    onClick = onToggleFirstOnly,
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
                    onClick = onToggleRoutineOnly,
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
                    onClick = { onToggleType(typeCode) },
                    testTag = "heatmap_filter_type_$typeCode"
                )
            }
        }
    }
}

@Composable
internal fun HeatmapBottomRightActions(
    showLayersMenu: Boolean,
    palette: EditorialProfilePalette,
    accentCyan: Color,
    isMapDark: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    onKnowMyLocation: () -> Unit,
    onToggleLayers: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(end = 14.dp, bottom = 92.dp),
        horizontalAlignment = AbsoluteAlignment.Right,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconButton(
            onClick = onKnowMyLocation,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .mapGlassOrStandardSurface(
                    shape = CircleShape,
                    accentColor = accentCyan,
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
                tint = palette.inkPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(
            onClick = onToggleLayers,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .mapGlassOrStandardSurface(
                    shape = CircleShape,
                    accentColor = accentCyan,
                    isMapDark = isMapDark,
                    isButton = true,
                    cornerRadiusOverrideDp = 24.dp,
                    selected = showLayersMenu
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
                tint = if (showLayersMenu) palette.ctaContent else palette.inkPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

