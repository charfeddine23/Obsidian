package com.example.ui.components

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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Returns a jewel-toned metallic gradient border brush for luxury Records Directory cards.
 */
fun luxuryRecordCardRimBrush(background: StrikerDossierBackground): Brush {
    val pal = background.palette
    return Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to pal.accentGlow.copy(alpha = 0.88f),
            0.28f to pal.borderColor.copy(alpha = 0.72f),
            0.56f to pal.highlight.copy(alpha = 0.45f),
            0.84f to pal.borderColor.copy(alpha = 0.65f),
            1.00f to pal.accentGlow.copy(alpha = 0.75f)
        )
    )
}

/**
 * Renders a luxury jewel-toned obsidian card backdrop inside a Records Directory card's
 * drawBehind phase (zero per-frame recomposition when driven by a shared hoisted State<Float>).
 */
fun DrawScope.drawStrikerRecordLuxuryCardBackdrop(
    background: StrikerDossierBackground,
    phase: Float,
    seedIndex: Int = 0,
    isGridCard: Boolean = false
) {
    val w = size.width
    val h = size.height
    val pal = background.palette
    val localPhase = (phase + (seedIndex % 7) * 0.14f) % 1f
    val angle = localPhase * 2f * PI.toFloat()

    // 1. Rich diagonal velvet jewel base
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to pal.deepBase,
                0.52f to pal.midTone,
                1.00f to pal.deepBase.copy(alpha = 0.98f)
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )

    // 2. Soft drifting ambient glow bloom
    val glowX = if (isGridCard) w * 0.50f + sin(angle) * w * 0.08f
    else w * 0.84f + cos(angle) * w * 0.06f
    val glowY = if (isGridCard) h * 0.24f + cos(angle) * h * 0.05f
    else h * 0.46f + sin(angle) * h * 0.14f
    val glowRadius = size.maxDimension * (if (isGridCard) 0.62f else 0.48f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                pal.highlight.copy(alpha = 0.42f),
                pal.accentGlow.copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = Offset(glowX, glowY),
            radius = glowRadius
        ),
        radius = glowRadius,
        center = Offset(glowX, glowY)
    )

    // 3. Signature mini-artwork matching the unlocked Striker Dossier theme
    when (background) {
        StrikerDossierBackground.COMPLETE_LEGEND -> drawLuxuryCardLegend(localPhase, angle, pal, isGridCard)
        StrikerDossierBackground.PREGNANT_MAKER -> drawLuxuryCardNebula(localPhase, angle, pal, isGridCard)
        StrikerDossierBackground.ANACONDA -> drawLuxuryCardAnaconda(localPhase, angle, pal)
        StrikerDossierBackground.HUSBAND -> drawLuxuryCardHusband(localPhase, pal, isGridCard)
        StrikerDossierBackground.COBRA -> drawLuxuryCardCobra(localPhase, pal)
        StrikerDossierBackground.NETWORK_HUB -> drawLuxuryCardNetworkHub(localPhase, angle, pal)
        StrikerDossierBackground.SWAP_PARTNER -> drawLuxuryCardSwapPartner(localPhase, angle, pal, isGridCard)
        StrikerDossierBackground.COLLABORATOR -> drawLuxuryCardCollaborator(localPhase, angle, pal)
        StrikerDossierBackground.TRIPLE_STRIKER -> drawLuxuryCardTriple(localPhase, pal, isGridCard)
        StrikerDossierBackground.LAZY_TRIPLE_STRIKER -> drawLuxuryCardLazyTriple(localPhase, angle, pal, isGridCard)
    }

    // 4. Readability scrim keeping white title/metadata razor sharp
    drawRect(
        brush = if (isGridCard) {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to pal.deepBase.copy(alpha = 0.16f),
                    0.50f to pal.deepBase.copy(alpha = 0.28f),
                    1.00f to pal.deepBase.copy(alpha = 0.56f)
                )
            )
        } else {
            Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to pal.deepBase.copy(alpha = 0.48f),
                    0.48f to pal.deepBase.copy(alpha = 0.26f),
                    1.00f to pal.deepBase.copy(alpha = 0.12f)
                )
            )
        }
    )

    // 5. Slow diagonal satin specular shimmer gliding across the card face
    val sweepCenter = (localPhase * 1.8f - 0.4f) * w
    val bandW = w * 0.24f
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                pal.accentGlow.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.12f),
                pal.accentGlow.copy(alpha = 0.06f),
                Color.Transparent
            ),
            start = Offset(sweepCenter - bandW, 0f),
            end = Offset(sweepCenter + bandW, h)
        )
    )
}

