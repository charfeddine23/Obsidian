package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Individual
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTypeBadge
import com.example.ui.components.StrikerStatus
import com.example.ui.components.StrikerStatusBadge
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.util.SmartSearchMatcher

@Composable
internal fun LuxuryComparisonPersonPickerDialog(
    title: String,
    slotBadge: String,
    accentColor: Color,
    individuals: List<Individual>,
    selectedId: Long?,
    otherSlotId: Long?,
    otherSlotBadge: String,
    getStatus: (Individual) -> StrikerStatus,
    currentLang: String,
    isDarkTheme: Boolean,
    onSelect: (Individual) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val layoutDir = if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr

    var searchQuery by remember { mutableStateOf("") }
    val filteredResults = remember(individuals, searchQuery) {
        SmartSearchMatcher.filterAndRank(individuals, searchQuery)
    }

    val titleColor = palette.inkPrimary
    val mutedColor = palette.inkSecondary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 24.dp)
                    .testTag("comparison_person_picker_dialog"),
                shape = RoundedCornerShape(26.dp),
                color = Color.Transparent,
                shadowElevation = 20.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.cardBackground, RoundedCornerShape(26.dp))
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(26.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.sagePillBg)
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = slotBadge,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlayfairDisplay,
                                    color = palette.sagePillText
                                )
                            }
                            Column {
                                Text(
                                    text = title,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlayfairDisplay,
                                    color = titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        isAr -> "${filteredResults.size} من ${individuals.size}"
                                        isFr -> "${filteredResults.size} sur ${individuals.size}"
                                        else -> "${filteredResults.size} of ${individuals.size}"
                                    },
                                    fontSize = 11.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = mutedColor
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("comparison_picker_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isAr) "إغلاق" else if (isFr) "Fermer" else "Close",
                                tint = mutedColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Search Input
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comparison_picker_search_input"),
                        shape = RoundedCornerShape(16.dp),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("comparison_picker_clear_search_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = if (isAr) "مسح" else "Clear",
                                        tint = mutedColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        placeholder = {
                            Text(
                                text = when {
                                    isAr -> "ابحث بالاسم أو الفئة…"
                                    isFr -> "Rechercher par nom ou catégorie…"
                                    else -> "Search by name or category…"
                                },
                                fontSize = 13.sp,
                                color = palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.inkPrimary,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedContainerColor = palette.softSurface,
                            unfocusedContainerColor = palette.softSurface,
                            focusedTextColor = titleColor,
                            unfocusedTextColor = titleColor,
                            cursorColor = palette.inkPrimary
                        )
                    )

                    HorizontalDivider(color = palette.dividerColor)

                    // Filtered People List
                    if (filteredResults.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    isAr -> "لا توجد نتائج مطابقة"
                                    isFr -> "Aucun résultat correspondant"
                                    else -> "No matching people found"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = mutedColor
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                                .testTag("comparison_picker_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredResults, key = { it.individual.id }) { match ->
                                val item = match.individual
                                val isSelected = item.id == selectedId
                                val isOtherSlot = item.id == otherSlotId
                                val status = getStatus(item)

                                val rowBg = if (isSelected) palette.sagePillBg else palette.softSurface
                                val rowBorder = if (isSelected) accentColor else palette.cardBorder

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(rowBg)
                                        .border(if (isSelected) 1.3.dp else 1.dp, rowBorder, RoundedCornerShape(16.dp))
                                        .clickable { onSelect(item) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("comparison_picker_item_${item.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GlassTypeBadge(type = item.type, darkTheme = isDarkTheme)

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.fullName,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = PlayfairDisplay,
                                                color = titleColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            StrikerStatusBadge(status = status, darkTheme = isDarkTheme)
                                        }
                                        Text(
                                            text = if (isAr) {
                                                "التعزيز ${item.boost} • ${item.strikeCount} ضربة"
                                            } else {
                                                "BOOST ${item.boost} • ${item.strikeCount} strikes"
                                            },
                                            fontSize = 11.sp,
                                            fontFamily = PlusJakartaSans,
                                            color = mutedColor,
                                            maxLines = 1
                                        )
                                    }

                                    when {
                                        isSelected -> {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        isOtherSlot -> {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(palette.cardBackground)
                                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = otherSlotBadge,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = mutedColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
