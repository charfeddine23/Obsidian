package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-page subtle atmospheric aura painted behind StrikerDetailScreen cards
 * when the striker has unlocked a dynamic achievement background.
 */
@Composable
fun StrikerDossierAmbientPageWash(
    background: StrikerDossierBackground,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "dossier_ambient_wash")
    val phaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_phase"
    )
    val pal = background.palette
    val topAlpha = if (isDarkTheme) 0.34f else 0.22f
    val midAlpha = if (isDarkTheme) 0.16f else 0.10f
    val glowAlpha = if (isDarkTheme) 0.20f else 0.12f

    Canvas(modifier = modifier.fillMaxSize()) {
        val phase = phaseState.value
        val w = size.width
        val h = size.height
        val angle = phase * 2f * PI.toFloat()
        val driftX = cos(angle) * w * 0.12f
        val driftY = sin(angle) * h * 0.05f

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to pal.midTone.copy(alpha = topAlpha),
                    0.45f to pal.highlight.copy(alpha = midAlpha),
                    1f to Color.Transparent
                )
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pal.accentGlow.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(w * 0.82f + driftX, h * 0.16f + driftY),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.82f + driftX, h * 0.16f + driftY)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pal.highlight.copy(alpha = midAlpha * 1.15f), Color.Transparent),
                center = Offset(w * 0.18f - driftX, h * 0.56f - driftY),
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = Offset(w * 0.18f - driftX, h * 0.56f - driftY)
        )
    }
}

/**
 * Rich animated procedural artwork rendered inside the Striker Dossier hero banner
 * for each of the 7 achievement backgrounds.
 */
@Composable
fun StrikerDossierHeroDynamicCanvas(
    background: StrikerDossierBackground,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "dossier_hero_bg")
    val slowPhaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_slow"
    )
    val pulsePhaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_pulse"
    )

    val pal = background.palette
    Canvas(modifier = modifier.fillMaxSize()) {
        val slowPhase = slowPhaseState.value
        val pulsePhase = pulsePhaseState.value
        val w = size.width
        val h = size.height
        // Base jewel-toned gradient
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(pal.deepBase, pal.midTone, pal.deepBase.copy(alpha = 0.96f)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        when (background) {
            StrikerDossierBackground.COMPLETE_LEGEND -> drawCompleteLegendPrism(slowPhase, pulsePhase, pal)
            StrikerDossierBackground.TRIPLE_STRIKER -> drawTripleStriker(slowPhase, pulsePhase, pal)
            StrikerDossierBackground.LAZY_TRIPLE_STRIKER -> drawLazyTripleStriker(slowPhase, pulsePhase, pal)
            StrikerDossierBackground.COBRA -> drawCobraScales(slowPhase, pulsePhase, pal)
            StrikerDossierBackground.ANACONDA -> drawAnacondaCoils(slowPhase, pulsePhase, pal)
            StrikerDossierBackground.NETWORK_HUB -> drawNetworkHubConstellation(slowPhase, pulsePhase, pal)
            StrikerDossierBackground.SWAP_PARTNER -> drawSwapPartnerMirrorArcs(slowPhase, pulsePhase, pal)
            StrikerDossierBackground.COLLABORATOR -> drawCollaboratorTwinLink(slowPhase, pulsePhase, pal)
            StrikerDossierBackground.HUSBAND -> drawHusbandGoldenVow(slowPhase, pulsePhase, pal)
            StrikerDossierBackground.PREGNANT_MAKER -> drawPregnantMakerNebula(slowPhase, pulsePhase, pal)
        }
    }
}

