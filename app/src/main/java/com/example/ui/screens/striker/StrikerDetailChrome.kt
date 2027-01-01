package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Individual
import com.example.ui.components.StrikerStatus
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.StrikerDossierBackground
import com.example.ui.components.StrikerStatusBadge
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.util.HapticHelper

@Composable
internal fun StrikerDetailNotFoundState(
    palette: EditorialProfilePalette,
    scaffoldPadding: PaddingValues,
    accentRose: Color,
    isAr: Boolean,
    isFr: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .padding(
                top = scaffoldPadding.calculateTopPadding() + 16.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 16.dp,
                start = 16.dp,
                end = 16.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        EditorialSectionCard(
            palette = palette,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PersonOff,
                    contentDescription = null,
                    tint = accentRose,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = when {
                        isAr -> "لم يتم العثور على ملف الضارب"
                        isFr -> "Profil striker introuvable"
                        else -> "Striker profile not found"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.ctaBackground)
                        .clickable(onClick = onNavigateBack)
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .testTag("striker_detail_back_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = palette.ctaContent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.nav_dashboard),
                            fontWeight = FontWeight.Bold,
                            color = palette.ctaContent
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun StrikerDetailCompactHeroCard(
    individual: Individual,
    status: StrikerStatus,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette
) {
    EditorialSectionCard(
        palette = palette,
        cornerRadius = 18.dp,
        contentPadding = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("striker_detail_hero_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = individual.fullName,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlayfairDisplay,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(palette.verifiedEmerald),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                )
            }
            StrikerStatusBadge(status = status, darkTheme = isDarkTheme)
            GlassTypeBadge(type = individual.type, darkTheme = isDarkTheme)
        }
    }
}

@Composable
internal fun StrikerDetailBgSelectorRow(
    activeDynamicBg: StrikerDossierBackground?,
    unlockedBackgrounds: List<StrikerDossierBackground>,
    totalBackgroundsCount: Int,
    palette: EditorialProfilePalette,
    isAr: Boolean,
    isFr: Boolean,
    onOpenGallery: () -> Unit,
    onSelectBackground: (StrikerDossierBackground) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("dossier_bg_selector_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.cardBackground)
                .border(
                    width = 1.dp,
                    color = activeDynamicBg?.palette?.borderColor ?: palette.cardBorder,
                    shape = RoundedCornerShape(50)
                )
                .clickable(onClick = onOpenGallery)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("dossier_bg_gallery_btn"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = when {
                    isAr -> "معرض خلفيات الإنجازات"
                    isFr -> "Galerie des arrière-plans"
                    else -> "Achievement backgrounds gallery"
                },
                tint = activeDynamicBg?.palette?.borderColor ?: palette.verifiedEmerald,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = when {
                    isAr -> "الخلفيات • ${unlockedBackgrounds.size}/$totalBackgroundsCount"
                    isFr -> "Thèmes • ${unlockedBackgrounds.size}/$totalBackgroundsCount"
                    else -> "Themes • ${unlockedBackgrounds.size}/$totalBackgroundsCount"
                },
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = palette.inkPrimary,
                maxLines = 1
            )
        }

        unlockedBackgrounds.forEach { bg ->
            val isSelected = bg == activeDynamicBg
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isSelected) bg.palette.midTone else palette.cardBackground
                    )
                    .border(
                        width = if (isSelected) 1.4.dp else 1.dp,
                        color = if (isSelected) bg.palette.accentGlow else palette.cardBorder,
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { onSelectBackground(bg) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("dossier_bg_chip_${bg.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = bg.icon,
                    contentDescription = bg.localizedTitle(isAr, isFr),
                    tint = if (isSelected) bg.palette.accentGlow else bg.palette.borderColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${bg.localizedTitle(isAr, isFr)} • ${bg.shortBadgeText(isAr, isFr)}",
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    fontFamily = PlusJakartaSans,
                    color = if (isSelected) Color.White else palette.inkPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun StrikerDetailSectionTabs(
    selectedSection: StrikerDetailTab,
    palette: EditorialProfilePalette,
    context: Context,
    isHapticFeedbackEnabled: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    onSelectTab: (StrikerDetailTab) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(palette.cardBackground)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
            .padding(5.dp)
    ) {
        val sectionTabs = listOf(
            Triple(
                StrikerDetailTab.SPECS,
                Icons.Default.Straighten,
                when {
                    isAr -> "المعلومات"
                    isFr -> "Infos"
                    else -> "Specs"
                }
            ),
            Triple(
                StrikerDetailTab.STRIKES,
                Icons.Default.Whatshot,
                when {
                    isAr -> "الضربات"
                    isFr -> "Strikes"
                    else -> "Strikes"
                }
            ),
            Triple(
                StrikerDetailTab.LOCATIONS,
                Icons.Default.LocationOn,
                when {
                    isAr -> "المواقع"
                    isFr -> "Lieux"
                    else -> "Locations"
                }
            )
        )
        sectionTabs.forEach { (tab, tabIcon, label) ->
            val isSelected = selectedSection == tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .testTag("detail_section_tab_${tab.name.lowercase()}")
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isSelected) palette.ctaBackground else Color.Transparent
                    )
                    .clickable {
                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                        onSelectTab(tab)
                    }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = tabIcon,
                        contentDescription = null,
                        tint = if (isSelected) palette.ctaContent else palette.inkMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = if (isSelected) palette.ctaContent else palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
