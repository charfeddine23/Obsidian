package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonSky
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlusJakartaSans
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated interactive VS badge button that rotates smoothly on swap while keeping >=48dp touch target.
 */
@Composable
fun AnimatedVsSwapButton(
    onSwap: () -> Unit,
    isDarkTheme: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    var rotationClicks by remember { mutableIntStateOf(0) }
    val rotationAngle by animateFloatAsState(
        targetValue = rotationClicks * 180f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "vs_swap_rotation"
    )

    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentViolet = if (isDarkTheme) NeonViolet else DayPurple
    val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(50.dp)
            .then(
                if (useCustomGlass) {
                    Modifier.liquidGlassSurface(
                        shape = CircleShape,
                        accentColor = accentCyan,
                        secondaryColor = accentViolet,
                        isDarkTheme = isDarkTheme,
                        isButton = true
                    )
                } else {
                    Modifier
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accentCyan.copy(alpha = if (isDarkTheme) 0.24f else 0.16f),
                                    accentViolet.copy(alpha = if (isDarkTheme) 0.24f else 0.16f)
                                )
                            )
                        )
                        .border(
                            1.4.dp,
                            Brush.linearGradient(listOf(accentCyan, accentViolet)),
                            CircleShape
                        )
                }
            )
            .clickable(onClickLabel = contentDescription) {
                rotationClicks += 1
                onSwap()
            }
            .testTag("swap_persons_btn"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "VS",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PlusJakartaSans,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = 0.8.sp
            )
            Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = contentDescription,
                tint = accentCyan,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(rotationAngle)
            )
        }
    }
}

/**
 * Dual-Overlay 6-Axis Hexagonal Radar/Spider Chart comparing Person A vs Person B.
 */