private fun DrawScope.drawTripleStriker(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.56f

    // 3 synchronized expanding shockwave rings
    for (i in 0..2) {
        val p = (pulsePhase + i / 3f) % 1f
        val radius = w * (0.10f + p * 0.52f)
        val alpha = (1f - p) * 0.42f
        drawCircle(
            color = if (i % 2 == 0) pal.highlight.copy(alpha = alpha) else pal.accentGlow.copy(alpha = alpha),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = (3.0f - p * 1.8f).dp.toPx())
        )
    }

    // 3 sharp diagonal plasma lightning bolts flashing in trio cadence
    val boltFlash = 0.35f + 0.55f * (0.5f + 0.5f * sin(pulsePhase * 2f * PI).toFloat())
    val boltOrigins = listOf(0.22f, 0.50f, 0.78f)
    boltOrigins.forEachIndexed { idx, xFrac ->
        val startX = w * xFrac + sin((slowPhase * 2f * PI) + idx).toFloat() * 14f
        val path = Path().apply {
            moveTo(startX - 10f, 0f)
            lineTo(startX + 16f, h * 0.28f)
            lineTo(startX - 8f, h * 0.52f)
            lineTo(startX + 14f, h * 0.78f)
            lineTo(startX - 4f, h)
        }
        drawPath(
            path = path,
            color = (if (idx == 1) pal.accentGlow else pal.highlight).copy(alpha = boltFlash * 0.32f),
            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = Color.White.copy(alpha = boltFlash * 0.65f),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // Hot sparks
    for (i in 0..11) {
        val sp = (slowPhase + i * 0.083f) % 1f
        val sx = w * ((i * 37 % 100) / 100f)
        val sy = h * (1f - sp)
        drawCircle(
            color = pal.accentGlow.copy(alpha = (1f - sp) * 0.7f),
            radius = (1.5f + (i % 3) * 0.8f).dp.toPx(),
            center = Offset(sx, sy)
        )
    }
}

private fun DrawScope.drawLazyTripleStriker(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val angle = slowPhase * 2f * PI.toFloat()

    // Soft sunset amber clouds drifting lazily
    for (i in 0..2) {
        val ox = w * (0.2f + i * 0.3f) + sin(angle + i * 1.9f) * w * 0.08f
        val oy = h * (0.35f + (i % 2) * 0.3f) + cos(angle + i * 1.4f) * h * 0.07f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(pal.highlight.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(ox, oy),
                radius = w * 0.38f
            ),
            radius = w * 0.38f,
            center = Offset(ox, oy)
        )
    }

    // 3 slow orbiting twilight arc bands (representing 24h cycle)
    for (i in 0..2) {
        val r = h * (0.34f + i * 0.16f)
        val start = slowPhase * 360f + i * 118f
        drawArc(
            color = pal.accentGlow.copy(alpha = 0.22f + (2 - i) * 0.08f),
            startAngle = start,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(w / 2f - r, h * 0.56f - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Floating warm embers
    for (i in 0..10) {
        val ep = (slowPhase + i * 0.091f) % 1f
        val ex = w * ((i * 29 + 11) % 95 / 100f) + sin(angle + i) * 10f
        val ey = h * (1f - ep)
        val alpha = sin(ep * PI).toFloat().coerceAtLeast(0f) * 0.72f
        drawCircle(
            color = pal.accentGlow.copy(alpha = alpha),
            radius = (1.6f + (i % 3) * 0.9f).dp.toPx(),
            center = Offset(ex, ey)
        )
    }
    // Gentle horizon glow
    val breath = 0.18f + 0.12f * sin(pulsePhase * 2f * PI).toFloat()
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color.Transparent,
                0.7f to pal.highlight.copy(alpha = breath),
                1f to pal.accentGlow.copy(alpha = breath * 0.9f)
            )
        )
    )
}

