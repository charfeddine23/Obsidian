package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.TaskPools
import com.example.ui.components.FlameVisualStage
import com.example.ui.components.RoadmapBiome
import com.example.ui.components.biomePrimaryAccent
import com.example.ui.components.biomeSecondaryAccent
import com.example.ui.components.blendBiomeColor
import com.example.ui.components.getFlameColors
import com.example.ui.components.getFlameStage
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.roadmapBiomeStateForStation
import com.example.ui.map.MapStyleHelper
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.DayTextSecondary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: IndividualViewModel,
    onOpenHeatmap: () -> Unit,
    onOpenFlame: () -> Unit = {},
    onLongPressFlame: () -> Unit = {},
    onOpenDeviations: () -> Unit = {},
    onOpenComparison: () -> Unit = {},
    onOpenRecords: () -> Unit,
    onOpenAddStrike: () -> Unit,
    onOpenRoadmap: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val context = LocalContext.current
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val flameScore by viewModel.flameScore.collectAsStateWithLifecycle()
    val totalXp by viewModel.totalXp.collectAsStateWithLifecycle()
    val allIndividuals by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val allStrikeEvents by viewModel.allStrikeEvents.collectAsStateWithLifecycle()
    val allTimeStrikesCount by viewModel.allTimeStrikesCount.collectAsStateWithLifecycle()
    val personA by viewModel.personA.collectAsStateWithLifecycle()
    val personB by viewModel.personB.collectAsStateWithLifecycle()

    val totalAllTimeStrikes = maxOf(allTimeStrikesCount, allIndividuals.sumOf { it.strikeCount })
    val mappedPointsCount = remember(allIndividuals, allStrikeEvents) {
        MapStyleHelper.collectAllMappedPoints(allIndividuals, allStrikeEvents).size
    }

    val stageProgress = remember(totalXp) { RoadmapManager.getStageProgress(totalXp) }
    val totalStations = TaskPools.TOTAL_STATIONS_COUNT
    val safeStation = stageProgress.unlockedStationId.coerceIn(0, totalStations)
    val biomeState = remember(safeStation) {
        roadmapBiomeStateForStation(safeStation.toFloat().coerceAtLeast(1f))
    }
    val animatedProgress by animateFloatAsState(
        targetValue = stageProgress.progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "home_roadmap_xp_progress"
    )

    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }
    val safeXp = totalXp.coerceAtLeast(0L)
    val xpFormatted = remember(safeXp) { nf.format(safeXp) }
    val stageXpFormatted = remember(stageProgress) { nf.format(stageProgress.currentStageXp) }
    val stageReqFormatted = remember(stageProgress) { nf.format(stageProgress.nextStageRequiredXp) }
    val safeFlameScore = if (flameScore.isFinite()) flameScore.coerceAtLeast(0.0) else 0.0
    val flameFormatted = remember(safeFlameScore) { nf.format(safeFlameScore.toLong()) }

    val biomePrimary = biomePrimaryAccent(biomeState, isDarkTheme)
    val biomeSecondary = biomeSecondaryAccent(biomeState, isDarkTheme)
    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val emeraldAccent = if (isDarkTheme) NeonEmerald else DayEmerald
    val violetAccent = if (isDarkTheme) NeonViolet else DayPurple
    val amberAccent = if (isDarkTheme) NeonAmber else DayOrange
    val roseAccent = if (isDarkTheme) NeonRose else DayRose

    val titleColor = if (isDarkTheme) Color.White else DayTextPrimary
    val secondaryColor = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary

    val biomeIcon = when (biomeState.dominantBiome) {
        RoadmapBiome.GLACIAL -> Icons.Default.AcUnit
        RoadmapBiome.ROCKY -> Icons.Default.Landscape
        RoadmapBiome.FOREST -> Icons.Default.Park
        RoadmapBiome.VOLCANIC -> Icons.Default.LocalFireDepartment
    }
    val biomeName = when (biomeState.dominantBiome) {
        RoadmapBiome.GLACIAL -> when {
            isAr -> "القمم الجليدية"
            isFr -> "Sommets Glaciaux"
            else -> "Glacial Peaks"
        }
        RoadmapBiome.ROCKY -> when {
            isAr -> "المرتفعات الصخرية"
            isFr -> "Crêtes Rocheuses"
            else -> "Rocky Ridge"
        }
        RoadmapBiome.FOREST -> when {
            isAr -> "الغابة الكثيفة"
            isFr -> "Forêt Dense"
            else -> "Emerald Forest"
        }
        RoadmapBiome.VOLCANIC -> when {
            isAr -> "القلب البركاني"
            isFr -> "Cœur Volcanique"
            else -> "Volcanic Core"
        }
    }

    val scaffoldPadding = LocalScaffoldContentPadding.current
    val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 10.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. HERO CORE DUO: Flame Streak + DNA Deviations (Fast GPU-friendly Command Cards)
            item(key = "hero_core_duo") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_flame_dna_row"),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlameHeroTile(
                        flameScore = safeFlameScore,
                        flameFormatted = flameFormatted,
                        isAr = isAr,
                        isFr = isFr,
                        isDarkTheme = isDarkTheme,
                        useCustomGlass = useCustomGlass,
                        isHapticEnabled = isHapticEnabled,
                        titleColor = titleColor,
                        secondaryColor = secondaryColor,
                        onOpenFlame = onOpenFlame,
                        onLongPressFlame = onLongPressFlame,
                        modifier = Modifier.weight(1f)
                    )

                    DnaHeroTile(
                        cyanAccent = cyanAccent,
                        violetAccent = violetAccent,
                        isAr = isAr,
                        isFr = isFr,
                        isDarkTheme = isDarkTheme,
                        useCustomGlass = useCustomGlass,
                        isHapticEnabled = isHapticEnabled,
                        titleColor = titleColor,
                        secondaryColor = secondaryColor,
                        onOpenDeviations = onOpenDeviations,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. ROADMAP PROGRESSION DECK
            item(key = "roadmap_deck") {
                val roadmapBg = remember(isDarkTheme, biomeState) {
                    if (isDarkTheme) {
                        val top = blendBiomeColor(
                            Color(0xEA0B1F35),
                            Color(0xEA22181F),
                            Color(0xEA092218),
                            Color(0xEA2B0D09),
                            biomeState
                        )
                        val bot = blendBiomeColor(
                            Color(0xE0061221),
                            Color(0xE0130E14),
                            Color(0xE005140E),
                            Color(0xE0170705),
                            biomeState
                        )
                        Brush.verticalGradient(listOf(top, bot))
                    } else {
                        val bot = blendBiomeColor(
                            Color(0xF5DBEAFE),
                            Color(0xF5F3E8D8),
                            Color(0xF5DCFCE7),
                            Color(0xF5FFE4D6),
                            biomeState
                        )
                        Brush.verticalGradient(listOf(Color(0xFCFFFFFF), bot))
                    }
                }

                HomeCommandSurface(
                    accentPrimary = biomePrimary,
                    accentSecondary = biomeSecondary,
                    standardBackground = roadmapBg,
                    isDarkTheme = isDarkTheme,
                    useCustomGlass = useCustomGlass,
                    glowCenterFraction = Offset(0.88f, 0.22f),
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onOpenRoadmap()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_roadmap_level_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HomeIconBadge(
                                    icon = biomeIcon,
                                    accent = biomePrimary,
                                    isDarkTheme = isDarkTheme,
                                    size = 44.dp,
                                    isCircular = true
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = when {
                                            isAr -> "مستوى الـ Roadmap"
                                            isFr -> "Niveau Roadmap"
                                            else -> "Roadmap Level"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = secondaryColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "LVL $safeStation / $totalStations",
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = PlusJakartaSans,
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("home_roadmap_level_badge")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(biomePrimary.copy(alpha = if (isDarkTheme) 0.18f else 0.13f))
                                    .border(1.dp, biomePrimary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timeline,
                                    contentDescription = null,
                                    tint = biomePrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = biomeName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = biomePrimary,
                                    maxLines = 1
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (isDarkTheme) Color(0x451E293B) else Color(0xFFE2E8F0)
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedProgress.coerceIn(0.03f, 1f))
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(biomePrimary, biomeSecondary, amberAccent)
                                            )
                                        )
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (safeStation >= totalStations) {
                                        when {
                                            isAr -> "اكتملت كل المحطات"
                                            isFr -> "Toutes les stations débloquées"
                                            else -> "All Stations Unlocked"
                                        }
                                    } else {
                                        when {
                                            isAr -> "التالي ${stageProgress.nextStationId}: $stageXpFormatted / $stageReqFormatted XP"
                                            isFr -> "Suivante ${stageProgress.nextStationId} : $stageXpFormatted / $stageReqFormatted XP"
                                            else -> "Next LVL ${stageProgress.nextStationId}: $stageXpFormatted / $stageReqFormatted XP"
                                        }
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = secondaryColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$xpFormatted XP",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = PlusJakartaSans,
                                    color = biomePrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 3. HEAD-TO-HEAD COMPARISON BANNER
            item(key = "comparison_banner") {
                val compareBg = remember(isDarkTheme) {
                    if (isDarkTheme) {
                        Brush.horizontalGradient(
                            listOf(Color(0xEC16112B), Color(0xEC10182E), Color(0xEC0A1E2F))
                        )
                    } else {
                        Brush.horizontalGradient(
                            listOf(Color(0xFCFFFFFF), Color(0xF5F3E8FF), Color(0xF5E0F2FE))
                        )
                    }
                }
                val currentA = personA
                val currentB = personB
                val matchupSummary = when {
                    currentA != null && currentB != null -> "${currentA.fullName} vs ${currentB.fullName}"
                    isAr -> "مقارنة تحليلية للأفراد • ${allIndividuals.size} ملف"
                    isFr -> "Comparaison analytique • ${allIndividuals.size} fiches"
                    else -> "Head-to-Head Metrics • ${allIndividuals.size} profiles"
                }

                HomeWideActionCard(
                    title = "Comparison",
                    subtitle = matchupSummary,
                    leadingIcon = Icons.AutoMirrored.Filled.CompareArrows,
                    leadingDescription = "Comparison",
                    accentPrimary = violetAccent,
                    accentSecondary = cyanAccent,
                    standardBackground = compareBg,
                    isDarkTheme = isDarkTheme,
                    useCustomGlass = useCustomGlass,
                    titleColor = titleColor,
                    secondaryColor = secondaryColor,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onOpenComparison()
                    },
                    modifier = Modifier.testTag("home_comparison_btn")
                )
            }

            // 4. HEATMAP & RECORDS SPLIT GRID
            item(key = "heatmap_records_split") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val heatmapBg = remember(isDarkTheme) {
                        if (isDarkTheme) {
                            Brush.verticalGradient(listOf(Color(0xE80A192F), Color(0xE0060D1D)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFCFFFFFF), Color(0xF5E0F2FE)))
                        }
                    }
                    HomeCompactTile(
                        title = "Heatmap",
                        subtitle = when {
                            isAr -> "الخريطة الحرارية"
                            isFr -> "Carte thermique"
                            else -> "Thermal Strike Map"
                        },
                        metricLabel = when {
                            isAr -> "$mappedPointsCount موقع"
                            isFr -> "$mappedPointsCount points"
                            else -> "$mappedPointsCount mapped"
                        },
                        icon = Icons.Default.Map,
                        iconDescription = "Heatmap",
                        metricIcon = Icons.Default.Whatshot,
                        metricIconTint = roseAccent,
                        accentPrimary = cyanAccent,
                        accentSecondary = roseAccent,
                        standardBackground = heatmapBg,
                        isDarkTheme = isDarkTheme,
                        useCustomGlass = useCustomGlass,
                        titleColor = titleColor,
                        secondaryColor = secondaryColor,
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            onOpenHeatmap()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_heatmap_card")
                    )

                    val recordsBg = remember(isDarkTheme) {
                        if (isDarkTheme) {
                            Brush.verticalGradient(listOf(Color(0xE80A1F24), Color(0xE0061018)))
                        } else {
                            Brush.verticalGradient(listOf(Color(0xFCFFFFFF), Color(0xF5DCFCE7)))
                        }
                    }
                    HomeCompactTile(
                        title = "Records",
                        subtitle = when {
                            isAr -> "سجلات الأفراد"
                            isFr -> "Registres complets"
                            else -> "Individuals & Logs"
                        },
                        metricLabel = when {
                            isAr -> "${allIndividuals.size} سجل"
                            isFr -> "${allIndividuals.size} fiches"
                            else -> "${allIndividuals.size} records"
                        },
                        icon = Icons.Default.FormatListNumbered,
                        iconDescription = "Records",
                        metricIcon = null,
                        metricIconTint = emeraldAccent,
                        accentPrimary = emeraldAccent,
                        accentSecondary = cyanAccent,
                        standardBackground = recordsBg,
                        isDarkTheme = isDarkTheme,
                        useCustomGlass = useCustomGlass,
                        titleColor = titleColor,
                        secondaryColor = secondaryColor,
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            onOpenRecords()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_records_btn")
                    )
                }
            }

            // 5. PRIMARY ADD STRIKE CONSOLE CTA
            item(key = "add_strike_console") {
                val strikeBg = remember(isDarkTheme) {
                    if (isDarkTheme) {
                        Brush.horizontalGradient(
                            listOf(Color(0xEC2B0E17), Color(0xEC1B1020), Color(0xEC24120B))
                        )
                    } else {
                        Brush.horizontalGradient(
                            listOf(Color(0xFCFFFFFF), Color(0xF5FFE4E6), Color(0xF5FFEDD5))
                        )
                    }
                }

                HomeWideActionCard(
                    title = "Add Strike",
                    subtitle = when {
                        isAr -> "تسجيل وإدارة الضربات • ${nf.format(totalAllTimeStrikes)} إجمالي الضربات"
                        isFr -> "Console Strike • ${nf.format(totalAllTimeStrikes)} strikes"
                        else -> "Open Strike Console • ${nf.format(totalAllTimeStrikes)} total strikes"
                    },
                    leadingIcon = Icons.Default.Bolt,
                    leadingDescription = "Add Strike",
                    accentPrimary = amberAccent,
                    accentSecondary = roseAccent,
                    standardBackground = strikeBg,
                    isDarkTheme = isDarkTheme,
                    useCustomGlass = useCustomGlass,
                    titleColor = titleColor,
                    secondaryColor = secondaryColor,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onOpenAddStrike()
                    },
                    modifier = Modifier.testTag("home_add_strike_btn")
                )
            }
        }
    }
}

