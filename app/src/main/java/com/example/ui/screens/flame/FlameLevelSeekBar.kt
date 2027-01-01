package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.flame.FlameLogEntry
import com.example.ui.components.FLAME_MAX_SCALE_SCORE
import com.example.ui.components.FlameVisualStage
import com.example.ui.components.getFlameStage
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayPurple
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Luxury Continuous Endless-Loop Flame Level SeekBar (0 Ice -> 30,000 Obsidian Black Plasma Max Power).
 * Smoothly fills as Flame rises and empties as Flame lowers, with Ice crystal stasis at 0
 * and Obsidian Plasma cosmic lightning energy waves at 30,000.
 */
@Composable
internal fun FlameLevelSeekBar(
    currentScore: Double,
    animatedScore: Double,
    stageBadgeColor: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val stage = getFlameStage(currentScore)
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl

    // Single seamless endless-loop driver: integer harmonics of [0..2π] wrap with zero jump.
    val infiniteTransition = rememberInfiniteTransition(label = "flame_seekbar_endless_loop")
    val loopProgressState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "seekbar_loop_progress"
    )

    val progress = (animatedScore / FLAME_MAX_SCALE_SCORE).toFloat().coerceIn(0f, 1f)
    val clampedDisplayScore = currentScore.coerceAtLeast(0.0)
    val pct = ((clampedDisplayScore / FLAME_MAX_SCALE_SCORE) * 100.0).coerceIn(0.0, 100.0).roundToInt()

    val stageLabelRes = when (stage) {
        FlameVisualStage.FROZEN_STATIC -> R.string.flame_stage_frozen
        FlameVisualStage.ICE_CRACKING -> R.string.flame_stage_cracking
        FlameVisualStage.COLOR_GRADIENT -> R.string.flame_stage_gradient
        FlameVisualStage.FULLY_IGNITED -> R.string.flame_stage_ignited
        FlameVisualStage.SUPERNOVA_OVERLOAD -> R.string.flame_stage_supernova
        FlameVisualStage.OBSIDIAN_PLASMA -> R.string.flame_stage_obsidian
    }

    val formattedScore = remember(clampedDisplayScore) {
        if (clampedDisplayScore % 1.0 == 0.0) {
            String.format(Locale.US, "%,.0f", clampedDisplayScore)
        } else {
            String.format(Locale.US, "%,.1f", clampedDisplayScore)
        }
    }

    val wavePath = remember { Path() }

    Column(modifier = modifier) {
        // Header Row: Stage Badge + Numeric 0..30,000 Readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(stageBadgeColor.copy(alpha = 0.16f))
                    .border(1.dp, stageBadgeColor.copy(alpha = 0.48f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(stageBadgeColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(stageLabelRes),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSans,
                        color = stageBadgeColor,
                        modifier = Modifier.testTag("flame_seekbar_stage_badge")
                    )
                }
            }

            Text(
                text = "$formattedScore / 30,000 ($pct%)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PlusJakartaSans,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("flame_seekbar_progress_text")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // SeekBar Track + Endless-Loop Energy Waves + Plasma/Ice Thumb Orb
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .testTag("flame_level_seekbar")
        ) {
            val loopProgress = loopProgressState.value
            val w = size.width
            val h = size.height
            val centerY = h / 2f
            val thumbRadius = 11.dp.toPx()
            val trackHeight = 14.dp.toPx()
            val trackRadius = trackHeight / 2f
            val trackLeft = thumbRadius
            val trackRight = w - thumbRadius
            val trackWidth = (trackRight - trackLeft).coerceAtLeast(1f)
            val trackTop = centerY - trackHeight / 2f

            val startX = if (isRtl) trackRight else trackLeft
            val endX = if (isRtl) trackLeft else trackRight
            val thumbX = if (isRtl) trackRight - progress * trackWidth else trackLeft + progress * trackWidth

            val loopRad = loopProgress * 2f * PI.toFloat()

            // 1. Recessed Obsidian Glass Track
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = if (isDarkTheme) {
                        listOf(Color(0xFF060913), Color(0xFF10182C))
                    } else {
                        listOf(Color(0xFFE2E8F0), Color(0xFFF8FAFC))
                    }
                ),
                topLeft = Offset(trackLeft, trackTop),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(trackRadius, trackRadius)
            )

            // Subtle frost glint sweeping gently along empty track in endless loop
            val frostSweepCenter = if (isRtl) {
                trackRight - ((loopProgress + 0.5f) % 1f) * trackWidth
            } else {
                trackLeft + ((loopProgress + 0.5f) % 1f) * trackWidth
            }
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF7DD3FC).copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    startX = frostSweepCenter - trackWidth * 0.22f,
                    endX = frostSweepCenter + trackWidth * 0.22f
                ),
                topLeft = Offset(trackLeft, trackTop),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(trackRadius, trackRadius)
            )

            // Quarter tick notches (25%, 50%, 75%)
            for (q in 1..3) {
                val frac = q * 0.25f
                val tx = if (isRtl) trackRight - frac * trackWidth else trackLeft + frac * trackWidth
                drawLine(
                    color = Color.White.copy(alpha = if (progress >= frac) 0.38f else 0.16f),
                    start = Offset(tx, trackTop + 2.5.dp.toPx()),
                    end = Offset(tx, trackTop + trackHeight - 2.5.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // 2. Active Filled Spectrum Segment (Ice 0 -> Cyan -> Orange -> Violet -> Obsidian Black Plasma 30,000)
            val fillSpan = kotlin.math.abs(thumbX - startX)
            if (fillSpan > 1f) {
                val clipLeft = kotlin.math.min(startX, thumbX)
                val clipRight = kotlin.math.max(startX, thumbX)

                // Soft underglow beneath active portion of the SeekBar
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = 0.30f),
                            Color(0xFFF97316).copy(alpha = 0.35f),
                            stageBadgeColor.copy(alpha = 0.45f)
                        ),
                        startX = startX,
                        endX = thumbX
                    ),
                    topLeft = Offset(clipLeft, trackTop - 3.dp.toPx()),
                    size = Size(fillSpan, trackHeight + 6.dp.toPx()),
                    cornerRadius = CornerRadius(trackRadius + 3.dp.toPx(), trackRadius + 3.dp.toPx())
                )

                clipRect(
                    left = clipLeft,
                    top = trackTop - 2.dp.toPx(),
                    right = clipRight,
                    bottom = trackTop + trackHeight + 2.dp.toPx()
                ) {
                    // Full 0..30k gradient mapped to track extremes so color intensifies continuously as fill grows
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            0.00f to Color(0xFFBAE6FD), // 0: Glacial Ice
                            0.12f to Color(0xFF00E5FF), // Arctic Cyan
                            0.28f to Color(0xFFA855F7), // Plasma Violet transition
                            0.50f to Color(0xFFF97316), // Blazing Furnace Orange
                            0.72f to Color(0xFFE11D48), // Crimson Core
                            0.86f to Color(0xFF9333EA), // Ultraviolet Supernova
                            0.94f to Color(0xFF2E1065), // Abyssal Violet
                            1.00f to Color(0xFF090514), // 30,000: Obsidian Black Plasma Core
                            startX = startX,
                            endX = endX
                        ),
                        topLeft = Offset(trackLeft, trackTop),
                        size = Size(trackWidth, trackHeight),
                        cornerRadius = CornerRadius(trackRadius, trackRadius)
                    )

                    // Seamless endless-loop sinusoidal plasma current flowing along the filled SeekBar
                    wavePath.reset()
                    val waveSteps = 32
                    for (i in 0..waveSteps) {
                        val t = i.toFloat() / waveSteps
                        val wx = trackLeft + t * trackWidth
                        val directionalPhase = if (isRtl) t else (1f - t)
                        val dy = sin(directionalPhase * 6f * PI.toFloat() + loopRad * 2f) * (trackHeight * 0.24f)
                        val wy = centerY + dy
                        if (i == 0) wavePath.moveTo(wx, wy) else wavePath.lineTo(wx, wy)
                    }
                    drawPath(
                        path = wavePath,
                        color = if (progress > 0.78f) Color(0xFFE879F9).copy(alpha = 0.75f)
                        else Color.White.copy(alpha = 0.55f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Second counter-harmonic cyan ribbon for Obsidian Plasma richness
                    if (progress > 0.35f) {
                        wavePath.reset()
                        for (i in 0..waveSteps) {
                            val t = i.toFloat() / waveSteps
                            val wx = trackLeft + t * trackWidth
                            val directionalPhase = if (isRtl) t else (1f - t)
                            val dy = cos(directionalPhase * 8f * PI.toFloat() + loopRad * 3f) * (trackHeight * 0.20f)
                            val wy = centerY + dy
                            if (i == 0) wavePath.moveTo(wx, wy) else wavePath.lineTo(wx, wy)
                        }
                        drawPath(
                            path = wavePath,
                            color = Color(0xFF22D3EE).copy(alpha = (progress * 0.65f).coerceIn(0.2f, 0.75f)),
                            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Endless sliding luminous energy pulse travelling from start -> thumb
                    val pulseX = if (isRtl) {
                        startX - loopProgress * fillSpan
                    } else {
                        startX + loopProgress * fillSpan
                    }
                    val pulseRadius = trackHeight * 1.4f
                    if (pulseRadius >= 1f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    stageBadgeColor.copy(alpha = 0.45f),
                                    Color.Transparent
                                ),
                                center = Offset(pulseX, centerY),
                                radius = pulseRadius
                            ),
                            radius = pulseRadius,
                            center = Offset(pulseX, centerY)
                        )
                    }
                }
            }

            // Track crystal border
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF7DD3FC).copy(alpha = 0.55f),
                        stageBadgeColor.copy(alpha = 0.65f),
                        Color(0xFFE879F9).copy(alpha = if (progress > 0.8f) 0.90f else 0.35f)
                    ),
                    startX = startX,
                    endX = endX
                ),
                topLeft = Offset(trackLeft, trackTop),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(trackRadius, trackRadius),
                style = Stroke(width = 1.1.dp.toPx())
            )

            // Specular upper glass reflection across filled/unfilled track
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(trackLeft + trackRadius, trackTop + 2.dp.toPx()),
                end = Offset(trackRight - trackRadius, trackTop + 2.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round
            )

            // 3. SeekBar Thumb Orb (Ice Crystal at 0 -> Inferno -> Obsidian Black-Hole Singularity at 30,000)
            val thumbCenter = Offset(thumbX, centerY)
            val breath = 1f + sin(loopRad * 2f) * 0.10f

            // Outer ambient halo
            val haloRadius = thumbRadius * 1.85f * breath
            if (haloRadius >= 1f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            stageBadgeColor.copy(alpha = 0.70f),
                            if (stage == FlameVisualStage.OBSIDIAN_PLASMA) Color(0xFF22D3EE).copy(alpha = 0.40f)
                            else Color(0xFF7DD3FC).copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        center = thumbCenter,
                        radius = haloRadius
                    ),
                    radius = haloRadius,
                    center = thumbCenter
                )
            }

            // Rotating endless dual-orbit corona ring
            val orbitSize = Size(thumbRadius * 2.15f, thumbRadius * 2.15f)
            val orbitTopLeft = Offset(thumbCenter.x - orbitSize.width / 2f, thumbCenter.y - orbitSize.height / 2f)
            val spinDeg = loopProgress * 360f
            drawArc(
                color = if (stage == FlameVisualStage.OBSIDIAN_PLASMA) Color(0xFF22D3EE) else Color.White.copy(alpha = 0.92f),
                startAngle = spinDeg,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = orbitTopLeft,
                size = orbitSize,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = stageBadgeColor,
                startAngle = spinDeg + 180f,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = orbitTopLeft,
                size = orbitSize,
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )

            // Core thumb sphere
            val isObsidianPhase = stage == FlameVisualStage.OBSIDIAN_PLASMA
            val coreThumbR = thumbRadius * 0.88f
            if (coreThumbR >= 1f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = if (isObsidianPhase) {
                            listOf(
                                Color(0xFF030208), // Pitch-black obsidian void center
                                Color(0xFF1A0733),
                                Color(0xFFE879F9)
                            )
                        } else if (stage <= FlameVisualStage.ICE_CRACKING) {
                            listOf(
                                Color(0xFFFFFFFF),
                                Color(0xFF7DD3FC),
                                Color(0xFF0284C7)
                            )
                        } else {
                            listOf(
                                Color(0xFFFFFFFF),
                                stageBadgeColor,
                                Color(0xFF0F172A)
                            )
                        },
                        center = thumbCenter,
                        radius = coreThumbR
                    ),
                    radius = coreThumbR,
                    center = thumbCenter
                )
            }

            // Crisp rim + 3D specular glint
            drawCircle(
                color = if (isObsidianPhase) Color(0xFFFDE047) else Color.White.copy(alpha = 0.92f),
                radius = thumbRadius * 0.88f,
                center = thumbCenter,
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isObsidianPhase) 0.55f else 0.9f),
                radius = thumbRadius * 0.24f,
                center = Offset(thumbCenter.x - thumbRadius * 0.30f, thumbCenter.y - thumbRadius * 0.30f)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Scale Milestones Row (0 .. 7.5K .. 15K .. 22.5K .. 30,000)
        val milestones = listOf(
            0.0 to "0",
            7_500.0 to "7.5K",
            15_000.0 to "15K",
            22_500.0 to "22.5K",
            30_000.0 to "30,000"
        )
        val icePoleColor = if (isDarkTheme) Color(0xFF7DD3FC) else DayCyan
        val obsidianPoleColor = if (isDarkTheme) Color(0xFFE879F9) else DayPurple
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            milestones.forEach { (threshold, label) ->
                val reached = currentScore >= threshold
                Text(
                    text = label,
                    fontSize = 9.sp,
                    fontWeight = if (reached) FontWeight.ExtraBold else FontWeight.Medium,
                    fontFamily = PlusJakartaSans,
                    color = when {
                        threshold == 0.0 -> icePoleColor
                        threshold == 30_000.0 && reached -> obsidianPoleColor
                        reached -> stageBadgeColor
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Ice (0) <-> Obsidian Black Plasma Max Power (30,000) Poles Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AcUnit,
                    contentDescription = null,
                    tint = icePoleColor,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.flame_seekbar_ice_pole),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = icePoleColor
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.flame_seekbar_obsidian_pole),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = obsidianPoleColor
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = obsidianPoleColor,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
internal fun FlameTrendSparklineCard(
    flameLogs: List<FlameLogEntry>,
    currentScore: Double,
    currentLang: String,
    accentCyan: Color,
    accentStage: Color,
    isDarkTheme: Boolean
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val scores = remember(flameLogs, currentScore) {
        val logScores = flameLogs.take(20).reversed().map { it.resultingScore }
        when {
            logScores.size >= 2 -> logScores
            logScores.size == 1 -> listOf(logScores.first(), currentScore)
            else -> listOf(currentScore, currentScore)
        }
    }
    val minVal = remember(scores) { scores.minOrNull() ?: 0.0 }
    val maxVal = remember(scores) { scores.maxOrNull() ?: 0.0 }

    val titleLabel = when (currentLang) {
        "ar" -> "مسار تطور الشعلة"
        "fr" -> "Courbe d'évolution"
        else -> "Flame Trajectory"
    }

    EditorialInnerPanel(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("flame_trend_sparkline_card"),
        cornerRadius = 16.dp,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = titleLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = palette.inkPrimary
            )
            Text(
                text = "${String.format(Locale.US, "%.0f", minVal)} — ${String.format(Locale.US, "%.0f", maxVal)}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = accentStage
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
        ) {
            val w = size.width
            val h = size.height
            val padX = 6.dp.toPx()
            val padY = 8.dp.toPx()
            val usableW = (w - padX * 2f).coerceAtLeast(1f)
            val usableH = (h - padY * 2f).coerceAtLeast(1f)
            val span = (maxVal - minVal).coerceAtLeast(1.0)

            // Subtle baseline grid lines
            for (g in 0..2) {
                val gy = padY + (g / 2f) * usableH
                drawLine(
                    color = (if (isDarkTheme) Color.White else Color.Black).copy(alpha = 0.08f),
                    start = Offset(padX, gy),
                    end = Offset(w - padX, gy),
                    strokeWidth = 1f
                )
            }

            val pts = scores.mapIndexed { index, value ->
                val x = if (scores.size <= 1) padX + usableW / 2f
                else padX + (index.toFloat() / (scores.size - 1)) * usableW
                val normY = if (maxVal - minVal < 0.5) 0.5f else ((value - minVal) / span).toFloat()
                val y = padY + (1f - normY) * usableH
                Offset(x, y)
            }

            val linePath = Path()
            val fillPath = Path()
            pts.forEachIndexed { idx, pt ->
                if (idx == 0) {
                    linePath.moveTo(pt.x, pt.y)
                    fillPath.moveTo(pt.x, h - padY)
                    fillPath.lineTo(pt.x, pt.y)
                } else {
                    val prev = pts[idx - 1]
                    val midX = (prev.x + pt.x) / 2f
                    linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                    fillPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                }
            }
            fillPath.lineTo(pts.last().x, h - padY)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentStage.copy(alpha = 0.34f),
                        accentCyan.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                )
            )
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(listOf(accentCyan, accentStage)),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )

            // End marker dot
            val last = pts.last()
            drawCircle(
                color = accentStage.copy(alpha = 0.30f),
                radius = 7.dp.toPx(),
                center = last
            )
            drawCircle(
                color = accentStage,
                radius = 3.5.dp.toPx(),
                center = last
            )
        }
    }
}
