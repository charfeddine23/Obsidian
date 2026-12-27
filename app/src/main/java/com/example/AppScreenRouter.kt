package com.example

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import com.example.ui.components.OfflineAppScreenShimmerSkeleton
import com.example.ui.screens.AccountInfoScreen
import com.example.ui.screens.TitlesManagerScreen
import com.example.ui.screens.ComparisonScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeviationsScreen
import com.example.ui.screens.FlameActivityLogScreen
import com.example.ui.screens.FlameRulesScreen
import com.example.ui.screens.FlameScreen
import com.example.ui.screens.GrandGConsoleScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.KnowledgeGraphScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RecordsDashboardScreen
import com.example.ui.screens.RoadmapScreen
import com.example.ui.screens.StrikeScreen
import com.example.ui.screens.StrikerDetailScreen
import com.example.ui.screens.StrikerDetailTab
import com.example.ui.screens.StrikerEditLocationsScreen
import com.example.ui.screens.StrikesLogScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TopLeaderboardScreen
import com.example.ui.viewmodel.IndividualViewModel

@Composable
internal fun AppScreenRouter(
    currentScreen: AppScreen,
    rtlSign: Int,
    viewModel: IndividualViewModel,
    isDarkTheme: Boolean,
    isNetworkOnline: Boolean,
    selectedStrikerDetailId: Long?,
    strikerDetailReturnScreen: AppScreen,
    strikerDetailInitialTab: StrikerDetailTab,
    leaderboardReturnScreen: AppScreen = AppScreen.HOME,
    roadmapMainTab: Int,
    tasksHubTab: Int,
    isRecordsDashboardOpen: Boolean,
    onNavigateToScreen: (AppScreen) -> Unit,
    onOpenHeatmap: () -> Unit,
    onLongPressFlame: () -> Unit,
    onOpenStrikerDetail: (personId: Long, returnScreen: AppScreen, initialTab: StrikerDetailTab) -> Unit,
    onOpenStrikesLog: (personId: Long) -> Unit,
    onOpenEditLocations: (personId: Long) -> Unit,
    onStrikerDetailTabChanged: (StrikerDetailTab) -> Unit,
    onToggleRecordsDashboard: () -> Unit,
    onRoadmapTabChanged: (Int) -> Unit,
    onTasksTabChanged: (Int) -> Unit,
    onSwitchWorkflow: (workflowId: String, workflowName: String) -> Unit = { _, _ -> },
    onReturnToWorkflows: (() -> Unit)? = null,
    onSignOut: () -> Unit
) {
    AnimatedContent(
        targetState = currentScreen,
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
        transitionSpec = {
            val dir = (if (targetState.ordinal >= initialState.ordinal) 1 else -1) * rtlSign
            val silkEase = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
            val exitAnim = fadeOut(
                animationSpec = tween(durationMillis = 120, easing = FastOutLinearInEasing)
            ) + slideOutHorizontally(
                animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing)
            ) { fullWidth -> -dir * (fullWidth / 16) }
            val enterAnim = fadeIn(
                animationSpec = tween(durationMillis = 220, delayMillis = 30, easing = silkEase)
            ) + slideInHorizontally(
                animationSpec = tween(durationMillis = 230, delayMillis = 30, easing = silkEase)
            ) { fullWidth -> dir * (fullWidth / 12) } + scaleIn(
                initialScale = 0.985f,
                animationSpec = tween(durationMillis = 230, delayMillis = 30, easing = silkEase)
            )
            enterAnim.togetherWith(exitAnim).using(SizeTransform(clip = true))
        },
        label = "screen_transition"
    ) { screen ->
        when (screen) {
            AppScreen.HOME -> HomeScreen(
                viewModel = viewModel,
                onOpenHeatmap = onOpenHeatmap,
                onOpenFlame = { onNavigateToScreen(AppScreen.FLAME) },
                onLongPressFlame = onLongPressFlame,
                onOpenDeviations = { onNavigateToScreen(AppScreen.DEVIATIONS) },
                onOpenComparison = { onNavigateToScreen(AppScreen.COMPARISON) },
                onOpenRecords = { onNavigateToScreen(AppScreen.DASHBOARD) },
                onOpenAddStrike = { onNavigateToScreen(AppScreen.STRIKE) },
                onOpenRoadmap = { onNavigateToScreen(AppScreen.ROADMAP) },
                onOpenKnowledgeGraph = { onNavigateToScreen(AppScreen.KNOWLEDGE_GRAPH) },
                onOpenProfile = { onNavigateToScreen(AppScreen.PROFILE) },
                onReturnToWorkflows = onReturnToWorkflows,
                onSignOut = onSignOut,
                isDarkTheme = isDarkTheme
            )

            AppScreen.DASHBOARD -> DashboardScreen(
                viewModel = viewModel,
                onNavigateToStrike = { id ->
                    viewModel.selectStrikeIndividual(id)
                    onNavigateToScreen(AppScreen.STRIKE)
                },
                onNavigateToCompare = { id ->
                    viewModel.selectPersonA(id)
                    onNavigateToScreen(AppScreen.COMPARISON)
                },
                onOpenStrikerDetail = { personId ->
                    onOpenStrikerDetail(personId, AppScreen.DASHBOARD, StrikerDetailTab.SPECS)
                },
                hostDataEntryExternally = true,
                isDarkTheme = isDarkTheme,
                isDashboardOpen = isRecordsDashboardOpen,
                onOpenDashboard = onToggleRecordsDashboard,
                onNavigateBack = { onNavigateToScreen(AppScreen.HOME) }
            )

            AppScreen.RECORDS_DASHBOARD -> RecordsDashboardScreen(
                viewModel = viewModel,
                onNavigateBack = { onNavigateToScreen(AppScreen.DASHBOARD) },
                onOpenStrikerDetail = { personId ->
                    onOpenStrikerDetail(personId, AppScreen.RECORDS_DASHBOARD, StrikerDetailTab.SPECS)
                },
                isDarkTheme = isDarkTheme
            )

            AppScreen.TOP_LEADERBOARD -> TopLeaderboardScreen(
                viewModel = viewModel,
                onNavigateBack = { onNavigateToScreen(leaderboardReturnScreen) },
                onOpenStrikerDetail = { personId ->
                    onOpenStrikerDetail(personId, AppScreen.TOP_LEADERBOARD, StrikerDetailTab.SPECS)
                },
                isDarkTheme = isDarkTheme
            )

            AppScreen.STRIKER_DETAIL -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(strikerDetailReturnScreen) }
                )
            } else StrikerDetailScreen(
                individualId = selectedStrikerDetailId ?: 0L,
                viewModel = viewModel,
                onNavigateBack = { onNavigateToScreen(strikerDetailReturnScreen) },
                onNavigateToStrike = { id ->
                    viewModel.selectStrikeIndividual(id)
                    onNavigateToScreen(AppScreen.STRIKE)
                },
                onNavigateToCompare = { id ->
                    viewModel.selectPersonA(id)
                    onNavigateToScreen(AppScreen.COMPARISON)
                },
                initialTab = strikerDetailInitialTab,
                onNavigateToStrikesLog = onOpenStrikesLog,
                onNavigateToEditLocations = onOpenEditLocations,
                onTabChanged = onStrikerDetailTabChanged,
                isDarkTheme = isDarkTheme
            )

            AppScreen.STRIKES_LOG -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.STRIKER_DETAIL) }
                )
            } else StrikesLogScreen(
                individualId = selectedStrikerDetailId ?: 0L,
                viewModel = viewModel,
                onNavigateBack = { onNavigateToScreen(AppScreen.STRIKER_DETAIL) },
                isDarkTheme = isDarkTheme
            )

            AppScreen.STRIKER_EDIT_LOCATIONS -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = {
                        onStrikerDetailTabChanged(StrikerDetailTab.LOCATIONS)
                        onNavigateToScreen(AppScreen.STRIKER_DETAIL)
                    }
                )
            } else StrikerEditLocationsScreen(
                individualId = selectedStrikerDetailId ?: 0L,
                viewModel = viewModel,
                onNavigateBack = {
                    onStrikerDetailTabChanged(StrikerDetailTab.LOCATIONS)
                    onNavigateToScreen(AppScreen.STRIKER_DETAIL)
                },
                isDarkTheme = isDarkTheme
            )

            AppScreen.INVENTORY -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.PROFILE) }
                )
            } else InventoryScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme
            )

            AppScreen.STRIKE -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.HOME) }
                )
            } else StrikeScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme,
                onNavigateBack = { onNavigateToScreen(AppScreen.HOME) }
            )

            AppScreen.COMPARISON -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.HOME) }
                )
            } else ComparisonScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme,
                onNavigateBack = { onNavigateToScreen(AppScreen.HOME) }
            )

            AppScreen.FLAME -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.HOME) }
                )
            } else FlameScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme,
                onOpenRules = { onNavigateToScreen(AppScreen.FLAME_RULES) },
                onOpenActivityLog = { onNavigateToScreen(AppScreen.FLAME_ACTIVITY_LOG) }
            )

            AppScreen.FLAME_RULES -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.FLAME) }
                )
            } else FlameRulesScreen(
                viewModel = viewModel,
                onNavigateBack = { onNavigateToScreen(AppScreen.FLAME) },
                isDarkTheme = isDarkTheme
            )

            AppScreen.FLAME_ACTIVITY_LOG -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.FLAME) }
                )
            } else FlameActivityLogScreen(
                viewModel = viewModel,
                onNavigateBack = { onNavigateToScreen(AppScreen.FLAME) },
                isDarkTheme = isDarkTheme
            )

            AppScreen.DEVIATIONS -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.HOME) }
                )
            } else DeviationsScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme
            )

            AppScreen.TASKS -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.HOME) }
                )
            } else TasksScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme,
                initialTab = tasksHubTab,
                onTabChanged = onTasksTabChanged
            )

            AppScreen.ROADMAP -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.HOME) }
                )
            } else RoadmapScreen(
                viewModel = viewModel,
                isDarkTheme = isDarkTheme,
                initialMainTab = roadmapMainTab,
                onMainTabChanged = onRoadmapTabChanged
            )

            AppScreen.KNOWLEDGE_GRAPH -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.HOME) }
                )
            } else KnowledgeGraphScreen(
                viewModel = viewModel,
                onNavigateBack = { onNavigateToScreen(AppScreen.HOME) },
                onOpenStrikerDetail = { personId ->
                    onOpenStrikerDetail(personId, AppScreen.KNOWLEDGE_GRAPH, StrikerDetailTab.SPECS)
                },
                isDarkTheme = isDarkTheme
            )

            AppScreen.PROFILE -> ProfileScreen(
                viewModel = viewModel,
                onNavigateBack = { onNavigateToScreen(AppScreen.HOME) },
                onOpenInventory = { onNavigateToScreen(AppScreen.INVENTORY) },
                onOpenAccountInfo = { onNavigateToScreen(AppScreen.ACCOUNT_INFO) },
                onOpenGrandGConsole = { onNavigateToScreen(AppScreen.GRAND_G_CONSOLE) },
                isDarkTheme = isDarkTheme,
                onSignOut = onSignOut
            )

            AppScreen.ACCOUNT_INFO -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.PROFILE) }
                )
            } else AccountInfoScreen(
                viewModel = viewModel,
                onNavigateBack = { onNavigateToScreen(AppScreen.PROFILE) },
                onOpenTitlesManager = { onNavigateToScreen(AppScreen.TITLES_MANAGER) },
                isDarkTheme = isDarkTheme
            )

            AppScreen.TITLES_MANAGER -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.ACCOUNT_INFO) }
                )
            } else TitlesManagerScreen(
                viewModel = viewModel,
                onNavigateBack = { onNavigateToScreen(AppScreen.ACCOUNT_INFO) },
                isDarkTheme = isDarkTheme
            )

            AppScreen.GRAND_G_CONSOLE -> if (!isNetworkOnline) {
                OfflineAppScreenShimmerSkeleton(
                    screen = screen,
                    isDarkTheme = isDarkTheme,
                    onNavigateBack = { onNavigateToScreen(AppScreen.PROFILE) }
                )
            } else GrandGConsoleScreen(
                viewModel = viewModel,
                onNavigateBack = { onNavigateToScreen(AppScreen.PROFILE) },
                onEnterWorkflow = { wfId, wfName ->
                    onSwitchWorkflow(wfId, wfName)
                    onNavigateToScreen(AppScreen.HOME)
                },
                isDarkTheme = isDarkTheme
            )
        }
    }
}
