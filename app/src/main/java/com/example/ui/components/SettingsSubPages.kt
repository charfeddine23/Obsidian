package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.remote.CloudSyncStatus
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DayOrange
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.BiometricAvailability
import com.example.util.CallNotificationHelper
import com.example.util.FingerprintAuthHelper
import com.example.util.rememberFragmentActivity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun rememberCallPermissionsList(): List<String> = remember {
    buildList {
        add(Manifest.permission.READ_PHONE_STATE)
        add(Manifest.permission.READ_CALL_LOG)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
internal fun SettingsMainSubPage(
    viewModel: IndividualViewModel,
    palette: SettingsPalette,
    customGlassEnabled: Boolean,
    currentLang: String,
    onSelectSubPage: (SettingsSubPage) -> Unit,
    onDismiss: () -> Unit,
    onOpenHeatmap: (() -> Unit)?,
    onOpenAppearance: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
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
                val listener = FirebaseAuth.AuthStateListener { fa ->
                    firebaseUser = fa.currentUser
                }
                runCatching { authInstance.addAuthStateListener(listener) }
                onDispose {
                    runCatching { authInstance.removeAuthStateListener(listener) }
                }
            }
        }
    }
    val permissionsToRequest = rememberCallPermissionsList()
    var callPermissionsGranted by remember {
        mutableStateOf(
            permissionsToRequest.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                callPermissionsGranted = permissionsToRequest.all {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 1. Dedicated Appearance Hub Entry (Theme Mode + Bottom Bar Liquid Glass + AGSL Lab)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.cardBg)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
            .clickable {
                onDismiss()
                onOpenAppearance()
            }
            .padding(14.dp)
            .testTag("settings_open_appearance_btn"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = palette.sagePillText,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_appearance_btn),
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = palette.titleColor
                    )
                    Icon(
                        imageVector = when (themeMode) {
                            AppThemeMode.LIGHT -> Icons.Default.LightMode
                            AppThemeMode.DARK -> Icons.Default.DarkMode
                            AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                        },
                        contentDescription = null,
                        tint = palette.activeTurquoise,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.settings_appearance_desc),
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.descColor
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = palette.mutedColor,
            modifier = Modifier.size(18.dp)
        )
    }

    // 1b. Google Account & Firebase Cloud Sync Sub-Page Entry
    SettingsNavRow(
        title = stringResource(R.string.cloud_sync_nav_title),
        subtitle = firebaseUser?.email?.takeIf { it.isNotBlank() }
            ?: firebaseUser?.displayName?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.cloud_sync_nav_desc),
        icon = Icons.Default.CloudDone,
        accentColor = palette.activeTurquoise,
        palette = palette,
        customGlassEnabled = customGlassEnabled,
        onClick = { onSelectSubPage(SettingsSubPage.CLOUD_SYNC) },
        testTag = "settings_nav_cloud_sync"
    )

    // 2. First-Strike Heatmap Direct Entry
    if (onOpenHeatmap != null) {
        SettingsNavRow(
            title = when (currentLang) {
                "ar" -> "الخريطة الحرارية للضربة الأولى"
                "fr" -> "Carte Thermique Premier Strike"
                else -> "First-Strike Heatmap"
            },
            subtitle = when (currentLang) {
                "ar" -> "عرض الخريطة الكاملة ومواقع الضربات"
                "fr" -> "Ouvrir la vue carte plein écran"
                else -> "Open full-screen geospatial heatmap"
            },
            icon = Icons.Default.Whatshot,
            accentColor = if (palette.isDarkTheme) NeonAmber else DayOrange,
            palette = palette,
            customGlassEnabled = customGlassEnabled,
            onClick = {
                onDismiss()
                onOpenHeatmap()
            },
            testTag = "settings_open_heatmap_btn"
        )
    }

    // 3. Call Detection & Alerts Sub-Page Entry
    SettingsNavRow(
        title = stringResource(R.string.call_detection_title),
        subtitle = if (callPermissionsGranted) {
            stringResource(R.string.call_permissions_active)
        } else {
            stringResource(R.string.call_detection_desc)
        },
        icon = Icons.Default.PhoneInTalk,
        accentColor = palette.activeCyan,
        palette = palette,
        customGlassEnabled = customGlassEnabled,
        onClick = { onSelectSubPage(SettingsSubPage.CALL_DETECTION) },
        testTag = "settings_nav_call_detection"
    )

    // 4. Security & Privacy Sub-Page Entry
    SettingsNavRow(
        title = when (currentLang) {
            "ar" -> "الأمان والخصوصية"
            "fr" -> "Sécurité & Confidentialité"
            else -> "Security & Privacy"
        },
        subtitle = when (currentLang) {
            "ar" -> "البصمة وحماية لقطات الشاشة"
            "fr" -> "Empreinte & protection d'écran"
            else -> "Fingerprint lock & screenshot protection"
        },
        icon = Icons.Default.Security,
        accentColor = palette.sensitiveRed,
        palette = palette,
        customGlassEnabled = customGlassEnabled,
        onClick = { onSelectSubPage(SettingsSubPage.SECURITY_PRIVACY) },
        testTag = "settings_nav_security"
    )

    // 5. Language & Haptics Sub-Page Entry
    SettingsNavRow(
        title = stringResource(R.string.settings_preferences_section),
        subtitle = "${currentLang.uppercase(Locale.US)} • ${stringResource(R.string.haptic_feedback_title)}",
        icon = Icons.Default.Language,
        accentColor = palette.activeTurquoise,
        palette = palette,
        customGlassEnabled = customGlassEnabled,
        onClick = { onSelectSubPage(SettingsSubPage.PREFERENCES_LANGUAGE) },
        testTag = "settings_nav_preferences"
    )

    // 6. Version & Updates Sub-Page Entry
    SettingsNavRow(
        title = stringResource(R.string.version_information),
        subtitle = "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})",
        icon = Icons.Default.SystemUpdate,
        accentColor = palette.activeCyan,
        palette = palette,
        customGlassEnabled = customGlassEnabled,
        onClick = { onSelectSubPage(SettingsSubPage.UPDATES_VERSION) },
        testTag = "settings_nav_updates"
    )

    // 7. Cloud Backup & Restore Sub-Page Entry
    SettingsNavRow(
        title = stringResource(R.string.backup_and_restore),
        subtitle = "Google Drive",
        icon = Icons.Default.CloudSync,
        accentColor = palette.primaryActionTeal,
        palette = palette,
        customGlassEnabled = customGlassEnabled,
        onClick = { onSelectSubPage(SettingsSubPage.BACKUP_RESTORE) },
        testTag = "settings_nav_backup"
    )

    // 8. Total Game Levels Reset Sub-Page Entry
    SettingsNavRow(
        title = stringResource(R.string.reset_all_levels_btn),
        subtitle = when (currentLang) {
            "ar" -> "إعادة التقدّم والمفاتيح إلى الصفر"
            "fr" -> "Réinitialiser la progression à 0"
            else -> "Reset levels and roadmap to 0"
        },
        icon = Icons.Default.Refresh,
        accentColor = palette.sensitiveRed,
        palette = palette,
        customGlassEnabled = customGlassEnabled,
        onClick = { onSelectSubPage(SettingsSubPage.RESET_LEVELS) },
        testTag = "settings_nav_reset"
    )

    // About Info Footer
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = palette.mutedColor,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Obsidian v${BuildConfig.VERSION_NAME} • Developed by Charfeddine Kahlessenane",
            fontSize = 10.sp,
            fontFamily = PlusJakartaSans,
            color = palette.mutedColor
        )
    }
}

