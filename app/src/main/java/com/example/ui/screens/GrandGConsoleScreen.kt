package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MoveToInbox
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.workflow.GrandGConstants
import com.example.data.workflow.LegacyMigrationReport
import com.example.data.workflow.WorkflowCloudService
import com.example.data.workflow.WorkflowMemberSummary
import com.example.data.workflow.WorkflowSessionManager
import com.example.data.workflow.WorkflowSummary
import com.example.ui.components.WorkflowQrDialog
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.google.firebase.Firebase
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
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val sessionState by WorkflowSessionManager.state.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val scaffoldPadding = LocalScaffoldContentPadding.current

    val goldPrimary = if (isDarkTheme) Color(0xFFF59E0B) else Color(0xFFB45309)
    val goldSoft = Color(0xFFF59E0B)
    val cloudService = remember(context) { WorkflowCloudService(context.applicationContext) }
    val currentUser = remember {
        if (isRobolectricRuntime()) null else runCatching { Firebase.auth.currentUser }.getOrNull()
    }
    val isAuthorizedGrandG = GrandGConstants.isGrandGEmail(currentUser?.email) || sessionState.isGrandG

    var workflows by remember { mutableStateOf<List<WorkflowSummary>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var isBusyAction by remember { mutableStateOf(false) }
    var errorBanner by remember { mutableStateOf<String?>(null) }
    var infoBanner by remember { mutableStateOf<String?>(null) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var qrPreviewWorkflow by remember { mutableStateOf<WorkflowSummary?>(null) }
    var membersDialogWorkflow by remember { mutableStateOf<WorkflowSummary?>(null) }
    var membersList by remember { mutableStateOf<List<WorkflowMemberSummary>>(emptyList()) }
    var isLoadingMembers by remember { mutableStateOf(false) }
    var pendingDeleteWorkflow by remember { mutableStateOf<WorkflowSummary?>(null) }
    var pendingRegenWorkflow by remember { mutableStateOf<WorkflowSummary?>(null) }
    var migrationReport by remember { mutableStateOf<LegacyMigrationReport?>(null) }

    fun loadWorkflows() {
        if (isRobolectricRuntime() || !isAuthorizedGrandG) return
        scope.launch {
            isLoading = true
            errorBanner = null
            cloudService.listWorkflows()
                .onSuccess { list ->
                    workflows = list
                }
                .onFailure { err ->
                    errorBanner = err.localizedMessage ?: when {
                        isAr -> "تعذر تحميل مساحات العمل"
                        isFr -> "Impossible de charger les workflows"
                        else -> "Failed to load workflows"
                    }
                }
            isLoading = false
        }
    }

    fun openMembers(wf: WorkflowSummary) {
        membersDialogWorkflow = wf
        membersList = emptyList()
        isLoadingMembers = true
        scope.launch {
            cloudService.listWorkflowMembers(wf.workflowId)
                .onSuccess { membersList = it }
                .onFailure { err ->
                    errorBanner = err.localizedMessage
                }
            isLoadingMembers = false
        }
    }

    LaunchedEffect(isAuthorizedGrandG) {
        if (isAuthorizedGrandG && !isRobolectricRuntime()) {
            currentUser?.let { user ->
                cloudService.ensureGrandGMasterWorkflow(user)
            }
            loadWorkflows()
        }
    }

    val displayedWorkflows = remember(workflows, isAr) {
        if (workflows.any { it.isMaster || it.workflowId == GrandGConstants.MASTER_WORKFLOW_ID }) {
            workflows
        } else {
            listOf(
                WorkflowSummary(
                    workflowId = GrandGConstants.MASTER_WORKFLOW_ID,
                    name = GrandGConstants.MASTER_WORKFLOW_NAME,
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

    val totalCount = displayedWorkflows.size
    val activeCount = displayedWorkflows.count { it.isActive }
    val frozenCount = displayedWorkflows.count { !it.isActive }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .then(
                if (isLauncherMode) {
                    Modifier
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                } else {
                    Modifier.padding(top = scaffoldPadding.calculateTopPadding())
                }
            )
            .testTag("grand_g_console_screen")
    ) {
        if (!isAuthorizedGrandG) {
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
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when {
                        isAr -> "لوحة قيادة Grand G متاحة فقط لحساب المشرف الأعلى المعتمد."
                        isFr -> "La console Grand G est réservée au compte super administrateur."
                        else -> "The Grand G Console is restricted to the verified Super Admin account."
                    },
                    fontFamily = PlusJakartaSans,
                    fontSize = 13.sp,
                    color = palette.inkSecondary
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = onNavigateBack, modifier = Modifier.testTag("grand_g_back_denied_btn")) {
                    Text(if (isAr) "رجوع" else "Back")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .testTag("grand_g_workflows_list"),
                contentPadding = PaddingValues(
                    top = 10.dp,
                    bottom = scaffoldPadding.calculateBottomPadding() + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header card with Crown & stats
                item(key = "grand_g_header") {
                    EditorialSectionCard(
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 24.dp,
                        contentPadding = 16.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (!isLauncherMode) {
                                        IconButton(
                                            onClick = onNavigateBack,
                                            modifier = Modifier.testTag("grand_g_back_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = if (isAr) "رجوع" else "Back",
                                                tint = palette.inkPrimary
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        Color(0xFFF59E0B),
                                                        Color(0xFFB45309)
                                                    )
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WorkspacePremium,
                                            contentDescription = null,
                                            tint = Color(0xFF1A1204),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Grand Master",
                                            fontFamily = PlayfairDisplay,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp,
                                            color = goldPrimary,
                                            modifier = Modifier.testTag("grand_master_title")
                                        )
                                        Text(
                                            text = when {
                                                isAr -> "اختر مساحة عمل أو أنشئ مساحة جديدة"
                                                isFr -> "Sélectionnez ou créez un workflow"
                                                else -> "Select or create a workflow"
                                            },
                                            fontFamily = PlusJakartaSans,
                                            fontSize = 11.5.sp,
                                            color = palette.inkSecondary
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { loadWorkflows() },
                                        enabled = !isLoading && !isBusyAction,
                                        modifier = Modifier.testTag("grand_g_refresh_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = if (isAr) "تحديث" else "Refresh",
                                            tint = goldPrimary
                                        )
                                    }
                                    if (isLauncherMode && onSignOut != null) {
                                        IconButton(
                                            onClick = onSignOut,
                                            enabled = !isBusyAction,
                                            modifier = Modifier.testTag("grand_master_sign_out_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                                contentDescription = if (isAr) "تسجيل الخروج" else "Sign Out",
                                                tint = palette.crimsonAccent
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ConsoleStatPill(
                                    label = if (isAr) "الإجمالي" else "Total",
                                    value = "$totalCount",
                                    accent = goldPrimary,
                                    isDarkTheme = isDarkTheme,
                                    modifier = Modifier.weight(1f)
                                )
                                ConsoleStatPill(
                                    label = if (isAr) "نشطة" else "Active",
                                    value = "$activeCount",
                                    accent = palette.verifiedEmerald,
                                    isDarkTheme = isDarkTheme,
                                    modifier = Modifier.weight(1f)
                                )
                                ConsoleStatPill(
                                    label = if (isAr) "مجمّدة" else "Frozen",
                                    value = "$frozenCount",
                                    accent = palette.crimsonAccent,
                                    isDarkTheme = isDarkTheme,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Button(
                                onClick = { showCreateDialog = true },
                                enabled = !isBusyAction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = goldSoft,
                                    contentColor = Color(0xFF1A1204)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("grand_g_create_workflow_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Create New Workflow",
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                    }
                }

                // Banners
                item(key = "grand_g_banners") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimatedVisibility(visible = !errorBanner.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.crimsonAccent.copy(alpha = 0.14f))
                                    .border(1.dp, palette.crimsonAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = errorBanner.orEmpty(),
                                    color = palette.crimsonAccent,
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        AnimatedVisibility(visible = !infoBanner.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.verifiedEmerald.copy(alpha = 0.14f))
                                    .border(1.dp, palette.verifiedEmerald.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = infoBanner.orEmpty(),
                                    color = palette.verifiedEmerald,
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Section title above available workflows
                item(key = "grand_master_list_label") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when {
                                isAr -> "مساحات العمل المتوفرة"
                                isFr -> "Workflows disponibles"
                                else -> "Available Workflows"
                            },
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = palette.inkSecondary
                        )
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = goldPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Workflow Cards (Grand G Master pinned first)
                items(items = displayedWorkflows, key = { it.workflowId }) { wf ->
                    WorkflowConsoleCard(
                        workflow = wf,
                        isCurrentlyActiveSession = sessionState.activeWorkflowId == wf.workflowId,
                        isLauncherMode = isLauncherMode,
                        isAr = isAr,
                        isFr = isFr,
                        isDarkTheme = isDarkTheme,
                        palette = palette,
                        goldPrimary = goldPrimary,
                        goldSoft = goldSoft,
                        isBusy = isBusyAction,
                        onCopyCode = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Workflow Code", wf.accessCode))
                            Toast.makeText(
                                context,
                                if (isAr) "تم نسخ الكود" else "Code copied",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onShowQr = { qrPreviewWorkflow = wf },
                        onEnterWorkflow = { onEnterWorkflow(wf.workflowId, wf.name) },
                        onViewMembers = { openMembers(wf) },
                        onToggleFreeze = {
                            scope.launch {
                                isBusyAction = true
                                errorBanner = null
                                cloudService.setWorkflowActive(wf, !wf.isActive)
                                    .onSuccess {
                                        infoBanner = if (!wf.isActive) {
                                            if (isAr) "تم إعادة تفعيل مساحة العمل" else "Workflow resumed"
                                        } else {
                                            if (isAr) "تم تجميد مساحة العمل بنجاح" else "Workflow frozen"
                                        }
                                        loadWorkflows()
                                    }
                                    .onFailure { errorBanner = it.localizedMessage }
                                isBusyAction = false
                            }
                        },
                        onRegenerateCode = { pendingRegenWorkflow = wf },
                        onDelete = { pendingDeleteWorkflow = wf }
                    )
                }

                // Legacy Migration Card (copy-only backup safe, placed below workflow list)
                item(key = "grand_g_migration_card") {
                    EditorialSectionCard(
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoveToInbox,
                                    contentDescription = null,
                                    tint = goldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = when {
                                        isAr -> "ترحيل البيانات السابقة بأمان"
                                        isFr -> "Migration sécurisée des anciennes données"
                                        else -> "Safe Legacy Data Migration"
                                    },
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = palette.inkPrimary
                                )
                            }
                            Text(
                                text = when {
                                    isAr -> "ينسخ بيانات حسابك السابقة إلى مساحة Grand G الرئيسية دون حذف النسخة الأصلية أبداً."
                                    isFr -> "Copie vos données vers l'espace principal sans supprimer la sauvegarde d'origine."
                                    else -> "Copies your legacy account data into Grand G Master without deleting the original backup."
                                },
                                fontFamily = PlusJakartaSans,
                                fontSize = 11.5.sp,
                                color = palette.inkSecondary
                            )
                            migrationReport?.let { rep ->
                                Text(
                                    text = if (rep.skippedAlreadyPopulated) {
                                        when {
                                            isAr -> "المساحة الرئيسية تحتوي على بيانات بالفعل — تم تخطي النسخ التلقائي."
                                            isFr -> "Déjà migré — copie ignorée."
                                            else -> "Master workspace already populated — skipped."
                                        }
                                    } else {
                                        when {
                                            isAr -> "تم نسخ ${rep.individualsCopied} فرد، ${rep.strikeEventsCopied} حدث، ${rep.statesCopied} حالة."
                                            isFr -> "Copié: ${rep.individualsCopied} profils, ${rep.strikeEventsCopied} événements, ${rep.statesCopied} états."
                                            else -> "Copied ${rep.individualsCopied} profiles, ${rep.strikeEventsCopied} events, ${rep.statesCopied} states."
                                        }
                                    },
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.verifiedEmerald
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val uid = currentUser?.uid ?: return@OutlinedButton
                                    scope.launch {
                                        isBusyAction = true
                                        errorBanner = null
                                        infoBanner = null
                                        cloudService.migrateLegacyUserDataToGrandG(uid, force = false)
                                            .onSuccess { report ->
                                                migrationReport = report
                                                infoBanner = when {
                                                    report.skippedAlreadyPopulated && isAr -> "البيانات موجودة بالفعل في المساحة الرئيسية."
                                                    isAr -> "تم نسخ البيانات السابقة إلى مساحة Grand G بنجاح."
                                                    else -> "Legacy migration finished safely."
                                                }
                                            }
                                            .onFailure { err ->
                                                errorBanner = err.localizedMessage
                                            }
                                        isBusyAction = false
                                    }
                                },
                                enabled = !isBusyAction && currentUser != null,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("grand_g_run_migration_btn")
                            ) {
                                Text(
                                    text = when {
                                        isAr -> "فحص / نسخ البيانات السابقة"
                                        isFr -> "Vérifier / Copier les données"
                                        else -> "Check / Copy Legacy Data"
                                    },
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }
            }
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
                            infoBanner = if (isAr) {
                                "تم إنشاء مساحة العمل \"${created.name}\" مع رمز استجابة جديد."
                            } else {
                                "Created \"${created.name}\" with a new QR code."
                            }
                        }
                        .onFailure { err ->
                            errorBanner = err.localizedMessage
                        }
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
        Dialog(
            onDismissRequest = { membersDialogWorkflow = null },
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
                            text = if (isAr) "أعضاء: ${wf.name}" else "Members: ${wf.name}",
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = palette.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { membersDialogWorkflow = null }) {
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
                                    if (member.role != "grand_g" && !wf.isMaster) {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    cloudService.removeWorkflowMember(wf.workflowId, member.userId)
                                                        .onSuccess {
                                                            membersList = membersList.filterNot { it.userId == member.userId }
                                                        }
                                                        .onFailure { errorBanner = it.localizedMessage }
                                                }
                                            },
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

    // Regenerate Code Confirm Dialog
    pendingRegenWorkflow?.let { wf ->
        AlertDialog(
            onDismissRequest = { pendingRegenWorkflow = null },
            title = {
                Text(
                    text = if (isAr) "إعادة توليد الكود؟" else "Regenerate Access Code?",
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isAr) {
                        "سيتم إبطال الكود القديم نهائياً وإصدار كود ورمز QR جديد مع الحفاظ على بيانات \"${wf.name}\"."
                    } else {
                        "The old code will be permanently revoked and replaced while keeping all data in \"${wf.name}\"."
                    },
                    fontFamily = PlusJakartaSans
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRegenWorkflow = null
                        scope.launch {
                            isBusyAction = true
                            cloudService.regenerateWorkflowCode(wf)
                                .onSuccess { updated ->
                                    workflows = workflows.map { if (it.workflowId == updated.workflowId) updated else it }
                                    qrPreviewWorkflow = updated
                                    infoBanner = if (isAr) "تم توليد كود جديد وإبطال الكود القديم." else "Code regenerated."
                                }
                                .onFailure { errorBanner = it.localizedMessage }
                            isBusyAction = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = goldSoft, contentColor = Color(0xFF1A1204))
                ) {
                    Text(if (isAr) "توليد جديد" else "Regenerate")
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
                        "سيتم حذف مساحة العمل \"${wf.name}\" وجميع بياناتها وأعضائها وكودها بشكل لا يمكن التراجع عنه."
                    } else {
                        "This permanently deletes \"${wf.name}\", all its records, members, and invite code."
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
                                    if (sessionState.activeWorkflowId == wf.workflowId) {
                                        onEnterWorkflow(
                                            GrandGConstants.MASTER_WORKFLOW_ID,
                                            GrandGConstants.MASTER_WORKFLOW_NAME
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
}

@Composable
private fun ConsoleStatPill(
    label: String,
    value: String,
    accent: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = PlayfairDisplay,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            color = accent
        )
        Text(
            text = label,
            fontFamily = PlusJakartaSans,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = accent.copy(alpha = 0.9f)
        )
    }
}

@Composable
private fun WorkflowConsoleCard(
    workflow: WorkflowSummary,
    isCurrentlyActiveSession: Boolean,
    isLauncherMode: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    goldPrimary: Color,
    goldSoft: Color,
    isBusy: Boolean,
    onCopyCode: () -> Unit,
    onShowQr: () -> Unit,
    onEnterWorkflow: () -> Unit,
    onViewMembers: () -> Unit,
    onToggleFreeze: () -> Unit,
    onRegenerateCode: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = if (workflow.isActive) palette.verifiedEmerald else palette.crimsonAccent
    val cardBorderColor = when {
        workflow.isMaster -> goldSoft.copy(alpha = 0.65f)
        isCurrentlyActiveSession -> palette.verifiedEmerald.copy(alpha = 0.55f)
        else -> palette.cardBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, cardBorderColor, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = !isBusy, onClick = onEnterWorkflow)
            .testTag("grand_g_workflow_card_${workflow.workflowId}"),
        shape = RoundedCornerShape(22.dp),
        color = palette.cardBackground
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (workflow.isMaster) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = goldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = workflow.name.ifBlank { workflow.workflowId },
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (workflow.description.isNotBlank()) {
                        Text(
                            text = workflow.description,
                            fontFamily = PlusJakartaSans,
                            fontSize = 11.5.sp,
                            color = palette.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(statusColor.copy(alpha = 0.14f))
                        .border(1.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (workflow.isActive) Icons.Default.CheckCircle else Icons.Default.Block,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = when {
                                workflow.isMaster -> if (isAr) "رئيسية" else "Master"
                                workflow.isActive -> if (isAr) "نشطة" else "Active"
                                else -> if (isAr) "مجمّدة" else "Frozen"
                            },
                            fontFamily = PlusJakartaSans,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            if (!workflow.isMaster && workflow.accessCode.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(goldSoft.copy(alpha = if (isDarkTheme) 0.12f else 0.08f))
                        .border(1.dp, goldSoft.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onCopyCode)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = workflow.accessCode,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = goldPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = if (isAr) "نسخ الكود" else "Copy Code",
                        tint = goldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onEnterWorkflow,
                    enabled = !isBusy && (isLauncherMode || !isCurrentlyActiveSession),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!isLauncherMode && isCurrentlyActiveSession) palette.softSurface else if (workflow.isMaster) goldSoft else palette.inkPrimary,
                        contentColor = if (!isLauncherMode && isCurrentlyActiveSession) palette.inkSecondary else if (workflow.isMaster) Color(0xFF1A1204) else palette.cardBackground
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("grand_g_enter_${workflow.workflowId}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Login,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            !isLauncherMode && isCurrentlyActiveSession && isAr -> "مفتوحة الآن"
                            !isLauncherMode && isCurrentlyActiveSession -> "Open Now"
                            isAr -> "فتح المساحة"
                            isFr -> "Ouvrir"
                            else -> "Open Workflow"
                        },
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                if (!workflow.isMaster) {
                    IconButton(
                        onClick = onShowQr,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("grand_g_qr_${workflow.workflowId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = if (isAr) "عرض رمز الاستجابة" else "View QR Code",
                            tint = goldPrimary
                        )
                    }
                }

                IconButton(
                    onClick = onViewMembers,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("grand_g_members_${workflow.workflowId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Group,
                        contentDescription = if (isAr) "عرض الأعضاء" else "Members",
                        tint = palette.inkPrimary
                    )
                }
            }

            if (!workflow.isMaster) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onRegenerateCode,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("grand_g_regen_${workflow.workflowId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Autorenew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isAr) "تجديد الكود" else "Regenerate",
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans
                        )
                    }

                    TextButton(
                        onClick = onToggleFreeze,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("grand_g_freeze_${workflow.workflowId}")
                    ) {
                        Icon(
                            imageVector = if (workflow.isActive) Icons.Default.Block else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = if (workflow.isActive) palette.amberAccent else palette.verifiedEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (workflow.isActive) {
                                if (isAr) "تجميد" else "Freeze"
                            } else {
                                if (isAr) "استئناف" else "Resume"
                            },
                            fontSize = 11.5.sp,
                            color = if (workflow.isActive) palette.amberAccent else palette.verifiedEmerald,
                            fontFamily = PlusJakartaSans
                        )
                    }

                    TextButton(
                        onClick = onDelete,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("grand_g_delete_${workflow.workflowId}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = palette.crimsonAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isAr) "حذف" else "Delete",
                            fontSize = 11.5.sp,
                            color = palette.crimsonAccent,
                            fontFamily = PlusJakartaSans
                        )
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
