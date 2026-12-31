package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.StrikeEvent
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper

private enum class EditLocationsFilter {
    ALL,
    PINNED,
    MISSING
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StrikerEditLocationsScreen(
    individualId: Long,
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    BackHandler {
        onNavigateBack()
    }

    val allList by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val allStrikeEvents by viewModel.allStrikeEvents.collectAsStateWithLifecycle()
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isHapticFeedbackEnabled by viewModel.isHapticFeedbackEnabled

    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val context = LocalContext.current
    val scaffoldPadding = LocalScaffoldContentPadding.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)

    val individual = remember(allList, individualId) {
        allList.firstOrNull { it.id == individualId }
    }
    val personStrikeEvents = remember(allStrikeEvents, individualId) {
        allStrikeEvents
            .filter { it.individualId == individualId }
            .sortedWith(
                compareByDescending<StrikeEvent> { it.timestamp }
                    .thenByDescending { it.id }
            )
    }

    var selectedFilter by remember(individualId) { mutableStateOf(EditLocationsFilter.ALL) }
    var selectedRegionFilter by remember(individualId) { mutableStateOf<String?>(null) }
    var isBatchLocationMode by remember(individualId) { mutableStateOf(false) }
    var selectedEventIdsForBatchLocation by remember(individualId) { mutableStateOf<Set<Long>>(emptySet()) }
    var batchEventsForLocationAssign by remember { mutableStateOf<List<StrikeEvent>?>(null) }
    var isRegionSelectionMode by remember(individualId) { mutableStateOf(false) }
    var selectedEventIdsForRegion by remember(individualId) { mutableStateOf<Set<Long>>(emptySet()) }
    var strikeEventForLocationEdit by remember { mutableStateOf<StrikeEvent?>(null) }
    var regionDialogEvents by remember { mutableStateOf<List<StrikeEvent>?>(null) }
    var regionToRename by remember { mutableStateOf<String?>(null) }

