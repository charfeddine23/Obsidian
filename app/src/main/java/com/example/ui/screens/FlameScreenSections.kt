package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.flame.FlameLogEntry
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayPurple
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import java.util.Locale

@Composable
internal fun FlameManualControlsSection(
    flameScore: Double,
    pulseElixirUsesLeft: Int,
    girlDeductionPoints: Double,
    isAr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    onDeflameClick: () -> Unit,
    onGirlClick: () -> Unit
) {
    val pulseBonus = if (pulseElixirUsesLeft > 0) 5.0 else 0.0
    val effectiveDeflamePoints = 3.0 + pulseBonus
    val effectiveGirlPoints = girlDeductionPoints.coerceAtLeast(0.1)

    fun formatControlPts(value: Double): String {
        return if (value % 1.0 == 0.0 && value <= Long.MAX_VALUE.toDouble()) {
            "${value.toLong()}"
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    val deflameFormatted = formatControlPts(effectiveDeflamePoints)
    val girlFormatted = formatControlPts(effectiveGirlPoints)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.manual_controls_title),
            fontSize = 18.sp,
            fontFamily = PlayfairDisplay,
            fontWeight = FontWeight.Bold,
            color = palette.inkPrimary,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val deflameColor = if (isDarkTheme) Color(0xFF38BDF8) else DayCyan
            val deflameBoostColor = if (isDarkTheme) NeonCyan else DayPurple
            val girlColor = palette.crimsonAccent
            val canCoolFlame = flameScore > 0.0
            EditorialSectionCard(
                palette = palette,
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (canCoolFlame) 1f else 0.45f)
                    .testTag("btn_deflame"),
                cornerRadius = 22.dp,
                contentPadding = 14.dp,
                onClick = if (canCoolFlame) onDeflameClick else null
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(deflameColor.copy(alpha = if (isDarkTheme) 0.16f else 0.11f))
                            .border(1.dp, deflameColor.copy(alpha = 0.40f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AcUnit,
                            contentDescription = "Deflame",
                            tint = deflameColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.btn_deflame_title),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (pulseBonus > 0.0) deflameBoostColor.copy(alpha = 0.14f)
                                    else deflameColor.copy(alpha = 0.12f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = (if (pulseBonus > 0.0) deflameBoostColor else deflameColor).copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(50)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (isAr) "-$deflameFormatted نقطة" else "-$deflameFormatted PTS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = if (pulseBonus > 0.0) deflameBoostColor else deflameColor,
                                modifier = Modifier.testTag("deflame_points_badge")
                            )
                        }
                        if (pulseBonus > 0.0) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = if (isAr) "معزز بإكسير النبض" else "Pulse Elixir Boosted",
                                tint = deflameBoostColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }

            EditorialSectionCard(
                palette = palette,
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (canCoolFlame) 1f else 0.45f)
                    .testTag("btn_girl"),
                cornerRadius = 22.dp,
                contentPadding = 14.dp,
                onClick = if (canCoolFlame) onGirlClick else null
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(girlColor.copy(alpha = if (isDarkTheme) 0.16f else 0.11f))
                            .border(1.dp, girlColor.copy(alpha = 0.40f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Girl",
                            tint = girlColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.btn_girl_title),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(girlColor.copy(alpha = 0.12f))
                            .border(1.dp, girlColor.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isAr) "-$girlFormatted نقطة" else "-$girlFormatted PTS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = girlColor,
                            modifier = Modifier.testTag("girl_points_badge")
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FlameAnalyticsSummaryCard(
    flameScore: Double,
    peakScore: Double,
    totalGained: Double,
    totalExtinguished: Double,
    flameLogs: List<FlameLogEntry>,
    currentLang: String,
    isAr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    cyanAccent: Color,
    amberAccent: Color,
    roseAccent: Color,
    stageBadgeColor: Color
) {
    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("flame_analytics_summary_card"),
        cornerRadius = 24.dp,
        contentPadding = 16.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.sagePillBg)
                        .border(1.dp, palette.cardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = palette.sagePillText,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.flame_analytics_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditorialInnerPanel(
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    contentPadding = 10.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = amberAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.flame_analytics_peak),
                            fontSize = 10.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", peakScore),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = amberAccent
                    )
                }

                EditorialInnerPanel(
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    contentPadding = 10.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = null,
                            tint = roseAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.flame_analytics_gained),
                            fontSize = 10.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "+${String.format(Locale.US, "%.1f", totalGained)}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = roseAccent
                    )
                }

                EditorialInnerPanel(
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    cornerRadius = 16.dp,
                    contentPadding = 10.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            tint = palette.verifiedEmerald,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.flame_analytics_extinguished),
                            fontSize = 10.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "-${String.format(Locale.US, "%.1f", totalExtinguished)}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = palette.verifiedEmerald
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val totalActivity = (totalGained + totalExtinguished).coerceAtLeast(1.0)
            val extRatio = (totalExtinguished / totalActivity).toFloat().coerceIn(0f, 1f)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.flame_analytics_efficiency),
                    fontSize = 11.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary
                )
                Text(
                    text = if (isAr) "معدل السيطرة ${(extRatio * 100).toInt()}%" else "${(extRatio * 100).toInt()}% Control Rate",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = palette.verifiedEmerald
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.dividerColor)
            ) {
                Box(
                    modifier = Modifier
                        .weight(extRatio.coerceAtLeast(0.02f))
                        .height(7.dp)
                        .background(palette.verifiedEmerald)
                )
                Box(
                    modifier = Modifier
                        .weight((1f - extRatio).coerceAtLeast(0.02f))
                        .height(7.dp)
                        .background(roseAccent)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlameTrendSparklineCard(
                flameLogs = flameLogs,
                currentScore = flameScore,
                currentLang = currentLang,
                accentCyan = cyanAccent,
                accentStage = stageBadgeColor,
                isDarkTheme = isDarkTheme
            )
        }
    }
}
