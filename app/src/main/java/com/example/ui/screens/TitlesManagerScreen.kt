package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.profile.TitleItem
import com.example.data.profile.TitleRarity
import com.example.ui.components.DynamicStrikerNameCrest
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

private enum class TitleStatusFilter {
    UNLOCKED,
    ALL,
    LOCKED
}

@Composable
fun TitlesManagerScreen(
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
    val unlockedTitleIds by ProfileManager.unlockedTitleIds.collectAsStateWithLifecycle()
    val equippedTitle by ProfileManager.equippedTitle.collectAsStateWithLifecycle()
    val equippedFrameTitle by ProfileManager.equippedFrameTitle.collectAsStateWithLifecycle()
    val specialTitleStrikerNames by ProfileManager.specialTitleStrikerNames.collectAsStateWithLifecycle()

    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val scaffoldPadding = LocalScaffoldContentPadding.current

    val allGameTitles = remember {
        ProfileMasterInventory.MASTER_TITLES +
            ProfileMasterInventory.MILESTONE_PEAK_TITLE +
            ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES
    }
    val availableRarities = remember(allGameTitles) {
        allGameTitles.map { it.rarity }.distinct()
    }
    val unlockedCount = remember(unlockedTitleIds, allGameTitles) {
        unlockedTitleIds.count { id -> allGameTitles.any { it.id == id } }
    }
    val progressRatio = if (allGameTitles.isEmpty()) 0f
    else (unlockedCount.toFloat() / allGameTitles.size.toFloat()).coerceIn(0f, 1f)

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf(TitleStatusFilter.UNLOCKED) }
    var selectedRarity by remember { mutableStateOf<TitleRarity?>(null) }

    val displayedTitles = remember(
        allGameTitles,
        unlockedTitleIds,
        equippedTitle.id,
        statusFilter,
        selectedRarity,
        searchQuery,
        currentLang
    ) {
        val query = searchQuery.trim().lowercase()
        allGameTitles
            .filter { title ->
                val isUnlocked = unlockedTitleIds.contains(title.id)
                val matchesStatus = when (statusFilter) {
                    TitleStatusFilter.UNLOCKED -> isUnlocked
                    TitleStatusFilter.ALL -> true
                    TitleStatusFilter.LOCKED -> !isUnlocked
                }
                val matchesRarity = selectedRarity == null || title.rarity == selectedRarity
                val matchesQuery = query.isEmpty() ||
                    title.getLocalizedTitle(currentLang).lowercase().contains(query) ||
                    title.getLocalizedDescription(currentLang).lowercase().contains(query) ||
                    title.titleEn.lowercase().contains(query) ||
                    title.titleAr.lowercase().contains(query) ||
                    title.rarity.labelEn.lowercase().contains(query) ||
                    title.rarity.labelAr.lowercase().contains(query)
                matchesStatus && matchesRarity && matchesQuery
            }
            .sortedWith(
                compareByDescending<TitleItem> { it.id == equippedTitle.id }
                    .thenByDescending { unlockedTitleIds.contains(it.id) }
                    .thenByDescending { ProfileManager.titleStrengthKey(it) }
            )
    }

    val activeRarityColor = if (equippedTitle.id != 0) {
        equippedTitle.rarity.adaptiveColor(isDarkTheme)
    } else {
        palette.verifiedEmerald
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .padding(
                top = scaffoldPadding.calculateTopPadding() + 4.dp,
                bottom = scaffoldPadding.calculateBottomPadding()
            )
            .testTag("titles_manager_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("titles_manager_lazy_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Top Navigation Row
            item(key = "titles_manager_nav") {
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
                            .testTag("titles_manager_back_btn"),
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
                                isAr -> "معلومات الحساب"
                                isFr -> "Infos du compte"
                                else -> "Account Info"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkPrimary
                        )
                    }

                    EditorialPillBadge(
                        text = "$unlockedCount / ${allGameTitles.size}",
                        palette = palette,
                        dotColor = palette.verifiedEmerald
                    )
                }
            }

            // 2. Hero Active Title Showcase & Independent Frame Status
            item(key = "titles_manager_hero") {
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
                                    text = "${(progressRatio * 100).toInt()}%  •  $unlockedCount / ${allGameTitles.size}",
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

            // 3. Search Bar & Filter Controls
            item(key = "titles_manager_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("titles_manager_clear_search_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = when {
                                            isAr -> "مسح البحث"
                                            isFr -> "Effacer"
                                            else -> "Clear search"
                                        },
                                        tint = palette.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        placeholder = {
                            Text(
                                text = when {
                                    isAr -> "ابحث عن لقب أو ندرة..."
                                    isFr -> "Rechercher un titre..."
                                    else -> "Search title or rarity..."
                                },
                                fontSize = 13.sp,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkMuted
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.verifiedEmerald,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedContainerColor = palette.cardBackground,
                            unfocusedContainerColor = palette.cardBackground,
                            focusedTextColor = palette.inkPrimary,
                            unfocusedTextColor = palette.inkPrimary,
                            cursorColor = palette.verifiedEmerald
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("titles_manager_search_input")
                    )

                    // Status filter tabs: Unlocked / All / Locked
                    val lockedCount = (allGameTitles.size - unlockedCount).coerceAtLeast(0)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val tabs = listOf(
                            Triple(
                                TitleStatusFilter.UNLOCKED,
                                when {
                                    isAr -> "المفتوحة ($unlockedCount)"
                                    isFr -> "Débloqués ($unlockedCount)"
                                    else -> "Unlocked ($unlockedCount)"
                                },
                                "titles_manager_filter_unlocked"
                            ),
                            Triple(
                                TitleStatusFilter.ALL,
                                when {
                                    isAr -> "الكل (${allGameTitles.size})"
                                    isFr -> "Tous (${allGameTitles.size})"
                                    else -> "All (${allGameTitles.size})"
                                },
                                "titles_manager_filter_all"
                            ),
                            Triple(
                                TitleStatusFilter.LOCKED,
                                when {
                                    isAr -> "المغلقة ($lockedCount)"
                                    isFr -> "Bloqués ($lockedCount)"
                                    else -> "Locked ($lockedCount)"
                                },
                                "titles_manager_filter_locked"
                            )
                        )
                        tabs.forEach { (filter, label, tag) ->
                            val selected = statusFilter == filter
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) palette.ctaBackground else palette.cardBackground)
                                    .border(
                                        1.dp,
                                        if (selected) palette.ctaBackground else palette.cardBorder,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                        statusFilter = filter
                                    }
                                    .padding(horizontal = 8.dp)
                                    .testTag(tag),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) palette.ctaContent else palette.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Rarity filter chip row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val allSelected = selectedRarity == null
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (allSelected) palette.sagePillBg else palette.cardBackground)
                                .border(
                                    1.dp,
                                    if (allSelected) palette.verifiedEmerald else palette.cardBorder,
                                    RoundedCornerShape(50)
                                )
                                .clickable {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    selectedRarity = null
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("titles_manager_rarity_all"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    isAr -> "كل الندرات"
                                    isFr -> "Toutes"
                                    else -> "All Rarities"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = PlusJakartaSans,
                                color = if (allSelected) palette.sagePillText else palette.inkSecondary,
                                maxLines = 1
                            )
                        }

                        availableRarities.forEach { rarity ->
                            val isSelected = selectedRarity == rarity
                            val rColor = rarity.adaptiveColor(isDarkTheme)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) rColor.copy(alpha = 0.22f) else palette.cardBackground)
                                    .border(
                                        1.dp,
                                        if (isSelected) rColor else palette.cardBorder,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                        selectedRarity = if (isSelected) null else rarity
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .testTag("titles_manager_rarity_${rarity.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isAr) rarity.labelAr else rarity.labelEn,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = PlusJakartaSans,
                                    color = if (isSelected) rColor else palette.inkSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 4. Filtered Titles List or Friendly Empty State
            if (displayedTitles.isEmpty()) {
                item(key = "titles_manager_empty") {
                    EditorialSectionCard(
                        palette = palette,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("titles_manager_empty_state"),
                        cornerRadius = 22.dp,
                        contentPadding = 24.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SearchOff,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = when {
                                    isAr -> "لا توجد ألقاب مطابقة للتصفية الحالية"
                                    isFr -> "Aucun titre ne correspond au filtre"
                                    else -> "No titles match your current filter"
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary,
                                textAlign = TextAlign.Center
                            )
                            EditorialCapsuleButton(
                                text = when {
                                    isAr -> "إعادة ضبط التصفية"
                                    isFr -> "Réinitialiser"
                                    else -> "Reset Filters"
                                },
                                onClick = {
                                    searchQuery = ""
                                    selectedRarity = null
                                    statusFilter = TitleStatusFilter.ALL
                                },
                                palette = palette,
                                testTag = "titles_manager_reset_filters_btn"
                            )
                        }
                    }
                }
            } else {
                items(
                    items = displayedTitles,
                    key = { "titles_manager_item_${it.id}" }
                ) { title ->
                    val isUnlocked = unlockedTitleIds.contains(title.id)
                    val isEquipped = equippedTitle.id == title.id
                    TitlesManagerRowCard(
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
}

@Composable
private fun TitlesManagerRowCard(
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
