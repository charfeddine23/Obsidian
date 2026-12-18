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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.StrikeEvent
import com.example.data.repository.IndividualRepository
import com.example.ui.components.BatchStrikeLocationDialogHost
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.StrikeEventLocationDialogHost
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import java.util.Locale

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
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.pageBackground)
                .padding(
                    top = scaffoldPadding.calculateTopPadding() + 16.dp,
                    bottom = scaffoldPadding.calculateBottomPadding() + 16.dp,
                    start = 16.dp,
                    end = 16.dp
                )
                .testTag("edit_locations_screen"),
            contentAlignment = Alignment.Center
        ) {
            EditorialSectionCard(
                palette = palette,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonOff,
                        contentDescription = null,
                        tint = palette.crimsonAccent,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = when {
                            isAr -> "لم يتم العثور على ملف الضارب"
                            isFr -> "Profil striker introuvable"
                            else -> "Striker profile not found"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.ctaBackground)
                            .clickable(onClick = onNavigateBack)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .testTag("edit_locations_back_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                tint = palette.ctaContent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    isAr -> "رجوع"
                                    isFr -> "Retour"
                                    else -> "Back"
                                },
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.ctaContent
                            )
                        }
                    }
                }
            }
        }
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
            .padding(
                top = scaffoldPadding.calculateTopPadding() + 4.dp,
                bottom = scaffoldPadding.calculateBottomPadding()
            )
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
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Top Back & Pinned Counter Strip
            item(key = "header_nav") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.cardBackground)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                onNavigateBack()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("edit_locations_back_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = when {
                                isAr -> "رجوع"
                                isFr -> "Retour"
                                else -> "Back"
                            },
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "المواقع"
                                isFr -> "Lieux"
                                else -> "Locations"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkPrimary
                        )
                    }

                    EditorialPillBadge(
                        text = when {
                            isAr -> "$pinnedCount / ${personStrikeEvents.size} محددة"
                            isFr -> "$pinnedCount / ${personStrikeEvents.size} localisés"
                            else -> "$pinnedCount / ${personStrikeEvents.size} pinned"
                        },
                        palette = palette,
                        dotColor = palette.verifiedEmerald
                    )
                }
            }

            // 2. Hero Summary Card
            item(key = "hero_summary") {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_locations_summary_card_${individual.id}"),
                    cornerRadius = 22.dp,
                    contentPadding = 16.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(palette.sagePillBg)
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditLocationAlt,
                                    contentDescription = null,
                                    tint = palette.sagePillText,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Edit locations",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlayfairDisplay,
                                    color = palette.inkPrimary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = individual.fullName,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = PlusJakartaSans,
                                        color = palette.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    GlassTypeBadge(type = individual.type, darkTheme = isDarkTheme)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EditLocationsKpiTile(
                                label = when {
                                    isAr -> "كل الضربات"
                                    isFr -> "Tous"
                                    else -> "All Strikes"
                                },
                                value = "${personStrikeEvents.size}",
                                accent = palette.inkPrimary,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                            EditLocationsKpiTile(
                                label = when {
                                    isAr -> "بموقع"
                                    isFr -> "Localisés"
                                    else -> "Pinned"
                                },
                                value = "$pinnedCount",
                                accent = palette.verifiedEmerald,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                            EditLocationsKpiTile(
                                label = when {
                                    isAr -> "بدون موقع"
                                    isFr -> "Sans lieu"
                                    else -> "Missing"
                                },
                                value = "$missingCount",
                                accent = palette.amberAccent,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = when {
                                isAr -> "أضف أو عدّل الموقع الجغرافي لكل ضربة مسجلة لهذا الفرد مباشرة."
                                isFr -> "Ajoutez ou modifiez la localisation de chaque strike enregistré pour ce profil."
                                else -> "Add or edit the map location for every recorded strike of this person."
                            },
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary,
                            lineHeight = 16.sp
                        )
                    }
                }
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

    // Batch Location Add / Edit Dialog Host (Same location for multiple selected strikes)
    batchEventsForLocationAssign?.let { chosenEvents ->
        BatchStrikeLocationDialogHost(
            targetEvents = chosenEvents,
            ownerPerson = individual,
            personStrikeEvents = personStrikeEvents,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onConfirm = { lat, lng, place ->
                viewModel.updateStrikeEventsLocationBatch(
                    eventIds = chosenEvents.map { it.id },
                    lat = lat,
                    lng = lng,
                    placeName = place
                )
                batchEventsForLocationAssign = null
                isBatchLocationMode = false
                selectedEventIdsForBatchLocation = emptySet()
            },
            onClear = {
                viewModel.updateStrikeEventsLocationBatch(
                    eventIds = chosenEvents.map { it.id },
                    lat = null,
                    lng = null,
                    placeName = ""
                )
                batchEventsForLocationAssign = null
                isBatchLocationMode = false
                selectedEventIdsForBatchLocation = emptySet()
            },
            onDismiss = { batchEventsForLocationAssign = null }
        )
    }

    // Location Add / Edit Dialog Host
    strikeEventForLocationEdit?.let { targetEvent ->
        StrikeEventLocationDialogHost(
            targetEvent = targetEvent,
            ownerPerson = individual,
            personStrikeEvents = personStrikeEvents,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onConfirm = { lat, lng, place, isFirstStrike ->
                viewModel.updateStrikeEventLocation(
                    eventId = targetEvent.id,
                    lat = lat,
                    lng = lng,
                    placeName = place,
                    isFirstStrike = isFirstStrike
                )
                strikeEventForLocationEdit = null
            },
            onClear = {
                viewModel.updateStrikeEventLocation(
                    eventId = targetEvent.id,
                    lat = null,
                    lng = null,
                    placeName = "",
                    isFirstStrike = targetEvent.isFirstStrike
                )
                strikeEventForLocationEdit = null
            },
            onDismiss = { strikeEventForLocationEdit = null }
        )
    }

    // Link Multiple Locations to Single Region Dialog
    regionDialogEvents?.let { initialEvents ->
        RegionLinkDialog(
            initialSelectedEvents = initialEvents,
            allPinnedEvents = pinnedEvents,
            existingRegionSuggestions = existingRegionSuggestions,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onConfirm = { selectedIds, regionName ->
                viewModel.linkLocationsToRegion(selectedIds, regionName)
                regionDialogEvents = null
                isRegionSelectionMode = false
                selectedEventIdsForRegion = emptySet()
            },
            onDismiss = { regionDialogEvents = null }
        )
    }

    // Rename Region Dialog
    regionToRename?.let { oldName ->
        RenameRegionDialog(
            oldName = oldName,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onConfirm = { newName ->
                viewModel.renameLocationRegion(individual.id, oldName, newName)
                if (selectedRegionFilter.equals(oldName, ignoreCase = true)) {
                    selectedRegionFilter = newName
                }
                regionToRename = null
            },
            onDismiss = { regionToRename = null }
        )
    }
}

