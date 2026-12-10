package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.LiquidGlassConfig
import com.example.ui.theme.LiquidGlassConfigDefaults
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.IndividualViewModel

internal enum class SettingsSubPage {
    MAIN,
    CLOUD_SYNC,
    CALL_DETECTION,
    SECURITY_PRIVACY,
    PREFERENCES_LANGUAGE,
    UPDATES_VERSION,
    BACKUP_RESTORE,
    RESET_LEVELS
}

@Immutable
internal data class SettingsPalette(
    val isDarkTheme: Boolean,
    val cardBg: Color,
    val cardBorder: Color,
    val titleColor: Color,
    val descColor: Color,
    val activeCyan: Color,
    val activeTurquoise: Color,
    val primaryActionTeal: Color,
    val sensitiveRed: Color,
    val activeViolet: Color
)

@Composable
internal fun rememberSettingsPalette(isDarkTheme: Boolean): SettingsPalette = remember(isDarkTheme) {
    SettingsPalette(
        isDarkTheme = isDarkTheme,
        cardBg = if (isDarkTheme) Color(0x221E293B) else Color(0xFFFFFFFF),
        cardBorder = if (isDarkTheme) Color(0x3538BDF8) else Color(0xFFCBD5E1),
        titleColor = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0B132B),
        descColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF334155),
        activeCyan = if (isDarkTheme) NeonCyan else DayCyan,
        activeTurquoise = if (isDarkTheme) NeonEmerald else DayEmerald,
        primaryActionTeal = if (isDarkTheme) Color(0xFF0E7490) else Color(0xFF0F766E),
        sensitiveRed = if (isDarkTheme) NeonRose else DayRose,
        activeViolet = if (isDarkTheme) NeonViolet else DayPurple
    )
}

internal fun Modifier.settingsGlassOrCard(
    palette: SettingsPalette,
    customGlassEnabled: Boolean,
    accent: Color = palette.activeCyan,
    cornerDp: Int = 16,
    isBtn: Boolean = false
): Modifier = if (customGlassEnabled) {
    this.liquidGlassSurface(
        accentColor = accent,
        isDarkTheme = palette.isDarkTheme,
        isButton = isBtn,
        cornerRadiusOverrideDp = cornerDp.dp
    )
} else {
    this
        .clip(RoundedCornerShape(cornerDp.dp))
        .background(palette.cardBg)
        .border(1.dp, palette.cardBorder, RoundedCornerShape(cornerDp.dp))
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
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val glassConfig by viewModel.liquidGlassConfig.collectAsStateWithLifecycle()
    val isDarkTheme = LocalAppDarkTheme.current
    val palette = rememberSettingsPalette(isDarkTheme)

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
        SettingsDrawerHeader(
            currentSubPage = currentSubPage,
            subPageTitle = subPageTitle,
            palette = palette,
            customGlassEnabled = glassConfig.customGlassEnabled,
            onBack = { onSelectSubPage(SettingsSubPage.MAIN) },
            onDismiss = onDismiss
        )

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
                    SettingsSubPage.MAIN -> SettingsMainSubPage(
                        viewModel = viewModel,
                        palette = palette,
                        customGlassEnabled = glassConfig.customGlassEnabled,
                        currentLang = currentLang,
                        onSelectSubPage = onSelectSubPage,
                        onDismiss = onDismiss,
                        onOpenHeatmap = onOpenHeatmap,
                        onOpenAppearance = onOpenAppearance
                    )
                    SettingsSubPage.CLOUD_SYNC -> SettingsCloudSyncSubPage(
                        viewModel = viewModel,
                        palette = palette,
                        customGlassEnabled = glassConfig.customGlassEnabled,
                        onDismiss = onDismiss,
                        onSignOut = onSignOut
                    )
                    SettingsSubPage.CALL_DETECTION -> SettingsCallDetectionSubPage(
                        palette = palette,
                        customGlassEnabled = glassConfig.customGlassEnabled
                    )
                    SettingsSubPage.SECURITY_PRIVACY -> SettingsSecurityPrivacySubPage(
                        viewModel = viewModel,
                        palette = palette,
                        customGlassEnabled = glassConfig.customGlassEnabled,
                        onDismiss = onDismiss,
                        onLockAppNow = onLockAppNow
                    )
                    SettingsSubPage.PREFERENCES_LANGUAGE -> SettingsPreferencesSubPage(
                        viewModel = viewModel,
                        palette = palette,
                        customGlassEnabled = glassConfig.customGlassEnabled,
                        currentLang = currentLang
                    )
                    SettingsSubPage.UPDATES_VERSION -> SettingsUpdatesSubPage(
                        viewModel = viewModel,
                        palette = palette,
                        customGlassEnabled = glassConfig.customGlassEnabled,
                        currentLang = currentLang
                    )
                    SettingsSubPage.BACKUP_RESTORE -> SettingsBackupRestoreSubPage(
                        viewModel = viewModel,
                        palette = palette,
                        customGlassEnabled = glassConfig.customGlassEnabled
                    )
                    SettingsSubPage.RESET_LEVELS -> SettingsResetLevelsSubPage(
                        viewModel = viewModel,
                        palette = palette,
                        customGlassEnabled = glassConfig.customGlassEnabled,
                        onDismiss = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsDrawerHeader(
    currentSubPage: SettingsSubPage,
    subPageTitle: String,
    palette: SettingsPalette,
    customGlassEnabled: Boolean,
    onBack: () -> Unit,
    onDismiss: () -> Unit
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
            if (currentSubPage != SettingsSubPage.MAIN) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("settings_subpage_back_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .then(
                                if (customGlassEnabled) {
                                    Modifier.liquidGlassSurface(
                                        shape = CircleShape,
                                        accentColor = palette.activeCyan,
                                        isDarkTheme = palette.isDarkTheme,
                                        isButton = true,
                                        cornerRadiusOverrideDp = 19.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(palette.activeCyan.copy(alpha = 0.15f))
                                        .border(1.dp, palette.activeCyan.copy(alpha = 0.55f), CircleShape)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cancel),
                            tint = palette.activeCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .then(
                            if (customGlassEnabled) {
                                Modifier.liquidGlassSurface(
                                    shape = RoundedCornerShape(12.dp),
                                    accentColor = palette.activeCyan,
                                    isDarkTheme = palette.isDarkTheme,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 12.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.activeCyan.copy(alpha = 0.15f))
                                    .border(1.dp, palette.activeCyan, RoundedCornerShape(12.dp))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = palette.activeCyan,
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
                    color = palette.titleColor,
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
                    color = palette.activeCyan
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
                        if (customGlassEnabled) {
                            Modifier.liquidGlassSurface(
                                shape = CircleShape,
                                accentColor = palette.activeCyan,
                                isDarkTheme = palette.isDarkTheme,
                                isButton = true
                            )
                        } else {
                            Modifier
                                .clip(CircleShape)
                                .background(if (palette.isDarkTheme) Color(0x1E38BDF8) else Color(0x140284C7))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cancel),
                    tint = palette.descColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun SettingsNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    palette: SettingsPalette,
    customGlassEnabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .then(
                if (customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        accentColor = accentColor,
                        isDarkTheme = palette.isDarkTheme,
                        isButton = true,
                        cornerRadiusOverrideDp = 16.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.cardBg)
                        .border(
                            1.dp,
                            if (palette.isDarkTheme) accentColor.copy(alpha = 0.32f) else palette.cardBorder,
                            RoundedCornerShape(16.dp)
                        )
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
                    color = palette.titleColor,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = palette.descColor,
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