private fun DrawScope.drawLuxuryCardLegend(
    phase: Float,
    angle: Float,
    pal: StrikerBackgroundPalette,
    isGrid: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = if (isGrid) w * 0.50f else w * 0.85f
    val cy = if (isGrid) h * 0.28f else h * 0.50f
    val r = h * (if (isGrid) 0.26f else 0.42f)

    // Rotating golden rays
    for (i in 0..7) {
        val theta = angle * 0.3f + i * (PI.toFloat() / 4f)
        drawLine(
            color = pal.accentGlow.copy(alpha = 0.24f),
            start = Offset(cx, cy),
            end = Offset(cx + cos(theta) * r * 2.1f, cy + sin(theta) * r * 2.1f),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Layered rotating sovereign diamond prism
    rotate(degrees = phase * 180f, pivot = Offset(cx, cy)) {
        val d = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        drawPath(d, color = pal.accentGlow.copy(alpha = 0.48f), style = Stroke(width = 1.5.dp.toPx()))
    }
    rotate(degrees = -phase * 120f + 45f, pivot = Offset(cx, cy)) {
        val innerR = r * 0.68f
        val d = Path().apply {
            moveTo(cx, cy - innerR)
            lineTo(cx + innerR, cy)
            lineTo(cx, cy + innerR)
            lineTo(cx - innerR, cy)
            close()
        }
        drawPath(d, color = pal.highlight.copy(alpha = 0.52f), style = Stroke(width = 1.1.dp.toPx()))
    }

    // Champagne dust sparkles
    for (i in 0..8) {
        val sx = w * ((i * 29 + 7) % 95 / 100f)
        val sy = h * ((i * 43 + 13) % 90 / 100f)
        val tw = 0.25f + 0.65f * abs(sin(angle + i * 0.9f))
        drawCircle(color = pal.accentGlow.copy(alpha = tw * 0.72f), radius = (1.1f + (i % 2) * 0.7f).dp.toPx(), center = Offset(sx, sy))
    }
}

private fun DrawScope.drawLuxuryCardNebula(
    phase: Float,
    angle: Float,
    pal: StrikerBackgroundPalette,
    isGrid: Boolean
) {
    val w = size.width
    val h = size.height
    val ribbon = Path()
    for (i in 0..20) {
        val t = i / 20f
        val x = t * w
        val baseY = if (isGrid) h * 0.34f else h * 0.56f
        val y = baseY + sin(t * 2.3f * PI + angle).toFloat() * h * 0.20f
        if (i == 0) ribbon.moveTo(x, y) else ribbon.lineTo(x, y)
    }
    drawPath(
        path = ribbon,
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, pal.accentGlow.copy(alpha = 0.38f), pal.highlight.copy(alpha = 0.56f), Color.Transparent)
        ),
        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
    )
    for (i in 0..9) {
        val bx = w * ((i * 31 + 11) % 94 / 100f)
        val by = h * (((i * 23 + 17) % 88) / 100f)
        val tw = 0.3f + 0.7f * abs(sin(angle + i * 1.1f))
        val c = if (i % 2 == 0) pal.accentGlow else Color.White
        drawCircle(color = c.copy(alpha = tw * 0.58f), radius = (1.3f + (i % 3) * 0.8f).dp.toPx(), center = Offset(bx, by))
    }
}

