package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.TopBottomEdgeFadeBlurOverlay
import com.example.ui.components.edgeFadeInBlur
import com.example.data.flame.ActiveShieldType
import com.example.data.flame.FlameManager
import com.example.data.update.AppUpdateState
import com.example.ui.components.AppBackdropCapture
import com.example.ui.components.AppUpdateCardDialog
import com.example.ui.components.AppearanceSettingsSheet
import com.example.ui.components.DynamicStreakShieldHeaderButton
import com.example.ui.components.FullscreenFingerprintUnlockScreen
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassLabSheet
import com.example.ui.components.LocalAppBackdropCapture
import com.example.ui.components.LuxurySettingsMenuButton
import com.example.ui.components.NeonAqua
import com.example.ui.components.RecordsDashboardExpandablePanel
import com.example.ui.components.SettingsSideDrawer
import com.example.ui.components.liquidGlassBackdropRefraction
import com.example.ui.components.liquidGlassSurface
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.screens.ComparisonScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeviationsScreen
import com.example.ui.screens.FirstStrikeHeatmapScreen
import com.example.ui.screens.FlameActivityLogScreen
import com.example.ui.screens.FlameRulesScreen
import com.example.ui.screens.FlameScreen
import com.example.ui.screens.HeatmapMapController
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.RoadmapScreen
import com.example.ui.screens.StrikeScreen
import com.example.ui.screens.StrikerDetailScreen
import com.example.ui.screens.StrikesLogScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CosmicDarkSurface
import com.example.ui.theme.DarkNavBg
import com.example.ui.theme.DarkNavBorder
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.DayTextSecondary
import com.example.ui.theme.LightNavBg
import com.example.ui.theme.LightNavBorder
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppHapticEnabled
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.StrikePulseTheme
import com.example.ui.viewmodel.IndividualViewModel
import com.example.data.remote.GoogleAuthManager
import com.example.ui.screens.ObsidianAuthScreen
import com.example.ui.screens.findActivityOrNull
import com.example.util.CallNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Locale

enum class AppScreen {
    HOME,
    DASHBOARD,
    STRIKER_DETAIL,
    STRIKES_LOG,
    INVENTORY,
    STRIKE,
    COMPARISON,
    FLAME,
    FLAME_RULES,
    FLAME_ACTIVITY_LOG,
    DEVIATIONS,
    TASKS,
    ROADMAP,
    PROFILE
}

class MainActivity : FragmentActivity() {
    private val viewModel: IndividualViewModel by viewModels {
        IndividualViewModel.provideFactory(application)
    }
    private val pendingNotificationIndividualId = mutableStateOf<Long?>(null)
    private val lastCrashTraceState = mutableStateOf<String?>(null)

    private fun extractNotificationIndividualId(intent: Intent?): Long? {
        if (intent == null || !intent.hasExtra(CallNotificationHelper.EXTRA_NAV_INDIVIDUAL_ID)) return null
        val id = intent.getLongExtra(CallNotificationHelper.EXTRA_NAV_INDIVIDUAL_ID, -1L)
        return id.takeIf { it > 0L }
    }

