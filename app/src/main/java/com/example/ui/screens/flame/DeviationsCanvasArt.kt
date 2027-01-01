package com.example.ui.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.NeonCyan
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws Cyber-Grid and ambient background lighting
 */
fun DrawScope.drawCyberGrid(width: Float, height: Float, isDarkTrack: Boolean, pulse: Float) {
    val gridColor = if (isDarkTrack) Color(0x18EF4444) else Color(0x1438BDF8)
    val horizonY = height * 0.85f

    // Horizontal grid lines
    var y = horizonY
    var step = 8f
    while (y < height) {
        drawLine(
            color = gridColor,
            start = Offset(0f, y),
            end = Offset(width, y),
            strokeWidth = 1f
        )
        y += step
        step *= 1.35f
    }

    // Perspective lines
    val vanishingX = width / 2f
    val vanishingY = horizonY - 40f
    val lineCount = 9
    for (i in 0..lineCount) {
        val bottomX = (width / lineCount) * i
        drawLine(
            color = gridColor,
            start = Offset(vanishingX, vanishingY),
            end = Offset(bottomX, height),
            strokeWidth = 1f
        )
    }

    // Dynamic ambient glow sphere
    val glowColor = if (isDarkTrack) Color(0x35EF4444) else Color(0x2838BDF8)
    val glowRadius = width * 0.55f * pulse
    if (glowRadius >= 1f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor, Color.Transparent),
                center = Offset(width / 2f, height / 2f),
                radius = glowRadius
            ),
            radius = glowRadius
        )
    }
}

/**
 * Draws the Menacing Cyber-Shadow Entity (Score 0 to 1000):
 * - Bio-mechanical demonic claws reaching from flanks and wrapping tightly around DNA rungs
 * - Menacing horned silhouette with glowing red eyes and cybernetic wings
 * - Glitch lines & chromatic distortion as grip approaches 1.0 (Baphomet at 0)
 */