@Composable
internal fun SettingsCloudSyncSubPage(
    viewModel: IndividualViewModel,
    palette: SettingsPalette,
    customGlassEnabled: Boolean,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit
) {
    val isAutoCloudSyncEnabled by viewModel.isAutoCloudSyncEnabled
    val lastCloudSyncAtMillis by viewModel.lastCloudSyncAtMillis
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val isNetworkOnline by viewModel.isNetworkOnline.collectAsStateWithLifecycle()
    val isSigningOut by viewModel.isSigningOut.collectAsStateWithLifecycle()
    var rawFirebaseUser by remember {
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
                val listener = FirebaseAuth.AuthStateListener { fa ->
                    rawFirebaseUser = fa.currentUser
                }
                runCatching { authInstance.addAuthStateListener(listener) }
                onDispose {
                    runCatching { authInstance.removeAuthStateListener(listener) }
                }
            }
        }
    }
    val firebaseUser = if (isNetworkOnline) rawFirebaseUser else null
    var showCloudRestoreConfirmDialog by remember { mutableStateOf(false) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }

    val isSyncingNow = cloudSyncStatus is CloudSyncStatus.Syncing
    val formattedLastSync = remember(lastCloudSyncAtMillis) {
        if (lastCloudSyncAtMillis > 0L) {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                .format(Date(lastCloudSyncAtMillis))
        } else {
            ""
        }
    }

    // Account Status & Last Sync Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .settingsGlassOrCard(palette, customGlassEnabled, accent = palette.activeTurquoise)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.activeTurquoise.copy(alpha = 0.16f))
                    .border(1.dp, palette.activeTurquoise.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (!isNetworkOnline) Icons.Default.CloudOff else Icons.Default.Person,
                    contentDescription = stringResource(R.string.cloud_sync_nav_title),
                    tint = if (!isNetworkOnline) palette.sensitiveRed else palette.activeTurquoise,
                    modifier = Modifier.size(20.dp)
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
                                else R.string.cloud_account_guest
                            )
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = palette.titleColor
                )
                Text(
                    text = if (!isNetworkOnline) {
                        stringResource(R.string.offline_cloud_mode_desc)
                    } else {
                        firebaseUser?.email?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.cloud_sync_section_title)
                    },
                    fontSize = 11.sp,
                    color = palette.descColor
                )
            }
        }

        if (isSyncingNow) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(15.dp),
                    strokeWidth = 2.dp,
                    color = palette.activeCyan
                )
                Text(
                    text = (cloudSyncStatus as CloudSyncStatus.Syncing).message
                        .ifBlank { stringResource(R.string.cloud_syncing_now) },
                    fontSize = 11.sp,
                    color = palette.activeCyan,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            val errorMsg = (cloudSyncStatus as? CloudSyncStatus.Error)?.message
            Text(
                text = when {
                    !errorMsg.isNullOrBlank() -> errorMsg
                    formattedLastSync.isNotBlank() -> stringResource(R.string.cloud_last_sync_label, formattedLastSync)
                    else -> stringResource(R.string.cloud_never_synced)
                },
                fontSize = 11.sp,
                color = if (!errorMsg.isNullOrBlank()) palette.sensitiveRed else palette.descColor
            )
            if (!isNetworkOnline) {
                ShimmerBlock(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    brush = rememberOfflineShimmerBrush(palette.isDarkTheme),
                    shape = RoundedCornerShape(50)
                )
            }
        }
    }

    // Auto Cloud Sync Switch
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .settingsGlassOrCard(palette, customGlassEnabled, accent = palette.activeCyan)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.CloudSync,
                contentDescription = null,
                tint = palette.activeCyan,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.cloud_auto_sync_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = palette.titleColor
                )
                Text(
                    text = stringResource(R.string.cloud_auto_sync_desc),
                    fontSize = 11.sp,
                    color = palette.descColor
                )
            }
        }
        Switch(
            checked = isAutoCloudSyncEnabled,
            onCheckedChange = { viewModel.setAutoCloudSyncEnabled(it) },
            enabled = isNetworkOnline,
            modifier = Modifier.testTag("settings_auto_cloud_sync_switch"),
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.cardBg,
                checkedTrackColor = palette.activeTurquoise
            )
        )
    }

    // Upload & Restore Cloud Actions
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GlassButton(
            onClick = { viewModel.syncAllToCloud(silent = false) },
            enabled = !isSyncingNow && isNetworkOnline,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("settings_cloud_upload_btn"),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primaryActionTeal,
                contentColor = palette.primaryActionContent
            )
        ) {
            Icon(
                imageVector = Icons.Default.CloudUpload,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = palette.primaryActionContent
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = stringResource(R.string.cloud_sync_upload_now),
                fontSize = 11.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                color = palette.primaryActionContent
            )
        }

        GlassOutlinedButton(
            onClick = { showCloudRestoreConfirmDialog = true },
            enabled = !isSyncingNow && isNetworkOnline,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("settings_cloud_restore_btn"),
            shape = RoundedCornerShape(50),
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder)
        ) {
            Icon(
                imageVector = Icons.Default.CloudDownload,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = palette.titleColor
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = stringResource(R.string.cloud_sync_restore_now),
                fontSize = 11.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                color = palette.titleColor
            )
        }
    }

    // Sign Out Button
    GlassButton(
        onClick = { showSignOutConfirmDialog = true },
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("settings_sign_out_btn"),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.sensitiveRed,
            contentColor = Color.White
        )
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Logout,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.sign_out_btn),
            fontSize = 12.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }

    if (showCloudRestoreConfirmDialog) {
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.restore_dialog_title),
            message = stringResource(R.string.restore_dialog_msg),
            confirmLabel = stringResource(R.string.restore_merge),
            cancelLabel = stringResource(R.string.cancel),
            secondaryActionLabel = stringResource(R.string.restore_replace),
            icon = Icons.Default.CloudDownload,
            accentColor = palette.activeCyan,
            isDarkTheme = palette.isDarkTheme,
            useDialogWindow = true,
            dialogTestTag = "cloud_restore_confirm_dialog",
            confirmTestTag = "cloud_restore_merge_btn",
            secondaryActionTestTag = "cloud_restore_replace_btn",
            cancelTestTag = "cloud_restore_cancel_btn",
            onSecondaryAction = {
                showCloudRestoreConfirmDialog = false
                viewModel.restoreFromCloud(replaceExisting = true)
            },
            onConfirm = {
                showCloudRestoreConfirmDialog = false
                viewModel.restoreFromCloud(replaceExisting = false)
            },
            onDismiss = { showCloudRestoreConfirmDialog = false }
        )
    }

    if (showSignOutConfirmDialog) {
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
            confirmEnabled = isNetworkOnline && !isSigningOut,
            isDarkTheme = palette.isDarkTheme,
            useDialogWindow = true,
            dialogTestTag = "sign_out_confirm_dialog",
            confirmTestTag = "confirm_sign_out_btn",
            cancelTestTag = "cancel_sign_out_btn",
            onConfirm = {
                if (!isNetworkOnline || isSigningOut) {
                    if (!isNetworkOnline) viewModel.notifyMessage(blockedOfflineMsg)
                    return@LuxuryGlassConfirmDialog
                }
                showSignOutConfirmDialog = false
                onSignOut()
            },
            onDismiss = {
                if (!isSigningOut) showSignOutConfirmDialog = false
            }
        )
    }
}

