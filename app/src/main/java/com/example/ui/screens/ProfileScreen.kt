package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.remote.CloudSyncStatus
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.TaskPools
import com.example.data.workflow.GrandGConstants
import com.example.data.workflow.WorkflowSessionManager
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.components.ProfileAvatarHeaderIcon
import com.example.ui.components.ProfileTelemetryShimmerSkeleton
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.EditorialCapsuleButton
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialOutlinedCapsuleButton
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Editorial Profile Dashboard Screen:
 * - Profile Header, Editable Username, Station Pill & Account Info Edit Icon
 * - Strikers Metrics Panel (Flame Score / 20,000, Level XP, Active Station)
 * - Google Cloud Account & Sync Card
 */
@Composable
fun ProfileScreen(
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit = {},
    onOpenInventory: () -> Unit = {},
    onOpenAccountInfo: () -> Unit = {},
    onOpenGrandGConsole: () -> Unit = {},
    onReturnToMasterWorkflow: () -> Unit = {},
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val isNetworkOnline by viewModel.isNetworkOnline.collectAsStateWithLifecycle()
    val allIndividuals by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val allTimeStrikesCount by viewModel.allTimeStrikesCount.collectAsStateWithLifecycle()
    val lastCloudSyncAtMillis by viewModel.lastCloudSyncAtMillis
    var showProfileSignOutConfirm by remember { mutableStateOf(false) }
    var firebaseUser by remember {
        mutableStateOf(
            if (isRobolectricRuntime()) null else runCatching { Firebase.auth.currentUser }.getOrNull()
        )
    }
    if (!isRobolectricRuntime()) {
        DisposableEffect(Unit) {
            val authInstance = runCatching { Firebase.auth }.getOrNull()
            if (authInstance == null) {
                onDispose { }
            } else {
                val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { fa ->
                    firebaseUser = fa.currentUser
                }
                runCatching { authInstance.addAuthStateListener(listener) }
                onDispose {
                    runCatching { authInstance.removeAuthStateListener(listener) }
                }
            }
        }
    }
    val isAr = currentLang == "ar"
    val workflowState by WorkflowSessionManager.state.collectAsStateWithLifecycle()
    val isGrandGUser = GrandGConstants.isGrandGEmail(firebaseUser?.email) || workflowState.isGrandG
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val accentAmber = palette.amberAccent

    // Profile state flows
    val userName by ProfileManager.userName.collectAsStateWithLifecycle()
    val offlinePlaceholder = stringResource(R.string.offline_profile_placeholder)
    val displayedName = if (!isNetworkOnline) offlinePlaceholder else userName.ifBlank { "Obsidian User" }
    val equippedAvatar by ProfileManager.equippedAvatar.collectAsStateWithLifecycle()
    val googlePhotoUrl by ProfileManager.googlePhotoUrl.collectAsStateWithLifecycle()
    val useGoogleAccountPhoto by ProfileManager.useGoogleAccountPhoto.collectAsStateWithLifecycle()
    val resolvedGooglePhotoUrl = if (isNetworkOnline) {
        googlePhotoUrl ?: firebaseUser?.photoUrl?.toString()
    } else {
        null
    }

    // Telemetry metrics
    val flameScore by viewModel.flameScore.collectAsStateWithLifecycle()
    val totalXp by viewModel.totalXp.collectAsStateWithLifecycle()
    val unlockedStation = remember(totalXp) { RoadmapManager.calculateUnlockedStationId(totalXp) }

    var showEditNameDialog by remember { mutableStateOf(false) }
    var tempName by remember { mutableStateOf(userName) }

    val scaffoldPadding = LocalScaffoldContentPadding.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .padding(top = scaffoldPadding.calculateTopPadding())
            .padding(horizontal = 16.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("profile_lazy_list"),
            contentPadding = PaddingValues(
                top = 10.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. EDITORIAL PROFILE HEADER CARD
            item {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = 0.dp
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 18.dp,
                                    top = 18.dp,
                                    bottom = 18.dp,
                                    end = 52.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(86.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ProfileAvatarHeaderIcon(
                                    avatar = equippedAvatar,
                                    title = ProfileMasterInventory.NO_TITLE_PLACEHOLDER,
                                    googlePhotoUrl = resolvedGooglePhotoUrl,
                                    useGoogleAccountPhoto = isNetworkOnline && useGoogleAccountPhoto,
                                    onClick = {},
                                    size = 78.dp
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                            view.playSoundEffect(SoundEffectConstants.CLICK)
                                            if (viewModel.isCloudMutationAllowed()) {
                                                tempName = userName
                                                showEditNameDialog = true
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                        .testTag("profile_username_tap"),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = displayedName,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlayfairDisplay,
                                        color = palette.inkPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                EditorialPillBadge(
                                    text = if (isAr) "المستوى الحالي: محطة #$unlockedStation" else "Station #$unlockedStation",
                                    palette = palette,
                                    dotColor = palette.verifiedEmerald
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                onOpenAccountInfo()
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 4.dp, bottom = 4.dp)
                                .testTag("profile_edit_account_info_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = when (currentLang) {
                                    "ar" -> "تعديل معلومات الحساب"
                                    "fr" -> "Modifier le compte"
                                    else -> "Edit Account Info"
                                },
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 2. STRIKERS METRICS PANEL (Shimmer Skeleton when offline)
            item {
                if (!isNetworkOnline) {
                    ProfileTelemetryShimmerSkeleton(isDarkTheme = isDarkTheme)
                } else {
                    EditorialSectionCard(
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        contentPadding = 16.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timeline,
                                contentDescription = null,
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isAr) "مؤشرات وقياس أداء اللاعب" else "Strikers Metrics Telemetry",
                                fontSize = 16.sp,
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                modifier = Modifier.weight(1f),
                                label = if (isAr) "نقاط الشعلة" else "Flame Score",
                                value = String.format(Locale.US, "%,.0f", flameScore),
                                sub = if (flameScore > 20000.0) {
                                    if (isAr) "تخطى حاجز 20k ⚡ (∞)" else "Beyond 20k ⚡ (∞)"
                                } else {
                                    "${String.format(Locale.US, "%.1f", (flameScore / 20000.0) * 100)}%"
                                },
                                icon = Icons.Default.LocalFireDepartment,
                                color = accentAmber,
                                palette = palette
                            )

                            val stageProg = remember(totalXp) { RoadmapManager.getStageProgress(totalXp) }
                            MetricTile(
                                modifier = Modifier.weight(1f),
                                label = if (isAr) "XP المحطة ${stageProg.nextStationId}" else "LVL ${stageProg.nextStationId} XP",
                                value = "${stageProg.currentStageXp} / ${stageProg.nextStageRequiredXp}",
                                sub = if (isAr) "الإجمالي: $totalXp XP" else "Total: $totalXp XP",
                                icon = Icons.Default.Bolt,
                                color = palette.inkPrimary,
                                palette = palette
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        MetricTile(
                            modifier = Modifier.fillMaxWidth(),
                            label = if (isAr) "المحطة النشطة" else "Active Station",
                            value = if (isAr) "محطة #$unlockedStation" else "Station #$unlockedStation",
                            sub = if (isAr) "من ${TaskPools.TOTAL_STATIONS_COUNT} محطة" else "of ${TaskPools.TOTAL_STATIONS_COUNT} Stations",
                            icon = Icons.Default.AutoAwesome,
                            color = palette.verifiedEmerald,
                            palette = palette
                        )
                    }
                }
            }

            // 2.5. GRAND G SUPER ADMIN CONSOLE CARD (exclusively for Grand G)
            if (isGrandGUser || workflowState.activeWorkflowName.isNotBlank()) {
                item(key = "profile_workflow_badge_section") {
                    val goldPrimary = if (isDarkTheme) Color(0xFFF59E0B) else Color(0xFFB45309)
                    val goldSoft = Color(0xFFF59E0B)
                    EditorialSectionCard(
                        palette = palette,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = if (isGrandGUser) goldSoft.copy(alpha = 0.55f) else palette.cardBorder,
                                shape = RoundedCornerShape(22.dp)
                            )
                            .testTag("profile_workflow_section_card"),
                        cornerRadius = 22.dp,
                        contentPadding = 16.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(goldSoft.copy(alpha = if (isDarkTheme) 0.18f else 0.12f))
                                        .border(1.dp, goldSoft.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WorkspacePremium,
                                        contentDescription = "Grand G",
                                        tint = goldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = workflowState.activeWorkflowName.ifBlank {
                                            if (isGrandGUser) GrandGConstants.MASTER_WORKFLOW_NAME else ""
                                        },
                                        fontSize = 14.sp,
                                        fontFamily = PlayfairDisplay,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.inkPrimary
                                    )
                                    Text(
                                        text = when {
                                            workflowState.isInspectingChildWorkflow && isAr -> "أنت تتصفح مساحة فرعية كـ Grand G"
                                            workflowState.isInspectingChildWorkflow -> "Inspecting child workflow as Grand G"
                                            isGrandGUser && isAr -> "مساحة الإدارة العليا المعزولة"
                                            isGrandGUser -> "Super Admin Master Workspace"
                                            isAr -> "مساحة عمل معزولة نشطة"
                                            else -> "Active Isolated Workflow"
                                        },
                                        fontSize = 11.sp,
                                        fontFamily = PlusJakartaSans,
                                        color = palette.inkSecondary
                                    )
                                }
                            }

                            if (workflowState.isInspectingChildWorkflow) {
                                EditorialOutlinedCapsuleButton(
                                    text = if (isAr) "العودة لمساحة Grand G الرئيسية" else "Return to Grand G Master",
                                    icon = Icons.Default.WorkspacePremium,
                                    onClick = onReturnToMasterWorkflow,
                                    palette = palette,
                                    testTag = "profile_return_master_btn",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (isGrandGUser) {
                                EditorialCapsuleButton(
                                    text = if (isAr) "لوحة قيادة Grand G" else "Grand G Console",
                                    icon = Icons.Default.WorkspacePremium,
                                    onClick = onOpenGrandGConsole,
                                    palette = palette,
                                    containerColor = goldSoft,
                                    contentColor = Color(0xFF1A1204),
                                    testTag = "profile_grand_g_btn",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // 3. GOOGLE CLOUD ACCOUNT & SYNC CARD
            item(key = "profile_cloud_sync_section") {
                val isSyncingNow = cloudSyncStatus is CloudSyncStatus.Syncing
                val cloudErrorMsg = (cloudSyncStatus as? CloudSyncStatus.Error)?.message
                val formattedLastSync = remember(lastCloudSyncAtMillis) {
                    if (lastCloudSyncAtMillis > 0L) {
                        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                            .format(Date(lastCloudSyncAtMillis))
                    } else {
                        ""
                    }
                }
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_cloud_sync_card"),
                    cornerRadius = 22.dp,
                    contentPadding = 16.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (!isNetworkOnline || cloudErrorMsg != null) {
                                            palette.crimsonAccent.copy(alpha = 0.14f)
                                        } else {
                                            palette.sagePillBg
                                        }
                                    )
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (!isNetworkOnline) Icons.Default.CloudOff else Icons.Default.CloudDone,
                                    contentDescription = stringResource(R.string.cloud_sync_nav_title),
                                    tint = if (!isNetworkOnline || cloudErrorMsg != null) {
                                        palette.crimsonAccent
                                    } else {
                                        palette.verifiedEmerald
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (!isNetworkOnline) {
                                        stringResource(R.string.offline_cloud_mode_title)
                                    } else {
                                        firebaseUser?.displayName?.takeIf { it.isNotBlank() }
                                            ?: stringResource(
                                                if (firebaseUser != null) R.string.cloud_account_connected
                                                else R.string.cloud_sync_nav_title
                                            )
                                    },
                                    fontSize = 14.sp,
                                    fontFamily = PlayfairDisplay,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = if (!isNetworkOnline) {
                                        stringResource(R.string.offline_cloud_mode_desc)
                                    } else {
                                        buildString {
                                            val email = firebaseUser?.email?.takeIf { it.isNotBlank() }
                                            if (email != null) {
                                                append(email)
                                                if (formattedLastSync.isNotBlank()) append(" • ")
                                            }
                                            if (isSyncingNow) {
                                                append(stringResource(R.string.cloud_syncing_now))
                                            } else if (formattedLastSync.isNotBlank()) {
                                                append(stringResource(R.string.cloud_last_sync_label, formattedLastSync))
                                            } else if (email == null) {
                                                append(stringResource(R.string.cloud_never_synced))
                                            }
                                        }
                                    },
                                    fontSize = 11.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkSecondary
                                )
                            }
                            if (isSyncingNow) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.inkPrimary
                                )
                            } else if (isNetworkOnline && (allIndividuals.isNotEmpty() || allTimeStrikesCount > 0)) {
                                EditorialPillBadge(
                                    text = "${allIndividuals.size} • $allTimeStrikesCount",
                                    palette = palette,
                                    dotColor = palette.verifiedEmerald
                                )
                            }
                        }

                        if (!cloudErrorMsg.isNullOrBlank() && isNetworkOnline) {
                            Text(
                                text = cloudErrorMsg,
                                fontSize = 11.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.crimsonAccent,
                                modifier = Modifier.testTag("profile_cloud_error_banner")
                            )
                        }

                        EditorialOutlinedCapsuleButton(
                            text = stringResource(R.string.cloud_sync_upload_now),
                            icon = Icons.Default.CloudUpload,
                            onClick = { viewModel.syncAllToCloud(silent = false) },
                            enabled = !isSyncingNow && isNetworkOnline,
                            palette = palette,
                            testTag = "profile_sync_now_btn",
                            modifier = Modifier.fillMaxWidth()
                        )

                        EditorialCapsuleButton(
                            text = stringResource(R.string.sign_out_btn),
                            icon = Icons.AutoMirrored.Filled.Logout,
                            onClick = { showProfileSignOutConfirm = true },
                            palette = palette,
                            containerColor = palette.crimsonAccent,
                            contentColor = Color.White,
                            testTag = "profile_sign_out_btn",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showProfileSignOutConfirm) {
        val blockedOfflineMsg = stringResource(R.string.sign_out_blocked_offline)
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.sign_out_confirm_title),
            message = if (isNetworkOnline) {
                stringResource(R.string.sign_out_confirm_msg_wipe)
            } else {
                blockedOfflineMsg
            },
            confirmLabel = if (isNetworkOnline) {
                stringResource(R.string.sign_out_retry_sync_btn)
            } else {
                stringResource(R.string.offline_profile_placeholder)
            },
            cancelLabel = stringResource(R.string.cancel),
            icon = Icons.AutoMirrored.Filled.Logout,
            isDestructive = true,
            isDarkTheme = isDarkTheme,
            useDialogWindow = true,
            dialogTestTag = "profile_sign_out_confirm_dialog",
            confirmTestTag = "profile_confirm_sign_out_btn",
            cancelTestTag = "profile_cancel_sign_out_btn",
            onConfirm = {
                if (!isNetworkOnline) {
                    viewModel.notifyMessage(blockedOfflineMsg)
                    return@LuxuryGlassConfirmDialog
                }
                showProfileSignOutConfirm = false
                onSignOut()
            },
            onDismiss = { showProfileSignOutConfirm = false }
        )
    }

    // Editorial Studio Username Customization Dialog
    if (showEditNameDialog) {
        val allGameTitles = remember {
            (ProfileMasterInventory.MASTER_TITLES + ProfileMasterInventory.MILESTONE_PEAK_TITLE)
        }
        Dialog(
            onDismissRequest = { showEditNameDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            EditorialSectionCard(
                palette = palette,
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .widthIn(max = 400.dp)
                    .testTag("edit_username_luxury_dialog"),
                cornerRadius = 26.dp,
                contentPadding = 22.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = { showEditNameDialog = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isAr) "إغلاق" else "Close",
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(listOf(palette.sageHeroTop, palette.sageHeroBottom))
                            )
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (isAr) "تخصيص الاسم الشخصي" else "Customize Striker Name",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (isAr) "اكتب اسمك المفضّل أو ولّد اسماً فخماً من ألقاب اللعبة" else "Enter your preferred name or generate one from game titles",
                        fontSize = 11.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        singleLine = true,
                        label = { Text(if (isAr) "الاسم الجديد" else "New Name", fontSize = 12.sp) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.inkPrimary,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedTextColor = palette.inkPrimary,
                            unfocusedTextColor = palette.inkPrimary,
                            focusedLabelColor = palette.inkPrimary,
                            unfocusedLabelColor = palette.inkMuted,
                            cursorColor = palette.inkPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    EditorialOutlinedCapsuleButton(
                        text = if (isAr) "توليد اسم عشوائي من الألقاب" else "Generate Random Title Name",
                        icon = Icons.Default.Casino,
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            val candidates = allGameTitles.filter { it.getLocalizedTitle(currentLang) != tempName.trim() }
                            val picked = (if (candidates.isNotEmpty()) candidates else allGameTitles).random()
                            tempName = picked.getLocalizedTitle(currentLang)
                        },
                        palette = palette,
                        testTag = "profile_random_title_btn",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    EditorialCapsuleButton(
                        text = if (isAr) "تأكيد الاسم" else "Confirm Name",
                        icon = Icons.Default.Check,
                        enabled = tempName.trim().isNotEmpty(),
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            ProfileManager.setUserName(context, tempName)
                            showEditNameDialog = false
                        },
                        palette = palette,
                        testTag = "profile_confirm_name_btn",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    sub: String,
    icon: ImageVector,
    color: Color,
    palette: EditorialProfilePalette = rememberEditorialProfilePalette()
) {
    EditorialInnerPanel(
        palette = palette,
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = 12.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontFamily = PlusJakartaSans,
                color = palette.inkSecondary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            fontSize = 17.sp,
            fontFamily = PlayfairDisplay,
            fontWeight = FontWeight.Bold,
            color = palette.inkPrimary
        )
        Text(
            text = sub,
            fontSize = 10.sp,
            fontFamily = PlusJakartaSans,
            color = palette.inkMuted
        )
    }
}