fun DrawScope.drawCyberShadowClawsAndDemon(
    grip: Float, // 0.0 at 1000 to 1.0 at 0
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    pulse: Float,
    glitch: Float
) {
    val scale = 0.65f + grip * 0.55f
    val entityAlpha = (0.25f + grip * 0.72f).coerceIn(0.15f, 0.98f)

    // Dark void background core
    val voidRadius = width * (0.60f * scale * pulse)
    if (voidRadius >= 1f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x99450A0A).copy(alpha = entityAlpha * 0.65f),
                    Color(0x66180505).copy(alpha = entityAlpha * 0.45f),
                    Color.Transparent
                ),
                center = Offset(centerX, centerY - 20f),
                radius = voidRadius
            ),
            radius = voidRadius
        )
    }

    // Menacing Demonic Wings
    val wingSpan = width * (0.42f + grip * 0.22f)
    val wingHeight = height * (0.35f + grip * 0.15f)

    val leftWing = Path().apply {
        moveTo(centerX - 10f, centerY - 40f)
        cubicTo(
            centerX - wingSpan * 0.5f, centerY - wingHeight * 0.8f,
            centerX - wingSpan, centerY - wingHeight * 0.4f,
            centerX - wingSpan * 0.95f, centerY + 20f
        )
        cubicTo(
            centerX - wingSpan * 0.6f, centerY + 80f,
            centerX - 40f, centerY + 20f,
            centerX - 10f, centerY - 20f
        )
        close()
    }

    val rightWing = Path().apply {
        moveTo(centerX + 10f, centerY - 40f)
        cubicTo(
            centerX + wingSpan * 0.5f, centerY - wingHeight * 0.8f,
            centerX + wingSpan, centerY - wingHeight * 0.4f,
            centerX + wingSpan * 0.95f, centerY + 20f
        )
        cubicTo(
            centerX + wingSpan * 0.6f, centerY + 80f,
            centerX + 40f, centerY + 20f,
            centerX + 10f, centerY - 20f
        )
        close()
    }

    drawPath(leftWing, color = Color(0x331E050B).copy(alpha = entityAlpha))
    drawPath(leftWing, color = Color(0xFFEF4444).copy(alpha = entityAlpha * 0.7f), style = Stroke(width = 2.2f * scale))
    drawPath(rightWing, color = Color(0x331E050B).copy(alpha = entityAlpha))
    drawPath(rightWing, color = Color(0xFFEF4444).copy(alpha = entityAlpha * 0.7f), style = Stroke(width = 2.2f * scale))

    // Horned Demonic Head (Baphomet Silhouette)
    val headPath = Path().apply {
        moveTo(centerX - 35f * scale, centerY - 65f * scale)
        cubicTo(
            centerX - 75f * scale, centerY - 120f * scale,
            centerX - 65f * scale, centerY - 170f * scale,
            centerX - 20f * scale, centerY - 135f * scale
        )
        lineTo(centerX, centerY - 95f * scale)
        lineTo(centerX + 20f * scale, centerY - 135f * scale)
        cubicTo(
            centerX + 65f * scale, centerY - 170f * scale,
            centerX + 75f * scale, centerY - 120f * scale,
            centerX + 35f * scale, centerY - 65f * scale
        )
        lineTo(centerX + 18f * scale, centerY - 30f * scale)
        lineTo(centerX, centerY - 18f * scale)
        lineTo(centerX - 18f * scale, centerY - 30f * scale)
        close()
    }

    drawPath(headPath, color = Color(0xFF140306).copy(alpha = entityAlpha))
    drawPath(headPath, color = Color(0xFFEF4444).copy(alpha = entityAlpha * 0.9f), style = Stroke(width = 2.5f * scale))

    // Forehead Runic Pentagram Node
    drawCircle(
        color = Color(0xFFEF4444).copy(alpha = entityAlpha),
        radius = 4f * scale * pulse,
        center = Offset(centerX, centerY - 80f * scale)
    )

    // Piercing Crimson Eyes with Laser Trails
    val eyeY = centerY - 60f * scale
    val eyeGlowRadius = 5.5f * scale * pulse
    drawCircle(color = Color(0xFFFF0055), radius = eyeGlowRadius, center = Offset(centerX - 15f * scale, eyeY))
    drawCircle(color = Color.White, radius = eyeGlowRadius * 0.45f, center = Offset(centerX - 15f * scale, eyeY))
    drawCircle(color = Color(0xFFFF0055), radius = eyeGlowRadius, center = Offset(centerX + 15f * scale, eyeY))
    drawCircle(color = Color.White, radius = eyeGlowRadius * 0.45f, center = Offset(centerX + 15f * scale, eyeY))

    // BIOMECHANICAL CLAWS WRAPPING TIGHTLY AROUND THE DNA
    val clawReach = grip * (width * 0.42f)
    if (grip > 0.08f) {
        val clawCenterY = centerY + 15f
        // Left Robotic Arm & Claws reaching inward
        val leftArmStart = Offset(centerX - width * 0.48f, clawCenterY - 30f)
        val leftJoint = Offset(centerX - width * 0.48f + clawReach * 0.6f, clawCenterY - 15f)
        val leftPalm = Offset(centerX - width * 0.48f + clawReach, clawCenterY)

        // Draw arm segments
        drawLine(color = Color(0xFFEF4444).copy(alpha = entityAlpha), start = leftArmStart, end = leftJoint, strokeWidth = 5f * scale, cap = StrokeCap.Round)
        drawLine(color = Color(0xFFEF4444).copy(alpha = entityAlpha), start = leftJoint, end = leftPalm, strokeWidth = 4f * scale, cap = StrokeCap.Round)
        drawCircle(color = Color.White, radius = 3.5f * scale, center = leftJoint)

        // 3 curved talons gripping the DNA
        for (f in -1..1) {
            val talonTip = Offset(leftPalm.x + 24f * grip, leftPalm.y + f * 14f * scale + sin(pulse) * 4f)
            val talonPath = Path().apply {
                moveTo(leftPalm.x, leftPalm.y + f * 8f)
                cubicTo(leftPalm.x + 12f, leftPalm.y + f * 16f, leftPalm.x + 20f, leftPalm.y + f * 12f, talonTip.x, talonTip.y)
            }
            drawPath(talonPath, color = Color(0xFFEF4444).copy(alpha = entityAlpha), style = Stroke(width = 3f * scale, cap = StrokeCap.Round))
            // Electric clench sparks when tightly gripping
            if (grip > 0.75f) {
                drawCircle(color = Color.White, radius = 2.5f * pulse, center = talonTip)
            }
        }

        // Right Robotic Arm & Claws reaching inward
        val rightArmStart = Offset(centerX + width * 0.48f, clawCenterY + 30f)
        val rightJoint = Offset(centerX + width * 0.48f - clawReach * 0.6f, clawCenterY + 15f)
        val rightPalm = Offset(centerX + width * 0.48f - clawReach, clawCenterY)

        drawLine(color = Color(0xFFEF4444).copy(alpha = entityAlpha), start = rightArmStart, end = rightJoint, strokeWidth = 5f * scale, cap = StrokeCap.Round)
        drawLine(color = Color(0xFFEF4444).copy(alpha = entityAlpha), start = rightJoint, end = rightPalm, strokeWidth = 4f * scale, cap = StrokeCap.Round)
        drawCircle(color = Color.White, radius = 3.5f * scale, center = rightJoint)

        for (f in -1..1) {
            val talonTip = Offset(rightPalm.x - 24f * grip, rightPalm.y + f * 14f * scale - sin(pulse) * 4f)
            val talonPath = Path().apply {
                moveTo(rightPalm.x, rightPalm.y + f * 8f)
                cubicTo(rightPalm.x - 12f, rightPalm.y + f * 16f, rightPalm.x - 20f, rightPalm.y + f * 12f, talonTip.x, talonTip.y)
            }
            drawPath(talonPath, color = Color(0xFFEF4444).copy(alpha = entityAlpha), style = Stroke(width = 3f * scale, cap = StrokeCap.Round))
            if (grip > 0.75f) {
                drawCircle(color = Color.White, radius = 2.5f * pulse, center = talonTip)
            }
        }
    }

    // Glitch Scanlines & Distortion at High Grip
    if (grip > 0.65f) {
        val glitchOffset = sin(glitch * PI.toFloat() * 6f) * 12f
        drawLine(
            color = Color(0xFFFF0055).copy(alpha = 0.4f),
            start = Offset(centerX - width * 0.35f + glitchOffset, centerY - 40f),
            end = Offset(centerX + width * 0.35f + glitchOffset, centerY - 40f),
            strokeWidth = 2f
        )
        drawLine(
            color = Color(0xFF38BDF8).copy(alpha = 0.3f),
            start = Offset(centerX - width * 0.4f - glitchOffset, centerY + 30f),
            end = Offset(centerX + width * 0.4f - glitchOffset, centerY + 30f),
            strokeWidth = 1.5f
        )
    }
}

