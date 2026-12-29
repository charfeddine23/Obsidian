package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.ui.components.StrikerDossierBackground
import com.example.ui.components.StrikerStatus
import com.example.ui.components.drawStrikerRecordLuxuryCardBackdrop
import com.example.ui.components.luxuryRecordCardRimBrush
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette

internal enum class LeaderboardMetric {
    SCORE,
    STRIKES,
    BOOST
}

@Composable
internal fun LeaderboardPlayerRowCard(
    rank: Int,
    individual: Individual,
    status: StrikerStatus,
    selectedMetric: LeaderboardMetric,
    playerBackground: StrikerDossierBackground?,
    luxuryPhaseState: State<Float>?,
    palette: RecordsDirectoryPalette,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(22.dp)
    val dossierPalette = rememberEditorialProfilePalette(isDarkTheme)
    val glassSurfaceBrush = rememberObsidianGlassSurfaceBrush(isDarkTheme)
    val baseRimBrush = rememberObsidianGlassRimBrush(dossierPalette, isDarkTheme)
    val luxuryRimBrush = remember(playerBackground) {
        playerBackground?.let { luxuryRecordCardRimBrush(it) }
    }
    val hasLuxuryBg = playerBackground != null
    val cardSeed = remember(individual.id) { (individual.id and 0x7FFF).toInt() }
    val isTopTen = rank <= 10
    val rankAccent = when {
        playerBackground != null -> playerBackground.palette.accentGlow
        isTopTen -> if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309)
        else -> palette.emeraldAccent
    }
    val primaryValue = when (selectedMetric) {
        LeaderboardMetric.SCORE -> Individual.formatNumber(individual.totalScore)
        LeaderboardMetric.STRIKES -> "${individual.strikeCount}"
        LeaderboardMetric.BOOST -> Individual.formatNumber(individual.boost)
    }
    val primaryLabel = when (selectedMetric) {
        LeaderboardMetric.SCORE -> if (isAr) "نقطة" else "PTS"
        LeaderboardMetric.STRIKES -> if (isAr) "ضربة" else "STR"
        LeaderboardMetric.BOOST -> if (isAr) "تعزيز" else "BST"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (hasLuxuryBg) 10.dp else if (isDarkTheme) 5.dp else 6.dp,
                shape = cardShape,
                ambientColor = playerBackground?.palette?.highlight?.copy(alpha = 0.34f)
                    ?: Color(if (isDarkTheme) 0x2C000000 else 0x0E181D1A),
                spotColor = playerBackground?.palette?.accentGlow?.copy(alpha = 0.38f)
                    ?: Color(if (isDarkTheme) 0x34000000 else 0x12181D1A)
            )
            .clip(cardShape)
            .let { mod ->
                if (hasLuxuryBg) mod else mod.background(glassSurfaceBrush)
            }
            .drawBehind {
                if (playerBackground != null) {
                    drawStrikerRecordLuxuryCardBackdrop(
                        background = playerBackground,
                        phase = luxuryPhaseState?.value ?: 0.24f,
                        seedIndex = cardSeed,
                        isGridCard = false
                    )
                } else if (isTopTen) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                rankAccent.copy(alpha = if (isDarkTheme) 0.12f else 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.10f, size.height * 0.5f),
                            radius = size.maxDimension * 0.42f
                        ),
                        radius = size.maxDimension * 0.42f,
                        center = Offset(size.width * 0.10f, size.height * 0.5f)
                    )
                }
            }
            .border(
                width = if (hasLuxuryBg) 1.25.dp else if (isTopTen) 1.1.dp else 1.dp,
                brush = luxuryRimBrush ?: baseRimBrush,
                shape = cardShape
            )
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag("leaderboard_row_$rank"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rank Badge (#4 - #100)
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    when {
                        playerBackground != null -> playerBackground.palette.deepBase.copy(alpha = 0.72f)
                        isTopTen -> rankAccent.copy(alpha = if (isDarkTheme) 0.18f else 0.14f)
                        else -> palette.pillBackground
                    }
                )
                .border(
                    width = 0.9.dp,
                    color = if (isTopTen || hasLuxuryBg) rankAccent.copy(alpha = 0.55f) else palette.cardBorder,
                    shape = RoundedCornerShape(11.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$rank",
                fontSize = if (rank >= 100) 11.5.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                color = if (isTopTen || hasLuxuryBg) rankAccent else palette.inkPrimary
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Avatar with luxury frame if unlocked
        EditorialContactAvatar(
            fullName = individual.fullName,
            status = status,
            cardBackground = playerBackground?.palette?.deepBase ?: palette.cardBackground,
            isDarkTheme = isDarkTheme,
            size = 42.dp,
            luxuryBackground = playerBackground
        )

        Spacer(modifier = Modifier.width(10.dp))

        // Name + Background badge + Secondary telemetry
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = individual.fullName,
                    fontSize = 14.sp,
                    fontWeight = if (hasLuxuryBg) FontWeight.Bold else FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = if (hasLuxuryBg) Color.White else palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (playerBackground != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(playerBackground.palette.deepBase.copy(alpha = 0.85f))
                            .border(
                                width = 0.9.dp,
                                color = playerBackground.palette.accentGlow.copy(alpha = 0.68f),
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = playerBackground.icon,
                            contentDescription = playerBackground.localizedTitle(isAr, isFr),
                            tint = playerBackground.palette.accentGlow,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = playerBackground.shortBadgeText(isAr, isFr),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = playerBackground.palette.accentGlow,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val classText = individual.dType.ifBlank { "Class ${individual.type}" }
                Text(
                    text = classText,
                    fontSize = 10.5.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasLuxuryBg) Color.White.copy(alpha = 0.82f) else palette.inkSecondary,
                    maxLines = 1
                )
                Text(
                    text = "•",
                    fontSize = 10.sp,
                    color = if (hasLuxuryBg) Color.White.copy(alpha = 0.50f) else palette.inkMuted
                )
                Text(
                    text = if (isAr) "${individual.strikeCount} ضربة" else "${individual.strikeCount} str",
                    fontSize = 10.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = if (hasLuxuryBg) Color.White.copy(alpha = 0.82f) else palette.inkMuted,
                    maxLines = 1
                )
                Text(
                    text = "•",
                    fontSize = 10.sp,
                    color = if (hasLuxuryBg) Color.White.copy(alpha = 0.50f) else palette.inkMuted
                )
                Text(
                    text = "B ${Individual.formatNumber(individual.boost)}",
                    fontSize = 10.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = if (hasLuxuryBg) Color.White.copy(alpha = 0.82f) else palette.inkMuted,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Hero Primary Metric Pill
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(
                    playerBackground?.palette?.deepBase?.copy(alpha = 0.78f)
                        ?: rankAccent.copy(alpha = if (isDarkTheme) 0.14f else 0.10f)
                )
                .border(
                    width = 0.9.dp,
                    color = rankAccent.copy(alpha = if (hasLuxuryBg) 0.65f else 0.35f),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = primaryValue,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                color = if (hasLuxuryBg) Color.White else palette.inkPrimary,
                maxLines = 1
            )
            Text(
                text = primaryLabel,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = PlusJakartaSans,
                color = rankAccent,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
internal fun LeaderboardMetricChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(
                if (selected) {
                    accent.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)
                } else {
                    Color.Transparent
                }
            )
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accent.copy(alpha = 0.48f) else Color.Transparent,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else palette.inkMuted,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontFamily = PlusJakartaSans,
            color = if (selected) palette.inkPrimary else palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
