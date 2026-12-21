package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Whatshot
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.StrikeEvent
import com.example.data.profile.StrikerDossierBackgroundPrefs
import com.example.data.repository.IndividualRepository
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.StrikerDossierAmbientPageWash
import com.example.ui.components.StrikerDossierBackground
import com.example.ui.components.StrikerDossierBackgroundsDialog
import com.example.ui.components.StrikerStatusBadge
import com.example.ui.components.evaluateStrikerDossierProgress
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.EditorialActionIconButton
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonSky
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlayfairDisplay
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
    BackHandler {
        onNavigateBack()
    }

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
            .sortedWith(
                compareByDescending<StrikeEvent> { it.timestamp }
                    .thenByDescending { it.id }
            )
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
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.pageBackground)
                .padding(
                    top = scaffoldPadding.calculateTopPadding() + 16.dp,
                    bottom = scaffoldPadding.calculateBottomPadding() + 16.dp,
                    start = 16.dp,
                    end = 16.dp
                ),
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
                        tint = accentRose,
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
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.ctaBackground)
                            .clickable(onClick = onNavigateBack)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .testTag("striker_detail_back_btn"),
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
                                text = stringResource(R.string.nav_dashboard),
                                fontWeight = FontWeight.Bold,
                                color = palette.ctaContent
                            )
                        }
                    }
                }
            }
        }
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
            "ar" -> Locale("ar")
            "fr" -> Locale("fr")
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
    LaunchedEffect(context) {
        StrikerDossierBackgroundPrefs.ensureLoaded(context)
    }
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
                .padding(
                    top = scaffoldPadding.calculateTopPadding() + 4.dp,
                    bottom = scaffoldPadding.calculateBottomPadding().coerceAtLeast(76.dp)
                ),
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
                        bottom = if (selectedSection == StrikerDetailTab.LOCATIONS) 10.dp else 24.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (selectedSection == StrikerDetailTab.LOCATIONS) 10.dp else 14.dp)
            ) {
            // 1. Minimalist Editorial Top Utility Row (Records back button removed)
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
                            tint = Color(0xFFDC2626),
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

            // 2. Hero Editorial Profile Card (Compacts in Locations tab to keep map + list side-by-side)
            if (selectedSection == StrikerDetailTab.LOCATIONS) {
                EditorialSectionCard(
                    palette = palette,
                    cornerRadius = 18.dp,
                    contentPadding = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("striker_detail_hero_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = individual.fullName,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(palette.verifiedEmerald),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        StrikerStatusBadge(status = status, darkTheme = isDarkTheme)
                        GlassTypeBadge(type = individual.type, darkTheme = isDarkTheme)
                    }
                }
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

            // 2b. Dynamic Backgrounds Gallery Trigger & Unlocked Switcher
            if (selectedSection != StrikerDetailTab.LOCATIONS) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("dossier_bg_selector_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.cardBackground)
                            .border(
                                width = 1.dp,
                                color = activeDynamicBg?.palette?.borderColor ?: palette.cardBorder,
                                shape = RoundedCornerShape(50)
                            )
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                showBackgroundsGalleryDialog = true
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("dossier_bg_gallery_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = when {
                                isAr -> "معرض خلفيات الإنجازات"
                                isFr -> "Galerie des arrière-plans"
                                else -> "Achievement backgrounds gallery"
                            },
                            tint = activeDynamicBg?.palette?.borderColor ?: palette.verifiedEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "الخلفيات • ${unlockedBackgrounds.size}/${backgroundProgressList.size}"
                                isFr -> "Thèmes • ${unlockedBackgrounds.size}/${backgroundProgressList.size}"
                                else -> "Themes • ${unlockedBackgrounds.size}/${backgroundProgressList.size}"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkPrimary,
                            maxLines = 1
                        )
                    }

                    unlockedBackgrounds.forEach { bg ->
                        val isSelected = bg == activeDynamicBg
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) bg.palette.midTone else palette.cardBackground
                                )
                                .border(
                                    width = if (isSelected) 1.4.dp else 1.dp,
                                    color = if (isSelected) bg.palette.accentGlow else palette.cardBorder,
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                    StrikerDossierBackgroundPrefs.setSelection(context, individual.id, bg)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("dossier_bg_chip_${bg.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = bg.icon,
                                contentDescription = bg.localizedTitle(isAr, isFr),
                                tint = if (isSelected) bg.palette.accentGlow else bg.palette.borderColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${bg.localizedTitle(isAr, isFr)} • ${bg.shortBadgeText(isAr, isFr)}",
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                fontFamily = PlusJakartaSans,
                                color = if (isSelected) Color.White else palette.inkPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 3. Single-Row Editorial Segmented Switcher (Specs | Strikes | Locations)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(palette.cardBackground)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                    .padding(5.dp)
            ) {
                val sectionTabs = listOf(
                    Triple(
                        StrikerDetailTab.SPECS,
                        Icons.Default.Straighten,
                        when {
                            isAr -> "المعلومات"
                            isFr -> "Infos"
                            else -> "Specs"
                        }
                    ),
                    Triple(
                        StrikerDetailTab.STRIKES,
                        Icons.Default.Whatshot,
                        when {
                            isAr -> "الضربات"
                            isFr -> "Strikes"
                            else -> "Strikes"
                        }
                    ),
                    Triple(
                        StrikerDetailTab.LOCATIONS,
                        Icons.Default.LocationOn,
                        when {
                            isAr -> "المواقع"
                            isFr -> "Lieux"
                            else -> "Locations"
                        }
                    )
                )
                sectionTabs.forEach { (tab, tabIcon, label) ->
                    val isSelected = selectedSection == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_section_tab_${tab.name.lowercase()}")
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isSelected) palette.ctaBackground else Color.Transparent
                            )
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                selectedSection = tab
                                onTabChanged(tab)
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                tint = if (isSelected) palette.ctaContent else palette.inkMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                fontFamily = PlusJakartaSans,
                                color = if (isSelected) palette.ctaContent else palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4. Active Section Content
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

    // Dialog Hosts scoped cleanly to StrikerDetailScreen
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