/**
 * Draws the Majestic Cyber-Angel Entity (Score 1001 to 10000):
 * - Multi-layered ethereal luminous wings
 * - Sacred geometric halo rings
 * - Celestial hands touching DNA at score 10,000 (Gabriel)
 */
fun DrawScope.drawCyberAngelEntity(
    approach: Float, // 0.0 at 1001 to 1.0 at 10000
    isPureWhite: Boolean,
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    pulse: Float
) {
    val scale = 0.70f + approach * 0.45f
    val angelAlpha = (0.30f + approach * 0.68f).coerceIn(0.2f, 0.98f)

    val primaryAngelColor = if (isPureWhite) Color.White else Color(0xFF38BDF8)
    val haloColor = if (isPureWhite) Color(0xFFFFFFFF) else Color(0xFFFCD34D) // Gold or Diamond White

    // Celestial Starlight Radial Aura
    val auraRadius = width * (0.65f * scale * pulse)
    if (auraRadius >= 1f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryAngelColor.copy(alpha = angelAlpha * 0.50f),
                    haloColor.copy(alpha = angelAlpha * 0.25f),
                    Color.Transparent
                ),
                center = Offset(centerX, centerY - 50f),
                radius = auraRadius
            ),
            radius = auraRadius
        )
    }

    // Sacred Concentric Geometric Halo Rings
    drawCircle(
        color = haloColor.copy(alpha = angelAlpha * 0.85f),
        radius = 42f * scale * pulse,
        center = Offset(centerX, centerY - 105f * scale),
        style = Stroke(width = 2.4f)
    )
    drawCircle(
        color = primaryAngelColor.copy(alpha = angelAlpha * 0.55f),
        radius = 52f * scale * pulse,
        center = Offset(centerX, centerY - 105f * scale),
        style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
    )

    // Multi-Layered Luminous Archangel Wings
    val wingSpan = width * (0.42f + approach * 0.18f)
    val wingHeight = height * (0.40f + approach * 0.15f)

    val leftWingOuter = Path().apply {
        moveTo(centerX, centerY - 65f * scale)
        cubicTo(
            centerX - wingSpan * 0.55f, centerY - wingHeight * 0.85f,
            centerX - wingSpan, centerY - wingHeight * 0.45f,
            centerX - wingSpan * 0.85f, centerY + 10f
        )
        cubicTo(
            centerX - wingSpan * 0.5f, centerY + 50f * scale,
            centerX - 25f * scale, centerY - 20f * scale,
            centerX, centerY - 35f * scale
        )
        close()
    }

    val rightWingOuter = Path().apply {
        moveTo(centerX, centerY - 65f * scale)
        cubicTo(
            centerX + wingSpan * 0.55f, centerY - wingHeight * 0.85f,
            centerX + wingSpan, centerY - wingHeight * 0.45f,
            centerX + wingSpan * 0.85f, centerY + 10f
        )
        cubicTo(
            centerX + wingSpan * 0.5f, centerY + 50f * scale,
            centerX + 25f * scale, centerY - 20f * scale,
            centerX, centerY - 35f * scale
        )
        close()
    }

    drawPath(leftWingOuter, color = primaryAngelColor.copy(alpha = angelAlpha * 0.30f))
    drawPath(leftWingOuter, color = haloColor.copy(alpha = angelAlpha * 0.85f), style = Stroke(width = 2.2f))
    drawPath(rightWingOuter, color = primaryAngelColor.copy(alpha = angelAlpha * 0.30f))
    drawPath(rightWingOuter, color = haloColor.copy(alpha = angelAlpha * 0.85f), style = Stroke(width = 2.2f))

    // Celestial Hands Touching DNA at 10000
    if (approach > 0.82f) {
        val touchReach = ((approach - 0.82f) / 0.18f).coerceIn(0f, 1f)
        val handY = centerY + 25f * scale

        // Pure white divine plasma bursts
        drawCircle(color = Color.White.copy(alpha = touchReach), radius = 8f * pulse, center = Offset(centerX - 42f * (1f - touchReach * 0.25f), handY))
        drawCircle(color = Color.White.copy(alpha = touchReach), radius = 8f * pulse, center = Offset(centerX + 42f * (1f - touchReach * 0.25f), handY))

        // Lightning arc connecting hands to DNA
        drawLine(
            color = Color.White.copy(alpha = touchReach * 0.9f),
            start = Offset(centerX - 35f, handY),
            end = Offset(centerX + 35f, handY),
            strokeWidth = 3f * touchReach,
            cap = StrokeCap.Round
        )
    }
}