@Composable
private fun FlameHeroTile(
    flameScore: Double,
    flameFormatted: String,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    useCustomGlass: Boolean,
    isHapticEnabled: Boolean,
    titleColor: Color,
    secondaryColor: Color,
    onOpenFlame: () -> Unit,
    onLongPressFlame: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isHolding by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (isHolding) 0.96f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "flame_tile_scale"
    )

    val stage = remember(flameScore) { getFlameStage(flameScore) }
    val colors = remember(flameScore) { getFlameColors(flameScore) }
    val accentPrimary = if (stage == FlameVisualStage.FROZEN_STATIC) Color(0xFF38BDF8) else colors.first
    val accentSecondary = colors.second

    val bgBrush = remember(isDarkTheme, accentPrimary, accentSecondary) {
        if (isDarkTheme) {
            Brush.verticalGradient(
                listOf(
                    accentSecondary.copy(alpha = 0.24f),
                    Color(0xE80A1221)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(Color(0xFCFFFFFF), accentPrimary.copy(alpha = 0.14f))
            )
        }
    }

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .height(142.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (useCustomGlass) {
                    Modifier.liquidGlassSurface(
                        shape = shape,
                        accentColor = accentPrimary,
                        secondaryColor = accentSecondary,
                        isDarkTheme = isDarkTheme,
                        isButton = false
                    )
                } else {
                    Modifier
                        .clip(shape)
                        .background(bgBrush)
                        .border(
                            width = 1.3.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    accentPrimary.copy(alpha = 0.85f),
                                    accentSecondary.copy(alpha = 0.55f)
                                )
                            ),
                            shape = shape
                        )
                }
            )
            .drawBehind {
                val r = size.minDimension * 0.62f
                if (size.minDimension >= 4f && r >= 2f) {
                    val c = Offset(size.width * 0.78f, size.height * 0.24f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentPrimary.copy(alpha = if (isDarkTheme) 0.24f else 0.16f),
                                Color.Transparent
                            ),
                            center = c,
                            radius = r
                        ),
                        radius = r,
                        center = c
                    )
                }
            }
            .semantics {
                role = Role.Button
                contentDescription = "Flame System"
            }
            .pointerInput(onLongPressFlame, onOpenFlame, isHapticEnabled) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        var triggered = false
                        val job = scope.launch {
                            delay(2000L)
                            triggered = true
                            HapticHelper.triggerStageTransitionHaptic(context, isHapticEnabled)
                            onLongPressFlame()
                        }
                        val released = tryAwaitRelease()
                        isHolding = false
                        job.cancel()
                        if (released && !triggered) {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            onOpenFlame()
                        }
                    }
                )
            }
            .testTag("header_flame_btn")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeIconBadge(
                    icon = if (stage == FlameVisualStage.FROZEN_STATIC) {
                        Icons.Default.AcUnit
                    } else {
                        Icons.Default.LocalFireDepartment
                    },
                    accent = accentPrimary,
                    isDarkTheme = isDarkTheme,
                    size = 44.dp,
                    isCircular = true
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentPrimary.copy(alpha = if (isDarkTheme) 0.18f else 0.12f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = flameFormatted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PlusJakartaSans,
                        color = accentPrimary,
                        maxLines = 1
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when {
                        isAr -> "شعلة الالتزام"
                        isFr -> "Flamme"
                        else -> "Flame Core"
                    },
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PlusJakartaSans,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isAr -> "اضغط مطولاً ٢ث للتعديل"
                        isFr -> "Maintenir 2s pour dater"
                        else -> "Hold 2s for start date"
                    },
                    fontSize = 11.sp,
                    color = secondaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DnaHeroTile(
    cyanAccent: Color,
    violetAccent: Color,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    useCustomGlass: Boolean,
    isHapticEnabled: Boolean,
    titleColor: Color,
    secondaryColor: Color,
    onOpenDeviations: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current

    val bgBrush = remember(isDarkTheme) {
        if (isDarkTheme) {
            Brush.verticalGradient(listOf(Color(0xE80D1B30), Color(0xE8081020)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFCFFFFFF), Color(0xF5EDE9FE)))
        }
    }

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .height(142.dp)
            .minimumInteractiveComponentSize()
            .then(
                if (useCustomGlass) {
                    Modifier.liquidGlassSurface(
                        shape = shape,
                        accentColor = cyanAccent,
                        secondaryColor = violetAccent,
                        isDarkTheme = isDarkTheme,
                        isButton = false
                    )
                } else {
                    Modifier
                        .clip(shape)
                        .background(bgBrush)
                        .border(
                            width = 1.3.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    cyanAccent.copy(alpha = 0.84f),
                                    violetAccent.copy(alpha = 0.62f)
                                )
                            ),
                            shape = shape
                        )
                }
            )
            .drawBehind {
                val r = size.minDimension * 0.60f
                if (size.minDimension >= 4f && r >= 2f) {
                    val c = Offset(size.width * 0.80f, size.height * 0.24f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                cyanAccent.copy(alpha = if (isDarkTheme) 0.22f else 0.14f),
                                Color.Transparent
                            ),
                            center = c,
                            radius = r
                        ),
                        radius = r,
                        center = c
                    )
                }
            }
            .semantics {
                role = Role.Button
                contentDescription = "DNA Track & Deviations"
            }
            .clickable {
                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                view.playSoundEffect(SoundEffectConstants.CLICK)
                onOpenDeviations()
            }
            .testTag("dna_header_icon")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeIconBadge(
                    icon = Icons.Default.Hub,
                    accent = cyanAccent,
                    isDarkTheme = isDarkTheme,
                    size = 44.dp,
                    isCircular = true
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = cyanAccent,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when {
                        isAr -> "سجل الانحرافات"
                        isFr -> "Piste ADN"
                        else -> "DNA & Track"
                    },
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PlusJakartaSans,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isAr -> "التحليل والسلوكيات"
                        isFr -> "Analyse & Écarts"
                        else -> "Behavioral Telemetry"
                    },
                    fontSize = 11.sp,
                    color = secondaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeCommandSurface(
    accentPrimary: Color,
    accentSecondary: Color,
    standardBackground: Brush,
    isDarkTheme: Boolean,
    useCustomGlass: Boolean,
    glowCenterFraction: Offset,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val borderBrush = Brush.linearGradient(
        listOf(
            accentPrimary.copy(alpha = if (isDarkTheme) 0.78f else 0.74f),
            accentSecondary.copy(alpha = if (isDarkTheme) 0.56f else 0.52f)
        )
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(
                if (useCustomGlass) {
                    Modifier.liquidGlassSurface(
                        shape = shape,
                        accentColor = accentPrimary,
                        secondaryColor = accentSecondary,
                        isDarkTheme = isDarkTheme,
                        isButton = false
                    )
                } else {
                    Modifier
                        .clip(shape)
                        .background(standardBackground)
                        .border(1.3.dp, borderBrush, shape)
                }
            )
            .drawBehind {
                val r = size.minDimension * 0.70f
                if (size.minDimension >= 4f && r >= 2f) {
                    val c = Offset(
                        size.width * glowCenterFraction.x,
                        size.height * glowCenterFraction.y
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentPrimary.copy(alpha = if (isDarkTheme) 0.20f else 0.12f),
                                Color.Transparent
                            ),
                            center = c,
                            radius = r
                        ),
                        radius = r,
                        center = c
                    )
                }
            }
            .clickable(onClick = onClick)
    ) {
        content()
    }
}