private fun DrawScope.drawCobraScales(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val cellW = 28.dp.toPx()
    val cellH = 22.dp.toPx()
    val rows = (h / cellH).toInt() + 2
    val cols = (w / cellW).toInt() + 2
    val sweepX = slowPhase * w * 1.4f - w * 0.2f

    // Shimmering viper diamond scale lattice
    for (row in 0..rows) {
        val xOffset = if (row % 2 == 0) 0f else cellW / 2f
        for (col in -1..cols) {
            val cx = col * cellW + xOffset
            val cy = row * cellH
            val dist = kotlin.math.abs(cx - sweepX)
            val sheen = (1f - (dist / (w * 0.30f))).coerceIn(0f, 1f)
            val scaleAlpha = 0.10f + sheen * 0.38f
            val path = Path().apply {
                moveTo(cx, cy - cellH * 0.45f)
                lineTo(cx + cellW * 0.46f, cy)
                lineTo(cx, cy + cellH * 0.45f)
                lineTo(cx - cellW * 0.46f, cy)
                close()
            }
            drawPath(
                path = path,
                color = if (sheen > 0.35f) pal.accentGlow.copy(alpha = scaleAlpha * 0.42f)
                else pal.highlight.copy(alpha = scaleAlpha * 0.26f)
            )
            drawPath(
                path = path,
                color = if (sheen > 0.45f) pal.accentGlow.copy(alpha = scaleAlpha)
                else pal.highlight.copy(alpha = scaleAlpha * 0.65f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }

    // Venom glow hood aura behind portrait center
    val pulse = 0.26f + 0.16f * sin(pulsePhase * 2f * PI).toFloat()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.accentGlow.copy(alpha = pulse), pal.highlight.copy(alpha = pulse * 0.4f), Color.Transparent),
            center = Offset(w / 2f, h * 0.52f),
            radius = w * 0.46f
        ),
        radius = w * 0.46f,
        center = Offset(w / 2f, h * 0.52f)
    )
}

