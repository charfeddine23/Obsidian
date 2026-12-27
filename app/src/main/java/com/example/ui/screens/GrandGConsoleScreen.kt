package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.profile.ProfileManager
import com.example.data.workflow.GrandGConstants
import com.example.data.workflow.LegacyMigrationReport
import com.example.data.workflow.WorkflowCloudService
import com.example.data.workflow.WorkflowLinkInfo
import com.example.data.workflow.WorkflowMemberSummary
import com.example.data.workflow.WorkflowSessionManager
import com.example.data.workflow.WorkflowSummary
import com.example.ui.components.AppearanceSettingsSheet
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassLabSheet
import com.example.ui.components.SettingsSideDrawer
import com.example.ui.components.TopBottomEdgeFadeBlurOverlay
import com.example.ui.components.WorkflowQrDialog
import com.example.ui.components.edgeFadeInBlur
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun GrandGConsoleScreen(
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
    onEnterWorkflow: (workflowId: String, workflowName: String) -> Unit,
    isLauncherMode: Boolean = false,
    onSignOut: (() -> Unit)? = null,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layoutDirection = LocalLayoutDirection.current
    val rtlSign = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val sessionState by WorkflowSessionManager.state.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val palette = rememberEditorialProfilePalette(isDarkTheme)

    val goldPrimary = if (isDarkTheme) Color(0xFFF59E0B) else Color(0xFFB45309)
    val goldSoft = Color(0xFFF59E0B)
    val cloudService = remember(context) { WorkflowCloudService(context.applicationContext) }
    var currentUser by remember {
        mutableStateOf<FirebaseUser?>(
            if (isRobolectricRuntime()) null else runCatching { Firebase.auth.currentUser }.getOrNull()
        )
    }
    if (!isRobolectricRuntime()) {
        DisposableEffect(Unit) {
            val authInstance = runCatching { Firebase.auth }.getOrNull()
            if (authInstance == null) {
                onDispose { }
            } else {
                val listener = FirebaseAuth.AuthStateListener { fa ->
                    currentUser = fa.currentUser
                }
                runCatching { authInstance.addAuthStateListener(listener) }
                onDispose {
                    runCatching { authInstance.removeAuthStateListener(listener) }
                }
            }
        }
    }
    val isAuthorizedGrandG = GrandGConstants.isGrandGEmail(currentUser?.email) ||
        (isRobolectricRuntime() && sessionState.isGrandG)
    val rawProfileName by ProfileManager.userName.collectAsStateWithLifecycle()
    val equippedAvatar by ProfileManager.equippedAvatar.collectAsStateWithLifecycle()
    val storedGooglePhotoUrl by ProfileManager.googlePhotoUrl.collectAsStateWithLifecycle()
    val useGoogleAccountPhoto by ProfileManager.useGoogleAccountPhoto.collectAsStateWithLifecycle()
    val resolvedGooglePhotoUrl = storedGooglePhotoUrl?.takeIf { it.isNotBlank() }
        ?: currentUser?.photoUrl?.toString()?.takeIf { it.isNotBlank() }
    val greetingName = remember(rawProfileName, currentUser) {
        ProfileManager.resolveDisplayName(
            rawProfileName = rawProfileName,
            googleDisplayName = currentUser?.displayName,
            googleEmail = currentUser?.email,
            fallback = "Grand G"
        )
    }

    var activeTab by rememberSaveable { mutableStateOf(GrandMasterTab.WORKFLOWS) }
    var workflows by remember { mutableStateOf<List<WorkflowSummary>>(emptyList()) }
    var isBusyAction by remember { mutableStateOf(false) }
    var errorBanner by remember { mutableStateOf<String?>(null) }
    var infoBanner by remember { mutableStateOf<String?>(null) }

    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    var showSettingsDrawer by remember { mutableStateOf(false) }
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showLiquidGlassLab by remember { mutableStateOf(false) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var qrPreviewWorkflow by remember { mutableStateOf<WorkflowSummary?>(null) }
    var membersDialogWorkflow by remember { mutableStateOf<WorkflowSummary?>(null) }
    var membersList by remember { mutableStateOf<List<WorkflowMemberSummary>>(emptyList()) }
    var isLoadingMembers by remember { mutableStateOf(false) }
    var pendingRenameWorkflow by remember { mutableStateOf<WorkflowSummary?>(null) }
    var pendingDeleteWorkflow by remember { mutableStateOf<WorkflowSummary?>(null) }
    var pendingRegenWorkflow by remember { mutableStateOf<WorkflowSummary?>(null) }
    var pendingRegenUnlink by remember { mutableStateOf(true) }
    var selectedDetailsWorkflowId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailsLinkInfo by remember { mutableStateOf<WorkflowLinkInfo?>(null) }
    var isLoadingDetailsLinkInfo by remember { mutableStateOf(false) }
    var migrationReport by remember { mutableStateOf<LegacyMigrationReport?>(null) }

    fun openWorkflowDetails(wf: WorkflowSummary) {
        if (wf.isMaster) {
            onEnterWorkflow(wf.workflowId, wf.name)
            return
        }
        selectedDetailsWorkflowId = wf.workflowId
        errorBanner = null
        infoBanner = null
        detailsLinkInfo = null
        if (!isRobolectricRuntime() && isAuthorizedGrandG) {
            isLoadingDetailsLinkInfo = true
            scope.launch {
                cloudService.getWorkflowLinkInfo(wf)
                    .onSuccess { info ->
                        detailsLinkInfo = info
                        if (info.claimedByEmail.isNotBlank() || info.claimedByUid.isNotBlank()) {
                            workflows = workflows.map {
                                if (it.workflowId == wf.workflowId) {
                                    it.copy(linkedUid = info.claimedByUid, linkedEmail = info.claimedByEmail)
                                } else it
                            }
                        }
                    }
                    .onFailure { err -> errorBanner = err.localizedMessage }
                isLoadingDetailsLinkInfo = false
            }
        }
    }

    fun loadWorkflows() {
        if (isRobolectricRuntime() || !isAuthorizedGrandG) return
        scope.launch {
            errorBanner = null
            cloudService.listWorkflows()
                .onSuccess { list -> workflows = list }
                .onFailure { err ->
                    errorBanner = err.localizedMessage ?: when {
                        isAr -> "تعذر تحميل مساحات العمل"
                        isFr -> "Impossible de charger les workflows"
                        else -> "Failed to load workflows"
                    }
                }
        }
    }

    fun openMembers(wf: WorkflowSummary) {
        membersDialogWorkflow = wf
        membersList = emptyList()
        isLoadingMembers = true
        scope.launch {
            cloudService.listWorkflowMembers(wf.workflowId)
                .onSuccess { membersList = it }
                .onFailure { err -> errorBanner = err.localizedMessage }
            isLoadingMembers = false
        }
    }

    fun copyWorkflowCode(wf: WorkflowSummary) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Workflow Code", wf.accessCode))
        Toast.makeText(
            context,
            if (isAr) "تم نسخ الكود" else "Code copied",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun toggleFreeze(wf: WorkflowSummary) {
        scope.launch {
            isBusyAction = true
            errorBanner = null
            cloudService.setWorkflowActive(wf, !wf.isActive)
                .onSuccess {
                    workflows = workflows.map {
                        if (it.workflowId == wf.workflowId) it.copy(isActive = !wf.isActive) else it
                    }
                }
                .onFailure { errorBanner = it.localizedMessage }
            isBusyAction = false
        }
    }

    fun runMigration() {
        val user = currentUser ?: return
        scope.launch {
            isBusyAction = true
            errorBanner = null
            cloudService.migrateLegacyUserDataToGrandG(user.uid, force = false)
                .onSuccess { rep ->
                    migrationReport = rep
                    infoBanner = if (rep.skippedAlreadyPopulated) {
                        if (isAr) "المساحة الرئيسية تحتوي على بيانات بالفعل." else "Master workspace already populated."
                    } else {
                        if (isAr) "تم نسخ البيانات السابقة إلى المساحة الرئيسية بأمان." else "Legacy data copied safely."
                    }
                }
                .onFailure { errorBanner = it.localizedMessage }
            isBusyAction = false
        }
    }

    LaunchedEffect(isAuthorizedGrandG) {
        if (isAuthorizedGrandG && !isRobolectricRuntime()) {
            currentUser?.let { user -> cloudService.ensureGrandGMasterWorkflow(user) }
            loadWorkflows()
        }
    }

    val fallbackMasterName = if (sessionState.isMasterWorkflow && sessionState.activeWorkflowName.isNotBlank()) {
        sessionState.activeWorkflowName
    } else {
        GrandGConstants.MASTER_WORKFLOW_NAME
    }
    val displayedWorkflows = remember(workflows, fallbackMasterName, isAr, isFr) {
        if (workflows.any { it.isMaster || it.workflowId == GrandGConstants.MASTER_WORKFLOW_ID }) {
            workflows
        } else {
            listOf(
                WorkflowSummary(
                    workflowId = GrandGConstants.MASTER_WORKFLOW_ID,
                    name = fallbackMasterName,
                    description = when {
                        isAr -> "المساحة الرئيسية للمشرف الأعلى"
                        isFr -> "Espace principal Super Admin"
                        else -> "Super Admin Master Workspace"
                    },
                    isActive = true,
                    isMaster = true
                )
            ) + workflows
        }
    }
    val masterWorkflowName = displayedWorkflows
        .firstOrNull { it.isMaster || it.workflowId == GrandGConstants.MASTER_WORKFLOW_ID }
        ?.name
        ?.takeIf { it.isNotBlank() }
        ?: GrandGConstants.MASTER_WORKFLOW_NAME
    val selectedDetailsWorkflow = selectedDetailsWorkflowId?.let { id ->
        displayedWorkflows.firstOrNull { it.workflowId == id && !it.isMaster }
    }

    val totalCount = displayedWorkflows.size
    val activeCount = displayedWorkflows.count { it.isActive }
    val frozenCount = displayedWorkflows.count { !it.isActive }

    LiquidGlassBackground(darkTheme = isDarkTheme) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("grand_g_console_screen"),
            containerColor = Color.Transparent,
            topBar = {
                GrandMasterTopBar(
                    activeTab = activeTab,
                    isLauncherMode = isLauncherMode,
                    isAr = isAr,
                    isDarkTheme = isDarkTheme,
                    isHapticEnabled = isHapticEnabled,
                    palette = palette,
                    onBack = onNavigateBack,
                    onOpenSettings = { showSettingsDrawer = true },
                    equippedAvatar = equippedAvatar,
                    googlePhotoUrl = resolvedGooglePhotoUrl,
                    useGoogleAccountPhoto = useGoogleAccountPhoto
                )
            },
            bottomBar = {
                if (isAuthorizedGrandG && selectedDetailsWorkflow == null) {
                    GrandMasterBottomBar(
                        activeTab = activeTab,
                        isDarkTheme = isDarkTheme,
                        palette = palette,
                        onSelectTab = { activeTab = it }
                    )
                }
            }
        ) { innerPadding ->
            val topBlurHeight = innerPadding.calculateTopPadding() + 20.dp
            val bottomBlurHeight = if (isAuthorizedGrandG && selectedDetailsWorkflow == null) {
                innerPadding.calculateBottomPadding().coerceAtLeast(32.dp) + 22.dp
            } else {
                0.dp
            }
            val listContentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding().coerceAtLeast(32.dp) + 28.dp
            )

            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .edgeFadeInBlur(topHeight = topBlurHeight, bottomHeight = bottomBlurHeight)
                ) {
                    if (!isAuthorizedGrandG) {
                        GrandMasterDeniedState(
                            isAr = isAr,
                            isFr = isFr,
                            palette = palette,
                            onNavigateBack = onNavigateBack
                        )
                    } else if (selectedDetailsWorkflow != null) {
                        WorkflowDetailsView(
                            contentPadding = listContentPadding,
                            workflow = selectedDetailsWorkflow,
                            linkInfo = detailsLinkInfo,
                            isLoadingLinkInfo = isLoadingDetailsLinkInfo,
                            isBusy = isBusyAction,
                            isAr = isAr,
                            isFr = isFr,
                            isDarkTheme = isDarkTheme,
                            palette = palette,
                            goldPrimary = goldPrimary,
                            goldSoft = goldSoft,
                            errorBanner = errorBanner,
                            infoBanner = infoBanner,
                            onBack = {
                                selectedDetailsWorkflowId = null
                                detailsLinkInfo = null
                                errorBanner = null
                                infoBanner = null
                            },
                            onRename = { pendingRenameWorkflow = selectedDetailsWorkflow },
                            onToggleFreeze = { toggleFreeze(selectedDetailsWorkflow) },
                            onRegenerateOrUnlink = { shouldUnlink ->
                                pendingRegenUnlink = shouldUnlink
                                pendingRegenWorkflow = selectedDetailsWorkflow
                            },
                            onDelete = { pendingDeleteWorkflow = selectedDetailsWorkflow }
                        )
                    } else {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = {
                                val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                                (slideInHorizontally(tween(220)) { (it / 4) * direction * rtlSign } + fadeIn(tween(180)))
                                    .togetherWith(
                                        slideOutHorizontally(tween(180)) { -(it / 5) * direction * rtlSign } + fadeOut(tween(130))
                                    )
                            },
                            label = "grand_master_tab_transition"
                        ) { tab ->
                            when (tab) {
                                GrandMasterTab.CONSOLE -> {
                                    GrandMasterConsoleTabContent(
                                        contentPadding = listContentPadding,
                                        adminEmail = currentUser?.email.orEmpty(),
                                        totalCount = totalCount,
                                        activeCount = activeCount,
                                        frozenCount = frozenCount,
                                        isAr = isAr,
                                        isFr = isFr,
                                        isDarkTheme = isDarkTheme,
                                        palette = palette,
                                        goldPrimary = goldPrimary,
                                        goldSoft = goldSoft,
                                        isBusy = isBusyAction,
                                        hasUser = currentUser != null,
                                        errorBanner = errorBanner,
                                        infoBanner = infoBanner,
                                        migrationReport = migrationReport,
                                        onCreateWorkflowClick = { showCreateDialog = true },
                                        onOpenWorkflowsTab = { activeTab = GrandMasterTab.WORKFLOWS },
                                        onEnterMasterWorkflow = {
                                            onEnterWorkflow(
                                                GrandGConstants.MASTER_WORKFLOW_ID,
                                                masterWorkflowName
                                            )
                                        },
                                        onRunMigration = { runMigration() },
                                        masterWorkflowName = masterWorkflowName
                                    )
                                }

                                GrandMasterTab.WORKFLOWS -> {
                                    GrandMasterWorkflowsTabContent(
                                        contentPadding = listContentPadding,
                                        displayedWorkflows = displayedWorkflows,
                                        activeWorkflowId = sessionState.activeWorkflowId,
                                        isLauncherMode = isLauncherMode,
                                        isBusy = isBusyAction,
                                        isAr = isAr,
                                        isFr = isFr,
                                        isDarkTheme = isDarkTheme,
                                        palette = palette,
                                        goldPrimary = goldPrimary,
                                        goldSoft = goldSoft,
                                        errorBanner = errorBanner,
                                        infoBanner = infoBanner,
                                        greetingName = greetingName,
                                        onCreateWorkflowClick = { showCreateDialog = true },
                                        onCopyCode = ::copyWorkflowCode,
                                        onShowQr = { qrPreviewWorkflow = it },
                                        onEnterWorkflow = { wf -> onEnterWorkflow(wf.workflowId, wf.name) },
                                        onOpenWorkflowDetails = ::openWorkflowDetails,
                                        onRenameWorkflow = { pendingRenameWorkflow = it },
                                        onViewMembers = ::openMembers,
                                        onToggleFreeze = ::toggleFreeze,
                                        onRegenerateCode = { wf ->
                                            pendingRegenUnlink = wf.linkedUid.isNotBlank() || wf.linkedEmail.isNotBlank()
                                            pendingRegenWorkflow = wf
                                        },
                                        onDelete = { pendingDeleteWorkflow = it }
                                    )
                                }
                            }
                        }
                    }
                }

                TopBottomEdgeFadeBlurOverlay(
                    topHeight = topBlurHeight,
                    bottomHeight = bottomBlurHeight,
                    isDarkTheme = isDarkTheme
                )
            }
        }

        // Slide-out App Settings Drawer (reused from Home/main app)
        SettingsSideDrawer(
            visible = showSettingsDrawer,
            viewModel = viewModel,
            onDismiss = { showSettingsDrawer = false },
            onLockAppNow = { viewModel.lockApp() },
            onOpenHeatmap = null,
            onOpenAppearance = {
                showSettingsDrawer = false
                showAppearanceSheet = true
            },
            onSignOut = {
                showSettingsDrawer = false
                onSignOut?.invoke()
            }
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
    }

    // Create Workflow Dialog
    if (showCreateDialog) {
        CreateWorkflowDialog(
            isAr = isAr,
            isFr = isFr,
            isDarkTheme = isDarkTheme,
            palette = palette,
            goldSoft = goldSoft,
            isBusy = isBusyAction,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc ->
                val uid = currentUser?.uid ?: return@CreateWorkflowDialog
                scope.launch {
                    isBusyAction = true
                    errorBanner = null
                    cloudService.createWorkflow(name, desc, uid)
                        .onSuccess { created ->
                            showCreateDialog = false
                            workflows = listOfNotNull(workflows.firstOrNull { it.isMaster }) +
                                listOf(created) +
                                workflows.filter { !it.isMaster }
                            qrPreviewWorkflow = created
                            activeTab = GrandMasterTab.WORKFLOWS
                            infoBanner = if (isAr) {
                                "تم إنشاء مساحة العمل \"${created.name}\" مع رمز استجابة جديد."
                            } else {
                                "Created \"${created.name}\" with a new QR code."
                            }
                        }
                        .onFailure { err -> errorBanner = err.localizedMessage }
                    isBusyAction = false
                }
            }
        )
    }

    // QR Code Preview & Share Dialog
    qrPreviewWorkflow?.let { wf ->
        WorkflowQrDialog(
            workflow = wf,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onDismiss = { qrPreviewWorkflow = null }
        )
    }

    // Members Dialog
    membersDialogWorkflow?.let { wf ->
        GrandMasterMembersDialog(
            workflow = wf,
            membersList = membersList,
            isLoadingMembers = isLoadingMembers,
            isAr = isAr,
            isDarkTheme = isDarkTheme,
            palette = palette,
            goldPrimary = goldPrimary,
            onDismiss = { membersDialogWorkflow = null },
            onRemoveMember = { member ->
                scope.launch {
                    cloudService.removeWorkflowMember(wf.workflowId, member.userId)
                        .onSuccess {
                            membersList = membersList.filterNot { it.userId == member.userId }
                        }
                        .onFailure { errorBanner = it.localizedMessage }
                }
            }
        )
    }

    // Regenerate Code / Unlink Account Confirm Dialog
    pendingRegenWorkflow?.let { wf ->
        AlertDialog(
            onDismissRequest = { pendingRegenWorkflow = null },
            title = {
                Text(
                    text = if (pendingRegenUnlink) {
                        if (isAr) "فك ربط الحساب وتوليد كود جديد؟" else "Unlink Account & Regenerate Code?"
                    } else {
                        if (isAr) "إعادة توليد الكود؟" else "Regenerate Access Code?"
                    },
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (pendingRegenUnlink) {
                        if (isAr) {
                            "سيتم فك ربط حساب Google الحالي وإبطال الكود القديم نهائياً وتوليد كود ورمز QR جديد غير مرتبط لأي حساب لمساحة \"${wf.name}\"."
                        } else {
                            "The current Google account will be unlinked, the old code revoked, and a fresh unclaimed code generated for \"${wf.name}\"."
                        }
                    } else if (isAr) {
                        "سيتم إبطال الكود القديم نهائياً وإصدار كود ورمز QR جديد لمساحة \"${wf.name}\"."
                    } else {
                        "The old code will be permanently revoked and replaced with a new QR code for \"${wf.name}\"."
                    },
                    fontFamily = PlusJakartaSans
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRegenWorkflow = null
                        val shouldUnlink = pendingRegenUnlink
                        scope.launch {
                            isBusyAction = true
                            cloudService.regenerateWorkflowCode(wf, unlinkExistingMembers = shouldUnlink)
                                .onSuccess { updated ->
                                    workflows = workflows.map {
                                        if (it.workflowId == updated.workflowId) updated else it
                                    }
                                    if (selectedDetailsWorkflowId == updated.workflowId && shouldUnlink) {
                                        detailsLinkInfo = WorkflowLinkInfo()
                                    } else {
                                        qrPreviewWorkflow = updated
                                    }
                                    infoBanner = if (shouldUnlink) {
                                        if (isAr) "تم فك الربط وتوليد كود جديد غير مستخدم." else "Account unlinked and new code generated."
                                    } else if (isAr) {
                                        "تم توليد كود جديد وإبطال الكود القديم."
                                    } else {
                                        "Code regenerated."
                                    }
                                }
                                .onFailure { errorBanner = it.localizedMessage }
                            isBusyAction = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldSoft,
                        contentColor = Color(0xFF1A1204)
                    )
                ) {
                    Text(if (pendingRegenUnlink) {
                        if (isAr) "فك الربط وتوليد" else "Unlink & Generate"
                    } else {
                        if (isAr) "توليد جديد" else "Regenerate"
                    })
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRegenWorkflow = null }) {
                    Text(if (isAr) "إلغاء" else "Cancel")
                }
            }
        )
    }

    // Delete Workflow Confirm Dialog
    pendingDeleteWorkflow?.let { wf ->
        AlertDialog(
            onDismissRequest = { pendingDeleteWorkflow = null },
            title = {
                Text(
                    text = if (isAr) "حذف مساحة العمل نهائياً؟" else "Delete Workflow?",
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    color = palette.crimsonAccent
                )
            },
            text = {
                Text(
                    text = if (isAr) {
                        "سيتم حذف مساحة العمل \"${wf.name}\" وكود الدخول وحساب الارتباط وإيقاف الوصول فوراً. (لا يطلع الأدمن على السجلات الداخلية الخاصة بها ولا يحذفها مباشرة)."
                    } else {
                        "This deletes \"${wf.name}\", revokes its access code, and removes its linked account record immediately. (Its private internal records are never read or directly deleted by Admin)."
                    },
                    fontFamily = PlusJakartaSans
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteWorkflow = null
                        scope.launch {
                            isBusyAction = true
                            cloudService.deleteWorkflow(wf)
                                .onSuccess {
                                    workflows = workflows.filterNot { it.workflowId == wf.workflowId }
                                    if (selectedDetailsWorkflowId == wf.workflowId) {
                                        selectedDetailsWorkflowId = null
                                        detailsLinkInfo = null
                                    }
                                    if (sessionState.activeWorkflowId == wf.workflowId) {
                                        onEnterWorkflow(
                                            GrandGConstants.MASTER_WORKFLOW_ID,
                                            masterWorkflowName
                                        )
                                    }
                                    infoBanner = if (isAr) "تم حذف مساحة العمل." else "Workflow deleted."
                                }
                                .onFailure { errorBanner = it.localizedMessage }
                            isBusyAction = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.crimsonAccent,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (isAr) "حذف نهائي" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteWorkflow = null }) {
                    Text(if (isAr) "إلغاء" else "Cancel")
                }
            }
        )
    }

    // Rename Workflow Dialog (supports Master and child workflows)
    pendingRenameWorkflow?.let { wf ->
        RenameWorkflowDialog(
            workflow = wf,
            isAr = isAr,
            isFr = isFr,
            isDarkTheme = isDarkTheme,
            palette = palette,
            goldSoft = goldSoft,
            isBusy = isBusyAction,
            onDismiss = { pendingRenameWorkflow = null },
            onRename = { newName ->
                scope.launch {
                    isBusyAction = true
                    errorBanner = null
                    cloudService.renameWorkflow(wf, newName)
                        .onSuccess { updated ->
                            pendingRenameWorkflow = null
                            workflows = if (workflows.any { it.workflowId == updated.workflowId }) {
                                workflows.map {
                                    if (it.workflowId == updated.workflowId) updated else it
                                }
                            } else {
                                listOf(updated) + workflows
                            }
                            if (sessionState.activeWorkflowId == updated.workflowId) {
                                WorkflowSessionManager.activateSession(
                                    context = context.applicationContext,
                                    workflowId = updated.workflowId,
                                    workflowName = updated.name,
                                    isGrandG = sessionState.isGrandG
                                )
                            }
                            infoBanner = if (isAr) {
                                "تم تغيير اسم مساحة العمل إلى \"${updated.name}\"."
                            } else {
                                "Renamed workflow to \"${updated.name}\"."
                            }
                        }
                        .onFailure { err -> errorBanner = err.localizedMessage }
                    isBusyAction = false
                }
            }
        )
    }
}

