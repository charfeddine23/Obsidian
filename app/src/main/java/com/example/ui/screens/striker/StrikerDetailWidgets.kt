package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette

@Composable
internal fun SectionHeaderRow(
    icon: ImageVector,
    title: String,
    accent: Color,
    actionLabel: String,
    actionTestTag: String,
    isDarkTheme: Boolean,
    onActionClick: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = if (isDarkTheme) 0.16f else 0.11f))
                    .border(1.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = PlusJakartaSans,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .background(palette.softSurface)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                .clickable(onClick = onActionClick)
                .padding(horizontal = 12.dp, vertical = 7.dp)
                .testTag(actionTestTag),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = actionLabel,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = actionLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkPrimary
                )
            }
        }
    }
}

@Composable
internal fun DimensionTile(
    label: String,
    value: String,
    accent: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = PlusJakartaSans,
            color = palette.inkMuted
        )
        Text(
            text = value,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PlusJakartaSans,
            color = palette.inkPrimary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScoreBarRow(
    label: String,
    value: Double,
    maxScale: Double = 100.0,
    tagsRaw: String = "",
    accent: Color,
    isDarkTheme: Boolean,
    testTag: String? = null,
    onClick: (() -> Unit)? = null
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val safeScale = maxScale.coerceAtLeast(1.0)
    val progress = if (value <= 0.0) 0f else (value / safeScale).toFloat().coerceIn(0.06f, 1f)
    val tagList = remember(tagsRaw) {
        tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onClick)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                } else {
                    Modifier
                }
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PlusJakartaSans,
                    color = accent
                )
                if (onClick != null) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.75f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Text(
                text = Individual.formatNumber(value),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = PlusJakartaSans,
                color = palette.inkPrimary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(if (isDarkTheme) Color(0x22FFFFFF) else palette.cardBorder)
        ) {
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(accent.copy(alpha = 0.72f), accent)
                            )
                        )
                )
            }
        }
        if (tagList.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tagList.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                            .border(0.6.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = tag,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HistoricalAnnualTrendChart(
    yearlyData: List<Pair<Int, Int>>,
    accentCyan: Color,
    accentAmber: Color,
    isDarkTheme: Boolean,
    isAr: Boolean
) {
    if (yearlyData.isEmpty()) return
    val maxVal = (yearlyData.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (isAr) "المنحنى السنوي للضربات" else "Annual Strike Trajectory",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = palette.inkSecondary
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            val count = yearlyData.size
            val barSlot = size.width / count.coerceAtLeast(1)
            val barW = (barSlot * 0.56f).coerceIn(10.dp.toPx(), 28.dp.toPx())
            yearlyData.forEachIndexed { idx, (_, value) ->
                val frac = (value.toFloat() / maxVal.toFloat()).coerceIn(0.12f, 1f)
                val barH = size.height * frac
                val left = idx * barSlot + (barSlot - barW) / 2f
                val isPeak = value == maxVal
                drawRoundRect(
                    color = if (isPeak) accentAmber else accentCyan.copy(alpha = 0.78f),
                    topLeft = Offset(left, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            yearlyData.forEach { (yr, _) ->
                Text(
                    text = yr.toString().takeLast(2).let { "'$it" },
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkMuted
                )
            }
        }
    }
}

@Composable
internal fun HistoricalStatMiniTile(
    label: String,
    value: String,
    subValue: String,
    accent: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 9.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlusJakartaSans,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Black,
            fontFamily = PlusJakartaSans,
            color = accent,
            maxLines = 1
        )
        if (subValue.isNotBlank()) {
            Text(
                text = subValue,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = PlusJakartaSans,
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun HistoricalYearLedgerRow(
    year: Int,
    count: Int,
    maxCount: Int,
    sharePct: Int,
    pointsContribution: Double,
    isPeakYear: Boolean,
    individualId: Long,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    accentCyan: Color,
    accentEmerald: Color,
    accentAmber: Color,
    accentRose: Color,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onOpenEditor: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val barColor = if (isPeakYear) accentAmber else accentCyan
    val barEndColor = if (isPeakYear) accentRose else accentEmerald
    val progress = (count.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f)
    val strikesLabel = when {
        isAr -> if (count <= 10) "ضربات" else "ضربة"
        isFr -> if (count == 1) "strike" else "strikes"
        else -> if (count == 1) "strike" else "strikes"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hist_year_ledger_row_${individualId}_$year")
            .clip(RoundedCornerShape(14.dp))
            .background(palette.softSurface)
            .border(
                1.dp,
                if (isPeakYear) barColor.copy(alpha = 0.55f) else palette.cardBorder,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onOpenEditor)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .width(58.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(barColor.copy(alpha = if (isDarkTheme) 0.20f else 0.14f))
                .border(1.dp, barColor.copy(alpha = 0.48f), RoundedCornerShape(11.dp))
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "$year",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                fontFamily = PlusJakartaSans,
                color = barColor
            )
            Text(
                text = "$sharePct%",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = palette.inkMuted
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$count",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkPrimary
                    )
                    Text(
                        text = strikesLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.inkMuted
                    )
                }
                Text(
                    text = "+$pointsContribution ${if (isAr) "نقطة" else "pts"}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = accentEmerald
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (isDarkTheme) Color(0x22FFFFFF) else palette.cardBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(barColor, barEndColor)))
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .testTag("inline_dec_hist_year_${individualId}_$year")
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onDecrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = if (isAr) "إنقاص ضربة لسنة $year" else "Decrease $year",
                    tint = accentRose,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .testTag("inline_inc_hist_year_${individualId}_$year")
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onIncrement),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (isAr) "زيادة ضربة لسنة $year" else "Increase $year",
                    tint = accentEmerald,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
