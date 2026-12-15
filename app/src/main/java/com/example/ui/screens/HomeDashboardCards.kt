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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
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
import com.example.ui.theme.PlayfairDisplay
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
                Color(0xDE161E26),
                Color(0xCC0D1217)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xF6FFFFFF),
                Color(0xECF8F6F2)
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
            0.0f to Color.White.copy(alpha = 0.16f),
            0.35f to Color(0xFF283440).copy(alpha = 0.90f),
            1.0f to Color(0xFF19222B).copy(alpha = 0.70f)
        )
    } else {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.95f),
            0.35f to palette.cardBorder.copy(alpha = 0.85f),
            1.0f to palette.cardBorder
        )
    }
}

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
        targetValue = if (isHolding) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 540f),
        label = "flame_tile_scale"
    )

    val stage = remember(flameScore) { getFlameStage(flameScore) }
    val accentPrimary = if (stage == FlameVisualStage.FROZEN_STATIC) {
        palette.sagePillText
    } else {
        palette.amberAccent
    }
    val goldPillBg = if (isDarkTheme) accentPrimary.copy(alpha = 0.14f) else palette.sagePillBg
    val goldPillBorder = if (isDarkTheme) accentPrimary.copy(alpha = 0.34f) else palette.cardBorder
    val goldPillText = if (isDarkTheme) accentPrimary else palette.sagePillText

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .height(144.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .shadow(
                elevation = if (isDarkTheme) 6.dp else 10.dp,
                shape = shape,
                ambientColor = Color(if (isDarkTheme) 0x30000000 else 0x10181D1A),
                spotColor = Color(if (isDarkTheme) 0x38000000 else 0x14181D1A)
            )
            .clip(shape)
            .background(bgBrush)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentPrimary.copy(alpha = if (isDarkTheme) 0.10f else 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.22f),
                        radius = size.maxDimension * 0.72f
                    ),
                    radius = size.maxDimension * 0.72f,
                    center = Offset(size.width * 0.85f, size.height * 0.22f)
                )
            }
            .border(1.dp, rimBrush, shape)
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
                .padding(14.dp),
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
                    size = 42.dp,
                    isCircular = true
                )
                EditorialPillBadge(
                    text = flameFormatted,
                    palette = palette,
                    backgroundColor = goldPillBg,
                    textColor = goldPillText,
                    borderColor = goldPillBorder,
                    dotColor = accentPrimary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when {
                        isAr -> "شعلة الالتزام"
                        isFr -> "Flamme"
                        else -> "Flame Core"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isAr -> "اضغط مطولاً ٢ث للتعديل"
                        isFr -> "Maintenir 2s pour dater"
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
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 540f),
        label = "dna_tile_press"
    )

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .height(144.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .shadow(
                elevation = if (isDarkTheme) 6.dp else 10.dp,
                shape = shape,
                ambientColor = Color(if (isDarkTheme) 0x30000000 else 0x10181D1A),
                spotColor = Color(if (isDarkTheme) 0x38000000 else 0x14181D1A)
            )
            .clip(shape)
            .background(bgBrush)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            sageAccent.copy(alpha = if (isDarkTheme) 0.09f else 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.22f, size.height * 0.22f),
                        radius = size.maxDimension * 0.72f
                    ),
                    radius = size.maxDimension * 0.72f,
                    center = Offset(size.width * 0.22f, size.height * 0.22f)
                )
            }
            .border(1.dp, rimBrush, shape)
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
                .padding(14.dp),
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
                    size = 42.dp,
                    isCircular = true
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isDarkTheme) Color(0xFF1A232B) else palette.softSurface)
                        .border(
                            1.dp,
                            if (isDarkTheme) Color.White.copy(alpha = 0.14f) else palette.cardBorder,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when {
                        isAr -> "سجل الانحرافات"
                        isFr -> "Piste ADN"
                        else -> "DNA & Track"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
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
    accentPrimary: Color,
    palette: EditorialProfilePalette,
    glowCenterFraction: Offset,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val shape = RoundedCornerShape(24.dp)
    val surfaceBrush = rememberObsidianGlassSurfaceBrush(isDarkTheme)
    val rimBrush = rememberObsidianGlassRimBrush(palette, isDarkTheme)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.978f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 540f),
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
            .shadow(
                elevation = if (isDarkTheme) 6.dp else 10.dp,
                shape = shape,
                ambientColor = Color(if (isDarkTheme) 0x30000000 else 0x10181D1A),
                spotColor = Color(if (isDarkTheme) 0x38000000 else 0x14181D1A)
            )
            .clip(shape)
            .background(surfaceBrush)
            .drawBehind {
                val glowCenter = Offset(
                    x = size.width * glowCenterFraction.x,
                    y = size.height * glowCenterFraction.y
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentPrimary.copy(alpha = if (isDarkTheme) 0.085f else 0.05f),
                            Color.Transparent
                        ),
                        center = glowCenter,
                        radius = size.maxDimension * 0.58f
                    ),
                    radius = size.maxDimension * 0.58f,
                    center = glowCenter
                )
            }
            .border(1.dp, rimBrush, shape)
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
    accentPrimary: Color,
    palette: EditorialProfilePalette,
    leadingIconTint: Color = palette.inkPrimary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val iconCircleBg = if (isDarkTheme) Color(0xFF1A232B) else palette.softSurface
    val iconCircleBorder = if (isDarkTheme) Color.White.copy(alpha = 0.14f) else palette.cardBorder
    val actionBtnBg = if (isDarkTheme) Color(0xFF1A232B) else palette.ctaBackground
    val actionBtnBorder = if (isDarkTheme) Color.White.copy(alpha = 0.14f) else palette.cardBorder
    val actionBtnTint = if (isDarkTheme) palette.inkPrimary else palette.ctaContent

    HomeCommandSurface(
        accentPrimary = accentPrimary,
        palette = palette,
        glowCenterFraction = Offset(0.14f, 0.5f),
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(iconCircleBg)
                        .border(1.dp, iconCircleBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = leadingDescription,
                        tint = leadingIconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(actionBtnBg)
                    .border(1.dp, actionBtnBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = actionBtnTint,
                    modifier = Modifier.size(17.dp)
                )
            }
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
    accentPrimary: Color,
    palette: EditorialProfilePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val pillBg = if (isDarkTheme) Color(0xFF19222A) else palette.sagePillBg
    val pillBorder = if (isDarkTheme) Color.White.copy(alpha = 0.12f) else palette.cardBorder

    HomeCommandSurface(
        accentPrimary = accentPrimary,
        palette = palette,
        glowCenterFraction = Offset(0.80f, 0.22f),
        onClick = onClick,
        modifier = modifier.height(172.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            HomeIconBadge(
                icon = icon,
                accent = palette.inkPrimary,
                palette = palette,
                size = 44.dp,
                isCircular = true,
                contentDescription = iconDescription
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(pillBg)
                    .border(1.dp, pillBorder, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (metricIcon != null) {
                        Icon(
                            imageVector = metricIcon,
                            contentDescription = null,
                            tint = metricIconTint,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = metricLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = palette.sagePillText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = palette.sagePillText,
                    modifier = Modifier.size(14.dp)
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
    isCircular: Boolean,
    contentDescription: String? = null
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val badgeShape = if (isCircular) CircleShape else RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(badgeShape)
            .background(if (isDarkTheme) Color(0xFF1A232B) else palette.softSurface)
            .border(
                1.dp,
                if (isDarkTheme) Color.White.copy(alpha = 0.14f) else palette.cardBorder,
                badgeShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accent,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}