@Composable
fun ComparisonRadarChart(
    personA: Individual,
    personB: Individual,
    currentLang: String,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentViolet = if (isDarkTheme) NeonViolet else DayPurple
    val gridColor = if (isDarkTheme) Color(0x3094A3B8) else Color(0xFFCBD5E1)

    val maxTotal = maxOf(personA.totalScore, personB.totalScore, 1.0)
    val maxBoost = maxOf(personA.boost, personB.boost, 1.0)
    val maxSize = maxOf(personA.size, personB.size, 1.0)
    val maxStrikes = maxOf(personA.strikeCount.toDouble(), personB.strikeCount.toDouble(), 1.0)
    val maxS = maxOf(personA.sScore, personB.sScore, 1.0)
    val maxCF = maxOf((personA.cScore + personA.fScore) / 2.0, (personB.cScore + personB.fScore) / 2.0, 1.0)

    val axisLabels = listOf(
        when {
            isAr -> "النتيجة"
            isFr -> "Score"
            else -> "Score"
        },
        "BOOST",
        when {
            isAr -> "الحجم"
            isFr -> "Taille"
            else -> "Size"
        },
        when {
            isAr -> "الضربات"
            isFr -> "Strikes"
            else -> "Strikes"
        },
        "S",
        "C+F"
    )

    val valuesA = listOf(
        (personA.totalScore / maxTotal).toFloat().coerceIn(0.08f, 1f),
        (personA.boost / maxBoost).toFloat().coerceIn(0.08f, 1f),
        (personA.size / maxSize).toFloat().coerceIn(0.08f, 1f),
        (personA.strikeCount / maxStrikes).toFloat().coerceIn(0.08f, 1f),
        (personA.sScore / maxS).toFloat().coerceIn(0.08f, 1f),
        (((personA.cScore + personA.fScore) / 2.0) / maxCF).toFloat().coerceIn(0.08f, 1f)
    )
    val valuesB = listOf(
        (personB.totalScore / maxTotal).toFloat().coerceIn(0.08f, 1f),
        (personB.boost / maxBoost).toFloat().coerceIn(0.08f, 1f),
        (personB.size / maxSize).toFloat().coerceIn(0.08f, 1f),
        (personB.strikeCount / maxStrikes).toFloat().coerceIn(0.08f, 1f),
        (personB.sScore / maxS).toFloat().coerceIn(0.08f, 1f),
        (((personB.cScore + personB.fScore) / 2.0) / maxCF).toFloat().coerceIn(0.08f, 1f)
    )

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("comparison_radar_chart_card"),
        shape = RoundedCornerShape(20.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Radar,
                        contentDescription = null,
                        tint = accentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when {
                            isAr -> "رادار القوة الشامل (6 محاور)"
                            isFr -> "Radar comparatif 6 axes"
                            else -> "6-Axis Performance Radar"
                        },
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSans,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Legend pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadarLegendPill(
                    name = personA.fullName,
                    color = accentCyan,
                    modifier = Modifier.weight(1f)
                )
                RadarLegendPill(
                    name = personB.fullName,
                    color = accentViolet,
                    modifier = Modifier.weight(1f)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(226.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val radius = (minOf(size.width, size.height) * 0.36f)
                    val axisCount = 6

                    fun pointOnAxis(index: Int, ratio: Float): Offset {
                        val angleRad = (-PI / 2.0) + (2.0 * PI * index / axisCount)
                        return Offset(
                            x = cx + (radius * ratio * cos(angleRad)).toFloat(),
                            y = cy + (radius * ratio * sin(angleRad)).toFloat()
                        )
                    }

                    // Draw 4 concentric web rings
                    listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { ring ->
                        val ringPath = Path()
                        for (i in 0 until axisCount) {
                            val pt = pointOnAxis(i, ring)
                            if (i == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
                        }
                        ringPath.close()
                        drawPath(
                            path = ringPath,
                            color = gridColor,
                            style = Stroke(
                                width = if (ring == 1f) 1.4.dp.toPx() else 0.9.dp.toPx(),
                                pathEffect = if (ring < 1f) PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) else null
                            )
                        )
                    }

                    // Draw spokes
                    for (i in 0 until axisCount) {
                        val edge = pointOnAxis(i, 1f)
                        drawLine(
                            color = gridColor,
                            start = Offset(cx, cy),
                            end = edge,
                            strokeWidth = 0.9.dp.toPx()
                        )
                    }

                    fun buildPolygon(ratios: List<Float>): Path {
                        val path = Path()
                        ratios.forEachIndexed { idx, r ->
                            val pt = pointOnAxis(idx, r)
                            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                        }
                        path.close()
                        return path
                    }

                    val polyB = buildPolygon(valuesB)
                    drawPath(path = polyB, color = accentViolet.copy(alpha = 0.20f))
                    drawPath(
                        path = polyB,
                        color = accentViolet,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    val polyA = buildPolygon(valuesA)
                    drawPath(path = polyA, color = accentCyan.copy(alpha = 0.22f))
                    drawPath(
                        path = polyA,
                        color = accentCyan,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Vertex dots
                    valuesB.forEachIndexed { idx, r ->
                        drawCircle(color = accentViolet, radius = 3.5.dp.toPx(), center = pointOnAxis(idx, r))
                    }
                    valuesA.forEachIndexed { idx, r ->
                        drawCircle(color = accentCyan, radius = 4.dp.toPx(), center = pointOnAxis(idx, r))
                    }
                }

                // Crisp Compose axis labels arranged cleanly around the hexagon perimeter
                Text(
                    text = axisLabels[0],
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
                Text(
                    text = axisLabels[3],
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
                Text(
                    text = axisLabels[5],
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 46.dp)
                )
                Text(
                    text = axisLabels[1],
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 10.dp, top = 46.dp)
                )
                Text(
                    text = axisLabels[4],
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = 46.dp)
                )
                Text(
                    text = axisLabels[2],
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 46.dp)
                )
            }
        }
    }
}

