package com.example

import android.os.Build
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.flame.ActiveShieldType
import com.example.data.flame.FlameManager
import com.example.ui.components.AppBackdropCapture
import com.example.ui.components.AppearanceSettingsSheet
import com.example.ui.components.DataEntryDialog
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassBottomBar
import com.example.ui.components.LiquidGlassLabSheet
import com.example.ui.components.LiquidGlassTopBar
import com.example.ui.components.LocalAppBackdropCapture
import com.example.ui.components.SettingsSideDrawer
import com.example.ui.components.StreakStartDateDialog
import com.example.ui.components.TopBottomEdgeFadeBlurOverlay
import com.example.ui.components.UpdateModalHost
import com.example.ui.components.edgeFadeInBlur
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.screens.FirstStrikeHeatmapScreen
import com.example.ui.screens.HeatmapMapController
import com.example.ui.screens.StrikerDetailTab
import com.example.ui.screens.findActivityOrNull
import com.example.ui.theme.DayCyan
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonCyan
import com.example.ui.viewmodel.IndividualViewModel
import com.example.ui.viewmodel.UiEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun LiquidGlassApp(
    viewModel: IndividualViewModel,
    isDarkTheme: Boolean,
    currentLang: String,
    onSelectLanguage: (String) -> Unit,
    pendingNotificationIndividualId: Long? = null,
    onConsumeNotificationIndividualId: () -> Unit = {},
    onSwitchWorkflow: (workflowId: String, workflowName: String) -> Unit = { _, _ -> },
    onReturnToWorkflows: (() -> Unit)? = null,
    onSignOut: () -> Unit = {}
) {
    val composeContext = LocalContext.current
    val mapHostContext = remember {
        composeContext.findActivityOrNull() ?: composeContext.applicationContext
    }
    val heatmapMapController = remember {
        if (isRobolectricRuntime()) null else HeatmapMapController(mapHostContext)
    }
    DisposableEffect(Unit) {
        onDispose {
            heatmapMapController?.destroy()
        }
    }

    val curtainScope = rememberCoroutineScope()
    // 0f = Full-screen First-Strike Heatmap, 1f = Main Application Pages (Home initial screen)
    val heatmapCurtainProgress = remember { Animatable(1f) }
    val showHeatmapEntry by remember { derivedStateOf { heatmapCurtainProgress.value < 0.5f } }
    var activeCurtainJob by remember { mutableStateOf<Job?>(null) }
    fun animateCurtainTo(target: Float, initialVelocityProgress: Float = 0f) {
        activeCurtainJob?.cancel()
        activeCurtainJob = curtainScope.launch {
            heatmapCurtainProgress.animateTo(
                targetValue = target.coerceIn(0f, 1f),
                initialVelocity = initialVelocityProgress,
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }
    fun snapCurtainDelta(deltaRootY: Float, dragSpanPx: Float) {
        activeCurtainJob?.cancel()
        activeCurtainJob = null
        curtainScope.launch {
            heatmapCurtainProgress.snapTo(
                (heatmapCurtainProgress.value - (deltaRootY / dragSpanPx)).coerceIn(0f, 1f)
            )
        }
    }
    var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
    var selectedStrikerDetailId by remember { mutableStateOf<Long?>(null) }
    var strikerDetailReturnScreen by remember { mutableStateOf(AppScreen.DASHBOARD) }
    var strikerDetailInitialTab by remember { mutableStateOf(StrikerDetailTab.SPECS) }
    var leaderboardReturnScreen by remember { mutableStateOf(AppScreen.HOME) }
    var roadmapMainTab by remember { mutableIntStateOf(0) }
    var tasksHubTab by remember { mutableIntStateOf(0) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showLiquidGlassLab by remember { mutableStateOf(false) }
    var showShieldDropdown by remember { mutableStateOf(false) }
    var showStartDateDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val liquidGlassConfig by viewModel.liquidGlassConfig.collectAsStateWithLifecycle()
    val allIndividuals by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val isNetworkOnline by viewModel.isNetworkOnline.collectAsStateWithLifecycle()
    val isDataEntryOpen by viewModel.isDataEntryOpen.collectAsStateWithLifecycle()
    val focusedIndividualId by viewModel.focusedIndividualId.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Automatically check for updates once on entry (task cycles were just synced in ViewModel.init)
    LaunchedEffect(Unit) {
        viewModel.checkForAppUpdate(isAutoCheck = true)
    }

    LaunchedEffect(pendingNotificationIndividualId) {
        val targetId = pendingNotificationIndividualId ?: return@LaunchedEffect
        viewModel.resetFilters()
        selectedStrikerDetailId = targetId
        strikerDetailReturnScreen = AppScreen.DASHBOARD
        strikerDetailInitialTab = StrikerDetailTab.SPECS
        currentScreen = AppScreen.STRIKER_DETAIL
        animateCurtainTo(1f)
        onConsumeNotificationIndividualId()
    }

    LaunchedEffect(focusedIndividualId) {
        val targetId = focusedIndividualId ?: return@LaunchedEffect
        selectedStrikerDetailId = targetId
        strikerDetailReturnScreen = AppScreen.DASHBOARD
        strikerDetailInitialTab = StrikerDetailTab.SPECS
        currentScreen = AppScreen.STRIKER_DETAIL
        viewModel.clearFocusedIndividualProfile()
    }

    // Refresh task cycles & check updates on subsequent resumes when returning from background
    DisposableEffect(lifecycleOwner) {
        var skipInitialResume = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (skipInitialResume) {
                    skipInitialResume = false
                } else {
                    viewModel.refreshTaskCycles()
                    viewModel.checkForAppUpdate(isAutoCheck = true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val isStreakShieldActive by viewModel.isStreakShieldActive.collectAsStateWithLifecycle()
    val activeShieldExpiresAt by viewModel.activeShieldExpiresAt.collectAsStateWithLifecycle()
    val activeShieldType by viewModel.activeShieldType.collectAsStateWithLifecycle()
    val availableManualShields by viewModel.availableManualShields.collectAsStateWithLifecycle()
    val available48hShields by viewModel.available48hShields.collectAsStateWithLifecycle()
    val available1DayShields by viewModel.available1DayShields.collectAsStateWithLifecycle()
    val sevenDayAutoShieldCount by viewModel.sevenDayAutoShieldCount.collectAsStateWithLifecycle()
    var currentShieldRemainingMillis by remember { mutableLongStateOf(FlameManager.getActiveShieldRemainingMillis()) }

    LaunchedEffect(isStreakShieldActive, activeShieldExpiresAt) {
        if (isStreakShieldActive) {
            while (true) {
                currentShieldRemainingMillis = FlameManager.getActiveShieldRemainingMillis()
                if (activeShieldExpiresAt != null && currentShieldRemainingMillis <= 0L) break
                delay(1000L)
            }
        } else {
            currentShieldRemainingMillis = 0L
        }
    }

    val shieldActuallyActive = isStreakShieldActive && (activeShieldExpiresAt == null || currentShieldRemainingMillis > 0L)
    val effectiveActiveShieldType = if (shieldActuallyActive) {
        activeShieldType.takeIf { it != ActiveShieldType.NONE } ?: ActiveShieldType.SHIELD_72H
    } else {
        ActiveShieldType.NONE
    }

    // Listen to ViewModel events (including Swipe-to-delete with Undo)
    LaunchedEffect(Unit) {
        viewModel.uiEvents.collectLatest { event ->
            when (event) {
                is UiEvent.ShowMessage -> Unit
                is UiEvent.ShowUndoSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = event.actionLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDeleteStrikeEvent(event.strikeEvent)
                    }
                }
            }
        }
    }

    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val rtlSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

    LaunchedEffect(currentScreen) {
        showShieldDropdown = false
    }

    // Hardware/gesture BackHandler: HOME (1f) is the root/main screen; Back from Heatmap returns to HOME, and secondary screens navigate back cleanly
    BackHandler(enabled = showHeatmapEntry) {
        animateCurtainTo(1f)
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.STRIKES_LOG) {
        currentScreen = AppScreen.STRIKER_DETAIL
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.STRIKER_EDIT_LOCATIONS) {
        strikerDetailInitialTab = StrikerDetailTab.LOCATIONS
        currentScreen = AppScreen.STRIKER_DETAIL
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.STRIKER_DETAIL) {
        currentScreen = strikerDetailReturnScreen
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.GRAND_G_CONSOLE) {
        currentScreen = AppScreen.PROFILE
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.TITLES_MANAGER) {
        currentScreen = AppScreen.ACCOUNT_INFO
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.ACCOUNT_INFO) {
        currentScreen = AppScreen.PROFILE
    }
    BackHandler(enabled = !showHeatmapEntry && (currentScreen == AppScreen.FLAME_RULES || currentScreen == AppScreen.FLAME_ACTIVITY_LOG)) {
        currentScreen = AppScreen.FLAME
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.RECORDS_DASHBOARD) {
        currentScreen = AppScreen.DASHBOARD
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.TOP_LEADERBOARD) {
        currentScreen = leaderboardReturnScreen
    }
    BackHandler(
        enabled = !showHeatmapEntry &&
            currentScreen != AppScreen.HOME &&
            currentScreen != AppScreen.RECORDS_DASHBOARD &&
            currentScreen != AppScreen.TOP_LEADERBOARD &&
            currentScreen != AppScreen.STRIKER_DETAIL &&
            currentScreen != AppScreen.STRIKES_LOG &&
            currentScreen != AppScreen.STRIKER_EDIT_LOCATIONS &&
            currentScreen != AppScreen.ACCOUNT_INFO &&
            currentScreen != AppScreen.TITLES_MANAGER &&
            currentScreen != AppScreen.GRAND_G_CONSOLE &&
            currentScreen != AppScreen.FLAME_RULES &&
            currentScreen != AppScreen.FLAME_ACTIVITY_LOG
    ) {
        currentScreen = AppScreen.HOME
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val fullHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val dragSpanPx = (fullHeightPx * 0.62f).coerceAtLeast(1f)
        val showMainPages by remember { derivedStateOf { heatmapCurtainProgress.value > 0.001f } }
        val showHeatmapOverlay by remember { derivedStateOf { heatmapCurtainProgress.value < 0.999f } }
        val isCurtainFullyOpen by remember { derivedStateOf { heatmapCurtainProgress.value <= 0.01f } }
        val isTransitioning by remember {
            derivedStateOf {
                val p = heatmapCurtainProgress.value
                p > 0.001f && p < 0.999f
            }
        }

        if (!isRobolectricRuntime() && heatmapMapController != null) {
            val persistentMapView = remember(heatmapMapController) {
                heatmapMapController.getOrCreateMapView()
            }
            AndroidView(
                factory = {
                    (persistentMapView.parent as? ViewGroup)?.removeView(persistentMapView)
                    persistentMapView.visibility = if (showHeatmapOverlay) View.VISIBLE else View.INVISIBLE
                    persistentMapView
                },
                update = { view ->
                    val targetVisibility = if (showHeatmapOverlay) View.VISIBLE else View.INVISIBLE
                    if (view.visibility != targetVisibility) {
                        view.visibility = targetVisibility
                    }
                },
                onRelease = { view ->
                    runCatching { (view.parent as? ViewGroup)?.removeView(view) }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(-1f)
                    .graphicsLayer {
                        val p = heatmapCurtainProgress.value.coerceIn(0f, 1f)
                        val scale = 1.0f - (0.06f * p)
                        scaleX = scale
                        scaleY = scale
                        translationY = -p * fullHeightPx * 0.10f
                        alpha = (1f - ((p - 0.18f).coerceAtLeast(0f) / 0.82f)).coerceIn(0f, 1f)
                    }
            )
            LaunchedEffect(showHeatmapOverlay) {
                if (showHeatmapOverlay) {
                    if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                        heatmapMapController.onStart()
                    }
                    if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        heatmapMapController.onResume()
                    }
                } else {
                    heatmapMapController.pauseForHiddenCurtain()
                }
            }
            DisposableEffect(lifecycleOwner, heatmapMapController) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> heatmapMapController.onStart()
                        Lifecycle.Event.ON_RESUME -> if (showHeatmapOverlay) heatmapMapController.onResume()
                        Lifecycle.Event.ON_PAUSE -> heatmapMapController.onPause()
                        Lifecycle.Event.ON_STOP -> heatmapMapController.onStop()
                        else -> Unit
                    }
                }
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    heatmapMapController.onStart()
                }
                if (showHeatmapOverlay && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    heatmapMapController.onResume()
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }
        }

        if (showMainPages) {
            val mainBackdropLayer = rememberGraphicsLayer()
            var mainBackdropCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
            var mainBackdropReady by remember { mutableStateOf(false) }
            var mainBackdropTick by remember { mutableLongStateOf(0L) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .graphicsLayer {
                        val p = heatmapCurtainProgress.value.coerceIn(0f, 1f)
                        val scale = 0.94f + (0.06f * p)
                        scaleX = scale
                        scaleY = scale
                        translationY = (1f - p) * fullHeightPx * 0.06f
                        alpha = (p / 0.78f).coerceIn(0f, 1f)
                    }
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    topBar = {
                        if (currentScreen != AppScreen.KNOWLEDGE_GRAPH &&
                            currentScreen != AppScreen.GRAND_G_CONSOLE
                        ) {
                            LiquidGlassTopBar(
                                currentScreen = currentScreen,
                                isStreakShieldActive = shieldActuallyActive,
                                activeShieldType = effectiveActiveShieldType,
                                shieldRemainingMillis = currentShieldRemainingMillis,
                                available24hShields = available1DayShields,
                                available48hShields = available48hShields,
                                available72hShields = availableManualShields,
                                sevenDayAutoShieldCount = sevenDayAutoShieldCount,
                                showShieldDropdown = showShieldDropdown,
                                onOpenShieldDropdown = { showShieldDropdown = true },
                                onDismissShieldDropdown = { showShieldDropdown = false },
                                onOpenProfile = { currentScreen = AppScreen.PROFILE },
                                onOpenSettings = { showSettingsDialog = true },
                                onOpenLeaderboard = {
                                    if (currentScreen == AppScreen.TOP_LEADERBOARD) {
                                        currentScreen = leaderboardReturnScreen
                                    } else {
                                        leaderboardReturnScreen = currentScreen
                                        currentScreen = AppScreen.TOP_LEADERBOARD
                                    }
                                },
                                onPullDownHeatmapDelta = { deltaRootY ->
                                    snapCurtainDelta(deltaRootY, dragSpanPx)
                                },
                                onPullDownHeatmapEnd = { velRootY ->
                                    val velProgress = -velRootY / dragSpanPx
                                    if (heatmapCurtainProgress.value <= 0.78f || velRootY >= 420f) {
                                        animateCurtainTo(0f, velProgress)
                                    } else {
                                        animateCurtainTo(1f, velProgress)
                                    }
                                },
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                isHapticEnabled = isHapticEnabled
                            )
                        }
                    },
                    bottomBar = {
                        if (currentScreen != AppScreen.RECORDS_DASHBOARD &&
                            currentScreen != AppScreen.TOP_LEADERBOARD &&
                            currentScreen != AppScreen.STRIKER_DETAIL &&
                            currentScreen != AppScreen.STRIKES_LOG &&
                            currentScreen != AppScreen.STRIKER_EDIT_LOCATIONS &&
                            currentScreen != AppScreen.ACCOUNT_INFO &&
                            currentScreen != AppScreen.TITLES_MANAGER &&
                            currentScreen != AppScreen.GRAND_G_CONSOLE &&
                            currentScreen != AppScreen.FLAME_RULES &&
                            currentScreen != AppScreen.FLAME_ACTIVITY_LOG &&
                            currentScreen != AppScreen.KNOWLEDGE_GRAPH
                        ) {
                            CompositionLocalProvider(
                                LocalLiquidGlassConfig provides liquidGlassConfig,
                                LocalAppBackdropCapture provides AppBackdropCapture(
                                    layer = mainBackdropLayer,
                                    getRootCoordinates = { mainBackdropCoords },
                                    isReady = { mainBackdropReady }
                                )
                            ) {
                                LiquidGlassBottomBar(
                                    currentScreen = currentScreen,
                                    isDarkTheme = isDarkTheme,
                                    backdropRedrawTick = mainBackdropTick + (heatmapCurtainProgress.value * 1000f).toInt(),
                                    onScreenSelected = { screen ->
                                        currentScreen = screen
                                        mainBackdropTick++
                                    }
                                )
                            }
                        }
                    },
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = if (currentScreen == AppScreen.KNOWLEDGE_GRAPH) {
                                Modifier
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(bottom = 96.dp)
                            } else {
                                Modifier.padding(bottom = 8.dp)
                            }
                        )
                    }
                ) { innerPadding ->
                    CompositionLocalProvider(LocalScaffoldContentPadding provides innerPadding) {
                        val hideOuterChromeBlur = currentScreen == AppScreen.KNOWLEDGE_GRAPH ||
                            currentScreen == AppScreen.GRAND_G_CONSOLE
                        val hasDedicatedTopVeil = currentScreen == AppScreen.DASHBOARD ||
                            currentScreen == AppScreen.RECORDS_DASHBOARD ||
                            currentScreen == AppScreen.TOP_LEADERBOARD
                        val topBlurHeight = if (hideOuterChromeBlur || hasDedicatedTopVeil) {
                            0.dp
                        } else {
                            innerPadding.calculateTopPadding() + 20.dp
                        }
                        val bottomBlurHeight = if (hideOuterChromeBlur) {
                            0.dp
                        } else {
                            innerPadding.calculateBottomPadding().coerceAtLeast(32.dp) + 22.dp
                        }
                        val captureBackdropForBottomBar = LocalLiquidGlassConfig.current.customGlassEnabled &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            !isRobolectricRuntime()
                        var flingSettleNonce by remember { mutableStateOf(0) }
                        LaunchedEffect(captureBackdropForBottomBar, flingSettleNonce) {
                            if (!captureBackdropForBottomBar || flingSettleNonce == 0) return@LaunchedEffect
                            repeat(18) {
                                delay(24L)
                                mainBackdropTick++
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .onGloballyPositioned { mainBackdropCoords = it }
                                .pointerInput(captureBackdropForBottomBar) {
                                    if (!captureBackdropForBottomBar) return@pointerInput
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val released = event.changes.any { !it.pressed && it.previousPressed }
                                            if (event.changes.any {
                                                    it.pressed ||
                                                        it.position != it.previousPosition ||
                                                        it.scrollDelta != Offset.Zero
                                                }
                                            ) {
                                                mainBackdropTick++
                                            }
                                            if (released) {
                                                flingSettleNonce++
                                            }
                                        }
                                    }
                                }
                                .drawWithContent {
                                    if (captureBackdropForBottomBar && size.width >= 2f && size.height >= 2f) {
                                        mainBackdropLayer.record {
                                            this@drawWithContent.drawContent()
                                        }
                                        if (!mainBackdropReady) {
                                            mainBackdropReady = true
                                        }
                                        drawLayer(mainBackdropLayer)
                                    } else {
                                        if (mainBackdropReady) {
                                            mainBackdropReady = false
                                        }
                                        drawContent()
                                    }
                                }
                        ) {
                            LiquidGlassBackground(darkTheme = isDarkTheme) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clipToBounds()
                                        .edgeFadeInBlur(
                                            topHeight = topBlurHeight,
                                            bottomHeight = bottomBlurHeight
                                        )
                                ) {
                                    AppScreenRouter(
                                        currentScreen = currentScreen,
                                        rtlSign = rtlSign,
                                        viewModel = viewModel,
                                        isDarkTheme = isDarkTheme,
                                        isNetworkOnline = isNetworkOnline,
                                        selectedStrikerDetailId = selectedStrikerDetailId,
                                        strikerDetailReturnScreen = strikerDetailReturnScreen,
                                        strikerDetailInitialTab = strikerDetailInitialTab,
                                        leaderboardReturnScreen = leaderboardReturnScreen,
                                        roadmapMainTab = roadmapMainTab,
                                        tasksHubTab = tasksHubTab,
                                        isRecordsDashboardOpen = currentScreen == AppScreen.RECORDS_DASHBOARD,
                                        onNavigateToScreen = { currentScreen = it },
                                        onOpenHeatmap = { animateCurtainTo(0f) },
                                        onLongPressFlame = { showStartDateDialog = true },
                                        onOpenStrikerDetail = { personId, returnScreen, initialTab ->
                                            selectedStrikerDetailId = personId
                                            strikerDetailReturnScreen = returnScreen
                                            strikerDetailInitialTab = initialTab
                                            currentScreen = AppScreen.STRIKER_DETAIL
                                        },
                                        onOpenStrikesLog = { id ->
                                            selectedStrikerDetailId = id
                                            strikerDetailInitialTab = StrikerDetailTab.STRIKES
                                            currentScreen = AppScreen.STRIKES_LOG
                                        },
                                        onOpenEditLocations = { id ->
                                            selectedStrikerDetailId = id
                                            strikerDetailInitialTab = StrikerDetailTab.LOCATIONS
                                            currentScreen = AppScreen.STRIKER_EDIT_LOCATIONS
                                        },
                                        onStrikerDetailTabChanged = { strikerDetailInitialTab = it },
                                        onToggleRecordsDashboard = {
                                            currentScreen = if (currentScreen == AppScreen.RECORDS_DASHBOARD) {
                                                AppScreen.DASHBOARD
                                            } else {
                                                AppScreen.RECORDS_DASHBOARD
                                            }
                                        },
                                        onRoadmapTabChanged = { roadmapMainTab = it },
                                        onTasksTabChanged = { tasksHubTab = it },
                                        onSwitchWorkflow = onSwitchWorkflow,
                                        onReturnToWorkflows = onReturnToWorkflows,
                                        onSignOut = onSignOut
                                    )
                                }

                                TopBottomEdgeFadeBlurOverlay(
                                    topHeight = topBlurHeight,
                                    bottomHeight = bottomBlurHeight,
                                    isDarkTheme = isDarkTheme
                                )
                            }
                        }
                    }
                }

                // Right-Side Partial Slide-Out Settings Drawer (overlays Scaffold edge-to-edge)
                SettingsSideDrawer(
                    visible = showSettingsDialog,
                    viewModel = viewModel,
                    onDismiss = { showSettingsDialog = false },
                    onLockAppNow = { viewModel.lockApp() },
                    onOpenHeatmap = {
                        showSettingsDialog = false
                        animateCurtainTo(0f)
                    },
                    onOpenAppearance = {
                        showSettingsDialog = false
                        showAppearanceSheet = true
                    },
                    onSignOut = onSignOut
                )

                if (showAppearanceSheet) {
                    AppearanceSettingsSheet(
                        viewModel = viewModel,
                        onDismiss = { showAppearanceSheet = false },
                        onOpenLiquidGlassLab = { showLiquidGlassLab = true },
                        isDarkTheme = isDarkTheme
                    )
                }

                if (showLiquidGlassLab) {
                    LiquidGlassLabSheet(
                        viewModel = viewModel,
                        onDismiss = { showLiquidGlassLab = false },
                        isDarkTheme = isDarkTheme
                    )
                }

                // Full-Screen In-Tree Data Entry Overlay (overlays Scaffold & bars cleanly without Dialog window leaks)
                if (isDataEntryOpen) {
                    DataEntryDialog(
                        viewModel = viewModel,
                        onDismiss = { viewModel.closeDataEntry() },
                        isDarkTheme = isDarkTheme
                    )
                }
            }
        }

        if (isTransitioning) {
            // Lightweight atmospheric spatial mist veil between receding map and incoming pages
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(0.5f)
                    .graphicsLayer {
                        val p = heatmapCurtainProgress.value.coerceIn(0f, 1f)
                        alpha = sin(p * PI).toFloat().coerceIn(0f, 1f)
                    }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                (if (isDarkTheme) Color(0xFF040914) else Color(0xFFEFF6FF)).copy(alpha = 0.42f),
                                (if (isDarkTheme) NeonCyan else DayCyan).copy(alpha = 0.14f),
                                (if (isDarkTheme) Color(0xFF020611) else Color(0xFFF8FAFC)).copy(alpha = 0.48f)
                            )
                        )
                    )
            )
        }

        if (showHeatmapOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(0f)
                    .graphicsLayer {
                        val p = heatmapCurtainProgress.value.coerceIn(0f, 1f)
                        val scale = 1.0f - (0.06f * p)
                        scaleX = scale
                        scaleY = scale
                        translationY = -p * fullHeightPx * 0.10f
                        alpha = (1f - ((p - 0.18f).coerceAtLeast(0f) / 0.82f)).coerceIn(0f, 1f)
                    }
            ) {
                FirstStrikeHeatmapScreen(
                    viewModel = viewModel,
                    currentLang = currentLang,
                    isAppDarkTheme = isDarkTheme,
                    mapController = heatmapMapController,
                    isCurtainFullyOpen = isCurtainFullyOpen,
                    hostMapViewInternally = false,
                    onEnterApp = { animateCurtainTo(1f) },
                    onNavigateToPersonProfile = { personId ->
                        viewModel.resetFilters()
                        selectedStrikerDetailId = personId
                        strikerDetailReturnScreen = AppScreen.DASHBOARD
                        strikerDetailInitialTab = StrikerDetailTab.LOCATIONS
                        currentScreen = AppScreen.STRIKER_DETAIL
                        animateCurtainTo(1f)
                    },
                    onCurtainDragDelta = { deltaRootY ->
                        snapCurtainDelta(deltaRootY, dragSpanPx)
                    },
                    onCurtainDragEnd = { velRootY ->
                        val velProgress = -velRootY / dragSpanPx
                        if (heatmapCurtainProgress.value >= 0.22f || velRootY <= -420f) {
                            animateCurtainTo(1f, velProgress)
                        } else {
                            animateCurtainTo(0f, velProgress)
                        }
                    }
                )

                // Subtle luminous cyan optical edge sweeping across mid-transition
                if (isTransitioning) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.dp)
                            .graphicsLayer {
                                val p = heatmapCurtainProgress.value.coerceIn(0f, 1f)
                                alpha = sin(p * PI).toFloat().coerceIn(0f, 1f)
                            }
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        NeonCyan.copy(alpha = 0.85f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 124.dp)
                )
            }
        }
    }

    // Streak Start Date Dialog (Launched by 2-second hold on the flame icon)
    if (showStartDateDialog) {
        StreakStartDateDialog(
            viewModel = viewModel,
            onDismiss = { showStartDateDialog = false },
            isDarkTheme = isDarkTheme
        )
    }

    UpdateModalHost(
        viewModel = viewModel,
        currentLang = currentLang,
        showSettingsDialog = showSettingsDialog,
        onCloseSettings = { showSettingsDialog = false }
    )
}
