package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Individual
import com.example.ui.components.DynamicAnimatedProfileCard
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StrikerStatus
import com.example.ui.components.StrikerStatusBadge
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonSky
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.ui.viewmodel.RecordStatusFilter
import com.example.ui.viewmodel.SortOrder
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    viewModel: IndividualViewModel,
    onNavigateToStrike: (Long) -> Unit,
    onNavigateToCompare: (Long) -> Unit,
    onOpenStrikerDetail: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
    hostDataEntryExternally: Boolean = false,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    isDashboardOpen: Boolean = false,
    onOpenDashboard: () -> Unit = {},
    onNavigateBack: (() -> Unit)? = null
) {
    val individuals by viewModel.filteredIndividuals.collectAsStateWithLifecycle()
    val allList by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filterType by viewModel.filterType.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val lastStrikeMap by viewModel.individualLastStrikeMap.collectAsStateWithLifecycle()
    val allStrikeEvents by viewModel.allStrikeEvents.collectAsStateWithLifecycle()
    val eventsByIndividual = remember(allStrikeEvents) { allStrikeEvents.groupBy { it.individualId } }
    val isDataEntryOpen by viewModel.isDataEntryOpen.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isHapticFeedbackEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentAmber = if (isDarkTheme) NeonAmber else DayOrange

    var showSortMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val scaffoldPadding = LocalScaffoldContentPadding.current

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 10.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Search Bar & Sort Button (+ Back to Home strip when launched from Home)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onNavigateBack != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (useCustomGlass) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = accentCyan,
                                                isDarkTheme = isDarkTheme,
                                                isButton = true,
                                                cornerRadiusOverrideDp = 14.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (isDarkTheme) Color(0x281E293B) else Color(0xE8FFFFFF))
                                                .border(1.dp, accentCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                        }
                                    )
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                        onNavigateBack()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("records_back_to_home_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = if (isAr) "العودة إلى Home" else "Back to Home",
                                    tint = accentCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isAr) "Home" else "Home",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentCyan
                                )
                            }
                            Text(
                                text = stringResource(R.string.nav_dashboard),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("search_input"),
                        placeholder = {
                            Text(
                                stringResource(R.string.search_hint),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = accentCyan
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { viewModel.clearSearch() },
                                    modifier = Modifier.testTag("clear_search_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accentCyan,
                            unfocusedBorderColor = if (isDarkTheme) Color(0x3338BDF8) else Color(0x660284C7),
                            focusedContainerColor = if (isDarkTheme) Color(0x1A1E293B) else Color(0xF5FFFFFF),
                            unfocusedContainerColor = if (isDarkTheme) Color(0x101E293B) else Color(0xCCFFFFFF),
                            cursorColor = accentCyan
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(contentAlignment = Alignment.TopEnd) {
                        val sortAccent = if (isDarkTheme) NeonCyan else DayCyan
                        val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .then(
                                    if (useCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = sortAccent,
                                            isDarkTheme = isDarkTheme,
                                            isButton = true,
                                            cornerRadiusOverrideDp = 16.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        sortAccent.copy(alpha = if (isDarkTheme) 0.18f else 0.14f),
                                                        NeonViolet.copy(alpha = if (isDarkTheme) 0.12f else 0.08f)
                                                    )
                                                )
                                            )
                                            .border(
                                                1.2.dp,
                                                sortAccent.copy(alpha = if (showSortMenu) 0.9f else 0.45f),
                                                RoundedCornerShape(16.dp)
                                            )
                                    }
                                )
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                    showSortMenu = !showSortMenu
                                }
                                .testTag("sort_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = "Sort",
                                tint = sortAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp, end = 6.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isDarkTheme) NeonAmber else DayOrange)
                        )

                        // Luxury Sort Selector anchored directly to & emerging from the Sort button
                        LuxurySortButtonPopup(
                            visible = showSortMenu,
                            currentSortOrder = sortOrder,
                            currentLang = currentLang,
                            onSelectSortOrder = { selected ->
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                viewModel.setSortOrder(selected)
                                showSortMenu = false
                            },
                            onDismiss = { showSortMenu = false },
                            darkTheme = isDarkTheme
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val dashAccent = if (isDarkTheme) NeonViolet else DayPurple
                    val useCustomGlassDash = LocalLiquidGlassConfig.current.customGlassEnabled
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .minimumInteractiveComponentSize()
                            .then(
                                if (useCustomGlassDash) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = if (isDashboardOpen) accentCyan else dashAccent,
                                        isDarkTheme = isDarkTheme,
                                        isButton = true,
                                        cornerRadiusOverrideDp = 16.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    accentCyan.copy(alpha = if (isDashboardOpen) 0.28f else if (isDarkTheme) 0.18f else 0.14f),
                                                    dashAccent.copy(alpha = if (isDashboardOpen) 0.26f else if (isDarkTheme) 0.14f else 0.10f)
                                                )
                                            )
                                        )
                                        .border(
                                            1.2.dp,
                                            (if (isDashboardOpen) accentCyan else dashAccent).copy(alpha = if (isDashboardOpen) 0.95f else 0.50f),
                                            RoundedCornerShape(16.dp)
                                        )
                                }
                            )
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                showSortMenu = false
                                onOpenDashboard()
                            }
                            .testTag("records_dashboard_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Dashboard,
                            contentDescription = stringResource(R.string.records_dashboard_window_title),
                            tint = if (isDashboardOpen) accentCyan else dashAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    }
                }
            }

            // Type Filter Chips Bar (ALL, M, G, TS, FG) with live count badges
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterAlt,
                            contentDescription = null,
                            tint = accentCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isAr) "تصفية حسب النوع" else "FILTER BY TYPE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val filterOptions = listOf(
                            Triple("ALL", allList.size, if (isDarkTheme) NeonCyan else DayCyan),
                            Triple("M", allList.count { it.type == "M" }, if (isDarkTheme) NeonCyan else DayCyan),
                            Triple("G", allList.count { it.type == "G" }, if (isDarkTheme) NeonViolet else DayPurple),
                            Triple("TS", allList.count { it.type == "TS" }, if (isDarkTheme) NeonEmerald else DayEmerald),
                            Triple("FG", allList.count { it.type == "FG" }, if (isDarkTheme) NeonAmber else DayOrange)
                        )

                        items(filterOptions) { (opt, count, accentColor) ->
                            val isSelected = filterType == opt
                            val chipBg = if (isSelected) {
                                accentColor.copy(alpha = if (isDarkTheme) 0.25f else 0.16f)
                            } else {
                                if (isDarkTheme) Color(0x14FFFFFF) else Color(0xB3FFFFFF)
                            }
                            val chipBorder = if (isSelected) {
                                accentColor
                            } else {
                                if (isDarkTheme) Color(0x2538BDF8) else Color(0x45CBD5E1)
                            }
                            val textColor = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface

                            val useCustomGlassChip = LocalLiquidGlassConfig.current.customGlassEnabled
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (useCustomGlassChip) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = accentColor,
                                                isDarkTheme = isDarkTheme,
                                                selected = isSelected,
                                                isButton = true,
                                                isInnerPanel = true,
                                                cornerRadiusOverrideDp = 12.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(chipBg)
                                                .border(1.5.dp, chipBorder, RoundedCornerShape(12.dp))
                                        }
                                    )
                                    .clickable {
                                        if (isSelected && opt != "ALL") {
                                            viewModel.setFilterType("ALL")
                                        } else {
                                            viewModel.setFilterType(opt)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("filter_chip_$opt"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (opt == "ALL") stringResource(R.string.filter_all) else opt,
                                        color = textColor,
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected && isDarkTheme -> accentColor.copy(alpha = 0.35f)
                                                    isSelected -> accentColor
                                                    isDarkTheme -> Color(0x181E293B)
                                                    else -> Color(0x33CBD5E1)
                                                }
                                            )
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "$count",
                                            fontSize = 10.sp,
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Status Filter Chips (ALL, ACTIVE, DORMANT, UNPINNED)
                    val activeCount = remember(allList, lastStrikeMap) {
                        allList.count { viewModel.getStatusForIndividual(it, lastStrikeMap) == StrikerStatus.ACTIVE }
                    }
                    val dormantCount = remember(allList, lastStrikeMap) {
                        allList.count { viewModel.getStatusForIndividual(it, lastStrikeMap) != StrikerStatus.ACTIVE }
                    }
                    val unpinnedCount = remember(allList) {
                        allList.count { !it.hasFirstStrikeLocation }
                    }
                    val statusOptions = listOf(
                        Triple(RecordStatusFilter.ALL, if (isAr) "الكل (${allList.size})" else "All (${allList.size})", accentCyan),
                        Triple(RecordStatusFilter.ACTIVE, if (isAr) "نشط ($activeCount)" else "Active ($activeCount)", if (isDarkTheme) NeonEmerald else DayEmerald),
                        Triple(RecordStatusFilter.DORMANT, if (isAr) "خامل ($dormantCount)" else "Dormant ($dormantCount)", accentAmber),
                        Triple(RecordStatusFilter.UNPINNED, if (isAr) "بدون موقع ($unpinnedCount)" else "No Map ($unpinnedCount)", if (isDarkTheme) NeonRose else DayRose)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(statusOptions) { (opt, label, color) ->
                            val isSelected = statusFilter == opt
                            val useCustomGlassChip = LocalLiquidGlassConfig.current.customGlassEnabled
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (useCustomGlassChip) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = color,
                                                isDarkTheme = isDarkTheme,
                                                selected = isSelected,
                                                isButton = true,
                                                isInnerPanel = true,
                                                cornerRadiusOverrideDp = 10.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isSelected) color.copy(alpha = if (isDarkTheme) 0.22f else 0.15f)
                                                    else if (isDarkTheme) Color(0x10FFFFFF) else Color(0x99FFFFFF)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isSelected) color else if (isDarkTheme) Color(0x20FFFFFF) else Color(0x45CBD5E1),
                                                    RoundedCornerShape(10.dp)
                                                )
                                        }
                                    )
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                        viewModel.setStatusFilter(
                                            if (isSelected && opt != RecordStatusFilter.ALL) RecordStatusFilter.ALL else opt
                                        )
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("status_filter_${opt.name}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) color else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }
            }

            // List of Records or Empty State
            if (allList.isEmpty()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp)
                            .testTag("empty_records_card"),
                        shape = RoundedCornerShape(20.dp),
                        darkTheme = isDarkTheme
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.People,
                                contentDescription = null,
                                tint = accentCyan,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.empty_records_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.empty_records_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            } else if (individuals.isEmpty()) {
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        shape = RoundedCornerShape(20.dp),
                        darkTheme = isDarkTheme
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = accentAmber,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (isAr) "لم يتم العثور على نتائج" else "No Individuals Found",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isAr) {
                                    "لا توجد سجلات تطابق بحثك \"$searchQuery\" أو التصفية ($filterType)."
                                } else {
                                    "No records matched your search \"$searchQuery\" or selected filter ($filterType)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            val useCustomGlassReset = LocalLiquidGlassConfig.current.customGlassEnabled
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (useCustomGlassReset) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = accentCyan,
                                                isDarkTheme = isDarkTheme,
                                                isButton = true,
                                                isInnerPanel = true,
                                                cornerRadiusOverrideDp = 12.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(accentCyan.copy(alpha = if (isDarkTheme) 0.2f else 0.14f))
                                                .border(1.dp, accentCyan, RoundedCornerShape(12.dp))
                                        }
                                    )
                                    .clickable { viewModel.resetFilters() }
                                    .padding(horizontal = 18.dp, vertical = 10.dp)
                                    .testTag("reset_search_mismatch_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isAr) "إعادة ضبط التصفية والبحث" else "Reset Filters & Search",
                                    color = accentCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            } else {
                items(individuals, key = { it.id }) { item ->
                    val status = viewModel.getStatusForIndividual(item, lastStrikeMap)
                    val mappedCount = remember(item, eventsByIndividual) {
                        com.example.ui.map.MapStyleHelper.collectAllMappedPoints(
                            listOf(item),
                            eventsByIndividual[item.id].orEmpty()
                        ).size
                    }
                    IndividualRecordCard(
                        individual = item,
                        status = status,
                        mappedLocationCount = mappedCount,
                        onOpenProfile = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onOpenStrikerDetail(item.id)
                        },
                        onEdit = {
                            viewModel.openDataEntryForEdit(item)
                        },
                        onQuickStrike = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onNavigateToStrike(item.id)
                        },
                        onQuickCompare = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onNavigateToCompare(item.id)
                        },
                        darkTheme = isDarkTheme,
                        isHapticFeedbackEnabled = isHapticFeedbackEnabled,
                        isAr = isAr
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }

        // Floating Action Button to Add New
        FloatingActionButton(
            onClick = {
                viewModel.openDataEntryForNew()
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    start = 20.dp,
                    top = 20.dp,
                    end = 20.dp,
                    bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
                )
                .testTag("add_record_fab"),
            containerColor = accentCyan,
            contentColor = if (isDarkTheme) Color(0xFF03141F) else Color.White,
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.nav_entry),
                modifier = Modifier.size(28.dp)
            )
        }
    }

    // Integrated Data Entry Modal Overlay (+ button & Edit action) when hosted standalone
    if (!hostDataEntryExternally && isDataEntryOpen) {
        com.example.ui.components.DataEntryDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.closeDataEntry() },
            isDarkTheme = isDarkTheme
        )
    }
}

