package com.example.ui.screens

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.profile.AvatarItem
import com.example.data.profile.ProfileManager
import com.example.ui.components.LuxurySettingsMenuButton
import com.example.ui.components.ObsidianAvatarMedia
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialSpecularRimBrush

enum class GrandMasterTab(val label: String) {
    WORKFLOWS("Workflows"),
    CONSOLE("Console")
}

@Composable
internal fun GrandMasterTopBar(
    activeTab: GrandMasterTab,
    isLauncherMode: Boolean,
    isAr: Boolean,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    palette: EditorialProfilePalette,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    equippedAvatar: AvatarItem = ProfileManager.equippedAvatar.collectAsStateWithLifecycle().value,
    googlePhotoUrl: String? = ProfileManager.googlePhotoUrl.collectAsStateWithLifecycle().value,
    useGoogleAccountPhoto: Boolean = ProfileManager.useGoogleAccountPhoto.collectAsStateWithLifecycle().value
) {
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("grand_master_top_bar")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDarkTheme) 6.dp else 10.dp,
                    shape = topBarShape,
                    ambientColor = Color(if (isDarkTheme) 0x2E000000 else 0x10181D1A),
                    spotColor = Color(if (isDarkTheme) 0x36000000 else 0x14181D1A)
                )
                .clip(topBarShape)
                .background(topGlassBrush)
                .border(1.dp, topBarRimBrush, topBarShape)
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.sagePillBg)
                            .border(1.dp, Color(0xFFFDE68A).copy(alpha = 0.55f), CircleShape)
                            .testTag("grand_master_top_bar_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        ObsidianAvatarMedia(
                            avatar = equippedAvatar,
                            googlePhotoUrl = googlePhotoUrl,
                            useGoogleAccountPhoto = useGoogleAccountPhoto,
                            contentDescription = "Workflows",
                            iconTint = if (isDarkTheme) Color(0xFFF59E0B) else Color(0xFFB45309),
                            iconSize = 22.dp,
                            modifier = Modifier.fillMaxSize(),
                            photoTestTag = "grand_master_top_bar_google_photo"
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Workflows",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary,
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("grand_master_title")
                        )
                        if (activeTab == GrandMasterTab.CONSOLE) {
                            AnimatedContent(
                                targetState = activeTab.label,
                                transitionSpec = {
                                    fadeIn(tween(130, delayMillis = 40))
                                        .togetherWith(fadeOut(tween(40)))
                                },
                                label = "gm_topbar_pill_transition"
                            ) { animatedLabel ->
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
                                        text = animatedLabel,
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
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!isLauncherMode) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("grand_g_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (isAr) "رجوع" else "Back",
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    LuxurySettingsMenuButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("grand_master_settings_btn"),
                        isDarkTheme = isDarkTheme,
                        isHapticEnabled = isHapticEnabled
                    )
                }
            }
        }
    }
}

@Composable
internal fun GrandMasterBottomBar(
    activeTab: GrandMasterTab,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    onSelectTab: (GrandMasterTab) -> Unit
) {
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("grand_master_bottom_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDarkTheme) 10.dp else 14.dp,
                    shape = dockShape,
                    ambientColor = Color(if (isDarkTheme) 0x3A000000 else 0x16181D1A),
                    spotColor = Color(if (isDarkTheme) 0x44000000 else 0x1C181D1A)
                )
                .clip(dockShape)
                .background(navDockBrush)
                .border(1.dp, dockRimBrush, dockShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GrandMasterNavItem(
                icon = Icons.Default.Hub,
                label = GrandMasterTab.WORKFLOWS.label,
                isSelected = activeTab == GrandMasterTab.WORKFLOWS,
                palette = palette,
                isDarkTheme = isDarkTheme,
                testTag = "grand_master_tab_workflows",
                onClick = { onSelectTab(GrandMasterTab.WORKFLOWS) },
                modifier = Modifier.weight(1f)
            )
            GrandMasterNavItem(
                icon = Icons.Default.AdminPanelSettings,
                label = GrandMasterTab.CONSOLE.label,
                isSelected = activeTab == GrandMasterTab.CONSOLE,
                palette = palette,
                isDarkTheme = isDarkTheme,
                testTag = "grand_master_tab_console",
                onClick = { onSelectTab(GrandMasterTab.CONSOLE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GrandMasterNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBgTarget = if (isSelected) {
        if (isDarkTheme) Color(0xFF132228) else palette.sagePillBg
    } else {
        Color.Transparent
    }
    val bgColor by animateColorAsState(activeBgTarget, tween(160), label = "gm_nav_bg")
    val activeBorderColor by animateColorAsState(
        if (isSelected) palette.sagePillText.copy(alpha = if (isDarkTheme) 0.34f else 0.28f) else Color.Transparent,
        tween(160),
        label = "gm_nav_border"
    )
    val iconScale by animateFloatAsState(
        if (isSelected) 1.06f else 1f,
        spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "gm_nav_scale"
    )
    val contentTint by animateColorAsState(
        if (isSelected) {
            if (isDarkTheme) palette.sagePillText else Color.Black
        } else {
            palette.inkSecondary
        },
        tween(180),
        label = "gm_nav_tint"
    )
    val navShape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .height(48.dp)
            .minimumInteractiveComponentSize()
            .clip(navShape)
            .background(bgColor)
            .border(0.9.dp, activeBorderColor, navShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clipToBounds()
                .padding(horizontal = 8.dp),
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
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        color = contentTint,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
