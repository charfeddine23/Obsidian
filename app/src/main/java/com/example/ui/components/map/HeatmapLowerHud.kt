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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette

/**
 * Elevated Editorial Studio "Swipe up to hide map" capsule anchored at the bottom of the map.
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
    val palette = rememberEditorialProfilePalette(isMapDark)
    val infiniteTransition = rememberInfiniteTransition(label = "elevated_swipe_up_beacon")
    val waveProgressState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "swipe_wave_progress"
    )
    val floatProgressState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swipe_float_progress"
    )

    val pillShape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = ((floatProgressState.value - 0.5f) * -4.dp.toPx())
            }
            .shadow(
                elevation = 8.dp,
                shape = pillShape,
                ambientColor = Color(0x18000000),
                spotColor = Color(0x22000000)
            )
            .clip(pillShape)
            .background(palette.cardBackground)
            .border(1.dp, palette.cardBorder, pillShape)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag("heatmap_swipe_up_hide_btn"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.ctaBackground)
                    .border(1.dp, palette.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = null,
                    tint = palette.ctaContent,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            val p = waveProgressState.value * 2f
                            val shift = if (p <= 1f) -p * 3.0f else -(2f - p) * 3.0f
                            translationY = shift.dp.toPx()
                        }
                )
            }

            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                tint = palette.inkSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        val p = waveProgressState.value * 2f
                        val shift = if (p <= 1f) -p * 3.0f else -(2f - p) * 3.0f
                        translationY = shift.dp.toPx()
                    }
            )
        }
    }
}
