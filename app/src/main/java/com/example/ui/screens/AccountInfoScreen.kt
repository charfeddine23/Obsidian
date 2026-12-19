package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.profile.TitleItem
import com.example.ui.theme.EditorialCapsuleButton
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialOutlinedCapsuleButton
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper

@Composable
fun AccountInfoScreen(
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    BackHandler {
        onNavigateBack()
    }

    val context = LocalContext.current
    val view = LocalView.current
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val graphState by viewModel.knowledgeGraphState.collectAsStateWithLifecycle()
    val allIndividuals by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val userName by ProfileManager.userName.collectAsStateWithLifecycle()
    val unlockedTitleIds by ProfileManager.unlockedTitleIds.collectAsStateWithLifecycle()
    val equippedTitle by ProfileManager.equippedTitle.collectAsStateWithLifecycle()
    val equippedFrameTitle by ProfileManager.equippedFrameTitle.collectAsStateWithLifecycle()
    val specialTitleStrikerNames by ProfileManager.specialTitleStrikerNames.collectAsStateWithLifecycle()

    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val scaffoldPadding = LocalScaffoldContentPadding.current

    val initialProfile = remember(graphState.sourceG, userName) {
        val sg = graphState.sourceG
        if (sg.name.isBlank() && userName.isNotBlank() && userName != "Cyber Striker") {
            sg.copy(name = userName)
        } else {
            sg
        }
    }

    val allGameTitles = remember {
        ProfileMasterInventory.MASTER_TITLES +
            ProfileMasterInventory.MILESTONE_PEAK_TITLE +
            ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES
    }
    var showLockedTitles by remember { mutableStateOf(false) }

    val displayedTitles = remember(allGameTitles, unlockedTitleIds, equippedTitle.id, showLockedTitles) {
        val unlocked = allGameTitles
            .filter { unlockedTitleIds.contains(it.id) }
            .sortedWith(
                compareByDescending<TitleItem> { it.id == equippedTitle.id }
                    .thenByDescending { ProfileManager.titleStrengthKey(it) }
            )
        if (!showLockedTitles) {
            unlocked
        } else {
            val locked = allGameTitles.filter { !unlockedTitleIds.contains(it.id) }
            unlocked + locked
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .padding(
                top = scaffoldPadding.calculateTopPadding() + 4.dp,
                bottom = scaffoldPadding.calculateBottomPadding()
            )
            .testTag("account_info_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("account_info_lazy_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "account_info_nav") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.cardBackground)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                onNavigateBack()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("account_info_back_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = when {
                                isAr -> "رجوع"
                                isFr -> "Retour"
                                else -> "Back"
                            },
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "الملف الشخصي"
                                isFr -> "Profil"
                                else -> "Profile"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkPrimary
                        )
                    }

                    EditorialPillBadge(
                        text = when {
                            isAr -> "Knowledge Graph • G المصدر"
                            isFr -> "Knowledge Graph • G Source"
                            else -> "Knowledge Graph • Source G"
                        },
                        palette = palette,
                        dotColor = palette.amberAccent
                    )
                }
            }

            item(key = "account_info_form") {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = 18.dp
                ) {
                    SourceGProfileFormContent(
                        initialProfile = initialProfile,
                        totalIndividualsCount = allIndividuals.size,
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        titleOverride = when {
                            isAr -> "معلومات الحساب (G المصدر)"
                            isFr -> "Infos du compte (G Source)"
                            else -> "Account Info (Source G)"
                        },
                        subtitleOverride = when {
                            isAr -> "مرتبط بمعلومات G الأكبر في Knowledge Graph (${allIndividuals.size})"
                            isFr -> "Synchronisé avec le profil G Source du graphe (${allIndividuals.size})"
                            else -> "Linked to Big G Hub Profile in Knowledge Graph (${allIndividuals.size})"
                        },
                        showCloseButton = false,
                        nameInputTestTag = "account_info_name_input",
                        phoneInputTestTag = "account_info_phone_input",
                        notesInputTestTag = "account_info_notes_input",
                        cancelBtnTestTag = "account_info_cancel_btn",
                        saveBtnTestTag = "account_info_save_btn",
                        onCancel = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            onNavigateBack()
                        },
                        onSave = { updated ->
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            if (viewModel.isCloudMutationAllowed()) {
                                viewModel.updateSourceGProfile(updated)
                                if (updated.name.isNotBlank()) {
                                    ProfileManager.setUserName(context, updated.name)
                                }
                                onNavigateBack()
                            }
                        }
                    )
                }
            }

            // TITLE SELECTION & INDEPENDENT ACTIVATION SECTION
            item(key = "account_info_title_selector_card") {
                val unlockedCount = unlockedTitleIds.count { id -> allGameTitles.any { it.id == id } }
                val activeRarityColor = if (equippedTitle.id != 0) {
                    equippedTitle.rarity.adaptiveColor(isDarkTheme)
                } else {
                    palette.inkMuted
                }

                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_info_title_selector_card"),
                    cornerRadius = 24.dp,
                    contentPadding = 18.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MilitaryTech,
                                contentDescription = null,
                                tint = palette.amberAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = when {
                                    isAr -> "اختيار وتفعيل اللقب"
                                    isFr -> "Choix et activation du titre"
                                    else -> "Choose & Activate Title"
                                },
                                fontSize = 17.sp,
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary
                            )
                        }
                        EditorialPillBadge(
                            text = "$unlockedCount / ${allGameTitles.size}",
                            palette = palette,
                            dotColor = palette.verifiedEmerald
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = when {
                            isAr -> "الألقاب مستقلة تماماً عن الإطارات؛ يمكنك تفعيل أي لقب مفتوح ليظهر في الرئيسية حتى بدون إطار."
                            isFr -> "Les titres sont indépendants des cadres ; activez n'importe quel titre débloqué même sans cadre."
                            else -> "Titles are completely independent from Frames; activate any unlocked title to display on Home even without a frame."
                        },
                        fontSize = 11.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    EditorialInnerPanel(
                        palette = palette,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_info_equipped_title_banner"),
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
                                    modifier = Modifier.testTag("account_info_equipped_title_text")
                                )
                            }

                            if (equippedTitle.id != 0) {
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
                                    testTag = "account_info_deactivate_title_btn"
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
                                    modifier = Modifier.testTag("account_info_no_frame_badge")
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
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.softSurface)
                                        .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                                        .clickable {
                                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                            view.playSoundEffect(SoundEffectConstants.CLICK)
                                            ProfileManager.deactivateFrame(context)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("account_info_disable_frame_btn"),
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

                    Spacer(modifier = Modifier.height(12.dp))

                    // Filter: Unlocked vs All Titles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val filterItems = listOf(
                            Triple(
                                false,
                                when {
                                    isAr -> "المفتوحة ($unlockedCount)"
                                    isFr -> "Débloqués ($unlockedCount)"
                                    else -> "Unlocked ($unlockedCount)"
                                },
                                "account_info_titles_filter_unlocked"
                            ),
                            Triple(
                                true,
                                when {
                                    isAr -> "الكل (${allGameTitles.size})"
                                    isFr -> "Tous (${allGameTitles.size})"
                                    else -> "All (${allGameTitles.size})"
                                },
                                "account_info_titles_filter_all"
                            )
                        )
                        filterItems.forEach { (showAll, label, tag) ->
                            val selected = showLockedTitles == showAll
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) palette.ctaBackground else palette.softSurface)
                                    .border(
                                        1.dp,
                                        if (selected) palette.ctaBackground else palette.cardBorder,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                        showLockedTitles = showAll
                                    }
                                    .padding(horizontal = 12.dp)
                                    .testTag(tag),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) palette.ctaContent else palette.inkSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            items(
                items = displayedTitles,
                key = { "account_info_title_${it.id}" }
            ) { title ->
                val isUnlocked = unlockedTitleIds.contains(title.id)
                val isEquipped = equippedTitle.id == title.id
                AccountInfoTitleRow(
                    title = title,
                    currentLang = currentLang,
                    isDarkTheme = isDarkTheme,
                    palette = palette,
                    isUnlocked = isUnlocked,
                    isEquipped = isEquipped,
                    strikerName = specialTitleStrikerNames[title.id],
                    onActivate = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        ProfileManager.selectTitle(context, title.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun AccountInfoTitleRow(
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
            .testTag("account_info_title_card_${title.id}"),
        cornerRadius = 18.dp,
        contentPadding = 14.dp,
        borderColor = when {
            isEquipped -> palette.verifiedEmerald.copy(alpha = 0.75f)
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
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.softSurface)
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
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    if (isUnlocked && !strikerName.isNullOrBlank()) {
                        com.example.ui.components.DynamicStrikerNameCrest(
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
                    } else if (title.getLocalizedDescription(currentLang).isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = title.getLocalizedDescription(currentLang),
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary,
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
                            .testTag("account_info_title_active_${title.id}")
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
                        testTag = "account_info_activate_title_${title.id}"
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
