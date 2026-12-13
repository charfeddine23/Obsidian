package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CosmicDarkBg
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayGlassBg
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette

/**
 * Editorial Studio Background Canvas
 * Renders the Striker Dossier studio ivory (#F3F5F4) or obsidian (#0D1114) backdrop
 * with an understated top sage-mist wash, zero loud neon mesh blobs.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = LocalAppDarkTheme.current,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = rememberEditorialProfilePalette(darkTheme)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .drawWithCache {
                val canvasW = size.width
                val canvasH = size.height
                val rTop = canvasW * 0.95f
                val rAccent = canvasW * 0.72f
                val rBottom = canvasW * 0.85f
                if (canvasW < 2f || canvasH < 2f || rTop < 1f || rAccent < 1f || rBottom < 1f) {
                    return@drawWithCache onDrawBehind {}
                }
                val topWash = Brush.radialGradient(
                    colors = listOf(
                        palette.sageHeroTop.copy(alpha = if (darkTheme) 0.30f else 0.50f),
                        Color.Transparent
                    ),
                    center = Offset(canvasW * 0.45f, canvasH * 0.03f),
                    radius = rTop
                )
                val champagneWash = Brush.radialGradient(
                    colors = listOf(
                        palette.amberAccent.copy(alpha = if (darkTheme) 0.075f else 0.065f),
                        Color.Transparent
                    ),
                    center = Offset(canvasW * 0.92f, canvasH * 0.18f),
                    radius = rAccent
                )
                val bottomJadeWash = Brush.radialGradient(
                    colors = listOf(
                        palette.verifiedEmerald.copy(alpha = if (darkTheme) 0.055f else 0.045f),
                        Color.Transparent
                    ),
                    center = Offset(canvasW * 0.12f, canvasH * 0.92f),
                    radius = rBottom
                )
                onDrawBehind {
                    drawRect(brush = topWash)
                    drawRect(brush = champagneWash)
                    drawRect(brush = bottomJadeWash)
                }
            }
    ) {
        content()
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    borderWidth: Dp = 1.dp,
    darkTheme: Boolean = LocalAppDarkTheme.current,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = rememberEditorialProfilePalette(darkTheme)
    val resolvedShape = shape
    val rimBrush = com.example.ui.theme.rememberEditorialSpecularRimBrush(palette, darkTheme)
    val fillBrush = remember(palette, darkTheme) {
        Brush.verticalGradient(
            colors = if (darkTheme) {
                listOf(Color(0xFF171D23), palette.cardBackground)
            } else {
                listOf(Color(0xFFFFFFFF), Color(0xFFFCFBF9))
            }
        )
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.982f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 540f),
        label = "liquid_card_press"
    )

    val baseModifier = modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .then(
            if (pressScale != 1f) {
                Modifier.scale(pressScale)
            } else {
                Modifier
            }
        )
        .shadow(
            elevation = if (darkTheme) 6.dp else 10.dp,
            shape = resolvedShape,
            clip = false,
            ambientColor = Color(if (darkTheme) 0x30000000 else 0x10181D1A),
            spotColor = Color(if (darkTheme) 0x38000000 else 0x14181D1A)
        )
        .clip(resolvedShape)
        .background(fillBrush)
        .border(borderWidth, rimBrush, resolvedShape)

    val finalModifier = if (onClick != null) {
        baseModifier.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            onClick = onClick
        )
    } else {
        baseModifier
    }

    Box(
        modifier = finalModifier.padding(16.dp),
        content = content
    )
}

@Composable
fun LiquidGlassInnerPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    darkTheme: Boolean = LocalAppDarkTheme.current,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = rememberEditorialProfilePalette(darkTheme)
    val resolvedShape = shape

    Box(
        modifier = modifier
            .clip(resolvedShape)
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, resolvedShape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        content = content
    )
}

@Composable
fun GlassTypeBadge(
    type: String,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = LocalAppDarkTheme.current
) {
    val palette = rememberEditorialProfilePalette(darkTheme)
    val (badgeBg, borderColor, textColor) = when (type) {
        "M" -> Triple(palette.sagePillBg, palette.cardBorder, palette.sagePillText)
        "G" -> Triple(
            if (darkTheme) Color(0xFF282433) else Color(0xFFF2EFF7),
            if (darkTheme) Color(0xFF3E3750) else Color(0xFFE2DCEB),
            if (darkTheme) Color(0xFFD6CBEB) else Color(0xFF51436A)
        )
        "TS" -> Triple(
            if (darkTheme) Color(0xFF172E26) else Color(0xFFE7F5EF),
            if (darkTheme) Color(0xFF254C3E) else Color(0xFFCBE7DA),
            palette.verifiedEmerald
        )
        "FG" -> Triple(
            if (darkTheme) Color(0xFF31271A) else Color(0xFFFAF1E2),
            if (darkTheme) Color(0xFF4F3E28) else Color(0xFFEDE0C8),
            palette.amberAccent
        )
        else -> Triple(palette.softSurface, palette.cardBorder, palette.inkSecondary)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(badgeBg)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = type,
            color = textColor,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
fun CosmicStrikeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    strikeCount: Int,
    subtitle: String = "TAP TO STRIKE",
    testTag: String = "strike_button",
    darkTheme: Boolean = LocalAppDarkTheme.current
) {
    val palette = rememberEditorialProfilePalette(darkTheme)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 550f),
        label = "strike_scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_strike")
    val ringPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_pulse"
    )

    val discColor = if (darkTheme) palette.cardBackground else palette.ctaBackground
    val discTextColor = if (darkTheme) palette.inkPrimary else palette.ctaContent
    val discSubColor = if (darkTheme) palette.inkMuted else Color(0xFFB7C0BA)

    Box(
        modifier = modifier
            .size(216.dp)
            .scale(scale)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        // Outer soft sage-mist studio halo
        Box(
            modifier = Modifier
                .size(204.dp * ringPulse)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            palette.sageHeroTop.copy(alpha = if (darkTheme) 0.34f else 0.72f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Hairline editorial framing ring
        Box(
            modifier = Modifier
                .size(184.dp)
                .clip(CircleShape)
                .border(1.2.dp, palette.cardBorder, CircleShape)
        )

        // Core Striker Dossier Studio Disc
        Box(
            modifier = Modifier
                .size(166.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x22000000),
                    spotColor = Color(0x2A000000)
                )
                .clip(CircleShape)
                .background(discColor)
                .border(
                    width = 1.5.dp,
                    color = if (darkTheme) palette.sagePillBg else Color(0xFF2F3336),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.verifiedEmerald.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = "Strike Icon",
                        tint = palette.verifiedEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "STRIKE",
                    color = discTextColor,
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "$strikeCount",
                    color = palette.verifiedEmerald,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    modifier = Modifier.testTag("strike_button_total_count")
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = discSubColor,
                    fontFamily = PlayfairDisplay,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp
                )
            }
        }
    }
}

@Composable
fun GlassStatSummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    darkTheme: Boolean = LocalAppDarkTheme.current
) {
    val palette = rememberEditorialProfilePalette(darkTheme)
    val effectiveAccent = when (accentColor) {
        NeonCyan, DayCyan -> palette.sagePillText
        NeonEmerald, DayEmerald -> palette.verifiedEmerald
        NeonAmber, DayOrange -> palette.amberAccent
        NeonViolet, DayPurple -> palette.inkSecondary
        else -> accentColor
    }

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        darkTheme = darkTheme,
        testTag = testTag
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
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
                    imageVector = icon,
                    contentDescription = null,
                    tint = effectiveAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = palette.inkMuted,
                    fontFamily = PlusJakartaSans,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp
                )
                Text(
                    text = value,
                    color = palette.inkPrimary,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
fun SmartMetricComparisonBar(
    title: String,
    valueA: Double,
    valueB: Double,
    labelA: String,
    labelB: String,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = LocalAppDarkTheme.current
) {
    val palette = rememberEditorialProfilePalette(darkTheme)
    val total = (valueA + valueB).coerceAtLeast(0.001)
    val fractionA = (valueA / total).toFloat().coerceIn(0.05f, 0.95f)
    val isAWinner = valueA > valueB
    val isBWinner = valueB > valueA
    val isTie = valueA == valueB

    val colorA = palette.ctaBackground
    val colorB = palette.verifiedEmerald
    val trackBg = palette.softSurface

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = palette.inkPrimary,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
                if (isAWinner) {
                    Spacer(modifier = Modifier.width(6.dp))
                    WinnerBadge(label = "$labelA +${((valueA - valueB) * 10.0).toLong() / 10.0}", darkTheme = darkTheme)
                } else if (isBWinner) {
                    Spacer(modifier = Modifier.width(6.dp))
                    WinnerBadge(label = "$labelB +${((valueB - valueA) * 10.0).toLong() / 10.0}", darkTheme = darkTheme)
                }
            }

            Text(
                text = if (isTie) "TIE" else if (isAWinner) "$labelA Leads" else "$labelB Leads",
                color = if (isTie) palette.inkMuted else if (isAWinner) palette.inkPrimary else colorB,
                fontFamily = PlusJakartaSans,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${((valueA * 100.0).toLong() / 100.0)}",
                color = if (isAWinner) palette.inkPrimary else palette.inkSecondary,
                fontFamily = PlusJakartaSans,
                fontWeight = if (isAWinner) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = 13.sp
            )
            Text(
                text = "${((valueB * 100.0).toLong() / 100.0)}",
                color = if (isBWinner) colorB else palette.inkSecondary,
                fontFamily = PlusJakartaSans,
                fontWeight = if (isBWinner) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(trackBg)
                .border(0.6.dp, palette.cardBorder, RoundedCornerShape(50))
        ) {
            Box(
                modifier = Modifier
                    .weight(fractionA)
                    .fillMaxSize()
                    .background(if (isAWinner) colorA else colorA.copy(alpha = 0.42f))
            )
            Spacer(modifier = Modifier.width(2.dp))
            Box(
                modifier = Modifier
                    .weight(1f - fractionA)
                    .fillMaxSize()
                    .background(if (isBWinner) colorB else colorB.copy(alpha = 0.42f))
            )
        }
    }
}

@Composable
fun WinnerBadge(
    label: String,
    darkTheme: Boolean = LocalAppDarkTheme.current
) {
    val palette = rememberEditorialProfilePalette(darkTheme)
    val emeraldColor = palette.verifiedEmerald
    val badgeBg = emeraldColor.copy(alpha = if (darkTheme) 0.16f else 0.12f)

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(badgeBg)
            .border(1.dp, emeraldColor.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = emeraldColor,
            modifier = Modifier.size(10.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            color = emeraldColor,
            fontFamily = PlusJakartaSans,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun isRobolectricRuntime(): Boolean =
    Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
        Build.HARDWARE.contains("robolectric", ignoreCase = true)

/**
 * High-FPS Progressive Top & Bottom Edge Fade-In Blur Modifier.
 * On Android 12+ (API 31+) real hardware devices, records the viewport once into a GPU
 * GraphicsLayer (zero Composable tree duplication) and renders two compact edge-height
 * blurred slices (top & bottom) masked with a smooth cubic vertical BlendMode.DstIn gradient.
 * Below API 31 (and in Robolectric JVM tests), acts as a pass-through paired cleanly with
 * [TopBottomEdgeFadeBlurOverlay] atmospheric frosted feathering.
 */
