package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.draw.shadow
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
import com.example.ui.components.getFlameStage
import com.example.ui.components.roadmapBiomeStateForStation
import com.example.ui.map.MapStyleHelper
import com.example.ui.theme.EditorialLongArrow
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.theme.rememberEditorialSpecularRimBrush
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
    onOpenKnowledgeGraph: () -> Unit = {},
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
    val knowledgeGraphState by viewModel.knowledgeGraphState.collectAsStateWithLifecycle()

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

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val biomePrimary = biomePrimaryAccent(biomeState, isDarkTheme)
    val biomeSecondary = biomeSecondaryAccent(biomeState, isDarkTheme)
    val sageAccent = palette.sagePillText
    val emeraldAccent = palette.verifiedEmerald
    val amberAccent = palette.amberAccent
    val roseAccent = palette.crimsonAccent

    val titleColor = palette.inkPrimary
    val secondaryColor = palette.inkSecondary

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("home_lazy_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 10.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. HERO CORE DUO: Flame Streak + DNA Deviations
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
                        palette = palette,
                        isHapticEnabled = isHapticEnabled,
                        onOpenFlame = onOpenFlame,
                        onLongPressFlame = onLongPressFlame,
                        modifier = Modifier.weight(1f)
                    )

                    DnaHeroTile(
                        sageAccent = sageAccent,
                        isAr = isAr,
                        isFr = isFr,
                        palette = palette,
                        isHapticEnabled = isHapticEnabled,
                        onOpenDeviations = onOpenDeviations,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. ROADMAP PROGRESSION DECK
            item(key = "roadmap_deck") {
                val roadmapBg = remember(palette) {
                    Brush.verticalGradient(
                        listOf(
                            palette.sageHeroTop.copy(alpha = 0.55f),
                            palette.cardBackground
                        )
                    )
                }

                HomeCommandSurface(
                    accentPrimary = emeraldAccent,
                    standardBackground = roadmapBg,
                    palette = palette,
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
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                    accent = sageAccent,
                                    palette = palette,
                                    size = 44.dp,
                                    isCircular = true
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = when {
                                            isAr -> "مستوى الـ Roadmap"
                                            isFr -> "NIVEAU ROADMAP"
                                            else -> "ROADMAP LEVEL"
                                        },
                                        fontSize = 10.5.sp,
                                        letterSpacing = 1.2.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = PlusJakartaSans,
                                        color = palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "LVL $safeStation / $totalStations",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlayfairDisplay,
                                        color = titleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("home_roadmap_level_badge")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            EditorialPillBadge(
                                text = biomeName,
                                palette = palette,
                                icon = Icons.Default.Timeline,
                                dotColor = emeraldAccent
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.dividerColor)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedProgress.coerceIn(0.03f, 1f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(palette.ctaBackground, emeraldAccent)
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
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = PlusJakartaSans,
                                    color = secondaryColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$xpFormatted XP",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlusJakartaSans,
                                    color = emeraldAccent,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 3. HEAD-TO-HEAD COMPARISON BANNER
            item(key = "comparison_banner") {
                val compareBg = remember(palette) {
                    Brush.horizontalGradient(listOf(palette.cardBackground, palette.softSurface))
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
                    accentPrimary = sageAccent,
                    standardBackground = compareBg,
                    palette = palette,
                    isHeroDarkCta = false,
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
                    val heatmapBg = remember(palette) {
                        Brush.verticalGradient(listOf(palette.cardBackground, palette.softSurface))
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
                        accentPrimary = sageAccent,
                        standardBackground = heatmapBg,
                        palette = palette,
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            onOpenHeatmap()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_heatmap_card")
                    )

                    val recordsBg = remember(palette) {
                        Brush.verticalGradient(listOf(palette.cardBackground, palette.sageHeroTop.copy(alpha = 0.45f)))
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
                        standardBackground = recordsBg,
                        palette = palette,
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
                val strikeBg = remember(palette, isDarkTheme) {
                    Brush.verticalGradient(
                        if (isDarkTheme) {
                            listOf(Color(0xFFFAF9F5), Color(0xFFE9E7DF))
                        } else {
                            listOf(Color(0xFF232628), Color(0xFF121416))
                        }
                    )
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
                    standardBackground = strikeBg,
                    palette = palette,
                    isHeroDarkCta = true,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onOpenAddStrike()
                    },
                    modifier = Modifier.testTag("home_add_strike_btn")
                )
            }

            // 6. KNOWLEDGE GRAPH NETWORK EXPLORER
            item(key = "knowledge_graph_entry") {
                val kgBg = remember(palette) {
                    Brush.horizontalGradient(listOf(palette.cardBackground, palette.softSurface))
                }
                val sourceGLabel = knowledgeGraphState.sourceG.displayName(isAr)
                val validNodeIds = remember(allIndividuals) {
                    allIndividuals.mapTo(hashSetOf()) { it.id }
                }
                val validKgLinksCount = remember(knowledgeGraphState, validNodeIds) {
                    val direct = knowledgeGraphState.links.count {
                        it.strikerId in validNodeIds && it.receiverId in validNodeIds
                    }
                    val doubles = knowledgeGraphState.doubleStrikes.count {
                        it.strikerAId in validNodeIds &&
                            it.strikerBId in validNodeIds &&
                            (it.targetGId == null || it.targetGId in validNodeIds)
                    }
                    val swaps = knowledgeGraphState.swapStrikes.count {
                        it.personAId in validNodeIds && it.personBId in validNodeIds
                    }
                    direct + doubles + swaps
                }
                val kgSummary = when {
                    isAr -> "$sourceGLabel • ${allIndividuals.size + 1} عقدة • $validKgLinksCount رابط"
                    isFr -> "$sourceGLabel • ${allIndividuals.size + 1} nœuds • $validKgLinksCount liens"
                    else -> "$sourceGLabel • ${allIndividuals.size + 1} nodes • $validKgLinksCount links"
                }

                HomeWideActionCard(
                    title = "Knowledge Graph",
                    subtitle = kgSummary,
                    leadingIcon = Icons.Default.Hub,
                    leadingDescription = "Knowledge Graph",
                    accentPrimary = amberAccent,
                    standardBackground = kgBg,
                    palette = palette,
                    isHeroDarkCta = false,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onOpenKnowledgeGraph()
                    },
                    modifier = Modifier.testTag("home_knowledge_graph_btn")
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
    palette: EditorialProfilePalette,
    isHapticEnabled: Boolean,
    onOpenFlame: () -> Unit,
    onLongPressFlame: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDarkTheme = LocalAppDarkTheme.current
    val rimBrush = rememberEditorialSpecularRimBrush(palette, isDarkTheme)
    var isHolding by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (isHolding) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 540f),
        label = "flame_tile_scale"
    )

    val stage = remember(flameScore) { getFlameStage(flameScore) }
    val accentPrimary = if (stage == FlameVisualStage.FROZEN_STATIC) palette.sagePillText else palette.amberAccent

    val bgBrush = remember(palette) {
        Brush.verticalGradient(
            listOf(
                palette.sageHeroTop.copy(alpha = 0.48f),
                palette.cardBackground
            )
        )
    }

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .height(144.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .shadow(
                elevation = if (isDarkTheme) 6.dp else 10.dp,
                shape = shape,
                ambientColor = Color(if (isDarkTheme) 0x30000000 else 0x10181D1A),
                spotColor = Color(if (isDarkTheme) 0x38000000 else 0x14181D1A)
            )
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, rimBrush, shape)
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
                    palette = palette,
                    size = 42.dp,
                    isCircular = true
                )
                EditorialPillBadge(
                    text = flameFormatted,
                    palette = palette,
                    dotColor = accentPrimary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when {
                        isAr -> "شعلة الالتزام"
                        isFr -> "Flamme"
                        else -> "Flame Core"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkPrimary,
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
                    fontFamily = PlusJakartaSans,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DnaHeroTile(
    sageAccent: Color,
    isAr: Boolean,
    isFr: Boolean,
    palette: EditorialProfilePalette,
    isHapticEnabled: Boolean,
    onOpenDeviations: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDarkTheme = LocalAppDarkTheme.current
    val rimBrush = rememberEditorialSpecularRimBrush(palette, isDarkTheme)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 540f),
        label = "dna_tile_press"
    )

    val bgBrush = remember(palette) {
        Brush.verticalGradient(listOf(palette.cardBackground, palette.softSurface))
    }

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .height(144.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .shadow(
                elevation = if (isDarkTheme) 6.dp else 10.dp,
                shape = shape,
                ambientColor = Color(if (isDarkTheme) 0x30000000 else 0x10181D1A),
                spotColor = Color(if (isDarkTheme) 0x38000000 else 0x14181D1A)
            )
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, rimBrush, shape)
            .semantics {
                role = Role.Button
                contentDescription = "DNA Track & Deviations"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    onOpenDeviations()
                }
            )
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
                    accent = sageAccent,
                    palette = palette,
                    size = 42.dp,
                    isCircular = true
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when {
                        isAr -> "سجل الانحرافات"
                        isFr -> "Piste ADN"
                        else -> "DNA & Track"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkPrimary,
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
                    fontFamily = PlusJakartaSans,
                    color = palette.inkMuted,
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
    standardBackground: Brush,
    palette: EditorialProfilePalette,
    glowCenterFraction: Offset,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val shape = RoundedCornerShape(24.dp)
    val rimBrush = rememberEditorialSpecularRimBrush(palette, isDarkTheme)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.978f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 540f),
        label = "home_command_press"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .shadow(
                elevation = if (isDarkTheme) 6.dp else 10.dp,
                shape = shape,
                ambientColor = Color(if (isDarkTheme) 0x30000000 else 0x10181D1A),
                spotColor = Color(if (isDarkTheme) 0x38000000 else 0x14181D1A)
            )
            .clip(shape)
            .background(standardBackground)
            .border(1.dp, rimBrush, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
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
    standardBackground: Brush,
    palette: EditorialProfilePalette,
    isHeroDarkCta: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    val fgTitle = if (isHeroDarkCta) palette.ctaContent else palette.inkPrimary
    val fgSub = if (isHeroDarkCta) palette.ctaContent.copy(alpha = 0.78f) else palette.inkSecondary
    val iconCircleBg = if (isHeroDarkCta) palette.ctaContent.copy(alpha = 0.14f) else palette.softSurface
    val iconCircleBorder = if (isHeroDarkCta) palette.ctaContent.copy(alpha = 0.28f) else palette.cardBorder
    val iconTint = if (isHeroDarkCta) palette.ctaContent else palette.inkPrimary

    HomeCommandSurface(
        accentPrimary = accentPrimary,
        standardBackground = standardBackground,
        palette = palette,
        glowCenterFraction = Offset(0.15f, 0.5f),
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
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
                        .background(iconCircleBg)
                        .border(1.dp, iconCircleBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = leadingDescription,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = fgTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = PlusJakartaSans,
                        color = fgSub,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (isHeroDarkCta) {
                EditorialLongArrow(
                    color = palette.ctaContent,
                    isRtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.ctaBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = palette.ctaContent,
                        modifier = Modifier.size(17.dp)
                    )
                }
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
    standardBackground: Brush,
    palette: EditorialProfilePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HomeCommandSurface(
        accentPrimary = accentPrimary,
        standardBackground = standardBackground,
        palette = palette,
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
                accent = palette.inkPrimary,
                palette = palette,
                size = 44.dp,
                isCircular = true,
                contentDescription = iconDescription
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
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
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = palette.sagePillText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = palette.sagePillText,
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
    palette: EditorialProfilePalette,
    size: androidx.compose.ui.unit.Dp,
    isCircular: Boolean,
    contentDescription: String? = null
) {
    val badgeShape = if (isCircular) CircleShape else RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(badgeShape)
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, badgeShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accent,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}
