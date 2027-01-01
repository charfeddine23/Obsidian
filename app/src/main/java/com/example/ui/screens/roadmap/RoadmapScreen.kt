package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.RoadmapStation
import com.example.data.roadmap.TaskPools
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.RoadmapBiomeBackdrop
import com.example.ui.components.RoadmapBiomeSubmersionOverlay
import com.example.ui.components.TopFrostedLiquidGlassVeil
import com.example.ui.components.WavySnakeStationRow
import com.example.ui.components.edgeFadeInBlur
import com.example.ui.components.roadmapBiomeStateForStation
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import kotlinx.coroutines.launch
import kotlin.math.PI

/**
 * 700-Station Wavy Biome Roadmap:
 * - Clean focused top tabs: Roadmap / Elite Missions (no Level badge, no Tasks/Ledger/XpLogs)
 * - Dynamic biome atmosphere from Glacial Ice (1) -> Rocky (176) -> Forest (351) -> Molten Volcanic (700)
 * - Manual-only reward claiming and accurate live frontier progression
 */
@Composable
fun RoadmapScreen(
    viewModel: IndividualViewModel,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    initialMainTab: Int = 0,
    onMainTabChanged: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val appLayoutDirection = LocalLayoutDirection.current

    val totalXp by viewModel.totalXp.collectAsStateWithLifecycle()
    val claimedStations by viewModel.claimedStations.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()
    var selectedMainTab by remember(initialMainTab) { mutableIntStateOf(initialMainTab.coerceIn(0, 1)) } // 0: Roadmap, 1: Elite Missions
    var isBiomeMenuExpanded by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedMainTab != 0) {
        selectedMainTab = 0
        onMainTabChanged(0)
    }
    BackHandler(enabled = isBiomeMenuExpanded) {
        isBiomeMenuExpanded = false
    }

    val stageProgress = remember(totalXp) { RoadmapManager.getStageProgress(totalXp) }
    val currentStationId = stageProgress.unlockedStationId.coerceIn(0, TaskPools.TOTAL_STATIONS_COUNT)
    val scrollAnchorStationId = currentStationId.coerceAtLeast(1)
    val roadmapListState = rememberLazyListState()

    val stations = remember(claimedStations, totalXp) {
        RoadmapManager.generateStations(totalXp, claimedStations)
    }

    var lastAutoScrolledLevel by remember { mutableIntStateOf(0) }
    LaunchedEffect(selectedMainTab, currentStationId) {
        if (selectedMainTab == 0 && currentStationId > 2 && lastAutoScrolledLevel != currentStationId && stations.isNotEmpty()) {
            lastAutoScrolledLevel = currentStationId
            val targetIdx = (currentStationId - 2).coerceIn(0, stations.lastIndex)
            roadmapListState.scrollToItem(targetIdx)
        }
    }

    val rawContinuousStation by remember(selectedMainTab, scrollAnchorStationId, stations.size) {
        derivedStateOf {
            if (selectedMainTab != 0) {
                scrollAnchorStationId.toFloat().coerceIn(1f, TaskPools.TOTAL_STATIONS_COUNT.toFloat())
            } else {
                val layoutInfo = roadmapListState.layoutInfo
                val visible = layoutInfo.visibleItemsInfo
                if (visible.isEmpty()) {
                    scrollAnchorStationId.toFloat().coerceIn(1f, TaskPools.TOTAL_STATIONS_COUNT.toFloat())
                } else {
                    val first = visible.first()
                    val last = visible.last()
                    val maxStationF = TaskPools.TOTAL_STATIONS_COUNT.toFloat()
                    when {
                        first.index == 0 && first.offset >= -12 -> 1f
                        last.index == stations.lastIndex && last.offset + last.size <= layoutInfo.viewportEndOffset + 24 -> maxStationF
                        else -> {
                            val midY = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) * 0.5f
                            val centerItem = visible.minByOrNull { item ->
                                kotlin.math.abs((item.offset + item.size * 0.5f) - midY)
                            } ?: first
                            val frac = if (centerItem.size > 0) {
                                ((midY - centerItem.offset) / centerItem.size.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0.5f
                            }
                            (centerItem.index + 1 + (frac - 0.5f)).coerceIn(1f, maxStationF)
                        }
                    }
                }
            }
        }
    }
    val animatedStationPos by animateFloatAsState(
        targetValue = rawContinuousStation,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "biome_continuous_station"
    )
    val viewportBiomeState = roadmapBiomeStateForStation(animatedStationPos)
    val glacialTransition = rememberInfiniteTransition(label = "glacial_atmosphere")
    val glacialDriftPhaseState = glacialTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glacial_drift_phase"
    )

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val rtlSign = if (appLayoutDirection == LayoutDirection.Rtl) -1 else 1
    val tabAquaAccent = palette.sagePillText
    val tabEliteAccent = palette.amberAccent

    val scaffoldPadding = LocalScaffoldContentPadding.current
    val density = LocalDensity.current
    var topHeaderHeightPx by remember { mutableIntStateOf(0) }
    val topHeaderClearanceDp = if (topHeaderHeightPx > 0) {
        with(density) { topHeaderHeightPx.toDp() }
    } else {
        scaffoldPadding.calculateTopPadding() + 70.dp
    }
    val roadmapTopFadeHeightDp = topHeaderClearanceDp + 34.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("roadmap_screen")
    ) {
        if (selectedMainTab == 0) {
            RoadmapBiomeBackdropAnimated(
                biomeState = viewportBiomeState,
                driftPhaseState = glacialDriftPhaseState,
                isDarkTheme = isDarkTheme,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LiquidGlassBackground(
                modifier = Modifier.fillMaxSize(),
                darkTheme = isDarkTheme
            ) {}
        }

        AnimatedContent(
            targetState = selectedMainTab,
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
            transitionSpec = {
                val dir = (if (targetState > initialState) 1 else -1) * rtlSign
                val enter = fadeIn(
                    animationSpec = tween(durationMillis = 155, delayMillis = 65, easing = FastOutSlowInEasing)
                ) + slideInHorizontally(
                    animationSpec = tween(durationMillis = 170, delayMillis = 65, easing = FastOutSlowInEasing)
                ) { fullWidth -> dir * (fullWidth / 14) }
                val exit = fadeOut(
                    animationSpec = tween(durationMillis = 65, easing = FastOutLinearInEasing)
                ) + slideOutHorizontally(
                    animationSpec = tween(durationMillis = 70, easing = FastOutLinearInEasing)
                ) { fullWidth -> -dir * (fullWidth / 18) }
                enter.togetherWith(exit).using(SizeTransform(clip = true))
            },
            label = "roadmap_tab_transition"
        ) { activeTab ->
            when (activeTab) {
                0 -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .edgeFadeInBlur(
                                    topHeight = roadmapTopFadeHeightDp,
                                    bottomHeight = 0.dp,
                                    blurRadius = 24.dp,
                                    maxEdgeFraction = 0.48f
                                )
                        ) {
                            RoadmapStationsTabContent(
                                stations = stations,
                                roadmapListState = roadmapListState,
                                nextStationId = stageProgress.nextStationId,
                                currentStageXp = stageProgress.currentStageXp,
                                unlockedStationId = currentStationId,
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                topInset = topHeaderClearanceDp,
                                bottomInset = scaffoldPadding.calculateBottomPadding(),
                                onClaimStation = { stationId ->
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    viewModel.claimStation(stationId)
                                }
                            )
                        }
                        TopFrostedLiquidGlassVeil(
                            height = roadmapTopFadeHeightDp,
                            isDarkTheme = isDarkTheme,
                            testTag = "roadmap_expanded_fade_veil"
                        )
                    }
                }

                else -> {
                    EliteMissionsSoonPage(
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        topInset = topHeaderClearanceDp,
                        bottomInset = scaffoldPadding.calculateBottomPadding()
                    )
                }
            }
        }

        if (selectedMainTab == 0) {
            RoadmapBiomeSubmersionOverlayAnimated(
                biomeState = viewportBiomeState,
                driftPhaseState = glacialDriftPhaseState,
                isDarkTheme = isDarkTheme,
                modifier = Modifier.fillMaxSize()
            )
        }

        // FLOATING TOP HEADER: Unified [ Roadmap · Glacial Peaks | Elite Missions ] tabs directly below Top Bar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { topHeaderHeightPx = it.height }
                    .padding(
                        top = scaffoldPadding.calculateTopPadding() + 6.dp,
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 4.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoadmapMergedTabButton(
                    label = stringResource(R.string.roadmap_tab_stations),
                    biomeState = viewportBiomeState,
                    currentLang = currentLang,
                    selected = selectedMainTab == 0,
                    expanded = isBiomeMenuExpanded && selectedMainTab == 0,
                    accentColor = tabAquaAccent,
                    isDarkTheme = isDarkTheme,
                    onSelectTab = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        if (selectedMainTab != 0) {
                            isBiomeMenuExpanded = false
                            selectedMainTab = 0
                            onMainTabChanged(0)
                        } else {
                            isBiomeMenuExpanded = !isBiomeMenuExpanded
                        }
                    },
                    onToggleBiomeMenu = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        if (selectedMainTab != 0) {
                            selectedMainTab = 0
                            onMainTabChanged(0)
                            isBiomeMenuExpanded = true
                        } else {
                            isBiomeMenuExpanded = !isBiomeMenuExpanded
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                RoadmapPillTabButton(
                    label = stringResource(R.string.roadmap_tab_elite_missions),
                    icon = Icons.Default.MilitaryTech,
                    selected = selectedMainTab == 1,
                    accentColor = tabEliteAccent,
                    isDarkTheme = isDarkTheme,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        isBiomeMenuExpanded = false
                        selectedMainTab = 1
                        onMainTabChanged(1)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("roadmap_tab_elite_missions")
                )
            }

            AnimatedVisibility(
                visible = isBiomeMenuExpanded && selectedMainTab == 0,
                modifier = Modifier.padding(horizontal = 16.dp),
                enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
            ) {
                RoadmapBiomeQuickJumpMenu(
                    activeBiome = viewportBiomeState.dominantBiome,
                    currentAnchorStationId = scrollAnchorStationId,
                    currentLang = currentLang,
                    isDarkTheme = isDarkTheme,
                    onJumpToStation = { targetStationId ->
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        isBiomeMenuExpanded = false
                        selectedMainTab = 0
                        onMainTabChanged(0)
                        if (stations.isNotEmpty()) {
                            val targetIdx = (targetStationId - 1).coerceIn(0, stations.lastIndex)
                            coroutineScope.launch {
                                roadmapListState.animateScrollToItem(targetIdx)
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun RoadmapStationsTabContent(
    stations: List<RoadmapStation>,
    roadmapListState: LazyListState,
    nextStationId: Int,
    currentStageXp: Long,
    unlockedStationId: Int,
    currentLang: String,
    isDarkTheme: Boolean,
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    onClaimStation: (Int) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "roadmap_pulse")
    val flowPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flow_phase"
    )
    val glowPulseState = infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val rippleProgressState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple_progress"
    )
    val badgeBobDpState = infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_bob"
    )
    val pulseScaleState = infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "egg_pulse"
    )
    val orbitRotationState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_rotation"
    )

    LazyColumn(
        state = roadmapListState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("roadmap_stations_list"),
        contentPadding = PaddingValues(top = topInset + 6.dp, bottom = bottomInset + 24.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        itemsIndexed(stations, key = { _, station -> station.id }) { index, station ->
            val prevState = stations.getOrNull(index - 1)?.state
            val nextState = stations.getOrNull(index + 1)?.state

            RoadmapStationAnimatedRow(
                station = station,
                prevState = prevState,
                nextState = nextState,
                unlockedStationId = unlockedStationId,
                nextStationId = nextStationId,
                currentStageXp = currentStageXp,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                pulseScaleState = pulseScaleState,
                orbitRotationState = orbitRotationState,
                flowPhaseState = flowPhaseState,
                glowPulseState = glowPulseState,
                rippleProgressState = rippleProgressState,
                badgeBobDpState = badgeBobDpState,
                onClaim = { onClaimStation(station.id) }
            )
        }
    }
}

@Composable
private fun RoadmapStationAnimatedRow(
    station: RoadmapStation,
    prevState: com.example.data.roadmap.StationState?,
    nextState: com.example.data.roadmap.StationState?,
    unlockedStationId: Int,
    nextStationId: Int,
    currentStageXp: Long,
    currentLang: String,
    isDarkTheme: Boolean,
    pulseScaleState: androidx.compose.runtime.State<Float>,
    orbitRotationState: androidx.compose.runtime.State<Float>,
    flowPhaseState: androidx.compose.runtime.State<Float>,
    glowPulseState: androidx.compose.runtime.State<Float>,
    rippleProgressState: androidx.compose.runtime.State<Float>,
    badgeBobDpState: androidx.compose.runtime.State<Float>,
    onClaim: () -> Unit
) {
    WavySnakeStationRow(
        station = station,
        prevStationState = prevState,
        nextStationState = nextState,
        unlockedStationId = unlockedStationId,
        currentLang = currentLang,
        pulseScale = pulseScaleState.value,
        orbitRotation = orbitRotationState.value,
        flowPhase = flowPhaseState.value,
        glowPulse = glowPulseState.value,
        rippleProgress = rippleProgressState.value,
        badgeBobDp = badgeBobDpState.value,
        nextStationId = nextStationId,
        currentStageXp = currentStageXp,
        isDarkTheme = isDarkTheme,
        onClaim = onClaim
    )
}

@Composable
private fun RoadmapBiomeBackdropAnimated(
    biomeState: com.example.ui.components.RoadmapBiomeState,
    driftPhaseState: androidx.compose.runtime.State<Float>,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    RoadmapBiomeBackdrop(
        biomeState = biomeState,
        driftPhase = driftPhaseState.value,
        isDarkTheme = isDarkTheme,
        modifier = modifier
    )
}

@Composable
private fun RoadmapBiomeSubmersionOverlayAnimated(
    biomeState: com.example.ui.components.RoadmapBiomeState,
    driftPhaseState: androidx.compose.runtime.State<Float>,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    RoadmapBiomeSubmersionOverlay(
        biomeState = biomeState,
        driftPhase = driftPhaseState.value,
        isDarkTheme = isDarkTheme,
        modifier = modifier
    )
}

@Composable
private fun EliteMissionsSoonPage(
    currentLang: String,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val goldAccent = palette.amberAccent
    val titleColor = palette.inkPrimary
    val descColor = palette.inkSecondary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                top = topInset + 12.dp,
                bottom = bottomInset + 16.dp,
                start = 24.dp,
                end = 24.dp
            )
            .testTag("elite_missions_page"),
        contentAlignment = Alignment.Center
    ) {
        EditorialSectionCard(
            palette = palette,
            cornerRadius = 28.dp,
            contentPadding = 28.dp,
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(palette.sagePillBg)
                        .border(1.5.dp, palette.cardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MilitaryTech,
                        contentDescription = stringResource(R.string.roadmap_tab_elite_missions),
                        tint = goldAccent,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.roadmap_tab_elite_missions),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = titleColor,
                    textAlign = TextAlign.Center
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.ctaBackground)
                        .padding(horizontal = 28.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.elite_missions_soon),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.ctaContent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("elite_missions_soon_badge")
                    )
                }

                Text(
                    text = when (currentLang) {
                        "ar" -> "تحديات ومهام نخبوية عالية المستوى قيد التطوير حالياً."
                        "fr" -> "Des missions d'élite à haut niveau de défi arrivent bientôt."
                        else -> "High-stakes elite operations and prestige missions are arriving soon."
                    },
                    fontSize = 12.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = descColor,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
            }
        }
    }
}