    val pinnedEvents = remember(personStrikeEvents) { personStrikeEvents.filter { it.hasLocation } }
    val unpinnedEvents = remember(personStrikeEvents) { personStrikeEvents.filter { !it.hasLocation } }
    val pinnedCount = pinnedEvents.size
    val missingCount = unpinnedEvents.size
    val linkedRegions = remember(pinnedEvents) {
        pinnedEvents
            .filter { it.regionName.isNotBlank() }
            .groupBy { it.regionName.trim() }
            .entries
            .map { (name, list) -> LinkedLocationRegion(name = name, events = list) }
            .sortedWith(compareByDescending<LinkedLocationRegion> { it.events.size }.thenBy { it.name })
    }
    val existingRegionSuggestions = remember(allStrikeEvents) {
        allStrikeEvents
            .map { it.regionName.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    LaunchedEffect(personStrikeEvents, pinnedCount, missingCount, linkedRegions, pinnedEvents) {
        if (selectedFilter == EditLocationsFilter.PINNED && pinnedCount == 0) {
            selectedFilter = EditLocationsFilter.ALL
        } else if (selectedFilter == EditLocationsFilter.MISSING && missingCount == 0) {
            selectedFilter = EditLocationsFilter.ALL
        }
        val activeReg = selectedRegionFilter
        if (activeReg != null && linkedRegions.none { it.name.equals(activeReg, ignoreCase = true) }) {
            selectedRegionFilter = null
        }
        val allValidIds = personStrikeEvents.map { it.id }.toSet()
        if (selectedEventIdsForBatchLocation.any { it !in allValidIds }) {
            selectedEventIdsForBatchLocation = selectedEventIdsForBatchLocation intersect allValidIds
        }
        if (allValidIds.isEmpty() && isBatchLocationMode) {
            isBatchLocationMode = false
        }
        val validPinnedIds = pinnedEvents.map { it.id }.toSet()
        if (selectedEventIdsForRegion.any { it !in validPinnedIds }) {
            selectedEventIdsForRegion = selectedEventIdsForRegion intersect validPinnedIds
        }
        if (pinnedCount == 0 && isRegionSelectionMode) {
            isRegionSelectionMode = false
        }
    }

    if (individual == null) {
        EditLocationsNotFoundView(
            scaffoldPadding = scaffoldPadding,
            palette = palette,
            isAr = isAr,
            isFr = isFr,
            onNavigateBack = onNavigateBack,
            modifier = modifier
        )
        return
    }

    val filteredEvents = remember(personStrikeEvents, selectedFilter, selectedRegionFilter) {
        val statusFiltered = when (selectedFilter) {
            EditLocationsFilter.ALL -> personStrikeEvents
            EditLocationsFilter.PINNED -> personStrikeEvents.filter { it.hasLocation }
            EditLocationsFilter.MISSING -> personStrikeEvents.filter { !it.hasLocation }
        }
        val regionFilter = selectedRegionFilter?.trim()
        if (regionFilter.isNullOrBlank()) {
            statusFiltered
        } else {
            statusFiltered.filter {
                it.hasLocation && it.regionName.trim().equals(regionFilter, ignoreCase = true)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .padding(top = scaffoldPadding.calculateTopPadding() + 4.dp)
            .testTag("edit_locations_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("edit_locations_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Top Back & Pinned Counter Strip
            item(key = "header_nav") {
                EditLocationsHeaderBar(
                    pinnedCount = pinnedCount,
                    totalCount = personStrikeEvents.size,
                    palette = palette,
                    isAr = isAr,
                    isFr = isFr,
                    onNavigateBack = {
                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                        onNavigateBack()
                    }
                )
            }

            // 2. Hero Summary Card
            item(key = "hero_summary") {
                EditLocationsHeroSummaryCard(
                    individual = individual,
                    totalCount = personStrikeEvents.size,
                    pinnedCount = pinnedCount,
                    missingCount = missingCount,
                    palette = palette,
                    isDarkTheme = isDarkTheme,
                    isAr = isAr,
                    isFr = isFr
                )
            }

            // 2a. Batch Link Multiple Strikes to Same Map Location
            if (personStrikeEvents.isNotEmpty()) {
                item(key = "batch_location_assign") {
                    EditLocationsBatchAssignSection(
                        totalCount = personStrikeEvents.size,
                        missingCount = missingCount,
                        isSelectionMode = isBatchLocationMode,
                        selectedEventIds = selectedEventIdsForBatchLocation,
                        isDarkTheme = isDarkTheme,
                        isAr = isAr,
                        isFr = isFr,
                        onToggleSelectionMode = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            if (isBatchLocationMode) {
                                isBatchLocationMode = false
                                selectedEventIdsForBatchLocation = emptySet()
                            } else {
                                isBatchLocationMode = true
                                isRegionSelectionMode = false
                                selectedEventIdsForRegion = emptySet()
                                selectedRegionFilter = null
                                if (selectedFilter == EditLocationsFilter.PINNED && missingCount > 0) {
                                    selectedFilter = EditLocationsFilter.ALL
                                }
                            }
                        },
                        onSelectAllMissing = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            val missingIds = unpinnedEvents.map { it.id }.toSet()
                            selectedEventIdsForBatchLocation = if (missingIds.isNotEmpty() && selectedEventIdsForBatchLocation == missingIds) {
                                emptySet()
                            } else {
                                missingIds
                            }
                        },
                        onSelectAllVisible = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            val allIds = filteredEvents.map { it.id }.toSet()
                            selectedEventIdsForBatchLocation = if (allIds.isNotEmpty() && selectedEventIdsForBatchLocation.containsAll(allIds)) {
                                emptySet()
                            } else {
                                allIds
                            }
                        },
                        onConfirmAssignLocation = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            val chosen = personStrikeEvents.filter { it.id in selectedEventIdsForBatchLocation }
                            if (chosen.isNotEmpty()) {
                                batchEventsForLocationAssign = chosen
                            }
                        }
                    )
                }
            }

            // 2b. Regions & Multi-Location Linking Section
            if (personStrikeEvents.isNotEmpty()) {
                item(key = "regions_section") {
                    EditLocationsRegionsSection(
                        pinnedCount = pinnedCount,
                        linkedRegions = linkedRegions,
                        selectedRegionFilter = selectedRegionFilter,
                        isSelectionMode = isRegionSelectionMode,
                        selectedEventIds = selectedEventIdsForRegion,
                        isDarkTheme = isDarkTheme,
                        isAr = isAr,
                        isFr = isFr,
                        onToggleSelectionMode = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            if (isRegionSelectionMode) {
                                isRegionSelectionMode = false
                                selectedEventIdsForRegion = emptySet()
                            } else {
                                isRegionSelectionMode = true
                                isBatchLocationMode = false
                                selectedEventIdsForBatchLocation = emptySet()
                                selectedRegionFilter = null
                                if (selectedFilter == EditLocationsFilter.MISSING && pinnedCount > 0) {
                                    selectedFilter = EditLocationsFilter.PINNED
                                }
                            }
                        },
                        onSelectAllPinned = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            val allPinnedIds = pinnedEvents.map { it.id }.toSet()
                            selectedEventIdsForRegion = if (selectedEventIdsForRegion.size == allPinnedIds.size) {
                                emptySet()
                            } else {
                                allPinnedIds
                            }
                        },
                        onConfirmSelectionForRegion = {
                            val chosen = pinnedEvents.filter { it.id in selectedEventIdsForRegion }
                            if (chosen.isNotEmpty()) {
                                regionDialogEvents = chosen
                            }
                        },
                        onToggleRegionFilter = { regionName ->
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            selectedRegionFilter = if (selectedRegionFilter.equals(regionName, ignoreCase = true)) {
                                null
                            } else {
                                if (selectedFilter == EditLocationsFilter.MISSING) {
                                    selectedFilter = EditLocationsFilter.ALL
                                }
                                regionName
                            }
                        },
                        onRenameRegionClick = { oldName ->
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            regionToRename = oldName
                        },
                        onDissolveRegionClick = { regionName ->
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            viewModel.dissolveLocationRegion(individual.id, regionName)
                        }
                    )
                }
            }

