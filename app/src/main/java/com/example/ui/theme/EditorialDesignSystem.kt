package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
 * Shared Editorial Studio Visual Identity Tokens
 * Extracted directly from the Striker Dossier design system:
 * - Light: Studio Ivory canvas (#F3F5F4), crisp white surfaces (#FFFFFF), hairline sage borders (#E4EAE6),
 *   soft sage-mist gradients (#DDE4DF -> #CDD6CF), charcoal capsule CTAs (#1E1F21), emerald seals (#10B981).
 * - Dark: Obsidian Studio canvas (#0D1114), deep slate-obsidian cards (#151B20), subtle borders (#263038),
 *   muted forest sage washes (#232E28 -> #1A221E), ivory capsule CTAs (#F3F5F4).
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
                pageBackground = Color(0xFF0D1114),
                cardBackground = Color(0xFF151B20),
                cardBorder = Color(0xFF263038),
                sageHeroTop = Color(0xFF232E28),
                sageHeroBottom = Color(0xFF1A221E),
                sagePillBg = Color(0xFF25322C),
                sagePillText = Color(0xFFC8D7CE),
                dividerColor = Color(0xFF263038),
                inkPrimary = Color(0xFFF5F7F6),
                inkSecondary = Color(0xFFC2CBC5),
                inkMuted = Color(0xFF8C9690),
                ctaBackground = Color(0xFFF3F5F4),
                ctaContent = Color(0xFF15181A),
                verifiedEmerald = Color(0xFF10B981),
                softSurface = Color(0xFF1B2228),
                amberAccent = Color(0xFFF59E0B),
                crimsonAccent = Color(0xFFEF4444)
            )
        } else {
            EditorialProfilePalette(
                pageBackground = Color(0xFFF3F5F4),
                cardBackground = Color(0xFFFFFFFF),
                cardBorder = Color(0xFFE4EAE6),
                sageHeroTop = Color(0xFFDDE4DF),
                sageHeroBottom = Color(0xFFCDD6CF),
                sagePillBg = Color(0xFFE3EAE5),
                sagePillText = Color(0xFF3A463F),
                dividerColor = Color(0xFFEDF1EE),
                inkPrimary = Color(0xFF181A1C),
                inkSecondary = Color(0xFF555E59),
                inkMuted = Color(0xFF7D8680),
                ctaBackground = Color(0xFF1E1F21),
                ctaContent = Color(0xFFFFFFFF),
                verifiedEmerald = Color(0xFF10B981),
                softSurface = Color(0xFFF6F8F7),
                amberAccent = Color(0xFFD97706),
                crimsonAccent = Color(0xFFDC2626)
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
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = Color(0x14000000),
                spotColor = Color(0x18000000)
            )
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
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
            .border(1.dp, borderColor, shape)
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
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, CircleShape)
            .clickable(onClick = onClick)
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
    val layoutDirection = LocalLayoutDirection.current
    val resolvedBg = if (enabled) containerColor else containerColor.copy(alpha = 0.45f)
    val resolvedFg = if (enabled) contentColor else contentColor.copy(alpha = 0.65f)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(resolvedBg)
            .clickable(enabled = enabled, onClick = onClick)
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
    val resolvedFg = if (enabled) contentColor else contentColor.copy(alpha = 0.45f)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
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
            .border(1.dp, borderColor, RoundedCornerShape(50))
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
                        .clip(CircleShape)
                        .background(palette.cardBackground)
                        .border(1.dp, palette.cardBorder, CircleShape)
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
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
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
                        letterSpacing = 1.4.sp,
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