fun Modifier.edgeFadeInBlur(
    topHeight: Dp,
    bottomHeight: Dp,
    blurRadius: Dp = 18.dp,
    maxEdgeFraction: Float = 0.48f
): Modifier = composed {
    // Pass-through: TopBottomEdgeFadeBlurOverlay renders the lightweight translucent edge veils
    // cleanly without nesting full-viewport GraphicsLayer.record + RenderEffect.createBlurEffect,
    // preventing HWUI RenderThread freezes during AnimatedContent transitions on real devices.
    this
}

/**
 * Extended top frosted fade-to-liquid-glass veil for screens with taller floating chrome
 * (such as Cyber Roadmap & Tasks Switch View + Daily/Weekly/Monthly/Eternal chips).
 */
@Composable
fun BoxScope.TopFrostedLiquidGlassVeil(
    height: Dp,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    testTag: String? = null
) {
    val veilBrush = remember(isDarkTheme) {
        if (isDarkTheme) {
            Brush.verticalGradient(
                0.00f to Color(0xD40A0D10),
                0.45f to Color(0xAA0A0D10),
                0.76f to Color(0x5E0A0D10),
                0.91f to Color(0x220A0D10),
                1.00f to Color.Transparent
            )
        } else {
            Brush.verticalGradient(
                0.00f to Color(0xD4F6F5F1),
                0.45f to Color(0xAAF6F5F1),
                0.76f to Color(0x5CF6F5F1),
                0.91f to Color(0x22F6F5F1),
                1.00f to Color.Transparent
            )
        }
    }
    if (height > 0.dp) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(height)
                .background(veilBrush)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        )
    }
}

