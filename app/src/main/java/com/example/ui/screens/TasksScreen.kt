package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.profile.SkipKeyType
import com.example.data.roadmap.TaskPeriod
import com.example.data.roadmap.TaskPools
import com.example.ui.components.ElectricMint
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.RoadmapAmbientBackground
import com.example.ui.components.TopFrostedLiquidGlassVeil
import com.example.ui.components.edgeFadeInBlur
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayGlassSurfaceElevated
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.DayTextSecondary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import kotlinx.coroutines.delay

/**
 * Dedicated Tasks Hub:
 * - Unified Frosted Dock: Tasks | Tasks Ledger | Xp Logs
 * - Balanced 4-Segment Period Bar: Daily | Weekly | Monthly | Eternal
 * - Clean Luxury Task Cards with minimal visual noise
 */
@Composable
fun TasksScreen(
    viewModel: IndividualViewModel,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    initialTab: Int = 0,
    onTabChanged: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val appLayoutDirection = LocalLayoutDirection.current
    val rtlSign = if (appLayoutDirection == LayoutDirection.Rtl) -1 else 1

    val dailyTasks by viewModel.dailyTasks.collectAsStateWithLifecycle()
    val weeklyTasks by viewModel.weeklyTasks.collectAsStateWithLifecycle()
    val monthlyTasks by viewModel.monthlyTasks.collectAsStateWithLifecycle()
    val yearlyTasks by viewModel.yearlyTasks.collectAsStateWithLifecycle()

    val woodenKeys by viewModel.woodenKeys.collectAsStateWithLifecycle()
    val bronzeKeys by viewModel.bronzeKeys.collectAsStateWithLifecycle()
    val silverKeys by viewModel.silverKeys.collectAsStateWithLifecycle()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var selectedTaskPeriod by remember { mutableStateOf(TaskPeriod.DAILY) }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
        onTabChanged(0)
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(selectedTab) {
        if (selectedTab == 0) {
            viewModel.refreshTaskCycles()
            while (true) {
                val tick = System.currentTimeMillis()
                nowMillis = tick
                val expired = (viewModel.dailyTasks.value + viewModel.weeklyTasks.value + viewModel.monthlyTasks.value)
                    .any { it.unlockAtMillis in 1L..tick } ||
                    viewModel.dailyTasks.value.any { it.isDailyWindowExpired(tick) } ||
                    viewModel.weeklyTasks.value.any { it.isWeeklyWindowExpired(tick) } ||
                    viewModel.monthlyTasks.value.any { it.isMonthlyWindowExpired(tick) }
                if (expired) {
                    viewModel.refreshTaskCycles()
                }
                delay(1000L)
            }
        }
    }

    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val ledgerAccent = if (isDarkTheme) ElectricMint else DayEmerald
    val amberAccent = if (isDarkTheme) NeonAmber else DayOrange
    val darkenedCyanAccent = if (isDarkTheme) NeonCyan else Color(0xFF38BDF8)
    val darkenedLedgerAccent = if (isDarkTheme) ElectricMint else Color(0xFF34D399)
    val darkenedXpLogsAccent = if (isDarkTheme) NeonViolet else Color(0xFFC084FC)
    val darkenedAmberAccent = if (isDarkTheme) NeonAmber else Color(0xFFFBBF24)
    val descColor = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary
    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled

    val scaffoldPadding = LocalScaffoldContentPadding.current
    val density = LocalDensity.current
    var topHeaderHeightPx by remember { mutableIntStateOf(0) }
    var periodChipsRowHeightPx by remember { mutableIntStateOf(0) }
    val topHeaderClearanceDp = if (topHeaderHeightPx > 0) {
        with(density) { topHeaderHeightPx.toDp() }
    } else {
        scaffoldPadding.calculateTopPadding() + 64.dp
    }
    val periodChipsRowDp = if (periodChipsRowHeightPx > 0) {
        with(density) { periodChipsRowHeightPx.toDp() }
    } else {
        50.dp
    }
    val tasksTopFadeHeightDp = topHeaderClearanceDp + periodChipsRowDp + 46.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("tasks_screen")
    ) {
        RoadmapAmbientBackground(
            modifier = Modifier.fillMaxSize(),
            darkTheme = isDarkTheme
        )

        AnimatedContent(
            targetState = selectedTab,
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
            label = "tasks_hub_tab_transition"
        ) { activeTab ->
            when (activeTab) {
                0 -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        var everlastingFilter by remember { mutableIntStateOf(0) }
                        var showEternalGoalsHeader by remember { mutableStateOf(true) }
                        val tasksListState = rememberLazyListState()

                        val currentTasks = when (selectedTaskPeriod) {
                            TaskPeriod.DAILY -> dailyTasks
                            TaskPeriod.WEEKLY -> weeklyTasks
                            TaskPeriod.MONTHLY -> monthlyTasks
                            TaskPeriod.YEARLY, TaskPeriod.EVERLASTING -> when (everlastingFilter) {
                                1 -> yearlyTasks.filter { it.isReadyToClaim }
                                2 -> yearlyTasks.filter { !it.isReadyToClaim }
                                else -> yearlyTasks
                            }
                        }

                        LaunchedEffect(selectedTaskPeriod) {
                            showEternalGoalsHeader = true
                            tasksListState.scrollToItem(0)
                        }

                        LaunchedEffect(tasksListState, selectedTaskPeriod) {
                            if (selectedTaskPeriod == TaskPeriod.YEARLY || selectedTaskPeriod == TaskPeriod.EVERLASTING) {
                                snapshotFlow {
                                    tasksListState.firstVisibleItemIndex to tasksListState.firstVisibleItemScrollOffset
                                }.collect { (index, offset) ->
                                    if ((index > 0 || offset > 24) && showEternalGoalsHeader) {
                                        showEternalGoalsHeader = false
                                    }
                                }
                            }
                        }

                        LaunchedEffect(currentTasks.isEmpty(), selectedTaskPeriod) {
                            if ((selectedTaskPeriod == TaskPeriod.YEARLY || selectedTaskPeriod == TaskPeriod.EVERLASTING) &&
                                currentTasks.isEmpty()
                            ) {
                                showEternalGoalsHeader = true
                            }
                        }

                        val eternalHeaderNestedScroll = remember(selectedTaskPeriod) {
                            object : NestedScrollConnection {
                                private var upwardSwipeDelta = 0f
                                private var downwardPullAtTopDelta = 0f

                                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                    if (selectedTaskPeriod != TaskPeriod.YEARLY && selectedTaskPeriod != TaskPeriod.EVERLASTING) {
                                        return Offset.Zero
                                    }
                                    if (source == NestedScrollSource.UserInput) {
                                        val atFirstTask = tasksListState.firstVisibleItemIndex == 0 &&
                                            tasksListState.firstVisibleItemScrollOffset == 0
                                        if (available.y < 0f && showEternalGoalsHeader) {
                                            downwardPullAtTopDelta = 0f
                                            upwardSwipeDelta += -available.y
                                            if (upwardSwipeDelta >= 12f) {
                                                upwardSwipeDelta = 0f
                                                showEternalGoalsHeader = false
                                            }
                                        } else if (available.y > 0f) {
                                            upwardSwipeDelta = 0f
                                            if (atFirstTask && !showEternalGoalsHeader) {
                                                downwardPullAtTopDelta += available.y
                                                if (downwardPullAtTopDelta >= 14f) {
                                                    downwardPullAtTopDelta = 0f
                                                    showEternalGoalsHeader = true
                                                }
                                            }
                                        }
                                    }
                                    return Offset.Zero
                                }

                                override fun onPostScroll(
                                    consumed: Offset,
                                    available: Offset,
                                    source: NestedScrollSource
                                ): Offset {
                                    if (selectedTaskPeriod != TaskPeriod.YEARLY && selectedTaskPeriod != TaskPeriod.EVERLASTING) {
                                        return Offset.Zero
                                    }
                                    val atFirstTask = tasksListState.firstVisibleItemIndex == 0 &&
                                        tasksListState.firstVisibleItemScrollOffset == 0
                                    if (!atFirstTask) {
                                        downwardPullAtTopDelta = 0f
                                        return Offset.Zero
                                    }
                                    if (source == NestedScrollSource.UserInput && available.y > 0f && !showEternalGoalsHeader) {
                                        downwardPullAtTopDelta += available.y
                                        if (downwardPullAtTopDelta >= 14f) {
                                            downwardPullAtTopDelta = 0f
                                            showEternalGoalsHeader = true
                                        }
                                    }
                                    return Offset.Zero
                                }
                            }
                        }

                        var tabSubHeaderHeightPx by remember { mutableIntStateOf(0) }
                        val tabSubHeaderDp = if (tabSubHeaderHeightPx > 0) {
                            with(density) { tabSubHeaderHeightPx.toDp() }
                        } else {
                            54.dp
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .edgeFadeInBlur(
                                    topHeight = tasksTopFadeHeightDp,
                                    bottomHeight = 0.dp,
                                    blurRadius = 24.dp,
                                    maxEdgeFraction = 0.52f
                                )
                        ) {
                            LazyColumn(
                                state = tasksListState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .nestedScroll(eternalHeaderNestedScroll)
                                    .testTag("tasks_lazy_list"),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = topHeaderClearanceDp + tabSubHeaderDp,
                                    bottom = scaffoldPadding.calculateBottomPadding() + 24.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (selectedTaskPeriod != TaskPeriod.YEARLY && selectedTaskPeriod != TaskPeriod.EVERLASTING) {
                                    item(key = "cycle_summary_${selectedTaskPeriod.name}") {
                                        TasksCycleOverviewBanner(
                                            period = selectedTaskPeriod,
                                            tasks = currentTasks,
                                            nowMillis = nowMillis,
                                            isAr = isAr,
                                            isFr = isFr,
                                            isDarkTheme = isDarkTheme,
                                            cyanAccent = cyanAccent,
                                            mintAccent = ledgerAccent,
                                            amberAccent = amberAccent
                                        )
                                    }
                                }

                                if (currentTasks.isEmpty()) {
                                    item(key = "tasks_empty_state") {
                                        LiquidGlassCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 8.dp),
                                            shape = RoundedCornerShape(20.dp),
                                            darkTheme = isDarkTheme
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.TaskAlt,
                                                    contentDescription = null,
                                                    tint = cyanAccent,
                                                    modifier = Modifier.size(32.dp)
                                                )
                                                Text(
                                                    text = when {
                                                        isAr -> "لا توجد مهام ضمن هذا التصنيف حالياً"
                                                        isFr -> "Aucune tâche dans ce filtre"
                                                        else -> "No tasks match this filter right now"
                                                    },
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDarkTheme) Color.White else DayTextPrimary
                                                )
                                                if (everlastingFilter != 0 && (selectedTaskPeriod == TaskPeriod.YEARLY || selectedTaskPeriod == TaskPeriod.EVERLASTING)) {
                                                    GlassOutlinedButton(
                                                        onClick = { everlastingFilter = 0 },
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.minimumInteractiveComponentSize()
                                                    ) {
                                                        Text(
                                                            text = if (isAr) "عرض جميع المهام" else "Show all tasks",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    items(currentTasks, key = { it.id }) { task ->
                                        TaskItemCard(
                                            task = task,
                                            nowMillis = nowMillis,
                                            currentLang = currentLang,
                                            isDarkTheme = isDarkTheme,
                                            availableKeysForType = when (task.requiredSkipKey) {
                                                SkipKeyType.WOODEN -> woodenKeys
                                                SkipKeyType.BRONZE -> bronzeKeys
                                                SkipKeyType.SILVER -> silverKeys
                                            },
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = tween(180),
                                                fadeOutSpec = tween(150),
                                                placementSpec = tween(220, easing = FastOutSlowInEasing)
                                            ),
                                            onClaimReward = {
                                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                                viewModel.claimTaskReward(task.id)
                                            },
                                            onSkipWithKey = {
                                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                                viewModel.useSkipKeyForTask(task.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        TopFrostedLiquidGlassVeil(
                            height = tasksTopFadeHeightDp,
                            isDarkTheme = isDarkTheme,
                            testTag = "roadmap_expanded_fade_veil"
                        )

                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(top = topHeaderClearanceDp, start = 16.dp, end = 16.dp)
                                .onSizeChanged { tabSubHeaderHeightPx = it.height }
                        ) {
                            // Equal-width sleek darkened frosted segmented bar for Task Periods (scrollable + zero clipping)
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onSizeChanged { periodChipsRowHeightPx = it.height }
                                    .padding(top = 4.dp, bottom = 10.dp)
                                    .then(
                                        if (customGlassEnabled) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = darkenedCyanAccent,
                                                isDarkTheme = isDarkTheme,
                                                isDarkened = true,
                                                cornerRadiusOverrideDp = 15.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(15.dp))
                                                .background(if (isDarkTheme) Color(0xEA040916) else Color(0xE80A1324))
                                                .border(
                                                    0.9.dp,
                                                    if (isDarkTheme) Color(0x3838BDF8) else Color(0x4D38BDF8),
                                                    RoundedCornerShape(15.dp)
                                                )
                                        }
                                    )
                                    .padding(4.dp)
                            ) {
                                val segmentWidth = ((maxWidth - 12.dp) / 4f).coerceAtLeast(72.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PeriodFilterChip(
                                        label = if (isAr) "اليومية" else if (isFr) "Jour" else "Daily",
                                        isSelected = selectedTaskPeriod == TaskPeriod.DAILY,
                                        hasReadyTask = dailyTasks.any { it.isReadyToClaim },
                                        accentColor = darkenedCyanAccent,
                                        isDarkTheme = isDarkTheme,
                                        modifier = Modifier.width(segmentWidth),
                                        onClick = { selectedTaskPeriod = TaskPeriod.DAILY }
                                    )
                                    PeriodFilterChip(
                                        label = if (isAr) "الأسبوعية" else if (isFr) "Semaine" else "Weekly",
                                        isSelected = selectedTaskPeriod == TaskPeriod.WEEKLY,
                                        hasReadyTask = weeklyTasks.any { it.isReadyToClaim },
                                        accentColor = darkenedCyanAccent,
                                        isDarkTheme = isDarkTheme,
                                        modifier = Modifier.width(segmentWidth),
                                        onClick = { selectedTaskPeriod = TaskPeriod.WEEKLY }
                                    )
                                    PeriodFilterChip(
                                        label = if (isAr) "الشهرية" else if (isFr) "Mois" else "Monthly",
                                        isSelected = selectedTaskPeriod == TaskPeriod.MONTHLY,
                                        hasReadyTask = monthlyTasks.any { it.isReadyToClaim },
                                        accentColor = darkenedCyanAccent,
                                        isDarkTheme = isDarkTheme,
                                        modifier = Modifier.width(segmentWidth),
                                        onClick = { selectedTaskPeriod = TaskPeriod.MONTHLY }
                                    )
                                    PeriodFilterChip(
                                        label = if (isAr) "الأبدية" else if (isFr) "Éternel" else "Eternal",
                                        isSelected = selectedTaskPeriod == TaskPeriod.YEARLY,
                                        hasReadyTask = yearlyTasks.any { it.isReadyToClaim },
                                        accentColor = darkenedAmberAccent,
                                        isDarkTheme = isDarkTheme,
                                        modifier = Modifier
                                            .width(segmentWidth)
                                            .testTag("period_chip_eternal"),
                                        onClick = { selectedTaskPeriod = TaskPeriod.YEARLY }
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = (selectedTaskPeriod == TaskPeriod.YEARLY || selectedTaskPeriod == TaskPeriod.EVERLASTING) &&
                                    showEternalGoalsHeader,
                                enter = expandVertically(
                                    expandFrom = Alignment.Top,
                                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)),
                                exit = shrinkVertically(
                                    shrinkTowards = Alignment.Top,
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing)),
                                label = "eternal_goals_header_visibility"
                            ) {
                                val readyEternalCount = yearlyTasks.count { it.isReadyToClaim }
                                val claimedEternalCount = (TaskPools.ALL_EVERLASTING_TASKS.size - yearlyTasks.size).coerceAtLeast(0)
                                val totalEternal = TaskPools.ALL_EVERLASTING_TASKS.size.coerceAtLeast(1)
                                val progressFraction = (claimedEternalCount.toFloat() / totalEternal.toFloat()).coerceIn(0f, 1f)

                                LiquidGlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp)
                                        .testTag("eternal_goals_header"),
                                    shape = RoundedCornerShape(16.dp),
                                    darkTheme = isDarkTheme
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isAr) "الأهداف الأبدية (${yearlyTasks.size})" else "Eternal Goals (${yearlyTasks.size})",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Black,
                                                    fontFamily = PlusJakartaSans,
                                                    color = amberAccent
                                                )
                                                Text(
                                                    text = when {
                                                        isAr -> "بلا حد زمني • تُحفظ في الدفتر عند جمعها"
                                                        isFr -> "Sans limite • Transférées au Registre"
                                                        else -> "No time limit • Saved to Ledger on collect"
                                                    },
                                                    fontSize = 11.sp,
                                                    color = descColor
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .then(
                                                        if (customGlassEnabled) {
                                                            Modifier.liquidGlassSurface(
                                                                accentColor = darkenedAmberAccent,
                                                                isDarkTheme = isDarkTheme,
                                                                isButton = true,
                                                                isInnerPanel = true,
                                                                isDarkened = true,
                                                                cornerRadiusOverrideDp = 9.dp
                                                            )
                                                        } else {
                                                            Modifier
                                                                .clip(RoundedCornerShape(9.dp))
                                                                .background(
                                                                    darkenedAmberAccent.copy(alpha = 0.20f)
                                                                        .compositeOver(Color(0xFF060D1D))
                                                                )
                                                                .border(1.dp, darkenedAmberAccent.copy(alpha = 0.72f), RoundedCornerShape(9.dp))
                                                        }
                                                    )
                                                    .clickable {
                                                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                                        selectedTab = 1
                                                        onTabChanged(1)
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = if (isAr) "الدفتر: $claimedEternalCount/$totalEternal" else "Ledger: $claimedEternalCount/$totalEternal",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = darkenedAmberAccent
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (isDarkTheme) Color(0x331E293B) else DayGlassSurfaceElevated)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(progressFraction)
                                                    .height(5.dp)
                                                    .background(Brush.horizontalGradient(listOf(amberAccent, Color(0xFFF97316))))
                                            )
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChipTiny(
                                                label = if (isAr) "الكل (${yearlyTasks.size})" else "All (${yearlyTasks.size})",
                                                selected = everlastingFilter == 0,
                                                isDarkTheme = isDarkTheme,
                                                onClick = { everlastingFilter = 0 }
                                            )
                                            FilterChipTiny(
                                                label = if (isAr) "جاهزة ($readyEternalCount)" else "Ready ($readyEternalCount)",
                                                selected = everlastingFilter == 1,
                                                isDarkTheme = isDarkTheme,
                                                onClick = { everlastingFilter = 1 }
                                            )
                                            FilterChipTiny(
                                                label = if (isAr) "جارية (${yearlyTasks.size - readyEternalCount})" else "Active (${yearlyTasks.size - readyEternalCount})",
                                                selected = everlastingFilter == 2,
                                                isDarkTheme = isDarkTheme,
                                                onClick = { everlastingFilter = 2 }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    TasksLedgerContent(
                        viewModel = viewModel,
                        topHeaderClearanceDp = topHeaderClearanceDp + 6.dp,
                        modifier = Modifier.fillMaxSize(),
                        isDarkTheme = isDarkTheme
                    )
                }

                else -> {
                    XpLogsContent(
                        viewModel = viewModel,
                        topHeaderClearanceDp = topHeaderClearanceDp + 6.dp,
                        modifier = Modifier.fillMaxSize(),
                        isDarkTheme = isDarkTheme
                    )
                }
            }
        }

        // Unified Luxury Glass Segmented Dock: [ Tasks | Tasks Ledger | Xp Logs ]
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { topHeaderHeightPx = it.height }
                .padding(
                    top = scaffoldPadding.calculateTopPadding() + 6.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 6.dp
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (customGlassEnabled) {
                            Modifier.liquidGlassSurface(
                                accentColor = darkenedCyanAccent,
                                isDarkTheme = isDarkTheme,
                                isDarkened = true,
                                cornerRadiusOverrideDp = 18.dp
                            )
                        } else {
                            Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (isDarkTheme) Color(0xEA030712) else Color(0xEB0A1324))
                                .border(
                                    1.dp,
                                    if (isDarkTheme) Color(0x3D38BDF8) else Color(0x5538BDF8),
                                    RoundedCornerShape(18.dp)
                                )
                        }
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TasksHubPillTabButton(
                    label = stringResource(R.string.nav_tasks),
                    icon = Icons.Default.TaskAlt,
                    selected = selectedTab == 0,
                    accentColor = darkenedCyanAccent,
                    isDarkTheme = isDarkTheme,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        selectedTab = 0
                        onTabChanged(0)
                    },
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("tasks_hub_tab_tasks")
                )
                TasksHubPillTabButton(
                    label = when {
                        isAr -> "دفتر المهام"
                        isFr -> "Registre"
                        else -> "Tasks Ledger"
                    },
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    selected = selectedTab == 1,
                    accentColor = darkenedLedgerAccent,
                    isDarkTheme = isDarkTheme,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        selectedTab = 1
                        onTabChanged(1)
                    },
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("tasks_hub_tab_ledger")
                )
                TasksHubPillTabButton(
                    label = when {
                        isAr -> "سجل XP"
                        isFr -> "Journaux XP"
                        else -> "Xp Logs"
                    },
                    icon = Icons.Default.History,
                    selected = selectedTab == 2,
                    accentColor = darkenedXpLogsAccent,
                    isDarkTheme = isDarkTheme,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        selectedTab = 2
                        onTabChanged(2)
                    },
                    modifier = Modifier
                        .weight(1.0f)
                        .testTag("tasks_hub_tab_xp_logs")
                )
            }
        }
    }
}

@Composable
private fun TasksHubPillTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val baseSurface = if (isDarkTheme) Color(0xFF050B18) else Color(0xFF0B1426)
    val unselectedSurface = if (isDarkTheme) Color(0x99070E1E) else Color(0xB80E172B)
    val selectedBg = accentColor.copy(alpha = 0.26f).compositeOver(baseSurface)
    val unselectedText = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFFE2E8F0)

    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedBg else unselectedSurface,
        animationSpec = tween(160),
        label = "tasks_pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.88f) else Color(0x2838BDF8),
        animationSpec = tween(160),
        label = "tasks_pill_border"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) accentColor else unselectedText,
        animationSpec = tween(160),
        label = "tasks_pill_content"
    )

    val customGlassEnabled = LocalLiquidGlassConfig.current.customGlassEnabled
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        isButton = true,
                        selected = selected,
                        isInnerPanel = true,
                        isDarkened = true,
                        cornerRadiusOverrideDp = 14.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor)
                        .border(if (selected) 1.1.dp else 0.75.dp, borderColor, RoundedCornerShape(14.dp))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
