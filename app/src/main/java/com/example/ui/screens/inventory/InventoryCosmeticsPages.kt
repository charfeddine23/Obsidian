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
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.profile.TitleItem
import com.example.ui.theme.DayPurple
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.util.HapticHelper

internal enum class InventoryUnlockFilter {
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
    onShowTooltip: (InventoryTooltipSpec) -> Unit,
    specialTitleStrikerNames: Map<Int, String> = emptyMap()
) {
    val context = LocalContext.current
    val view = LocalView.current
    val allGameTitles = remember {
        ProfileMasterInventory.MASTER_TITLES +
            ProfileMasterInventory.MILESTONE_PEAK_TITLE +
            ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES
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
                        strikerName = specialTitleStrikerNames[titleItem.id],
                        onActivate = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            ProfileManager.selectTitle(context, titleItem.id)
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
    modifier: Modifier = Modifier,
    strikerName: String? = null
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val accentColor = readableInventoryAccent(title.rarity.adaptiveColor(isDarkTheme), isDarkTheme)
    val activeEmerald = palette.verifiedEmerald
    val rarityLabel = when (currentLang) {
        "ar" -> title.rarity.labelAr
        else -> title.rarity.labelEn
    }
    val statusText = when {
        isEquipped -> locText(currentLang, "مفعّل حالياً", "Équipé", "Equipped")
        isUnlocked -> locText(currentLang, "مفتوح • اضغط للتفعيل", "Débloqué • Activer", "Unlocked • Tap to activate")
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
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.softSurface)
                            .border(
                                1.2.dp,
                                if (isUnlocked) accentColor else palette.cardBorder,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isUnlocked) Icons.Default.MilitaryTech else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isUnlocked) accentColor else palette.inkMuted,
                            modifier = Modifier.size(20.dp)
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
                    if (isUnlocked && !strikerName.isNullOrBlank()) {
                        com.example.ui.components.DynamicStrikerNameCrest(
                            strikerName = strikerName,
                            title = title,
                            isDarkTheme = isDarkTheme,
                            compact = true,
                            testTag = "inv_title_striker_crest_${title.id}"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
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
                    Spacer(modifier = Modifier.height(2.dp))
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(50))
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                                .clickable(onClick = onActivate)
                                .testTag("inv_title_unlocked_${title.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = locText(currentLang, "تفعيل", "Activer", "Activate"),
                                fontSize = 10.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary,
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
internal fun InventoryUnlockFilterRow(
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
