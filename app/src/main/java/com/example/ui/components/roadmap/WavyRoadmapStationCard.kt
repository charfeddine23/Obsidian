package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.roadmap.RewardType
import com.example.data.roadmap.RoadmapStation
import com.example.data.roadmap.StationState
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.EditorialCapsuleButton
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette

@Composable
internal fun LevelZeroOriginRowHeader(
    biomeState: RoadmapBiomeState,
    currentLang: String,
    hasPartialXp: Boolean,
    flowPhase: Float,
    glowPulse: Float,
    badgeBobDp: Float,
    isDarkTheme: Boolean
) {
    val isAr = currentLang == "ar"
    val primaryAccent = biomePrimaryAccent(biomeState, isDarkTheme)
    val dashPeriod = 22f
    val animatedDashEffect = PathEffect.dashPathEffect(
        intervals = floatArrayOf(12f, 10f),
        phase = -flowPhase * dashPeriod
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .testTag("roadmap_level_zero_origin"),
        contentAlignment = Alignment.Center
    ) {
        RoadmapRowBiomeDecoration(
            biomeState = biomeState,
            glowPulse = glowPulse,
            isDarkTheme = isDarkTheme,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val startPt = Offset(size.width * 0.5f, size.height * 0.5f)
            val endPt = Offset(size.width * 0.5f, size.height)
            if (hasPartialXp) {
                drawLine(
                    color = primaryAccent.copy(alpha = 0.28f * glowPulse),
                    start = startPt,
                    end = endPt,
                    strokeWidth = 14.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = primaryAccent.copy(alpha = 0.85f),
                    start = startPt,
                    end = endPt,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            } else {
                drawLine(
                    color = primaryAccent.copy(alpha = 0.45f),
                    start = startPt,
                    end = endPt,
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = animatedDashEffect
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .offset(y = (badgeBobDp * 0.4f).dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(MilestoneGold, WarmFireOrange)))
                    .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 2.dp)
                    .testTag("roadmap_you_badge_0")
            ) {
                Text(
                    text = if (isAr) "أنت 📍 • م 0" else "YOU 📍 • LVL 0",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF0B0F19),
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                if (isDarkTheme) Color(0xFF143652) else Color.White,
                                primaryAccent.copy(alpha = if (isDarkTheme) 0.55f else 0.30f)
                            )
                        )
                    )
                    .border(1.5.dp, MilestoneGold.copy(alpha = 0.9f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "0",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PlusJakartaSans,
                    color = if (isDarkTheme) Color.White else DayTextPrimary
                )
            }
        }
    }
}

