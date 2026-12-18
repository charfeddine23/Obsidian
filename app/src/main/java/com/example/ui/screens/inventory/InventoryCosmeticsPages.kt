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
import androidx.compose.material.icons.filled.Person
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
import com.example.data.profile.TitleItem
import com.example.ui.components.ObsidianAvatarMedia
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
fun AvatarsSubPage(
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    unlockedAvatarIds: Set<String>,
    equippedAvatar: AvatarItem,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onShowTooltip: (InventoryTooltipSpec) -> Unit,
    googlePhotoUrl: String? = null,
    useGoogleAccountPhoto: Boolean = true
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
    val hasGooglePhoto = !googlePhotoUrl.isNullOrBlank()
    val isGooglePhotoActive = useGoogleAccountPhoto && hasGooglePhoto
    val activeAvatarLabel = if (isGooglePhotoActive) {
        locText(currentLang, "صورة حساب Google", "Photo Google", "Google Photo")
    } else {
        equippedAvatar.getLocalizedName(currentLang)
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
                    "المتوفر: ${unlockedAvatarIds.size} / ${allGameAvatars.size} • المفعّل: $activeAvatarLabel",
                    "Débloqués : ${unlockedAvatarIds.size} / ${allGameAvatars.size} • Actif : $activeAvatarLabel",
                    "Unlocked: ${unlockedAvatarIds.size} / ${allGameAvatars.size} • Active: $activeAvatarLabel"
                ),
                accentColor = avatarPinkAccent,
                icon = getAvatarVector(equippedAvatar.badgeIconName),
                avatarPhotoUrl = if (isGooglePhotoActive) googlePhotoUrl else null,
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

        if (unlockFilter != InventoryUnlockFilter.LOCKED) {
            item(key = "google_account_avatar_card") {
                GoogleAccountAvatarCard(
                    googlePhotoUrl = googlePhotoUrl,
                    useGoogleAccountPhoto = useGoogleAccountPhoto,
                    fallbackAvatar = equippedAvatar,
                    currentLang = currentLang,
                    isDarkTheme = isDarkTheme,
                    onActivate = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        ProfileManager.setUseGoogleAccountPhoto(context, true)
                    },
                    onDisable = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        ProfileManager.setUseGoogleAccountPhoto(context, false)
                    }
                )
            }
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
                    val isEquipped = !isGooglePhotoActive && equippedAvatar.id == avatar.id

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
private fun GoogleAccountAvatarCard(
    googlePhotoUrl: String?,
    useGoogleAccountPhoto: Boolean,
    fallbackAvatar: AvatarItem,
    currentLang: String,
    isDarkTheme: Boolean,
    onActivate: () -> Unit,
    onDisable: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val hasPhoto = !googlePhotoUrl.isNullOrBlank()
    val activeEmerald = palette.verifiedEmerald
    val tealAccent = palette.sagePillText
    val cardShape = RoundedCornerShape(22.dp)

    val subtitle = when {
        useGoogleAccountPhoto && hasPhoto -> locText(
            currentLang,
            "مفعّلة الآن كصورة ملفك الشخصي",
            "Active comme photo de profil",
            "Active as your profile picture"
        )
        hasPhoto -> locText(
            currentLang,
            "متوفرة من حسابك على Google • اضغط للتفعيل",
            "Disponible depuis Google • Touchez pour activer",
            "Available from your Google account • Tap to activate"
        )
        useGoogleAccountPhoto -> locText(
            currentLang,
            "تُفعَّل تلقائياً عند توفر صورة لحساب Google",
            "Activée automatiquement dès qu'une photo Google est liée",
            "Automatically shown when a Google account photo is linked"
        )
        else -> locText(
            currentLang,
            "معطّلة حالياً • يتم عرض أفاتار اللعبة",
            "Désactivée • L'avatar du jeu est affiché",
            "Disabled • Game avatar is shown instead"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = cardShape,
                ambientColor = Color(0x14000000),
                spotColor = Color(0x18000000)
            )
            .clip(cardShape)
            .background(palette.cardBackground)
            .border(
                width = if (useGoogleAccountPhoto) 1.5.dp else 1.dp,
                color = if (useGoogleAccountPhoto) activeEmerald.copy(alpha = 0.72f) else palette.cardBorder,
                shape = cardShape
            )
            .testTag("inv_google_avatar_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(palette.sagePillBg)
                    .border(
                        width = 1.2.dp,
                        color = if (useGoogleAccountPhoto) activeEmerald else palette.cardBorder,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                ObsidianAvatarMedia(
                    avatar = fallbackAvatar.copy(badgeIconName = "person"),
                    googlePhotoUrl = googlePhotoUrl,
                    useGoogleAccountPhoto = hasPhoto,
                    contentDescription = locText(
                        currentLang,
                        "صورة حساب Google",
                        "Photo du compte Google",
                        "Google Account Photo"
                    ),
                    iconTint = tealAccent,
                    iconSize = 24.dp,
                    modifier = Modifier.fillMaxSize(),
                    photoTestTag = "inv_google_avatar_preview_photo"
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = locText(
                            currentLang,
                            "صورة حساب Google",
                            "Photo Google",
                            "Google Account"
                        ),
                        fontSize = 15.sp,
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    EditorialPillBadge(
                        text = if (useGoogleAccountPhoto && !hasPhoto) {
                            locText(currentLang, "تلقائي", "Auto", "Auto")
                        } else {
                            "Google"
                        },
                        palette = palette,
                        backgroundColor = palette.sagePillBg,
                        textColor = if (useGoogleAccountPhoto) activeEmerald else tealAccent,
                        borderColor = if (useGoogleAccountPhoto) {
                            activeEmerald.copy(alpha = 0.4f)
                        } else {
                            palette.cardBorder
                        }
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )
            }

            if (useGoogleAccountPhoto) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.sagePillBg)
                            .border(1.dp, activeEmerald, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("inv_google_avatar_active")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = activeEmerald,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = locText(currentLang, "مفعّل", "Actif", "Active"),
                            fontSize = 11.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = activeEmerald,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onDisable,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("inv_deactivate_google_avatar")
                    ) {
                        Text(
                            text = locText(currentLang, "إيقاف", "Désactiver", "Disable"),
                            fontSize = 11.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkSecondary,
                            maxLines = 1
                        )
                    }
                }
            } else {
                Button(
                    onClick = onActivate,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ctaBackground,
                        contentColor = palette.ctaContent
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("inv_activate_google_avatar")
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
        }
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
