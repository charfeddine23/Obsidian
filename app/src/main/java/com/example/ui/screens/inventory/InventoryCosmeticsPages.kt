package com.example.ui.screens.inventory

import android.view.SoundEffectConstants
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import com.example.data.profile.TitleItem
import com.example.ui.components.getAvatarVector
import com.example.ui.theme.DayPurple
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.util.HapticHelper

private enum class InventoryUnlockFilter {
    ALL,
    UNLOCKED,
    LOCKED
}

@Composable
fun TitlesSubPage(
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    unlockedTitleIds: Set<Int>,
    equippedTitle: TitleItem,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onShowTooltip: (InventoryTooltipSpec) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val allGameTitles = remember {
        ProfileMasterInventory.MASTER_TITLES + ProfileMasterInventory.MILESTONE_PEAK_TITLE
    }
    var unlockFilter by remember { mutableStateOf(InventoryUnlockFilter.ALL) }
    val filteredTitles = remember(allGameTitles, unlockedTitleIds, unlockFilter) {
        when (unlockFilter) {
            InventoryUnlockFilter.ALL -> allGameTitles
            InventoryUnlockFilter.UNLOCKED -> allGameTitles.filter { unlockedTitleIds.contains(it.id) }
            InventoryUnlockFilter.LOCKED -> allGameTitles.filter { !unlockedTitleIds.contains(it.id) }
        }
    }

    val scaffoldPadding = LocalScaffoldContentPadding.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .testTag("inv_subpage_titles"),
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
                title = locText(currentLang, "الألقاب", "Titres", "Titles"),
                subtitle = locText(
                    currentLang,
                    "المتوفر: ${unlockedTitleIds.size} / ${allGameTitles.size} • المفعّل: ${equippedTitle.getLocalizedTitle(currentLang)}",
                    "Débloqués : ${unlockedTitleIds.size} / ${allGameTitles.size} • Actif : ${equippedTitle.getLocalizedTitle(currentLang)}",
                    "Unlocked: ${unlockedTitleIds.size} / ${allGameTitles.size} • Active: ${equippedTitle.getLocalizedTitle(currentLang)}"
                ),
                accentColor = if (isDarkTheme) NeonViolet else DayPurple,
                icon = Icons.Default.MilitaryTech,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                isHapticEnabled = isHapticEnabled,
                onBack = onBack,
                onOpenGuide = onOpenGuide
            )
        }

        item {
            InventoryUnlockFilterRow(
                selected = unlockFilter,
                onSelect = { unlockFilter = it },
                currentLang = currentLang,
                accentColor = if (isDarkTheme) NeonViolet else DayPurple,
                isDarkTheme = isDarkTheme,
                allCount = allGameTitles.size,
                unlockedCount = unlockedTitleIds.size,
                tagPrefix = "inv_titles_filter"
            )
        }

        items(
            items = filteredTitles.chunked(2),
            key = { row -> row.joinToString("_") { it.id.toString() } }
        ) { rowTitles ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowTitles.forEach { titleItem ->
                    val isUnlocked = unlockedTitleIds.contains(titleItem.id)
                    val isEquipped = equippedTitle.id == titleItem.id

                    InventoryTitleCard(
                        title = titleItem,
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        isUnlocked = isUnlocked,
                        isEquipped = isEquipped,
                        onActivate = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            ProfileManager.equipTitle(context, titleItem.id)
                        },
                        onLongPress1s = {
                            onShowTooltip(InventoryTooltipFactory.forTitle(titleItem, currentLang, isUnlocked))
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
private fun InventoryTitleCard(
    title: TitleItem,
    currentLang: String,
    isDarkTheme: Boolean,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    onActivate: () -> Unit,
    onLongPress1s: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val accentColor = readableInventoryAccent(title.rarity.adaptiveColor(isDarkTheme), isDarkTheme)
    val activeEmerald = palette.verifiedEmerald
    val rarityLabel = when (currentLang) {
        "ar" -> title.rarity.labelAr
        else -> title.rarity.labelEn
    }
    val statusText = when {
        isEquipped -> locText(currentLang, "مفعّل بملفك", "Équipé", "Equipped")
        isUnlocked -> locText(currentLang, "جاهز للتفعيل", "Prêt à activer", "Ready to equip")
        title.id == ProfileMasterInventory.MILESTONE_PEAK_TITLE.id -> locText(
            currentLang,
            "20,000 نقطة شعلة",
            "20 000 pts Flamme",
            "20,000 Flame Score"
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
                .heightIn(min = 172.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = cardShape,
                    ambientColor = Color(0x14000000),
                    spotColor = Color(0x18000000)
                )
                .clip(cardShape)
                .background(palette.cardBackground)
                .border(
                    width = if (isEquipped) 1.6.dp else 1.dp,
                    color = if (isEquipped) activeEmerald else palette.cardBorder,
                    shape = cardShape
                )
                .testTag("inv_title_card_${title.id}")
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
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (isUnlocked) palette.sagePillBg else palette.softSurface)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isUnlocked) Icons.Default.MilitaryTech else Icons.Default.Lock,
                            contentDescription = title.getLocalizedTitle(currentLang),
                            tint = if (isUnlocked) accentColor else palette.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    EditorialPillBadge(
                        text = rarityLabel,
                        palette = palette,
                        backgroundColor = if (isUnlocked) palette.sagePillBg else palette.softSurface,
                        textColor = if (isUnlocked) accentColor else palette.inkMuted,
                        borderColor = palette.cardBorder
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column {
                    Text(
                        text = title.getLocalizedTitle(currentLang),
                        fontSize = 14.5.sp,
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        color = if (isUnlocked) palette.inkPrimary else palette.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = statusText,
                        fontSize = 10.5.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isEquipped) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isEquipped -> activeEmerald
                            isUnlocked -> palette.inkSecondary
                            else -> palette.inkMuted
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                when {
                    isEquipped -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(50))
                                .background(palette.sagePillBg)
                                .border(1.2.dp, activeEmerald, RoundedCornerShape(50))
                                .testTag("inv_title_active_${title.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = activeEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = locText(currentLang, "مفعّل", "Actif", "Active"),
                                fontSize = 11.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                color = activeEmerald,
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
                                .testTag("inv_activate_title_${title.id}")
                        ) {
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(50))
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                                .testTag("inv_title_locked_${title.id}"),
                            contentAlignment = Alignment.Center
                        ) {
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
fun AvatarsSubPage(
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    unlockedAvatarIds: Set<String>,
    equippedAvatar: AvatarItem,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onShowTooltip: (InventoryTooltipSpec) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val allGameAvatars = ProfileMasterInventory.MASTER_AVATARS
    var unlockFilter by remember { mutableStateOf(InventoryUnlockFilter.ALL) }
    val filteredAvatars = remember(allGameAvatars, unlockedAvatarIds, unlockFilter) {
        when (unlockFilter) {
            InventoryUnlockFilter.ALL -> allGameAvatars
            InventoryUnlockFilter.UNLOCKED -> allGameAvatars.filter { unlockedAvatarIds.contains(it.id) }
            InventoryUnlockFilter.LOCKED -> allGameAvatars.filter { !unlockedAvatarIds.contains(it.id) }
        }
    }
    val scaffoldPadding = LocalScaffoldContentPadding.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)

    val avatarPinkAccent = if (isDarkTheme) Color(0xFFF472B6) else Color(0xFFBE185D)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .testTag("inv_subpage_avatars"),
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
                title = locText(currentLang, "الأفاتار", "Avatars", "Avatars"),
                subtitle = locText(
                    currentLang,
                    "المتوفر: ${unlockedAvatarIds.size} / ${allGameAvatars.size} • المفعّل: ${equippedAvatar.getLocalizedName(currentLang)}",
                    "Débloqués : ${unlockedAvatarIds.size} / ${allGameAvatars.size} • Actif : ${equippedAvatar.getLocalizedName(currentLang)}",
                    "Unlocked: ${unlockedAvatarIds.size} / ${allGameAvatars.size} • Active: ${equippedAvatar.getLocalizedName(currentLang)}"
                ),
                accentColor = avatarPinkAccent,
                icon = getAvatarVector(equippedAvatar.badgeIconName),
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                isHapticEnabled = isHapticEnabled,
                onBack = onBack,
                onOpenGuide = onOpenGuide
            )
        }

        item {
            InventoryUnlockFilterRow(
                selected = unlockFilter,
                onSelect = { unlockFilter = it },
                currentLang = currentLang,
                accentColor = avatarPinkAccent,
                isDarkTheme = isDarkTheme,
                allCount = allGameAvatars.size,
                unlockedCount = unlockedAvatarIds.size,
                tagPrefix = "inv_avatars_filter"
            )
        }

        items(
            items = filteredAvatars.chunked(2),
            key = { row -> row.joinToString("_") { it.id } }
        ) { rowAvatars ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowAvatars.forEach { avatar ->
                    val isUnlocked = unlockedAvatarIds.contains(avatar.id)
                    val isEquipped = equippedAvatar.id == avatar.id

                    InventoryAvatarCard(
                        avatar = avatar,
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        isUnlocked = isUnlocked,
                        isEquipped = isEquipped,
                        onActivate = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            ProfileManager.equipAvatar(context, avatar.id)
                        },
                        onLongPress1s = {
                            onShowTooltip(InventoryTooltipFactory.forAvatar(avatar, currentLang, isUnlocked))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                if (rowAvatars.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun InventoryAvatarCard(
    avatar: AvatarItem,
    currentLang: String,
    isDarkTheme: Boolean,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    onActivate: () -> Unit,
    onLongPress1s: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val accentColor = readableInventoryAccent(avatar.rarity.adaptiveColor(isDarkTheme), isDarkTheme)
    val activeEmerald = palette.verifiedEmerald
    val rarityLabel = avatar.rarity.getLocalizedLabel(currentLang)
    val statusText = when {
        isEquipped -> locText(currentLang, "مفعّل بملفك", "Équipé", "Equipped")
        isUnlocked -> locText(currentLang, "جاهز للتفعيل", "Prêt à activer", "Ready to equip")
        else -> locText(
            currentLang,
            "المحطة #${avatar.unlockStation}",
            "Station #${avatar.unlockStation}",
            "Station #${avatar.unlockStation}"
        )
    }

    val cardShape = RoundedCornerShape(22.dp)
    LongPressTooltipContainer(onLongPress1s = onLongPress1s, modifier = modifier) { isHolding, progress ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .heightIn(min = 172.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = cardShape,
                    ambientColor = Color(0x14000000),
                    spotColor = Color(0x18000000)
                )
                .clip(cardShape)
                .background(palette.cardBackground)
                .border(
                    width = if (isEquipped) 1.6.dp else 1.dp,
                    color = if (isEquipped) activeEmerald else palette.cardBorder,
                    shape = cardShape
                )
                .testTag("inv_avatar_card_${avatar.id}")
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isUnlocked) palette.sagePillBg else palette.softSurface)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getAvatarVector(avatar.badgeIconName),
                            contentDescription = avatar.getLocalizedName(currentLang),
                            tint = if (isUnlocked) accentColor else palette.inkMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    EditorialPillBadge(
                        text = rarityLabel,
                        palette = palette,
                        backgroundColor = if (isUnlocked) palette.sagePillBg else palette.softSurface,
                        textColor = if (isUnlocked) accentColor else palette.inkMuted,
                        borderColor = palette.cardBorder
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column {
                    Text(
                        text = avatar.getLocalizedName(currentLang),
                        fontSize = 14.5.sp,
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        color = if (isUnlocked) palette.inkPrimary else palette.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = statusText,
                        fontSize = 10.5.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isEquipped) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isEquipped -> activeEmerald
                            isUnlocked -> palette.inkSecondary
                            else -> palette.inkMuted
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                when {
                    isEquipped -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .clip(RoundedCornerShape(50))
                                .background(palette.sagePillBg)
                                .border(1.2.dp, activeEmerald, RoundedCornerShape(50))
                                .testTag("inv_avatar_active_${avatar.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = activeEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = locText(currentLang, "مفعّل", "Actif", "Active"),
                                fontSize = 11.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                color = activeEmerald,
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
                                .testTag("inv_activate_avatar_${avatar.id}")
                        ) {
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
                                .testTag("inv_avatar_locked_${avatar.id}")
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
private fun InventoryUnlockFilterRow(
    selected: InventoryUnlockFilter,
    onSelect: (InventoryUnlockFilter) -> Unit,
    currentLang: String,
    accentColor: Color,
    isDarkTheme: Boolean,
    allCount: Int,
    unlockedCount: Int,
    tagPrefix: String
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val lockedCount = (allCount - unlockedCount).coerceAtLeast(0)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val options = listOf(
            InventoryUnlockFilter.ALL to locText(currentLang, "الكل ($allCount)", "Tous ($allCount)", "All ($allCount)"),
            InventoryUnlockFilter.UNLOCKED to locText(currentLang, "المفتوح ($unlockedCount)", "Débloqués ($unlockedCount)", "Unlocked ($unlockedCount)"),
            InventoryUnlockFilter.LOCKED to locText(currentLang, "المقفل ($lockedCount)", "Verrouillés ($lockedCount)", "Locked ($lockedCount)")
        )
        options.forEach { (filter, label) ->
            val isSel = selected == filter
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isSel) palette.ctaBackground else palette.cardBackground)
                    .border(
                        1.dp,
                        if (isSel) palette.ctaBackground else palette.cardBorder,
                        RoundedCornerShape(50)
                    )
                    .clickable { onSelect(filter) }
                    .testTag("${tagPrefix}_${filter.name}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSel) palette.ctaContent else palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
