package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppScreen
import com.example.R
import com.example.data.flame.ActiveShieldType
import com.example.data.flame.FlameManager
import com.example.data.profile.ProfileManager
import com.example.data.update.AppUpdateState
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.theme.rememberEditorialSpecularRimBrush
import com.example.ui.viewmodel.IndividualViewModel
import kotlin.math.abs

@Composable
fun UpdateModalHost(
    viewModel: IndividualViewModel,
    currentLang: String,
    showSettingsDialog: Boolean,
    onCloseSettings: () -> Unit
) {
    var startedUpdateFromModal by remember { mutableStateOf(false) }
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()

    val shouldShowUpdateModal = when (appUpdateState) {
        is AppUpdateState.UpdateAvailable,
        is AppUpdateState.Downloading,
        is AppUpdateState.ReadyToInstall -> true
        is AppUpdateState.Error -> startedUpdateFromModal
        else -> false
    }

    LaunchedEffect(shouldShowUpdateModal) {
        if (shouldShowUpdateModal && showSettingsDialog) {
            onCloseSettings()
        }
    }

    if (shouldShowUpdateModal) {
        AppUpdateCardDialog(
            state = appUpdateState,
            currentLang = currentLang,
            isMandatory = false,
            onUpdateClick = { release ->
                startedUpdateFromModal = true
                viewModel.downloadAppUpdate(release)
            },
            onInstallClick = { apkFile ->
                viewModel.installAppUpdate(apkFile)
            },
            onRetryClick = {
                viewModel.checkForAppUpdate(isAutoCheck = false)
            },
            onCancelDownload = {
                viewModel.cancelAppUpdateDownload()
            },
            onDismiss = {
                startedUpdateFromModal = false
                viewModel.dismissUpdatePrompt()
            }
        )
    }
}