@Composable
internal fun SettingsCallDetectionSubPage(
    palette: SettingsPalette,
    customGlassEnabled: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissionsToRequest = rememberCallPermissionsList()
    var callPermissionsGranted by remember {
        mutableStateOf(
            permissionsToRequest.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                callPermissionsGranted = permissionsToRequest.all {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        callPermissionsGranted = results.values.all { it }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .settingsGlassOrCard(palette, customGlassEnabled, accent = palette.activeCyan)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.PhoneInTalk,
                    contentDescription = null,
                    tint = palette.activeCyan,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.call_detection_title),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.titleColor
                    )
                    Text(
                        text = stringResource(R.string.call_detection_desc),
                        fontSize = 11.sp,
                        color = palette.descColor
                    )
                }
            }

            if (callPermissionsGranted) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.sagePillBg)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.call_permissions_active),
                        color = palette.activeTurquoise,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!callPermissionsGranted) {
                GlassButton(
                    onClick = {
                        callPermissionLauncher.launch(permissionsToRequest.toTypedArray())
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("grant_call_permissions_btn"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryActionTeal,
                        contentColor = palette.primaryActionContent
                    )
                ) {
                    Text(
                        text = stringResource(R.string.call_permissions_grant),
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryActionContent
                    )
                }
            }

            GlassOutlinedButton(
                onClick = {
                    CallNotificationHelper.showTestNotification(context)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("test_call_alert_btn"),
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder)
            ) {
                Text(
                    text = stringResource(R.string.test_call_alert),
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = palette.titleColor
                )
            }
        }
    }
}

