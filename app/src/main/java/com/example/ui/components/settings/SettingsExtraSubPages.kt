package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.R
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun SettingsPreferencesSubPage(
    viewModel: IndividualViewModel,
    palette: SettingsPalette,
    customGlassEnabled: Boolean,
    currentLang: String
) {
    val isHapticFeedbackEnabled by viewModel.isHapticFeedbackEnabled

    // Haptic Feedback Setting
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .settingsGlassOrCard(palette, customGlassEnabled, accent = palette.activeTurquoise)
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
                    imageVector = Icons.Default.Vibration,
                    contentDescription = null,
                    tint = palette.activeCyan,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.haptic_feedback_title),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.titleColor
                    )
                    Text(
                        text = stringResource(R.string.haptic_feedback_desc),
                        fontSize = 11.sp,
                        color = palette.descColor
                    )
                }
            }

            Switch(
                checked = isHapticFeedbackEnabled,
                onCheckedChange = { enabled ->
                    viewModel.setHapticFeedbackEnabled(enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.cardBg,
                    checkedTrackColor = palette.activeTurquoise
                ),
                modifier = Modifier.testTag("haptic_feedback_switch")
            )
        }
    }

    // Language Selector
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .settingsGlassOrCard(palette, customGlassEnabled, accent = palette.activeCyan)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Language,
                contentDescription = null,
                tint = palette.titleColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.language),
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = palette.titleColor
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val languages = remember {
            listOf(
                Triple("ar", "العربية (Arabic - RTL)", "AR"),
                Triple("fr", "Français (French)", "FR"),
                Triple("en", "English", "EN")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(palette.softSurface)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            languages.forEach { (code, _, tag) ->
                val isSelected = currentLang == code
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isSelected) palette.primaryActionTeal
                            else Color.Transparent
                        )
                        .clickable { viewModel.setLanguage(code) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tag,
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) palette.primaryActionContent else palette.descColor
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsBackupRestoreSubPage(
    viewModel: IndividualViewModel,
    palette: SettingsPalette,
    customGlassEnabled: Boolean
) {
    val context = LocalContext.current
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportBackup(context, uri)
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingRestoreUri = uri
            showRestoreConfirmDialog = true
        }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = null,
                    tint = palette.activeCyan,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.backup_and_restore),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = palette.titleColor
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Drive",
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = palette.sagePillText
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.backup_desc),
            fontSize = 11.sp,
            color = palette.descColor,
            lineHeight = 15.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassButton(
                onClick = {
                    val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                    createDocumentLauncher.launch("Obsidian_Backup_$timestamp.json")
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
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
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.backup_to_drive),
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryActionContent
                )
            }

            GlassOutlinedButton(
                onClick = {
                    openDocumentLauncher.launch(arrayOf("application/json", "*/*"))
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder)
            ) {
                Icon(
                    imageVector = Icons.Default.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = palette.titleColor
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.restore_from_drive),
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.titleColor
                )
            }
        }
    }

    pendingRestoreUri?.takeIf { showRestoreConfirmDialog }?.let { uri ->
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.restore_dialog_title),
            message = stringResource(R.string.restore_dialog_msg),
            confirmLabel = stringResource(R.string.restore_merge),
            cancelLabel = stringResource(R.string.cancel),
            secondaryActionLabel = stringResource(R.string.restore_replace),
            icon = Icons.Default.CloudSync,
            accentColor = palette.activeCyan,
            isDarkTheme = palette.isDarkTheme,
            useDialogWindow = true,
            dialogTestTag = "restore_confirm_dialog",
            confirmTestTag = "restore_merge_btn",
            secondaryActionTestTag = "restore_replace_btn",
            cancelTestTag = "restore_cancel_btn",
            onSecondaryAction = {
                viewModel.importBackup(context, uri, replaceExisting = true)
                showRestoreConfirmDialog = false
                pendingRestoreUri = null
            },
            onConfirm = {
                viewModel.importBackup(context, uri, replaceExisting = false)
                showRestoreConfirmDialog = false
                pendingRestoreUri = null
            },
            onDismiss = {
                showRestoreConfirmDialog = false
                pendingRestoreUri = null
            }
        )
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun SettingsResetLevelsSubPage(
    viewModel: IndividualViewModel,
    palette: SettingsPalette,
    customGlassEnabled: Boolean,
    onDismiss: () -> Unit
) {
    var showResetAllLevelsConfirmDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.sensitiveRed.copy(alpha = if (palette.isDarkTheme) 0.12f else 0.06f))
            .border(1.dp, palette.sensitiveRed.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.reset_all_levels_desc),
            fontSize = 11.sp,
            color = palette.descColor,
            lineHeight = 15.sp
        )
        GlassButton(
            onClick = { showResetAllLevelsConfirmDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("reset_all_levels_btn"),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.sensitiveRed,
                contentColor = Color.White
            )
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.reset_all_levels_btn),
                fontSize = 12.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }

    if (showResetAllLevelsConfirmDialog) {
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.reset_all_levels_confirm_title),
            message = stringResource(R.string.reset_all_levels_confirm_msg),
            confirmLabel = stringResource(R.string.reset_all_levels_confirm_action),
            cancelLabel = stringResource(R.string.cancel),
            icon = Icons.Default.Refresh,
            isDestructive = true,
            isDarkTheme = palette.isDarkTheme,
            useDialogWindow = true,
            dialogTestTag = "reset_all_levels_dialog",
            confirmTestTag = "confirm_reset_all_levels_btn",
            cancelTestTag = "cancel_reset_all_levels_btn",
            onConfirm = {
                showResetAllLevelsConfirmDialog = false
                viewModel.resetAllGameLevelsToZero()
                onDismiss()
            },
            onDismiss = { showResetAllLevelsConfirmDialog = false }
        )
    }
}
