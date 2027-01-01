package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.ui.components.GlassTypeBadge
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans

@Composable
internal fun EditLocationsNotFoundView(
    scaffoldPadding: PaddingValues,
    palette: EditorialProfilePalette,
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
            )
            .testTag("edit_locations_screen"),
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
                    tint = palette.crimsonAccent,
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
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.ctaBackground)
                        .clickable(onClick = onNavigateBack)
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .testTag("edit_locations_back_btn"),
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
                            text = when {
                                isAr -> "رجوع"
                                isFr -> "Retour"
                                else -> "Back"
                            },
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.ctaContent
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun EditLocationsHeaderBar(
    pinnedCount: Int,
    totalCount: Int,
    palette: EditorialProfilePalette,
    isAr: Boolean,
    isFr: Boolean,
    onNavigateBack: () -> Unit
) {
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
                .clickable(onClick = onNavigateBack)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("edit_locations_back_btn"),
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
                    isAr -> "المواقع"
                    isFr -> "Lieux"
                    else -> "Locations"
                },
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = palette.inkPrimary
            )
        }

        EditorialPillBadge(
            text = when {
                isAr -> "$pinnedCount / $totalCount محددة"
                isFr -> "$pinnedCount / $totalCount localisés"
                else -> "$pinnedCount / $totalCount pinned"
            },
            palette = palette,
            dotColor = palette.verifiedEmerald
        )
    }
}

@Composable
internal fun EditLocationsHeroSummaryCard(
    individual: Individual,
    totalCount: Int,
    pinnedCount: Int,
    missingCount: Int,
    palette: EditorialProfilePalette,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean
) {
    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_locations_summary_card_${individual.id}"),
        cornerRadius = 22.dp,
        contentPadding = 16.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.sagePillBg)
                        .border(1.dp, palette.cardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.EditLocationAlt,
                        contentDescription = null,
                        tint = palette.sagePillText,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Edit locations",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = individual.fullName,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        GlassTypeBadge(type = individual.type, darkTheme = isDarkTheme)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditLocationsKpiTile(
                    label = when {
                        isAr -> "كل الضربات"
                        isFr -> "Tous"
                        else -> "All Strikes"
                    },
                    value = "$totalCount",
                    accent = palette.inkPrimary,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.weight(1f)
                )
                EditLocationsKpiTile(
                    label = when {
                        isAr -> "بموقع"
                        isFr -> "Localisés"
                        else -> "Pinned"
                    },
                    value = "$pinnedCount",
                    accent = palette.verifiedEmerald,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.weight(1f)
                )
                EditLocationsKpiTile(
                    label = when {
                        isAr -> "بدون موقع"
                        isFr -> "Sans lieu"
                        else -> "Missing"
                    },
                    value = "$missingCount",
                    accent = palette.amberAccent,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = when {
                    isAr -> "أضف أو عدّل الموقع الجغرافي لكل ضربة مسجلة لهذا الفرد مباشرة."
                    isFr -> "Ajoutez ou modifiez la localisation de chaque strike enregistré pour ce profil."
                    else -> "Add or edit the map location for every recorded strike of this person."
                },
                fontSize = 11.5.sp,
                fontFamily = PlusJakartaSans,
                color = palette.inkSecondary,
                lineHeight = 16.sp
            )
        }
    }
}