    private fun installCrashDiagnosticHandler() {
        if (isRobolectricRuntime() || isCrashHandlerInstalled) return
        synchronized(crashHandlerLock) {
            if (isCrashHandlerInstalled) return
            val appCtx = applicationContext
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    val sw = StringWriter()
                    PrintWriter(sw).use { pw ->
                        pw.println("Thread: ${thread.name}")
                        throwable.printStackTrace(pw)
                    }
                    appCtx.getSharedPreferences(CRASH_DIAG_PREFS, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_LAST_CRASH_TRACE, sw.toString().take(8000))
                        .commit()
                }
                previous?.uncaughtException(thread, throwable)
            }
            isCrashHandlerInstalled = true
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractNotificationIndividualId(intent)?.let { id ->
            pendingNotificationIndividualId.value = id
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashDiagnosticHandler()
        if (!isRobolectricRuntime()) {
            lastCrashTraceState.value = runCatching {
                applicationContext.getSharedPreferences(CRASH_DIAG_PREFS, Context.MODE_PRIVATE)
                    .getString(KEY_LAST_CRASH_TRACE, null)
                    ?.takeIf { it.isNotBlank() }
            }.getOrNull()
        }
        CallNotificationHelper.createNotificationChannel(this)
        pendingNotificationIndividualId.value = extractNotificationIndividualId(intent)
        runCatching { enableEdgeToEdge() }
        if (viewModel.isScreenshotBlockingEnabled.value || !viewModel.isAppUnlocked.value) {
            runCatching { window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) }
        }

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
            }
            val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
            val liquidGlassConfig by viewModel.liquidGlassConfig.collectAsStateWithLifecycle()
            val isAppUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()
            val isScreenshotBlockingEnabled = viewModel.isScreenshotBlockingEnabled.value
            val isRobolectric = remember { isRobolectricRuntime() }
            var currentUser by remember {
                mutableStateOf<FirebaseUser?>(
                    if (isRobolectric) null else runCatching { Firebase.auth.currentUser }.getOrNull()
                )
            }
            var suppressAutoSignIn by remember { mutableStateOf(false) }
            var isSigningOut by remember { mutableStateOf(false) }
            val authScope = rememberCoroutineScope()
            if (!isRobolectric) {
                DisposableEffect(Unit) {
                    val authInstance = runCatching { Firebase.auth }.getOrNull()
                    if (authInstance == null) {
                        onDispose { }
                    } else {
                        val listener = FirebaseAuth.AuthStateListener { fa ->
                            currentUser = fa.currentUser
                        }
                        runCatching { authInstance.addAuthStateListener(listener) }
                            .onFailure { Log.w("MainActivity", "Failed to attach AuthStateListener", it) }
                        onDispose {
                            runCatching { authInstance.removeAuthStateListener(listener) }
                        }
                    }
                }
            }
            val isAuthSatisfied = currentUser != null || isRobolectric
            LaunchedEffect(currentUser?.uid) {
                currentUser?.uid?.let { uid ->
                    viewModel.onUserAuthenticated(uid)
                }
            }
            val isScreenSecureRequired = isScreenshotBlockingEnabled || (!isAppUnlocked && isAuthSatisfied)

            val rootView = LocalView.current
            if (!rootView.isInEditMode) {
                LaunchedEffect(rootView, isDarkTheme) {
                    runCatching {
                        val controller = WindowCompat.getInsetsController(window, rootView)
                        if (controller.isAppearanceLightStatusBars != !isDarkTheme) {
                            controller.isAppearanceLightStatusBars = !isDarkTheme
                        }
                        if (controller.isAppearanceLightNavigationBars != !isDarkTheme) {
                            controller.isAppearanceLightNavigationBars = !isDarkTheme
                        }
                    }
                }
                LaunchedEffect(isScreenSecureRequired) {
                    runCatching {
                        val hasSecureFlag = (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
                        if (isScreenSecureRequired && !hasSecureFlag) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else if (!isScreenSecureRequired && hasSecureFlag) {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                }
            }

            val locale = when (currentLang) {
                "ar" -> Locale("ar")
                "fr" -> Locale("fr")
                else -> Locale("en")
            }
            // Mirror layout automatically: RTL for Arabic, LTR for English/French
            val layoutDirection = if (currentLang == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

            val currentContext = LocalContext.current
            val localizedContext = remember(currentLang, currentContext) {
                val config = Configuration(currentContext.resources.configuration).apply {
                    setLocale(locale)
                    setLayoutDirection(locale)
                }
                ContextThemeWrapper(this@MainActivity, R.style.Theme_MyApplication).apply {
                    applyOverrideConfiguration(config)
                }
            }

            val isHapticEnabledState by viewModel.isHapticFeedbackEnabled
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalLayoutDirection provides layoutDirection,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalAppHapticEnabled provides isHapticEnabledState
            ) {
                StrikePulseTheme(
                    darkTheme = isDarkTheme,
                    liquidGlassConfig = liquidGlassConfig.copy(customGlassEnabled = false)
                ) {
                    if (!isAuthSatisfied) {
                        ObsidianAuthScreen(
                            currentLang = currentLang,
                            isDarkTheme = isDarkTheme,
                            allowAutoSignIn = !suppressAutoSignIn,
                            onSelectLanguage = { viewModel.setLanguage(it) },
                            onAuthenticated = { signedInUser ->
                                suppressAutoSignIn = false
                                currentUser = signedInUser
                                viewModel.onUserAuthenticated(signedInUser.uid)
                            }
                        )
                    } else if (!isAppUnlocked) {
                        LiquidGlassBackground(darkTheme = isDarkTheme) {
                            val isHapticEnabled by viewModel.isHapticFeedbackEnabled
                            FullscreenFingerprintUnlockScreen(
                                onUnlockSuccess = { viewModel.unlockWithFingerprint() },
                                isHapticEnabled = isHapticEnabled
                            )
                        }
                    } else {
                        key(currentUser?.uid ?: "local") {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        if (isDarkTheme) com.example.ui.theme.CosmicDarkBg
                                        else com.example.ui.theme.DayGlassBg
                                    )
                            ) {
                                val notifIndividualId by pendingNotificationIndividualId
                                LiquidGlassApp(
                                    viewModel = viewModel,
                                    isDarkTheme = isDarkTheme,
                                    currentLang = currentLang,
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    pendingNotificationIndividualId = notifIndividualId,
                                    onConsumeNotificationIndividualId = {
                                        pendingNotificationIndividualId.value = null
                                    },
                                    onSignOut = {
                                        if (!isSigningOut) {
                                            isSigningOut = true
                                            suppressAutoSignIn = true
                                            viewModel.prepareForSignOut()
                                            authScope.launch {
                                                try {
                                                    // Wait deterministically for drawer/dialog windows to detach across two frames before unmounting
                                                    kotlinx.coroutines.yield()
                                                    withFrameNanos { }
                                                    GoogleAuthManager.signOut(applicationContext) {
                                                        viewModel.prepareForSignOut()
                                                    }
                                                    currentUser = null
                                                } finally {
                                                    isSigningOut = false
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    val savedCrashTrace by lastCrashTraceState
                    if (!savedCrashTrace.isNullOrBlank()) {
                        val clearCrashLog = {
                            runCatching {
                                applicationContext.getSharedPreferences(CRASH_DIAG_PREFS, Context.MODE_PRIVATE)
                                    .edit()
                                    .remove(KEY_LAST_CRASH_TRACE)
                                    .apply()
                            }
                            lastCrashTraceState.value = null
                        }
                        AlertDialog(
                            onDismissRequest = clearCrashLog,
                            title = { Text("Diagnostic Crash Log") },
                            text = {
                                Text(
                                    text = savedCrashTrace.orEmpty(),
                                    fontSize = 11.sp,
                                    modifier = Modifier
                                        .heightIn(max = 260.dp)
                                        .verticalScroll(rememberScrollState())
                                )
                            },
                            confirmButton = {
                                Button(onClick = {
                                    runCatching {
                                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Obsidian Crash", savedCrashTrace))
                                    }
                                    clearCrashLog()
                                }) {
                                    Text("Copy & Close")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = clearCrashLog) {
                                    Text("Dismiss")
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    companion object {
        private const val CRASH_DIAG_PREFS = "obsidian_crash_diag"
        private const val KEY_LAST_CRASH_TRACE = "last_crash_trace"
        private val crashHandlerLock = Any()
        @Volatile
        private var isCrashHandlerInstalled = false
    }
}

@Composable
fun LiquidGlassApp(
    viewModel: IndividualViewModel,
    isDarkTheme: Boolean,
    currentLang: String,
    onSelectLanguage: (String) -> Unit,
    pendingNotificationIndividualId: Long? = null,
    onConsumeNotificationIndividualId: () -> Unit = {},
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
    // 0f = Full-screen First-Strike Heatmap (Main/Home screen), 1f = Secondary Application Pages
    val heatmapCurtainProgress = remember { Animatable(0f) }
    val showHeatmapEntry by remember { derivedStateOf { heatmapCurtainProgress.value < 0.5f } }
    var activeCurtainJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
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
    var strikerDetailInitialTab by remember { mutableStateOf(com.example.ui.screens.StrikerDetailTab.SPECS) }
    var roadmapMainTab by remember { mutableIntStateOf(0) }
    var tasksHubTab by remember { mutableIntStateOf(0) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showLiquidGlassLab by remember { mutableStateOf(false) }
    var showShieldDropdown by remember { mutableStateOf(false) }
    var showStartDateDialog by remember { mutableStateOf(false) }
    var showRecordsDashboardDialog by remember { mutableStateOf(false) }
    var startedUpdateFromModal by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val liquidGlassConfig by viewModel.liquidGlassConfig.collectAsStateWithLifecycle()
    val allIndividuals by viewModel.allIndividuals.collectAsStateWithLifecycle()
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
        strikerDetailInitialTab = com.example.ui.screens.StrikerDetailTab.SPECS
        currentScreen = AppScreen.STRIKER_DETAIL
        animateCurtainTo(1f)
        onConsumeNotificationIndividualId()
    }

    LaunchedEffect(focusedIndividualId) {
        val targetId = focusedIndividualId ?: return@LaunchedEffect
        selectedStrikerDetailId = targetId
        strikerDetailReturnScreen = AppScreen.DASHBOARD
        strikerDetailInitialTab = com.example.ui.screens.StrikerDetailTab.SPECS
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

    val flameScore by viewModel.flameScore.collectAsStateWithLifecycle()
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
                is com.example.ui.viewmodel.UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is com.example.ui.viewmodel.UiEvent.ShowUndoSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = event.actionLabel,
                        duration = androidx.compose.material3.SnackbarDuration.Short
                    )
                    if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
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
        if (currentScreen != AppScreen.DASHBOARD) {
            showRecordsDashboardDialog = false
        }
    }

    // Hardware/gesture BackHandler: Map (0f) is the root/main screen; Back from HOME returns to Map, and secondary screens navigate back cleanly
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.HOME) {
        animateCurtainTo(0f)
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.STRIKES_LOG) {
        currentScreen = AppScreen.STRIKER_DETAIL
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.STRIKER_DETAIL) {
        currentScreen = strikerDetailReturnScreen
    }
    BackHandler(enabled = !showHeatmapEntry && (currentScreen == AppScreen.FLAME_RULES || currentScreen == AppScreen.FLAME_ACTIVITY_LOG)) {
        currentScreen = AppScreen.FLAME
    }
    BackHandler(
        enabled = !showHeatmapEntry &&
            currentScreen != AppScreen.HOME &&
            currentScreen != AppScreen.STRIKER_DETAIL &&
            currentScreen != AppScreen.STRIKES_LOG &&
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
                    onLongPressProfile5s = { viewModel.hardResetAllTaskCompletionStates() },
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
            },
            bottomBar = {
                if (currentScreen != AppScreen.STRIKER_DETAIL &&
                    currentScreen != AppScreen.STRIKES_LOG &&
                    currentScreen != AppScreen.FLAME_RULES &&
                    currentScreen != AppScreen.FLAME_ACTIVITY_LOG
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
                                if (screen != AppScreen.DASHBOARD) {
                                    showRecordsDashboardDialog = false
                                }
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
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        ) { innerPadding ->
            CompositionLocalProvider(LocalScaffoldContentPadding provides innerPadding) {
                val topBlurHeight = innerPadding.calculateTopPadding() + 20.dp
                val bottomBlurHeight = innerPadding.calculateBottomPadding().coerceAtLeast(32.dp) + 22.dp
                val captureBackdropForBottomBar = liquidGlassConfig.customGlassEnabled &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    !isRobolectricRuntime()
                var flingSettleNonce by remember { mutableStateOf(0) }
                LaunchedEffect(captureBackdropForBottomBar, flingSettleNonce) {
                    if (!captureBackdropForBottomBar || flingSettleNonce == 0) return@LaunchedEffect
                    repeat(18) {
                        kotlinx.coroutines.delay(24L)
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
                        AnimatedContent(
                            targetState = currentScreen,
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds(),
                transitionSpec = {
                    val dir = (if (targetState.ordinal >= initialState.ordinal) 1 else -1) * rtlSign
                    val exitAnim = fadeOut(
                        animationSpec = tween(durationMillis = 65, easing = FastOutLinearInEasing)
                    ) + slideOutHorizontally(
                        animationSpec = tween(durationMillis = 70, easing = FastOutLinearInEasing)
                    ) { fullWidth -> -dir * (fullWidth / 16) }
                    val enterAnim = fadeIn(
                        animationSpec = tween(durationMillis = 165, delayMillis = 65, easing = FastOutSlowInEasing)
                    ) + slideInHorizontally(
                        animationSpec = tween(durationMillis = 180, delayMillis = 65, easing = FastOutSlowInEasing)
                    ) { fullWidth -> dir * (fullWidth / 12) }
                    enterAnim.togetherWith(exitAnim).using(SizeTransform(clip = true))
                },
                label = "screen_transition"
            ) { screen ->
                when (screen) {
                    AppScreen.HOME -> HomeScreen(
                        viewModel = viewModel,
                        onOpenHeatmap = { animateCurtainTo(0f) },
                        onOpenFlame = { currentScreen = AppScreen.FLAME },
                        onLongPressFlame = { showStartDateDialog = true },
                        onOpenDeviations = { currentScreen = AppScreen.DEVIATIONS },
                        onOpenComparison = { currentScreen = AppScreen.COMPARISON },
                        onOpenRecords = { currentScreen = AppScreen.DASHBOARD },
                        onOpenAddStrike = { currentScreen = AppScreen.STRIKE },
                        onOpenRoadmap = { currentScreen = AppScreen.ROADMAP },
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.DASHBOARD -> DashboardScreen(
                        viewModel = viewModel,
                        onNavigateToStrike = { id ->
                            viewModel.selectStrikeIndividual(id)
                            currentScreen = AppScreen.STRIKE
                        },
                        onNavigateToCompare = { id ->
                            viewModel.selectPersonA(id)
                            currentScreen = AppScreen.COMPARISON
                        },
                        onOpenStrikerDetail = { personId ->
                            selectedStrikerDetailId = personId
                            strikerDetailReturnScreen = AppScreen.DASHBOARD
                            strikerDetailInitialTab = com.example.ui.screens.StrikerDetailTab.SPECS
                            currentScreen = AppScreen.STRIKER_DETAIL
                        },
                        hostDataEntryExternally = true,
                        isDarkTheme = isDarkTheme,
                        isDashboardOpen = showRecordsDashboardDialog,
                        onOpenDashboard = { showRecordsDashboardDialog = !showRecordsDashboardDialog },
                        onNavigateBack = { currentScreen = AppScreen.HOME }
                    )

                    AppScreen.STRIKER_DETAIL -> StrikerDetailScreen(
                        individualId = selectedStrikerDetailId ?: 0L,
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = strikerDetailReturnScreen },
                        onNavigateToStrike = { id ->
                            viewModel.selectStrikeIndividual(id)
                            currentScreen = AppScreen.STRIKE
                        },
                        onNavigateToCompare = { id ->
                            viewModel.selectPersonA(id)
                            currentScreen = AppScreen.COMPARISON
                        },
                        initialTab = strikerDetailInitialTab,
                        onNavigateToStrikesLog = { id ->
                            selectedStrikerDetailId = id
                            strikerDetailInitialTab = com.example.ui.screens.StrikerDetailTab.STRIKES
                            currentScreen = AppScreen.STRIKES_LOG
                        },
                        onTabChanged = { tab ->
                            strikerDetailInitialTab = tab
                        },
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.STRIKES_LOG -> StrikesLogScreen(
                        individualId = selectedStrikerDetailId ?: 0L,
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = AppScreen.STRIKER_DETAIL },
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.INVENTORY -> InventoryScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.STRIKE -> StrikeScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        onNavigateBack = { currentScreen = AppScreen.HOME }
                    )

                    AppScreen.COMPARISON -> ComparisonScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        onNavigateBack = { currentScreen = AppScreen.HOME }
                    )

                    AppScreen.FLAME -> FlameScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        onOpenRules = { currentScreen = AppScreen.FLAME_RULES },
                        onOpenActivityLog = { currentScreen = AppScreen.FLAME_ACTIVITY_LOG }
                    )

                    AppScreen.FLAME_RULES -> FlameRulesScreen(
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = AppScreen.FLAME },
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.FLAME_ACTIVITY_LOG -> FlameActivityLogScreen(
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = AppScreen.FLAME },
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.DEVIATIONS -> DeviationsScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.TASKS -> TasksScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        initialTab = tasksHubTab,
                        onTabChanged = { tasksHubTab = it }
                    )

                    AppScreen.ROADMAP -> RoadmapScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        initialMainTab = roadmapMainTab,
                        onMainTabChanged = { roadmapMainTab = it }
                    )

                    AppScreen.PROFILE -> com.example.ui.screens.ProfileScreen(
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = AppScreen.HOME },
                        onOpenInventory = { currentScreen = AppScreen.INVENTORY },
                        isDarkTheme = isDarkTheme,
                        onSignOut = onSignOut
                    )
                }
            }
                    }

                    TopBottomEdgeFadeBlurOverlay(
                        topHeight = topBlurHeight,
                        bottomHeight = bottomBlurHeight,
                        isDarkTheme = isDarkTheme
                    )
                    }

            // Downward-expanding Dashboard Panel opened from the Dashboard button next to Filter/Sort
            RecordsDashboardExpandablePanel(
                visible = currentScreen == AppScreen.DASHBOARD && showRecordsDashboardDialog,
                viewModel = viewModel,
                allList = allIndividuals,
                currentLang = currentLang,
                onDismiss = { showRecordsDashboardDialog = false },
                isDarkTheme = isDarkTheme
            )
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
            com.example.ui.components.DataEntryDialog(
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
                        strikerDetailInitialTab = com.example.ui.screens.StrikerDetailTab.LOCATIONS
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
        com.example.ui.components.StreakStartDateDialog(
            viewModel = viewModel,
            onDismiss = { showStartDateDialog = false },
            isDarkTheme = isDarkTheme
        )
    }

    // Optional In-App Update Card Dialog (auto-triggered on app entry when a newer version is found)
    val shouldShowUpdateModal = when (appUpdateState) {
        is AppUpdateState.UpdateAvailable,
        is AppUpdateState.Downloading,
        is AppUpdateState.ReadyToInstall -> true
        is AppUpdateState.Error -> startedUpdateFromModal
        else -> false
    }

    LaunchedEffect(shouldShowUpdateModal) {
        if (shouldShowUpdateModal && showSettingsDialog) {
            showSettingsDialog = false
        }
    }

    if (shouldShowUpdateModal) {
        AppUpdateCardDialog(
            state = appUpdateState,
            currentLang = currentLang,
            isMandatory = false,
            onUpdateClick = { release ->
                startedUpdateFromModal = true
                viewModel.downloadAppUpdate(release)
            },
            onInstallClick = { apkFile ->
                viewModel.installAppUpdate(apkFile)
            },
            onRetryClick = {
                viewModel.checkForAppUpdate(isAutoCheck = false)
            },
            onCancelDownload = {
                viewModel.cancelAppUpdateDownload()
            },
            onDismiss = {
                startedUpdateFromModal = false
                viewModel.dismissUpdatePrompt()
            }
        )
    }
}

@Composable
fun LiquidGlassTopBar(
    currentScreen: AppScreen,
    isStreakShieldActive: Boolean = false,
    activeShieldType: ActiveShieldType = ActiveShieldType.NONE,
    shieldRemainingMillis: Long = 0L,
    available24hShields: Int = 0,
    available48hShields: Int = 0,
    available72hShields: Int = 0,
    sevenDayAutoShieldCount: Int = 0,
    showShieldDropdown: Boolean = false,
    onOpenShieldDropdown: () -> Unit = {},
    onDismissShieldDropdown: () -> Unit = {},
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onLongPressProfile5s: () -> Unit = {},
    onPullDownHeatmapDelta: ((Float) -> Unit)? = null,
    onPullDownHeatmapEnd: ((Float) -> Unit)? = null,
    currentLang: String = "ar",
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    isHapticEnabled: Boolean = true
) {
    val title = when (currentScreen) {
        AppScreen.HOME -> stringResource(R.string.nav_home)
        AppScreen.DASHBOARD -> stringResource(R.string.nav_dashboard)
        AppScreen.STRIKER_DETAIL -> stringResource(R.string.striker_profile_title)
        AppScreen.STRIKES_LOG -> when (currentLang) {
            "ar" -> "سجل السترايكات والتسجيلات"
            "fr" -> "Journal des strikes"
            else -> "Strikes Log & Events"
        }
        AppScreen.INVENTORY -> stringResource(R.string.nav_inventory)
        AppScreen.STRIKE -> stringResource(R.string.nav_strike)
        AppScreen.COMPARISON -> stringResource(R.string.nav_compare)
        AppScreen.FLAME -> stringResource(R.string.flame_system_title)
        AppScreen.FLAME_RULES -> stringResource(R.string.flame_rules_title)
        AppScreen.FLAME_ACTIVITY_LOG -> stringResource(R.string.flame_activity_log_title)
        AppScreen.DEVIATIONS -> stringResource(R.string.deviations_title)
        AppScreen.TASKS -> stringResource(R.string.nav_tasks)
        AppScreen.ROADMAP -> stringResource(R.string.roadmap_title)
        AppScreen.PROFILE -> when (currentLang) {
            "ar" -> "الملف الشخصي"
            "fr" -> "Profil"
            else -> "Profile"
        }
    }

    val cyanColor = if (isDarkTheme) NeonCyan else com.example.ui.theme.DayCyan

    val equippedAvatar by com.example.data.profile.ProfileManager.equippedAvatar.collectAsStateWithLifecycle()
    val equippedTitle by com.example.data.profile.ProfileManager.equippedTitle.collectAsStateWithLifecycle()

    val topGlassFill = if (isDarkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xAE0D1424),
                Color(0x9C070C17),
                Color(0xAD040811)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xE8FFFFFF),
                Color(0xD2F1F6FC)
            )
        )
    }

    val topGlassBorder = if (isDarkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x62FFFFFF),
                Color(0x22FFFFFF),
                Color(0x3238BDF8)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0x520284C7),
                Color(0x66CBD5E1)
            )
        )
    }

    var topBarCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestPullDelta by rememberUpdatedState(onPullDownHeatmapDelta)
    val latestPullEnd by rememberUpdatedState(onPullDownHeatmapEnd)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("top_bar_outer_container")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { topBarCoords = it }
                .clip(RoundedCornerShape(24.dp))
                .background(topGlassFill)
                .border(0.9.dp, topGlassBorder, RoundedCornerShape(24.dp))
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val rootDown = topBarCoords?.localToRoot(down.position) ?: down.position
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, rootDown)
                        var draggingDown = false
                        var lastRootY = rootDown.y
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (draggingDown) {
                                    latestPullEnd?.invoke(tracker.calculateVelocity().y)
                                }
                                break
                            }
                            val rootPos = topBarCoords?.localToRoot(change.position) ?: change.position
                            tracker.addPosition(change.uptimeMillis, rootPos)
                            val totalDy = rootPos.y - rootDown.y
                            val totalDx = rootPos.x - rootDown.x
                            if (!draggingDown) {
                                if (totalDy > slop && totalDy > abs(totalDx) * 1.1f) {
                                    draggingDown = true
                                    val deltaY = rootPos.y - lastRootY
                                    if (deltaY != 0f) {
                                        latestPullDelta?.invoke(deltaY)
                                    }
                                    change.consume()
                                } else if (abs(totalDx) > slop && abs(totalDx) > abs(totalDy)) {
                                    break
                                }
                            } else {
                                val deltaY = rootPos.y - lastRootY
                                if (deltaY != 0f) {
                                    latestPullDelta?.invoke(deltaY)
                                }
                                change.consume()
                            }
                            lastRootY = rootPos.y
                        }
                    }
                }
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Profile Avatar replaces the old Bolt app icon next to App Name & Screen Title
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                com.example.ui.components.ProfileAvatarHeaderIcon(
                    avatar = equippedAvatar,
                    title = equippedTitle,
                    onClick = onOpenProfile,
                    onLongClick5s = onLongPressProfile5s,
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = com.example.ui.theme.PlusJakartaSans,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AnimatedContent(
                        targetState = title,
                        transitionSpec = {
                            fadeIn(tween(130, delayMillis = 40))
                                .togetherWith(fadeOut(tween(40)))
                        },
                        label = "topbar_title_transition"
                    ) { animatedTitle ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(cyanColor.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                                .border(0.75.dp, cyanColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = animatedTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = cyanColor,
                                fontFamily = com.example.ui.theme.PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Right/End Cluster: Borderless Shield + Luxury 3-Line Settings Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                // Dynamic Streak Shield Element + Strictly Read-Only Monitoring Dropdown
                Box {
                    DynamicStreakShieldHeaderButton(
                        isShieldActive = isStreakShieldActive,
                        onClick = onOpenShieldDropdown,
                        isDarkTheme = isDarkTheme
                    )

                val dropdownBg = if (isDarkTheme) Color(0xF20B1221) else Color(0xFAFFFFFF)
                val dropdownSurfaceInner = if (isDarkTheme) Color(0x201E293B) else Color(0xFFF1F5F9)
                val emeraldTone = if (isDarkTheme) NeonEmerald else DayEmerald
                val amberTone = if (isDarkTheme) NeonAmber else DayOrange
                val cyanTone = if (isDarkTheme) NeonCyan else DayCyan
                val goldTone = if (isDarkTheme) Color(0xFFFFD700) else Color(0xFFB45309)
                val secondaryTextTone = if (isDarkTheme) Color(0xFF94A3B8) else DayTextSecondary

                val dropdownShape = RoundedCornerShape(14.dp)
                val dropdownAccent = if (isStreakShieldActive) emeraldTone else amberTone

                DropdownMenu(
                    expanded = showShieldDropdown,
                    onDismissRequest = onDismissShieldDropdown,
                    offset = DpOffset(x = (-12).dp, y = 8.dp),
                    shape = dropdownShape,
                    containerColor = dropdownBg,
                    tonalElevation = 0.dp,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .width(250.dp)
                        .clip(dropdownShape)
                        .background(dropdownBg)
                        .border(
                            1.2.dp,
                            dropdownAccent.copy(alpha = if (isStreakShieldActive) 0.7f else 0.6f),
                            dropdownShape
                        )
                        .testTag("top_bar_shield_readonly_dropdown")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Active Shield & Remaining Countdown (Strictly Read-Only)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = if (isStreakShieldActive) emeraldTone else amberTone,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isStreakShieldActive) {
                                        if (currentLang == "ar") activeShieldType.labelAr else activeShieldType.labelEn
                                    } else {
                                        if (currentLang == "ar") "لا يوجد درع نشط" else "No Active Shield"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isStreakShieldActive) emeraldTone else amberTone
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(dropdownSurfaceInner)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = cyanTone,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (currentLang == "ar") "الوقت المتبقي" else "Time Remaining",
                                    fontSize = 11.sp,
                                    color = secondaryTextTone
                                )
                            }
                            Text(
                                text = if (isStreakShieldActive && shieldRemainingMillis > 0L) {
                                    FlameManager.formatRemaining(shieldRemainingMillis)
                                } else {
                                    "0s"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isStreakShieldActive) cyanTone else secondaryTextTone
                            )
                        }

                        HorizontalDivider(
                            color = if (isDarkTheme) Color(0x2A38BDF8) else Color(0xFFCBD5E1)
                        )

                        // Read-only Available Inventory Counts for Each Shield Type
                        ShieldReadOnlyCountRow(
                            label = if (currentLang == "ar") "درع الـ 24 ساعة" else "24h Shield",
                            valueText = "$available24hShields",
                            accent = cyanTone,
                            isDarkTheme = isDarkTheme
                        )
                        ShieldReadOnlyCountRow(
                            label = if (currentLang == "ar") "درع الـ 48 ساعة" else "48h Shield",
                            valueText = "$available48hShields",
                            accent = emeraldTone,
                            isDarkTheme = isDarkTheme
                        )
                        ShieldReadOnlyCountRow(
                            label = if (currentLang == "ar") "درع الـ 72 ساعة" else "72h Shield",
                            valueText = "$available72hShields",
                            accent = amberTone,
                            isDarkTheme = isDarkTheme
                        )
                        ShieldReadOnlyCountRow(
                            label = if (currentLang == "ar") "درع الـ 7 أيام (تلقائي)" else "7-Day Shield (Auto)",
                            valueText = if (isStreakShieldActive && activeShieldType == ActiveShieldType.SHIELD_7D_AUTO) {
                                if (currentLang == "ar") "نشط (1)" else "Active (1)"
                            } else {
                                "$sevenDayAutoShieldCount"
                            },
                            accent = goldTone,
                            isDarkTheme = isDarkTheme
                        )
                    }
                }
            }
        }

                // Luxury 3-stacked-lines Settings Menu Button at the outer right edge
                LuxurySettingsMenuButton(
                    onClick = onOpenSettings,
                    isDarkTheme = isDarkTheme,
                    isHapticEnabled = isHapticEnabled
                )
            }
        }
        }
    }
}