@Composable
private fun GrandMasterDeniedState(
    isAr: Boolean,
    isFr: Boolean,
    palette: EditorialProfilePalette,
    onNavigateBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = palette.crimsonAccent,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = when {
                isAr -> "أنت لست Admin"
                isFr -> "Accès administrateur refusé"
                else -> "Admin Access Denied"
            },
            fontFamily = PlayfairDisplay,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = palette.inkPrimary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onNavigateBack,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text(if (isAr) "رجوع" else "Back")
        }
    }
}

@Composable
private fun GrandMasterMembersDialog(
    workflow: WorkflowSummary,
    membersList: List<WorkflowMemberSummary>,
    isLoadingMembers: Boolean,
    isAr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldPrimary: Color,
    onDismiss: () -> Unit,
    onRemoveMember: (WorkflowMemberSummary) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .testTag("grand_g_members_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = if (isDarkTheme) Color(0xFF10151C) else Color.White
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isAr) "أعضاء: ${workflow.name}" else "Members: ${workflow.name}",
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = palette.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.inkSecondary)
                    }
                }

                if (isLoadingMembers) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = goldPrimary)
                    }
                } else if (membersList.isEmpty()) {
                    Text(
                        text = if (isAr) "لا يوجد أعضاء في هذه المساحة بعد." else "No members yet.",
                        fontFamily = PlusJakartaSans,
                        fontSize = 13.sp,
                        color = palette.inkSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(membersList, key = { it.userId }) { member ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.softSurface)
                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.displayName.ifBlank { member.email.ifBlank { member.userId } },
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = palette.inkPrimary
                                    )
                                    if (member.email.isNotBlank()) {
                                        Text(
                                            text = member.email,
                                            fontFamily = PlusJakartaSans,
                                            fontSize = 11.sp,
                                            color = palette.inkSecondary
                                        )
                                    }
                                }
                                if (member.role != "grand_g" && !workflow.isMaster) {
                                    IconButton(
                                        onClick = { onRemoveMember(member) },
                                        modifier = Modifier.testTag("grand_g_remove_member_${member.userId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PersonRemove,
                                            contentDescription = if (isAr) "إزالة العضو" else "Remove Member",
                                            tint = palette.crimsonAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateWorkflowDialog(
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldSoft: Color,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("grand_g_create_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = if (isDarkTheme) Color(0xFF10151C) else Color.White
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, goldSoft.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = when {
                        isAr -> "إنشاء مساحة عمل جديدة"
                        isFr -> "Nouveau workflow"
                        else -> "Create New Workflow"
                    },
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = palette.inkPrimary
                )
                Text(
                    text = when {
                        isAr -> "سيتم توليد كود دخول فريد من 20 حرفاً ورمز QR جاهز للمشاركة تلقائياً."
                        isFr -> "Un code unique de 20 caractères et un QR code seront générés."
                        else -> "A unique 20-character access code and shareable QR code will be generated automatically."
                    },
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    color = palette.inkSecondary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 120) name = it },
                    singleLine = true,
                    label = { Text(if (isAr) "اسم مساحة العمل" else "Workflow Name") },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = goldSoft,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grand_g_new_wf_name_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 500) description = it },
                    maxLines = 3,
                    label = { Text(if (isAr) "وصف مختصر (اختياري)" else "Description (optional)") },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = goldSoft,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grand_g_new_wf_desc_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, enabled = !isBusy) {
                        Text(if (isAr) "إلغاء" else "Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onCreate(name.trim(), description.trim()) },
                        enabled = !isBusy && name.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = goldSoft,
                            contentColor = Color(0xFF1A1204)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("grand_g_confirm_create_btn")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF1A1204)
                            )
                        } else {
                            Text(
                                text = if (isAr) "إنشاء وتوليد الرمز" else "Create & Generate",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenameWorkflowDialog(
    workflow: WorkflowSummary,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldSoft: Color,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onRename: (newName: String) -> Unit
) {
    var name by remember(workflow.workflowId, workflow.name) { mutableStateOf(workflow.name) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("grand_g_rename_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = if (isDarkTheme) Color(0xFF10151C) else Color.White
        ) {
            Column(
                modifier = Modifier
                    .border(1.dp, goldSoft.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = when {
                        isAr -> "تغيير اسم مساحة العمل"
                        isFr -> "Renommer le workflow"
                        else -> "Rename Workflow"
                    },
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = palette.inkPrimary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 120) name = it },
                    singleLine = true,
                    label = {
                        Text(
                            when {
                                isAr -> "الاسم الجديد"
                                isFr -> "Nouveau nom"
                                else -> "New Name"
                            }
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = goldSoft,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grand_g_rename_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, enabled = !isBusy) {
                        Text(if (isAr) "إلغاء" else "Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onRename(name.trim()) },
                        enabled = !isBusy && name.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = goldSoft,
                            contentColor = Color(0xFF1A1204)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("grand_g_confirm_rename_btn")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF1A1204)
                            )
                        } else {
                            Text(
                                text = if (isAr) "حفظ الاسم" else "Save Name",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
