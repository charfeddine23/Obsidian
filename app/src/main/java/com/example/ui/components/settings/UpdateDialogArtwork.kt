package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateState
import com.example.ui.theme.PlusJakartaSans

@Composable
internal fun DownloadingProgressSection(
    state: AppUpdateState.Downloading,
    titleTextColor: Color,
    mutedText: Color,
    primaryRed: Color,
    cardBg: Color
) {
    val pctText = if (state.progress >= 0f) {
        "${(state.progress * 100).toInt()}%"
    } else {
        "..."
    }
    val speedText = AppUpdateManager.formatSpeed(state.bytesPerSecond)
    val bytesText = "${AppUpdateManager.formatBytes(state.bytesDownloaded)} / ${AppUpdateManager.formatBytes(state.totalBytes)}"
    val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pctText,
                    fontSize = 13.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = titleTextColor,
                    maxLines = 1,
                    softWrap = false,
                    style = tabularStyle
                )
                Text(
                    text = speedText,
                    fontSize = 12.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryRed,
                    maxLines = 1,
                    softWrap = false,
                    style = tabularStyle
                )
            }
        }

        if (state.progress >= 0f) {
            val smoothProgress by animateFloatAsState(
                targetValue = state.progress.coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 190, easing = LinearEasing),
                label = "modal_download_progress"
            )
            LinearProgressIndicator(
                progress = { smoothProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = primaryRed,
                trackColor = lerp(cardBg, primaryRed, 0.24f)
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = primaryRed,
                trackColor = lerp(cardBg, primaryRed, 0.24f)
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = bytesText,
                fontSize = 12.sp,
                fontFamily = PlusJakartaSans,
                color = mutedText,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = tabularStyle,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun RocketUpdateEmblem(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "rocket_flame")
    val flamePulseState = infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_pulse"
    )

    Canvas(modifier = modifier) {
        val flamePulse = flamePulseState.value
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val outerR = w * 0.49f
        val midR = w * 0.40f
        val innerR = w * 0.37f

        // 1. Outer translucent dark red ring
        drawCircle(
            color = Color(0xFF2B0B10),
            radius = outerR,
            center = Offset(cx, cy)
        )

        // 2. Crimson glow border ring
        drawCircle(
            color = Color(0xFFD80D15),
            radius = midR,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.025f)
        )

        // 3. Dark inner circle background
        drawCircle(
            color = Color(0xFF130608),
            radius = innerR,
            center = Offset(cx, cy)
        )

        // 4. Tiny pixel/star particles inside circle
        val dotSize = w * 0.026f
        drawRect(
            color = Color(0xFFD94848),
            topLeft = Offset(cx - innerR * 0.62f, cy - innerR * 0.34f),
            size = Size(dotSize, dotSize)
        )
        drawRect(
            color = Color(0xFFF8FAFC),
            topLeft = Offset(cx + innerR * 0.58f, cy - innerR * 0.42f),
            size = Size(dotSize * 1.15f, dotSize * 1.15f)
        )
        drawRect(
            color = Color(0xFFEAB308),
            topLeft = Offset(cx - innerR * 0.56f, cy + innerR * 0.42f),
            size = Size(dotSize, dotSize)
        )
        drawRect(
            color = Color(0xFFEF4444),
            topLeft = Offset(cx + innerR * 0.52f, cy + innerR * 0.32f),
            size = Size(dotSize, dotSize)
        )

        // 5. Rocket Thruster Exhaust Flame (animated)
        val flameTopY = cy + innerR * 0.43f
        val flameTipY = flameTopY + innerR * 0.34f * flamePulse
        val flameOuterPath = Path().apply {
            moveTo(cx - innerR * 0.13f, flameTopY)
            lineTo(cx + innerR * 0.13f, flameTopY)
            lineTo(cx, flameTipY)
            close()
        }
        drawPath(
            path = flameOuterPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFD000), Color(0xFFFF4500)),
                startY = flameTopY,
                endY = flameTipY
            )
        )
        val flameCorePath = Path().apply {
            moveTo(cx - innerR * 0.06f, flameTopY)
            lineTo(cx + innerR * 0.06f, flameTopY)
            lineTo(cx, flameTopY + (flameTipY - flameTopY) * 0.62f)
            close()
        }
        drawPath(path = flameCorePath, color = Color(0xFFFFF3B0))

        // 6. Left & Right Crimson Fins
        val finTopY = cy + innerR * 0.05f
        val finBottomY = cy + innerR * 0.42f
        val leftFin = Path().apply {
            moveTo(cx - innerR * 0.17f, finTopY)
            lineTo(cx - innerR * 0.44f, finBottomY)
            lineTo(cx - innerR * 0.15f, finBottomY - innerR * 0.08f)
            close()
        }
        val rightFin = Path().apply {
            moveTo(cx + innerR * 0.17f, finTopY)
            lineTo(cx + innerR * 0.44f, finBottomY)
            lineTo(cx + innerR * 0.15f, finBottomY - innerR * 0.08f)
            close()
        }
        drawPath(path = leftFin, color = Color(0xFFB8111A))
        drawPath(path = rightFin, color = Color(0xFFB8111A))

        // 7. Rocket Nozzle Base
        drawRoundRect(
            color = Color(0xFF475569),
            topLeft = Offset(cx - innerR * 0.12f, cy + innerR * 0.36f),
            size = Size(innerR * 0.24f, innerR * 0.09f)
        )

        // 8. White Rocket Fuselage + Red Nose Cone
        val rocketTopY = cy - innerR * 0.68f
        val noseJoinY = cy - innerR * 0.34f
        val bodyBottomY = cy + innerR * 0.38f

        val fuselagePath = Path().apply {
            moveTo(cx, rocketTopY)
            quadraticTo(cx + innerR * 0.26f, noseJoinY, cx + innerR * 0.18f, bodyBottomY)
            lineTo(cx - innerR * 0.18f, bodyBottomY)
            quadraticTo(cx - innerR * 0.26f, noseJoinY, cx, rocketTopY)
            close()
        }
        drawPath(path = fuselagePath, color = Color(0xFFF8FAFC))

        // Red Nose Cone Overlay
        val nosePath = Path().apply {
            moveTo(cx, rocketTopY)
            quadraticTo(cx + innerR * 0.20f, (rocketTopY + noseJoinY) * 0.55f, cx + innerR * 0.16f, noseJoinY)
            quadraticTo(cx, noseJoinY + innerR * 0.04f, cx - innerR * 0.16f, noseJoinY)
            quadraticTo(cx - innerR * 0.20f, (rocketTopY + noseJoinY) * 0.55f, cx, rocketTopY)
            close()
        }
        drawPath(path = nosePath, color = Color(0xFFD80D15))

        // 9. Cyan Porthole Window
        val windowCenter = Offset(cx, cy - innerR * 0.06f)
        drawCircle(
            color = Color(0xFF0F172A),
            radius = innerR * 0.145f,
            center = windowCenter
        )
        drawCircle(
            color = Color(0xFF22D3EE),
            radius = innerR * 0.105f,
            center = windowCenter
        )
        // Tiny window highlight arc
        drawArc(
            color = Color.White.copy(alpha = 0.7f),
            startAngle = 200f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(windowCenter.x - innerR * 0.07f, windowCenter.y - innerR * 0.07f),
            size = Size(innerR * 0.14f, innerR * 0.14f),
            style = Stroke(width = w * 0.012f, cap = StrokeCap.Round)
        )
    }
}