@Composable
internal fun StationGlassRewardCard(
    station: RoadmapStation,
    isMajorMilestone: Boolean,
    isCurrentMilestone: Boolean,
    currentLang: String,
    pulseScale: Float,
    nextStationId: Int = 1,
    currentStageXp: Long = 0L,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onClaim: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isAr = currentLang == "ar"
    val biomeState = remember(station.id) { roadmapBiomeStateForStation(station.id.toFloat()) }

    val primaryBiomeTone = biomePrimaryAccent(biomeState, isDarkTheme)
    val mintTone = palette.verifiedEmerald
    val goldTone = palette.amberAccent

    val cardBorderColor = when {
        station.state == StationState.UNLOCKED -> mintTone.copy(alpha = 0.72f)
        isCurrentMilestone || (isMajorMilestone && station.state != StationState.LOCKED) -> goldTone.copy(alpha = 0.6f)
        else -> palette.cardBorder
    }

    EditorialSectionCard(
        palette = palette,
        cornerRadius = 20.dp,
        contentPadding = 12.dp,
        borderColor = cardBorderColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("station_${station.id}")
    ) {
        // Header: Reward Title + Reward Quantity Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = station.reward.getLocalizedTitle(currentLang),
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                fontSize = 14.sp,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            RewardQuantityPill(station = station, isDarkTheme = isDarkTheme)
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Reward Description
        Text(
            text = station.reward.getLocalizedDescription(currentLang),
            fontSize = 11.sp,
            lineHeight = 14.5.sp,
            fontFamily = PlusJakartaSans,
            color = palette.inkSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(7.dp))

        // Live stage XP bar on the active next-to-unlock locked frontier station
        if (station.state == StationState.LOCKED && station.id == nextStationId) {
            val reqXp = station.requiredTotalXp.coerceAtLeast(1L)
            val stageFraction = (currentStageXp.coerceIn(0L, reqXp).toFloat() / reqXp.toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.softSurface)
                    .border(0.5.dp, palette.cardBorder, RoundedCornerShape(50))
                    .testTag("station_progress_bar_${station.id}")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (currentStageXp > 0L) stageFraction.coerceAtLeast(0.04f) else 0f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(primaryBiomeTone)
                )
            }
        }

        // Bottom Status / Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (station.state) {
                StationState.UNLOCKED -> {
                    EditorialCapsuleButton(
                        text = if (isAr) "جني المكافأة" else "Claim",
                        onClick = onClaim,
                        palette = palette,
                        icon = Icons.Default.AutoAwesome,
                        testTag = "btn_claim_station_${station.id}",
                        modifier = Modifier.scale(pulseScale)
                    )
                    Text(
                        text = if (isAr) "الحد: ${station.requiredTotalXp} XP" else "Req: ${station.requiredTotalXp} XP",
                        fontSize = 10.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkSecondary
                    )
                }

                StationState.CLAIMED -> {
                    Text(
                        text = if (isAr) "تم الاستلام ✓" else "Claimed ✓",
                        fontSize = 11.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        color = mintTone
                    )
                    if (isMajorMilestone) {
                        MajorBadgePill(isAr = isAr, isDarkTheme = isDarkTheme)
                    } else {
                        Text(
                            text = if (isAr) "الحد: ${station.requiredTotalXp} XP" else "Req: ${station.requiredTotalXp} XP",
                            fontSize = 10.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                StationState.LOCKED -> {
                    val stageEarnedForThis = if (station.id == nextStationId) currentStageXp.coerceIn(0L, station.requiredTotalXp) else 0L
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = goldTone,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isAr) {
                                "م ${station.id} • $stageEarnedForThis / ${station.requiredTotalXp} XP"
                            } else {
                                "LVL ${station.id} • $stageEarnedForThis / ${station.requiredTotalXp} XP"
                            },
                            fontSize = 10.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (isMajorMilestone) {
                        MajorBadgePill(isAr = isAr, isDarkTheme = isDarkTheme)
                    }
                }
            }
        }
    }
}

@Composable
private fun MajorBadgePill(
    isAr: Boolean,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val goldTint = palette.amberAccent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = goldTint,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = if (isAr) "كبرى" else "MAJOR",
            fontSize = 10.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            color = goldTint
        )
    }
}

@Composable
private fun RewardQuantityPill(
    station: RoadmapStation,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val reward = station.reward
    val (icon, tint) = when (reward.type) {
        RewardType.SHIELD_24H, RewardType.SHIELD_48H, RewardType.SHIELD_72H ->
            Icons.Default.Shield to palette.sagePillText
        RewardType.KEY_WOODEN ->
            Icons.Default.VpnKey to palette.amberAccent
        RewardType.KEY_BRONZE ->
            Icons.Default.VpnKey to palette.amberAccent
        RewardType.KEY_SILVER ->
            Icons.Default.VpnKey to palette.inkPrimary
        RewardType.POTION_ETERNAL_REBIRTH ->
            Icons.Default.LocalDrink to palette.amberAccent
        RewardType.POTION_PULSE_ELIXIR,
        RewardType.POTION_SHADOW_SERUM,
        RewardType.POTION_GABRIEL_DROPLET,
        RewardType.POTION_CRYO_INFUSION ->
            Icons.Default.LocalDrink to palette.inkPrimary
        RewardType.REWARD_AVATAR ->
            Icons.Default.Person to palette.verifiedEmerald
        RewardType.REWARD_TITLE ->
            Icons.Default.EmojiEvents to palette.amberAccent
    }

    val isLocked = station.state == StationState.LOCKED
    val borderColor = palette.cardBorder
    val bgColor = if (isLocked) palette.softSurface else palette.sagePillBg
    val labelTint = if (isLocked) palette.inkSecondary else tint

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "+${reward.quantity}",
            fontSize = 10.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            color = labelTint
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = labelTint,
            modifier = Modifier.size(11.dp)
        )
    }
}
