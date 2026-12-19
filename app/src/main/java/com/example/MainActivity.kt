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
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.ui.draw.shadow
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
import com.example.data.profile.ProfileManager
import com.example.ui.components.AppBackdropCapture
import com.example.ui.components.AppearanceSettingsSheet
import com.example.ui.components.FullscreenFingerprintUnlockScreen
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassBottomBar
import com.example.ui.components.LiquidGlassLabSheet
import com.example.ui.components.LiquidGlassTopBar
import com.example.ui.components.LocalAppBackdropCapture
import com.example.ui.components.NeonAqua
import com.example.ui.components.RecordsDashboardExpandablePanel
import com.example.ui.components.SettingsSideDrawer
import com.example.ui.components.UpdateModalHost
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
import com.example.ui.screens.StrikerEditLocationsScreen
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
    STRIKER_EDIT_LOCATIONS,
    INVENTORY,
    STRIKE,
    COMPARISON,
    FLAME,
    FLAME_RULES,
    FLAME_ACTIVITY_LOG,
    DEVIATIONS,
    TASKS,
    ROADMAP,
    KNOWLEDGE_GRAPH,
    PROFILE,
    ACCOUNT_INFO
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
        if (BuildConfig.DEBUG) {
            installCrashDiagnosticHandler()
            if (!isRobolectricRuntime()) {
                lastCrashTraceState.value = runCatching {
                    applicationContext.getSharedPreferences(CRASH_DIAG_PREFS, Context.MODE_PRIVATE)
                        .getString(KEY_LAST_CRASH_TRACE, null)
                        ?.takeIf { it.isNotBlank() }
                }.getOrNull()
            }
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
            val isScreenshotBlockingEnabled by viewModel.isScreenshotBlockingEnabled.collectAsStateWithLifecycle()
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
            LaunchedEffect(currentUser?.uid, currentUser?.photoUrl) {
                currentUser?.let { user ->
                    ProfileManager.updateGooglePhotoUrl(applicationContext, user.photoUrl?.toString())
                    viewModel.onUserAuthenticated(user.uid)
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
                val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, isScreenSecureRequired) {
                    fun applySecureFlag() {
                        runCatching {
                            val hasSecureFlag = (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
                            if (isScreenSecureRequired && !hasSecureFlag) {
                                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            } else if (!isScreenSecureRequired && hasSecureFlag) {
                                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            }
                        }
                    }
                    applySecureFlag()
                    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                            applySecureFlag()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
            }

            val locale = when (currentLang) {
                "ar" -> Locale.forLanguageTag("ar")
                "fr" -> Locale.forLanguageTag("fr")
                else -> Locale.forLanguageTag("en")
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
                    liquidGlassConfig = liquidGlassConfig
                ) {
                    if (!isAuthSatisfied) {
                        ObsidianAuthScreen(
                            currentLang = currentLang,
                            isDarkTheme = isDarkTheme,
                            allowAutoSignIn = !suppressAutoSignIn,
                            onSelectLanguage = { viewModel.setLanguage(it) },
                            onToggleTheme = {
                                viewModel.setThemeMode(
                                    if (isDarkTheme) AppThemeMode.LIGHT else AppThemeMode.DARK
                                )
                            },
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
                                            authScope.launch {
                                                try {
                                                    when (val gate = viewModel.syncAllBeforeSignOut()) {
                                                        is IndividualViewModel.SignOutSyncResult.Blocked -> {
                                                            viewModel.notifyMessage(gate.reason)
                                                        }
                                                        is IndividualViewModel.SignOutSyncResult.Allowed -> {
                                                            suppressAutoSignIn = true
                                                            // Wait deterministically for drawer/dialog windows to detach across two frames before unmounting
                                                            kotlinx.coroutines.yield()
                                                            withFrameNanos { }
                                                            viewModel.wipeAllLocalDataAfterSignOut()
                                                            GoogleAuthManager.signOut(applicationContext) {
                                                                ProfileManager.updateGooglePhotoUrl(applicationContext, null)
                                                            }
                                                            currentUser = null
                                                        }
                                                    }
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

                    if (isSigningOut) {
                        androidx.compose.ui.window.Dialog(
                            onDismissRequest = {},
                            properties = androidx.compose.ui.window.DialogProperties(
                                dismissOnBackPress = false,
                                dismissOnClickOutside = false
                            )
                        ) {
                            androidx.compose.material3.Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
                                color = if (isDarkTheme) com.example.ui.theme.CosmicDarkBg else com.example.ui.theme.DayGlassBg,
                                tonalElevation = 6.dp
                            ) {
                                androidx.compose.foundation.layout.Row(
                                    modifier = Modifier
                                        .padding(horizontal = 22.dp, vertical = 20.dp)
                                        .testTag("sign_out_syncing_dialog"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)
                                ) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.5.dp
                                    )
                                    Text(
                                        text = when (currentLang) {
                                            "ar" -> "جاري مزامنة ورفع البيانات قبل تسجيل الخروج…"
                                            "fr" -> "Synchronisation avant déconnexion…"
                                            else -> "Syncing all data before signing out…"
                                        },
                                        fontSize = 13.sp,
                                        color = if (isDarkTheme) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black
                                    )
                                }
                            }
                        }
                    }

                    val savedCrashTrace by lastCrashTraceState
                    if (BuildConfig.DEBUG && !savedCrashTrace.isNullOrBlank()) {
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
    // 0f = Full-screen First-Strike Heatmap, 1f = Main Application Pages (Home initial screen)
    val heatmapCurtainProgress = remember { Animatable(1f) }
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

    // Hardware/gesture BackHandler: HOME (1f) is the root/main screen; Back from Heatmap returns to HOME, and secondary screens navigate back cleanly
    BackHandler(enabled = showHeatmapEntry) {
        animateCurtainTo(1f)
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.STRIKES_LOG) {
        currentScreen = AppScreen.STRIKER_DETAIL
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.STRIKER_EDIT_LOCATIONS) {
        strikerDetailInitialTab = com.example.ui.screens.StrikerDetailTab.LOCATIONS
        currentScreen = AppScreen.STRIKER_DETAIL
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.STRIKER_DETAIL) {
        currentScreen = strikerDetailReturnScreen
    }
    BackHandler(enabled = !showHeatmapEntry && currentScreen == AppScreen.ACCOUNT_INFO) {
        currentScreen = AppScreen.PROFILE
    }
    BackHandler(enabled = !showHeatmapEntry && (currentScreen == AppScreen.FLAME_RULES || currentScreen == AppScreen.FLAME_ACTIVITY_LOG)) {
        currentScreen = AppScreen.FLAME
    }
    BackHandler(
        enabled = !showHeatmapEntry &&
            currentScreen != AppScreen.HOME &&
            currentScreen != AppScreen.STRIKER_DETAIL &&
            currentScreen != AppScreen.STRIKES_LOG &&
            currentScreen != AppScreen.STRIKER_EDIT_LOCATIONS &&
            currentScreen != AppScreen.ACCOUNT_INFO &&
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
                if (currentScreen != AppScreen.KNOWLEDGE_GRAPH) {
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
                }
            },
            bottomBar = {
                if (currentScreen != AppScreen.STRIKER_DETAIL &&
                    currentScreen != AppScreen.STRIKES_LOG &&
                    currentScreen != AppScreen.STRIKER_EDIT_LOCATIONS &&
                    currentScreen != AppScreen.ACCOUNT_INFO &&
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
                val topBlurHeight = if (currentScreen == AppScreen.KNOWLEDGE_GRAPH) {
                    0.dp
                } else {
                    innerPadding.calculateTopPadding() + 20.dp
                }
                val bottomBlurHeight = if (currentScreen == AppScreen.KNOWLEDGE_GRAPH) {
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
                        onOpenHeatmap = { animateCurtainTo(0f) },
                        onOpenFlame = { currentScreen = AppScreen.FLAME },
                        onLongPressFlame = { showStartDateDialog = true },
                        onOpenDeviations = { currentScreen = AppScreen.DEVIATIONS },
                        onOpenComparison = { currentScreen = AppScreen.COMPARISON },
                        onOpenRecords = { currentScreen = AppScreen.DASHBOARD },
                        onOpenAddStrike = { currentScreen = AppScreen.STRIKE },
                        onOpenRoadmap = { currentScreen = AppScreen.ROADMAP },
                        onOpenKnowledgeGraph = { currentScreen = AppScreen.KNOWLEDGE_GRAPH },
                        onOpenProfile = { currentScreen = AppScreen.PROFILE },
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

                    AppScreen.STRIKER_DETAIL -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = strikerDetailReturnScreen }
                        )
                    } else StrikerDetailScreen(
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
                        onNavigateToEditLocations = { id ->
                            selectedStrikerDetailId = id
                            strikerDetailInitialTab = com.example.ui.screens.StrikerDetailTab.LOCATIONS
                            currentScreen = AppScreen.STRIKER_EDIT_LOCATIONS
                        },
                        onTabChanged = { tab ->
                            strikerDetailInitialTab = tab
                        },
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.STRIKES_LOG -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = AppScreen.STRIKER_DETAIL }
                        )
                    } else StrikesLogScreen(
                        individualId = selectedStrikerDetailId ?: 0L,
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = AppScreen.STRIKER_DETAIL },
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.STRIKER_EDIT_LOCATIONS -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = {
                                strikerDetailInitialTab = com.example.ui.screens.StrikerDetailTab.LOCATIONS
                                currentScreen = AppScreen.STRIKER_DETAIL
                            }
                        )
                    } else StrikerEditLocationsScreen(
                        individualId = selectedStrikerDetailId ?: 0L,
                        viewModel = viewModel,
                        onNavigateBack = {
                            strikerDetailInitialTab = com.example.ui.screens.StrikerDetailTab.LOCATIONS
                            currentScreen = AppScreen.STRIKER_DETAIL
                        },
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.INVENTORY -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = AppScreen.PROFILE }
                        )
                    } else InventoryScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.STRIKE -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = AppScreen.HOME }
                        )
                    } else StrikeScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        onNavigateBack = { currentScreen = AppScreen.HOME }
                    )

                    AppScreen.COMPARISON -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = AppScreen.HOME }
                        )
                    } else ComparisonScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        onNavigateBack = { currentScreen = AppScreen.HOME }
                    )

                    AppScreen.FLAME -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = AppScreen.HOME }
                        )
                    } else FlameScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        onOpenRules = { currentScreen = AppScreen.FLAME_RULES },
                        onOpenActivityLog = { currentScreen = AppScreen.FLAME_ACTIVITY_LOG }
                    )

                    AppScreen.FLAME_RULES -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = AppScreen.FLAME }
                        )
                    } else FlameRulesScreen(
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = AppScreen.FLAME },
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.FLAME_ACTIVITY_LOG -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = AppScreen.FLAME }
                        )
                    } else FlameActivityLogScreen(
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = AppScreen.FLAME },
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.DEVIATIONS -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = AppScreen.HOME }
                        )
                    } else DeviationsScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.TASKS -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = AppScreen.HOME }
                        )
                    } else TasksScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        initialTab = tasksHubTab,
                        onTabChanged = { tasksHubTab = it }
                    )

                    AppScreen.ROADMAP -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = AppScreen.HOME }
                        )
                    } else RoadmapScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        initialMainTab = roadmapMainTab,
                        onMainTabChanged = { roadmapMainTab = it }
                    )

                    AppScreen.KNOWLEDGE_GRAPH -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = AppScreen.HOME }
                        )
                    } else com.example.ui.screens.KnowledgeGraphScreen(
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = AppScreen.HOME },
                        onOpenStrikerDetail = { personId ->
                            selectedStrikerDetailId = personId
                            strikerDetailReturnScreen = AppScreen.KNOWLEDGE_GRAPH
                            strikerDetailInitialTab = com.example.ui.screens.StrikerDetailTab.SPECS
                            currentScreen = AppScreen.STRIKER_DETAIL
                        },
                        isDarkTheme = isDarkTheme
                    )

                    AppScreen.PROFILE -> com.example.ui.screens.ProfileScreen(
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = AppScreen.HOME },
                        onOpenInventory = { currentScreen = AppScreen.INVENTORY },
                        onOpenAccountInfo = { currentScreen = AppScreen.ACCOUNT_INFO },
                        isDarkTheme = isDarkTheme,
                        onSignOut = onSignOut
                    )

                    AppScreen.ACCOUNT_INFO -> if (!isNetworkOnline) {
                        com.example.ui.components.OfflineAppScreenShimmerSkeleton(
                            screen = screen,
                            isDarkTheme = isDarkTheme,
                            onNavigateBack = { currentScreen = AppScreen.PROFILE }
                        )
                    } else com.example.ui.screens.AccountInfoScreen(
                        viewModel = viewModel,
                        onNavigateBack = { currentScreen = AppScreen.PROFILE },
                        isDarkTheme = isDarkTheme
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

    UpdateModalHost(
        viewModel = viewModel,
        currentLang = currentLang,
        showSettingsDialog = showSettingsDialog,
        onCloseSettings = { showSettingsDialog = false }
    )
}
