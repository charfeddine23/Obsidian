package com.example.ui.screens

import android.view.SoundEffectConstants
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.profile.ProfileManager
import com.example.data.profile.TitleItem
import com.example.ui.components.DynamicStrikerNameCrest
import com.example.ui.theme.EditorialCapsuleButton
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialOutlinedCapsuleButton
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.util.HapticHelper

@Composable
internal fun TitlesManagerHeroCard(
    equippedTitle: TitleItem,
    equippedFrameTitle: TitleItem,
    unlockedCount: Int,
    totalCount: Int,
    progressRatio: Float,
    activeRarityColor: Color,
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    palette: EditorialProfilePalette
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(palette.cardBackground)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeRarityColor.copy(alpha = if (isDarkTheme) 0.22f else 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.15f),
                        radius = size.maxDimension * 0.72f
                    ),
                    radius = size.maxDimension * 0.72f,
                    center = Offset(size.width * 0.85f, size.height * 0.15f)
                )
            }
            .border(1.dp, activeRarityColor.copy(alpha = 0.40f), RoundedCornerShape(24.dp))
            .padding(18.dp)
            .testTag("titles_manager_hero_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(activeRarityColor.copy(alpha = 0.16f))
                        .border(1.2.dp, activeRarityColor.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MilitaryTech,
                        contentDescription = null,
                        tint = activeRarityColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isAr -> "اختيار وتفعيل اللقب"
                            isFr -> "Choix et activation du titre"
                            else -> "Choose & Activate Title"
                        },
                        fontSize = 19.sp,
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary
                    )
                    Text(
                        text = when {
                            isAr -> "الألقاب مستقلة عن الإطارات ويمكن تفعيل أي لقب مفتوح مباشرة."
                            isFr -> "Les titres sont indépendants des cadres et s'activent librement."
                            else -> "Titles are independent from frames; activate any unlocked title freely."
                        },
                        fontSize = 11.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary
                    )
                }
            }

            // Unlock Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isAr -> "تقدم فتح الألقاب"
                            isFr -> "Progression des titres"
                            else -> "Unlock Progress"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkMuted
                    )
                    Text(
                        text = "${(progressRatio * 100).toInt()}%  •  $unlockedCount / $totalCount",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkPrimary
                    )
                }
                LinearProgressIndicator(
                    progress = { progressRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = palette.verifiedEmerald,
                    trackColor = palette.softSurface,
                    strokeCap = StrokeCap.Round
                )
            }

            // Currently Equipped Title Banner
            EditorialInnerPanel(
                palette = palette,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("titles_manager_equipped_title_banner"),
                cornerRadius = 16.dp,
                contentPadding = 12.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isAr -> "اللقب النشط حالياً"
                                isFr -> "Titre actif"
                                else -> "Currently Active Title"
                            },
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkMuted
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = equippedTitle.getLocalizedTitle(currentLang),
                            fontSize = 16.sp,
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            color = if (equippedTitle.id != 0) activeRarityColor else palette.inkSecondary,
                            modifier = Modifier.testTag("titles_manager_equipped_title_text")
                        )
                        if (equippedTitle.id != 0 && equippedTitle.getLocalizedDescription(currentLang).isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = equippedTitle.getLocalizedDescription(currentLang),
                                fontSize = 11.sp,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (equippedTitle.id != 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        EditorialOutlinedCapsuleButton(
                            text = when {
                                isAr -> "إلغاء اللقب"
                                isFr -> "Désactiver"
                                else -> "Clear"
                            },
                            icon = Icons.Default.Close,
                            onClick = {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                ProfileManager.deactivateTitle(context)
                            },
                            palette = palette,
                            testTag = "titles_manager_deactivate_title_btn"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (equippedFrameTitle.id == 0) {
                        EditorialPillBadge(
                            text = when {
                                isAr -> "الإطار: معطّل (لقب بدون إطار)"
                                isFr -> "Cadre : Désactivé (Titre seul)"
                                else -> "Frame: Disabled (Title Only)"
                            },
                            palette = palette,
                            dotColor = palette.verifiedEmerald,
                            modifier = Modifier.testTag("titles_manager_no_frame_badge")
                        )
                    } else {
                        Text(
                            text = when {
                                isAr -> "إطار الصورة: ${equippedFrameTitle.getLocalizedTitle(currentLang)}"
                                isFr -> "Cadre actuel : ${equippedFrameTitle.getLocalizedTitle(currentLang)}"
                                else -> "Home Frame: ${equippedFrameTitle.getLocalizedTitle(currentLang)}"
                            },
                            fontSize = 11.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Medium,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    ProfileManager.deactivateFrame(context)
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("titles_manager_disable_frame_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    isAr -> "بدون إطار"
                                    isFr -> "Sans cadre"
                                    else -> "Without Frame"
                                },
                                fontSize = 11.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                color = palette.crimsonAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TitlesManagerRowCard(
    title: TitleItem,
    currentLang: String,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    strikerName: String?,
    onActivate: () -> Unit
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val rarityColor = title.rarity.adaptiveColor(isDarkTheme)

    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("titles_manager_card_${title.id}"),
        cornerRadius = 18.dp,
        contentPadding = 14.dp,
        borderColor = when {
            isEquipped -> palette.verifiedEmerald.copy(alpha = 0.80f)
            isUnlocked -> palette.cardBorder
            else -> palette.cardBorder.copy(alpha = 0.55f)
        },
        onClick = if (isUnlocked && !isEquipped) onActivate else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (isUnlocked) rarityColor.copy(alpha = 0.14f) else palette.softSurface)
                        .border(
                            1.2.dp,
                            if (isUnlocked) rarityColor else palette.cardBorder,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isUnlocked) Icons.Default.MilitaryTech else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (isUnlocked) rarityColor else palette.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    if (isUnlocked && !strikerName.isNullOrBlank()) {
                        DynamicStrikerNameCrest(
                            strikerName = strikerName,
                            title = title,
                            isDarkTheme = isDarkTheme,
                            compact = true
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title.getLocalizedTitle(currentLang),
                            fontSize = 14.5.sp,
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            color = if (isUnlocked) palette.inkPrimary else palette.inkMuted,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        EditorialPillBadge(
                            text = if (isAr) title.rarity.labelAr else title.rarity.labelEn,
                            palette = palette,
                            backgroundColor = rarityColor.copy(alpha = 0.12f),
                            textColor = rarityColor,
                            borderColor = rarityColor.copy(alpha = 0.35f)
                        )
                    }
                    if (!isUnlocked && title.unlockStation != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when {
                                isAr -> "يُفتح عند المحطة #${title.unlockStation}"
                                isFr -> "Débloqué à la Station #${title.unlockStation}"
                                else -> "Unlocks at Station #${title.unlockStation}"
                            },
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
                        )
                    }
                    if (title.getLocalizedDescription(currentLang).isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = title.getLocalizedDescription(currentLang),
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = if (isUnlocked) palette.inkSecondary else palette.inkMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            when {
                isEquipped -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.sagePillBg)
                            .border(1.dp, palette.verifiedEmerald, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("titles_manager_title_active_${title.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = palette.verifiedEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "مفعّل"
                                isFr -> "Actif"
                                else -> "Active"
                            },
                            fontSize = 11.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = palette.verifiedEmerald
                        )
                    }
                }

                isUnlocked -> {
                    EditorialCapsuleButton(
                        text = when {
                            isAr -> "تفعيل"
                            isFr -> "Activer"
                            else -> "Activate"
                        },
                        onClick = onActivate,
                        palette = palette,
                        testTag = "titles_manager_activate_title_${title.id}"
                    )
                }

                else -> {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = when {
                            isAr -> "مقفل"
                            isFr -> "Verrouillé"
                            else -> "Locked"
                        },
                        tint = palette.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