@Composable
private fun HomeWideActionCard(
    title: String,
    subtitle: String,
    leadingIcon: ImageVector,
    leadingDescription: String,
    accentPrimary: Color,
    accentSecondary: Color,
    standardBackground: Brush,
    isDarkTheme: Boolean,
    useCustomGlass: Boolean,
    titleColor: Color,
    secondaryColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HomeCommandSurface(
        accentPrimary = accentPrimary,
        accentSecondary = accentSecondary,
        standardBackground = standardBackground,
        isDarkTheme = isDarkTheme,
        useCustomGlass = useCustomGlass,
        glowCenterFraction = Offset(0.15f, 0.5f),
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accentPrimary.copy(alpha = if (isDarkTheme) 0.24f else 0.16f),
                                    accentSecondary.copy(alpha = if (isDarkTheme) 0.20f else 0.14f)
                                )
                            )
                        )
                        .border(1.4.dp, accentPrimary.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = leadingDescription,
                        tint = accentPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PlusJakartaSans,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = secondaryColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentPrimary.copy(alpha = if (isDarkTheme) 0.18f else 0.13f))
                    .border(1.dp, accentPrimary.copy(alpha = 0.62f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = accentPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeCompactTile(
    title: String,
    subtitle: String,
    metricLabel: String,
    icon: ImageVector,
    iconDescription: String,
    metricIcon: ImageVector?,
    metricIconTint: Color,
    accentPrimary: Color,
    accentSecondary: Color,
    standardBackground: Brush,
    isDarkTheme: Boolean,
    useCustomGlass: Boolean,
    titleColor: Color,
    secondaryColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HomeCommandSurface(
        accentPrimary = accentPrimary,
        accentSecondary = accentSecondary,
        standardBackground = standardBackground,
        isDarkTheme = isDarkTheme,
        useCustomGlass = useCustomGlass,
        glowCenterFraction = Offset(0.80f, 0.22f),
        onClick = onClick,
        modifier = modifier.height(172.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            HomeIconBadge(
                icon = icon,
                accent = accentPrimary,
                isDarkTheme = isDarkTheme,
                size = 44.dp,
                isCircular = false,
                contentDescription = iconDescription
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PlusJakartaSans,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = secondaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentPrimary.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (metricIcon != null) {
                        Icon(
                            imageVector = metricIcon,
                            contentDescription = null,
                            tint = metricIconTint,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = metricLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = accentPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeIconBadge(
    icon: ImageVector,
    accent: Color,
    isDarkTheme: Boolean,
    size: androidx.compose.ui.unit.Dp,
    isCircular: Boolean,
    contentDescription: String? = null
) {
    val badgeShape = if (isCircular) CircleShape else RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(badgeShape)
            .background(accent.copy(alpha = if (isDarkTheme) 0.18f else 0.12f))
            .border(1.2.dp, accent.copy(alpha = 0.72f), badgeShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accent,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}
