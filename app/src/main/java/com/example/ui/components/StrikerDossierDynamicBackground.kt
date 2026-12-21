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
    val phase by transition.animateFloat(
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
    val slowPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_slow"
    )
    val pulsePhase by transition.animateFloat(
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

private fun DrawScope.drawPregnantMakerNebula(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val angle = slowPhase * 2f * PI.toFloat()

    // Sweeping imperial magenta & champagne aurora ribbons
    for (i in 0..2) {
        val rx = w * (0.20f + i * 0.30f) + cos(angle + i * 2.1f) * w * 0.12f
        val ry = h * (0.34f + (i % 2) * 0.32f) + sin(angle + i * 1.5f) * h * 0.12f
        val color = when (i) {
            0 -> pal.highlight
            1 -> pal.accentGlow
            else -> Color(0xFFEC4899)
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.38f), Color.Transparent),
                center = Offset(rx, ry),
                radius = w * 0.44f
            ),
            radius = w * 0.44f,
            center = Offset(rx, ry)
        )
    }

    // Silk ribbon wave
    val ribbon = Path()
    for (i in 0..32) {
        val t = i / 32f
        val x = t * w
        val y = h * 0.50f + sin(t * 2.5f * PI + angle).toFloat() * h * 0.18f
        if (i == 0) ribbon.moveTo(x, y) else ribbon.lineTo(x, y)
    }
    drawPath(
        path = ribbon,
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, pal.accentGlow.copy(alpha = 0.55f), pal.highlight.copy(alpha = 0.65f), Color.Transparent)
        ),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
    )

    // Radiant starlight & bokeh orbs
    for (i in 0..17) {
        val sp = (slowPhase + i * 0.055f) % 1f
        val bx = w * ((i * 31 + 13) % 96 / 100f) + sin(angle + i) * 8f
        val by = h * (1f - sp)
        val tw = (0.3f + 0.7f * kotlin.math.abs(sin(pulsePhase * 2f * PI + i))).toFloat()
        val r = (1.8f + (i % 4) * 1.1f).dp.toPx()
        val starColor = if (i % 2 == 0) pal.accentGlow else Color.White
        drawCircle(color = starColor.copy(alpha = tw * 0.85f), radius = r, center = Offset(bx, by))
    }
}

private fun DrawScope.drawCompleteLegendPrism(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.50f
    val angle = slowPhase * 2f * PI.toFloat()

    // Sovereign golden core sunburst
    val haloPulse = 0.28f + 0.16f * sin(pulsePhase * 2f * PI).toFloat()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.accentGlow.copy(alpha = haloPulse), pal.highlight.copy(alpha = haloPulse * 0.55f), Color.Transparent),
            center = Offset(cx, cy),
            radius = w * 0.56f
        ),
        radius = w * 0.56f,
        center = Offset(cx, cy)
    )

    // Rotating golden crown rays
    val rayCount = 12
    for (i in 0 until rayCount) {
        val theta = angle * 0.35f + (i.toFloat() / rayCount) * 2f * PI.toFloat()
        val endX = cx + cos(theta) * w * 0.62f
        val endY = cy + sin(theta) * w * 0.62f
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(pal.accentGlow.copy(alpha = 0.42f), Color.Transparent),
                start = Offset(cx, cy),
                end = Offset(endX, endY)
            ),
            start = Offset(cx, cy),
            end = Offset(endX, endY),
            strokeWidth = (if (i % 2 == 0) 2.4f else 1.2f).dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Layered rotating diamond prism facets
    listOf(0.24f to 1.0f, 0.36f to -0.65f).forEachIndexed { idx, (frac, speed) ->
        val r = h * frac
        rotate(degrees = slowPhase * 360f * 0.18f * speed + idx * 45f, pivot = Offset(cx, cy)) {
            val diamond = Path().apply {
                moveTo(cx, cy - r * 1.15f)
                lineTo(cx + r * 1.15f, cy)
                lineTo(cx, cy + r * 1.15f)
                lineTo(cx - r * 1.15f, cy)
                close()
            }
            drawPath(
                path = diamond,
                color = if (idx == 0) pal.accentGlow.copy(alpha = 0.55f) else pal.highlight.copy(alpha = 0.42f),
                style = Stroke(width = if (idx == 0) 2.2.dp.toPx() else 1.4.dp.toPx())
            )
        }
    }

    // Sovereign shimmer dust
    for (i in 0..19) {
        val p = (slowPhase + i * 0.05f) % 1f
        val sx = w * ((i * 37 + 11) % 94 / 100f) + cos(angle + i) * 6f
        val sy = h * (1f - p)
        val tw = (0.3f + 0.7f * kotlin.math.abs(sin(pulsePhase * 2f * PI + i * 0.8f))).toFloat()
        val c = if (i % 3 == 0) Color.White else pal.accentGlow
        drawCircle(color = c.copy(alpha = tw * 0.9f), radius = (1.5f + (i % 3) * 0.9f).dp.toPx(), center = Offset(sx, sy))
    }
}

