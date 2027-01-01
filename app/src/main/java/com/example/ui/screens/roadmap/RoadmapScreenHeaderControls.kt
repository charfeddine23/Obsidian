package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.NeonAqua
import com.example.ui.components.RoadmapBiome
import com.example.ui.components.RoadmapBiomeState
import com.example.ui.components.biomePrimaryAccent
import com.example.ui.components.roadmapBiomeStateForStation
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette

@Composable
internal fun RoadmapPillTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color = NeonAqua,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.ctaBackground else palette.cardBackground,
        animationSpec = tween(150),
        label = "pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.ctaBackground else palette.cardBorder,
        animationSpec = tween(150),
        label = "pill_border"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.ctaContent else palette.inkSecondary,
        animationSpec = tween(150),
        label = "pill_content"
    )

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(52.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun RoadmapMergedTabButton(
    label: String,
    biomeState: RoadmapBiomeState,
    currentLang: String,
    selected: Boolean,
    expanded: Boolean,
    accentColor: Color,
    isDarkTheme: Boolean,
    onSelectTab: () -> Unit,
    onToggleBiomeMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val biomeAccent = biomePrimaryAccent(biomeState, isDarkTheme)

    val outerBg by animateColorAsState(
        targetValue = palette.cardBackground,
        animationSpec = tween(150),
        label = "merged_pill_bg"
    )
    val outerBorder by animateColorAsState(
        targetValue = if (selected) palette.inkPrimary.copy(alpha = 0.4f) else palette.cardBorder,
        animationSpec = tween(150),
        label = "merged_pill_border"
    )
    val topChipBg by animateColorAsState(
        targetValue = if (selected) palette.ctaBackground else Color.Transparent,
        animationSpec = tween(150),
        label = "merged_top_bg"
    )
    val topChipContent by animateColorAsState(
        targetValue = if (selected) palette.ctaContent else palette.inkSecondary,
        animationSpec = tween(150),
        label = "merged_top_content"
    )

    val biomeLabel = biomeDisplayLabel(biomeState.dominantBiome, currentLang)
    val biomeIcon = biomeIconFor(biomeState.dominantBiome)

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(52.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(outerBg)
            .border(1.dp, outerBorder, RoundedCornerShape(22.dp))
            .padding(horizontal = 5.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(50))
                .background(topChipBg)
                .clickable(onClick = onSelectTab)
                .testTag("roadmap_tab_stations"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Timeline,
                contentDescription = null,
                tint = topChipContent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = topChipContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(50))
                .background(if (expanded) palette.sagePillBg else palette.softSurface)
                .clickable(onClick = onToggleBiomeMenu)
                .padding(horizontal = 6.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = biomeLabel
                }
                .testTag("roadmap_biome_glacial_btn"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = biomeIcon,
                contentDescription = null,
                tint = biomeAccent,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = biomeLabel,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = palette.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.inkSecondary,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

internal fun biomeDisplayLabel(biome: RoadmapBiome, currentLang: String): String = when (biome) {
    RoadmapBiome.GLACIAL -> when (currentLang) {
        "ar" -> "القمم الجليدية"
        "fr" -> "Sommets Glaciaux"
        else -> "Glacial Peaks"
    }
    RoadmapBiome.ROCKY -> when (currentLang) {
        "ar" -> "المرتفعات الصخرية"
        "fr" -> "Crêtes Rocheuses"
        else -> "Rocky Ridge"
    }
    RoadmapBiome.FOREST -> when (currentLang) {
        "ar" -> "الغابة الكثيفة"
        "fr" -> "Forêt Dense"
        else -> "Emerald Forest"
    }
    RoadmapBiome.VOLCANIC -> when (currentLang) {
        "ar" -> "القلب البركاني"
        "fr" -> "Cœur Volcanique"
        else -> "Volcanic Core"
    }
}

internal fun biomeIconFor(biome: RoadmapBiome): ImageVector = when (biome) {
    RoadmapBiome.GLACIAL -> Icons.Default.AcUnit
    RoadmapBiome.ROCKY -> Icons.Default.Landscape
    RoadmapBiome.FOREST -> Icons.Default.Park
    RoadmapBiome.VOLCANIC -> Icons.Default.LocalFireDepartment
}

@Composable
internal fun RoadmapBiomeQuickJumpMenu(
    activeBiome: RoadmapBiome,
    currentAnchorStationId: Int,
    currentLang: String,
    isDarkTheme: Boolean,
    onJumpToStation: (Int) -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val titleColor = palette.inkPrimary
    val mutedColor = palette.inkSecondary

    val entries = listOf(
        Triple(RoadmapBiome.GLACIAL, 1, "1 – 175"),
        Triple(RoadmapBiome.ROCKY, 176, "176 – 350"),
        Triple(RoadmapBiome.FOREST, 351, "351 – 525"),
        Triple(RoadmapBiome.VOLCANIC, 526, "526 – 700")
    )

    EditorialSectionCard(
        palette = palette,
        cornerRadius = 22.dp,
        contentPadding = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("roadmap_biome_jump_menu")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            entries.forEach { (biome, startStation, rangeLabel) ->
                val biomeAccent = biomePrimaryAccent(roadmapBiomeStateForStation(startStation.toFloat()), isDarkTheme)
                val isSelected = biome == activeBiome
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) palette.ctaBackground else palette.softSurface)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) palette.ctaBackground else palette.cardBorder,
                            shape = RoundedCornerShape(50)
                        )
                        .clickable { onJumpToStation(startStation) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("roadmap_biome_jump_$startStation"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = biomeIconFor(biome),
                            contentDescription = null,
                            tint = biomeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = biomeDisplayLabel(biome, currentLang),
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            fontFamily = PlusJakartaSans,
                            color = if (isSelected) palette.ctaContent else titleColor
                        )
                    }
                    Text(
                        text = rangeLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = PlusJakartaSans,
                        color = if (isSelected) palette.ctaContent.copy(alpha = 0.8f) else mutedColor
                    )
                }
            }

            val currentLabel = when (currentLang) {
                "ar" -> "الانتقال لموقعي"
                "fr" -> "Ma position"
                else -> "My Position"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                    .clickable { onJumpToStation(currentAnchorStationId) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("roadmap_biome_jump_current"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = null,
                        tint = palette.verifiedEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = currentLabel,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = palette.sagePillText
                    )
                }
                Text(
                    text = "#$currentAnchorStationId",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = palette.verifiedEmerald
                )
            }
        }
    }
}
