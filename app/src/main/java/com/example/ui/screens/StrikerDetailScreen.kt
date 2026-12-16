package com.example.ui.screens

import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import java.util.concurrent.atomic.AtomicBoolean
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.repository.IndividualRepository
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.components.PersonHistoricalStrikesEditorDialog
import com.example.ui.components.QuickDimensionsEditSheet
import com.example.ui.components.QuickPhoneEditSheet
import com.example.ui.components.ScoreCategorySelectorPopup
import com.example.ui.components.StrikerStatusBadge
import com.example.ui.theme.EditorialActionIconButton
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.rememberEditorialProfilePalette
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import com.example.ui.map.HeatmapDisplayMode
import com.example.ui.map.MapStyleHelper
import com.example.ui.map.MapVisualTheme
import com.example.ui.map.MappedStrikePoint
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonSky
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

enum class StrikerDetailTab {
    SPECS,
    STRIKES,
    LOCATIONS
}

private data class PendingHistoricalAdjust(
    val year: Int,
    val currentCount: Int,
    val delta: Int
)

@OptIn(ExperimentalLayoutApi::class)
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
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isHapticFeedbackEnabled by viewModel.isHapticFeedbackEnabled

    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scaffoldPadding = LocalScaffoldContentPadding.current

    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .padding(
                top = scaffoldPadding.calculateTopPadding() + 4.dp,
                bottom = scaffoldPadding.calculateBottomPadding().coerceAtLeast(76.dp)
            )
            .testTag("striker_detail_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        val availableViewportHeight = maxHeight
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
            // 1. Minimalist Editorial Top Navigation Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.cardBackground)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                        .clickable {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onNavigateBack()
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("striker_detail_back_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.nav_dashboard),
                        tint = editorialInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.nav_dashboard),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = editorialInk
                    )
                }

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
                    }
                )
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

            // 4. SECTION 1: Physical Metrics, Dimensions & S/F/C Tactical Scores
            if (selectedSection == StrikerDetailTab.SPECS) {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_specs_panel_${individual.id}")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeaderRow(
                            icon = Icons.Default.Straighten,
                            title = when {
                                isAr -> "المقاييس والتقييمات الفنية"
                                isFr -> "Mesures & Évaluations"
                                else -> "Measurements & Tactical Ratings"
                            },
                            accent = editorialAccent,
                            actionLabel = when {
                                isAr -> "تعديل"
                                isFr -> "Modifier"
                                else -> "Edit Info"
                            },
                            actionTestTag = "striker_detail_edit_specs_btn",
                            isDarkTheme = isDarkTheme,
                            onActionClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                viewModel.openDataEntryForEdit(individual)
                            }
                        )

                        // Dimensions 3-up row (tap any dimension tile for quick inline adjustment)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                    showQuickDimensionsSheet = true
                                }
                                .testTag("striker_detail_dimensions_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DimensionTile(
                                label = stringResource(R.string.length),
                                value = "${individual.length}",
                                accent = editorialInk,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                            DimensionTile(
                                label = stringResource(R.string.width),
                                value = "${individual.width}",
                                accent = editorialInk,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                            DimensionTile(
                                label = stringResource(R.string.size),
                                value = "${individual.size}",
                                accent = editorialAccent,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Dtype Specification Banner (tap to edit dimensions & Dtype)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.sagePillBg.copy(alpha = 0.72f))
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                    showQuickDimensionsSheet = true
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("striker_detail_dtype_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.dtype),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkMuted
                            )
                            Text(
                                text = individual.dType.ifBlank { "—" },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // S / C / F Bars (tap any row to edit tactical points directly)
                        EditorialInnerPanel(
                            palette = palette,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.scores_breakdown),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlusJakartaSans,
                                        color = palette.inkMuted
                                    )
                                    Text(
                                        text = when {
                                            isAr -> "اضغط للتعديل المباشر"
                                            isFr -> "Appuyer pour éditer"
                                            else -> "Tap any score to edit"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = editorialAccent
                                    )
                                }
                                ScoreBarRow(
                                    label = "S",
                                    value = individual.sScore,
                                    maxScale = if (individual.sTags.isNotBlank() || individual.sScore <= Individual.S_SCORE_BUTTONS.size) {
                                        Individual.S_SCORE_BUTTONS.size.toDouble()
                                    } else {
                                        100.0
                                    },
                                    tagsRaw = individual.sTags,
                                    accent = editorialInk,
                                    isDarkTheme = isDarkTheme,
                                    testTag = "striker_detail_score_row_s",
                                    onClick = {
                                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                        editingScoreCategory = "S"
                                    }
                                )
                                ScoreBarRow(
                                    label = "C",
                                    value = individual.cScore,
                                    maxScale = if (individual.cTags.isNotBlank() || individual.cScore <= Individual.C_SCORE_BUTTONS.size) {
                                        Individual.C_SCORE_BUTTONS.size.toDouble()
                                    } else {
                                        100.0
                                    },
                                    tagsRaw = individual.cTags,
                                    accent = accentAmber,
                                    isDarkTheme = isDarkTheme,
                                    testTag = "striker_detail_score_row_c",
                                    onClick = {
                                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                        editingScoreCategory = "C"
                                    }
                                )
                                ScoreBarRow(
                                    label = "F",
                                    value = individual.fScore,
                                    maxScale = if (individual.fTags.isNotBlank() || individual.fScore <= Individual.F_SCORE_BUTTONS.size) {
                                        Individual.F_SCORE_BUTTONS.size.toDouble()
                                    } else {
                                        100.0
                                    },
                                    tagsRaw = individual.fTags,
                                    accent = editorialAccent,
                                    isDarkTheme = isDarkTheme,
                                    testTag = "striker_detail_score_row_f",
                                    onClick = {
                                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                        editingScoreCategory = "F"
                                    }
                                )
                            }
                        }

                        // Formula Summary Banner
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.sagePillBg)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = null,
                                    tint = editorialAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${individual.boost} × ${individual.strikeCount}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkSecondary
                                )
                            }
                            Text(
                                text = "= ${individual.totalScore}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary
                            )
                        }
                    }
                }
            }

            // 5. SECTION 2: Strikes, Yearly Historical Strikes & Strike Event Log
            if (selectedSection == StrikerDetailTab.STRIKES) {
                // 5A. Historical Strikes by Year (Executive Audit Ledger)
                val peakHistEntry = remember(personHistoricalByYear) {
                    personHistoricalByYear.maxByOrNull { it.second }
                }
                val maxHistCount = (peakHistEntry?.second ?: 1).coerceAtLeast(1)
                val histSharePct = remember(historicalStrikesCount, individual.strikeCount) {
                    if (individual.strikeCount > 0) {
                        ((historicalStrikesCount * 100f) / individual.strikeCount).roundToInt().coerceIn(0, 100)
                    } else 0
                }

                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_yearly_strikes_panel_${individual.id}")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeaderRow(
                            icon = Icons.Default.History,
                            title = when {
                                isAr -> "الضربات التاريخية حسب السنة"
                                isFr -> "Strikes historiques par année"
                                else -> "Historical Strikes by Year"
                            },
                            accent = editorialAccent,
                            actionLabel = when {
                                personHistoricalByYear.isEmpty() && isAr -> "إضافة سنة"
                                personHistoricalByYear.isEmpty() && isFr -> "Ajouter"
                                personHistoricalByYear.isEmpty() -> "Add Year"
                                isAr -> "إدارة"
                                isFr -> "Gérer"
                                else -> "Manage"
                            },
                            actionTestTag = "btn_edit_person_yearly_strikes_${individual.id}",
                            isDarkTheme = isDarkTheme,
                            onActionClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                showHistoricalEditDialog = true
                            }
                        )

                        if (personHistoricalByYear.isEmpty()) {
                            EditorialInnerPanel(
                                palette = palette,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.sagePillBg)
                                            .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarToday,
                                            contentDescription = null,
                                            tint = editorialAccent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                isAr -> "لا توجد سنوات تاريخية مسجلة"
                                                isFr -> "Aucune année historique enregistrée"
                                                else -> "No historical years logged"
                                            },
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = PlusJakartaSans,
                                            color = palette.inkPrimary
                                        )
                                        Text(
                                            text = when {
                                                isAr -> "أضف سنوات سابقة لمراجعة التوزيع السنوي وحساب النقاط التاريخية"
                                                isFr -> "Ajoutez des années antérieures pour suivre la répartition annuelle"
                                                else -> "Log prior years to review annual distribution and edit totals cleanly"
                                            },
                                            fontSize = 11.sp,
                                            color = palette.inkMuted,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            // 3-Column Analytics Summary Strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HistoricalStatMiniTile(
                                    label = when {
                                        isAr -> "السنوات"
                                        isFr -> "Années"
                                        else -> "Years"
                                    },
                                    value = "${personHistoricalByYear.size}",
                                    subValue = "${personHistoricalByYear.last().first}–${personHistoricalByYear.first().first}",
                                    accent = editorialInk,
                                    isDarkTheme = isDarkTheme,
                                    modifier = Modifier.weight(1f)
                                )
                                HistoricalStatMiniTile(
                                    label = when {
                                        isAr -> "الإجمالي التاريخي"
                                        isFr -> "Total hist."
                                        else -> "Historical"
                                    },
                                    value = "$historicalStrikesCount",
                                    subValue = "$histSharePct%",
                                    accent = editorialAccent,
                                    isDarkTheme = isDarkTheme,
                                    modifier = Modifier.weight(1f)
                                )
                                HistoricalStatMiniTile(
                                    label = when {
                                        isAr -> "سنة الذروة"
                                        isFr -> "Pic annuel"
                                        else -> "Peak Year"
                                    },
                                    value = "${peakHistEntry?.first ?: "—"}",
                                    subValue = peakHistEntry?.let { "${it.second}×" } ?: "",
                                    accent = accentAmber,
                                    isDarkTheme = isDarkTheme,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (personHistoricalByYear.size >= 2) {
                                HistoricalAnnualTrendChart(
                                    yearlyData = personHistoricalByYear.sortedBy { it.first },
                                    accentCyan = editorialAccent,
                                    accentAmber = accentAmber,
                                    isDarkTheme = isDarkTheme,
                                    isAr = isAr
                                )
                            }

                            // Chronological Year-by-Year Breakdown Rows with Inline +/- Controls
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                personHistoricalByYear.forEach { (yr, cnt) ->
                                    val isPeak = peakHistEntry?.first == yr && personHistoricalByYear.size > 1
                                    val sharePct = if (historicalStrikesCount > 0) {
                                        ((cnt * 100f) / historicalStrikesCount).roundToInt().coerceIn(0, 100)
                                    } else 0
                                    val yearPoints = ((cnt * individual.boost) * 10.0).roundToInt() / 10.0
                                    HistoricalYearLedgerRow(
                                        year = yr,
                                        count = cnt,
                                        maxCount = maxHistCount,
                                        sharePct = sharePct,
                                        pointsContribution = yearPoints,
                                        isPeakYear = isPeak,
                                        individualId = individual.id,
                                        isDarkTheme = isDarkTheme,
                                        isAr = isAr,
                                        isFr = isFr,
                                        accentCyan = editorialAccent,
                                        accentEmerald = editorialAccent,
                                        accentAmber = accentAmber,
                                        accentRose = accentRose,
                                        onIncrement = {
                                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                            pendingHistoricalAdjust = PendingHistoricalAdjust(
                                                year = yr,
                                                currentCount = cnt,
                                                delta = 1
                                            )
                                        },
                                        onDecrement = {
                                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                            pendingHistoricalAdjust = PendingHistoricalAdjust(
                                                year = yr,
                                                currentCount = cnt,
                                                delta = -1
                                            )
                                        },
                                        onOpenEditor = {
                                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                            showHistoricalEditDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // 5B. Strikes Log & Events Navigation Button Card (Opens Dedicated Page)
                EditorialSectionCard(
                    palette = palette,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                        onNavigateToStrikesLog(individual.id)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("btn_open_strikes_log_${individual.id}")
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
                                imageVector = Icons.Default.Whatshot,
                                contentDescription = null,
                                tint = accentAmber,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = when {
                                    isAr -> "سجل السترايكات والتسجيلات"
                                    isFr -> "Journal des strikes & activités"
                                    else -> "Strikes Log & Events"
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = when {
                                    isAr -> "أولى: $firstStrikesCount • روتيني: $routineStrikesCount • تاريخي: $historicalStrikesCount"
                                    isFr -> "Premier: $firstStrikesCount • Routinier: $routineStrikesCount • Hist.: $historicalStrikesCount"
                                    else -> "First: $firstStrikesCount • Routine: $routineStrikesCount • Historical: $historicalStrikesCount"
                                },
                                fontSize = 11.sp,
                                color = palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.softSurface)
                                        .border(0.8.dp, palette.cardBorder, RoundedCornerShape(50))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isAr -> "${personStrikeEvents.size} تسجيل"
                                            isFr -> "${personStrikeEvents.size} événements"
                                            else -> "${personStrikeEvents.size} events"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.inkSecondary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.sagePillBg)
                                        .border(0.8.dp, palette.cardBorder, RoundedCornerShape(50))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isAr -> "${pinnedLocationEvents.size} مواقع"
                                            isFr -> "${pinnedLocationEvents.size} lieux"
                                            else -> "${pinnedLocationEvents.size} pinned"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = editorialAccent
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.ctaBackground),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = when {
                                    isAr -> "فتح سجل السترايكات"
                                    isFr -> "Ouvrir le journal"
                                    else -> "Open Strikes Log"
                                },
                                tint = palette.ctaContent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 6. SECTION 3: Geospatial Footprint & Mapped Locations (Fixed-Map Split View)
            if (selectedSection == StrikerDetailTab.LOCATIONS) {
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
                        androidx.compose.material3.Button(
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                onNavigateToEditLocations(individual.id)
                            },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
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
        }
    }

    // Dialog Hosts scoped cleanly to StrikerDetailScreen
    if (showDeleteConfirmDialog) {
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.confirm_delete_title),
            message = "${stringResource(R.string.confirm_delete_msg)}\n(${individual.fullName})",
            confirmLabel = stringResource(R.string.delete),
            cancelLabel = stringResource(R.string.cancel),
            icon = Icons.Default.Delete,
            accentColor = accentRose,
            isDestructive = true,
            isDarkTheme = isDarkTheme,
            confirmTestTag = "confirm_delete_btn",
            onConfirm = {
                viewModel.deleteIndividual(individual)
                showDeleteConfirmDialog = false
                onNavigateBack()
            },
            onDismiss = { showDeleteConfirmDialog = false }
        )
    }

    if (showHistoricalEditDialog) {
        PersonHistoricalStrikesEditorDialog(
            individual = individual,
            personStrikeEvents = personStrikeEvents,
            initialHistoricalByYear = personHistoricalByYear,
            onLoadHistoricalFromDb = { viewModel.loadHistoricalStrikesByYear(individual.id) },
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            isHapticEnabled = isHapticFeedbackEnabled,
            onDismiss = { showHistoricalEditDialog = false },
            onSave = { editedEntries ->
                viewModel.saveHistoricalStrikesForPerson(individual.id, editedEntries) {
                    showHistoricalEditDialog = false
                }
            }
        )
    }

    pendingHistoricalAdjust?.let { adjust ->
        val nextCount = (adjust.currentCount + adjust.delta).coerceAtLeast(0)
        val isIncrement = adjust.delta > 0
        val confirmAccent = if (isIncrement) accentEmerald else accentRose
        LuxuryGlassConfirmDialog(
            title = when {
                isAr && isIncrement -> "تأكيد إضافة ضربة (${adjust.year})"
                isAr -> "تأكيد إنقاص ضربة (${adjust.year})"
                isFr && isIncrement -> "Confirmer l'ajout (${adjust.year})"
                isFr -> "Confirmer la baisse (${adjust.year})"
                isIncrement -> "Confirm Strike Increase (${adjust.year})"
                else -> "Confirm Strike Decrease (${adjust.year})"
            },
            message = when {
                isAr && nextCount == 0 ->
                    "هل تريد إنقاص ضربات سنة ${adjust.year} من ${adjust.currentCount} إلى 0 وإزالة هذه السنة من السجل؟"
                isAr && isIncrement ->
                    "هل تريد زيادة ضربات سنة ${adjust.year} من ${adjust.currentCount} إلى $nextCount؟"
                isAr ->
                    "هل تريد إنقاص ضربات سنة ${adjust.year} من ${adjust.currentCount} إلى $nextCount؟"
                isFr && nextCount == 0 ->
                    "Réduire ${adjust.year} de ${adjust.currentCount} à 0 et supprimer cette année ?"
                isFr ->
                    "Modifier ${adjust.year} de ${adjust.currentCount} à $nextCount ?"
                nextCount == 0 ->
                    "Decrease ${adjust.year} from ${adjust.currentCount} to 0 and remove this year entry?"
                else ->
                    "Update ${adjust.year} strikes from ${adjust.currentCount} to $nextCount?"
            },
            confirmLabel = when {
                isAr && isIncrement -> "تأكيد الزيادة (+1)"
                isAr -> "تأكيد الإنقاص (-1)"
                isFr -> "Confirmer"
                isIncrement -> "Confirm (+1)"
                else -> "Confirm (-1)"
            },
            cancelLabel = stringResource(R.string.cancel),
            icon = if (isIncrement) Icons.Default.Add else Icons.Default.Remove,
            accentColor = confirmAccent,
            isDestructive = !isIncrement,
            isDarkTheme = isDarkTheme,
            dialogTestTag = "hist_adjust_confirm_dialog",
            confirmTestTag = "btn_confirm_hist_adjust",
            cancelTestTag = "btn_cancel_hist_adjust",
            onConfirm = {
                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                val updated = personHistoricalByYear.mapNotNull { (y, c) ->
                    if (y == adjust.year) {
                        val next = c + adjust.delta
                        if (next > 0) y to next else null
                    } else {
                        y to c
                    }
                }
                viewModel.saveHistoricalStrikesForPerson(individual.id, updated)
                pendingHistoricalAdjust = null
            },
            onDismiss = { pendingHistoricalAdjust = null }
        )
    }

    if (showQuickDimensionsSheet) {
        QuickDimensionsEditSheet(
            individual = individual,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            isHapticEnabled = isHapticFeedbackEnabled,
            onDismiss = { showQuickDimensionsSheet = false },
            onSave = { l, w, dt ->
                viewModel.updateIndividualDimensions(individual.id, l, w, dt)
                showQuickDimensionsSheet = false
            }
        )
    }

    if (showQuickPhoneSheet) {
        QuickPhoneEditSheet(
            individual = individual,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            isHapticEnabled = isHapticFeedbackEnabled,
            onDismiss = { showQuickPhoneSheet = false },
            onSave = { phone ->
                viewModel.updateIndividualPhone(individual.id, phone)
                showQuickPhoneSheet = false
            }
        )
    }

    editingScoreCategory?.let { catKey ->
        val buttons = when (catKey) {
            "S" -> Individual.S_SCORE_BUTTONS
            "C" -> Individual.C_SCORE_BUTTONS
            else -> Individual.F_SCORE_BUTTONS
        }
        val initialRaw = when (catKey) {
            "S" -> individual.sTags
            "C" -> individual.cTags
            else -> individual.fTags
        }
        val initialScore = when (catKey) {
            "S" -> individual.sScore
            "C" -> individual.cScore
            else -> individual.fScore
        }
        val initialSelected = remember(individual.id, catKey, initialRaw) {
            Individual.parseScoreTags(initialRaw, buttons)
        }
        var draftSelection by remember(individual.id, catKey, initialRaw) {
            mutableStateOf(initialSelected)
        }
        val isLegacy = draftSelection.isEmpty() && initialSelected.isEmpty() && initialScore > 0.0
        val displayText = if (isLegacy) {
            Individual.formatNumber(initialScore)
        } else {
            draftSelection.size.toString()
        }
        val catAccent = when (catKey) {
            "S" -> accentSky
            "C" -> accentAmber
            else -> accentViolet
        }
        ScoreCategorySelectorPopup(
            categoryKey = catKey,
            buttons = buttons,
            selectedButtons = draftSelection,
            scoreDisplayText = displayText,
            isLegacyManual = isLegacy,
            accent = catAccent,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onToggleButton = { label ->
                draftSelection = draftSelection.toMutableSet().apply {
                    if (!add(label)) remove(label)
                }
            },
            onDismiss = {
                if (draftSelection != initialSelected) {
                    viewModel.updateIndividualScoreCategory(individual.id, catKey, draftSelection)
                }
                editingScoreCategory = null
            }
        )
    }
}