private fun DrawScope.drawAnacondaCoils(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val wavePhase = slowPhase * 2f * PI.toFloat()

    // Two undulating heavy metallic emerald-gold serpentine coils
    for (coil in 0..1) {
        val path = Path()
        val baseY = h * (0.28f + coil * 0.42f)
        val amp = h * 0.16f
        val dir = if (coil == 0) 1f else -1f
        val steps = 36
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = -20f + t * (w + 40f)
            val y = baseY + sin(t * 2.2f * PI + wavePhase * dir + coil * 1.4f).toFloat() * amp
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        // Thick muscular body shadow + gold ridge
        drawPath(
            path = path,
            color = pal.highlight.copy(alpha = 0.46f),
            style = Stroke(width = 30.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = path,
            color = pal.accentGlow.copy(alpha = 0.30f),
            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
        )
        // Saddle pattern spots gliding along the spine
        for (s in 1..8) {
            val t = ((s.toFloat() / 9f) + slowPhase * 0.35f * dir + 1f) % 1f
            val x = t * w
            val y = baseY + sin(t * 2.2f * PI + wavePhase * dir + coil * 1.4f).toFloat() * amp
            drawOval(
                color = pal.deepBase.copy(alpha = 0.72f),
                topLeft = Offset(x - 10.dp.toPx(), y - 6.dp.toPx()),
                size = Size(20.dp.toPx(), 12.dp.toPx())
            )
            drawOval(
                color = pal.accentGlow.copy(alpha = 0.65f),
                topLeft = Offset(x - 10.dp.toPx(), y - 6.dp.toPx()),
                size = Size(20.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }

    // Golden jungle mist sheen
    val mist = 0.16f + 0.12f * sin(pulsePhase * 2f * PI).toFloat()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.accentGlow.copy(alpha = mist), Color.Transparent),
            center = Offset(w / 2f, h * 0.5f),
            radius = w * 0.54f
        ),
        radius = w * 0.54f,
        center = Offset(w / 2f, h * 0.5f)
    )
}

private fun DrawScope.drawCollaboratorTwinLink(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.52f

    // Subtle cyber grid lines
    val step = 30.dp.toPx()
    var x = 0f
    while (x <= w) {
        drawLine(
            color = pal.accentGlow.copy(alpha = 0.08f),
            start = Offset(x, 0f),
            end = Offset(x, h),
            strokeWidth = 0.8.dp.toPx()
        )
        x += step
    }
    var y = 0f
    while (y <= h) {
        drawLine(
            color = pal.accentGlow.copy(alpha = 0.08f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 0.8.dp.toPx()
        )
        y += step
    }

    // Twin intersecting curved link beams (x2 synergy)
    val phase = slowPhase * 2f * PI.toFloat()
    val nodeA = Offset(w * 0.16f, cy + sin(phase) * h * 0.18f)
    val nodeB = Offset(w * 0.84f, cy - sin(phase) * h * 0.18f)

    val arcTop = Path().apply {
        moveTo(nodeA.x, nodeA.y)
        quadraticTo(cx, cy - h * 0.36f, nodeB.x, nodeB.y)
    }
    val arcBottom = Path().apply {
        moveTo(nodeA.x, nodeA.y)
        quadraticTo(cx, cy + h * 0.36f, nodeB.x, nodeB.y)
    }
    drawPath(arcTop, color = pal.accentGlow.copy(alpha = 0.35f), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
    drawPath(arcTop, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
    drawPath(arcBottom, color = pal.highlight.copy(alpha = 0.48f), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
    drawPath(arcBottom, color = pal.accentGlow.copy(alpha = 0.82f), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))

    // Glowing twin nodes + traveling packet pulses
    val nodePulse = 6.dp.toPx() + 3.dp.toPx() * sin(pulsePhase * 2f * PI).toFloat()
    listOf(nodeA, nodeB).forEach { pt ->
        drawCircle(color = pal.accentGlow.copy(alpha = 0.25f), radius = nodePulse * 2.1f, center = pt)
        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = nodePulse * 0.65f, center = pt)
    }
    val packetT = slowPhase
    val px1 = (1 - packetT) * (1 - packetT) * nodeA.x + 2 * (1 - packetT) * packetT * cx + packetT * packetT * nodeB.x
    val py1 = (1 - packetT) * (1 - packetT) * nodeA.y + 2 * (1 - packetT) * packetT * (cy - h * 0.36f) + packetT * packetT * nodeB.y
    val t2 = (1f - slowPhase)
    val px2 = (1 - t2) * (1 - t2) * nodeA.x + 2 * (1 - t2) * t2 * cx + t2 * t2 * nodeB.x
    val py2 = (1 - t2) * (1 - t2) * nodeA.y + 2 * (1 - t2) * t2 * (cy + h * 0.36f) + t2 * t2 * nodeB.y
    drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = Offset(px1, py1))
    drawCircle(color = pal.accentGlow, radius = 3.5.dp.toPx(), center = Offset(px2, py2))
}

private fun DrawScope.drawHusbandGoldenVow(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.50f

    // Warm golden ambient halo
    val glow = 0.22f + 0.14f * sin(pulsePhase * 2f * PI).toFloat()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.accentGlow.copy(alpha = glow), pal.highlight.copy(alpha = glow * 0.4f), Color.Transparent),
            center = Offset(cx, cy),
            radius = w * 0.50f
        ),
        radius = w * 0.50f,
        center = Offset(cx, cy)
    )

    // Intertwined rotating golden wedding/vow rings
    val rW = w * 0.28f
    val rH = h * 0.34f
    rotate(degrees = slowPhase * 360f * 0.15f + 16f, pivot = Offset(cx - w * 0.08f, cy)) {
        drawOval(
            color = pal.accentGlow.copy(alpha = 0.58f),
            topLeft = Offset(cx - w * 0.08f - rW, cy - rH),
            size = Size(rW * 2f, rH * 2f),
            style = Stroke(width = 3.2.dp.toPx())
        )
    }
    rotate(degrees = -slowPhase * 360f * 0.15f - 16f, pivot = Offset(cx + w * 0.08f, cy)) {
        drawOval(
            color = pal.highlight.copy(alpha = 0.65f),
            topLeft = Offset(cx + w * 0.08f - rW, cy - rH),
            size = Size(rW * 2f, rH * 2f),
            style = Stroke(width = 2.6.dp.toPx())
        )
    }

    // Floating champagne-gold dust motes
    for (i in 0..15) {
        val p = (slowPhase + i * 0.062f) % 1f
        val mx = w * ((i * 43 + 7) % 94 / 100f)
        val my = h * (1f - p)
        val a = sin(p * PI).toFloat().coerceAtLeast(0f) * 0.85f
    drawCircle(
        color = pal.accentGlow.copy(alpha = a),
        radius = (1.2f + (i % 3) * 0.8f).dp.toPx(),
        center = Offset(mx, my)
    )
    }
}