@Composable
private fun EditLocationsKpiTile(
    label: String,
    value: String,
    accent: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = PlusJakartaSans,
            color = accent,
            maxLines = 1
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = PlusJakartaSans,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StrikeLocationEditCard(
    index: Int,
    event: StrikeEvent,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    isSelectionMode: Boolean,
    isBatchLocationSelection: Boolean,
    isSelectedForBatch: Boolean,
    onToggleSelect: () -> Unit,
    onEditOrAddLocation: () -> Unit,
    onOpenRegionLink: () -> Unit,
    onUnlinkRegion: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isHistorical = IndividualRepository.isHistoricalStrikeType(event.strikeType)
    val categoryColor = when {
        event.isFirstStrike -> palette.amberAccent
        isHistorical -> palette.verifiedEmerald
        else -> palette.sagePillText
    }
    val categoryLabel = when {
        event.isFirstStrike -> "First Strike"
        isHistorical -> when {
            isAr -> "تاريخي"
            isFr -> "Historique"
            else -> "Historical"
        }
        else -> when {
            isAr -> "روتيني"
            isFr -> "Routinier"
            else -> "Routine"
        }
    }

    val coordsText = if (event.hasLocation && event.lat != null && event.lng != null) {
        String.format(Locale.US, "%.5f, %.5f", event.lat, event.lng)
    } else null

    val selectionAccent = if (isBatchLocationSelection) palette.amberAccent else palette.verifiedEmerald

    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelectionMode) {
                    Modifier.clickable(onClick = onToggleSelect)
                } else {
                    Modifier
                }
            )
            .testTag("edit_locations_strike_row_${event.id}"),
        cornerRadius = 20.dp,
        contentPadding = 14.dp,
        borderColor = when {
            isSelectedForBatch -> selectionAccent
            event.hasLocation -> categoryColor.copy(alpha = 0.42f)
            else -> palette.cardBorder
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Index, Category Badge, Count, Date/Time (or Selection Checkbox)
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
                    if (isSelectionMode) {
                        IconButton(
                            onClick = onToggleSelect,
                            modifier = Modifier.testTag(
                                if (isBatchLocationSelection) {
                                    "edit_locations_batch_select_row_${event.id}"
                                } else {
                                    "edit_locations_select_row_${event.id}"
                                }
                            )
                        ) {
                            Icon(
                                imageVector = if (isSelectedForBatch) {
                                    Icons.Default.CheckBox
                                } else {
                                    Icons.Default.CheckBoxOutlineBlank
                                },
                                contentDescription = if (isAr) "تحديد الضربة" else "Select strike",
                                tint = if (isSelectedForBatch) selectionAccent else palette.inkMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.softSurface)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "#$index",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                    }
                    EditorialPillBadge(
                        text = categoryLabel,
                        palette = palette,
                        dotColor = categoryColor
                    )
                    Text(
                        text = "+${event.count}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (event.time.isNotBlank()) "${event.date} • ${event.time}" else event.date,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (event.notes.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Notes,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(14.dp)
                    )
                    Text(
                        text = event.notes,
                        fontSize = 11.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        lineHeight = 16.sp
                    )
                }
            }

            // Linked Region Banner (if this location is part of a named Region)
            if (event.hasLocation && event.regionName.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.verifiedEmerald.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                        .border(1.dp, palette.verifiedEmerald.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                        .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                        .testTag("edit_locations_row_region_badge_${event.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = null,
                            tint = palette.verifiedEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "المنطقة: ${event.regionName}"
                                isFr -> "Zone : ${event.regionName}"
                                else -> "Region: ${event.regionName}"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.verifiedEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onUnlinkRegion,
                        modifier = Modifier.testTag("btn_unlink_strike_region_${event.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.LinkOff,
                            contentDescription = when {
                                isAr -> "فك ربط المنطقة"
                                isFr -> "Dissocier de la zone"
                                else -> "Unlink from region"
                            },
                            tint = palette.crimsonAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Location Status Panel + Direct Edit / Add Action + Region Link Action
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.softSurface)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            .background(if (event.hasLocation) palette.sagePillBg else palette.cardBackground)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (event.hasLocation) Icons.Default.LocationOn else Icons.Default.LocationOff,
                            contentDescription = null,
                            tint = if (event.hasLocation) categoryColor else palette.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (event.hasLocation) {
                                event.placeName.ifBlank { coordsText ?: "" }
                            } else {
                                when {
                                    isAr -> "بدون موقع مسجّل"
                                    isFr -> "Aucun lieu enregistré"
                                    else -> "No location set"
                                }
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = if (event.hasLocation) palette.inkPrimary else palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (coordsText != null) {
                            Text(
                                text = coordsText,
                                fontSize = 10.5.sp,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!event.hasLocation) {
                        Button(
                            onClick = onEditOrAddLocation,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ctaBackground,
                                contentColor = palette.ctaContent
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_edit_strike_location_${event.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddLocationAlt,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = when {
                                    isAr -> "إضافة موقع"
                                    isFr -> "Ajouter"
                                    else -> "Add Location"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (event.hasLocation && !isSelectionMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEditOrAddLocation,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, categoryColor.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_edit_strike_location_${event.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditLocationAlt,
                                contentDescription = null,
                                tint = categoryColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.size(5.dp))
                            Text(
                                text = when {
                                    isAr -> "تعديل الموقع"
                                    isFr -> "Modifier"
                                    else -> "Edit"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenRegionLink,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                palette.verifiedEmerald.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_assign_strike_region_${event.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddLink,
                                contentDescription = null,
                                tint = palette.verifiedEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.size(5.dp))
                            Text(
                                text = if (event.regionName.isNotBlank()) {
                                    when {
                                        isAr -> "تغيير المنطقة"
                                        isFr -> "Changer zone"
                                        else -> "Change Region"
                                    }
                                } else {
                                    when {
                                        isAr -> "ربط بمنطقة"
                                        isFr -> "Lier zone"
                                        else -> "Link Region"
                                    }
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
