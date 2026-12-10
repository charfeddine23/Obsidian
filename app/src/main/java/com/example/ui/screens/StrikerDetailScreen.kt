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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import com.example.ui.components.DynamicAnimatedProfileCard
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassInnerPanel
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.components.PersonHistoricalStrikesEditorDialog
import com.example.ui.components.QuickDimensionsEditSheet
import com.example.ui.components.QuickPhoneEditSheet
import com.example.ui.components.ScoreCategorySelectorPopup
import com.example.ui.components.StrikerStatusBadge
import com.example.ui.components.liquidGlassSurface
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
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled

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
                .padding(
                    top = scaffoldPadding.calculateTopPadding() + 16.dp,
                    bottom = scaffoldPadding.calculateBottomPadding() + 16.dp,
                    start = 16.dp,
                    end = 16.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                darkTheme = isDarkTheme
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .then(
                                if (customGlassEnabled) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = accentCyan,
                                        isDarkTheme = isDarkTheme,
                                        isButton = true,
                                        cornerRadiusOverrideDp = 14.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(accentCyan.copy(alpha = 0.18f))
                                        .border(1.dp, accentCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                }
                            )
                            .clickable(onClick = onNavigateBack)
                            .padding(horizontal = 18.dp, vertical = 10.dp)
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
                                tint = accentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.nav_dashboard),
                                fontWeight = FontWeight.Bold,
                                color = accentCyan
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
            .padding(
                top = scaffoldPadding.calculateTopPadding() + 4.dp,
                bottom = scaffoldPadding.calculateBottomPadding()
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
            // 1. Top Tactical Action Strip (Back + Edit / Strike / Compare / Delete)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .then(
                            if (customGlassEnabled) {
                                Modifier.liquidGlassSurface(
                                    accentColor = accentCyan,
                                    isDarkTheme = isDarkTheme,
                                    isButton = true,
                                    cornerRadiusOverrideDp = 14.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isDarkTheme) Color(0x281E293B) else Color(0xECFFFFFF))
                                    .border(1.dp, accentCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            }
                        )
                        .clickable {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onNavigateBack()
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("striker_detail_back_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.nav_dashboard),
                        tint = accentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.nav_dashboard),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = accentCyan
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DetailTopActionCircle(
                        icon = Icons.Default.Bolt,
                        contentDescription = stringResource(R.string.nav_strike),
                        tint = accentAmber,
                        isDarkTheme = isDarkTheme,
                        testTag = "striker_detail_strike_btn",
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onNavigateToStrike(individual.id)
                        }
                    )
                    DetailTopActionCircle(
                        icon = Icons.AutoMirrored.Filled.CompareArrows,
                        contentDescription = stringResource(R.string.nav_compare),
                        tint = accentViolet,
                        isDarkTheme = isDarkTheme,
                        testTag = "striker_detail_compare_btn",
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onNavigateToCompare(individual.id)
                        }
                    )
                    DetailTopActionCircle(
                        icon = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.update_record),
                        tint = accentEmerald,
                        isDarkTheme = isDarkTheme,
                        testTag = "record_edit_btn_${individual.id}",
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            viewModel.openDataEntryForEdit(individual)
                        }
                    )
                    DetailTopActionCircle(
                        icon = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.delete),
                        tint = accentRose,
                        isDarkTheme = isDarkTheme,
                        testTag = "striker_detail_delete_btn",
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            showDeleteConfirmDialog = true
                        }
                    )
                }
            }

            // 2. Hero Striker Identity & Telemetry Banner (Compacts in Locations tab to keep map + list side-by-side)
            if (selectedSection == StrikerDetailTab.LOCATIONS) {
                DynamicAnimatedProfileCard(
                    status = status,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("striker_detail_hero_card"),
                    shape = RoundedCornerShape(16.dp),
                    darkTheme = isDarkTheme
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = individual.fullName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        StrikerStatusBadge(status = status, darkTheme = isDarkTheme)
                        GlassTypeBadge(type = individual.type, darkTheme = isDarkTheme)
                    }
                }
            } else {
                DynamicAnimatedProfileCard(
                    status = status,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("striker_detail_hero_card"),
                    shape = RoundedCornerShape(22.dp),
                    darkTheme = isDarkTheme
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = individual.fullName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PlusJakartaSans,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StrikerStatusBadge(status = status, darkTheme = isDarkTheme)
                                    GlassTypeBadge(type = individual.type, darkTheme = isDarkTheme)
                                }
                            }

                            // Last updated badge
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = when {
                                        isAr -> "آخر تحديث"
                                        isFr -> "Mise à jour"
                                        else -> "Updated"
                                    },
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formattedUpdatedAt,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = PlusJakartaSans,
                                    color = accentCyan
                                )
                            }
                        }

                        // Phone Number strip (Tap opens Quick Phone Sheet: Copy / Call / Inline Edit)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .then(
                                    if (customGlassEnabled) {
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
                                            .background(if (isDarkTheme) Color(0x201E293B) else Color(0x90F1F5F9))
                                            .border(
                                                1.dp,
                                                accentCyan.copy(alpha = if (individual.phoneNumber.isNotBlank()) 0.38f else 0.2f),
                                                RoundedCornerShape(12.dp)
                                            )
                                    }
                                )
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                    showQuickPhoneSheet = true
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("striker_detail_phone_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = stringResource(R.string.phone_number),
                                    tint = if (individual.phoneNumber.isNotBlank()) accentCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (individual.phoneNumber.isNotBlank()) {
                                        individual.phoneNumber
                                    } else when {
                                        isAr -> "لا يوجد رقم هاتف — اضغط لإضافته"
                                        isFr -> "Aucun numéro — appuyez pour ajouter"
                                        else -> "No phone linked — tap to add"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = if (individual.phoneNumber.isNotBlank()) FontWeight.Bold else FontWeight.Medium,
                                    color = if (individual.phoneNumber.isNotBlank()) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (individual.phoneNumber.isNotBlank()) Icons.Default.ContentCopy else Icons.Default.Edit,
                                contentDescription = null,
                                tint = accentCyan,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        // 3-Column Primary KPI Telemetry Strip (BOOST, Strikes, Total Score)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroKpiTile(
                                label = if (isAr) "BOOST" else "BOOST",
                                value = "${individual.boost}",
                                accent = accentEmerald,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                            HeroKpiTile(
                                label = when {
                                    isAr -> "الضربات"
                                    isFr -> "Strikes"
                                    else -> "Strikes"
                                },
                                value = "${individual.strikeCount}",
                                accent = accentAmber,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("record_strike_count_${individual.id}")
                            )
                            HeroKpiTile(
                                label = when {
                                    isAr -> "النتيجة"
                                    isFr -> "Score"
                                    else -> "Total Score"
                                },
                                value = "${individual.totalScore}",
                                accent = accentSky,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1.1f)
                            )
                        }
                    }
                }
            }

            // 3. Single-Row Segmented Dossier Switcher (Specs | Strikes | Locations)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (customGlassEnabled) {
                            Modifier.liquidGlassSurface(
                                accentColor = accentCyan,
                                isDarkTheme = isDarkTheme,
                                cornerRadiusOverrideDp = 16.dp
                            )
                        } else {
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isDarkTheme) Color(0x280B1324) else Color(0xE8F1F5F9))
                                .border(
                                    1.dp,
                                    if (isDarkTheme) Color(0x33FFFFFF) else Color(0x3094A3B8),
                                    RoundedCornerShape(16.dp)
                                )
                        }
                    )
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
                    val tabColor = when (tab) {
                        StrikerDetailTab.SPECS -> accentEmerald
                        StrikerDetailTab.STRIKES -> accentAmber
                        StrikerDetailTab.LOCATIONS -> accentViolet
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_section_tab_${tab.name.lowercase()}")
                            .minimumInteractiveComponentSize()
                            .then(
                                if (customGlassEnabled) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = tabColor,
                                        isDarkTheme = isDarkTheme,
                                        isButton = true,
                                        selected = isSelected,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 12.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) {
                                                tabColor.copy(alpha = if (isDarkTheme) 0.24f else 0.16f)
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .border(
                                            if (isSelected) 1.3.dp else 0.dp,
                                            if (isSelected) tabColor.copy(alpha = 0.75f) else Color.Transparent,
                                            RoundedCornerShape(12.dp)
                                        )
                                }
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
                                tint = if (isSelected) tabColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                fontFamily = PlusJakartaSans,
                                color = if (isSelected) tabColor else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4. SECTION 1: Physical Metrics, Dimensions & S/F/C Tactical Scores
            if (selectedSection == StrikerDetailTab.SPECS) {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_specs_panel_${individual.id}"),
                    shape = RoundedCornerShape(20.dp),
                    darkTheme = isDarkTheme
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
                            accent = accentEmerald,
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
                                accent = accentCyan,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                            DimensionTile(
                                label = stringResource(R.string.width),
                                value = "${individual.width}",
                                accent = accentViolet,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                            DimensionTile(
                                label = stringResource(R.string.size),
                                value = "${individual.size}",
                                accent = accentEmerald,
                                isDarkTheme = isDarkTheme,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Dtype Specification Banner (tap to edit dimensions & Dtype)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(accentViolet.copy(alpha = if (isDarkTheme) 0.14f else 0.08f))
                                .border(1.dp, accentViolet.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                    showQuickDimensionsSheet = true
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("striker_detail_dtype_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.dtype),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = individual.dType.ifBlank { "—" },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = accentViolet,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // S / C / F Bars (tap any row to edit tactical points directly)
                        LiquidGlassInnerPanel(
                            modifier = Modifier.fillMaxWidth(),
                            darkTheme = isDarkTheme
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
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = when {
                                            isAr -> "اضغط للتعديل المباشر"
                                            isFr -> "Appuyer pour éditer"
                                            else -> "Tap any score to edit"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentCyan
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
                                    accent = accentSky,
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
                                    accent = accentViolet,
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (customGlassEnabled) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = accentEmerald,
                                            isDarkTheme = isDarkTheme,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 12.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        accentEmerald.copy(alpha = if (isDarkTheme) 0.16f else 0.10f),
                                                        accentCyan.copy(alpha = if (isDarkTheme) 0.14f else 0.08f)
                                                    )
                                                )
                                            )
                                            .border(0.9.dp, accentEmerald.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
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
                                    Icon(
                                        imageVector = Icons.Default.Speed,
                                        contentDescription = null,
                                        tint = accentEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${individual.boost} × ${individual.strikeCount}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlusJakartaSans,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "= ${individual.totalScore}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PlusJakartaSans,
                                    color = accentAmber
                                )
                            }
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

                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_yearly_strikes_panel_${individual.id}"),
                    shape = RoundedCornerShape(20.dp),
                    darkTheme = isDarkTheme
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
                            accent = accentCyan,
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
                            LiquidGlassInnerPanel(
                                modifier = Modifier.fillMaxWidth(),
                                darkTheme = isDarkTheme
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
                                            .background(accentCyan.copy(alpha = 0.14f))
                                            .border(1.dp, accentCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarToday,
                                            contentDescription = null,
                                            tint = accentCyan,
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
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = when {
                                                isAr -> "أضف سنوات سابقة لمراجعة التوزيع السنوي وحساب النقاط التاريخية"
                                                isFr -> "Ajoutez des années antérieures pour suivre la répartition annuelle"
                                                else -> "Log prior years to review annual distribution and edit totals cleanly"
                                            },
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    accent = accentViolet,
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
                                    accent = accentCyan,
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
                                    accentCyan = accentCyan,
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
                                        accentCyan = accentCyan,
                                        accentEmerald = accentEmerald,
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
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onNavigateToStrikesLog(individual.id)
                        }
                        .testTag("btn_open_strikes_log_${individual.id}"),
                    shape = RoundedCornerShape(20.dp),
                    darkTheme = isDarkTheme
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            accentAmber.copy(alpha = 0.24f),
                                            accentCyan.copy(alpha = 0.16f)
                                        )
                                    )
                                )
                                .border(1.dp, accentAmber.copy(alpha = 0.55f), RoundedCornerShape(13.dp)),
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
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    isAr -> "أولى: $firstStrikesCount • روتيني: $routineStrikesCount • تاريخي: $historicalStrikesCount"
                                    isFr -> "Premier: $firstStrikesCount • Routinier: $routineStrikesCount • Hist.: $historicalStrikesCount"
                                    else -> "First: $firstStrikesCount • Routine: $routineStrikesCount • Historical: $historicalStrikesCount"
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(accentCyan.copy(alpha = if (isDarkTheme) 0.16f else 0.12f))
                                        .border(0.8.dp, accentCyan.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isAr -> "${personStrikeEvents.size} تسجيل"
                                            isFr -> "${personStrikeEvents.size} événements"
                                            else -> "${personStrikeEvents.size} events"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentCyan
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(accentEmerald.copy(alpha = if (isDarkTheme) 0.16f else 0.12f))
                                        .border(0.8.dp, accentEmerald.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isAr -> "${pinnedLocationEvents.size} مواقع"
                                            isFr -> "${pinnedLocationEvents.size} lieux"
                                            else -> "${pinnedLocationEvents.size} pinned"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentEmerald
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accentCyan.copy(alpha = if (isDarkTheme) 0.18f else 0.12f))
                                .border(1.dp, accentCyan.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = when {
                                    isAr -> "فتح سجل السترايكات"
                                    isFr -> "Ouvrir le journal"
                                    else -> "Open Strikes Log"
                                },
                                tint = accentCyan,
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

                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_first_strike_location_panel_${individual.id}"),
                    shape = RoundedCornerShape(20.dp),
                    darkTheme = isDarkTheme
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
                                        .clip(RoundedCornerShape(10.dp))
                                        .background((if (hasFirstLoc) accentAmber else accentCyan).copy(alpha = 0.16f))
                                        .border(
                                            1.dp,
                                            (if (hasFirstLoc) accentAmber else accentCyan).copy(alpha = 0.45f),
                                            RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = if (hasFirstLoc) accentAmber else accentCyan,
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
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .then(
                                        if (customGlassEnabled) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = accentViolet,
                                                isDarkTheme = isDarkTheme,
                                                isInnerPanel = true,
                                                cornerRadiusOverrideDp = 10.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(accentViolet.copy(alpha = if (isDarkTheme) 0.18f else 0.12f))
                                                .border(1.dp, accentViolet.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        }
                                    )
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                    .testTag("badge_geospatial_view_only_${individual.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = accentViolet,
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
                                    color = accentViolet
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
                                accentCyan = accentCyan,
                                accentViolet = accentViolet,
                                routineMagenta = routineMagenta,
                                onMapReady = { map -> readonlyMapRef = map }
                            )

                            // Active Point Quick-Step Bar (ONLY Prev / Next buttons below map switch locations)
                            if (focusedPoint != null) {
                                val activeColor = if (focusedPoint.isFirstStrike) accentAmber else routineMagenta
                                val coordsText = String.format(Locale.US, "%.4f, %.4f", focusedPoint.lat, focusedPoint.lng)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (customGlassEnabled) {
                                                Modifier.liquidGlassSurface(
                                                    accentColor = activeColor,
                                                    isDarkTheme = isDarkTheme,
                                                    isInnerPanel = true,
                                                    cornerRadiusOverrideDp = 12.dp
                                                )
                                            } else {
                                                Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(activeColor.copy(alpha = if (isDarkTheme) 0.14f else 0.09f))
                                                    .border(1.dp, activeColor.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                                color = MaterialTheme.colorScheme.onSurface,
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
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                                    .then(
                                                        if (customGlassEnabled) {
                                                            Modifier.liquidGlassSurface(
                                                                shape = CircleShape,
                                                                accentColor = activeColor,
                                                                isDarkTheme = isDarkTheme,
                                                                isButton = true,
                                                                isInnerPanel = true
                                                            )
                                                        } else {
                                                            Modifier
                                                                .clip(CircleShape)
                                                                .background(if (isDarkTheme) Color(0x28FFFFFF) else Color(0xFFE2E8F0))
                                                        }
                                                    )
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
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(48.dp)
                                                    .then(
                                                        if (customGlassEnabled) {
                                                            Modifier.liquidGlassSurface(
                                                                shape = CircleShape,
                                                                accentColor = activeColor,
                                                                isDarkTheme = isDarkTheme,
                                                                isButton = true,
                                                                isInnerPanel = true
                                                            )
                                                        } else {
                                                            Modifier
                                                                .clip(CircleShape)
                                                                .background(if (isDarkTheme) Color(0x28FFFFFF) else Color(0xFFE2E8F0))
                                                        }
                                                    )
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
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Empty State when no locations are pinned yet
                            LiquidGlassInnerPanel(
                                modifier = Modifier.fillMaxWidth(),
                                darkTheme = isDarkTheme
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
                                            .background(accentCyan.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MyLocation,
                                            contentDescription = null,
                                            tint = accentCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = when {
                                            isAr -> "لا توجد مواقع مسجلة — يمكن إضافة المواقع من سجل الضربات"
                                            isFr -> "Aucun lieu enregistré — ajoutez-en depuis le journal des strikes"
                                            else -> "No locations pinned yet — log locations from Strikes Log"
                                        },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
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

@Composable
private fun DetailTopActionCircle(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    isDarkTheme: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        shape = CircleShape,
                        accentColor = tint,
                        isDarkTheme = isDarkTheme,
                        isButton = true
                    )
                } else {
                    Modifier
                        .clip(CircleShape)
                        .background(tint.copy(alpha = if (isDarkTheme) 0.16f else 0.12f))
                        .border(1.dp, tint.copy(alpha = 0.5f), CircleShape)
                }
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun HeroKpiTile(
    label: String,
    value: String,
    accent: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    Column(
        modifier = modifier
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accent,
                        isDarkTheme = isDarkTheme,
                        isInnerPanel = true,
                        cornerRadiusOverrideDp = 14.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                }
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlusJakartaSans,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PlusJakartaSans,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeaderRow(
    icon: ImageVector,
    title: String,
    accent: Color,
    actionLabel: String,
    actionTestTag: String,
    isDarkTheme: Boolean,
    onActionClick: () -> Unit
) {
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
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
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = PlusJakartaSans,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .then(
                    if (customGlassEnabled) {
                        Modifier.liquidGlassSurface(
                            accentColor = accent,
                            isDarkTheme = isDarkTheme,
                            isButton = true,
                            isInnerPanel = true,
                            cornerRadiusOverrideDp = 10.dp
                        )
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = if (isDarkTheme) 0.18f else 0.12f))
                            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    }
                )
                .clickable(onClick = onActionClick)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag(actionTestTag),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = actionLabel,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = actionLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun DimensionTile(
    label: String,
    value: String,
    accent: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    Column(
        modifier = modifier
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accent,
                        isDarkTheme = isDarkTheme,
                        isInnerPanel = true,
                        cornerRadiusOverrideDp = 12.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDarkTheme) Color(0x1E1E293B) else Color(0x88F1F5F9))
                        .border(0.9.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                }
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = PlusJakartaSans,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = PlusJakartaSans,
            color = accent
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScoreBarRow(
    label: String,
    value: Double,
    maxScale: Double = 100.0,
    tagsRaw: String = "",
    accent: Color,
    isDarkTheme: Boolean,
    testTag: String? = null,
    onClick: (() -> Unit)? = null
) {
    val safeScale = maxScale.coerceAtLeast(1.0)
    val progress = if (value <= 0.0) 0f else (value / safeScale).toFloat().coerceIn(0.06f, 1f)
    val tagList = remember(tagsRaw) {
        tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onClick)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                } else {
                    Modifier
                }
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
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
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PlusJakartaSans,
                    color = accent
                )
                if (onClick != null) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.75f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Text(
                text = Individual.formatNumber(value),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = PlusJakartaSans,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(if (isDarkTheme) Color(0x22FFFFFF) else Color(0xFFE2E8F0))
        ) {
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(accent.copy(alpha = 0.72f), accent)
                            )
                        )
                )
            }
        }
        if (tagList.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tagList.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                            .border(0.6.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = tag,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoricalAnnualTrendChart(
    yearlyData: List<Pair<Int, Int>>,
    accentCyan: Color,
    accentAmber: Color,
    isDarkTheme: Boolean,
    isAr: Boolean
) {
    if (yearlyData.isEmpty()) return
    val maxVal = (yearlyData.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accentCyan,
                        isDarkTheme = isDarkTheme,
                        isInnerPanel = true,
                        cornerRadiusOverrideDp = 14.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDarkTheme) Color(0x1C1E293B) else Color(0xFFF1F5F9))
                        .border(0.9.dp, accentCyan.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                }
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (isAr) "المنحنى السنوي للضربات" else "Annual Strike Trajectory",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            val count = yearlyData.size
            val barSlot = size.width / count.coerceAtLeast(1)
            val barW = (barSlot * 0.56f).coerceIn(10.dp.toPx(), 28.dp.toPx())
            yearlyData.forEachIndexed { idx, (_, value) ->
                val frac = (value.toFloat() / maxVal.toFloat()).coerceIn(0.12f, 1f)
                val barH = size.height * frac
                val left = idx * barSlot + (barSlot - barW) / 2f
                val isPeak = value == maxVal
                drawRoundRect(
                    color = if (isPeak) accentAmber else accentCyan.copy(alpha = 0.78f),
                    topLeft = Offset(left, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            yearlyData.forEach { (yr, _) ->
                Text(
                    text = yr.toString().takeLast(2).let { "'$it" },
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HistoricalStatMiniTile(
    label: String,
    value: String,
    subValue: String,
    accent: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    Column(
        modifier = modifier
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accent,
                        isDarkTheme = isDarkTheme,
                        isInnerPanel = true,
                        cornerRadiusOverrideDp = 12.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = if (isDarkTheme) 0.14f else 0.09f))
                        .border(0.9.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
                }
            )
            .padding(horizontal = 9.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlusJakartaSans,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PlusJakartaSans,
            color = accent,
            maxLines = 1
        )
        if (subValue.isNotBlank()) {
            Text(
                text = subValue,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = PlusJakartaSans,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistoricalYearLedgerRow(
    year: Int,
    count: Int,
    maxCount: Int,
    sharePct: Int,
    pointsContribution: Double,
    isPeakYear: Boolean,
    individualId: Long,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    accentCyan: Color,
    accentEmerald: Color,
    accentAmber: Color,
    accentRose: Color,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onOpenEditor: () -> Unit
) {
    val barColor = if (isPeakYear) accentAmber else accentCyan
    val barEndColor = if (isPeakYear) accentRose else accentEmerald
    val progress = (count.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f)
    val strikesLabel = when {
        isAr -> if (count <= 10) "ضربات" else "ضربة"
        isFr -> if (count == 1) "strike" else "strikes"
        else -> if (count == 1) "strike" else "strikes"
    }
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hist_year_ledger_row_${individualId}_$year")
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = barColor,
                        isDarkTheme = isDarkTheme,
                        isInnerPanel = true,
                        cornerRadiusOverrideDp = 14.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDarkTheme) Color(0x201E293B) else Color(0xFFF1F5F9))
                        .border(
                            1.dp,
                            barColor.copy(alpha = if (isPeakYear) 0.55f else 0.34f),
                            RoundedCornerShape(14.dp)
                        )
                }
            )
            .clickable(onClick = onOpenEditor)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Year Pill Box
        Column(
            modifier = Modifier
                .width(58.dp)
                .then(
                    if (customGlassEnabled) {
                        Modifier.liquidGlassSurface(
                            accentColor = barColor,
                            isDarkTheme = isDarkTheme,
                            isInnerPanel = true,
                            cornerRadiusOverrideDp = 11.dp
                        )
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(barColor.copy(alpha = if (isDarkTheme) 0.20f else 0.14f))
                            .border(1.dp, barColor.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                    }
                )
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "$year",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PlusJakartaSans,
                color = barColor
            )
            Text(
                text = "$sharePct%",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Center Metrics + Proportional Intensity Bar
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$count",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PlusJakartaSans,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strikesLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "+$pointsContribution ${if (isAr) "نقطة" else "pts"}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = accentEmerald
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (isDarkTheme) Color(0x22FFFFFF) else Color(0xFFE2E8F0))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(barColor, barEndColor)))
                )
            }
        }

        // Borderless Quick-Adjust - / + Icons (NO surrounding circles or boxes; confirmation required on tap)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .testTag("inline_dec_hist_year_${individualId}_$year")
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onDecrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = if (isAr) "إنقاص ضربة لسنة $year" else "Decrease $year",
                    tint = accentRose,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .testTag("inline_inc_hist_year_${individualId}_$year")
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onIncrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (isAr) "زيادة ضربة لسنة $year" else "Increase $year",
                    tint = accentEmerald,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ReadOnlyPersonLocationsMap(
    individualId: Long,
    points: List<MappedStrikePoint>,
    focusedPointKey: String?,
    focusFlashNonce: Int,
    zoomLevel: Double,
    onZoomLevelChange: (Double) -> Unit,
    mapHeight: Dp = 240.dp,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    accentCyan: Color,
    accentViolet: Color,
    routineMagenta: Color,
    onMapReady: (MapLibreMap) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapTheme = if (isDarkTheme) MapVisualTheme.OBSIDIAN_DARK else MapVisualTheme.CLASSIC_LIGHT
    val latestPoints by rememberUpdatedState(points)
    val latestFocusedKey by rememberUpdatedState(focusedPointKey)
    val latestZoom by rememberUpdatedState(zoomLevel)
    var mapLibreRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var hasInitialCentered by remember(individualId) { mutableStateOf(false) }
    var projectionTick by remember { mutableIntStateOf(0) }
    var mapSizePx by remember { mutableStateOf(IntSize.Zero) }

    val panelBg = if (isDarkTheme) Color(0xD80B1324) else Color(0xEEFFFFFF)
    val textPrimary = if (isDarkTheme) Color(0xFFF8FAFC) else DayTextPrimary
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    val firstStrikeDotColor = if (isDarkTheme) NeonAmber else DayOrange

    // Luxury multi-stage arrival flash repeating every 2 seconds on the selected pin
    // (key resets immediately on point switch while infinite transition keeps Robolectric idle-safe)
    val cyclePhase = key(focusedPointKey, focusFlashNonce) {
        val infiniteBeaconTransition = rememberInfiniteTransition(label = "dossier_location_beacon")
        val phase by infiniteBeaconTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dossier_beacon_2s_cycle"
        )
        phase
    }
    val flashProgress = if (focusedPointKey != null && cyclePhase < 0.60f) {
        FastOutSlowInEasing.transform((cyclePhase / 0.60f).coerceIn(0f, 1f))
    } else {
        0f
    }
    val breathingPhase = cyclePhase
    val activeCorePop = if (flashProgress in 0.001f..0.999f) {
        1f + 0.48f * kotlin.math.sin((flashProgress * Math.PI)).toFloat()
    } else {
        1f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(mapHeight)
            .onSizeChanged { mapSizePx = it }
            .clip(RoundedCornerShape(18.dp))
            .border(1.1.dp, accentCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clipToBounds()
            .testTag("geospatial_readonly_map_$individualId")
    ) {
        if (!isRobolectricRuntime()) {
            LaunchedEffect(mapLibreRef, points, mapTheme) {
                val map = mapLibreRef ?: return@LaunchedEffect
                map.getStyle { style ->
                    MapStyleHelper.applyPickerPersonLocations(style, mapTheme, points)
                    projectionTick++
                }
                if (!hasInitialCentered && points.isNotEmpty()) {
                    val anchor = points.firstOrNull { it.key == focusedPointKey } ?: points.first()
                    hasInitialCentered = true
                    MapStyleHelper.animateCameraTo(
                        mapLibreMap = map,
                        lat = anchor.lat,
                        lng = anchor.lng,
                        zoom = latestZoom.coerceIn(3.5, 19.0),
                        durationMs = 450
                    )
                }
            }

            val isDestroyed = remember(individualId) { AtomicBoolean(false) }
            val mapView = remember(individualId) {
                MapStyleHelper.createHighPrecisionMapView(context).apply {
                    isClickable = false
                    isFocusable = false
                    // Block MapLibre native pan/pinch/tilt; vertical-drag zoom is handled by Compose overlay centered on focusedPoint
                    setOnTouchListener { _, _ -> true }
                    onCreate(null)
                    getMapAsync { map ->
                        if (isDestroyed.get()) return@getMapAsync
                        mapLibreRef = map
                        onMapReady(map)
                        MapStyleHelper.configureHighPrecisionMap(map, context)
                        map.uiSettings.apply {
                            isScrollGesturesEnabled = false
                            isZoomGesturesEnabled = false
                            isRotateGesturesEnabled = false
                            isTiltGesturesEnabled = false
                            isDoubleTapGesturesEnabled = false
                            isQuickZoomGesturesEnabled = false
                        }
                        val anchor = latestPoints.firstOrNull { it.key == latestFocusedKey } ?: latestPoints.firstOrNull()
                        if (anchor != null) {
                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(anchor.lat, anchor.lng))
                                .zoom(latestZoom.coerceIn(3.5, 19.0))
                                .build()
                        }

                        val syncStyle: (Style) -> Unit = { style ->
                            if (!isDestroyed.get()) {
                                MapStyleHelper.applyGoogleGradeStyling(
                                    style = style,
                                    theme = mapTheme,
                                    show3dBuildings = false,
                                    displayMode = HeatmapDisplayMode.CLUSTER_PINS,
                                    individuals = emptyList()
                                )
                                MapStyleHelper.applyPickerPersonLocations(
                                    style = style,
                                    theme = mapTheme,
                                    personLocations = latestPoints
                                )
                                projectionTick++
                            }
                        }

                        this@apply.addOnDidFinishLoadingStyleListener {
                            if (isDestroyed.get()) return@addOnDidFinishLoadingStyleListener
                            map.getStyle { style -> syncStyle(style) }
                        }

                        map.setStyle(Style.Builder().fromUri(MapStyleHelper.OPEN_FREE_MAP_LIBERTY_STYLE_URI)) { style ->
                            if (isDestroyed.get()) return@setStyle
                            syncStyle(style)
                            if (!hasInitialCentered && latestPoints.isNotEmpty()) {
                                val targetAnchor = latestPoints.firstOrNull { it.key == latestFocusedKey }
                                    ?: latestPoints.first()
                                this@apply.post {
                                    if (isDestroyed.get()) return@post
                                    hasInitialCentered = true
                                    MapStyleHelper.animateCameraTo(
                                        mapLibreMap = map,
                                        lat = targetAnchor.lat,
                                        lng = targetAnchor.lng,
                                        zoom = latestZoom.coerceIn(3.5, 19.0),
                                        durationMs = 450
                                    )
                                }
                            }
                        }

                        map.addOnCameraMoveListener {
                            if (!isDestroyed.get()) projectionTick++
                        }
                        map.addOnCameraIdleListener {
                            if (!isDestroyed.get()) projectionTick++
                        }
                    }
                }
            }

            DisposableEffect(lifecycleOwner, mapView) {
                val observer = LifecycleEventObserver { _, event ->
                    if (isDestroyed.get()) return@LifecycleEventObserver
                    when (event) {
                        Lifecycle.Event.ON_START -> runCatching { mapView.onStart() }
                            .onFailure { Log.w("StrikerDetailMap", "mapView.onStart failed", it) }
                        Lifecycle.Event.ON_RESUME -> runCatching { mapView.onResume() }
                            .onFailure { Log.w("StrikerDetailMap", "mapView.onResume failed", it) }
                        Lifecycle.Event.ON_PAUSE -> runCatching { mapView.onPause() }
                            .onFailure { Log.w("StrikerDetailMap", "mapView.onPause failed", it) }
                        Lifecycle.Event.ON_STOP -> runCatching { mapView.onStop() }
                            .onFailure { Log.w("StrikerDetailMap", "mapView.onStop failed", it) }
                        else -> Unit
                    }
                }
                if (!isDestroyed.get() && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    runCatching { mapView.onStart() }
                }
                if (!isDestroyed.get() && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    runCatching { mapView.onResume() }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    isDestroyed.set(true)
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    runCatching { mapLibreRef?.cancelTransitions() }
                    mapLibreRef = null
                    runCatching { (mapView.parent as? ViewGroup)?.removeView(mapView) }
                    runCatching { mapView.onPause() }
                    runCatching { mapView.onStop() }
                    runCatching { mapView.onDestroy() }
                }
            }

            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize(),
                onRelease = { view ->
                    runCatching { (view.parent as? ViewGroup)?.removeView(view) }
                }
            )

            // Read-Only Screen-Projected Pins + Luxury Focus Flash Beacon (non-tappable; controlled solely by Prev/Next buttons below)
            val tick = projectionTick
            val liveMap = mapLibreRef
            if (!isDestroyed.get() && liveMap != null && mapSizePx.width > 0 && mapSizePx.height > 0 && tick >= 0) {
                val density = LocalDensity.current
                val halfDotPx = with(density) { 24.dp.toPx() }
                points.forEach { pt ->
                    val screenPt = try {
                        liveMap.projection.toScreenLocation(LatLng(pt.lat, pt.lng))
                    } catch (t: Throwable) {
                        Log.d("StrikerDetailMap", "Projection unavailable", t)
                        null
                    }
                    if (screenPt != null &&
                        screenPt.x.isFinite() &&
                        screenPt.y.isFinite() &&
                        screenPt.x >= -48f &&
                        screenPt.x <= mapSizePx.width + 48f &&
                        screenPt.y >= -48f &&
                        screenPt.y <= mapSizePx.height + 48f
                    ) {
                        val isFocused = focusedPointKey == pt.key
                        val dotColor = if (pt.isFirstStrike) firstStrikeDotColor else routineMagenta
                        val secondaryFlashAccent = if (pt.isFirstStrike) accentCyan else accentViolet
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (screenPt.x - halfDotPx).roundToInt(),
                                        (screenPt.y - halfDotPx).roundToInt()
                                    )
                                }
                                .size(48.dp)
                                .testTag("readonly_map_dot_${pt.key}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isFocused) {
                                LuxuryLocationFlashBeacon(
                                    primaryColor = dotColor,
                                    secondaryAccent = secondaryFlashAccent,
                                    flashProgress = flashProgress,
                                    breathingPhase = breathingPhase,
                                    modifier = Modifier
                                        .requiredSize(116.dp)
                                        .testTag("readonly_map_focus_flash_${pt.key}")
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(dotColor.copy(alpha = 0.18f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size((if (isFocused) 11.dp * activeCorePop else 9.dp))
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(1.5.dp, Color.White, CircleShape)
                            )
                        }
                    }
                }
            }
        } else {
            // Read-Only Tactical Grid Canvas for Robolectric JVM environment (selected point always centered)
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val canvasMaxW = maxWidth
                val canvasMaxH = maxHeight
                val zoomScale = 2.0.pow((zoomLevel - 14.8).coerceIn(-4.0, 4.0)).toFloat()
                val focusedPt = points.firstOrNull { it.key == focusedPointKey } ?: points.firstOrNull()

                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(if (isDarkTheme) Color(0xFF0F172A) else Color(0xFFF8F9FA))
                    val step = (44.dp.toPx() * zoomScale).coerceIn(18.dp.toPx(), 110.dp.toPx())
                    val gridColor = if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    var dx = 0f
                    while (dx < size.width / 2f + step) {
                        drawLine(gridColor, Offset(cx + dx, 0f), Offset(cx + dx, size.height), strokeWidth = 1f)
                        if (dx > 0f) {
                            drawLine(gridColor, Offset(cx - dx, 0f), Offset(cx - dx, size.height), strokeWidth = 1f)
                        }
                        dx += step
                    }
                    var dy = 0f
                    while (dy < size.height / 2f + step) {
                        drawLine(gridColor, Offset(0f, cy + dy), Offset(size.width, cy + dy), strokeWidth = 1f)
                        if (dy > 0f) {
                            drawLine(gridColor, Offset(0f, cy - dy), Offset(size.width, cy - dy), strokeWidth = 1f)
                        }
                        dy += step
                    }
                }

                points.forEachIndexed { idx, pt ->
                    val isFocused = focusedPointKey == pt.key
                    val dotColor = if (pt.isFirstStrike) firstStrikeDotColor else routineMagenta
                    val secondaryFlashAccent = if (pt.isFirstStrike) accentCyan else accentViolet

                    val rawCenterX = if (isFocused || focusedPt == null) {
                        canvasMaxW / 2f
                    } else {
                        val dLng = (pt.lng - focusedPt.lng).toFloat()
                        val offsetX = if (kotlin.math.abs(dLng) > 0.0001f) {
                            (dLng * 7500f * zoomScale).dp
                        } else {
                            (((idx + 1) * 58) * zoomScale).dp
                        }
                        (canvasMaxW / 2f + offsetX).coerceIn(28.dp, (canvasMaxW - 28.dp).coerceAtLeast(28.dp))
                    }
                    val rawCenterY = if (isFocused || focusedPt == null) {
                        canvasMaxH / 2f
                    } else {
                        val dLat = (focusedPt.lat - pt.lat).toFloat()
                        val offsetY = if (kotlin.math.abs(dLat) > 0.0001f) {
                            (dLat * 7500f * zoomScale).dp
                        } else {
                            (((idx + 1) * 42) * zoomScale).dp
                        }
                        (canvasMaxH / 2f + offsetY).coerceIn(58.dp, (canvasMaxH - 42.dp).coerceAtLeast(58.dp))
                    }

                    Box(
                        modifier = Modifier
                            .offset(
                                x = rawCenterX - 24.dp,
                                y = rawCenterY - 24.dp
                            )
                            .size(48.dp)
                            .testTag("readonly_map_dot_${pt.key}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isFocused) {
                            LuxuryLocationFlashBeacon(
                                primaryColor = dotColor,
                                secondaryAccent = secondaryFlashAccent,
                                flashProgress = flashProgress,
                                breathingPhase = breathingPhase,
                                modifier = Modifier
                                    .requiredSize(116.dp)
                                    .testTag("readonly_map_focus_flash_${pt.key}")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(if (isFocused) 13.dp * activeCorePop else 10.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(1.4.dp, Color.White, CircleShape)
                        )
                    }
                }
            }
        }

        // Compose Vertical-Drag Zoom Gesture Overlay:
        // Drag UP -> Zoom In, Drag DOWN -> Zoom Out, ALWAYS locked onto the selected point in center.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("geospatial_zoom_gesture_surface")
                .pointerInput(individualId) {
                    var activeDragZoom = latestZoom
                    detectVerticalDragGestures(
                        onDragStart = {
                            val liveMap = mapLibreRef
                            val liveZoom = liveMap?.cameraPosition?.zoom?.takeIf { it.isFinite() } ?: latestZoom
                            activeDragZoom = liveZoom.coerceIn(3.5, 19.0)
                            onZoomLevelChange(activeDragZoom)
                            val targetPt = latestPoints.firstOrNull { it.key == latestFocusedKey }
                                ?: latestPoints.firstOrNull()
                            if (liveMap != null && targetPt != null) {
                                liveMap.moveCamera(
                                    CameraUpdateFactory.newCameraPosition(
                                        CameraPosition.Builder()
                                            .target(LatLng(targetPt.lat, targetPt.lng))
                                            .zoom(activeDragZoom)
                                            .bearing(0.0)
                                            .tilt(0.0)
                                            .build()
                                    )
                                )
                                projectionTick++
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val dragDp = dragAmount / density
                            // Negative dragAmount (dragging UP) zooms IN; positive dragAmount (dragging DOWN) zooms OUT
                            activeDragZoom = (activeDragZoom - dragDp * 0.022).coerceIn(3.5, 19.0)
                            onZoomLevelChange(activeDragZoom)
                            val targetPt = latestPoints.firstOrNull { it.key == latestFocusedKey }
                                ?: latestPoints.firstOrNull()
                            val liveMap = mapLibreRef
                            if (liveMap != null && targetPt != null) {
                                liveMap.moveCamera(
                                    CameraUpdateFactory.newCameraPosition(
                                        CameraPosition.Builder()
                                            .target(LatLng(targetPt.lat, targetPt.lng))
                                            .zoom(activeDragZoom)
                                            .bearing(0.0)
                                            .tilt(0.0)
                                            .build()
                                    )
                                )
                                projectionTick++
                            }
                        }
                    )
                }
        )

        // Top Overlay Controls: Fit All Points & Read-Only Indicator
        if (points.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .then(
                        if (customGlassEnabled) {
                            Modifier.liquidGlassSurface(
                                shape = CircleShape,
                                accentColor = accentCyan,
                                isDarkTheme = isDarkTheme,
                                isButton = true
                            )
                        } else {
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(panelBg)
                                .border(1.dp, accentCyan.copy(alpha = 0.5f), RoundedCornerShape(50))
                        }
                    )
                    .clickable {
                        mapLibreRef?.let { map ->
                            MapStyleHelper.fitCameraToPoints(
                                mapLibreMap = map,
                                points = points,
                                paddingPx = 90,
                                singlePointZoom = 14.8,
                                durationMs = 500
                            )
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("geospatial_fit_all_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(firstStrikeDotColor)
                )
                Text(
                    text = when {
                        isAr -> "${points.size} نقاط • عرض الكل"
                        isFr -> "${points.size} pts • Tout voir"
                        else -> "${points.size} Pins • Fit All"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = textPrimary,
                    maxLines = 1
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .then(
                    if (customGlassEnabled) {
                        Modifier.liquidGlassSurface(
                            shape = CircleShape,
                            accentColor = accentViolet,
                            isDarkTheme = isDarkTheme,
                            isInnerPanel = true
                        )
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(panelBg)
                            .border(1.dp, accentViolet.copy(alpha = 0.5f), RoundedCornerShape(50))
                    }
                )
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Visibility,
                contentDescription = null,
                tint = accentViolet,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = when {
                    isAr -> "خريطة عرض فقط"
                    isFr -> "Carte lecture seule"
                    else -> "Read-Only Map"
                },
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = accentViolet
            )
        }

        // Bottom-Left Zoom Level & Vertical Drag Hint Badge
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .then(
                    if (customGlassEnabled) {
                        Modifier.liquidGlassSurface(
                            shape = CircleShape,
                            accentColor = accentCyan,
                            isDarkTheme = isDarkTheme,
                            isInnerPanel = true
                        )
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(panelBg)
                            .border(1.dp, accentCyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                    }
                )
                .padding(horizontal = 9.dp, vertical = 5.dp)
                .testTag("geospatial_zoom_badge_$individualId"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SwapVert,
                contentDescription = null,
                tint = accentCyan,
                modifier = Modifier.size(13.dp)
            )
            val zoomLabel = String.format(Locale.US, "%.1fx", zoomLevel)
            Text(
                text = when {
                    isAr -> "$zoomLabel • اسحب ↑↓ للتقريب/التبعيد"
                    isFr -> "$zoomLabel • Glisser ↑↓ zoom"
                    else -> "$zoomLabel • Drag ↑↓ zoom"
                },
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LuxuryLocationFlashBeacon(
    primaryColor: Color,
    secondaryAccent: Color,
    flashProgress: Float,
    breathingPhase: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (size.minDimension < 2f) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension * 0.48f

        // 1. Subtle continuous luxury beacon halo on the currently active pin
        val idleRadius = 9.dp.toPx() + breathingPhase * 5.5.dp.toPx()
        val idleAlpha = (0.38f - breathingPhase * 0.24f).coerceIn(0.10f, 0.40f)
        val haloRadius = (idleRadius + 5.dp.toPx()).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = idleAlpha),
                    secondaryAccent.copy(alpha = idleAlpha * 0.45f),
                    Color.Transparent
                ),
                center = center,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = center
        )
        drawCircle(
            color = primaryColor.copy(alpha = (idleAlpha + 0.18f).coerceIn(0f, 0.75f)),
            radius = idleRadius,
            center = center,
            style = Stroke(width = 1.4.dp.toPx())
        )

        // 2. Multi-stage luxury arrival flash shockwave when switching locations
        if (flashProgress in 0.001f..0.999f) {
            val bellPeak = kotlin.math.sin((flashProgress.coerceIn(0f, 1f) * Math.PI)).toFloat()

            // A) Volumetric radial flash bloom
            val bloomRadius = (10.dp.toPx() + maxR * 0.80f * flashProgress).coerceAtLeast(1f)
            val bloomAlpha = (bellPeak * 0.68f).coerceIn(0f, 0.72f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = bloomAlpha),
                        primaryColor.copy(alpha = bloomAlpha * 0.75f),
                        secondaryAccent.copy(alpha = bloomAlpha * 0.28f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = bloomRadius
                ),
                radius = bloomRadius,
                center = center
            )

            // B) Primary expanding neon/gold shockwave ring
            val wave1Radius = 6.dp.toPx() + (maxR - 6.dp.toPx()) * flashProgress
            val wave1Alpha = ((1f - flashProgress) * 0.94f).coerceIn(0f, 1f)
            drawCircle(
                color = primaryColor.copy(alpha = wave1Alpha),
                radius = wave1Radius,
                center = center,
                style = Stroke(
                    width = (3.4.dp.toPx() * (1f - flashProgress * 0.76f)).coerceAtLeast(0.7.dp.toPx())
                )
            )

            // C) Delayed prismatic inner shimmer ring
            val wave2T = ((flashProgress - 0.18f) / 0.82f).coerceIn(0f, 1f)
            if (wave2T > 0.001f) {
                val wave2Radius = 5.dp.toPx() + (maxR * 0.74f - 5.dp.toPx()) * wave2T
                val wave2Alpha = ((1f - wave2T) * 0.86f).coerceIn(0f, 1f)
                drawCircle(
                    color = Color.White.copy(alpha = wave2Alpha * 0.88f),
                    radius = wave2Radius,
                    center = center,
                    style = Stroke(
                        width = (2.2.dp.toPx() * (1f - wave2T * 0.65f)).coerceAtLeast(0.6.dp.toPx())
                    )
                )
            }

            // D) 4-point starlight + diagonal diamond flare at peak
            val rayLength = 22.dp.toPx() * bellPeak
            val rayAlpha = (bellPeak * 0.90f).coerceIn(0f, 1f)
            if (rayLength > 2f) {
                val mainStroke = 2.0.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = rayAlpha),
                    start = Offset(center.x - rayLength, center.y),
                    end = Offset(center.x + rayLength, center.y),
                    strokeWidth = mainStroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = rayAlpha),
                    start = Offset(center.x, center.y - rayLength),
                    end = Offset(center.x, center.y + rayLength),
                    strokeWidth = mainStroke,
                    cap = StrokeCap.Round
                )
                val diagLength = rayLength * 0.56f
                drawLine(
                    color = primaryColor.copy(alpha = rayAlpha * 0.85f),
                    start = Offset(center.x - diagLength, center.y - diagLength),
                    end = Offset(center.x + diagLength, center.y + diagLength),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = primaryColor.copy(alpha = rayAlpha * 0.85f),
                    start = Offset(center.x + diagLength, center.y - diagLength),
                    end = Offset(center.x - diagLength, center.y + diagLength),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}


