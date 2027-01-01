package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.deviations.BiologicalTier
import com.example.data.deviations.DeviationsManager
import com.example.ui.theme.DayCyan
import com.example.ui.theme.EditorialOutlinedCapsuleButton
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import androidx.compose.ui.draw.drawWithContent

/**
 * Pulsing Cyber Warning Bar: Reflects immediate system hazard or celestial resonance
 */
@Composable
fun PulsingCyberWarningBar(
    isDarkTrack: Boolean,
    flameScore: Double,
    darkRankTitle: String,
    lightRankTitle: String,
    gripProgress: Float,
    approachProgress: Float,
    strobe: Float = 0.7f,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    isAr: Boolean = false,
    strobeProvider: (() -> Float)? = null
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isSanctified = !isDarkTrack && flameScore >= 19990.0
    val isOverload = isDarkTrack && flameScore <= 0.0

    val primaryAccent = when {
        isDarkTrack -> palette.crimsonAccent
        isSanctified -> if (isDarkTheme) Color(0xFFE0F2FE) else DayCyan
        else -> palette.verifiedEmerald
    }

    val statusTag = when {
        isOverload -> if (isAr) "تجاوز حرج" else "SYSTEM OVERLOAD"
        isDarkTrack -> if (isAr) "تحذير الظلال" else "SHADOW HAZARD"
        isSanctified -> if (isAr) "نور ماسي خالص" else "PURE DIAMOND LIGHT"
        else -> if (isAr) "رنين سماوي" else "CELESTIAL HARMONY"
    }

    val warningText = when {
        isOverload -> stringResource(R.string.deviations_baphomet_overload)
        isDarkTrack -> stringResource(
            R.string.deviations_warning_shadow_hazard,
            (gripProgress * 100).toInt(),
            darkRankTitle
        )
        isSanctified -> stringResource(R.string.deviations_gabriel_ascension)
        else -> stringResource(
            R.string.deviations_harmonic_resonance,
            (approachProgress * 100).toInt(),
            lightRankTitle
        )
    }

    val barShape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = barShape,
                ambientColor = Color(0x12000000),
                spotColor = Color(0x16000000)
            )
            .clip(barShape)
            .background(palette.cardBackground)
            .drawWithContent {
                drawContent()
                val s = strobeProvider?.invoke() ?: strobe
                val strokePx = 1.dp.toPx()
                val r = 18.dp.toPx()
                drawRoundRect(
                    color = primaryAccent.copy(alpha = (0.28f + 0.32f * s).coerceIn(0f, 1f)),
                    topLeft = androidx.compose.ui.geometry.Offset(strokePx / 2f, strokePx / 2f),
                    size = androidx.compose.ui.geometry.Size(size.width - strokePx, size.height - strokePx),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx)
                )
            }
            .padding(horizontal = 13.dp, vertical = 11.dp)
            .testTag("deviations_warning_bar")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(primaryAccent.copy(alpha = if (isDarkTheme) 0.18f else 0.12f))
                    .border(1.dp, primaryAccent.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDarkTrack) Icons.Default.Warning else Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = primaryAccent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = statusTag,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    letterSpacing = 1.2.sp,
                    color = primaryAccent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = warningText,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkPrimary
                )
            }
        }
    }
}

/**
 * Luxury Cyber-Frame HUD for 50-Tier Biological System
 */
