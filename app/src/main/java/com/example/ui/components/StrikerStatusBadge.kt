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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.PlusJakartaSans
import kotlin.math.cos
import kotlin.math.sin

/**
 * Striker status based on last recorded strike date:
 * - ACTIVE: Recorded a strike within the last 2 years (<= 2 years) -> Green
 * - STAND_BY: Has NOT recorded a strike for MORE than 2 years (<= 3 years) -> Orange
 * - RETIRED: Has NOT recorded a strike for MORE than 3 years -> Red
 */
enum class StrikerStatus(val stringRes: Int) {
    ACTIVE(R.string.status_active),
    STAND_BY(R.string.status_stand_by),
    RETIRED(R.string.status_retired)
}

object StrikerStatusEvaluator {
    private const val ONE_YEAR_MILLIS = (365.25 * 24 * 60 * 60 * 1000).toLong()
    val TWO_YEARS_MILLIS = 2 * ONE_YEAR_MILLIS
    val THREE_YEARS_MILLIS = 3 * ONE_YEAR_MILLIS

    /**
     * Determines the status based on last recorded strike timestamp.
     * Evaluates retirement priority (> 3 years) before stand by (> 2 years).
     */
    fun evaluate(
        lastStrikeTimestamp: Long?,
        strikeCount: Int = 1,
        updatedAt: Long = 0L
    ): StrikerStatus {
        val now = System.currentTimeMillis()
        val effectiveTime = lastStrikeTimestamp
            ?: if (strikeCount > 0 && updatedAt > 0) updatedAt else null

        if (effectiveTime == null) {
            return StrikerStatus.RETIRED
        }

        val elapsed = now - effectiveTime

        return when {
            elapsed > THREE_YEARS_MILLIS -> StrikerStatus.RETIRED // > 3 years inactive
            elapsed > TWO_YEARS_MILLIS -> StrikerStatus.STAND_BY  // > 2 years inactive (and <= 3 years)
            else -> StrikerStatus.ACTIVE                         // Within last 2 years (<= 2 years)
        }
    }
}

/**
 * Status colors configuration
 */
data class StatusColorPalette(
    val primary: Color,
    val secondary: Color,
    val backgroundTint: Color,
    val borderTint: Color
)

fun getStatusPalette(status: StrikerStatus, darkTheme: Boolean): StatusColorPalette {
    return when (status) {
        StrikerStatus.ACTIVE -> StatusColorPalette(
            primary = if (darkTheme) Color(0xFF10B981) else Color(0xFF059669), // Emerald
            secondary = if (darkTheme) Color(0xFF00E5FF) else Color(0xFF0284C7),
            backgroundTint = if (darkTheme) Color(0x2210B981) else Color(0x1810B981),
            borderTint = if (darkTheme) Color(0x6610B981) else Color(0x4D059669)
        )
        StrikerStatus.STAND_BY -> StatusColorPalette(
            primary = if (darkTheme) Color(0xFFF59E0B) else Color(0xFFD97706), // Warm Orange
            secondary = if (darkTheme) Color(0xFFFBBF24) else Color(0xFFB45309),
            backgroundTint = if (darkTheme) Color(0x22F59E0B) else Color(0x18F59E0B),
            borderTint = if (darkTheme) Color(0x66F59E0B) else Color(0x4DD97706)
        )
        StrikerStatus.RETIRED -> StatusColorPalette(
            primary = if (darkTheme) Color(0xFFF43F5E) else Color(0xFFE11D48), // Rose Red
            secondary = if (darkTheme) Color(0xFFFB7185) else Color(0xFFBE123C),
            backgroundTint = if (darkTheme) Color(0x22F43F5E) else Color(0x18F43F5E),
            borderTint = if (darkTheme) Color(0x66F43F5E) else Color(0x4DE11D48)
        )
    }
}

/**
 * Dynamic Status Badge with an animated glowing beacon dot
 */
@Composable
fun StrikerStatusBadge(
    status: StrikerStatus,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = LocalAppDarkTheme.current
) {
    val palette = remember(status, darkTheme) { getStatusPalette(status, darkTheme) }

    val infiniteTransition = rememberInfiniteTransition(label = "status_beacon")
    val beaconPulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beacon_scale"
    )
    val beaconPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beacon_alpha"
    )

    val pillBg = if (darkTheme) Color(0xFF1B2228) else Color(0xFFFFFFFF)
    val pillBorder = if (darkTheme) Color(0xFF263038) else Color(0xFFE4EAE6)
    val pillText = if (darkTheme) Color(0xFFF5F7F6) else Color(0xFF181A1C)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(pillBg)
            .border(1.dp, pillBorder, RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
            .testTag("status_badge_${status.name.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp * beaconPulseScale)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = beaconPulseAlpha * 0.4f))
                )
                Box(
                    modifier = Modifier
                        .size(5.5.dp)
                        .clip(CircleShape)
                        .background(palette.primary)
                )
            }

            Spacer(modifier = Modifier.width(5.dp))

            Text(
                text = stringResource(status.stringRes),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = PlusJakartaSans,
                color = pillText,
                letterSpacing = 0.3.sp
            )
        }
    }
}

@Composable
fun DynamicAnimatedProfileCard(
    status: StrikerStatus,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    borderWidth: Dp = 1.dp,
    darkTheme: Boolean = LocalAppDarkTheme.current,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val cardBg = if (darkTheme) Color(0xFF151B20) else Color(0xFFFFFFFF)
    val borderColor = if (darkTheme) Color(0xFF263038) else Color(0xFFE4EAE6)

    val baseModifier = modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .shadow(
            elevation = 6.dp,
            shape = shape,
            clip = false,
            ambientColor = Color(0x14000000),
            spotColor = Color(0x18000000)
        )
        .clip(shape)
        .background(cardBg)
        .border(borderWidth, borderColor, shape)

    val finalModifier = if (onClick != null) {
        baseModifier.clickable(onClick = onClick)
    } else {
        baseModifier
    }

    Box(
        modifier = finalModifier.padding(16.dp),
        content = content
    )
}
