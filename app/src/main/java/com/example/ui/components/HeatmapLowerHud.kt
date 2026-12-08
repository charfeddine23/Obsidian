package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PlusJakartaSans

/**
 * Elevated Liquid Glass "Swipe up to hide map" pill anchored cleanly at the bottom of the map.
 */
@Composable
fun ElevatedSwipeUpBeaconPill(
    label: String,
    accentCyan: Color,
    textPrimary: Color,
    isMapDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glassConfig = LocalLiquidGlassConfig.current
    val infiniteTransition = rememberInfiniteTransition(label = "elevated_swipe_up_beacon")
    val waveProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "swipe_wave_progress"
    )
    val floatProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swipe_float_progress"
    )
    val shimmerSweep by infiniteTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "swipe_shimmer_sweep"
    )

    val borderSweep = Brush.horizontalGradient(
        colorStops = arrayOf(
            0.0f to accentCyan.copy(alpha = 0.28f),
            (shimmerSweep - 0.15f).coerceIn(0f, 1f) to accentCyan.copy(alpha = 0.45f),
            shimmerSweep.coerceIn(0f, 1f) to Color.White.copy(alpha = if (isMapDark) 0.90f else 0.95f),
            (shimmerSweep + 0.15f).coerceIn(0f, 1f) to NeonEmerald.copy(alpha = 0.65f),
            1.0f to accentCyan.copy(alpha = 0.28f)
        )
    )

    val orbArrowShift = (waveProgress * 2f).let { p ->
        if (p <= 1f) -p * 3.0f else -(2f - p) * 3.0f
    }

    val pillCornerDp = if (glassConfig.customGlassEnabled) {
        (glassConfig.cornerRadiusDp * 1.15f).coerceIn(10f, 32f).dp
    } else {
        26.dp
    }
    val pillShape = RoundedCornerShape(pillCornerDp)
    val standardBg = if (isMapDark) Color(0xDC08101E) else Color(0xEEFFFFFF)

    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = ((floatProgress - 0.5f) * -4.dp.toPx())
            }
            .then(
                if (glassConfig.customGlassEnabled) {
                    Modifier.liquidGlassSurface(
                        shape = pillShape,
                        accentColor = accentCyan,
                        secondaryColor = NeonEmerald,
                        isDarkTheme = isMapDark,
                        isButton = true,
                        cornerRadiusOverrideDp = pillCornerDp
                    )
                } else {
                    Modifier
                        .clip(pillShape)
                        .background(standardBg)
                        .border(1.25.dp, borderSweep, pillShape)
                }
            )
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag("heatmap_swipe_up_hide_btn"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accentCyan.copy(alpha = 0.12f))
                    .drawBehind {
                        val r = size.minDimension / 2f
                        if (r >= 1f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accentCyan.copy(alpha = 0.34f + 0.18f * floatProgress),
                                        accentCyan.copy(alpha = 0.10f)
                                    ),
                                    center = center,
                                    radius = r
                                ),
                                radius = r
                            )
                        }
                    }
                    .border(1.dp, accentCyan.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = null,
                    tint = accentCyan,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            translationY = orbArrowShift.dp.toPx()
                        }
                )
            }

            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = PlusJakartaSans,
                color = textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                tint = accentCyan.copy(alpha = 0.7f + 0.3f * floatProgress),
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        translationY = orbArrowShift.dp.toPx()
                    }
            )
        }
    }
}
