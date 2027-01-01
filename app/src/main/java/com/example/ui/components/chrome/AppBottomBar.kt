package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppScreen
import com.example.R
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.theme.rememberEditorialSpecularRimBrush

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
