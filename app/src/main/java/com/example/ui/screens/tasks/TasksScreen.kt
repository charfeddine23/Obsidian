package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.profile.SkipKeyType
import com.example.data.roadmap.TaskPeriod
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.TopFrostedLiquidGlassVeil
import com.example.ui.components.edgeFadeInBlur
import com.example.ui.theme.EditorialOutlinedCapsuleButton
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.rememberEditorialProfilePalette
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

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val cyanAccent = palette.sagePillText
    val ledgerAccent = palette.verifiedEmerald
    val amberAccent = palette.amberAccent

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
        LiquidGlassBackground(
            modifier = Modifier.fillMaxSize(),
            darkTheme = isDarkTheme
        ) {}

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
                                        EditorialSectionCard(
                                            palette = palette,
                                            cornerRadius = 22.dp,
                                            contentPadding = 24.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 8.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.TaskAlt,
                                                    contentDescription = null,
                                                    tint = palette.inkPrimary,
                                                    modifier = Modifier.size(32.dp)
                                                )
                                                Text(
                                                    text = when {
                                                        isAr -> "لا توجد مهام ضمن هذا التصنيف حالياً"
                                                        isFr -> "Aucune tâche dans ce filtre"
                                                        else -> "No tasks match this filter right now"
                                                    },
                                                    fontSize = 15.sp,
                                                    fontFamily = PlayfairDisplay,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.inkPrimary
                                                )
                                                if (everlastingFilter != 0 && (selectedTaskPeriod == TaskPeriod.YEARLY || selectedTaskPeriod == TaskPeriod.EVERLASTING)) {
                                                    EditorialOutlinedCapsuleButton(
                                                        text = if (isAr) "عرض جميع المهام" else "Show all tasks",
                                                        onClick = { everlastingFilter = 0 },
                                                        palette = palette
                                                    )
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
                            TasksPeriodSegmentedBar(
                                selectedTaskPeriod = selectedTaskPeriod,
                                dailyTasks = dailyTasks,
                                weeklyTasks = weeklyTasks,
                                monthlyTasks = monthlyTasks,
                                yearlyTasks = yearlyTasks,
                                isAr = isAr,
                                isFr = isFr,
                                isDarkTheme = isDarkTheme,
                                palette = palette,
                                onSelectPeriod = { selectedTaskPeriod = it },
                                onMeasuredHeight = { periodChipsRowHeightPx = it }
                            )

                            TasksEternalGoalsHeaderCard(
                                visible = (selectedTaskPeriod == TaskPeriod.YEARLY || selectedTaskPeriod == TaskPeriod.EVERLASTING) &&
                                    showEternalGoalsHeader,
                                yearlyTasks = yearlyTasks,
                                everlastingFilter = everlastingFilter,
                                isAr = isAr,
                                isFr = isFr,
                                isDarkTheme = isDarkTheme,
                                palette = palette,
                                onSelectFilter = { everlastingFilter = it },
                                onOpenLedger = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    selectedTab = 1
                                    onTabChanged(1)
                                }
                            )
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

        // Unified Editorial Studio Segmented Dock: [ Tasks | Tasks Ledger | Xp Logs ]
        TasksHubTabDock(
            selectedTab = selectedTab,
            topPadding = scaffoldPadding.calculateTopPadding() + 6.dp,
            isAr = isAr,
            isFr = isFr,
            isDarkTheme = isDarkTheme,
            palette = palette,
            onSelectTab = { newTab ->
                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                view.playSoundEffect(SoundEffectConstants.CLICK)
                selectedTab = newTab
                onTabChanged(newTab)
            },
            onMeasuredHeight = { topHeaderHeightPx = it },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}
