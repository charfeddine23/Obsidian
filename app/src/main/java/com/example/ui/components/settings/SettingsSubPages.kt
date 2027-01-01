package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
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
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DayOrange
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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
    val firebaseUser = remember {
        if (isRobolectricRuntime()) null else runCatching { Firebase.auth.currentUser }.getOrNull()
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
