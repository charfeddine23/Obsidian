package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.profile.StrikerDossierBackgroundPrefs
import com.example.ui.components.DirectoryListShimmerSkeleton
import com.example.ui.components.StrikerStatus
import com.example.ui.components.TopFrostedLiquidGlassVeil
import com.example.ui.components.evaluateStrikerDossierBackgrounds
import com.example.ui.map.MapStyleHelper
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.ui.viewmodel.RecordStatusFilter
import com.example.ui.viewmodel.SortOrder
import com.example.util.HapticHelper
import com.example.ui.theme.DayGlassSurfaceElevated
import com.example.ui.theme.DayRose
import com.example.ui.theme.NeonCyan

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
    val context = LocalContext.current
    LaunchedEffect(context) {
        StrikerDossierBackgroundPrefs.ensureLoaded(context)
    }
    val savedBgSelections by StrikerDossierBackgroundPrefs.selections.collectAsStateWithLifecycle()
    val knowledgeGraphState by viewModel.knowledgeGraphState.collectAsStateWithLifecycle()
    val topBackgroundByIndividual = remember(
        allList,
        eventsByIndividual,
        knowledgeGraphState.doubleStrikes,
        knowledgeGraphState.swapStrikes,
        knowledgeGraphState.links,
        savedBgSelections
    ) {
        allList.associate { person ->
            val unlocked = evaluateStrikerDossierBackgrounds(
                individual = person,
                strikeEvents = eventsByIndividual[person.id].orEmpty(),
                doubleStrikes = knowledgeGraphState.doubleStrikes,
                swapStrikes = knowledgeGraphState.swapStrikes,
                graphLinks = knowledgeGraphState.links
            )
            person.id to StrikerDossierBackgroundPrefs.resolveActive(
                unlockedBackgrounds = unlocked,
                manualSelection = savedBgSelections[person.id]
            )
        }
    }
    val hasAnyLuxuryBg = remember(topBackgroundByIndividual) {
        topBackgroundByIndividual.values.any { it != null }
    }
    val luxuryPhaseState = if (hasAnyLuxuryBg) {
        val luxuryTransition = rememberInfiniteTransition(label = "records_luxury_cards")
        luxuryTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "records_luxury_phase"
        )
    } else {
        null
    }
    val isDataEntryOpen by viewModel.isDataEntryOpen.collectAsStateWithLifecycle()
    val isNetworkOnline by viewModel.isNetworkOnline.collectAsStateWithLifecycle()
    val isHapticFeedbackEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val palette = rememberRecordsDirectoryPalette(isDarkTheme)
    val dossierPalette = rememberEditorialProfilePalette(isDarkTheme)
    val glassSurfaceBrush = rememberObsidianGlassSurfaceBrush(isDarkTheme)
    val glassRimBrush = rememberObsidianGlassRimBrush(dossierPalette, isDarkTheme)
    val tealAccent = if (isDarkTheme) NeonCyan else palette.emeraldAccent

    val isGridView by viewModel.isRecordsGridView.collectAsStateWithLifecycle()
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showFiltersSheet by rememberSaveable { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scaffoldPadding = LocalScaffoldContentPadding.current

    val sortLabel = remember(sortOrder, isAr, isFr) {
        when (sortOrder) {
            SortOrder.NAME_ASC -> if (isAr) "أ-ي" else "A–Z"
            SortOrder.SCORE_DESC -> if (isAr) "النقاط" else "Score"
            SortOrder.STRIKES_DESC -> if (isAr) "الضربات" else "Strikes"
            SortOrder.BOOST_DESC -> if (isAr) "التعزيز" else "Boost"
            SortOrder.SIZE_DESC -> if (isAr) "الحجم" else "Size"
            SortOrder.STATUS_ASC -> when {
                isAr -> "الحالة"
                isFr -> "Statut"
                else -> "Status"
            }
        }
    }

    val activeFilterCount = (if (filterType != "ALL") 1 else 0) +
        (if (statusFilter != RecordStatusFilter.ALL) 1 else 0)

    val typeCounts = remember(allList) {
        listOf(
            "ALL" to allList.size,
            "M" to allList.count { it.type == "M" },
            "G" to allList.count { it.type == "G" },
            "TS" to allList.count { it.type == "TS" },
            "FG" to allList.count { it.type == "FG" }
        )
    }

    val statusCounts = remember(allList, lastStrikeMap, isAr, isFr, palette) {
        val activeCount = allList.count { viewModel.getStatusForIndividual(it, lastStrikeMap) == StrikerStatus.ACTIVE }
        val dormantCount = allList.count { viewModel.getStatusForIndividual(it, lastStrikeMap) != StrikerStatus.ACTIVE }
        val unpinnedCount = allList.count { !it.hasFirstStrikeLocation }
        listOf(
            Triple(
                RecordStatusFilter.ALL,
                when {
                    isAr -> "الكل (${allList.size})"
                    isFr -> "Tous (${allList.size})"
                    else -> "All (${allList.size})"
                },
                palette.emeraldAccent
            ),
            Triple(
                RecordStatusFilter.ACTIVE,
                when {
                    isAr -> "نشط ($activeCount)"
                    isFr -> "Actif ($activeCount)"
                    else -> "Active ($activeCount)"
                },
                palette.emeraldAccent
            ),
            Triple(
                RecordStatusFilter.DORMANT,
                when {
                    isAr -> "خامل ($dormantCount)"
                    isFr -> "Inactif ($dormantCount)"
                    else -> "Dormant ($dormantCount)"
                },
                Color(0xFFD97706)
            ),
            Triple(
                RecordStatusFilter.UNPINNED,
                when {
                    isAr -> "بدون موقع ($unpinnedCount)"
                    isFr -> "Sans carte ($unpinnedCount)"
                    else -> "No Map ($unpinnedCount)"
                },
                DayRose
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("records_lazy_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 8.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Subheader + Search + Consolidated Single Toolbar Row
            item(key = "records_header_and_controls") {
                DashboardHeaderAndControls(
                    searchQuery = searchQuery,
                    sortOrder = sortOrder,
                    sortLabel = sortLabel,
                    sortMenuExpanded = sortMenuExpanded,
                    activeFilterCount = activeFilterCount,
                    isGridView = isGridView,
                    isDashboardOpen = isDashboardOpen,
                    isDarkTheme = isDarkTheme,
                    isAr = isAr,
                    isFr = isFr,
                    isHapticFeedbackEnabled = isHapticFeedbackEnabled,
                    palette = palette,
                    glassSurfaceBrush = glassSurfaceBrush,
                    glassRimBrush = glassRimBrush,
                    tealAccent = tealAccent,
                    onNavigateBack = onNavigateBack,
                    onAddClick = { viewModel.openDataEntryForNew() },
                    onOpenDashboard = onOpenDashboard,
                    onSearchQueryChange = { viewModel.setSearchQuery(it) },
                    onClearSearch = { viewModel.clearSearch() },
                    onSortMenuExpandedChange = { sortMenuExpanded = it },
                    onSortOrderSelected = { viewModel.setSortOrder(it) },
                    onOpenFilters = { showFiltersSheet = true },
                    onSetGridView = { viewModel.setRecordsGridView(it) }
                )
            }

            // 4. Empty State / Filtered Mismatch / Records List & Grid
            if (allList.isEmpty()) {
                item(key = "empty_records_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp)
                            .shadow(
                                elevation = if (isDarkTheme) 6.dp else 4.dp,
                                shape = RoundedCornerShape(22.dp),
                                ambientColor = Color(0x18000000),
                                spotColor = Color(0x22000000)
                            )
                            .clip(RoundedCornerShape(22.dp))
                            .background(glassSurfaceBrush)
                            .border(1.dp, glassRimBrush, RoundedCornerShape(22.dp))
                            .padding(horizontal = 24.dp, vertical = 28.dp)
                            .testTag("empty_records_card"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!isNetworkOnline) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(palette.sageCircle)
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = stringResource(R.string.offline_cloud_mode_title),
                                    tint = palette.inkSecondary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        } else {
                            EditorialEmptyDirectoryArtwork(
                                cobaltColor = palette.sageCircle,
                                cardColor = palette.cardBackground,
                                borderColor = palette.cardBorder
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                if (!isNetworkOnline) R.string.offline_cloud_mode_title
                                else R.string.empty_records_title
                            ),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(
                                if (!isNetworkOnline) R.string.offline_cloud_mode_desc
                                else R.string.empty_records_desc
                            ),
                            fontSize = 12.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
                if (!isNetworkOnline) {
                    item(key = "offline_records_shimmer_list") {
                        DirectoryListShimmerSkeleton(
                            count = 5,
                            isDarkTheme = isDarkTheme
                        )
                    }
                }
            } else if (individuals.isEmpty()) {
                item(key = "filter_mismatch_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(glassSurfaceBrush)
                            .border(1.dp, glassRimBrush, RoundedCornerShape(24.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = tealAccent,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = if (isAr) "لم يتم العثور على نتائج" else "No Individuals Found",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = if (isAr) {
                                "لا توجد سجلات تطابق بحثك \"$searchQuery\" أو التصفية ($filterType)."
                            } else {
                                "No records matched your search \"$searchQuery\" or selected filter ($filterType)."
                            },
                            fontSize = 12.5.sp,
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(tealAccent)
                                .clickable {
                                    viewModel.clearSearch()
                                    viewModel.resetFilters()
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                                .testTag("reset_search_mismatch_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isAr) "إعادة ضبط التصفية والبحث" else "Reset Filters & Search",
                                color = if (isDarkTheme) Color(0xFF071315) else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else if (isGridView) {
                val rows = individuals.chunked(2)
                items(
                    items = rows,
                    key = { chunk -> "grid_${chunk.joinToString("_") { it.id.toString() }}" },
                    contentType = { "record_grid_row" }
                ) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { item ->
                            val status = viewModel.getStatusForIndividual(item, lastStrikeMap)
                            EditorialContactGridCard(
                                individual = item,
                                status = status,
                                palette = palette,
                                isDarkTheme = isDarkTheme,
                                isAr = isAr,
                                onOpenProfile = {
                                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                    onOpenStrikerDetail(item.id)
                                },
                                modifier = Modifier.weight(1f),
                                topDynamicBackground = topBackgroundByIndividual[item.id],
                                isFr = isFr,
                                luxuryPhaseState = luxuryPhaseState
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(
                    items = individuals,
                    key = { it.id },
                    contentType = { "record_list_card" }
                ) { item ->
                    val status = viewModel.getStatusForIndividual(item, lastStrikeMap)
                    val mappedCount = remember(item, eventsByIndividual) {
                        MapStyleHelper.collectAllMappedPoints(
                            listOf(item),
                            eventsByIndividual[item.id].orEmpty()
                        ).size
                    }
                    EditorialContactRowCard(
                        individual = item,
                        status = status,
                        mappedLocationCount = mappedCount,
                        palette = palette,
                        isDarkTheme = isDarkTheme,
                        isAr = isAr,
                        isHapticFeedbackEnabled = isHapticFeedbackEnabled,
                        onOpenProfile = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onOpenStrikerDetail(item.id)
                        },
                        onEdit = {
                            viewModel.openDataEntryForEdit(item)
                        },
                        topDynamicBackground = topBackgroundByIndividual[item.id],
                        isFr = isFr,
                        luxuryPhaseState = luxuryPhaseState
                    )
                }
            }

            // Extra clearance so scrolling to the end clears BOTH the floating FAB and BottomBar
            item(key = "records_fab_bottom_clearance") {
                Spacer(modifier = Modifier.height(78.dp))
            }
        }

        // Dark Obsidian Liquid Glass Floating Action Button (+)
        val fabGlow = if (isDarkTheme) NeonCyan else palette.emeraldAccent
        val fabSurface = remember(isDarkTheme) {
            if (isDarkTheme) {
                Brush.verticalGradient(listOf(Color(0xF2141B22), Color(0xEE0D1217)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFFFFFFFF), DayGlassSurfaceElevated))
            }
        }
        val fabRim = remember(isDarkTheme, fabGlow) {
            Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = if (isDarkTheme) 0.28f else 0.95f),
                0.5f to fabGlow.copy(alpha = 0.52f),
                1.0f to fabGlow.copy(alpha = 0.24f)
            )
        }

        // Top frosted fade-in liquid glass veil behind the floating top bar
        TopFrostedLiquidGlassVeil(
            height = scaffoldPadding.calculateTopPadding() + 30.dp,
            isDarkTheme = isDarkTheme,
            testTag = "records_top_frosted_veil"
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    start = 20.dp,
                    top = 20.dp,
                    end = 20.dp,
                    bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
                )
                .size(58.dp)
                .shadow(
                    elevation = if (isDarkTheme) 12.dp else 10.dp,
                    shape = CircleShape,
                    ambientColor = fabGlow.copy(alpha = 0.28f),
                    spotColor = Color.Black.copy(alpha = 0.45f)
                )
                .clip(CircleShape)
                .background(fabSurface)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                fabGlow.copy(alpha = if (isDarkTheme) 0.20f else 0.12f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.65f
                        ),
                        radius = size.minDimension * 0.65f,
                        center = center
                    )
                }
                .border(1.2.dp, fabRim, CircleShape)
                .clickable(role = Role.Button) {
                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                    viewModel.openDataEntryForNew()
                }
                .testTag("add_record_fab"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.nav_entry),
                tint = if (isDarkTheme) fabGlow else palette.inkPrimary,
                modifier = Modifier.size(26.dp)
            )
        }
    }

    if (showFiltersSheet) {
        RecordsFilterModalSheet(
            currentFilterType = filterType,
            currentStatusFilter = statusFilter,
            typeCounts = typeCounts,
            statusCounts = statusCounts,
            isDarkTheme = isDarkTheme,
            isAr = isAr,
            isFr = isFr,
            isHapticEnabled = isHapticFeedbackEnabled,
            palette = palette,
            onApply = { selectedType, selectedStatus ->
                viewModel.setFilterType(selectedType)
                viewModel.setStatusFilter(selectedStatus)
                showFiltersSheet = false
            },
            onReset = {
                viewModel.resetFilters()
            },
            onDismiss = { showFiltersSheet = false }
        )
    }

    if (!hostDataEntryExternally && isDataEntryOpen) {
        com.example.ui.components.DataEntryDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.closeDataEntry() },
            isDarkTheme = isDarkTheme
        )
    }
}