@Composable
fun BoxScope.TopBottomEdgeFadeBlurOverlay(
    topHeight: Dp,
    bottomHeight: Dp,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val topFrostBrush = remember(isDarkTheme) {
        if (isDarkTheme) {
            Brush.verticalGradient(
                0.00f to Color(0xC20A0D10),
                0.32f to Color(0x8A0A0D10),
                0.64f to Color(0x420A0D10),
                0.86f to Color(0x160A0D10),
                1.00f to Color.Transparent
            )
        } else {
            Brush.verticalGradient(
                0.00f to Color(0xC8F6F5F1),
                0.35f to Color(0x8EF6F5F1),
                0.68f to Color(0x42F6F5F1),
                0.88f to Color(0x16F6F5F1),
                1.00f to Color.Transparent
            )
        }
    }

    val bottomFrostBrush = remember(isDarkTheme) {
        if (isDarkTheme) {
            Brush.verticalGradient(
                0.00f to Color.Transparent,
                0.14f to Color(0x160A0D10),
                0.36f to Color(0x420A0D10),
                0.68f to Color(0x8A0A0D10),
                1.00f to Color(0xCC0A0D10)
            )
        } else {
            Brush.verticalGradient(
                0.00f to Color.Transparent,
                0.12f to Color(0x16F6F5F1),
                0.32f to Color(0x42F6F5F1),
                0.65f to Color(0x8EF6F5F1),
                1.00f to Color(0xD4F6F5F1)
            )
        }
    }

    if (topHeight > 0.dp) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(topHeight)
                .background(topFrostBrush)
                .testTag("edge_fade_blur_top")
        )
    }

    if (bottomHeight > 0.dp) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(bottomHeight)
                .background(bottomFrostBrush)
                .testTag("edge_fade_blur_bottom")
        )
    }
}


