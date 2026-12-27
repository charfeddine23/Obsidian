package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette

private data class PodiumTierSpec(
    val rank: Int,
    val pillarHeight: Dp,
    val avatarSize: Dp,
    val ringColors: List<Color>,
    val primaryAccent: Color,
    val pillarTintTop: Color,
    val pillarTintBottom: Color,
    val rimColor: Color
)

@Composable
internal fun TopThreePodiumCard(
    leaders: List<Individual>,
    isDarkTheme: Boolean,
    isAr: Boolean,
    playerBackgrounds: Map<Long, StrikerDossierBackground?> = emptyMap(),
    luxuryPhaseState: State<Float>? = null,
    onLeaderClick: ((Long) -> Unit)? = null
) {
    if (leaders.isEmpty()) return

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(leaders.map { it.id }) {
        revealed = true
    }

    val goldSpec = remember(isDarkTheme) {
        PodiumTierSpec(
            rank = 1,
            pillarHeight = 112.dp,
            avatarSize = 60.dp,
            ringColors = listOf(Color(0xFFFFF3B0), Color(0xFFF59E0B), Color(0xFFB45309)),
            primaryAccent = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309),
            pillarTintTop = if (isDarkTheme) Color(0x42F59E0B) else Color(0x36F59E0B),
            pillarTintBottom = if (isDarkTheme) Color(0x10181B20) else Color(0x14FEF3C7),
            rimColor = if (isDarkTheme) Color(0xCCFDE68A) else Color(0xFFEAB308)
        )
    }
    val silverSpec = remember(isDarkTheme) {
        PodiumTierSpec(
            rank = 2,
            pillarHeight = 82.dp,
            avatarSize = 48.dp,
            ringColors = listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF475569)),
            primaryAccent = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569),
            pillarTintTop = if (isDarkTheme) Color(0x3094A3B8) else Color(0x2E94A3B8),
            pillarTintBottom = if (isDarkTheme) Color(0x0E181B20) else Color(0x12E2E8F0),
            rimColor = if (isDarkTheme) Color(0xB8E2E8F0) else Color(0xFF94A3B8)
        )
    }
    val bronzeSpec = remember(isDarkTheme) {
        PodiumTierSpec(
            rank = 3,
            pillarHeight = 64.dp,
            avatarSize = 44.dp,
            ringColors = listOf(Color(0xFFFED7AA), Color(0xFFD97706), Color(0xFF9A3412)),
            primaryAccent = if (isDarkTheme) Color(0xFFFB923C) else Color(0xFF9A3412),
            pillarTintTop = if (isDarkTheme) Color(0x2EC2410C) else Color(0x26D97706),
            pillarTintBottom = if (isDarkTheme) Color(0x0E181B20) else Color(0x12FFEDD5),
            rimColor = if (isDarkTheme) Color(0xB8FDBA74) else Color(0xFFD97706)
        )
    }

    DashboardOpaqueCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_top3_podium_card"),
        shape = RoundedCornerShape(22.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFF59E0B).copy(alpha = if (isDarkTheme) 0.28f else 0.18f),
                                        Color(0xFFF59E0B).copy(alpha = 0.04f)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = Color(0xFFF59E0B).copy(alpha = 0.50f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = goldSpec.primaryAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Column {
                        Text(
                            text = if (isAr) "منصة المتصدرين" else "Champions Podium",
                            fontSize = 16.sp,
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isAr) "أعلى 3 حسب النقاط الإجمالية" else "Ranked by total score & strikes",
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFF59E0B).copy(alpha = if (isDarkTheme) 0.16f else 0.12f))
                        .border(
                            width = 0.8.dp,
                            color = Color(0xFFF59E0B).copy(alpha = 0.42f),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isAr) "توب 3" else "TOP 3",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSans,
                        color = goldSpec.primaryAccent,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            // Stage area with subtle spotlight halo behind #1
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDarkTheme) {
                                listOf(Color(0xFF0E1419), Color(0xFF121A21))
                            } else {
                                listOf(Color(0xFFF8FAF9), Color(0xFFF1F5F4))
                            }
                        )
                    )
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                    .drawBehind {
                        val glowColor = Color(0xFFF59E0B).copy(alpha = if (isDarkTheme) 0.18f else 0.12f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor, Color.Transparent),
                                center = Offset(size.width * 0.5f, size.height * 0.34f),
                                radius = size.width * 0.42f
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.34f),
                            radius = size.width * 0.42f
                        )
                    }
                    .padding(start = 10.dp, end = 10.dp, top = 16.dp, bottom = 0.dp)
            ) {
                // Keep classic visual Olympic symmetry (#2 left, #1 center, #3 right) in both RTL and LTR
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    when (leaders.size) {
                        1 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                PodiumColumn(
                                    person = leaders[0],
                                    spec = goldSpec,
                                    revealed = revealed,
                                    delayMs = 40,
                                    isDarkTheme = isDarkTheme,
                                    isAr = isAr,
                                    playerBackground = playerBackgrounds[leaders[0].id],
                                    luxuryPhaseState = luxuryPhaseState,
                                    onClick = onLeaderClick?.let { cb -> { cb(leaders[0].id) } },
                                    modifier = Modifier.width(170.dp)
                                )
                            }
                        }

                        2 -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                PodiumColumn(
                                    person = leaders[1],
                                    spec = silverSpec,
                                    revealed = revealed,
                                    delayMs = 110,
                                    isDarkTheme = isDarkTheme,
                                    isAr = isAr,
                                    playerBackground = playerBackgrounds[leaders[1].id],
                                    luxuryPhaseState = luxuryPhaseState,
                                    onClick = onLeaderClick?.let { cb -> { cb(leaders[1].id) } },
                                    modifier = Modifier.weight(1f)
                                )
                                PodiumColumn(
                                    person = leaders[0],
                                    spec = goldSpec,
                                    revealed = revealed,
                                    delayMs = 30,
                                    isDarkTheme = isDarkTheme,
                                    isAr = isAr,
                                    playerBackground = playerBackgrounds[leaders[0].id],
                                    luxuryPhaseState = luxuryPhaseState,
                                    onClick = onLeaderClick?.let { cb -> { cb(leaders[0].id) } },
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                        }

                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                PodiumColumn(
                                    person = leaders[1],
                                    spec = silverSpec,
                                    revealed = revealed,
                                    delayMs = 120,
                                    isDarkTheme = isDarkTheme,
                                    isAr = isAr,
                                    playerBackground = playerBackgrounds[leaders[1].id],
                                    luxuryPhaseState = luxuryPhaseState,
                                    onClick = onLeaderClick?.let { cb -> { cb(leaders[1].id) } },
                                    modifier = Modifier.weight(0.95f)
                                )
                                PodiumColumn(
                                    person = leaders[0],
                                    spec = goldSpec,
                                    revealed = revealed,
                                    delayMs = 20,
                                    isDarkTheme = isDarkTheme,
                                    isAr = isAr,
                                    playerBackground = playerBackgrounds[leaders[0].id],
                                    luxuryPhaseState = luxuryPhaseState,
                                    onClick = onLeaderClick?.let { cb -> { cb(leaders[0].id) } },
                                    modifier = Modifier.weight(1.12f)
                                )
                                PodiumColumn(
                                    person = leaders[2],
                                    spec = bronzeSpec,
                                    revealed = revealed,
                                    delayMs = 200,
                                    isDarkTheme = isDarkTheme,
                                    isAr = isAr,
                                    playerBackground = playerBackgrounds[leaders[2].id],
                                    luxuryPhaseState = luxuryPhaseState,
                                    onClick = onLeaderClick?.let { cb -> { cb(leaders[2].id) } },
                                    modifier = Modifier.weight(0.93f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    person: Individual,
    spec: PodiumTierSpec,
    revealed: Boolean,
    delayMs: Int,
    isDarkTheme: Boolean,
    isAr: Boolean,
    playerBackground: StrikerDossierBackground?,
    luxuryPhaseState: State<Float>?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val riseProgress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 480, delayMillis = delayMs, easing = FastOutSlowInEasing),
        label = "podium_rise_${spec.rank}"
    )

    val initials = remember(person.fullName) { extractLeaderInitials(person.fullName) }
    val ringBrush = remember(spec.ringColors) { Brush.sweepGradient(spec.ringColors) }
    val pillarShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
    val animatedHeight = (spec.pillarHeight * (0.35f + 0.65f * riseProgress)).coerceAtLeast(24.dp)
    val hasLuxuryBg = playerBackground != null
    val cardSeed = remember(person.id) { (person.id and 0x7FFF).toInt() }
    val accentTone = playerBackground?.palette?.accentGlow ?: spec.primaryAccent
    val scoreTextColor = if (hasLuxuryBg) Color.White else palette.inkPrimary
    val labelTextColor = if (hasLuxuryBg) Color.White.copy(alpha = 0.78f) else palette.inkMuted

    Column(
        modifier = modifier
            .alpha(0.35f + 0.65f * riseProgress)
            .minimumInteractiveComponentSize()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .testTag("podium_slot_${spec.rank}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        // Crown badge for #1 champion
        if (spec.rank == 1) {
            Box(
                modifier = Modifier
                    .padding(bottom = 2.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF59E0B).copy(alpha = if (isDarkTheme) 0.24f else 0.16f))
                    .border(0.8.dp, spec.rimColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = if (isAr) "المركز الأول" else "First place champion",
                    tint = spec.primaryAccent,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Metallic Avatar Medallion
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(spec.avatarSize)
                    .clip(CircleShape)
                    .background(
                        if (hasLuxuryBg) {
                            Brush.verticalGradient(
                                colors = listOf(playerBackground!!.palette.midTone, playerBackground.palette.deepBase)
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = if (isDarkTheme) {
                                    listOf(Color(0xFF1F2933), Color(0xFF11181F))
                                } else {
                                    listOf(Color(0xFFFFFFFF), Color(0xFFEEF2F4))
                                }
                            )
                        }
                    )
                    .border(
                        width = if (spec.rank == 1) 3.dp else 2.2.dp,
                        brush = ringBrush,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    fontSize = if (spec.rank == 1) 18.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = if (hasLuxuryBg) playerBackground!!.palette.accentGlow else spec.primaryAccent
                )
            }

            // Rank pill overlapping bottom of medallion
            Box(
                modifier = Modifier
                    .offset(y = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(spec.ringColors[1], spec.ringColors[2])
                        )
                    )
                    .border(1.dp, if (isDarkTheme) Color(0xFF10161C) else Color.White, RoundedCornerShape(50))
                    .padding(horizontal = 7.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#${spec.rank}",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PlusJakartaSans,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Name
        Text(
            text = person.fullName,
            fontSize = if (spec.rank == 1) 12.5.sp else 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlusJakartaSans,
            color = palette.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Stepped Architectural Pedestal Pillar (with player's luxury background when unlocked!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedHeight)
                .clip(pillarShape)
                .drawBehind {
                    if (playerBackground != null) {
                        drawStrikerRecordLuxuryCardBackdrop(
                            background = playerBackground,
                            phase = luxuryPhaseState?.value ?: 0.24f,
                            seedIndex = cardSeed,
                            isGridCard = true
                        )
                    } else {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(spec.pillarTintTop, spec.pillarTintBottom)
                            )
                        )
                    }
                }
                .border(
                    width = if (hasLuxuryBg) 1.2.dp else 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            spec.rimColor.copy(alpha = if (hasLuxuryBg) 0.90f else 0.72f),
                            if (hasLuxuryBg) playerBackground!!.palette.borderColor.copy(alpha = 0.45f) else Color.Transparent
                        )
                    ),
                    shape = pillarShape
                )
        ) {
            // Crisp specular top bar
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                spec.rimColor.copy(alpha = 0.25f),
                                spec.rimColor,
                                spec.rimColor.copy(alpha = 0.25f)
                            )
                        )
                    )
            )

            // Large translucent rank numeral inside pedestal
            Text(
                text = "${spec.rank}",
                fontSize = if (spec.rank == 1) 46.sp else 36.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                color = (if (hasLuxuryBg) Color.White else spec.primaryAccent).copy(alpha = if (isDarkTheme || hasLuxuryBg) 0.18f else 0.14f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 6.dp)
            )

            // Score + Strikes inside the pedestal
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (spec.rank == 1) 14.dp else 9.dp, start = 4.dp, end = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "${person.totalScore.toInt()}",
                    fontSize = if (spec.rank == 1) 18.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = scoreTextColor,
                    maxLines = 1
                )
                Text(
                    text = if (isAr) "نقطة" else "PTS",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = labelTextColor,
                    letterSpacing = 0.8.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (hasLuxuryBg) {
                                playerBackground!!.palette.deepBase.copy(alpha = 0.72f)
                            } else {
                                spec.primaryAccent.copy(alpha = if (isDarkTheme) 0.16f else 0.12f)
                            }
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = accentTone,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = "${person.strikeCount}",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = accentTone
                    )
                }
            }
        }
    }
}

private fun extractLeaderInitials(rawName: String): String {
    val parts = rawName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}
