package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.remote.CloudSyncStatus
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
            border = BorderStroke(1.dp, palette.cardBorder)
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