@Composable
private fun RadarLegendPill(
    name: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
    val isDarkTheme = LocalAppDarkTheme.current
    Row(
        modifier = modifier
            .then(
                if (useCustomGlass) {
                    Modifier.liquidGlassSurface(
                        accentColor = color,
                        isDarkTheme = isDarkTheme,
                        isInnerPanel = true,
                        cornerRadiusOverrideDp = 10.dp
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(color.copy(alpha = 0.12f))
                        .border(0.9.dp, color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                }
            )
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = name,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Compares Tactical Tags (S / C / F) between Person A and Person B highlighting shared vs exclusive skills.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedVsUniqueTagsMatrix(
    personA: Individual,
    personB: Individual,
    currentLang: String,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentViolet = if (isDarkTheme) NeonViolet else DayPurple
    val accentEmerald = if (isDarkTheme) NeonEmerald else DayEmerald

    val aTags = remember(personA) {
        (Individual.parseScoreTags(personA.sTags, Individual.S_SCORE_BUTTONS).map { "S:$it" } +
            Individual.parseScoreTags(personA.cTags, Individual.C_SCORE_BUTTONS).map { "C:$it" } +
            Individual.parseScoreTags(personA.fTags, Individual.F_SCORE_BUTTONS).map { "F:$it" }).toSet()
    }
    val bTags = remember(personB) {
        (Individual.parseScoreTags(personB.sTags, Individual.S_SCORE_BUTTONS).map { "S:$it" } +
            Individual.parseScoreTags(personB.cTags, Individual.C_SCORE_BUTTONS).map { "C:$it" } +
            Individual.parseScoreTags(personB.fTags, Individual.F_SCORE_BUTTONS).map { "F:$it" }).toSet()
    }

    val shared = remember(aTags, bTags) { aTags.intersect(bTags).sorted() }
    val onlyA = remember(aTags, bTags) { (aTags - bTags).sorted() }
    val onlyB = remember(aTags, bTags) { (bTags - aTags).sorted() }

    if (shared.isEmpty() && onlyA.isEmpty() && onlyB.isEmpty()) return

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("comparison_tags_matrix_card"),
        shape = RoundedCornerShape(20.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                    contentDescription = null,
                    tint = accentEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = when {
                        isAr -> "مصفوفة المعايير المشتركة والمميزة"
                        isFr -> "Matrice des critères communs & uniques"
                        else -> "Shared vs. Unique Criteria Matrix"
                    },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PlusJakartaSans,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (shared.isNotEmpty()) {
                TagGroupSection(
                    title = when {
                        isAr -> "مشترك بينهما (${shared.size})"
                        isFr -> "Communs (${shared.size})"
                        else -> "Shared (${shared.size})"
                    },
                    tags = shared,
                    accent = accentEmerald,
                    isDarkTheme = isDarkTheme
                )
            }

            if (onlyA.isNotEmpty()) {
                TagGroupSection(
                    title = when {
                        isAr -> "ينفرد بها ${personA.fullName} (${onlyA.size})"
                        isFr -> "Uniques à ${personA.fullName} (${onlyA.size})"
                        else -> "Only ${personA.fullName} (${onlyA.size})"
                    },
                    tags = onlyA,
                    accent = accentCyan,
                    isDarkTheme = isDarkTheme
                )
            }

            if (onlyB.isNotEmpty()) {
                TagGroupSection(
                    title = when {
                        isAr -> "ينفرد بها ${personB.fullName} (${onlyB.size})"
                        isFr -> "Uniques à ${personB.fullName} (${onlyB.size})"
                        else -> "Only ${personB.fullName} (${onlyB.size})"
                    },
                    tags = onlyB,
                    accent = accentViolet,
                    isDarkTheme = isDarkTheme
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagGroupSection(
    title: String,
    tags: List<String>,
    accent: Color,
    isDarkTheme: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
            tags.forEach { tag ->
                Box(
                    modifier = Modifier
                        .then(
                            if (useCustomGlass) {
                                Modifier.liquidGlassSurface(
                                    accentColor = accent,
                                    isDarkTheme = isDarkTheme,
                                    isInnerPanel = true,
                                    cornerRadiusOverrideDp = 8.dp
                                )
                            } else {
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accent.copy(alpha = if (isDarkTheme) 0.16f else 0.10f))
                                    .border(0.8.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(8.dp))
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = tag,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = accent
                    )
                }
            }
        }
    }
}