@Composable
fun IndividualRecordCard(
    individual: Individual,
    status: StrikerStatus,
    mappedLocationCount: Int = if (individual.hasFirstStrikeLocation) 1 else 0,
    onOpenProfile: () -> Unit,
    onEdit: () -> Unit,
    onQuickStrike: () -> Unit = {},
    onQuickCompare: () -> Unit = {},
    modifier: Modifier = Modifier,
    darkTheme: Boolean = LocalAppDarkTheme.current,
    isHapticFeedbackEnabled: Boolean = true,
    isAr: Boolean = true
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currentOnEdit by rememberUpdatedState(onEdit)

    val accentCyan = if (darkTheme) NeonCyan else DayCyan
    val accentAmber = if (darkTheme) NeonAmber else DayOrange
    val boostBg = if (darkTheme) {
        Brush.linearGradient(listOf(NeonEmerald.copy(alpha = 0.25f), NeonCyan.copy(alpha = 0.2f)))
    } else {
        Brush.linearGradient(listOf(DayEmerald.copy(alpha = 0.18f), DayCyan.copy(alpha = 0.14f)))
    }
    val boostColor = if (darkTheme) NeonEmerald else DayEmerald

    DynamicAnimatedProfileCard(
        status = status,
        modifier = modifier
            .fillMaxWidth()
            .testTag("record_card_${individual.id}"),
        shape = RoundedCornerShape(18.dp),
        darkTheme = darkTheme
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(individual.id) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        val downPos = down.position
                        var triggered = false
                        val holdJob = coroutineScope.launch {
                            delay(500L)
                            triggered = true
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            currentOnEdit()
                        }
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (triggered) {
                                    event.changes.forEach { it.consume() }
                                    if (event.changes.none { it.pressed }) {
                                        break
                                    }
                                } else {
                                    val movedTooFar = event.changes.any { change ->
                                        (change.position - downPos).getDistance() > touchSlop
                                    }
                                    if (movedTooFar || event.changes.none { it.pressed }) {
                                        holdJob.cancel()
                                        break
                                    }
                                }
                            }
                        } finally {
                            holdJob.cancel()
                        }
                    }
                }
                .clickable(onClick = onOpenProfile),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Name + Status + Type Badge + Open Detail Page Arrow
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
                    Text(
                        text = individual.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StrikerStatusBadge(status = status, darkTheme = darkTheme)
                    GlassTypeBadge(type = individual.type, darkTheme = darkTheme)
                }

                Spacer(modifier = Modifier.width(4.dp))

                val useCustomGlassCard = LocalLiquidGlassConfig.current.customGlassEnabled
                val skyAccent = if (darkTheme) NeonSky else DayCyan

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onOpenProfile)
                        .testTag("record_expand_btn_${individual.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .then(
                                if (useCustomGlassCard) {
                                    Modifier.liquidGlassSurface(
                                        shape = CircleShape,
                                        accentColor = accentCyan,
                                        isDarkTheme = darkTheme,
                                        isButton = true,
                                        isInnerPanel = true
                                    )
                                } else {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(if (darkTheme) Color(0x2238BDF8) else Color(0x140284C7))
                                        .border(
                                            1.dp,
                                            if (darkTheme) Color(0x4538BDF8) else Color(0x450284C7),
                                            CircleShape
                                        )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.open_profile),
                            tint = accentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Compact Telemetry Summary Chips (Strikes, Score, Locations)
            val useCustomGlassCard = LocalLiquidGlassConfig.current.customGlassEnabled
            val skyAccent = if (darkTheme) NeonSky else DayCyan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .then(
                            if (useCustomGlassCard) {
                                Modifier.liquidGlassSurface(
                                    accentColor = accentAmber,
                                    isDarkTheme = darkTheme,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 9.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(accentAmber.copy(alpha = if (darkTheme) 0.14f else 0.12f))
                                    .border(0.8.dp, accentAmber.copy(alpha = 0.4f), RoundedCornerShape(9.dp))
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("record_strike_count_${individual.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = accentAmber,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${individual.strikeCount}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSans,
                        color = accentAmber
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .then(
                            if (useCustomGlassCard) {
                                Modifier.liquidGlassSurface(
                                    accentColor = skyAccent,
                                    isDarkTheme = darkTheme,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 9.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(skyAccent.copy(alpha = if (darkTheme) 0.12f else 0.10f))
                                    .border(0.8.dp, skyAccent.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = skyAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${individual.totalScore}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = skyAccent
                    )
                }

                if (mappedLocationCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .then(
                                if (useCustomGlassCard) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = accentCyan,
                                        isDarkTheme = darkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 9.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(accentCyan.copy(alpha = if (darkTheme) 0.12f else 0.10f))
                                        .border(0.8.dp, accentCyan.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                                }
                            )
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = accentCyan,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "$mappedLocationCount",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentCyan
                        )
                    }
                }
            }

            // Bottom Metadata + Quick Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (individual.phoneNumber.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = accentCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = individual.phoneNumber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "—",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .then(
                            if (useCustomGlassCard) {
                                Modifier.liquidGlassSurface(
                                    accentColor = boostColor,
                                    secondaryColor = accentCyan,
                                    isDarkTheme = darkTheme,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 10.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(boostBg)
                                    .border(1.dp, boostColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            }
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isAr) "التعزيز: " else "BOOST: ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = PlusJakartaSans,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${individual.boost}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            color = boostColor
                        )
                    }
                }
            }

            // Inline 3-Action Quick Bar (+1 Strike / Compare / Edit)
            val compareColor = if (darkTheme) NeonViolet else DayPurple
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .then(
                            if (useCustomGlassCard) {
                                Modifier.liquidGlassSurface(
                                    accentColor = accentAmber,
                                    isDarkTheme = darkTheme,
                                    isButton = true,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 12.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accentAmber.copy(alpha = if (darkTheme) 0.14f else 0.11f))
                                    .border(0.9.dp, accentAmber.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            }
                        )
                        .clickable(onClick = onQuickStrike)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("card_quick_strike_btn_${individual.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = accentAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isAr) "ضربة" else "Strike",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentAmber,
                            maxLines = 1
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .then(
                            if (useCustomGlassCard) {
                                Modifier.liquidGlassSurface(
                                    accentColor = compareColor,
                                    isDarkTheme = darkTheme,
                                    isButton = true,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 12.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(compareColor.copy(alpha = if (darkTheme) 0.14f else 0.11f))
                                    .border(0.9.dp, compareColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            }
                        )
                        .clickable(onClick = onQuickCompare)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("card_quick_compare_btn_${individual.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = null,
                            tint = compareColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isAr) "مقارنة" else "Compare",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = compareColor,
                            maxLines = 1
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .minimumInteractiveComponentSize()
                        .then(
                            if (useCustomGlassCard) {
                                Modifier.liquidGlassSurface(
                                    accentColor = accentCyan,
                                    isDarkTheme = darkTheme,
                                    isButton = true,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 12.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accentCyan.copy(alpha = if (darkTheme) 0.14f else 0.10f))
                                    .border(0.9.dp, accentCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            }
                        )
                        .clickable {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onEdit()
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("card_quick_edit_btn_${individual.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.update_record),
                            tint = accentCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isAr) "تعديل" else "Edit",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentCyan,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScorePill(
    label: String,
    value: Double,
    color: Color,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = LocalAppDarkTheme.current
) {
    val effectiveColor = if (darkTheme) color else when (color) {
        NeonSky, NeonCyan -> DayCyan
        NeonViolet -> DayPurple
        NeonAmber -> DayOrange
        NeonEmerald -> DayEmerald
        else -> color
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(effectiveColor.copy(alpha = if (darkTheme) 0.12f else 0.16f))
            .border(1.dp, effectiveColor.copy(alpha = if (darkTheme) 0.35f else 0.45f), RoundedCornerShape(8.dp))
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$label: ",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = PlusJakartaSans,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "$value",
                color = effectiveColor,
                fontFamily = PlusJakartaSans,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private data class LuxurySortOptionSpec(
    val order: SortOrder,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun LuxurySortButtonPopup(
    visible: Boolean,
    currentSortOrder: SortOrder,
    currentLang: String,
    onSelectSortOrder: (SortOrder) -> Unit,
    onDismiss: () -> Unit,
    darkTheme: Boolean = LocalAppDarkTheme.current
) {
    val transitionState = remember { MutableTransitionState(false) }
    LaunchedEffect(visible) {
        transitionState.targetState = visible
    }

    if (!visible && !transitionState.currentState && !transitionState.targetState) {
        return
    }

    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val headerTitle = when {
        isAr -> "ترتيب السجلات حسب"
        isFr -> "Trier les fiches par"
        else -> "Sort Records By"
    }
    val headerSubtitle = when {
        isAr -> "اختر معيار الترتيب المفضل لقائمة الأسماء"
        isFr -> "Choisissez le critère d'affichage"
        else -> "Select your preferred ranking criterion"
    }

    val options = listOf(
        LuxurySortOptionSpec(
            order = SortOrder.SCORE_DESC,
            title = stringResource(R.string.sort_score),
            subtitle = when {
                isAr -> "أعلى نتيجة إجمالية أولاً (التنازلي)"
                isFr -> "Score total le plus élevé en premier"
                else -> "Highest combined score first"
            },
            icon = Icons.Default.EmojiEvents,
            accent = if (darkTheme) NeonAmber else DayOrange
        ),
        LuxurySortOptionSpec(
            order = SortOrder.BOOST_DESC,
            title = stringResource(R.string.sort_boost),
            subtitle = when {
                isAr -> "الأقوى في قيمة التعزيز BOOST"
                isFr -> "Valeur BOOST maximale en premier"
                else -> "Strongest BOOST multiplier first"
            },
            icon = Icons.Default.Speed,
            accent = if (darkTheme) NeonEmerald else DayEmerald
        ),
        LuxurySortOptionSpec(
            order = SortOrder.STRIKES_DESC,
            title = stringResource(R.string.sort_strikes),
            subtitle = when {
                isAr -> "الأكثر عدداً في الضربات المسجلة"
                isFr -> "Nombre de strikes le plus élevé"
                else -> "Most recorded strikes first"
            },
            icon = Icons.Default.Bolt,
            accent = if (darkTheme) NeonRose else DayRose
        ),
        LuxurySortOptionSpec(
            order = SortOrder.SIZE_DESC,
            title = stringResource(R.string.sort_size),
            subtitle = when {
                isAr -> "الأكبر مساحةً (الطول × العرض)"
                isFr -> "Plus grande taille calculée en premier"
                else -> "Largest calculated dimensions first"
            },
            icon = Icons.Default.FitnessCenter,
            accent = if (darkTheme) NeonViolet else DayPurple
        ),
        LuxurySortOptionSpec(
            order = SortOrder.NAME_ASC,
            title = stringResource(R.string.sort_name),
            subtitle = when {
                isAr -> "ترتيب أبجدي تصاعدي للأسماء"
                isFr -> "Ordre alphabétique croissant"
                else -> "Alphabetical A to Z ordering"
            },
            icon = Icons.Default.SortByAlpha,
            accent = if (darkTheme) NeonCyan else DayCyan
        )
    )

    val containerBg = if (darkTheme) Color(0xF50B1324) else Color(0xFFF8FAFC)
    val accentCyan = if (darkTheme) NeonCyan else DayCyan
    val accentViolet = if (darkTheme) NeonViolet else DayPurple
    val borderBrush = Brush.linearGradient(
        listOf(
            accentCyan.copy(alpha = 0.8f),
            accentViolet.copy(alpha = 0.6f),
            if (darkTheme) NeonEmerald.copy(alpha = 0.7f) else DayEmerald.copy(alpha = 0.65f)
        )
    )

    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val yOffsetPx = remember(density) { with(density) { 54.dp.roundToPx() } }
    val scaleOrigin = TransformOrigin(
        pivotFractionX = if (isRtl) 0.08f else 0.92f,
        pivotFractionY = 0.0f
    )
    val popoverShape = RoundedCornerShape(
        topStart = if (isRtl) 6.dp else 22.dp,
        topEnd = if (isRtl) 22.dp else 6.dp,
        bottomStart = 22.dp,
        bottomEnd = 22.dp
    )

    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, yOffsetPx),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visibleState = transitionState,
            enter = fadeIn(animationSpec = tween(durationMillis = 150)) + scaleIn(
                initialScale = 0.16f,
                transformOrigin = scaleOrigin,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(animationSpec = tween(durationMillis = 130)) + scaleOut(
                targetScale = 0.16f,
                transformOrigin = scaleOrigin,
                animationSpec = tween(durationMillis = 140)
            ),
            label = "luxury_sort_button_emerge"
        ) {
            val useCustomGlassSort = LocalLiquidGlassConfig.current.customGlassEnabled
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .widthIn(min = 270.dp, max = 340.dp)
                    .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 12.dp)
                    .then(
                        if (useCustomGlassSort) {
                            Modifier.liquidGlassSurface(
                                shape = popoverShape,
                                accentColor = accentCyan,
                                secondaryColor = accentViolet,
                                isDarkTheme = darkTheme
                            )
                        } else {
                            Modifier
                                .shadow(
                                    elevation = if (darkTheme) 18.dp else 12.dp,
                                    shape = popoverShape,
                                    ambientColor = accentCyan.copy(alpha = 0.28f),
                                    spotColor = accentViolet.copy(alpha = 0.26f)
                                )
                                .clip(popoverShape)
                                .background(containerBg)
                                .drawBehind {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                accentCyan.copy(alpha = if (darkTheme) 0.18f else 0.11f),
                                                accentViolet.copy(alpha = if (darkTheme) 0.09f else 0.05f),
                                                Color.Transparent
                                            ),
                                            center = Offset(
                                                x = if (isRtl) size.width * 0.12f else size.width * 0.88f,
                                                y = size.height * 0.08f
                                            ),
                                            radius = size.width * 0.85f
                                        )
                                    )
                                    drawLine(
                                        color = if (darkTheme) Color(0x40FFFFFF) else Color(0xAAFFFFFF),
                                        start = Offset(20.dp.toPx(), 1.dp.toPx()),
                                        end = Offset(size.width - 20.dp.toPx(), 1.dp.toPx()),
                                        strokeWidth = 1.4.dp.toPx()
                                    )
                                }
                                .border(1.4.dp, borderBrush, popoverShape)
                        }
                    )
                    .padding(16.dp)
                    .testTag("luxury_sort_dialog")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .then(
                                    if (useCustomGlassSort) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = accentCyan,
                                            secondaryColor = accentViolet,
                                            isDarkTheme = darkTheme,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 12.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        accentCyan.copy(alpha = 0.24f),
                                                        accentViolet.copy(alpha = 0.20f)
                                                    )
                                                )
                                            )
                                            .border(1.dp, accentCyan.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = null,
                                tint = accentCyan,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = headerSubtitle,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_sort_dialog_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .then(
                                    if (useCustomGlassSort) {
                                        Modifier.liquidGlassSurface(
                                            shape = CircleShape,
                                            accentColor = accentCyan,
                                            isDarkTheme = darkTheme,
                                            isButton = true,
                                            isInnerPanel = true
                                        )
                                    } else {
                                        Modifier
                                            .clip(CircleShape)
                                            .background(if (darkTheme) Color(0x1E38BDF8) else Color(0x140284C7))
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Luxury Option Cards
                options.forEach { option ->
                    val isSelected = currentSortOrder == option.order
                    val itemBg = if (isSelected) {
                        Brush.horizontalGradient(
                            listOf(
                                option.accent.copy(alpha = if (darkTheme) 0.24f else 0.16f),
                                option.accent.copy(alpha = if (darkTheme) 0.08f else 0.05f)
                            )
                        )
                    } else {
                        Brush.horizontalGradient(
                            listOf(
                                if (darkTheme) Color(0x14FFFFFF) else Color(0xFFFFFFFF),
                                if (darkTheme) Color(0x0AFFFFFF) else Color(0xFFF1F5F9)
                            )
                        )
                    }
                    val itemBorderColor = if (isSelected) {
                        option.accent.copy(alpha = 0.85f)
                    } else {
                        if (darkTheme) Color(0x2438BDF8) else Color(0xFFCBD5E1)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .then(
                                if (useCustomGlassSort) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = option.accent,
                                        isDarkTheme = darkTheme,
                                        selected = isSelected,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 16.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(itemBg)
                                        .border(if (isSelected) 1.5.dp else 1.dp, itemBorderColor, RoundedCornerShape(16.dp))
                                }
                            )
                            .clickable { onSelectSortOrder(option.order) }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .testTag("sort_option_${option.order.name}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        option.accent.copy(
                                            alpha = if (isSelected) 0.24f else if (darkTheme) 0.13f else 0.12f
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        option.accent.copy(alpha = if (isSelected) 0.8f else 0.35f),
                                        RoundedCornerShape(11.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = null,
                                    tint = option.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    fontFamily = PlusJakartaSans,
                                    color = if (isSelected) option.accent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = option.subtitle,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = option.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .border(
                                        1.5.dp,
                                        if (darkTheme) Color(0x4094A3B8) else Color(0xFF94A3B8),
                                        CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