@Composable
fun LuxuryCyberRankFrame(
    tier: BiologicalTier,
    currentScore: Double,
    currentLang: String = "ar",
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onInspectAllTiers: () -> Unit
) {
    val isAr = currentLang == "ar"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cyber_rank_frame"),
        cornerRadius = 24.dp,
        contentPadding = 18.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditorialPillBadge(
                    text = if (isAr) "المستوى ${tier.index} / 50" else "TIER ${tier.index} / 50",
                    palette = palette,
                    dotColor = palette.verifiedEmerald
                )

                EditorialOutlinedCapsuleButton(
                    text = if (isAr) "كافة المستويات" else "All Tiers",
                    onClick = onInspectAllTiers,
                    icon = Icons.Default.Visibility,
                    palette = palette
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = tier.title,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                color = palette.inkPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            val nextScore = tier.maxScore
            val ptsToNext = (nextScore - currentScore).coerceAtLeast(0.0)
            Text(
                text = if (ptsToNext > 0) {
                    if (isAr) "المستوى التالي بعد ${ptsToNext.toInt()} نقطة" else "Next tier in ${ptsToNext.toInt()} pts"
                } else {
                    if (isAr) "وصلت إلى القمة المطلقة!" else "Absolute peak reached!"
                },
                fontSize = 11.5.sp,
                fontFamily = PlusJakartaSans,
                color = palette.inkMuted
            )

            Spacer(modifier = Modifier.height(14.dp))

            val tierProgress = ((currentScore - tier.minScore) / (tier.maxScore - tier.minScore)).toFloat().coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.dividerColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(tierProgress)
                        .height(6.dp)
                        .background(
                            Brush.horizontalGradient(listOf(palette.verifiedEmerald, cyanAccent))
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BiologicalTiersModalSheet(
    bioTier: BiologicalTier,
    isAr: Boolean,
    palette: EditorialProfilePalette,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.cardBackground,
        tonalElevation = 12.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("deviations_all_tiers_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.deviations_inspect_tiers),
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        fontSize = 20.sp,
                        color = palette.inkPrimary
                    )
                    Text(
                        text = if (isAr) {
                            "تدرّج المستويات البيولوجية من الأنثى المطلقة (1) إلى هرقل (50)"
                        } else {
                            "Progression from Absolute Feminine (1) to Hercules (50)"
                        },
                        fontSize = 11.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkMuted
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.softSurface)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isAr) "إغلاق" else "Close",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val listState = rememberLazyListState(initialFirstVisibleItemIndex = (bioTier.index - 3).coerceAtLeast(0))
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tierList = if (isAr) DeviationsManager.BIOLOGICAL_50_TIERS else DeviationsManager.BIOLOGICAL_50_TIERS_EN
                itemsIndexed(tierList) { idx, name ->
                    val tierNum = idx + 1
                    val isCurrent = tierNum == bioTier.index
                    val step = DeviationsManager.MAX_FLAME / 50.0
                    val minSc = (idx * step).toInt()
                    val maxSc = ((idx + 1) * step).toInt()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isCurrent) palette.sagePillBg else palette.softSurface)
                            .border(
                                if (isCurrent) 1.4.dp else 1.dp,
                                if (isCurrent) palette.verifiedEmerald else palette.cardBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (isCurrent) palette.ctaBackground else palette.cardBackground)
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$tierNum",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlusJakartaSans,
                                    color = if (isCurrent) palette.ctaContent else palette.inkPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    fontFamily = PlayfairDisplay,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = if (isAr) "$minSc - $maxSc نقطة" else "$minSc - $maxSc PTS",
                                    fontSize = 10.5.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkMuted
                                )
                            }
                        }

                        if (isCurrent) {
                            EditorialPillBadge(
                                text = if (isAr) "المستوى الحالي" else "Current Tier",
                                palette = palette,
                                dotColor = palette.verifiedEmerald
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DualTrackRankLadderSheet(
    isDarkTrack: Boolean,
    flameScore: Double,
    currentLang: String,
    isAr: Boolean,
    darkRankIndex: Int,
    lightRankIndex: Int,
    roseAccent: Color,
    palette: EditorialProfilePalette,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.cardBackground,
        tonalElevation = 12.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        var showDarkTrackTab by remember(isDarkTrack) { mutableStateOf(isDarkTrack) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("deviations_rank_ladder_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (currentLang) {
                            "ar" -> "سلم الرتب المزدوج (20 + 20)"
                            "fr" -> "Hiérarchie double (20 + 20)"
                            else -> "Dual Track 20-Rank Ladder"
                        },
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        fontSize = 20.sp,
                        color = palette.inkPrimary
                    )
                    Text(
                        text = when (currentLang) {
                            "ar" -> "نقاطك الحالية: ${flameScore.toInt()} • الفارق والرتبة القادمة"
                            "fr" -> "Score actuel : ${flameScore.toInt()} • Prochain palier"
                            else -> "Current Score: ${flameScore.toInt()} • Track threshold & delta"
                        },
                        fontSize = 11.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.softSurface)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isAr) "إغلاق" else "Close",
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (showDarkTrackTab) palette.ctaBackground else palette.softSurface)
                        .border(
                            1.dp,
                            if (showDarkTrackTab) palette.ctaBackground else palette.cardBorder,
                            RoundedCornerShape(50)
                        )
                        .clickable { showDarkTrackTab = true }
                        .testTag("ladder_tab_dark"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (currentLang) {
                            "ar" -> "مسار الظلال (0 - 2K)"
                            "fr" -> "Ombre (0 - 2K)"
                            else -> "Shadow (0 - 2K)"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = if (showDarkTrackTab) palette.ctaContent else palette.inkSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (!showDarkTrackTab) palette.ctaBackground else palette.softSurface)
                        .border(
                            1.dp,
                            if (!showDarkTrackTab) palette.ctaBackground else palette.cardBorder,
                            RoundedCornerShape(50)
                        )
                        .clickable { showDarkTrackTab = false }
                        .testTag("ladder_tab_light"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (currentLang) {
                            "ar" -> "مسار النور (2K - 20K)"
                            "fr" -> "Lumière (2K - 20K)"
                            else -> "Light (2K - 20K)"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = if (!showDarkTrackTab) palette.ctaContent else palette.inkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showDarkTrackTab) {
                    val darkTitles = if (isAr) DeviationsManager.DARK_RANKS else DeviationsManager.DARK_RANKS_EN
                    val step = DeviationsManager.DARK_THRESHOLD / 20.0
                    itemsIndexed(darkTitles) { idx, title ->
                        val rankNum = idx + 1
                        val minSc = (DeviationsManager.DARK_THRESHOLD - (idx + 1) * step).coerceAtLeast(0.0).toInt()
                        val maxSc = (DeviationsManager.DARK_THRESHOLD - idx * step).toInt()
                        val isCurrent = isDarkTrack && rankNum == darkRankIndex
                        val rowAccent = roseAccent
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isCurrent) palette.sagePillBg else palette.softSurface)
                                .border(
                                    if (isCurrent) 1.4.dp else 1.dp,
                                    if (isCurrent) rowAccent else palette.cardBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (isCurrent) rowAccent else palette.cardBackground)
                                        .border(1.dp, palette.cardBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$rankNum",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlusJakartaSans,
                                        color = if (isCurrent) Color.White else palette.inkPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        fontFamily = PlayfairDisplay,
                                        color = if (isCurrent) rowAccent else palette.inkPrimary
                                    )
                                    Text(
                                        text = if (isAr) "$minSc - $maxSc نقطة" else "$minSc - $maxSc PTS",
                                        fontSize = 10.5.sp,
                                        fontFamily = PlusJakartaSans,
                                        color = palette.inkMuted
                                    )
                                }
                            }
                            val ptsDelta = (flameScore - maxSc).toInt()
                            Text(
                                text = when {
                                    isCurrent -> if (isAr) "الحالي" else "Active"
                                    isDarkTrack && flameScore > maxSc -> if (isAr) "-$ptsDelta نقطة" else "-$ptsDelta pts"
                                    else -> if (isAr) "تم تجاوزه" else "Passed"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = if (isCurrent) rowAccent else palette.inkSecondary
                            )
                        }
                    }
                } else {
                    val lightTitles = if (isAr) DeviationsManager.LIGHT_RANKS else DeviationsManager.LIGHT_RANKS_EN
                    val step = (DeviationsManager.MAX_FLAME - 2001.0) / 20.0
                    itemsIndexed(lightTitles) { idx, title ->
                        val rankNum = idx + 1
                        val minSc = (2001.0 + idx * step).toInt()
                        val maxSc = (2001.0 + (idx + 1) * step).toInt()
                        val isCurrent = !isDarkTrack && rankNum == lightRankIndex
                        val rowAccent = palette.verifiedEmerald
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isCurrent) palette.sagePillBg else palette.softSurface)
                                .border(
                                    if (isCurrent) 1.4.dp else 1.dp,
                                    if (isCurrent) rowAccent else palette.cardBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (isCurrent) palette.ctaBackground else palette.cardBackground)
                                        .border(1.dp, palette.cardBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$rankNum",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlusJakartaSans,
                                        color = if (isCurrent) palette.ctaContent else palette.inkPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        fontFamily = PlayfairDisplay,
                                        color = palette.inkPrimary
                                    )
                                    Text(
                                        text = if (isAr) "$minSc - $maxSc نقطة" else "$minSc - $maxSc PTS",
                                        fontSize = 10.5.sp,
                                        fontFamily = PlusJakartaSans,
                                        color = palette.inkMuted
                                    )
                                }
                            }
                            val needPts = (minSc - flameScore).toInt().coerceAtLeast(0)
                            Text(
                                text = when {
                                    isCurrent -> if (isAr) "الحالي" else "Active"
                                    flameScore < minSc -> if (isAr) "+$needPts نقطة" else "+$needPts pts"
                                    else -> "✓"
                                },
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = if (isCurrent) rowAccent else if (flameScore >= minSc) palette.verifiedEmerald else palette.inkSecondary
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
