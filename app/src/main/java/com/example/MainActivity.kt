package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.WindowManager
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.profile.ProfileManager
import com.example.data.remote.GoogleAuthManager
import com.example.data.workflow.GrandGConstants
import com.example.data.workflow.WorkflowCloudService
import com.example.data.workflow.WorkflowJoinResult
import com.example.data.workflow.WorkflowSessionManager
import com.example.ui.components.FullscreenFingerprintUnlockScreen
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.ObsidianPortalIntroOverlay
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.screens.GrandGConsoleScreen
import com.example.ui.screens.ObsidianAuthScreen
import com.example.ui.screens.WorkflowQrGateScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CosmicDarkBg
import com.example.ui.theme.DayGlassBg
import com.example.ui.theme.LocalAppHapticEnabled
import com.example.ui.theme.StrikePulseTheme
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.CallNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Locale

enum class AppScreen {
    HOME,
    DASHBOARD,
    RECORDS_DASHBOARD,
    TOP_LEADERBOARD,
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
    ACCOUNT_INFO,
    TITLES_MANAGER,
    GRAND_G_CONSOLE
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

    private val isDebuggableBuild: Boolean
        get() = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    private suspend fun bootstrapGrandGMaster(
        workflowCloudService: WorkflowCloudService,
        user: FirebaseUser
    ): String {
        val masterName = runCatching {
            workflowCloudService.ensureGrandGMasterWorkflow(user).getOrNull()?.name
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: GrandGConstants.MASTER_WORKFLOW_NAME
        runCatching {
            workflowCloudService.migrateLegacyUserDataToGrandG(uid = user.uid, force = false)
        }
        return masterName
    }

    private fun installCrashDiagnosticHandler() {
        if (!isDebuggableBuild || isRobolectricRuntime() || isCrashHandlerInstalled) return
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
        if (isDebuggableBuild && !isRobolectricRuntime()) {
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
            var showPortalIntro by rememberSaveable { mutableStateOf(!isRobolectric) }
            var hasEnteredWorkflowThisLaunch by rememberSaveable { mutableStateOf(isRobolectric) }
            if (!isRobolectric) {
                remember {
                    WorkflowSessionManager.ensureLoaded(applicationContext)
                    true
                }
            }
            val workflowState by WorkflowSessionManager.state.collectAsStateWithLifecycle()
            val workflowCloudService = remember { WorkflowCloudService(applicationContext) }
            var currentUser by remember {
                mutableStateOf<FirebaseUser?>(
                    if (isRobolectric) null else runCatching { Firebase.auth.currentUser }.getOrNull()
                )
            }
            var suppressAutoSignIn by remember { mutableStateOf(false) }
            var isSigningOut by remember { mutableStateOf(false) }
            var isSwitchingWorkflow by remember { mutableStateOf(false) }
            var isVerifyingWorkflowAccess by remember { mutableStateOf(false) }
            var gateErrorBanner by remember { mutableStateOf<String?>(null) }
            var notAdminDialogMessage by remember { mutableStateOf<String?>(null) }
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
                // Cold-start guard: recover Grand G master session (including stale pre-lockdown child workflow IDs)
                // or sign out unverified legacy non-admin sessions
                LaunchedEffect(Unit) {
                    val existing = runCatching { Firebase.auth.currentUser }.getOrNull()
                    if (existing != null) {
                        val session = WorkflowSessionManager.state.value
                        if (session.needsAdminMasterRecovery(existing.email)) {
                            if (session.activeWorkflowId.isNotBlank() &&
                                session.activeWorkflowId != GrandGConstants.MASTER_WORKFLOW_ID
                            ) {
                                viewModel.wipeAllLocalDataAfterSignOut()
                            }
                            val masterName = bootstrapGrandGMaster(workflowCloudService, existing)
                            WorkflowSessionManager.activateSession(
                                context = applicationContext,
                                workflowId = GrandGConstants.MASTER_WORKFLOW_ID,
                                workflowName = masterName,
                                isGrandG = true
                            )
                        } else if (!GrandGConstants.isGrandGEmail(existing.email) && !session.isVerifiedForSession) {
                            GoogleAuthManager.signOut(applicationContext) {
                                ProfileManager.updateGooglePhotoUrl(applicationContext, null)
                            }
                            WorkflowSessionManager.clearSessionOnSignOut(applicationContext)
                            currentUser = null
                        }
                    }
                }
            }
            val isAuthSatisfied = (currentUser != null && workflowState.isVerifiedForSession) || isRobolectric
            LaunchedEffect(currentUser?.uid, currentUser?.displayName, currentUser?.email, currentUser?.photoUrl, workflowState.activeWorkflowId, workflowState.isVerifiedForSession) {
                val user = currentUser
                if (user != null &&
                    workflowState.isVerifiedForSession &&
                    !workflowState.isAdminBlockedOnNonMasterWorkflow(user.email)
                ) {
                    ProfileManager.updateGooglePhotoUrl(applicationContext, user.photoUrl?.toString())
                    ProfileManager.syncGoogleAccountNameIfDefault(
                        applicationContext,
                        displayName = user.displayName,
                        email = user.email
                    )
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
                    Box(modifier = Modifier.fillMaxSize()) {
                    if (!isAuthSatisfied) {
                        if (workflowState.pendingInviteCode.isBlank()) {
                            WorkflowQrGateScreen(
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                errorBanner = gateErrorBanner,
                                notAdminDialogMessage = notAdminDialogMessage,
                                onDismissNotAdminDialog = { notAdminDialogMessage = null },
                                onClearError = { gateErrorBanner = null },
                                onCodeAccepted = { normalizedCode ->
                                    gateErrorBanner = null
                                    suppressAutoSignIn = false
                                    WorkflowSessionManager.setPendingInviteCode(applicationContext, normalizedCode)
                                },
                                onAdminAuthenticated = { signedInUser ->
                                    if (!isVerifyingWorkflowAccess) {
                                        isVerifyingWorkflowAccess = true
                                        authScope.launch {
                                            try {
                                                if (GrandGConstants.isGrandGEmail(signedInUser.email)) {
                                                    val prevWfId = WorkflowSessionManager.state.value.activeWorkflowId
                                                    if (prevWfId.isNotBlank() && prevWfId != GrandGConstants.MASTER_WORKFLOW_ID) {
                                                        viewModel.wipeAllLocalDataAfterSignOut()
                                                    }
                                                    val masterName = bootstrapGrandGMaster(workflowCloudService, signedInUser)
                                                    gateErrorBanner = null
                                                    notAdminDialogMessage = null
                                                    suppressAutoSignIn = false
                                                    hasEnteredWorkflowThisLaunch = false
                                                    WorkflowSessionManager.activateSession(
                                                        context = applicationContext,
                                                        workflowId = GrandGConstants.MASTER_WORKFLOW_ID,
                                                        workflowName = masterName,
                                                        isGrandG = true
                                                    )
                                                    currentUser = signedInUser
                                                    viewModel.onUserAuthenticated(signedInUser.uid)
                                                } else {
                                                    GoogleAuthManager.signOut(applicationContext) {
                                                        ProfileManager.updateGooglePhotoUrl(applicationContext, null)
                                                    }
                                                    WorkflowSessionManager.clearSessionOnSignOut(applicationContext)
                                                    currentUser = null
                                                    notAdminDialogMessage = when (currentLang) {
                                                        "ar" -> "أنت لست Admin — هذا الحساب غير مخوّل للدخول إلى لوحة الإدارة العليا."
                                                        "fr" -> "Vous n'êtes pas Admin — ce compte n'est pas autorisé."
                                                        else -> "You are not an Admin — this account is not authorized for Grand G access."
                                                    }
                                                }
                                            } finally {
                                                isVerifyingWorkflowAccess = false
                                            }
                                        }
                                    }
                                }
                            )
                        } else {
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
                                onBackToQrGate = {
                                    WorkflowSessionManager.clearPendingInviteCode(applicationContext)
                                },
                                onAuthenticated = { signedInUser ->
                                    if (!isVerifyingWorkflowAccess) {
                                        isVerifyingWorkflowAccess = true
                                        authScope.launch {
                                            try {
                                                if (GrandGConstants.isGrandGEmail(signedInUser.email)) {
                                                    val prevWfId = WorkflowSessionManager.state.value.activeWorkflowId
                                                    if (prevWfId.isNotBlank() && prevWfId != GrandGConstants.MASTER_WORKFLOW_ID) {
                                                        viewModel.wipeAllLocalDataAfterSignOut()
                                                    }
                                                    val masterName = bootstrapGrandGMaster(workflowCloudService, signedInUser)
                                                    gateErrorBanner = null
                                                    suppressAutoSignIn = false
                                                    hasEnteredWorkflowThisLaunch = false
                                                    WorkflowSessionManager.activateSession(
                                                        context = applicationContext,
                                                        workflowId = GrandGConstants.MASTER_WORKFLOW_ID,
                                                        workflowName = masterName,
                                                        isGrandG = true
                                                    )
                                                    currentUser = signedInUser
                                                    viewModel.onUserAuthenticated(signedInUser.uid)
                                                } else {
                                                    when (val join = workflowCloudService.verifyAndJoinWorkflowWithCode(
                                                        user = signedInUser,
                                                        rawCode = workflowState.pendingInviteCode,
                                                        lang = currentLang
                                                    )) {
                                                        is WorkflowJoinResult.Success -> {
                                                            gateErrorBanner = null
                                                            suppressAutoSignIn = false
                                                            WorkflowSessionManager.activateSession(
                                                                context = applicationContext,
                                                                workflowId = join.workflowId,
                                                                workflowName = join.workflowName,
                                                                isGrandG = join.isGrandG
                                                            )
                                                            currentUser = signedInUser
                                                            viewModel.onUserAuthenticated(signedInUser.uid)
                                                        }
                                                        is WorkflowJoinResult.Denied -> {
                                                            GoogleAuthManager.signOut(applicationContext) {
                                                                ProfileManager.updateGooglePhotoUrl(applicationContext, null)
                                                            }
                                                            WorkflowSessionManager.clearPendingInviteCode(applicationContext)
                                                            WorkflowSessionManager.recordFailedGateAttempt(applicationContext)
                                                            currentUser = null
                                                            gateErrorBanner = join.reason
                                                        }
                                                    }
                                                }
                                            } finally {
                                                isVerifyingWorkflowAccess = false
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    } else if (!isAppUnlocked) {
                        LiquidGlassBackground(darkTheme = isDarkTheme) {
                            val isHapticEnabled by viewModel.isHapticFeedbackEnabled
                            FullscreenFingerprintUnlockScreen(
                                onUnlockSuccess = { viewModel.unlockWithFingerprint() },
                                isHapticEnabled = isHapticEnabled
                            )
                        }
                    } else {
                        val isGrandGAccount = !isRobolectric &&
                            currentUser != null &&
                            GrandGConstants.isGrandGEmail(currentUser?.email)
                        val handleSignOut: () -> Unit = {
                            if (!isSigningOut) {
                                isSigningOut = true
                                authScope.launch {
                                    try {
                                        val isStuckNonMasterAdmin = currentUser?.let {
                                            WorkflowSessionManager.state.value.isAdminBlockedOnNonMasterWorkflow(it.email)
                                        } == true
                                        val gate = if (isStuckNonMasterAdmin) {
                                            IndividualViewModel.SignOutSyncResult.Allowed
                                        } else {
                                            viewModel.syncAllBeforeSignOut()
                                        }
                                        when (gate) {
                                            is IndividualViewModel.SignOutSyncResult.Blocked -> {
                                                viewModel.notifyMessage(gate.reason)
                                            }
                                            is IndividualViewModel.SignOutSyncResult.Allowed -> {
                                                suppressAutoSignIn = true
                                                // Wait deterministically for drawer/dialog windows to detach across two frames before unmounting
                                                yield()
                                                withFrameNanos { }
                                                viewModel.wipeAllLocalDataAfterSignOut()
                                                WorkflowSessionManager.clearSessionOnSignOut(applicationContext)
                                                GoogleAuthManager.signOut(applicationContext) {
                                                    ProfileManager.updateGooglePhotoUrl(applicationContext, null)
                                                }
                                                currentUser = null
                                                hasEnteredWorkflowThisLaunch = false
                                            }
                                        }
                                    } finally {
                                        isSigningOut = false
                                    }
                                }
                            }
                        }
                        val handleSwitchWorkflow: (String, String) -> Unit = { targetWfId, targetWfName ->
                            val activeUser = currentUser
                            if (activeUser != null && GrandGConstants.isGrandGEmail(activeUser.email)) {
                                if (targetWfId != GrandGConstants.MASTER_WORKFLOW_ID) {
                                    // Admin cannot enter private content of child workflows
                                } else if (targetWfId == workflowState.activeWorkflowId) {
                                    hasEnteredWorkflowThisLaunch = true
                                } else if (!isSwitchingWorkflow) {
                                    isSwitchingWorkflow = true
                                    authScope.launch {
                                        try {
                                            // Never push stale local data into a non-master/child workflow Admin cannot access
                                            yield()
                                            withFrameNanos { }
                                            viewModel.wipeAllLocalDataAfterSignOut()
                                            val masterName = bootstrapGrandGMaster(workflowCloudService, activeUser)
                                            WorkflowSessionManager.activateSession(
                                                context = applicationContext,
                                                workflowId = GrandGConstants.MASTER_WORKFLOW_ID,
                                                workflowName = targetWfName.ifBlank { masterName },
                                                isGrandG = true
                                            )
                                            viewModel.onUserAuthenticated(activeUser.uid)
                                            hasEnteredWorkflowThisLaunch = true
                                        } finally {
                                            isSwitchingWorkflow = false
                                        }
                                    }
                                }
                            } else {
                                hasEnteredWorkflowThisLaunch = true
                            }
                        }

                        if (isGrandGAccount && !isSigningOut && !hasEnteredWorkflowThisLaunch) {
                            GrandGConsoleScreen(
                                viewModel = viewModel,
                                onNavigateBack = { hasEnteredWorkflowThisLaunch = true },
                                onEnterWorkflow = handleSwitchWorkflow,
                                isLauncherMode = true,
                                onSignOut = handleSignOut,
                                isDarkTheme = isDarkTheme
                            )
                        } else {
                            key("${currentUser?.uid ?: "local"}|${workflowState.activeWorkflowId}") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(if (isDarkTheme) CosmicDarkBg else DayGlassBg)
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
                                        onSwitchWorkflow = handleSwitchWorkflow,
                                        onReturnToWorkflows = if (isGrandGAccount) {
                                            { hasEnteredWorkflowThisLaunch = false }
                                        } else null,
                                        onSignOut = handleSignOut
                                    )
                                }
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
                    if (showPortalIntro) {
                        ObsidianPortalIntroOverlay(
                            isDarkTheme = isDarkTheme,
                            isHapticEnabled = isHapticEnabledState,
                            onFinished = { showPortalIntro = false }
                        )
                    }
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