@Composable
fun LiquidGlassTopBar(
    currentScreen: AppScreen,
    isStreakShieldActive: Boolean = false,
    activeShieldType: ActiveShieldType = ActiveShieldType.NONE,
    shieldRemainingMillis: Long = 0L,
    available24hShields: Int = 0,
    available48hShields: Int = 0,
    available72hShields: Int = 0,
    sevenDayAutoShieldCount: Int = 0,
    showShieldDropdown: Boolean = false,
    onOpenShieldDropdown: () -> Unit = {},
    onDismissShieldDropdown: () -> Unit = {},
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLeaderboard: () -> Unit = {},
    onPullDownHeatmapDelta: ((Float) -> Unit)? = null,
    onPullDownHeatmapEnd: ((Float) -> Unit)? = null,
    currentLang: String = "ar",
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    isHapticEnabled: Boolean = true
) {
    val title = when (currentScreen) {
        AppScreen.HOME -> stringResource(R.string.nav_home)
        AppScreen.DASHBOARD -> stringResource(R.string.nav_dashboard)
        AppScreen.RECORDS_DASHBOARD -> stringResource(R.string.records_dashboard_window_title)
        AppScreen.TOP_LEADERBOARD -> when (currentLang) {
            "ar" -> "أفضل 100 ضارب"
            "fr" -> "Top 100"
            else -> "Top 100"
        }
        AppScreen.STRIKER_DETAIL -> stringResource(R.string.striker_profile_title)
        AppScreen.STRIKES_LOG -> when (currentLang) {
            "ar" -> "سجل السترايكات والتسجيلات"
            "fr" -> "Journal des strikes"
            else -> "Strikes Log & Events"
        }
        AppScreen.STRIKER_EDIT_LOCATIONS -> "Edit locations"
        AppScreen.INVENTORY -> stringResource(R.string.nav_inventory)
        AppScreen.STRIKE -> stringResource(R.string.nav_strike)
        AppScreen.COMPARISON -> stringResource(R.string.nav_compare)
        AppScreen.FLAME -> stringResource(R.string.flame_system_title)
        AppScreen.FLAME_RULES -> stringResource(R.string.flame_rules_title)
        AppScreen.FLAME_ACTIVITY_LOG -> stringResource(R.string.flame_activity_log_title)
        AppScreen.DEVIATIONS -> stringResource(R.string.deviations_title)
        AppScreen.TASKS -> stringResource(R.string.nav_tasks)
        AppScreen.ROADMAP -> stringResource(R.string.roadmap_title)
        AppScreen.KNOWLEDGE_GRAPH -> "Knowledge Graph"
        AppScreen.PROFILE -> when (currentLang) {
            "ar" -> "الملف الشخصي"
            "fr" -> "Profil"
            else -> "Profile"
        }
        AppScreen.ACCOUNT_INFO -> when (currentLang) {
            "ar" -> "معلومات الحساب"
            "fr" -> "Infos du compte"
            else -> "Account Info"
        }
        AppScreen.TITLES_MANAGER -> when (currentLang) {
            "ar" -> "اختيار وتفعيل اللقب"
            "fr" -> "Choix et activation du titre"
            else -> "Choose & Activate Title"
        }
        AppScreen.GRAND_G_CONSOLE -> "Workflows"
    }

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val equippedAvatar by ProfileManager.equippedAvatar.collectAsStateWithLifecycle()

    val topBarShape = RoundedCornerShape(26.dp)
    val topBarRimBrush = rememberEditorialSpecularRimBrush(palette, isDarkTheme)
    val topGlassBrush = remember(palette, isDarkTheme) {
        Brush.verticalGradient(
            colors = if (isDarkTheme) {
                listOf(Color(0xF2141B22), Color(0xEC0C1116))
            } else {
                listOf(Color(0xFCFFFFFF), Color(0xF5F5F7F8))
            }
        )
    }

    var topBarCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestPullDelta by rememberUpdatedState(onPullDownHeatmapDelta)
    val latestPullEnd by rememberUpdatedState(onPullDownHeatmapEnd)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("top_bar_outer_container")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { topBarCoords = it }
                .shadow(
                    elevation = if (isDarkTheme) 6.dp else 10.dp,
                    shape = topBarShape,
                    ambientColor = Color(if (isDarkTheme) 0x2E000000 else 0x10181D1A),
                    spotColor = Color(if (isDarkTheme) 0x36000000 else 0x14181D1A)
                )
                .clip(topBarShape)
                .background(topGlassBrush)
                .border(1.dp, topBarRimBrush, topBarShape)
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val rootDown = topBarCoords?.localToRoot(down.position) ?: down.position
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, rootDown)
                        var draggingDown = false
                        var lastRootY = rootDown.y
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (draggingDown) {
                                    latestPullEnd?.invoke(tracker.calculateVelocity().y)
                                }
                                break
                            }
                            val rootPos = topBarCoords?.localToRoot(change.position) ?: change.position
                            tracker.addPosition(change.uptimeMillis, rootPos)
                            val totalDy = rootPos.y - rootDown.y
                            val totalDx = rootPos.x - rootDown.x
                            if (!draggingDown) {
                                if (totalDy > slop && totalDy > abs(totalDx) * 1.1f) {
                                    draggingDown = true
                                    val deltaY = rootPos.y - lastRootY
                                    if (deltaY != 0f) {
                                        latestPullDelta?.invoke(deltaY)
                                    }
                                    change.consume()
                                } else if (abs(totalDx) > slop && abs(totalDx) > abs(totalDy)) {
                                    break
                                }
                            } else {
                                val deltaY = rootPos.y - lastRootY
                                if (deltaY != 0f) {
                                    latestPullDelta?.invoke(deltaY)
                                }
                                change.consume()
                            }
                            lastRootY = rootPos.y
                        }
                    }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileAvatarHeaderIcon(
                        avatar = equippedAvatar,
                        title = com.example.data.profile.ProfileMasterInventory.NO_TITLE_PLACEHOLDER,
                        onClick = onOpenProfile,
                        size = 40.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary,
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        AnimatedContent(
                            targetState = title,
                            transitionSpec = {
                                fadeIn(tween(130, delayMillis = 40))
                                    .togetherWith(fadeOut(tween(40)))
                            },
                            label = "topbar_title_transition"
                        ) { animatedTitle ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.sagePillBg)
                                    .border(
                                        0.8.dp,
                                        palette.sagePillText.copy(alpha = if (isDarkTheme) 0.24f else 0.18f),
                                        RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = animatedTitle,
                                    color = palette.sagePillText,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val isLeaderboardActive = currentScreen == AppScreen.TOP_LEADERBOARD
                    val leaderboardGold = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = androidx.compose.ui.semantics.Role.Button,
                                onClick = onOpenLeaderboard
                            )
                            .testTag("top_bar_leaderboard_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isLeaderboardActive) {
                                        leaderboardGold.copy(alpha = if (isDarkTheme) 0.24f else 0.16f)
                                    } else {
                                        if (isDarkTheme) Color(0xE8141B22) else palette.softSurface
                                    }
                                )
                                .border(
                                    width = if (isLeaderboardActive) 1.3.dp else 1.dp,
                                    color = if (isLeaderboardActive) {
                                        leaderboardGold.copy(alpha = 0.85f)
                                    } else {
                                        leaderboardGold.copy(alpha = if (isDarkTheme) 0.34f else 0.26f)
                                    },
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Leaderboard,
                                contentDescription = when (currentLang) {
                                    "ar" -> "لوحة أفضل 100 ضارب"
                                    "fr" -> "Classement Top 100"
                                    else -> "Top 100 Leaderboard"
                                },
                                tint = leaderboardGold,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Box {
                        DynamicStreakShieldHeaderButton(
                            isShieldActive = isStreakShieldActive,
                            onClick = onOpenShieldDropdown,
                            isDarkTheme = isDarkTheme
                        )

                        val dropdownBg = palette.cardBackground
                        val dropdownSurfaceInner = palette.softSurface
                        val emeraldTone = palette.verifiedEmerald
                        val amberTone = palette.amberAccent
                        val sageTone = palette.sagePillText
                        val goldTone = if (isDarkTheme) Color(0xFFF59E0B) else Color(0xFFB45309)
                        val secondaryTextTone = palette.inkSecondary
                        val dropdownShape = RoundedCornerShape(18.dp)

                        DropdownMenu(
                            expanded = showShieldDropdown,
                            onDismissRequest = onDismissShieldDropdown,
                            offset = DpOffset(x = (-12).dp, y = 8.dp),
                            shape = dropdownShape,
                            containerColor = dropdownBg,
                            tonalElevation = 0.dp,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .width(254.dp)
                                .clip(dropdownShape)
                                .background(dropdownBg)
                                .border(1.dp, palette.cardBorder, dropdownShape)
                                .testTag("top_bar_shield_readonly_dropdown")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = if (isStreakShieldActive) emeraldTone else amberTone,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isStreakShieldActive) {
                                                if (currentLang == "ar") activeShieldType.labelAr else activeShieldType.labelEn
                                            } else {
                                                if (currentLang == "ar") "لا يوجد درع نشط" else "No Active Shield"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = PlusJakartaSans,
                                            color = if (isStreakShieldActive) emeraldTone else amberTone
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(dropdownSurfaceInner)
                                        .border(0.8.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Timer,
                                            contentDescription = null,
                                            tint = sageTone,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (currentLang == "ar") "الوقت المتبقي" else "Time Remaining",
                                            fontSize = 11.sp,
                                            color = secondaryTextTone
                                        )
                                    }
                                    Text(
                                        text = if (isStreakShieldActive && shieldRemainingMillis > 0L) {
                                            FlameManager.formatRemaining(shieldRemainingMillis)
                                        } else {
                                            "0s"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isStreakShieldActive) emeraldTone else secondaryTextTone
                                    )
                                }

                                HorizontalDivider(color = palette.dividerColor)

                                ShieldReadOnlyCountRow(
                                    label = if (currentLang == "ar") "درع الـ 24 ساعة" else "24h Shield",
                                    valueText = "$available24hShields",
                                    accent = palette.inkPrimary,
                                    isDarkTheme = isDarkTheme
                                )
                                ShieldReadOnlyCountRow(
                                    label = if (currentLang == "ar") "درع الـ 48 ساعة" else "48h Shield",
                                    valueText = "$available48hShields",
                                    accent = emeraldTone,
                                    isDarkTheme = isDarkTheme
                                )
                                ShieldReadOnlyCountRow(
                                    label = if (currentLang == "ar") "درع الـ 72 ساعة" else "72h Shield",
                                    valueText = "$available72hShields",
                                    accent = amberTone,
                                    isDarkTheme = isDarkTheme
                                )
                                ShieldReadOnlyCountRow(
                                    label = if (currentLang == "ar") "درع الـ 7 أيام (تلقائي)" else "7-Day Shield (Auto)",
                                    valueText = if (isStreakShieldActive && activeShieldType == ActiveShieldType.SHIELD_7D_AUTO) {
                                        if (currentLang == "ar") "نشط (1)" else "Active (1)"
                                    } else {
                                        "$sevenDayAutoShieldCount"
                                    },
                                    accent = goldTone,
                                    isDarkTheme = isDarkTheme
                                )
                            }
                        }
                    }

                    LuxurySettingsMenuButton(
                        onClick = onOpenSettings,
                        isDarkTheme = isDarkTheme,
                        isHapticEnabled = isHapticEnabled
                    )
                }
            }
        }
    }
}