private fun DrawScope.drawNetworkHubConstellation(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.52f
    val angle = slowPhase * 2f * PI.toFloat()

    // Orbital constellation nodes anchored around the central hub
    val nodes = listOf(
        Offset(w * 0.14f + sin(angle) * 8f, h * 0.24f + cos(angle * 0.9f) * 6f),
        Offset(w * 0.34f + cos(angle * 1.1f) * 6f, h * 0.78f + sin(angle) * 6f),
        Offset(w * 0.78f + sin(angle * 0.8f) * 8f, h * 0.22f - cos(angle) * 6f),
        Offset(w * 0.88f - cos(angle) * 7f, h * 0.74f + sin(angle * 1.2f) * 5f),
        Offset(w * 0.16f + cos(angle * 0.7f) * 6f, h * 0.68f - sin(angle) * 5f),
        Offset(w * 0.62f + sin(angle) * 6f, h * 0.18f + cos(angle) * 5f)
    )
    val hub = Offset(cx, cy)

    // Soft central violet nebula glow
    val hubGlow = 0.22f + 0.14f * sin(pulsePhase * 2f * PI).toFloat()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.highlight.copy(alpha = hubGlow), pal.accentGlow.copy(alpha = hubGlow * 0.35f), Color.Transparent),
            center = hub,
            radius = w * 0.44f
        ),
        radius = w * 0.44f,
        center = hub
    )

    // Mesh edges between peers
    val peerPairs = listOf(0 to 4, 0 to 5, 2 to 5, 2 to 3, 1 to 4, 1 to 3)
    peerPairs.forEach { (a, b) ->
        drawLine(
            color = pal.accentGlow.copy(alpha = 0.18f),
            start = nodes[a],
            end = nodes[b],
            strokeWidth = 1.dp.toPx()
        )
    }

    // Active hub spokes + traveling signal packets
    nodes.forEachIndexed { idx, pt ->
        drawLine(
            color = pal.accentGlow.copy(alpha = 0.34f),
            start = hub,
            end = pt,
            strokeWidth = 1.6.dp.toPx()
        )
        val packetT = (slowPhase + idx * 0.16f) % 1f
        val px = hub.x + (pt.x - hub.x) * packetT
        val py = hub.y + (pt.y - hub.y) * packetT
        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 2.6.dp.toPx(), center = Offset(px, py))

        // Peer node ring
        drawCircle(color = pal.highlight.copy(alpha = 0.42f), radius = 7.dp.toPx(), center = pt)
        drawCircle(color = pal.accentGlow, radius = 3.2.dp.toPx(), center = pt)
    }

    // Pulsing concentric signal wave around the central hub
    val waveR = w * (0.06f + pulsePhase * 0.28f)
    drawCircle(
        color = pal.accentGlow.copy(alpha = (1f - pulsePhase) * 0.45f),
        radius = waveR,
        center = hub,
        style = Stroke(width = 1.8.dp.toPx())
    )
    drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 4.5.dp.toPx(), center = hub)
}

private fun DrawScope.drawSwapPartnerMirrorArcs(
    slowPhase: Float,
    pulsePhase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.52f
    val phase = slowPhase * 2f * PI.toFloat()

    // Dual opposing ambient aura pools (cyan left, magenta right)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.highlight.copy(alpha = 0.30f), Color.Transparent),
            center = Offset(w * 0.26f, cy),
            radius = w * 0.42f
        ),
        radius = w * 0.42f,
        center = Offset(w * 0.26f, cy)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.accentGlow.copy(alpha = 0.28f), Color.Transparent),
            center = Offset(w * 0.74f, cy),
            radius = w * 0.42f
        ),
        radius = w * 0.42f,
        center = Offset(w * 0.74f, cy)
    )

    // Counter-rotating opposing vortex arcs
    for (ring in 0..2) {
        val r = h * (0.28f + ring * 0.14f)
        val spin = slowPhase * 360f * (if (ring % 2 == 0) 1f else -1f)
        drawArc(
            color = pal.highlight.copy(alpha = 0.56f - ring * 0.12f),
            startAngle = spin + ring * 40f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = pal.accentGlow.copy(alpha = 0.56f - ring * 0.12f),
            startAngle = spin + 180f + ring * 40f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Symmetrical swapping light beads orbiting along infinity curve
    val dx = w * 0.28f
    val dy = h * 0.24f
    val ax = cx + sin(phase) * dx
    val ay = cy + sin(phase * 2f) * dy
    val bx = cx - sin(phase) * dx
    val by = cy - sin(phase * 2f) * dy
    val beadGlow = 7.dp.toPx() + 2.5.dp.toPx() * sin(pulsePhase * 2f * PI).toFloat()
    drawCircle(color = pal.highlight.copy(alpha = 0.35f), radius = beadGlow * 1.9f, center = Offset(ax, ay))
    drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = Offset(ax, ay))
    drawCircle(color = pal.accentGlow.copy(alpha = 0.35f), radius = beadGlow * 1.9f, center = Offset(bx, by))
    drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = Offset(bx, by))
}
