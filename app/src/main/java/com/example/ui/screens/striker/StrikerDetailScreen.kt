package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.StrikeEvent
import com.example.data.profile.StrikerDossierBackgroundPrefs
import com.example.data.repository.IndividualRepository
import com.example.ui.components.StrikerDossierAmbientPageWash
import com.example.ui.components.StrikerDossierBackgroundsDialog
import com.example.ui.components.evaluateStrikerDossierProgress
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.EditorialActionIconButton
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonSky
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StrikerDetailTab {
    SPECS,
    STRIKES,
    LOCATIONS
}

internal data class PendingHistoricalAdjust(
    val year: Int,
    val currentCount: Int,
    val delta: Int
)

@Composable
fun StrikerDetailScreen(
    individualId: Long,
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToStrike: (Long) -> Unit,
    onNavigateToCompare: (Long) -> Unit,
    modifier: Modifier = Modifier,
    initialTab: StrikerDetailTab = StrikerDetailTab.SPECS,
    onNavigateToStrikesLog: (Long) -> Unit = {},
    onNavigateToEditLocations: (Long) -> Unit = {},
    onTabChanged: (StrikerDetailTab) -> Unit = {},
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    BackHandler { onNavigateBack() }

    val allList by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val lastStrikeMap by viewModel.individualLastStrikeMap.collectAsStateWithLifecycle()
    val allStrikeEvents by viewModel.allStrikeEvents.collectAsStateWithLifecycle()
    val historicalByIndividual by viewModel.historicalStrikesByIndividual.collectAsStateWithLifecycle()
    val knowledgeGraphState by viewModel.knowledgeGraphState.collectAsStateWithLifecycle()
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isHapticFeedbackEnabled by viewModel.isHapticFeedbackEnabled

    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val context = LocalContext.current
    val scaffoldPadding = LocalScaffoldContentPadding.current

    val accentEmerald = if (isDarkTheme) NeonEmerald else DayEmerald
    val accentAmber = if (isDarkTheme) NeonAmber else DayOrange
    val accentViolet = if (isDarkTheme) NeonViolet else DayPurple
    val accentRose = if (isDarkTheme) NeonRose else DayRose
    val accentSky = if (isDarkTheme) NeonSky else DayCyan
    val routineMagenta = if (isDarkTheme) Color(0xFFD946EF) else Color(0xFFA21CAF)
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val editorialAccent = palette.verifiedEmerald
    val editorialInk = palette.inkPrimary

    val individual = remember(allList, individualId) {
        allList.firstOrNull { it.id == individualId }
    }
    val personStrikeEvents = remember(allStrikeEvents, individualId) {
        allStrikeEvents
            .filter { it.individualId == individualId }
            .sortedWith(compareByDescending<StrikeEvent> { it.timestamp }.thenByDescending { it.id })
    }
    val personHistoricalByYear = remember(historicalByIndividual, personStrikeEvents, individualId) {
        val fromMap = historicalByIndividual[individualId].orEmpty()
        if (fromMap.isNotEmpty()) {
            fromMap.sortedByDescending { it.first }
        } else {
            personStrikeEvents
                .filter { IndividualRepository.isHistoricalStrikeType(it.strikeType) && it.count > 0 }
                .groupBy { it.year }
                .mapValues { (_, list) -> list.sumOf { it.count } }
                .toList()
                .sortedByDescending { it.first }
        }
    }

    var selectedSection by remember(individualId, initialTab) { mutableStateOf(initialTab) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showHistoricalEditDialog by remember { mutableStateOf(false) }
    var pendingHistoricalAdjust by remember { mutableStateOf<PendingHistoricalAdjust?>(null) }
    var editingScoreCategory by remember { mutableStateOf<String?>(null) }
    var showQuickDimensionsSheet by remember { mutableStateOf(false) }
    var showQuickPhoneSheet by remember { mutableStateOf(false) }
    var showBackgroundsGalleryDialog by remember { mutableStateOf(false) }

    if (individual == null) {
        StrikerDetailNotFoundState(
            palette = palette,
            scaffoldPadding = scaffoldPadding,
            accentRose = accentRose,
            isAr = isAr,
            isFr = isFr,
            onNavigateBack = onNavigateBack,
            modifier = modifier
        )
        return
    }

    val status = viewModel.getStatusForIndividual(individual, lastStrikeMap)
    val firstStrikesCount = remember(personStrikeEvents) {
        personStrikeEvents.filter { it.isFirstStrike }.sumOf { it.count.coerceAtLeast(1) }
    }
    val routineStrikesCount = remember(personStrikeEvents) {
        personStrikeEvents.filter {
            !it.isFirstStrike && (it.hasLocation || !IndividualRepository.isHistoricalStrikeType(it.strikeType))
        }.sumOf { it.count.coerceAtLeast(1) }
    }
    val historicalStrikesCount = remember(personHistoricalByYear, personStrikeEvents) {
        if (personHistoricalByYear.isNotEmpty()) {
            personHistoricalByYear.sumOf { it.second }
        } else {
            personStrikeEvents.filter { IndividualRepository.isHistoricalStrikeType(it.strikeType) }
                .sumOf { it.count.coerceAtLeast(0) }
        }
    }
    val pinnedLocationEvents = remember(personStrikeEvents) {
        personStrikeEvents.filter { it.hasLocation }
    }
    val formattedUpdatedAt = remember(individual.updatedAt, currentLang) {
        val locale = when (currentLang) {
            "ar" -> Locale.forLanguageTag("ar")
            "fr" -> Locale.forLanguageTag("fr")
            else -> Locale.US
        }
        SimpleDateFormat("yyyy-MM-dd • HH:mm", locale).format(Date(individual.updatedAt))
    }

    val backgroundProgressList = remember(
        individual,
        personStrikeEvents,
        knowledgeGraphState.doubleStrikes,
        knowledgeGraphState.swapStrikes,
        knowledgeGraphState.links
    ) {
        evaluateStrikerDossierProgress(
            individual = individual,
            strikeEvents = personStrikeEvents,
            doubleStrikes = knowledgeGraphState.doubleStrikes,
            swapStrikes = knowledgeGraphState.swapStrikes,
            graphLinks = knowledgeGraphState.links
        )
    }
    val unlockedBackgrounds = remember(backgroundProgressList) {
        backgroundProgressList.filter { it.unlocked }.map { it.background }
    }
    LaunchedEffect(context) { StrikerDossierBackgroundPrefs.ensureLoaded(context) }
    val savedBgSelections by StrikerDossierBackgroundPrefs.selections.collectAsStateWithLifecycle()
    val activeDynamicBg = remember(unlockedBackgrounds, savedBgSelections, individual.id) {
        StrikerDossierBackgroundPrefs.resolveActive(
            unlockedBackgrounds = unlockedBackgrounds,
            manualSelection = savedBgSelections[individual.id]
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .testTag("striker_detail_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        if (activeDynamicBg != null) {
            StrikerDossierAmbientPageWash(
                background = activeDynamicBg,
                isDarkTheme = isDarkTheme,
                modifier = Modifier.matchParentSize()
            )
        }
        val availableViewportHeight = maxHeight
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = scaffoldPadding.calculateTopPadding() + 4.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = scaffoldPadding.calculateBottomPadding() +
                            if (selectedSection == StrikerDetailTab.LOCATIONS) 10.dp else 24.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (selectedSection == StrikerDetailTab.LOCATIONS) 10.dp else 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    if (selectedSection == StrikerDetailTab.LOCATIONS) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EditorialActionIconButton(
                                icon = Icons.Default.Bolt,
                                contentDescription = stringResource(R.string.nav_strike),
                                tint = editorialInk,
                                palette = palette,
                                testTag = "striker_detail_strike_btn",
                                onClick = {
                                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                    onNavigateToStrike(individual.id)
                                }
                            )
                            EditorialActionIconButton(
                                icon = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.update_record),
                                tint = editorialAccent,
                                palette = palette,
                                testTag = "record_edit_btn_${individual.id}",
                                onClick = {
                                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                    viewModel.openDataEntryForEdit(individual)
                                }
                            )
                            EditorialActionIconButton(
                                icon = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = stringResource(R.string.nav_compare),
                                tint = editorialInk,
                                palette = palette,
                                testTag = "striker_detail_compare_btn",
                                onClick = {
                                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                    onNavigateToCompare(individual.id)
                                }
                            )
                            EditorialActionIconButton(
                                icon = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.delete),
                                tint = palette.crimsonAccent,
                                palette = palette,
                                testTag = "striker_detail_delete_btn",
                                onClick = {
                                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                    showDeleteConfirmDialog = true
                                }
                            )
                        }
                    } else {
                        Text(
                            text = "PROFILE  •  #${individual.id}",
                            fontSize = 10.5.sp,
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
                        )
                    }
                }

                if (selectedSection == StrikerDetailTab.LOCATIONS) {
                    StrikerDetailCompactHeroCard(
                        individual = individual,
                        status = status,
                        isDarkTheme = isDarkTheme,
                        palette = palette
                    )
                } else {
                    StrikerEditorialHeroCard(
                        individual = individual,
                        status = status,
                        formattedUpdatedAt = formattedUpdatedAt,
                        isDarkTheme = isDarkTheme,
                        isAr = isAr,
                        isFr = isFr,
                        palette = palette,
                        onPhoneClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            showQuickPhoneSheet = true
                        },
                        onStrikeClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onNavigateToStrike(individual.id)
                        },
                        onEditClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            viewModel.openDataEntryForEdit(individual)
                        },
                        onCompareClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onNavigateToCompare(individual.id)
                        },
                        onDeleteClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            showDeleteConfirmDialog = true
                        },
                        activeDynamicBackground = activeDynamicBg
                    )
                }

                if (selectedSection != StrikerDetailTab.LOCATIONS) {
                    StrikerDetailBgSelectorRow(
                        activeDynamicBg = activeDynamicBg,
                        unlockedBackgrounds = unlockedBackgrounds,
                        totalBackgroundsCount = backgroundProgressList.size,
                        palette = palette,
                        isAr = isAr,
                        isFr = isFr,
                        onOpenGallery = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            showBackgroundsGalleryDialog = true
                        },
                        onSelectBackground = { bg ->
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            StrikerDossierBackgroundPrefs.setSelection(context, individual.id, bg)
                        }
                    )
                }

                StrikerDetailSectionTabs(
                    selectedSection = selectedSection,
                    palette = palette,
                    context = context,
                    isHapticFeedbackEnabled = isHapticFeedbackEnabled,
                    isAr = isAr,
                    isFr = isFr,
                    onSelectTab = { tab ->
                        selectedSection = tab
                        onTabChanged(tab)
                    }
                )

                when (selectedSection) {
                    StrikerDetailTab.SPECS -> StrikerDetailSpecsTab(
                        individual = individual,
                        palette = palette,
                        editorialAccent = editorialAccent,
                        editorialInk = editorialInk,
                        accentAmber = accentAmber,
                        isDarkTheme = isDarkTheme,
                        isAr = isAr,
                        isFr = isFr,
                        context = context,
                        isHapticFeedbackEnabled = isHapticFeedbackEnabled,
                        onEditInfoClick = { viewModel.openDataEntryForEdit(individual) },
                        onOpenQuickDimensions = { showQuickDimensionsSheet = true },
                        onSelectScoreCategory = { editingScoreCategory = it }
                    )

                    StrikerDetailTab.STRIKES -> StrikerDetailStrikesTab(
                        individual = individual,
                        personHistoricalByYear = personHistoricalByYear,
                        firstStrikesCount = firstStrikesCount,
                        routineStrikesCount = routineStrikesCount,
                        historicalStrikesCount = historicalStrikesCount,
                        totalEventsCount = personStrikeEvents.size,
                        pinnedLocationsCount = pinnedLocationEvents.size,
                        palette = palette,
                        editorialAccent = editorialAccent,
                        editorialInk = editorialInk,
                        accentAmber = accentAmber,
                        accentRose = accentRose,
                        isDarkTheme = isDarkTheme,
                        isAr = isAr,
                        isFr = isFr,
                        context = context,
                        isHapticFeedbackEnabled = isHapticFeedbackEnabled,
                        onOpenHistoricalEditor = { showHistoricalEditDialog = true },
                        onRequestHistoricalAdjust = { pendingHistoricalAdjust = it },
                        onNavigateToStrikesLog = onNavigateToStrikesLog
                    )

                    StrikerDetailTab.LOCATIONS -> StrikerDetailLocationsTab(
                        individual = individual,
                        personStrikeEvents = personStrikeEvents,
                        pinnedLocationEvents = pinnedLocationEvents,
                        availableViewportHeight = availableViewportHeight,
                        palette = palette,
                        editorialAccent = editorialAccent,
                        accentAmber = accentAmber,
                        accentViolet = accentViolet,
                        routineMagenta = routineMagenta,
                        isDarkTheme = isDarkTheme,
                        isAr = isAr,
                        isFr = isFr,
                        context = context,
                        isHapticFeedbackEnabled = isHapticFeedbackEnabled,
                        onNavigateToEditLocations = onNavigateToEditLocations
                    )
                }
            }
        }
    }

    StrikerDetailDialogs(
        individual = individual,
        personStrikeEvents = personStrikeEvents,
        personHistoricalByYear = personHistoricalByYear,
        viewModel = viewModel,
        currentLang = currentLang,
        isAr = isAr,
        isFr = isFr,
        isDarkTheme = isDarkTheme,
        isHapticFeedbackEnabled = isHapticFeedbackEnabled,
        context = context,
        accentEmerald = accentEmerald,
        accentRose = accentRose,
        accentSky = accentSky,
        accentAmber = accentAmber,
        accentViolet = accentViolet,
        showDeleteConfirmDialog = showDeleteConfirmDialog,
        onDismissDeleteConfirm = { showDeleteConfirmDialog = false },
        onDeleted = onNavigateBack,
        showHistoricalEditDialog = showHistoricalEditDialog,
        onDismissHistoricalEdit = { showHistoricalEditDialog = false },
        pendingHistoricalAdjust = pendingHistoricalAdjust,
        onClearPendingHistoricalAdjust = { pendingHistoricalAdjust = null },
        showQuickDimensionsSheet = showQuickDimensionsSheet,
        onDismissQuickDimensions = { showQuickDimensionsSheet = false },
        showQuickPhoneSheet = showQuickPhoneSheet,
        onDismissQuickPhone = { showQuickPhoneSheet = false },
        editingScoreCategory = editingScoreCategory,
        onDismissEditingScoreCategory = { editingScoreCategory = null }
    )

    if (showBackgroundsGalleryDialog) {
        StrikerDossierBackgroundsDialog(
            progressItems = backgroundProgressList,
            activeBackground = activeDynamicBg,
            palette = palette,
            isAr = isAr,
            isFr = isFr,
            onSelectBackground = { bg ->
                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                StrikerDossierBackgroundPrefs.setSelection(context, individual.id, bg)
            },
            onDismiss = { showBackgroundsGalleryDialog = false }
        )
    }
}