            // 3. Location Status Filter Pills
            if (personStrikeEvents.isNotEmpty()) {
                item(key = "filter_pills") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val filters = buildList {
                            add(
                                EditLocationsFilter.ALL to when {
                                    isAr -> "الكل (${personStrikeEvents.size})"
                                    isFr -> "Tous (${personStrikeEvents.size})"
                                    else -> "All (${personStrikeEvents.size})"
                                }
                            )
                            if (pinnedCount > 0) {
                                add(
                                    EditLocationsFilter.PINNED to when {
                                        isAr -> "محددة ($pinnedCount)"
                                        isFr -> "Localisés ($pinnedCount)"
                                        else -> "Pinned ($pinnedCount)"
                                    }
                                )
                            }
                            if (missingCount > 0) {
                                add(
                                    EditLocationsFilter.MISSING to when {
                                        isAr -> "بدون موقع ($missingCount)"
                                        isFr -> "Sans lieu ($missingCount)"
                                        else -> "No Location ($missingCount)"
                                    }
                                )
                            }
                        }

                        filters.forEach { (flt, label) ->
                            val isSelected = selectedFilter == flt
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("edit_locations_filter_${flt.name.lowercase()}")
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) palette.ctaBackground else palette.cardBackground)
                                    .border(
                                        1.dp,
                                        if (isSelected) palette.ctaBackground else palette.cardBorder,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                        selectedFilter = flt
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    fontFamily = PlusJakartaSans,
                                    color = if (isSelected) palette.ctaContent else palette.inkSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 4. Strikes List with Location Edit/Add per Strike
            if (filteredEvents.isEmpty()) {
                item(key = "empty_state") {
                    EditorialInnerPanel(
                        palette = palette,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_locations_empty_state")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                tint = palette.sagePillText,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = when {
                                    isAr -> "لا توجد ضربات مسجلة لهذا الفرد بعد."
                                    isFr -> "Aucun strike enregistré pour le moment."
                                    else -> "No recorded strikes for this person yet."
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkSecondary
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredEvents,
                    key = { _, ev -> ev.id }
                ) { idx, ev ->
                    val activeBatchSelect = isBatchLocationMode
                    val activeRegionSelect = !activeBatchSelect && isRegionSelectionMode && ev.hasLocation
                    val isRowSelected = when {
                        activeBatchSelect -> selectedEventIdsForBatchLocation.contains(ev.id)
                        activeRegionSelect -> selectedEventIdsForRegion.contains(ev.id)
                        else -> false
                    }
                    StrikeLocationEditCard(
                        index = idx + 1,
                        event = ev,
                        isDarkTheme = isDarkTheme,
                        isAr = isAr,
                        isFr = isFr,
                        isSelectionMode = activeBatchSelect || activeRegionSelect,
                        isBatchLocationSelection = activeBatchSelect,
                        isSelectedForBatch = isRowSelected,
                        onToggleSelect = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            if (activeBatchSelect) {
                                selectedEventIdsForBatchLocation = if (selectedEventIdsForBatchLocation.contains(ev.id)) {
                                    selectedEventIdsForBatchLocation - ev.id
                                } else {
                                    selectedEventIdsForBatchLocation + ev.id
                                }
                            } else if (activeRegionSelect) {
                                selectedEventIdsForRegion = if (selectedEventIdsForRegion.contains(ev.id)) {
                                    selectedEventIdsForRegion - ev.id
                                } else {
                                    selectedEventIdsForRegion + ev.id
                                }
                            }
                        },
                        onEditOrAddLocation = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            strikeEventForLocationEdit = ev
                        },
                        onOpenRegionLink = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            regionDialogEvents = listOf(ev)
                        },
                        onUnlinkRegion = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            viewModel.unlinkLocationFromRegion(ev.id)
                        }
                    )
                }
            }
        }
    }

    StrikerEditLocationsDialogsHost(
        individual = individual,
        personStrikeEvents = personStrikeEvents,
        pinnedEvents = pinnedEvents,
        existingRegionSuggestions = existingRegionSuggestions,
        selectedRegionFilter = selectedRegionFilter,
        batchEventsForLocationAssign = batchEventsForLocationAssign,
        strikeEventForLocationEdit = strikeEventForLocationEdit,
        regionDialogEvents = regionDialogEvents,
        regionToRename = regionToRename,
        currentLang = currentLang,
        isDarkTheme = isDarkTheme,
        viewModel = viewModel,
        onBatchDone = {
            batchEventsForLocationAssign = null
            isBatchLocationMode = false
            selectedEventIdsForBatchLocation = emptySet()
        },
        onBatchDismiss = { batchEventsForLocationAssign = null },
        onSingleDone = { strikeEventForLocationEdit = null },
        onRegionDone = {
            regionDialogEvents = null
            isRegionSelectionMode = false
            selectedEventIdsForRegion = emptySet()
        },
        onRegionDismiss = { regionDialogEvents = null },
        onRegionRenamed = { newName -> selectedRegionFilter = newName },
        onRenameDismiss = { regionToRename = null }
    )
}


