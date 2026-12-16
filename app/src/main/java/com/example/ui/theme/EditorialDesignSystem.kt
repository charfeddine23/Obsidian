package com.example.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shared Atelier Luxe Visual Identity Tokens
 * Modern, tactile, high-craft evolution of the Striker Dossier design language:
 * - Light (Silk Alabaster & Champagne Sage): Warm alabaster canvas (#F6F5F1), porcelain surfaces (#FFFFFF),
 *   chamfered champagne-sage hairline rims (#E5E3DB), celadon-mist washes (#DCE5DF -> #C9D6CE),
 *   sculpted onyx capsule CTAs (#161819), burnished gold (#C68B2C), and silk emerald (#0E9B75).
 * - Dark (Velvet Obsidian & Burnished Jade): Deep velvet obsidian (#0A0D10), smoked onyx cards (#13181D),
 *   luminous top-edge specular rims, forest-jade washes (#1E2A24 -> #141D19), pearl-ivory CTAs (#F5F4EF),
 *   and burnished champagne gold (#E8B86B).
 */
@Immutable
data class EditorialProfilePalette(
    val pageBackground: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val sageHeroTop: Color,
    val sageHeroBottom: Color,
    val sagePillBg: Color,
    val sagePillText: Color,
    val dividerColor: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val ctaBackground: Color,
    val ctaContent: Color,
    val verifiedEmerald: Color,
    val softSurface: Color,
    val amberAccent: Color,
    val crimsonAccent: Color
)

@Composable
fun rememberEditorialProfilePalette(
    isDarkTheme: Boolean = LocalAppDarkTheme.current
): EditorialProfilePalette =
    remember(isDarkTheme) {
        if (isDarkTheme) {
            EditorialProfilePalette(
                pageBackground = Color(0xFF080B0E),
                cardBackground = Color(0xFF0F151B),
                cardBorder = Color(0xFF1E2832),
                sageHeroTop = Color(0xFF10252C),
                sageHeroBottom = Color(0xFF0A1419),
                sagePillBg = Color(0xFF132228),
                sagePillText = Color(0xFF2DD4BF),
                dividerColor = Color(0xFF1A232C),
                inkPrimary = Color(0xFFF8FAFC),
                inkSecondary = Color(0xFF94A3B8),
                inkMuted = Color(0xFF64748B),
                ctaBackground = Color(0xFF2DD4BF),
                ctaContent = Color(0xFF061315),
                verifiedEmerald = Color(0xFF14B88A),
                softSurface = Color(0xFF172029),
                amberAccent = Color(0xFFE8B86B),
                crimsonAccent = Color(0xFFF05252)
            )
        } else {
            EditorialProfilePalette(
                pageBackground = Color(0xFFF5F7F8),
                cardBackground = Color(0xFFFFFFFF),
                cardBorder = Color(0xFFE2E8F0),
                sageHeroTop = Color(0xFFE0F2F1),
                sageHeroBottom = Color(0xFFCCE8E5),
                sagePillBg = Color(0xFFE6F4F1),
                sagePillText = Color(0xFF0D9488),
                dividerColor = Color(0xFFE2E8F0),
                inkPrimary = Color(0xFF0F172A),
                inkSecondary = Color(0xFF475569),
                inkMuted = Color(0xFF64748B),
                ctaBackground = Color(0xFF0F172A),
                ctaContent = Color(0xFFFFFFFF),
                verifiedEmerald = Color(0xFF0E9B75),
                softSurface = Color(0xFFF1F5F9),
                amberAccent = Color(0xFFC68B2C),
                crimsonAccent = Color(0xFFDC2626)
            )
        }
    }

@Composable
fun rememberEditorialSpecularRimBrush(
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    baseBorderColor: Color = palette.cardBorder
): Brush = remember(palette, isDarkTheme, baseBorderColor) {
    if (isDarkTheme) {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.12f),
            0.45f to baseBorderColor.copy(alpha = 0.85f),
            1.0f to Color.White.copy(alpha = 0.04f)
        )
    } else {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = 0.96f),
            0.35f to baseBorderColor.copy(alpha = 0.88f),
            1.0f to baseBorderColor
        )
    }
}

@Composable
fun EditorialSectionCard(
    palette: EditorialProfilePalette,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: Dp = 16.dp,
    borderColor: Color = palette.cardBorder,
    backgroundColor: Color = palette.cardBackground,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val rimBrush = rememberEditorialSpecularRimBrush(palette, isDarkTheme, borderColor)
    val surfaceBrush = remember(backgroundColor, palette, isDarkTheme) {
        if (backgroundColor == palette.cardBackground) {
            Brush.verticalGradient(
                colors = if (isDarkTheme) {
                    listOf(Color(0xE8141B22), Color(0xDC0D1217))
                } else {
                    listOf(Color(0xFFFFFFFF), Color(0xFFFAFBFC))
                }
            )
        } else {
            Brush.verticalGradient(listOf(backgroundColor, backgroundColor))
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.982f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 540f),
        label = "editorial_card_press"
    )

    Column(
        modifier = modifier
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
            .border(1.dp, rimBrush, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun EditorialInnerPanel(
    palette: EditorialProfilePalette,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    contentPadding: Dp = 12.dp,
    backgroundColor: Color = palette.softSurface,
    borderColor: Color = palette.cardBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor.copy(alpha = 0.85f), shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun EditorialActionIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    palette: EditorialProfilePalette,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 550f),
        label = "editorial_icon_btn_press"
    )
    val rimBrush = rememberEditorialSpecularRimBrush(palette, isDarkTheme)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .shadow(
                elevation = if (isDarkTheme) 2.dp else 4.dp,
                shape = CircleShape,
                ambientColor = Color(0x10000000),
                spotColor = Color(0x14000000)
            )
            .clip(CircleShape)
            .background(palette.softSurface)
            .border(1.dp, rimBrush, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun EditorialLongArrow(
    color: Color,
    isRtl: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 24.dp, height = 12.dp)) {
        val stroke = 1.6.dp.toPx()
        val cy = size.height / 2f
        val startX = if (isRtl) size.width else 0f
        val endX = if (isRtl) 0f else size.width
        val tipDir = if (isRtl) 1f else -1f
        val headLen = 4.5.dp.toPx()

        drawLine(
            color = color,
            start = Offset(startX, cy),
            end = Offset(endX, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(endX, cy),
            end = Offset(endX + tipDir * headLen, cy - headLen * 0.78f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(endX, cy),
            end = Offset(endX + tipDir * headLen, cy + headLen * 0.78f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun EditorialCapsuleButton(
    text: String,
    onClick: () -> Unit,
    palette: EditorialProfilePalette,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    showArrow: Boolean = false,
    enabled: Boolean = true,
    containerColor: Color = palette.ctaBackground,
    contentColor: Color = palette.ctaContent,
    testTag: String? = null
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val layoutDirection = LocalLayoutDirection.current
    val resolvedBg = if (enabled) containerColor else containerColor.copy(alpha = 0.45f)
    val resolvedFg = if (enabled) contentColor else contentColor.copy(alpha = 0.65f)
    val fillBrush = remember(resolvedBg, containerColor, palette, enabled, isDarkTheme) {
        if (enabled && containerColor == palette.ctaBackground) {
            if (isDarkTheme) {
                Brush.horizontalGradient(listOf(Color(0xFF14B88A), Color(0xFF2DD4BF)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
            }
        } else {
            Brush.verticalGradient(listOf(resolvedBg, resolvedBg))
        }
    }
    val rimColor = if (isDarkTheme) {
        Color.White.copy(alpha = 0.22f)
    } else {
        Color.White.copy(alpha = 0.16f)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 560f),
        label = "editorial_capsule_press"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .shadow(
                elevation = if (enabled) (if (isDarkTheme) 4.dp else 8.dp) else 0.dp,
                shape = RoundedCornerShape(50),
                ambientColor = Color(0x18000000),
                spotColor = Color(0x22000000)
            )
            .clip(RoundedCornerShape(50))
            .background(fillBrush)
            .border(0.8.dp, rimColor, RoundedCornerShape(50))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedFg,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = resolvedFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showArrow) {
                EditorialLongArrow(
                    color = resolvedFg,
                    isRtl = layoutDirection == LayoutDirection.Rtl
                )
            }
        }
    }
}

@Composable
fun EditorialOutlinedCapsuleButton(
    text: String,
    onClick: () -> Unit,
    palette: EditorialProfilePalette,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    contentColor: Color = palette.inkPrimary,
    borderColor: Color = palette.cardBorder,
    containerColor: Color = palette.softSurface,
    testTag: String? = null
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val resolvedFg = if (enabled) contentColor else contentColor.copy(alpha = 0.45f)
    val rimBrush = rememberEditorialSpecularRimBrush(palette, isDarkTheme, borderColor)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 560f),
        label = "editorial_outlined_press"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .graphicsLayer {
                if (pressScale != 1f) {
                    scaleX = pressScale
                    scaleY = pressScale
                }
            }
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .border(1.dp, rimBrush, RoundedCornerShape(50))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedFg,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = PlusJakartaSans,
                color = resolvedFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EditorialPillBadge(
    text: String,
    palette: EditorialProfilePalette,
    modifier: Modifier = Modifier,
    backgroundColor: Color = palette.sagePillBg,
    textColor: Color = palette.sagePillText,
    borderColor: Color = palette.cardBorder,
    dotColor: Color? = null,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .border(0.9.dp, borderColor.copy(alpha = 0.9f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = PlusJakartaSans,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EditorialScreenHeader(
    title: String,
    palette: EditorialProfilePalette,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    backContentDescription: String? = null,
    backTestTag: String? = null,
    onBackClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val isDarkTheme = LocalAppDarkTheme.current
    val rimBrush = rememberEditorialSpecularRimBrush(palette, isDarkTheme)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onBackClick != null) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .shadow(
                            elevation = if (isDarkTheme) 3.dp else 6.dp,
                            shape = CircleShape,
                            ambientColor = Color(0x10000000),
                            spotColor = Color(0x14000000)
                        )
                        .clip(CircleShape)
                        .background(palette.cardBackground)
                        .border(1.dp, rimBrush, CircleShape)
                        .clickable(onClick = onBackClick)
                        .then(if (backTestTag != null) Modifier.testTag(backTestTag) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = backContentDescription ?: "Back",
                        tint = palette.inkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 25.sp,
                    lineHeight = 29.sp,
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.5.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun EditorialItalicMicroTag(
    text: String,
    palette: EditorialProfilePalette,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        fontSize = 11.5.sp,
        fontFamily = PlayfairDisplay,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Medium,
        color = palette.inkSecondary,
        modifier = modifier
    )
}