/**
 * 3D Volumetric Neon DNA Structure Rendered via Multi-Pass Bloom & Internal Particle System:
 * - 28 Rungs with 3D Z-sorting
 * - Continuous connected volumetric neon tubes for Strand A & Strand B
 * - Internal flowing energy dots (particle system)
 * - Hydrogen bond orbital particle rings in central rungs
 * - Pure white diamond lightning transformation at score 10,000
 */
fun DrawScope.drawVolumetricNeonDnaStructure(
    rotationAngle: Float,
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    isPureWhite: Boolean,
    isShadowGripped: Boolean,
    isDarkTrack: Boolean,
    haloPulse: Float,
    particlePhase: Float,
    gripProgress: Float,
    glitchPhase: Float
) {
    val rungsCount = 28
    val radiusX = width * 0.27f
    val dnaHeight = height * 0.84f
    val topY = centerY - dnaHeight / 2f

    // Dynamic Strand Colors
    val strandAColor = when {
        isPureWhite -> Color.White
        isShadowGripped -> Color(0xFFFF0055)
        isDarkTrack -> Color(0xFFF43F5E)
        else -> NeonCyan
    }

    val strandBColor = when {
        isPureWhite -> Color(0xFFF0F9FF)
        isShadowGripped -> Color(0xFF991B1B)
        isDarkTrack -> Color(0xFFC084FC)
        else -> Color(0xFF38BDF8)
    }

    val rungBaseColor = when {
        isPureWhite -> Color.White
        isShadowGripped -> Color(0xFFFF0055)
        isDarkTrack -> Color(0xFFF87171)
        else -> Color(0xFFFCD34D) // Radiant Gold
    }

    val strandANodes = mutableListOf<DnaNode3D>()
    val strandBNodes = mutableListOf<DnaNode3D>()

    for (i in 0 until rungsCount) {
        val y = topY + (i.toFloat() / (rungsCount - 1)) * dnaHeight
        val phase = rotationAngle + (i * 0.38f)

        val sinA = sin(phase)
        val cosA = cos(phase)

        // Subtle glitch offset when dark track has high grip
        val glitchX = if (isDarkTrack && gripProgress > 0.6f && (i % 5 == 0)) {
            sin(glitchPhase * PI.toFloat() * 4f + i) * (gripProgress * 8f)
        } else 0f

        val x1 = centerX + radiusX * cosA + glitchX
        val x2 = centerX - radiusX * cosA - glitchX

        val z1 = sinA // -1 (back) to +1 (front)
        val z2 = -sinA

        val depth1 = (z1 + 1f) / 2f // 0f (back) to 1f (front)
        val depth2 = (z2 + 1f) / 2f

        strandANodes.add(DnaNode3D(x1, y, z1, depth1))
        strandBNodes.add(DnaNode3D(x2, y, z2, depth2))
    }

    // 1. DRAW REAR VOLUMETRIC TUBE SEGMENTS & NODES (Z < 0)
    drawTubeSegments(strandANodes, strandAColor, isPureWhite, onlyRear = true)
    drawTubeSegments(strandBNodes, strandBColor, isPureWhite, onlyRear = true)

    // 2. DRAW BASE PAIR RUNGS & HYDROGEN BOND ORBITALS
    for (i in 0 until rungsCount) {
        val nA = strandANodes[i]
        val nB = strandBNodes[i]

        val rungAlpha = (0.28f + (1f - abs(nA.z)) * 0.68f).coerceIn(0.18f, 1f)
        val rungWidth = if (isPureWhite) 3.5f else 2.2f

        // Outer glow on rung
        drawLine(
            color = rungBaseColor.copy(alpha = rungAlpha * 0.35f),
            start = Offset(nA.x, nA.y),
            end = Offset(nB.x, nB.y),
            strokeWidth = rungWidth * 3.2f,
            cap = StrokeCap.Round
        )

        // Core solid rung
        drawLine(
            color = rungBaseColor.copy(alpha = rungAlpha * 0.95f),
            start = Offset(nA.x, nA.y),
            end = Offset(nB.x, nB.y),
            strokeWidth = rungWidth,
            cap = StrokeCap.Round
        )

        // Center Hydrogen Bond orbital nodes
        val bondAlpha = if (isPureWhite) 1f else 0.85f
        drawCircle(
            color = Color.White.copy(alpha = bondAlpha),
            radius = if (isPureWhite) 3.8f else 2.4f,
            center = Offset(centerX, nA.y)
        )

        // Orbital particle rings on every 3rd rung
        if (i % 3 == 0) {
            val ringRadius = (12f * (1f - abs(nA.z) * 0.5f)).coerceAtLeast(4f)
            drawCircle(
                color = rungBaseColor.copy(alpha = rungAlpha * 0.6f),
                radius = ringRadius,
                center = Offset(centerX, nA.y),
                style = Stroke(width = 1.2f)
            )
        }
    }

    // 3. DRAW FRONT VOLUMETRIC TUBE SEGMENTS (Z >= 0)
    drawTubeSegments(strandANodes, strandAColor, isPureWhite, onlyRear = false)
    drawTubeSegments(strandBNodes, strandBColor, isPureWhite, onlyRear = false)

    // 4. DRAW 3D SPHERICAL NODES WITH MULTI-PASS SPECULAR BLOOM
    for (i in 0 until rungsCount) {
        val nA = strandANodes[i]
        val nB = strandBNodes[i]

        drawVolumetricNode(nA.x, nA.y, nA.depth, strandAColor, isPureWhite)
        drawVolumetricNode(nB.x, nB.y, nB.depth, strandBColor, isPureWhite)
    }

    // 5. INTERNAL ENERGY PARTICLE SYSTEM FLOWING INSIDE THE DNA
    val particleCount = 32
    for (p in 0 until particleCount) {
        val t = ((particlePhase + (p.toFloat() / particleCount)) % 1f)
        val continuousIdx = t * (rungsCount - 1)
        val idxFloor = continuousIdx.toInt().coerceIn(0, rungsCount - 2)
        val fraction = continuousIdx - idxFloor

        // Alternate particle between Strand A and Strand B
        val nodes = if (p % 2 == 0) strandANodes else strandBNodes
        val color = if (p % 2 == 0) strandAColor else strandBColor

        val n1 = nodes[idxFloor]
        val n2 = nodes[idxFloor + 1]

        val px = n1.x + (n2.x - n1.x) * fraction
        val py = n1.y + (n2.y - n1.y) * fraction
        val pDepth = n1.depth + (n2.depth - n1.depth) * fraction

        val pRadius = (2f + pDepth * 3.5f) * (if (isPureWhite) 1.3f else 1f)
        val pAlpha = (0.45f + pDepth * 0.55f).coerceIn(0.2f, 1f)

        // Outer glow
        drawCircle(
            color = color.copy(alpha = pAlpha * 0.5f),
            radius = pRadius * 2.2f,
            center = Offset(px, py)
        )
        // White-hot core
        drawCircle(
            color = Color.White.copy(alpha = pAlpha * 0.95f),
            radius = pRadius,
            center = Offset(px, py)
        )
    }
}