@Composable
internal fun SettingsSecurityPrivacySubPage(
    viewModel: IndividualViewModel,
    palette: SettingsPalette,
    customGlassEnabled: Boolean,
    onDismiss: () -> Unit,
    onLockAppNow: () -> Unit
) {
    val context = LocalContext.current
    val hostActivity = rememberFragmentActivity()
    val lifecycleOwner = LocalLifecycleOwner.current
    val isFingerprintLockEnabled by viewModel.isFingerprintLockEnabled
    val isScreenshotBlockingEnabled by viewModel.isScreenshotBlockingEnabled.collectAsStateWithLifecycle()
    val promptTitleStr = stringResource(R.string.fingerprint_prompt_title)
    val setupSubtitleStr = stringResource(R.string.fingerprint_setup_subtitle)
    val cancelLabelStr = stringResource(R.string.cancel)
    val notEnrolledMsgStr = stringResource(R.string.fingerprint_not_enrolled)
    val unavailableMsgStr = stringResource(R.string.fingerprint_unavailable)

    var biometricAvailability by remember(context, hostActivity) {
        mutableStateOf(FingerprintAuthHelper.checkAvailability(hostActivity ?: context))
    }
    DisposableEffect(lifecycleOwner, context, hostActivity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                biometricAvailability = FingerprintAuthHelper.checkAvailability(hostActivity ?: context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 1. Fingerprint Authentication Section
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .settingsGlassOrCard(palette, customGlassEnabled, accent = palette.activeCyan)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = null,
                    tint = palette.activeCyan,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.fingerprint_lock),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.titleColor
                    )
                    Text(
                        text = stringResource(R.string.fingerprint_lock_desc),
                        fontSize = 11.sp,
                        color = palette.descColor
                    )
                }
            }

            Switch(
                checked = isFingerprintLockEnabled,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        viewModel.setFingerprintLockEnabled(false)
                    } else {
                        val checkContext = hostActivity ?: context
                        val latestAvailability = FingerprintAuthHelper.checkAvailability(checkContext)
                        biometricAvailability = latestAvailability
                        when (latestAvailability) {
                            BiometricAvailability.AVAILABLE -> {
                                if (hostActivity != null) {
                                    FingerprintAuthHelper.showFingerprintPrompt(
                                        activity = hostActivity,
                                        title = promptTitleStr,
                                        subtitle = setupSubtitleStr,
                                        cancelButtonText = cancelLabelStr,
                                        onSuccess = {
                                            viewModel.setFingerprintLockEnabled(true)
                                        },
                                        onError = { err ->
                                            if (err.isNotBlank()) {
                                                viewModel.notifyMessage(err)
                                            }
                                        },
                                        onCancel = {
                                            // User dismissed prompt; keep fingerprint lock off cleanly
                                        }
                                    )
                                } else {
                                    viewModel.notifyMessage(unavailableMsgStr)
                                }
                            }
                            BiometricAvailability.NONE_ENROLLED -> {
                                viewModel.notifyMessage(notEnrolledMsgStr)
                            }
                            BiometricAvailability.UNAVAILABLE -> {
                                viewModel.notifyMessage(unavailableMsgStr)
                            }
                        }
                    }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.cardBg,
                    checkedTrackColor = palette.activeTurquoise
                ),
                modifier = Modifier.testTag("fingerprint_lock_switch")
            )
        }

        if (biometricAvailability == BiometricAvailability.NONE_ENROLLED) {
            Spacer(modifier = Modifier.height(10.dp))
            GlassOutlinedButton(
                onClick = { FingerprintAuthHelper.openSecuritySettings(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("fingerprint_settings_enroll_btn"),
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder)
            ) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = null,
                    tint = palette.titleColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.fingerprint_open_settings),
                    fontSize = 12.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.titleColor
                )
            }
        }

        if (isFingerprintLockEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            GlassButton(
                onClick = {
                    onDismiss()
                    onLockAppNow()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("lock_app_now_btn"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.sensitiveRed,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.lock_now),
                    fontSize = 13.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }

    // 2. Non-Screenshot Protection Setting
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .settingsGlassOrCard(palette, customGlassEnabled, accent = palette.activeCyan)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = palette.activeCyan,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.screenshot_protection_title),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.titleColor
                    )
                    Text(
                        text = stringResource(R.string.screenshot_protection_desc),
                        fontSize = 11.sp,
                        color = palette.descColor
                    )
                }
            }

            Switch(
                checked = isScreenshotBlockingEnabled,
                onCheckedChange = { enabled ->
                    viewModel.setScreenshotBlockingEnabled(enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.cardBg,
                    checkedTrackColor = palette.activeTurquoise
                ),
                modifier = Modifier.testTag("screenshot_blocking_switch")
            )
        }
    }
}
