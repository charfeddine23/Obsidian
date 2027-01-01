package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.YearlyStrikeStat

/**
 * Formats a yearly winner name so long names are capped and suffixed with exactly two dots "..".
 */
fun formatYearlyWinnerName(rawName: String, maxChars: Int = 12): String {
    val trimmed = rawName.trim()
    if (trimmed.length <= maxChars) return trimmed
    return trimmed.take((maxChars - 2).coerceAtLeast(1)).trimEnd() + ".."
}

@Composable
fun YearlyStatCard(
    stat: YearlyStrikeStat,
    darkTheme: Boolean = LocalAppDarkTheme.current,
    isAr: Boolean = true
) {
    val palette = rememberEditorialProfilePalette(darkTheme)
    val yearBadgeBg = palette.sagePillBg
    val yearBadgeBorder = palette.cardBorder
    val yearTextColor = palette.sagePillText

    val topBadgeColor = palette.amberAccent
    val topBadgeBg = palette.softSurface
    val topBadgeBorder = palette.cardBorder

    val trackColor = palette.softSurface
    val progressBrush = Brush.horizontalGradient(listOf(palette.ctaBackground, palette.verifiedEmerald))

    DashboardOpaqueCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        darkTheme = darkTheme
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(yearBadgeBg)
                            .border(1.dp, yearBadgeBorder, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${stat.year}",
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            fontSize = 16.sp,
                            color = yearTextColor
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (isAr) "${stat.totalStrikes} ضربة" else "${stat.totalStrikes} strikes",
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        fontSize = 15.sp,
                        color = palette.inkPrimary
                    )
                }

                // Fixed-size winner container: never changes size; truncates long names with ".."
                var winnerCharLimit by remember(stat.topIndividualName) { mutableIntStateOf(12) }
                val winnerDisplayText = remember(stat.topIndividualName, winnerCharLimit) {
                    formatYearlyWinnerName(stat.topIndividualName, maxChars = winnerCharLimit)
                }

                Box(
                    modifier = Modifier
                        .width(128.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(50))
                        .background(topBadgeBg)
                        .border(1.dp, topBadgeBorder, RoundedCornerShape(50))
                        .padding(horizontal = 9.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = topBadgeColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = winnerDisplayText,
                            fontSize = 11.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            onTextLayout = { layoutResult ->
                                if (layoutResult.hasVisualOverflow && winnerCharLimit > 4) {
                                    winnerCharLimit -= 1
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(trackColor)
                    .border(0.6.dp, palette.cardBorder, CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(stat.percentageOfAllTime)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(progressBrush)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isAr) {
                        "الحصة من الإجمالي: ${(stat.percentageOfAllTime * 100).toInt()}%"
                    } else {
                        "Share of total: ${(stat.percentageOfAllTime * 100).toInt()}%"
                    },
                    fontSize = 10.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkMuted
                )
                Text(
                    text = if (isAr) {
                        "المتصدر: ${stat.topIndividualStrikes} ضربة"
                    } else {
                        "Leader: ${stat.topIndividualStrikes} strikes"
                    },
                    fontSize = 10.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.verifiedEmerald,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
internal fun TypeDistributionStackedBarCard(
    allList: List<Individual>,
    isDarkTheme: Boolean,
    isAr: Boolean
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val total = allList.size.coerceAtLeast(1)
    val segments = listOf(
        Triple("M", allList.count { it.type == "M" }, palette.ctaBackground),
        Triple("G", allList.count { it.type == "G" }, palette.inkSecondary),
        Triple("TS", allList.count { it.type == "TS" }, palette.verifiedEmerald),
        Triple("FG", allList.count { it.type == "FG" }, palette.amberAccent)
    )

    DashboardOpaqueCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_type_distribution_card"),
        shape = RoundedCornerShape(18.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) "توزيع الأنواع" else "Type Distribution",
                    fontSize = 15.sp,
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary
                )
                Text(
                    text = "${allList.size}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = palette.sagePillText
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(palette.softSurface),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                segments.filter { it.second > 0 }.forEach { (_, count, color) ->
                    val weightFrac = (count.toFloat() / total.toFloat()).coerceAtLeast(0.04f)
                    Box(
                        modifier = Modifier
                            .weight(weightFrac)
                            .height(10.dp)
                            .background(color)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                segments.forEach { (label, count, color) ->
                    val pct = ((count * 100f) / total).toInt()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = "$label $count ($pct%)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun YearlyDistributionBarChartCard(
    yearlyStats: List<YearlyStrikeStat>,
    isDarkTheme: Boolean,
    isAr: Boolean
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val chronological = remember(yearlyStats) { yearlyStats.sortedBy { it.year }.takeLast(7) }
    if (chronological.isEmpty()) return

    val maxVal = remember(chronological) { chronological.maxOf { it.totalStrikes }.coerceAtLeast(1) }
    val barTop = palette.ctaBackground
    val barBottom = palette.verifiedEmerald

    DashboardOpaqueCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_yearly_chart_card"),
        shape = RoundedCornerShape(18.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isAr) "المنحنى السنوي للضربات" else "Yearly Strikes Overview",
                fontSize = 15.sp,
                fontFamily = PlayfairDisplay,
                fontWeight = FontWeight.Bold,
                color = palette.inkPrimary
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val n = chronological.size
                val slotW = size.width / n.toFloat()
                val barW = (slotW * 0.46f).coerceIn(10.dp.toPx(), 28.dp.toPx())
                val chartH = size.height - 8.dp.toPx()

                drawLine(
                    color = palette.dividerColor,
                    start = Offset(0f, chartH),
                    end = Offset(size.width, chartH),
                    strokeWidth = 1.dp.toPx()
                )

                chronological.forEachIndexed { idx, stat ->
                    val frac = stat.totalStrikes.toFloat() / maxVal.toFloat()
                    val h = (chartH * frac).coerceAtLeast(4.dp.toPx())
                    val left = slotW * idx + (slotW - barW) / 2f
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(barTop, barBottom)),
                        topLeft = Offset(left, chartH - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                chronological.forEach { stat ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stat.totalStrikes}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.verifiedEmerald
                        )
                        Text(
                            text = "${stat.year}",
                            fontSize = 9.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DashboardOpaqueCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    darkTheme: Boolean = LocalAppDarkTheme.current,
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = rememberEditorialProfilePalette(darkTheme)
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .shadow(
                elevation = 6.dp,
                shape = shape,
                clip = false,
                ambientColor = Color(0x14000000),
                spotColor = Color(0x18000000)
            )
            .clip(shape)
            .background(palette.cardBackground)
            .border(1.dp, palette.cardBorder, shape)
            .padding(16.dp),
        content = content
    )
}

@Composable
internal fun DashboardOpaqueStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    darkTheme: Boolean = LocalAppDarkTheme.current
) {
    val palette = rememberEditorialProfilePalette(darkTheme)
    DashboardOpaqueCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        darkTheme = darkTheme,
        testTag = testTag
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = palette.inkMuted,
                    fontFamily = PlusJakartaSans,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = value,
                    color = palette.inkPrimary,
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }
        }
    }
}