/**
 * Helper to represent 3D coordinates for depth sorting
 */
data class DnaNode3D(val x: Float, val y: Float, val z: Float, val depth: Float)

/**
 * Draws continuous volumetric cylindrical tubes between consecutive 3D nodes
 */
private fun DrawScope.drawTubeSegments(
    nodes: List<DnaNode3D>,
    color: Color,
    isPureWhite: Boolean,
    onlyRear: Boolean
) {
    for (i in 0 until nodes.size - 1) {
        val n1 = nodes[i]
        val n2 = nodes[i + 1]
        val avgZ = (n1.z + n2.z) / 2f

        if (onlyRear && avgZ >= 0f) continue
        if (!onlyRear && avgZ < 0f) continue

        val avgDepth = (n1.depth + n2.depth) / 2f
        val tubeAlpha = (0.35f + avgDepth * 0.65f).coerceIn(0.25f, 1f)

        val baseWidth = (4.5f + avgDepth * 4.5f) * (if (isPureWhite) 1.25f else 1f)

        // 1. Diffuse Glow Pass
        drawLine(
            color = color.copy(alpha = tubeAlpha * 0.30f),
            start = Offset(n1.x, n1.y),
            end = Offset(n2.x, n2.y),
            strokeWidth = baseWidth * 2.8f,
            cap = StrokeCap.Round
        )

        // 2. Volumetric Tube Core
        drawLine(
            color = color.copy(alpha = tubeAlpha * 0.90f),
            start = Offset(n1.x, n1.y),
            end = Offset(n2.x, n2.y),
            strokeWidth = baseWidth,
            cap = StrokeCap.Round
        )

        // 3. Specular Highlight Core
        if (avgDepth > 0.45f || isPureWhite) {
            drawLine(
                color = Color.White.copy(alpha = tubeAlpha * 0.85f),
                start = Offset(n1.x, n1.y),
                end = Offset(n2.x, n2.y),
                strokeWidth = baseWidth * 0.38f,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Draws a 3D spherical volumetric node with multi-pass specular glint
 */
private fun DrawScope.drawVolumetricNode(
    x: Float,
    y: Float,
    depth: Float,
    color: Color,
    isPureWhite: Boolean
) {
    val radius = (4.5f + depth * 5f) * (if (isPureWhite) 1.25f else 1f)
    val alpha = (0.40f + depth * 0.60f).coerceIn(0.25f, 1f)

    // Outer diffuse halo
    drawCircle(
        color = color.copy(alpha = alpha * 0.35f),
        radius = radius * 2.4f,
        center = Offset(x, y)
    )

    // Saturated neon body
    drawCircle(
        color = color.copy(alpha = alpha),
        radius = radius,
        center = Offset(x, y)
    )

    // Specular highlight gleam
    if (depth > 0.4f || isPureWhite) {
        val glintOffset = Offset(x - radius * 0.28f, y - radius * 0.28f)
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.95f),
            radius = radius * 0.42f,
            center = glintOffset
        )
    }
}