@Composable
private fun ShieldReadOnlyCountRow(
    label: String,
    valueText: String,
    accent: Color,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = palette.inkPrimary,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = valueText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
fun LiquidGlassBottomBar(
    currentScreen: AppScreen,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    backdropRedrawTick: Long = 0L,
    onScreenSelected: (AppScreen) -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val dockShape = RoundedCornerShape(30.dp)
    val dockRimBrush = rememberEditorialSpecularRimBrush(palette, isDarkTheme)
    val navDockBrush = remember(palette, isDarkTheme) {
        Brush.verticalGradient(
            colors = if (isDarkTheme) {
                listOf(Color(0xF4141B22), Color(0xEE0C1116))
            } else {
                listOf(Color(0xFCFFFFFF), Color(0xF5F5F7F8))
            }
        )
    }
    val dockAccent = palette.sagePillText

    val glassConfig = LocalLiquidGlassConfig.current
    val backdropCapture = LocalAppBackdropCapture.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("bottom_bar_outer_container")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (glassConfig.customGlassEnabled) {
                        Modifier.liquidGlassBackdropRefraction(
                            backdropLayer = backdropCapture?.layer,
                            backdropCoordsProvider = backdropCapture?.getRootCoordinates,
                            backdropReadyProvider = backdropCapture?.isReady,
                            cornerRadiusDp = glassConfig.cornerRadiusDp.dp,
                            config = glassConfig,
                            accentColor = dockAccent,
                            isDarkTheme = isDarkTheme,
                            redrawTickProvider = { backdropRedrawTick to currentScreen }
                        )
                    } else {
                        Modifier
                            .shadow(
                                elevation = if (isDarkTheme) 10.dp else 14.dp,
                                shape = dockShape,
                                ambientColor = Color(if (isDarkTheme) 0x3A000000 else 0x16181D1A),
                                spotColor = Color(if (isDarkTheme) 0x44000000 else 0x1C181D1A)
                            )
                            .clip(dockShape)
                            .background(navDockBrush)
                            .border(1.dp, dockRimBrush, dockShape)
                    }
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                icon = Icons.Default.Home,
                label = stringResource(R.string.nav_home),
                isSelected = currentScreen == AppScreen.HOME,
                palette = palette,
                isDarkTheme = isDarkTheme,
                testTag = "nav_tab_home",
                onClick = { onScreenSelected(AppScreen.HOME) },
                modifier = Modifier.weight(1f)
            )

            BottomNavItem(
                icon = Icons.Default.Inventory2,
                label = stringResource(R.string.nav_inventory),
                isSelected = currentScreen == AppScreen.INVENTORY,
                palette = palette,
                isDarkTheme = isDarkTheme,
                testTag = "nav_tab_inventory",
                onClick = { onScreenSelected(AppScreen.INVENTORY) },
                modifier = Modifier.weight(1f)
            )

            BottomNavItem(
                icon = Icons.Default.TaskAlt,
                label = stringResource(R.string.nav_tasks),
                isSelected = currentScreen == AppScreen.TASKS,
                palette = palette,
                isDarkTheme = isDarkTheme,
                testTag = "nav_tab_tasks",
                onClick = { onScreenSelected(AppScreen.TASKS) },
                modifier = Modifier.weight(1f)
            )

            BottomNavItem(
                icon = Icons.Default.Timeline,
                label = stringResource(R.string.roadmap_nav_title),
                isSelected = currentScreen == AppScreen.ROADMAP,
                palette = palette,
                isDarkTheme = isDarkTheme,
                testTag = "nav_tab_roadmap",
                onClick = { onScreenSelected(AppScreen.ROADMAP) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassConfig = LocalLiquidGlassConfig.current
    val activeBgTarget = if (isSelected) {
        if (isDarkTheme) Color(0xFF132228) else palette.sagePillBg
    } else {
        Color.Transparent
    }
    val bgColor by animateColorAsState(
        targetValue = activeBgTarget,
        animationSpec = tween(160),
        label = "nav_bg"
    )
    val activeBorderColor by animateColorAsState(
        targetValue = if (isSelected) {
            palette.sagePillText.copy(alpha = if (isDarkTheme) 0.34f else 0.28f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(160),
        label = "nav_border"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "nav_icon_scale"
    )
    val contentTint by animateColorAsState(
        targetValue = if (isSelected) {
            if (isDarkTheme) {
                palette.sagePillText
            } else {
                Color.Black
            }
        } else {
            palette.inkSecondary
        },
        animationSpec = tween(180),
        label = "nav_tint"
    )

    val navItemCorner = if (glassConfig.customGlassEnabled) {
        (glassConfig.cornerRadiusDp * 0.68f).coerceIn(8f, 22f).dp
    } else {
        24.dp
    }
    val navShape = RoundedCornerShape(navItemCorner)
    Box(
        modifier = modifier
            .height(48.dp)
            .minimumInteractiveComponentSize()
            .then(
                if (glassConfig.customGlassEnabled && isSelected) {
                    Modifier.liquidGlassSurface(
                        accentColor = palette.sagePillText,
                        isDarkTheme = isDarkTheme,
                        isButton = true,
                        selected = true,
                        cornerRadiusOverrideDp = navItemCorner
                    )
                } else {
                    Modifier
                        .clip(navShape)
                        .background(bgColor)
                        .border(0.9.dp, activeBorderColor, navShape)
                }
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clipToBounds()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
            AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn(tween(180)) + expandHorizontally(
                    spring(dampingRatio = 0.8f, stiffness = 460f)
                ),
                exit = fadeOut(tween(110)) + shrinkHorizontally(tween(140))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = label,
                        color = contentTint,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
