package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.FlameVisualStage
import com.example.ui.components.getFlameStage
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlusJakartaSans
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun rememberObsidianGlassSurfaceBrush(
    isDarkTheme: Boolean
): Brush = remember(isDarkTheme) {
    if (isDarkTheme) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xE8141B22),
                Color(0xDC0D1217)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0xFFFAFBFC)
            )
        )
    }
}

@Composable
internal fun rememberObsidianGlassRimBrush(
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean
): Brush = remember(palette, isDarkTheme) {
    if (isDarkTheme) {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.12f),
            0.45f to palette.cardBorder.copy(alpha = 0.85f),
            1.0f to Color.White.copy(alpha = 0.04f)
        )
    } else {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.96f),
            0.35f to palette.cardBorder.copy(alpha = 0.88f),
            1.0f to palette.cardBorder
        )
    }
}

private val CardCornerShape = RoundedCornerShape(18.dp)

@Composable
internal fun FlameHeroTile(
    flameScore: Double,
    flameFormatted: String,
    isAr: Boolean,
    isFr: Boolean,
    palette: EditorialProfilePalette,
    isHapticEnabled: Boolean,
    onOpenFlame: () -> Unit,
    onLongPressFlame: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDarkTheme = LocalAppDarkTheme.current
    val bgBrush = rememberObsidianGlassSurfaceBrush(isDarkTheme)
    val rimBrush = rememberObsidianGlassRimBrush(palette, isDarkTheme)

    var isHolding by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (isHolding) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 540f),
        label = "flame_tile_scale"
    )

    val stage = remember(flameScore) { getFlameStage(flameScore) }
    val accentPrimary = if (stage == FlameVisualStage.FROZEN_STATIC) {
        palette.sagePillText
    } else {
        palette.amberAccent
    }
    val pillBg = if (isDarkTheme) palette.softSurface else palette.sagePillBg
    val pillBorder = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else palette.cardBorder

    Box(
        modifier = modifier
            .height(98.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .clip(CardCornerShape)
            .background(bgBrush)
            .border(1.dp, rimBrush, CardCornerShape)
            .semantics {
                role = Role.Button
                contentDescription = "Flame System"
            }
            .pointerInput(onLongPressFlame, onOpenFlame, isHapticEnabled) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        var triggered = false
                        val job = scope.launch {
                            delay(2000L)
                            triggered = true
                            HapticHelper.triggerStageTransitionHaptic(context, isHapticEnabled)
                            onLongPressFlame()
                        }
                        val released = tryAwaitRelease()
                        isHolding = false
                        job.cancel()
                        if (released && !triggered) {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            onOpenFlame()
                        }
                    }
                )
            }
            .testTag("header_flame_btn")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeIconBadge(
                    icon = if (stage == FlameVisualStage.FROZEN_STATIC) {
                        Icons.Default.AcUnit
                    } else {
                        Icons.Default.LocalFireDepartment
                    },
                    accent = accentPrimary,
                    palette = palette,
                    size = 32.dp
                )
                EditorialPillBadge(
                    text = flameFormatted,
                    palette = palette,
                    backgroundColor = pillBg,
                    textColor = if (isDarkTheme) Color(0xFFE2E8F0) else palette.sagePillText,
                    borderColor = pillBorder,
                    dotColor = accentPrimary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = when {
                        isAr -> "شعلة الالتزام"
                        isFr -> "Flamme"
                        else -> "Flame Core"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isAr -> "اضغط ٢ث للتعديل"
                        isFr -> "Maintenir 2s"
                        else -> "Hold 2s for start date"
                    },
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun DnaHeroTile(
    sageAccent: Color,
    isAr: Boolean,
    isFr: Boolean,
    palette: EditorialProfilePalette,
    isHapticEnabled: Boolean,
    onOpenDeviations: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDarkTheme = LocalAppDarkTheme.current
    val bgBrush = rememberObsidianGlassSurfaceBrush(isDarkTheme)
    val rimBrush = rememberObsidianGlassRimBrush(palette, isDarkTheme)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.978f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 540f),
        label = "dna_tile_press"
    )

    Box(
        modifier = modifier
            .height(98.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .clip(CardCornerShape)
            .background(bgBrush)
            .border(1.dp, rimBrush, CardCornerShape)
            .semantics {
                role = Role.Button
                contentDescription = "DNA Track & Deviations"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    onOpenDeviations()
                }
            )
            .testTag("dna_header_icon")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeIconBadge(
                    icon = Icons.Default.Hub,
                    accent = sageAccent,
                    palette = palette,
                    size = 32.dp
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = when {
                        isAr -> "سجل الانحرافات"
                        isFr -> "Piste ADN"
                        else -> "DNA & Track"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isAr -> "التحليل والسلوكيات"
                        isFr -> "Analyse & Écarts"
                        else -> "Behavioral Telemetry"
                    },
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun HomeCommandSurface(
    palette: EditorialProfilePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val surfaceBrush = rememberObsidianGlassSurfaceBrush(isDarkTheme)
    val rimBrush = rememberObsidianGlassRimBrush(palette, isDarkTheme)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.982f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 540f),
        label = "home_command_press"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .clip(CardCornerShape)
            .background(surfaceBrush)
            .border(1.dp, rimBrush, CardCornerShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
    ) {
        content()
    }
}

@Composable
internal fun HomeWideActionCard(
    title: String,
    subtitle: String,
    leadingIcon: ImageVector,
    leadingDescription: String,
    palette: EditorialProfilePalette,
    leadingIconTint: Color = palette.inkPrimary,
    isPrimaryCommand: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HomeCommandSurface(
        palette = palette,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(if (isPrimaryCommand) 62.dp else 58.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeIconBadge(
                    icon = leadingIcon,
                    accent = leadingIconTint,
                    palette = palette,
                    size = 34.dp,
                    contentDescription = leadingDescription
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = if (isPrimaryCommand) palette.inkPrimary else palette.inkMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun HomeCompactTile(
    title: String,
    subtitle: String,
    metricLabel: String,
    icon: ImageVector,
    iconDescription: String,
    metricIcon: ImageVector?,
    metricIconTint: Color,
    palette: EditorialProfilePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val pillBg = if (isDarkTheme) palette.softSurface else palette.sagePillBg
    val pillBorder = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else palette.cardBorder

    HomeCommandSurface(
        palette = palette,
        onClick = onClick,
        modifier = modifier.height(104.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeIconBadge(
                    icon = icon,
                    accent = palette.inkPrimary,
                    palette = palette,
                    size = 32.dp,
                    contentDescription = iconDescription
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pillBg)
                        .border(0.8.dp, pillBorder, RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (metricIcon != null) {
                        Icon(
                            imageVector = metricIcon,
                            contentDescription = null,
                            tint = metricIconTint,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Text(
                        text = metricLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = PlusJakartaSans,
                        color = if (isDarkTheme) Color(0xFFCBD5E1) else palette.sagePillText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun HomeIconBadge(
    icon: ImageVector,
    accent: Color,
    palette: EditorialProfilePalette,
    size: Dp,
    contentDescription: String? = null
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val badgeShape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(badgeShape)
            .background(palette.softSurface)
            .border(
                0.8.dp,
                if (isDarkTheme) Color.White.copy(alpha = 0.08f) else palette.cardBorder,
                badgeShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accent,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}
