package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import com.example.BuildConfig
import com.example.data.remote.CloudSyncStatus
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateState
import com.example.ui.map.isRobolectricRuntime
import com.example.util.BiometricAvailability
import com.example.util.CallNotificationHelper
import com.example.util.FingerprintAuthHelper
import com.example.util.rememberFragmentActivity
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.R
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CaveatHandwriting
import com.example.ui.theme.CosmicDarkSurface
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.LiquidGlassConfig
import com.example.ui.theme.LiquidGlassConfigDefaults
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel

private enum class SettingsSubPage {
    MAIN,
    CLOUD_SYNC,
    CALL_DETECTION,
    SECURITY_PRIVACY,
    PREFERENCES_LANGUAGE,
    UPDATES_VERSION,
    BACKUP_RESTORE,
    RESET_LEVELS
}

internal const val SETTINGS_DRAWER_BLUR_RATIO = 0.90f

internal fun resolveSettingsDrawerGlassConfig(base: LiquidGlassConfig): LiquidGlassConfig {
    val targetBlurDp = LiquidGlassConfigDefaults.BLUR_INTENSITY_RANGE.endInclusive * SETTINGS_DRAWER_BLUR_RATIO
    return base.copy(
        blurIntensityDp = maxOf(base.blurIntensityDp, targetBlurDp),
        tintScrim = maxOf(base.tintScrim, 0.48f)
    ).clamped()
}

/**
 * Right-Anchored Partial-Width Slide-Out Settings Drawer:
 * Slides out smoothly from the physical right edge of the screen, covers ~82% width (max 350dp)
 * with a dimmed scrim on the left, preserving full RTL/LTR direction inside the panel.
 * Clicking any setting enters its dedicated sub-page cleanly instead of accordions.
 */
