package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.StrikerStatus
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.ui.viewmodel.RecordStatusFilter
import com.example.ui.viewmodel.SortOrder
import com.example.util.HapticHelper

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
    val isFr = currentLang == "fr"

    val palette = rememberRecordsDirectoryPalette(isDarkTheme)
    var isGridView by rememberSaveable { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scaffoldPadding = LocalScaffoldContentPadding.current

    val sortLabel = remember(sortOrder, isAr, isFr) {
        when (sortOrder) {
            SortOrder.NAME_ASC -> if (isAr) "أ-ي" else "A-Z"
            SortOrder.SCORE_DESC -> if (isAr) "النقاط" else "Score"
            SortOrder.STRIKES_DESC -> if (isAr) "الضربات" else "Strikes"
            SortOrder.BOOST_DESC -> if (isAr) "التعزيز" else "Boost"
            SortOrder.SIZE_DESC -> if (isAr) "الحجم" else "Size"
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 8.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Minimalist Directory Header Bar ([+] / Back  |  Records  |  Dashboard Avatar)
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Start Action: Back button (when opened from Home) + Clean Square "+" Quick-Add
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (onNavigateBack != null) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.cardBackground)
                                        .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                            onNavigateBack()
                                        }
                                        .padding(horizontal = 10.dp)
                                        .testTag("records_back_to_home_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = if (isAr) "العودة إلى Home" else "Back to Home",
                                            tint = palette.inkPrimary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = "Home",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = PlusJakartaSans,
                                            color = palette.inkPrimary
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                            viewModel.openDataEntryForNew()
                                        }
                                        .testTag("records_header_add_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.cardBackground)
                                            .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = stringResource(R.string.nav_entry),
                                            tint = palette.cobaltAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.nav_dashboard),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Trailing Circular Dashboard / Overview Avatar Trigger
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                    onOpenDashboard()
                                }
                                .testTag("records_dashboard_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isDashboardOpen) palette.cobaltTint else palette.cardBackground
                                    )
                                    .border(
                                        1.2.dp,
                                        if (isDashboardOpen) palette.cobaltAccent else palette.cardBorder,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Dashboard,
                                    contentDescription = stringResource(R.string.records_dashboard_window_title),
                                    tint = if (isDashboardOpen) palette.cobaltAccent else palette.inkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // 2. Clean Search Field (keeps testTag("search_input") cleanly below TopBar)
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input"),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_hint),
                                color = palette.inkMuted,
                                fontSize = 13.sp,
                                fontFamily = PlusJakartaSans
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = palette.cobaltAccent,
                                modifier = Modifier.size(19.dp)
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
                                        tint = palette.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.inkPrimary,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedContainerColor = palette.cardBackground,
                            unfocusedContainerColor = palette.cardBackground,
                            focusedTextColor = palette.inkPrimary,
                            unfocusedTextColor = palette.inkPrimary,
                            cursorColor = palette.inkPrimary
                        )
                    )

                    // 3. Signature Reference Toolbar: [ Sort | A-Z v ]  ....  [ List | Grid ]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left: Segmented "Sort | Value v" Dropdown Trigger
                        Box {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(palette.cardBackground)
                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(11.dp))
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                        sortMenuExpanded = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("records_sort_pill"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isAr) "ترتيب" else if (isFr) "Trier" else "Sort",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkMuted
                                )
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(16.dp)
                                        .background(palette.cardBorder)
                                )
                                Text(
                                    text = sortLabel,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkPrimary
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = palette.inkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                val options = listOf(
                                    SortOrder.NAME_ASC to (if (isAr) "الاسم (أ-ي)" else "Name (A–Z)"),
                                    SortOrder.SCORE_DESC to (if (isAr) "أعلى نقاط" else "Highest Score"),
                                    SortOrder.STRIKES_DESC to (if (isAr) "الأكثر ضربات" else "Most Strikes"),
                                    SortOrder.BOOST_DESC to (if (isAr) "أعلى تعزيز" else "Highest Boost"),
                                    SortOrder.SIZE_DESC to (if (isAr) "أكبر حجم" else "Largest Size")
                                )
                                options.forEach { (order, title) ->
                                    DropdownMenuItem(
                                        modifier = Modifier.testTag("sort_option_${order.name}"),
                                        text = {
                                            Text(
                                                text = title,
                                                fontWeight = if (sortOrder == order) FontWeight.Bold else FontWeight.Normal,
                                                color = if (sortOrder == order) palette.cobaltAccent else palette.inkPrimary
                                            )
                                        },
                                        onClick = {
                                            viewModel.setSortOrder(order)
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Right: Segmented List | Grid Layout Switcher
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(palette.cardBackground)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(50)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .background(if (!isGridView) palette.cobaltTint else Color.Transparent)
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                        isGridView = false
                                    }
                                    .testTag("records_view_list_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                    contentDescription = if (isAr) "عرض القائمة" else "List view",
                                    tint = if (!isGridView) palette.inkPrimary else palette.inkMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(palette.cardBorder)
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .background(if (isGridView) palette.cobaltTint else Color.Transparent)
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                        isGridView = true
                                    }
                                    .testTag("records_view_grid_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GridView,
                                    contentDescription = if (isAr) "عرض الشبكة" else "Grid view",
                                    tint = if (isGridView) palette.inkPrimary else palette.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Clean Minimalist Type & Status Filter Chips
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val filterOptions = listOf(
                            "ALL" to allList.size,
                            "M" to allList.count { it.type == "M" },
                            "G" to allList.count { it.type == "G" },
                            "TS" to allList.count { it.type == "TS" },
                            "FG" to allList.count { it.type == "FG" }
                        )

                        items(filterOptions) { (opt, count) ->
                            val isSelected = filterType == opt
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (isSelected) palette.cobaltAccent else palette.cardBackground
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) palette.cobaltAccent else palette.cardBorder,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        viewModel.setFilterType(
                                            if (isSelected && opt != "ALL") "ALL" else opt
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                                    .testTag("filter_chip_$opt"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (opt == "ALL") stringResource(R.string.filter_all) else opt,
                                        color = if (isSelected) palette.cobaltContent else palette.inkPrimary,
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.5.sp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) palette.cobaltContent.copy(alpha = 0.16f) else palette.pillBackground
                                            )
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "$count",
                                            fontSize = 10.sp,
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) palette.cobaltContent else palette.pillText
                                        )
                                    }
                                }
                            }
                        }
                    }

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
                        Triple(RecordStatusFilter.ALL, if (isAr) "الكل (${allList.size})" else "All (${allList.size})", palette.emeraldAccent),
                        Triple(RecordStatusFilter.ACTIVE, if (isAr) "نشط ($activeCount)" else "Active ($activeCount)", palette.emeraldAccent),
                        Triple(RecordStatusFilter.DORMANT, if (isAr) "خامل ($dormantCount)" else "Dormant ($dormantCount)", Color(0xFFD97706)),
                        Triple(RecordStatusFilter.UNPINNED, if (isAr) "بدون موقع ($unpinnedCount)" else "No Map ($unpinnedCount)", Color(0xFFDC2626))
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(statusOptions) { (opt, label, dotColor) ->
                            val isSelected = statusFilter == opt
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (isSelected) palette.cobaltTint else palette.cardBackground
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) palette.pillText.copy(alpha = 0.45f) else palette.cardBorder,
                                        RoundedCornerShape(50)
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.5.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = label,
                                        color = if (isSelected) palette.inkPrimary else palette.inkSecondary,
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Empty State (matches left mockup phone: "No contacts found?" + Royal Cobalt illustration)
            if (allList.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                            .shadow(
                                elevation = 4.dp,
                                shape = RoundedCornerShape(20.dp),
                                ambientColor = Color(0x0D000000),
                                spotColor = Color(0x14000000)
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.cardBackground)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(20.dp))
                            .padding(horizontal = 24.dp, vertical = 28.dp)
                            .testTag("empty_records_card"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EditorialEmptyDirectoryArtwork(
                            cobaltColor = palette.sageCircle,
                            cardColor = palette.cardBackground,
                            borderColor = palette.cardBorder
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.empty_records_title),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.empty_records_desc),
                            fontSize = 12.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            } else if (individuals.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(palette.cardBackground)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(24.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = palette.pillText,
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
                                .background(palette.cobaltAccent)
                                .clickable { viewModel.resetFilters() }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                                .testTag("reset_search_mismatch_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isAr) "إعادة ضبط التصفية والبحث" else "Reset Filters & Search",
                                color = palette.cobaltContent,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else if (isGridView) {
                val rows = individuals.chunked(2)
                items(rows, key = { chunk -> "grid_${chunk.joinToString("_") { it.id.toString() }}" }) { pair ->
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
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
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
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(74.dp))
            }
        }

        FloatingActionButton(
            onClick = { viewModel.openDataEntryForNew() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    start = 20.dp,
                    top = 20.dp,
                    end = 20.dp,
                    bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
                )
                .testTag("add_record_fab"),
            containerColor = palette.cobaltAccent,
            contentColor = palette.cobaltContent,
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.nav_entry),
                modifier = Modifier.size(26.dp)
            )
        }
    }

    if (!hostDataEntryExternally && isDataEntryOpen) {
        com.example.ui.components.DataEntryDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.closeDataEntry() },
            isDarkTheme = isDarkTheme
        )
    }
}
