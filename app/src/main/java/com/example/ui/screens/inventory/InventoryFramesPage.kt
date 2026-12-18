package com.example.ui.screens.inventory

import android.view.SoundEffectConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.profile.AvatarItem
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.profile.TitleFrameCatalog
import com.example.data.profile.TitleItem
import com.example.ui.components.ObsidianAvatarMedia
import com.example.ui.components.TitleAvatarFrame
import com.example.ui.components.TitleFramePreviewBadge
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.util.HapticHelper

private enum class FramesUnlockFilter {
    ALL,
    UNLOCKED,
    LOCKED
}

@Composable
fun FramesSubPage(
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    unlockedTitleIds: Set<Int>,
    equippedFrameTitle: TitleItem,
    equippedAvatar: AvatarItem,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onShowTooltip: (InventoryTooltipSpec) -> Unit,
    googlePhotoUrl: String? = null,
    useGoogleAccountPhoto: Boolean = true
) {
    val context = LocalContext.current
    val view = LocalView.current

    val catalogFrames = remember {
        ProfileMasterInventory.MASTER_TITLES +
            ProfileMasterInventory.MILESTONE_PEAK_TITLE +
            ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES
    }

    // Always place UNLOCKED frames first, sorted from strongest/most luxurious unlocked frame down,
    // followed by locked frames in catalog progression order.
    val sortedFrames = remember(catalogFrames, unlockedTitleIds) {
        val unlockedList = catalogFrames
            .filter { unlockedTitleIds.contains(it.id) }
            .sortedByDescending { ProfileManager.titleStrengthKey(it) }
        val lockedList = catalogFrames
            .filter { !unlockedTitleIds.contains(it.id) }
        unlockedList + lockedList
    }

    var unlockFilter by remember { mutableStateOf(FramesUnlockFilter.ALL) }
    val filteredFrames = remember(sortedFrames, unlockedTitleIds, unlockFilter) {
        when (unlockFilter) {
            FramesUnlockFilter.ALL -> sortedFrames
            FramesUnlockFilter.UNLOCKED -> sortedFrames.filter { unlockedTitleIds.contains(it.id) }
            FramesUnlockFilter.LOCKED -> sortedFrames.filter { !unlockedTitleIds.contains(it.id) }
        }
    }

    val scaffoldPadding = LocalScaffoldContentPadding.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val frameAccent = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309)

    val activeFrameSpec = remember(equippedFrameTitle.id) {
        TitleFrameCatalog.frameForTitle(equippedFrameTitle)
    }
    val activeSummary = if (equippedFrameTitle.id == 0) {
        locText(currentLang, "الحالة: معطّل", "Statut : Désactivé", "Status: Disabled")
    } else {
        locText(
            currentLang,
            "المفعّل: ${activeFrameSpec.getLocalizedFrameName(currentLang)}",
            "Actif : ${activeFrameSpec.getLocalizedFrameName(currentLang)}",
            "Active: ${activeFrameSpec.getLocalizedFrameName(currentLang)}"
        )
    }
    val unlockedCount = remember(catalogFrames, unlockedTitleIds) {
        catalogFrames.count { unlockedTitleIds.contains(it.id) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .testTag("inv_subpage_frames"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 12.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SubPageTopBar(
                title = locText(currentLang, "الإطارات", "Cadres", "Frames"),
                subtitle = locText(
                    currentLang,
                    "المفتوحة: $unlockedCount / ${catalogFrames.size} • $activeSummary",
                    "Débloqués : $unlockedCount / ${catalogFrames.size} • $activeSummary",
                    "Unlocked: $unlockedCount / ${catalogFrames.size} • $activeSummary"
                ),
                accentColor = frameAccent,
                icon = Icons.Default.AutoAwesome,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                isHapticEnabled = isHapticEnabled,
                onBack = onBack,
                onOpenGuide = onOpenGuide
            )
        }

        item {
            FramesUnlockFilterRow(
                selected = unlockFilter,
                onSelect = { unlockFilter = it },
                currentLang = currentLang,
                accentColor = frameAccent,
                isDarkTheme = isDarkTheme,
                allCount = catalogFrames.size,
                unlockedCount = unlockedCount
            )
        }

        items(
            items = filteredFrames.chunked(2),
            key = { row -> row.joinToString("_") { "frame_${it.id}" } }
        ) { rowTitles ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowTitles.forEach { titleItem ->
                    val isUnlocked = unlockedTitleIds.contains(titleItem.id)
                    val isActive = isUnlocked && equippedFrameTitle.id == titleItem.id

                    InventoryFrameCard(
                        title = titleItem,
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        isUnlocked = isUnlocked,
                        isActive = isActive,
                        equippedAvatar = equippedAvatar,
                        googlePhotoUrl = googlePhotoUrl,
                        useGoogleAccountPhoto = useGoogleAccountPhoto,
                        onActivate = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            ProfileManager.activateFrame(context, titleItem.id)
                        },
                        onDeactivate = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            ProfileManager.deactivateFrame(context)
                        },
                        onLongPress1s = {
                            onShowTooltip(InventoryTooltipFactory.forFrame(titleItem, currentLang, isUnlocked))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                if (rowTitles.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun InventoryFrameCard(
    title: TitleItem,
    currentLang: String,
    isDarkTheme: Boolean,
    isUnlocked: Boolean,
    isActive: Boolean,
    equippedAvatar: AvatarItem,
    googlePhotoUrl: String?,
    useGoogleAccountPhoto: Boolean,
    onActivate: () -> Unit,
    onDeactivate: () -> Unit,
    onLongPress1s: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val frameSpec = remember(title.id) { TitleFrameCatalog.frameForTitle(title) }
    val frameAccent = readableInventoryAccent(frameSpec.primaryColor(isDarkTheme), isDarkTheme)
    val activeEmerald = palette.verifiedEmerald
    val tierLabel = frameSpec.tier.getLocalizedLabel(currentLang)

    val unlockRequirementText = when {
        isActive -> locText(currentLang, "مفعّل الآن على صورة الرئيسية", "Actif sur l'avatar Accueil", "Active on Home avatar")
        isUnlocked -> locText(currentLang, "مفتوح • جاهز للتفعيل", "Débloqué • Prêt à activer", "Unlocked • Ready to activate")
        title.id == ProfileMasterInventory.MILESTONE_PEAK_TITLE.id -> locText(
            currentLang,
            "20,000 نقطة شعلة",
            "20 000 pts Flamme",
            "20,000 Flame Score"
        )
        title.id == ProfileMasterInventory.TITLE_ID_TRIPLE_SAME_STRIKER -> locText(
            currentLang,
            "3 ضربات/نفس الشخص باليوم",
            "3 strikes / même pers.",
            "3 strikes same person/day"
        )
        title.id == ProfileMasterInventory.TITLE_ID_QUAD_SAME_STRIKER -> locText(
            currentLang,
            "4 ضربات/نفس الشخص باليوم",
            "4 strikes / même pers.",
            "4 strikes same person/day"
        )
        title.id == ProfileMasterInventory.TITLE_ID_PENTA_SAME_STRIKER -> locText(
            currentLang,
            "5 ضربات/نفس الشخص باليوم",
            "5 strikes / même pers.",
            "5 strikes same person/day"
        )
        title.id == ProfileMasterInventory.TITLE_ID_CHOKED_COBRA -> locText(
            currentLang,
            "Deflame ×5 خلال 24 ساعة",
            "Deflame ×5 en 24h",
            "Deflame 5x in 24h"
        )
        title.id == ProfileMasterInventory.TITLE_ID_MAIDENS_TORMENTOR -> locText(
            currentLang,
            "Girl ×5 خلال 24 ساعة",
            "Girl ×5 en 24h",
            "Girl 5x in 24h"
        )
        title.id == ProfileMasterInventory.TITLE_ID_ZONE_OVERLORD -> locText(
            currentLang,
            "3 مناطق أو 5 مواقع/منطقة",
            "3 zones ou 5 lieux/zone",
            "3 regions or 5 pins/region"
        )
        title.id == ProfileMasterInventory.TITLE_ID_MIDNIGHT_PHANTOM -> locText(
            currentLang,
            "3 ضربات (00:00 – 03:59)",
            "3 strikes (00h – 04h)",
            "3 strikes (00:00–03:59)"
        )
        title.id == ProfileMasterInventory.TITLE_ID_PHOENIX_REBORN -> locText(
            currentLang,
            "الانبعاث أو بعد التحميل الزائد",
            "Résurgence ou après surcharge",
            "Rebirth or Overload recovery"
        )
        title.id == ProfileMasterInventory.TITLE_ID_GLACIAL_SOVEREIGN -> locText(
            currentLang,
            "10 إجراءات تبريد وحماية",
            "10 actions Cryo/Bouclier",
            "10 Shield/Cryo/Deflame uses"
        )
        title.id == ProfileMasterInventory.TITLE_ID_VARIETY_STRIKER -> locText(
            currentLang,
            "5 أشخاص مختلفين بيوم واحد",
            "5 pers. différentes / jour",
            "5 distinct targets / day"
        )
        title.id == ProfileMasterInventory.TITLE_ID_FIRST_STRIKE_APEX -> locText(
            currentLang,
            "5 مواقع First Strike موثقة",
            "5 lieux 1er Strike épinglés",
            "5 First Strike pins mapped"
        )
        title.unlockStation != null -> locText(
            currentLang,
            "المحطة #${title.unlockStation}",
            "Station #${title.unlockStation}",
            "Station #${title.unlockStation}"
        )
        else -> locText(currentLang, "مقفل", "Verrouillé", "Locked")
    }

    val cardShape = RoundedCornerShape(22.dp)
    LongPressTooltipContainer(onLongPress1s = onLongPress1s, modifier = modifier) { isHolding, progress ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .heightIn(min = 200.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = cardShape,
                    ambientColor = Color(0x14000000),
                    spotColor = Color(0x18000000)
                )
                .clip(cardShape)
                .background(palette.cardBackground)
                .border(
                    width = if (isActive) 1.6.dp else 1.dp,
                    color = if (isActive) activeEmerald else palette.cardBorder,
                    shape = cardShape
                )
                .testTag("inv_frame_card_${title.id}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    if (isUnlocked) {
                        Box(
                            modifier = Modifier.size(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TitleAvatarFrame(
                                title = title,
                                size = 54.dp,
                                isDarkTheme = isDarkTheme,
                                wingSpreadFactor = 0.65f,
                                tagPrefix = "inv_frame_preview"
                            ) { portraitSize ->
                                Box(
                                    modifier = Modifier
                                        .size(portraitSize)
                                        .clip(CircleShape)
                                        .background(palette.sagePillBg)
                                        .border(1.dp, palette.cardBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ObsidianAvatarMedia(
                                        avatar = equippedAvatar,
                                        googlePhotoUrl = googlePhotoUrl,
                                        useGoogleAccountPhoto = useGoogleAccountPhoto,
                                        contentDescription = frameSpec.getLocalizedFrameName(currentLang),
                                        iconTint = frameAccent,
                                        iconSize = portraitSize * 0.52f,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    } else {
                        TitleFramePreviewBadge(
                            title = title,
                            isUnlocked = false,
                            size = 44.dp,
                            isDarkTheme = isDarkTheme
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    EditorialPillBadge(
                        text = if (isActive) {
                            locText(currentLang, "مفعّل", "Actif", "Active")
                        } else {
                            tierLabel
                        },
                        palette = palette,
                        backgroundColor = when {
                            isActive -> activeEmerald.copy(alpha = 0.14f)
                            isUnlocked -> palette.sagePillBg
                            else -> palette.softSurface
                        },
                        textColor = when {
                            isActive -> activeEmerald
                            isUnlocked -> frameAccent
                            else -> palette.inkMuted
                        },
                        borderColor = if (isActive) activeEmerald.copy(alpha = 0.45f) else palette.cardBorder,
                        dotColor = if (isActive) activeEmerald else null
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column {
                    Text(
                        text = frameSpec.getLocalizedFrameName(currentLang),
                        fontSize = 14.sp,
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        color = if (isUnlocked) palette.inkPrimary else palette.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = title.getLocalizedTitle(currentLang),
                        fontSize = 10.5.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isUnlocked) frameAccent else palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = unlockRequirementText,
                        fontSize = 10.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isActive -> activeEmerald
                            isUnlocked -> palette.inkSecondary
                            else -> palette.inkMuted
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                when {
                    isActive -> {
                        OutlinedButton(
                            onClick = onDeactivate,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            border = BorderStroke(1.2.dp, palette.crimsonAccent.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("inv_deactivate_frame_${title.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = palette.crimsonAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = locText(currentLang, "تعطيل", "Désactiver", "Deactivate"),
                                fontSize = 11.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                color = palette.crimsonAccent,
                                maxLines = 1
                            )
                        }
                    }

                    isUnlocked -> {
                        Button(
                            onClick = onActivate,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ctaBackground,
                                contentColor = palette.ctaContent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("inv_activate_frame_${title.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = locText(currentLang, "تفعيل", "Activer", "Activate"),
                                fontSize = 11.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    else -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(50))
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                                .testTag("inv_frame_locked_${title.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = locText(currentLang, "مقفل", "Verrouillé", "Locked"),
                                fontSize = 10.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (isHolding) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(progress)
                        .height(3.dp)
                        .background(palette.ctaBackground)
                )
            }
        }
    }
}

@Composable
private fun FramesUnlockFilterRow(
    selected: FramesUnlockFilter,
    onSelect: (FramesUnlockFilter) -> Unit,
    currentLang: String,
    accentColor: Color,
    isDarkTheme: Boolean,
    allCount: Int,
    unlockedCount: Int
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val lockedCount = (allCount - unlockedCount).coerceAtLeast(0)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val options = listOf(
            FramesUnlockFilter.ALL to locText(currentLang, "الكل ($allCount)", "Tous ($allCount)", "All ($allCount)"),
            FramesUnlockFilter.UNLOCKED to locText(currentLang, "المفتوحة ($unlockedCount)", "Débloqués ($unlockedCount)", "Unlocked ($unlockedCount)"),
            FramesUnlockFilter.LOCKED to locText(currentLang, "المقفلة ($lockedCount)", "Verrouillés ($lockedCount)", "Locked ($lockedCount)")
        )
        options.forEach { (filter, label) ->
            val isSel = selected == filter
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isSel) accentColor.copy(alpha = 0.16f) else palette.softSurface)
                    .border(
                        width = if (isSel) 1.3.dp else 1.dp,
                        color = if (isSel) accentColor else palette.cardBorder,
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { onSelect(filter) }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("inv_frames_filter_${filter.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSel) accentColor else palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
