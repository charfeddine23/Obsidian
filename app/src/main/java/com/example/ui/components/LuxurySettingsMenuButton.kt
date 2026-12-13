package com.example.ui.components

import android.view.SoundEffectConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import androidx.compose.foundation.layout.sizeIn
import com.example.ui.theme.DayCyan
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.util.HapticHelper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Luxurious 3-stacked-horizontal-lines Settings Menu Button for the Top Banner.
 * Renders three stepped metallic-neon bars inside a frosted Liquid Glass squircle
 * with animated aura glow, 48dp accessible interactive touch target, ripple & haptic feedback.
 */
@Composable
fun LuxurySettingsMenuButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    isHapticEnabled: Boolean = true
) {
    val context = LocalContext.current
    val view = LocalView.current
    val cdText = stringResource(R.string.settings)

    val infiniteTransition = rememberInfiniteTransition(label = "luxury_menu_anim")
    val angleDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "luxury_menu_angle"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "luxury_menu_pulse"
    )

    val rad = Math.toRadians(angleDeg.toDouble())
    val dirX = cos(rad).toFloat()
    val dirY = sin(rad).toFloat()
    val pulseFactor = (sin(glowPulse) + 1f) * 0.5f

    val palette = com.example.ui.theme.rememberEditorialProfilePalette(isDarkTheme)
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .semantics {
                contentDescription = cdText
            }
            .clickable(role = Role.Button) {
                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                view.playSoundEffect(SoundEffectConstants.CLICK)
                onClick()
            }
            .testTag("top_bar_settings_btn"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(shape)
                .background(palette.softSurface)
                .border(1.dp, palette.cardBorder, shape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val w = size.width
                val h = size.height
                val barHeight = 2.dp.toPx()
                val cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)

                val topY = h * 0.22f - barHeight / 2f
                val midY = h * 0.50f - barHeight / 2f
                val botY = h * 0.78f - barHeight / 2f

                val topWidth = w * 0.74f
                drawRoundRect(
                    color = palette.inkPrimary,
                    topLeft = Offset(0f, topY),
                    size = Size(topWidth, barHeight),
                    cornerRadius = cornerRadius
                )
                drawCircle(
                    color = palette.verifiedEmerald,
                    radius = barHeight * 0.65f,
                    center = Offset(w - barHeight * 0.65f, topY + barHeight / 2f)
                )

                val midWidth = w * 0.80f
                val midStartX = w - midWidth
                drawRoundRect(
                    color = palette.inkSecondary,
                    topLeft = Offset(midStartX, midY),
                    size = Size(midWidth, barHeight),
                    cornerRadius = cornerRadius
                )

                val botWidth = w * 0.90f
                drawRoundRect(
                    color = palette.inkPrimary,
                    topLeft = Offset(0f, botY),
                    size = Size(botWidth, barHeight),
                    cornerRadius = cornerRadius
                )
            }
        }
    }
}