@Composable
private fun ShieldReadOnlyCountRow(
    label: String,
    valueText: String,
    accent: Color,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (isDarkTheme) Color(0xFFE2E8F0) else DayTextPrimary,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = valueText,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = accent
        )
    }
}

@Composable
fun LiquidGlassBottomBar(
    currentScreen: AppScreen,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    backdropRedrawTick: Long = 0L,
    onScreenSelected: (AppScreen) -> Unit
) {
    val dashColor = if (isDarkTheme) NeonCyan else DayCyan
    val invColor = if (isDarkTheme) NeonEmerald else DayEmerald
    val tasksColor = if (isDarkTheme) NeonAqua else DayCyan
    val roadmapColor = if (isDarkTheme) NeonAmber else DayOrange

    val navGlassFill = if (isDarkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xB20D1526),
                Color(0xA6080E1B),
                Color(0xBC040811)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xEBFFFFFF),
                Color(0xD6F1F6FC)
            )
        )
    }

    val navGlassBorder = if (isDarkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x68FFFFFF),
                Color(0x22FFFFFF),
                Color(0x3C38BDF8)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0x4D0284C7),
                Color(0x6ECBD5E1)
            )
        )
    }

    val glassConfig = LocalLiquidGlassConfig.current
    val backdropCapture = LocalAppBackdropCapture.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("bottom_bar_outer_container")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (glassConfig.customGlassEnabled) {
                        Modifier.liquidGlassBackdropRefraction(
                            backdropLayer = backdropCapture?.layer,
                            backdropCoordsProvider = backdropCapture?.getRootCoordinates,
                            backdropReadyProvider = backdropCapture?.isReady,
                            cornerRadiusDp = glassConfig.cornerRadiusDp.dp,
                            config = glassConfig,
                            accentColor = dashColor,
                            isDarkTheme = isDarkTheme,
                            redrawTickProvider = { backdropRedrawTick to currentScreen }
                        )
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(26.dp))
                            .background(navGlassFill)
                            .border(0.95.dp, navGlassBorder, RoundedCornerShape(26.dp))
                    }
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                icon = Icons.Default.Home,
                label = stringResource(R.string.nav_home),
                isSelected = currentScreen == AppScreen.HOME,
                activeColor = dashColor,
                isDarkTheme = isDarkTheme,
                testTag = "nav_tab_home",
                onClick = { onScreenSelected(AppScreen.HOME) },
                modifier = Modifier.weight(1f)
            )

            BottomNavItem(
                icon = Icons.Default.Inventory2,
                label = stringResource(R.string.nav_inventory),
                isSelected = currentScreen == AppScreen.INVENTORY,
                activeColor = invColor,
                isDarkTheme = isDarkTheme,
                testTag = "nav_tab_inventory",
                onClick = { onScreenSelected(AppScreen.INVENTORY) },
                modifier = Modifier.weight(1f)
            )

            BottomNavItem(
                icon = Icons.Default.TaskAlt,
                label = stringResource(R.string.nav_tasks),
                isSelected = currentScreen == AppScreen.TASKS,
                activeColor = tasksColor,
                isDarkTheme = isDarkTheme,
                testTag = "nav_tab_tasks",
                onClick = { onScreenSelected(AppScreen.TASKS) },
                modifier = Modifier.weight(1f)
            )

            BottomNavItem(
                icon = Icons.Default.Timeline,
                label = stringResource(R.string.roadmap_nav_title),
                isSelected = currentScreen == AppScreen.ROADMAP,
                activeColor = roadmapColor,
                isDarkTheme = isDarkTheme,
                testTag = "nav_tab_roadmap",
                onClick = { onScreenSelected(AppScreen.ROADMAP) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    activeColor: Color,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) {
            activeColor.copy(alpha = if (isDarkTheme) 0.20f else 0.16f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(160),
        label = "nav_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            activeColor.copy(alpha = if (isDarkTheme) 0.72f else 0.65f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(160),
        label = "nav_border"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) {
            activeColor
        } else if (isDarkTheme) {
            Color(0xFFB6C2D4)
        } else {
            Color(0xFF475569)
        },
        animationSpec = tween(160),
        label = "nav_tint"
    )

    val glassConfig = LocalLiquidGlassConfig.current
    val navItemCorner = if (glassConfig.customGlassEnabled) {
        (glassConfig.cornerRadiusDp * 0.68f).coerceIn(8f, 20f).dp
    } else {
        18.dp
    }
    Box(
        modifier = modifier
            .height(48.dp)
            .minimumInteractiveComponentSize()
            .then(
                if (glassConfig.customGlassEnabled && isSelected) {
                    Modifier.liquidGlassSurface(
                        accentColor = activeColor,
                        isDarkTheme = isDarkTheme,
                        isButton = true,
                        selected = true,
                        cornerRadiusOverrideDp = navItemCorner
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(navItemCorner))
                        .background(bgColor)
                        .border(0.9.dp, borderColor, RoundedCornerShape(navItemCorner))
                }
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clipToBounds()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
            AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn(tween(150)) + expandHorizontally(tween(170)),
                exit = fadeOut(tween(110)) + shrinkHorizontally(tween(140))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = label,
                        color = iconTint,
                        fontFamily = com.example.ui.theme.PlusJakartaSans,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