private fun DrawScope.drawLuxuryCardAnaconda(
    phase: Float,
    angle: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val path = Path()
    val amp = h * 0.24f
    for (i in 0..24) {
        val t = i / 24f
        val x = t * w
        val y = h * 0.52f + sin(t * 2.4f * PI + angle).toFloat() * amp
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, color = pal.highlight.copy(alpha = 0.34f), style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, color = pal.accentGlow.copy(alpha = 0.22f), style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round))
    for (s in 1..4) {
        val t = ((s / 5f) + phase * 0.25f) % 1f
        val x = t * w
        val y = h * 0.52f + sin(t * 2.4f * PI + angle).toFloat() * amp
        drawOval(
            color = pal.accentGlow.copy(alpha = 0.44f),
            topLeft = Offset(x - 6.dp.toPx(), y - 3.5.dp.toPx()),
            size = Size(12.dp.toPx(), 7.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

private fun DrawScope.drawLuxuryCardHusband(
    phase: Float,
    pal: StrikerBackgroundPalette,
    isGrid: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = if (isGrid) w * 0.50f else w * 0.84f
    val cy = if (isGrid) h * 0.30f else h * 0.50f
    val rW = h * 0.42f
    val rH = h * 0.34f
    rotate(degrees = phase * 36f + 16f, pivot = Offset(cx - rW * 0.35f, cy)) {
        drawOval(
            color = pal.accentGlow.copy(alpha = 0.46f),
            topLeft = Offset(cx - rW * 1.35f, cy - rH),
            size = Size(rW * 2f, rH * 2f),
            style = Stroke(width = 2.dp.toPx())
        )
    }
    rotate(degrees = -phase * 36f - 16f, pivot = Offset(cx + rW * 0.35f, cy)) {
        drawOval(
            color = pal.highlight.copy(alpha = 0.52f),
            topLeft = Offset(cx - rW * 0.65f, cy - rH),
            size = Size(rW * 2f, rH * 2f),
            style = Stroke(width = 1.6.dp.toPx())
        )
    }
    for (i in 0..7) {
        val mx = w * ((i * 37 + 9) % 94 / 100f)
        val my = h * (1f - ((phase + i * 0.13f) % 1f))
        drawCircle(color = pal.accentGlow.copy(alpha = 0.48f), radius = 1.3.dp.toPx(), center = Offset(mx, my))
    }
}

private fun DrawScope.drawLuxuryCardCobra(
    phase: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val cellW = 20.dp.toPx()
    val cellH = 16.dp.toPx()
    val rows = (h / cellH).toInt() + 1
    val cols = (w / cellW).toInt() + 1
    val sweepX = phase * w * 1.4f - w * 0.2f
    for (row in 0..rows) {
        val xOff = if (row % 2 == 0) 0f else cellW / 2f
        for (col in 0..cols) {
            val cx = col * cellW + xOff
            val cy = row * cellH
            val sheen = (1f - abs(cx - sweepX) / (w * 0.26f)).coerceIn(0f, 1f)
            val a = 0.08f + sheen * 0.34f
            val path = Path().apply {
                moveTo(cx, cy - cellH * 0.44f)
                lineTo(cx + cellW * 0.44f, cy)
                lineTo(cx, cy + cellH * 0.44f)
                lineTo(cx - cellW * 0.44f, cy)
                close()
            }
            drawPath(
                path = path,
                color = (if (sheen > 0.35f) pal.accentGlow else pal.highlight).copy(alpha = a),
                style = Stroke(width = 0.85.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawLuxuryCardNetworkHub(
    phase: Float,
    angle: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val hub = Offset(w * 0.80f, h * 0.50f)
    val peers = listOf(
        Offset(w * 0.62f, h * 0.22f + sin(angle) * 4f),
        Offset(w * 0.92f, h * 0.24f - cos(angle) * 4f),
        Offset(w * 0.68f, h * 0.78f + cos(angle) * 3f),
        Offset(w * 0.94f, h * 0.76f - sin(angle) * 3f),
        Offset(w * 0.44f, h * 0.32f + sin(angle * 0.8f) * 4f)
    )
    peers.forEachIndexed { idx, pt ->
        drawLine(
            color = pal.accentGlow.copy(alpha = 0.26f),
            start = hub,
            end = pt,
            strokeWidth = 1.dp.toPx()
        )
        val ptT = (phase + idx * 0.2f) % 1f
        drawCircle(
            color = Color.White.copy(alpha = 0.78f),
            radius = 1.8.dp.toPx(),
            center = Offset(hub.x + (pt.x - hub.x) * ptT, hub.y + (pt.y - hub.y) * ptT)
        )
        drawCircle(color = pal.accentGlow.copy(alpha = 0.80f), radius = 2.6.dp.toPx(), center = pt)
    }
    drawCircle(color = pal.highlight.copy(alpha = 0.34f), radius = 12.dp.toPx(), center = hub)
    drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 3.2.dp.toPx(), center = hub)
}

private fun DrawScope.drawLuxuryCardSwapPartner(
    phase: Float,
    angle: Float,
    pal: StrikerBackgroundPalette,
    isGrid: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = if (isGrid) w * 0.50f else w * 0.84f
    val cy = if (isGrid) h * 0.30f else h * 0.50f
    val r = h * (if (isGrid) 0.26f else 0.40f)
    val spin = phase * 360f
    drawArc(
        color = pal.highlight.copy(alpha = 0.55f),
        startAngle = spin,
        sweepAngle = 115f,
        useCenter = false,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )
    drawArc(
        color = pal.accentGlow.copy(alpha = 0.55f),
        startAngle = spin + 180f,
        sweepAngle = 115f,
        useCenter = false,
        topLeft = Offset(cx - r, cy - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )
    val ox = sin(angle) * r * 0.72f
    val oy = sin(angle * 2f) * r * 0.42f
    drawCircle(color = Color.White.copy(alpha = 0.88f), radius = 2.5.dp.toPx(), center = Offset(cx + ox, cy + oy))
    drawCircle(color = pal.accentGlow.copy(alpha = 0.88f), radius = 2.5.dp.toPx(), center = Offset(cx - ox, cy - oy))
}

private fun DrawScope.drawLuxuryCardCollaborator(
    phase: Float,
    angle: Float,
    pal: StrikerBackgroundPalette
) {
    val w = size.width
    val h = size.height
    val a = Offset(w * 0.50f, h * 0.50f + sin(angle) * h * 0.14f)
    val b = Offset(w * 0.92f, h * 0.50f - sin(angle) * h * 0.14f)
    val midX = (a.x + b.x) / 2f
    val topArc = Path().apply {
        moveTo(a.x, a.y)
        quadraticTo(midX, h * 0.10f, b.x, b.y)
    }
    val botArc = Path().apply {
        moveTo(a.x, a.y)
        quadraticTo(midX, h * 0.90f, b.x, b.y)
    }
    drawPath(topArc, color = pal.accentGlow.copy(alpha = 0.44f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
    drawPath(botArc, color = pal.highlight.copy(alpha = 0.52f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
    val t = phase
    val px = (1 - t) * (1 - t) * a.x + 2 * (1 - t) * t * midX + t * t * b.x
    val py = (1 - t) * (1 - t) * a.y + 2 * (1 - t) * t * h * 0.10f + t * t * b.y
    drawCircle(color = Color.White.copy(alpha = 0.88f), radius = 2.5.dp.toPx(), center = Offset(px, py))
    drawCircle(color = pal.accentGlow, radius = 3.dp.toPx(), center = a)
    drawCircle(color = Color.White, radius = 3.dp.toPx(), center = b)
}

private fun DrawScope.drawLuxuryCardTriple(
    phase: Float,
    pal: StrikerBackgroundPalette,
    isGrid: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = if (isGrid) w * 0.50f else w * 0.84f
    val cy = h * 0.50f
    for (i in 0..2) {
        val p = (phase + i / 3f) % 1f
        drawCircle(
            color = (if (i % 2 == 0) pal.highlight else pal.accentGlow).copy(alpha = (1f - p) * 0.36f),
            radius = h * (0.18f + p * 0.72f),
            center = Offset(cx, cy),
            style = Stroke(width = 1.4.dp.toPx())
        )
    }
    val bx = if (isGrid) w * 0.78f else w * 0.74f
    val bolt = Path().apply {
        moveTo(bx, 0f)
        lineTo(bx + 8.dp.toPx(), h * 0.36f)
        lineTo(bx - 3.dp.toPx(), h * 0.60f)
        lineTo(bx + 6.dp.toPx(), h)
    }
    drawPath(bolt, color = pal.accentGlow.copy(alpha = 0.42f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawLuxuryCardLazyTriple(
    phase: Float,
    angle: Float,
    pal: StrikerBackgroundPalette,
    isGrid: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = if (isGrid) w * 0.50f else w * 0.85f
    val cy = if (isGrid) h * 0.30f else h * 0.50f
    for (i in 0..1) {
        val r = h * (0.28f + i * 0.16f)
        drawArc(
            color = pal.accentGlow.copy(alpha = 0.32f - i * 0.08f),
            startAngle = phase * 360f + i * 140f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        )
    }
    for (i in 0..6) {
        val ex = w * ((i * 29 + 11) % 94 / 100f) + sin(angle + i) * 4f
        val ey = h * (1f - ((phase + i * 0.14f) % 1f))
        drawCircle(color = pal.accentGlow.copy(alpha = 0.48f), radius = 1.5.dp.toPx(), center = Offset(ex, ey))
    }
}