@Composable
fun SettingsSideDrawer(
    visible: Boolean,
    viewModel: IndividualViewModel,
    onDismiss: () -> Unit,
    onLockAppNow: () -> Unit,
    onOpenHeatmap: (() -> Unit)? = null,
    onOpenAppearance: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    val appLayoutDirection = LocalLayoutDirection.current
    var currentSubPage by remember { mutableStateOf(SettingsSubPage.MAIN) }

    LaunchedEffect(visible) {
        if (!visible) {
            currentSubPage = SettingsSubPage.MAIN
        }
    }

    BackHandler(enabled = visible) {
        if (currentSubPage != SettingsSubPage.MAIN) {
            currentSubPage = SettingsSubPage.MAIN
        } else {
            onDismiss()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Dimmed Scrim Overlay (tapping outside closes drawer)
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(animationSpec = tween(220)),
                exit = fadeOut(animationSpec = tween(200))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                        .testTag("settings_drawer_scrim")
                )
            }

            // Sliding Partial-Width Right-Edge Panel
            AnimatedVisibility(
                visible = visible,
                modifier = Modifier.align(Alignment.CenterEnd),
                enter = slideInHorizontally(
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    initialOffsetX = { fullWidth -> fullWidth }
                ) + fadeIn(animationSpec = tween(180)),
                exit = slideOutHorizontally(
                    animationSpec = tween(durationMillis = 220),
                    targetOffsetX = { fullWidth -> fullWidth }
                ) + fadeOut(animationSpec = tween(160))
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                    val isDarkTheme = LocalAppDarkTheme.current
                    val panelShape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
                    val panelBrush = if (isDarkTheme) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFA091226),
                                Color(0xFA0D1831),
                                Color(0xFA070D1B)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFAF8FBFF),
                                Color(0xFFEEF4FA)
                            )
                        )
                    }
                    val panelBorderBrush = if (isDarkTheme) {
                        Brush.verticalGradient(
                            colors = listOf(
                                NeonCyan.copy(alpha = 0.68f),
                                NeonViolet.copy(alpha = 0.48f),
                                NeonCyan.copy(alpha = 0.35f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0EA5E9).copy(alpha = 0.45f),
                                Color(0xFFCBD5E1)
                            )
                        )
                    }

                    // Wrap in LTR for rounded corners strictly on physical left face of drawer
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        val glassConfig = LocalLiquidGlassConfig.current
                        val drawerGlassConfig = remember(glassConfig) {
                            resolveSettingsDrawerGlassConfig(glassConfig)
                        }
                        val backdropCapture = LocalAppBackdropCapture.current
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.82f)
                                .widthIn(min = 270.dp, max = 350.dp)
                                .then(
                                    if (glassConfig.customGlassEnabled) {
                                        Modifier.liquidGlassBackdropRefraction(
                                            backdropLayer = backdropCapture?.layer,
                                            backdropCoordsProvider = backdropCapture?.getRootCoordinates,
                                            backdropReadyProvider = backdropCapture?.isReady,
                                            cornerRadiusDp = 28.dp,
                                            shape = panelShape,
                                            config = drawerGlassConfig,
                                            accentColor = if (isDarkTheme) NeonCyan else DayCyan,
                                            isDarkTheme = isDarkTheme
                                        )
                                    } else {
                                        Modifier
                                            .clip(panelShape)
                                            .background(panelBrush)
                                            .border(1.4.dp, panelBorderBrush, panelShape)
                                    }
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {} // Consume taps inside panel so scrim doesn't trigger
                                )
                                .testTag("settings_drawer_panel")
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val r = size.width * 0.85f
                                if (size.minDimension >= 2f && r >= 1f) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                NeonCyan.copy(alpha = if (isDarkTheme) 0.14f else 0.08f),
                                                Color.Transparent
                                            ),
                                            center = Offset(size.width * 0.2f, 0f),
                                            radius = r
                                        ),
                                        center = Offset(size.width * 0.2f, 0f),
                                        radius = r
                                    )
                                }
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                                SettingsPanelBody(
                                    viewModel = viewModel,
                                    currentSubPage = currentSubPage,
                                    onSelectSubPage = { currentSubPage = it },
                                    onDismiss = onDismiss,
                                    onLockAppNow = onLockAppNow,
                                    onOpenHeatmap = onOpenHeatmap,
                                    onOpenAppearance = onOpenAppearance,
                                    onSignOut = onSignOut,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPanelBody(
    viewModel: IndividualViewModel,
    currentSubPage: SettingsSubPage,
    onSelectSubPage: (SettingsSubPage) -> Unit,
    onDismiss: () -> Unit,
    onLockAppNow: () -> Unit,
    onOpenHeatmap: (() -> Unit)? = null,
    onOpenAppearance: () -> Unit = {},
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hostActivity = rememberFragmentActivity()
    val lifecycleOwner = LocalLifecycleOwner.current
    val isFingerprintLockEnabled by viewModel.isFingerprintLockEnabled
    val isScreenshotBlockingEnabled by viewModel.isScreenshotBlockingEnabled
    val isHapticFeedbackEnabled by viewModel.isHapticFeedbackEnabled
    val isAutoUpdateEnabled by viewModel.isAutoUpdateEnabled
    val isAutoCloudSyncEnabled by viewModel.isAutoCloudSyncEnabled
    val lastCloudSyncAtMillis by viewModel.lastCloudSyncAtMillis
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val glassConfig by viewModel.liquidGlassConfig.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val firebaseUser = remember(currentSubPage) {
        if (isRobolectricRuntime()) null else runCatching { Firebase.auth.currentUser }.getOrNull()
    }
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
    val promptTitleStr = stringResource(R.string.fingerprint_prompt_title)
    val setupSubtitleStr = stringResource(R.string.fingerprint_setup_subtitle)
    val cancelLabelStr = stringResource(R.string.cancel)
    val notEnrolledMsgStr = stringResource(R.string.fingerprint_not_enrolled)
    val unavailableMsgStr = stringResource(R.string.fingerprint_unavailable)
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var showCloudRestoreConfirmDialog by remember { mutableStateOf(false) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }
    var showResetAllLevelsConfirmDialog by remember { mutableStateOf(false) }
    val isDarkTheme = LocalAppDarkTheme.current

    val permissionsToRequest = remember {
        buildList {
            add(Manifest.permission.READ_PHONE_STATE)
            add(Manifest.permission.READ_CALL_LOG)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var callPermissionsGranted by remember {
        mutableStateOf(
            permissionsToRequest.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        callPermissionsGranted = results.values.all { it }
    }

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

    // Liquid Glass v5 Appearance Tokens (Zero Day/Night Color Overlap)
    val cardBg = if (isDarkTheme) Color(0x221E293B) else Color(0xFFFFFFFF)
    val cardBorder = if (isDarkTheme) Color(0x3538BDF8) else Color(0xFFCBD5E1)
    val titleColor = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0B132B)
    val descColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF334155)
    val activeCyan = if (isDarkTheme) NeonCyan else DayCyan
    val activeTurquoise = if (isDarkTheme) NeonEmerald else DayEmerald
    val primaryActionTeal = if (isDarkTheme) Color(0xFF0E7490) else Color(0xFF0F766E)
    val sensitiveRed = if (isDarkTheme) NeonRose else DayRose
    val activeViolet = if (isDarkTheme) NeonViolet else DayPurple
    fun glassOrCard(accent: Color = activeCyan, cornerDp: Int = 16, isBtn: Boolean = false): Modifier =
        if (glassConfig.customGlassEnabled) {
            Modifier.liquidGlassSurface(
                accentColor = accent,
                isDarkTheme = isDarkTheme,
                isButton = isBtn,
                cornerRadiusOverrideDp = cornerDp.dp
            )
        } else {
            Modifier
                .clip(RoundedCornerShape(cornerDp.dp))
                .background(cardBg)
                .border(1.dp, cardBorder, RoundedCornerShape(cornerDp.dp))
        }

    val subPageTitle = when (currentSubPage) {
        SettingsSubPage.MAIN -> stringResource(R.string.settings)
        SettingsSubPage.CLOUD_SYNC -> stringResource(R.string.cloud_sync_nav_title)
        SettingsSubPage.CALL_DETECTION -> stringResource(R.string.call_detection_title)
        SettingsSubPage.SECURITY_PRIVACY -> when (currentLang) {
            "ar" -> "الأمان والخصوصية"
            "fr" -> "Sécurité & Confidentialité"
            else -> "Security & Privacy"
        }
        SettingsSubPage.PREFERENCES_LANGUAGE -> stringResource(R.string.settings_preferences_section)
        SettingsSubPage.UPDATES_VERSION -> stringResource(R.string.version_information)
        SettingsSubPage.BACKUP_RESTORE -> stringResource(R.string.backup_and_restore)
        SettingsSubPage.RESET_LEVELS -> stringResource(R.string.reset_all_levels_btn)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header (shows Back arrow on any sub-page to return to main Settings list)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (currentSubPage != SettingsSubPage.MAIN) {
                    IconButton(
                        onClick = { onSelectSubPage(SettingsSubPage.MAIN) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_subpage_back_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .then(
                                    if (glassConfig.customGlassEnabled) {
                                        Modifier.liquidGlassSurface(
                                            shape = CircleShape,
                                            accentColor = activeCyan,
                                            isDarkTheme = isDarkTheme,
                                            isButton = true,
                                            cornerRadiusOverrideDp = 19.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(CircleShape)
                                            .background(activeCyan.copy(alpha = 0.15f))
                                            .border(1.dp, activeCyan.copy(alpha = 0.55f), CircleShape)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cancel),
                                tint = activeCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .then(
                                if (glassConfig.customGlassEnabled) {
                                    Modifier.liquidGlassSurface(
                                        shape = RoundedCornerShape(12.dp),
                                        accentColor = activeCyan,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 12.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(activeCyan.copy(alpha = 0.15f))
                                        .border(1.dp, activeCyan, RoundedCornerShape(12.dp))
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = activeCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subPageTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                        maxLines = 1
                    )
                    Text(
                        text = if (currentSubPage == SettingsSubPage.MAIN) {
                            stringResource(R.string.app_name)
                        } else {
                            stringResource(R.string.settings)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = activeCyan
                    )
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("settings_drawer_close_btn")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .then(
                            if (glassConfig.customGlassEnabled) {
                                Modifier.liquidGlassSurface(
                                    shape = CircleShape,
                                    accentColor = activeCyan,
                                    isDarkTheme = isDarkTheme,
                                    isButton = true
                                )
                            } else {
                                Modifier
                                    .clip(CircleShape)
                                    .background(if (isDarkTheme) Color(0x1E38BDF8) else Color(0x140284C7))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cancel),
                        tint = descColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        AnimatedContent(
            targetState = currentSubPage,
            transitionSpec = {
                if (targetState != SettingsSubPage.MAIN) {
                    (slideInHorizontally(tween(180)) { it / 3 } + fadeIn(tween(160))) togetherWith
                        (slideOutHorizontally(tween(150)) { -it / 4 } + fadeOut(tween(140)))
                } else {
                    (slideInHorizontally(tween(180)) { -it / 3 } + fadeIn(tween(160))) togetherWith
                        (slideOutHorizontally(tween(150)) { it / 4 } + fadeOut(tween(140)))
                }
            },
            modifier = Modifier.weight(1f),
            label = "settings_subpage_transition"
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (page) {
                    SettingsSubPage.MAIN -> {
                        // 1. Dedicated Appearance Hub Entry (Theme Mode + Custom Liquid Glass + AGSL Lab)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .then(
                                    if (glassConfig.customGlassEnabled) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = activeViolet,
                                            secondaryColor = activeCyan,
                                            isDarkTheme = isDarkTheme,
                                            isButton = true,
                                            cornerRadiusOverrideDp = 16.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(cardBg)
                                            .border(1.2.dp, activeViolet.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                    }
                                )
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
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(activeViolet.copy(alpha = 0.16f))
                                        .border(1.dp, activeViolet.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Palette,
                                        contentDescription = null,
                                        tint = activeViolet,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_appearance_btn),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.5.sp,
                                            color = titleColor
                                        )
                                        Icon(
                                            imageVector = when (themeMode) {
                                                AppThemeMode.LIGHT -> Icons.Default.LightMode
                                                AppThemeMode.DARK -> Icons.Default.DarkMode
                                                AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                            },
                                            contentDescription = null,
                                            tint = activeCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.settings_appearance_desc),
                                        fontSize = 11.sp,
                                        color = descColor
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = activeViolet,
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
                            accentColor = activeTurquoise,
                            isDarkTheme = isDarkTheme,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            descColor = descColor,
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
                                accentColor = if (isDarkTheme) NeonAmber else DayOrange,
                                isDarkTheme = isDarkTheme,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                titleColor = titleColor,
                                descColor = descColor,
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
                            accentColor = activeCyan,
                            isDarkTheme = isDarkTheme,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            descColor = descColor,
                            onClick = { onSelectSubPage(SettingsSubPage.CALL_DETECTION) },
                            testTag = "settings_nav_call_detection"
                        )

                        // 4. Security & Privacy (Fingerprint + Non-Screenshot Protection) Sub-Page Entry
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
                            accentColor = sensitiveRed,
                            isDarkTheme = isDarkTheme,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            descColor = descColor,
                            onClick = { onSelectSubPage(SettingsSubPage.SECURITY_PRIVACY) },
                            testTag = "settings_nav_security"
                        )

                        // 5. Language & Haptics Sub-Page Entry
                        SettingsNavRow(
                            title = stringResource(R.string.settings_preferences_section),
                            subtitle = "${currentLang.uppercase(Locale.US)} • ${stringResource(R.string.haptic_feedback_title)}",
                            icon = Icons.Default.Language,
                            accentColor = activeTurquoise,
                            isDarkTheme = isDarkTheme,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            descColor = descColor,
                            onClick = { onSelectSubPage(SettingsSubPage.PREFERENCES_LANGUAGE) },
                            testTag = "settings_nav_preferences"
                        )

                        // 6. Version & Updates Sub-Page Entry
                        SettingsNavRow(
                            title = stringResource(R.string.version_information),
                            subtitle = "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})",
                            icon = Icons.Default.SystemUpdate,
                            accentColor = activeCyan,
                            isDarkTheme = isDarkTheme,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            descColor = descColor,
                            onClick = { onSelectSubPage(SettingsSubPage.UPDATES_VERSION) },
                            testTag = "settings_nav_updates"
                        )

                        // 7. Cloud Backup & Restore Sub-Page Entry
                        SettingsNavRow(
                            title = stringResource(R.string.backup_and_restore),
                            subtitle = "Google Drive",
                            icon = Icons.Default.CloudSync,
                            accentColor = primaryActionTeal,
                            isDarkTheme = isDarkTheme,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            descColor = descColor,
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
                            accentColor = sensitiveRed,
                            isDarkTheme = isDarkTheme,
                            cardBg = cardBg,
                            cardBorder = cardBorder,
                            titleColor = titleColor,
                            descColor = descColor,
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
                                tint = Color(0x6094A3B8),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Obsidian v${BuildConfig.VERSION_NAME} • Developed by Charfeddine Kahlessenane",
                                fontSize = 10.sp,
                                color = Color(0x8094A3B8)
                            )
                        }
                    }

                    SettingsSubPage.CLOUD_SYNC -> {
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
                                .then(glassOrCard(accent = activeTurquoise))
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
                                        .background(activeTurquoise.copy(alpha = 0.16f))
                                        .border(1.dp, activeTurquoise.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = stringResource(R.string.cloud_sync_nav_title),
                                        tint = activeTurquoise,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = firebaseUser?.displayName?.takeIf { it.isNotBlank() }
                                            ?: stringResource(
                                                if (firebaseUser != null) R.string.cloud_account_connected
                                                else R.string.cloud_account_guest
                                            ),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = titleColor
                                    )
                                    Text(
                                        text = firebaseUser?.email?.takeIf { it.isNotBlank() }
                                            ?: stringResource(R.string.cloud_sync_section_title),
                                        fontSize = 11.sp,
                                        color = descColor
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
                                        color = activeCyan
                                    )
                                    Text(
                                        text = (cloudSyncStatus as CloudSyncStatus.Syncing).message
                                            .ifBlank { stringResource(R.string.cloud_syncing_now) },
                                        fontSize = 11.sp,
                                        color = activeCyan,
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
                                    color = if (!errorMsg.isNullOrBlank()) sensitiveRed else descColor
                                )
                            }
                        }

                        // Auto Cloud Sync Switch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(glassOrCard(accent = activeCyan))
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
                                    tint = activeCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.cloud_auto_sync_title),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = titleColor
                                    )
                                    Text(
                                        text = stringResource(R.string.cloud_auto_sync_desc),
                                        fontSize = 11.sp,
                                        color = descColor
                                    )
                                }
                            }
                            Switch(
                                checked = isAutoCloudSyncEnabled,
                                onCheckedChange = { viewModel.setAutoCloudSyncEnabled(it) },
                                modifier = Modifier.testTag("settings_auto_cloud_sync_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = activeCyan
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
                                enabled = !isSyncingNow,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_cloud_upload_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = primaryActionTeal)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.cloud_sync_upload_now),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            GlassOutlinedButton(
                                onClick = { showCloudRestoreConfirmDialog = true },
                                enabled = !isSyncingNow,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_cloud_restore_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, activeCyan)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = activeCyan
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.cloud_sync_restore_now),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor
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
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = sensitiveRed,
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
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    SettingsSubPage.CALL_DETECTION -> {
                        // Striker Call Detection & Alerts
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(glassOrCard(accent = activeCyan))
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
                            tint = activeCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.call_detection_title),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = titleColor
                            )
                            Text(
                                text = stringResource(R.string.call_detection_desc),
                                fontSize = 11.sp,
                                color = descColor
                            )
                        }
                    }

                    if (callPermissionsGranted) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x2210B981))
                                .border(1.dp, Color(0xFF10B981), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.call_permissions_active),
                                color = Color(0xFF10B981),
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
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = primaryActionTeal)
                        ) {
                            Text(
                                text = stringResource(R.string.call_permissions_grant),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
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
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, activeCyan)
                    ) {
                        Text(
                            text = stringResource(R.string.test_call_alert),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeCyan
                        )
                    }
                }
            }
                    }

                    SettingsSubPage.SECURITY_PRIVACY -> {
                        // 1. Fingerprint Authentication Section (قفل التطبيق ببصمة الإصبع)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(glassOrCard(accent = activeCyan))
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
                                tint = activeCyan,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.fingerprint_lock),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = titleColor
                                )
                                Text(
                                    text = stringResource(R.string.fingerprint_lock_desc),
                                    fontSize = 11.sp,
                                    color = descColor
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
                                checkedThumbColor = activeCyan,
                                checkedTrackColor = activeCyan.copy(alpha = 0.4f)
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
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, activeCyan.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = null,
                                tint = activeCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.fingerprint_open_settings),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = activeCyan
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
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = sensitiveRed)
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
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // 2. Non-Screenshot Protection Setting (منع أو السماح بلقطات الشاشة)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(glassOrCard(accent = activeCyan))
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
                                tint = activeCyan,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.screenshot_protection_title),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = titleColor
                                )
                                Text(
                                    text = stringResource(R.string.screenshot_protection_desc),
                                    fontSize = 11.sp,
                                    color = descColor
                                )
                            }
                        }

                        Switch(
                            checked = isScreenshotBlockingEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setScreenshotBlockingEnabled(enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = activeCyan,
                                checkedTrackColor = activeCyan.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.testTag("screenshot_blocking_switch")
                        )
                    }
                }
            }

                    SettingsSubPage.PREFERENCES_LANGUAGE -> {
                        // Haptic Feedback Setting
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(glassOrCard(accent = activeTurquoise))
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
                                tint = activeCyan,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.haptic_feedback_title),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = titleColor
                                )
                                Text(
                                    text = stringResource(R.string.haptic_feedback_desc),
                                    fontSize = 11.sp,
                                    color = descColor
                                )
                            }
                        }

                        Switch(
                            checked = isHapticFeedbackEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setHapticFeedbackEnabled(enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = activeCyan,
                                checkedTrackColor = activeCyan.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.testTag("haptic_feedback_switch")
                        )
                    }
                }

                // Language Selector
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(glassOrCard(accent = activeCyan))
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = activeCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.language),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = titleColor
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val languages = listOf(
                        Triple("ar", "العربية (Arabic - RTL)", "AR"),
                        Triple("fr", "Français (French)", "FR"),
                        Triple("en", "English", "EN")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        languages.forEach { (code, _, tag) ->
                            val isSelected = currentLang == code
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (glassConfig.customGlassEnabled) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = activeCyan,
                                                isDarkTheme = isDarkTheme,
                                                isButton = true,
                                                selected = isSelected,
                                                isInnerPanel = true,
                                                cornerRadiusOverrideDp = 10.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSelected) activeCyan.copy(alpha = 0.15f) else if (isDarkTheme) Color(0x15FFFFFF) else Color(0xFFF8FAFC))
                                                .border(
                                                    1.dp,
                                                    if (isSelected) activeCyan else cardBorder,
                                                    RoundedCornerShape(10.dp)
                                                )
                                        }
                                    )
                                    .clickable { viewModel.setLanguage(code) }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tag,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                                    color = if (isSelected) activeCyan else descColor
                                )
                            }
                        }
                    }
                }
            }

                    SettingsSubPage.UPDATES_VERSION -> {
                        // Version Information & In-App Auto-Update (100% opaque, zero transparency)
                val updateCardBg = if (isDarkTheme) Color(0xFF0C1527) else Color(0xFFFFFFFF)
                val updatePanelBase = if (isDarkTheme) Color(0xFF13203A) else Color(0xFFF1F5F9)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(updateCardBg)
                        .border(1.dp, lerp(updateCardBg, activeCyan, 0.42f), RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = activeCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.version_information),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = titleColor
                            )
                        }

                        // Version Pill Badge
                        val versionBadgeColor = if (isDarkTheme) activeCyan else primaryActionTeal
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(versionBadgeColor.copy(alpha = 0.14f))
                                .border(1.dp, versionBadgeColor, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = versionBadgeColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.app_version),
                            fontSize = 12.sp,
                            color = descColor
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.build_number),
                            fontSize = 12.sp,
                            color = descColor
                        )
                        Text(
                            text = "#${BuildConfig.VERSION_CODE}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = activeCyan
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    HorizontalDivider(color = cardBorder.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(10.dp))

                    // Auto-Update Toggle (التحديث التلقائي من داخل التطبيق)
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
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = activeCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = when (currentLang) {
                                        "ar" -> "التحديث التلقائي من داخل التطبيق"
                                        "fr" -> "Mise à jour automatique intégrée"
                                        else -> "In-App Auto-Update"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = titleColor
                                )
                                Text(
                                    text = when (currentLang) {
                                        "ar" -> "التحقق تلقائياً من توفر إصدارات جديدة على GitHub"
                                        "fr" -> "Vérifier automatiquement les mises à jour sur GitHub"
                                        else -> "Automatically check for new releases on GitHub"
                                    },
                                    fontSize = 10.sp,
                                    color = descColor
                                )
                            }
                        }

                        Switch(
                            checked = isAutoUpdateEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setAutoUpdateEnabled(enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = activeCyan,
                                checkedTrackColor = activeCyan.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.testTag("auto_update_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Live Update Status Card (100% opaque)
                    when (val state = appUpdateState) {
                        is AppUpdateState.Checking -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(lerp(updatePanelBase, activeCyan, 0.14f))
                                    .border(1.dp, lerp(updatePanelBase, activeCyan, 0.45f), RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = activeCyan
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when (currentLang) {
                                        "ar" -> "جاري التحقق من وجود تحديثات..."
                                        "fr" -> "Recherche de mises à jour..."
                                        else -> "Checking for updates..."
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = titleColor
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        is AppUpdateState.UpToDate -> {
                            val upToDateColor = if (isDarkTheme) NeonEmerald else DayEmerald
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(lerp(updatePanelBase, upToDateColor, 0.14f))
                                    .border(1.dp, lerp(updatePanelBase, upToDateColor, 0.55f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = when (currentLang) {
                                        "ar" -> "تطبيقك محدث لأحدث إصدار (v${state.currentVersion})"
                                        "fr" -> "Votre application est à jour (v${state.currentVersion})"
                                        else -> "Your app is up to date (v${state.currentVersion})"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = upToDateColor
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        is AppUpdateState.UpdateAvailable -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(lerp(updatePanelBase, activeCyan, 0.14f))
                                    .border(1.dp, lerp(updatePanelBase, activeCyan, 0.55f), RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = when (currentLang) {
                                        "ar" -> "يتوفر إصدار جديد: v${state.release.versionName}"
                                        "fr" -> "Nouvelle version disponible : v${state.release.versionName}"
                                        else -> "New version available: v${state.release.versionName}"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = activeCyan
                                )
                                if (state.release.apkSizeBytes > 0L) {
                                    Text(
                                        text = when (currentLang) {
                                            "ar" -> "الحجم: ${AppUpdateManager.formatBytes(state.release.apkSizeBytes)}"
                                            "fr" -> "Taille : ${AppUpdateManager.formatBytes(state.release.apkSizeBytes)}"
                                            else -> "Size: ${AppUpdateManager.formatBytes(state.release.apkSizeBytes)}"
                                        },
                                        fontSize = 11.sp,
                                        color = descColor
                                    )
                                }
                                if (state.release.releaseNotes.isNotBlank()) {
                                    Text(
                                        text = state.release.releaseNotes.take(180),
                                        fontSize = 10.sp,
                                        color = descColor,
                                        maxLines = 3
                                    )
                                }
                                Button(
                                    onClick = { viewModel.downloadAppUpdate(state.release) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_download_update_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primaryActionTeal,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when (currentLang) {
                                            "ar" -> "تحميل التحديث داخل التطبيق"
                                            "fr" -> "Télécharger la mise à jour"
                                            else -> "Download Update In-App"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        is AppUpdateState.Downloading -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(lerp(updatePanelBase, activeCyan, 0.14f))
                                    .border(1.dp, lerp(updatePanelBase, activeCyan, 0.55f), RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val pctText = if (state.progress >= 0f) {
                                    "${(state.progress * 100).toInt()}%"
                                } else {
                                    "..."
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = when (currentLang) {
                                            "ar" -> "جاري التحميل داخل التطبيق ($pctText)"
                                            "fr" -> "Téléchargement ($pctText)"
                                            else -> "Downloading In-App ($pctText)"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = activeCyan
                                    )
                                    Text(
                                        text = "${AppUpdateManager.formatBytes(state.bytesDownloaded)} / ${AppUpdateManager.formatBytes(state.totalBytes)}",
                                        fontSize = 10.sp,
                                        color = descColor
                                    )
                                }
                                if (state.progress >= 0f) {
                                    LinearProgressIndicator(
                                        progress = { state.progress },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = activeCyan,
                                        trackColor = lerp(updatePanelBase, activeCyan, 0.25f)
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = activeCyan,
                                        trackColor = lerp(updatePanelBase, activeCyan, 0.25f)
                                    )
                                }
                                OutlinedButton(
                                    onClick = { viewModel.cancelAppUpdateDownload() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = updateCardBg
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, lerp(updateCardBg, sensitiveRed, 0.65f))
                                ) {
                                    Text(
                                        text = when (currentLang) {
                                            "ar" -> "إلغاء التحميل"
                                            "fr" -> "Annuler le téléchargement"
                                            else -> "Cancel Download"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = sensitiveRed
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        is AppUpdateState.ReadyToInstall -> {
                            val readyColor = if (isDarkTheme) NeonEmerald else DayEmerald
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(lerp(updatePanelBase, readyColor, 0.14f))
                                    .border(1.dp, lerp(updatePanelBase, readyColor, 0.6f), RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = when (currentLang) {
                                        "ar" -> "تم تحميل الإصدار v${state.release.versionName} بنجاح داخل التطبيق"
                                        "fr" -> "Version v${state.release.versionName} téléchargée avec succès"
                                        else -> "Version v${state.release.versionName} downloaded successfully"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = readyColor
                                )
                                Button(
                                    onClick = { viewModel.installAppUpdate(state.apkFile) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_install_update_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF059669),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.InstallMobile,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when (currentLang) {
                                            "ar" -> "تثبيت التحديث الآن"
                                            "fr" -> "Installer maintenant"
                                            else -> "Install Update Now"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        is AppUpdateState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(lerp(updatePanelBase, sensitiveRed, 0.14f))
                                    .border(1.dp, lerp(updatePanelBase, sensitiveRed, 0.5f), RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = state.getLocalizedMessage(currentLang),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sensitiveRed
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { viewModel.checkForAppUpdate(isAutoCheck = false) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = updateCardBg
                                        ),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, lerp(updateCardBg, titleColor, 0.35f))
                                    ) {
                                        Text(
                                            text = when (currentLang) {
                                                "ar" -> "إعادة المحاولة"
                                                "fr" -> "Réessayer"
                                                else -> "Retry"
                                            },
                                            fontSize = 11.sp,
                                            color = titleColor
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { AppUpdateManager.openUrlExternally(context, state.fallbackUrl) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = updateCardBg
                                        ),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, lerp(updateCardBg, activeCyan, 0.55f))
                                    ) {
                                        Text(
                                            text = when (currentLang) {
                                                "ar" -> "فتح GitHub"
                                                "fr" -> "Ouvrir GitHub"
                                                else -> "Open GitHub"
                                            },
                                            fontSize = 11.sp,
                                            color = activeCyan
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        AppUpdateState.Idle -> Unit
                    }

                    // Manual Update Check Button (100% opaque)
                    OutlinedButton(
                        onClick = { viewModel.checkForAppUpdate(isAutoCheck = false) },
                        enabled = appUpdateState !is AppUpdateState.Checking && appUpdateState !is AppUpdateState.Downloading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_update_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = updatePanelBase,
                            disabledContainerColor = updatePanelBase
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, lerp(updateCardBg, activeCyan, 0.65f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = activeCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (currentLang) {
                                "ar" -> "التحقق من وجود تحديثات الآن"
                                "fr" -> "Vérifier les mises à jour"
                                else -> "Check for Updates Now"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = activeCyan
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (currentLang) {
                            "ar" -> "مستودع التحديثات: github.com/charfeddine23/Obsidian"
                            "fr" -> "Dépôt des mises à jour : github.com/charfeddine23/Obsidian"
                            else -> "Update Repository: github.com/charfeddine23/Obsidian"
                        },
                        fontSize = 10.sp,
                        color = descColor
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Developer Attribution
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (glassConfig.customGlassEnabled) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = activeCyan,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 10.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isDarkTheme) Color(0x1838BDF8) else Color(0xFFF1F5F9))
                                        .border(1.dp, cardBorder, RoundedCornerShape(10.dp))
                                }
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(activeCyan.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = activeCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Developed by Charfeddine Kahlessenane",
                                fontFamily = CaveatHandwriting,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = if (isDarkTheme) activeCyan else primaryActionTeal
                            )
                        }
                    }
                }
            }

                    SettingsSubPage.BACKUP_RESTORE -> {
                        // Cloud Backup & Restore (Google Drive)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(glassOrCard(accent = activeCyan))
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
                                tint = activeCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.backup_and_restore),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = titleColor
                            )
                        }

                        val driveBadgeColor = if (isDarkTheme) activeCyan else primaryActionTeal
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(driveBadgeColor.copy(alpha = 0.14f))
                                .border(1.dp, driveBadgeColor, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Drive",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = driveBadgeColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.backup_desc),
                        fontSize = 11.sp,
                        color = descColor,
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
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryActionTeal
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.backup_to_drive),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        GlassOutlinedButton(
                            onClick = {
                                openDocumentLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = primaryActionTeal
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.restore_from_drive),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor
                            )
                        }
                    }
                }
            }

                    SettingsSubPage.RESET_LEVELS -> {
                        // Total Game Levels Reset (تصفير كل المستويات إلى الصفر)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (glassConfig.customGlassEnabled) {
                                Modifier.liquidGlassSurface(
                                    accentColor = sensitiveRed,
                                    isDarkTheme = isDarkTheme,
                                    cornerRadiusOverrideDp = 16.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(sensitiveRed.copy(alpha = if (isDarkTheme) 0.12f else 0.06f))
                                    .border(1.dp, sensitiveRed.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            }
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.reset_all_levels_desc),
                        fontSize = 11.sp,
                        color = descColor,
                        lineHeight = 15.sp
                    )
                    GlassButton(
                        onClick = { showResetAllLevelsConfirmDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_all_levels_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = sensitiveRed,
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
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                    }
                }
            }
        }
    }

    // Modal Dialog to Confirm Restore Option (Merge vs Replace)
    pendingRestoreUri?.takeIf { showRestoreConfirmDialog }?.let { uri ->
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.restore_dialog_title),
            message = stringResource(R.string.restore_dialog_msg),
            confirmLabel = stringResource(R.string.restore_merge),
            cancelLabel = stringResource(R.string.cancel),
            secondaryActionLabel = stringResource(R.string.restore_replace),
            icon = Icons.Default.CloudSync,
            accentColor = activeCyan,
            isDarkTheme = isDarkTheme,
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

    // Modal Dialog to Confirm Total Reset of All Game Levels to Zero
    if (showResetAllLevelsConfirmDialog) {
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.reset_all_levels_confirm_title),
            message = stringResource(R.string.reset_all_levels_confirm_msg),
            confirmLabel = stringResource(R.string.reset_all_levels_confirm_action),
            cancelLabel = stringResource(R.string.cancel),
            icon = Icons.Default.Refresh,
            isDestructive = true,
            isDarkTheme = isDarkTheme,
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

    if (showCloudRestoreConfirmDialog) {
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.restore_dialog_title),
            message = stringResource(R.string.restore_dialog_msg),
            confirmLabel = stringResource(R.string.restore_merge),
            cancelLabel = stringResource(R.string.cancel),
            secondaryActionLabel = stringResource(R.string.restore_replace),
            icon = Icons.Default.CloudDownload,
            accentColor = activeCyan,
            isDarkTheme = isDarkTheme,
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
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.sign_out_confirm_title),
            message = stringResource(R.string.sign_out_confirm_msg),
            confirmLabel = stringResource(R.string.sign_out_confirm_action),
            cancelLabel = stringResource(R.string.cancel),
            icon = Icons.AutoMirrored.Filled.Logout,
            isDestructive = true,
            isDarkTheme = isDarkTheme,
            useDialogWindow = true,
            dialogTestTag = "sign_out_confirm_dialog",
            confirmTestTag = "confirm_sign_out_btn",
            cancelTestTag = "cancel_sign_out_btn",
            onConfirm = {
                showSignOutConfirmDialog = false
                onDismiss()
                onSignOut()
            },
            onDismiss = { showSignOutConfirmDialog = false }
        )
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    isDarkTheme: Boolean,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    descColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val glassConfig = LocalLiquidGlassConfig.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .then(
                if (glassConfig.customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        isButton = true,
                        cornerRadiusOverrideDp = 16.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(1.dp, accentColor.copy(alpha = if (isDarkTheme) 0.32f else 0.35f).let {
                            if (isDarkTheme) it else cardBorder
                        }, RoundedCornerShape(16.dp))
                }
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.15f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = titleColor,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = descColor,
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
    }
}
