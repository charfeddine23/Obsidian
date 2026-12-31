package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import com.example.data.model.StrikeEvent
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette

data class LinkedLocationRegion(
    val name: String,
    val events: List<StrikeEvent>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditLocationsBatchAssignSection(
    totalCount: Int,
    missingCount: Int,
    isSelectionMode: Boolean,
    selectedEventIds: Set<Long>,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    onToggleSelectionMode: () -> Unit,
    onSelectAllMissing: () -> Unit,
    onSelectAllVisible: () -> Unit,
    onConfirmAssignLocation: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val accentColor = palette.amberAccent

    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_locations_batch_assign_card"),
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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = if (isDarkTheme) 0.16f else 0.12f))
                            .border(1.dp, accentColor.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddLocationAlt,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isAr -> "ربط ضربات بنفس الموقع"
                                isFr -> "Même lieu pour plusieurs strikes"
                                else -> "Link Strikes to Same Location"
                            },
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = when {
                                isAr -> "حدد عدة ضربات (مثلاً التي بدون موقع) وعيّن لها نفس الموقع دفعة واحدة"
                                isFr -> "Sélectionnez plusieurs strikes sans lieu pour leur attribuer un seul lieu"
                                else -> "Select multiple strikes without locations and set the same location at once"
                            },
                            fontSize = 11.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary,
                            maxLines = 2
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onToggleSelectionMode,
                    enabled = totalCount > 0,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelectionMode) palette.softSurface else palette.ctaBackground,
                        contentColor = if (isSelectionMode) palette.inkPrimary else palette.ctaContent
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("btn_batch_assign_locations")
                ) {
                    Icon(
                        imageVector = if (isSelectionMode) Icons.Default.Close else Icons.Default.AddLocationAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSelectionMode) {
                            when {
                                isAr -> "إلغاء"
                                isFr -> "Annuler"
                                else -> "Cancel"
                            }
                        } else {
                            when {
                                isAr -> "تحديد ضربات"
                                isFr -> "Sélectionner"
                                else -> "Select Strikes"
                            }
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        maxLines = 1
                    )
                }
            }

            if (isSelectionMode) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(accentColor.copy(alpha = if (isDarkTheme) 0.14f else 0.08f))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                        .testTag("edit_locations_batch_selection_bar"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = when {
                            isAr -> "الضربات المحددة: ${selectedEventIds.size} من $totalCount"
                            isFr -> "Strikes sélectionnés : ${selectedEventIds.size} / $totalCount"
                            else -> "Selected strikes: ${selectedEventIds.size} of $totalCount"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkPrimary
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (missingCount > 0) {
                            OutlinedButton(
                                onClick = onSelectAllMissing,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_batch_select_missing")
                            ) {
                                Text(
                                    text = when {
                                        isAr -> "بدون موقع ($missingCount)"
                                        isFr -> "Sans lieu ($missingCount)"
                                        else -> "Missing ($missingCount)"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlusJakartaSans,
                                    color = accentColor
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onSelectAllVisible,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_batch_select_all")
                        ) {
                            Text(
                                text = when {
                                    isAr -> "تحديد الكل"
                                    isFr -> "Tout"
                                    else -> "Select All"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onToggleSelectionMode,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_batch_cancel_selection")
                        ) {
                            Text(
                                text = when {
                                    isAr -> "إغلاق"
                                    isFr -> "Fermer"
                                    else -> "Close"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkSecondary
                            )
                        }
                        Button(
                            onClick = onConfirmAssignLocation,
                            enabled = selectedEventIds.isNotEmpty(),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ctaBackground,
                                contentColor = palette.ctaContent
                            ),
                            modifier = Modifier
                                .weight(1.5f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_batch_open_location_picker")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddLocationAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isAr -> "تعيين نفس الموقع (${selectedEventIds.size})"
                                    isFr -> "Définir lieu (${selectedEventIds.size})"
                                    else -> "Set Same Location (${selectedEventIds.size})"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditLocationsRegionsSection(
    pinnedCount: Int,
    linkedRegions: List<LinkedLocationRegion>,
    selectedRegionFilter: String?,
    isSelectionMode: Boolean,
    selectedEventIds: Set<Long>,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    onToggleSelectionMode: () -> Unit,
    onSelectAllPinned: () -> Unit,
    onConfirmSelectionForRegion: () -> Unit,
    onToggleRegionFilter: (String) -> Unit,
    onRenameRegionClick: (String) -> Unit,
    onDissolveRegionClick: (String) -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val regionAccent = palette.verifiedEmerald

    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_locations_regions_card"),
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
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.sagePillBg)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = null,
                            tint = regionAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isAr -> "المناطق والربط الجغرافي"
                                isFr -> "Zones liées"
                                else -> "Regions & Grouping"
                            },
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = when {
                                isAr -> "اربط عدة مواقع متقاربة أو مرتبطة في منطقة واحدة"
                                isFr -> "Reliez plusieurs lieux dans une même zone"
                                else -> "Link multiple locations together under one region"
                            },
                            fontSize = 11.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary,
                            maxLines = 2
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onToggleSelectionMode,
                    enabled = pinnedCount > 0,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelectionMode) palette.softSurface else palette.ctaBackground,
                        contentColor = if (isSelectionMode) palette.inkPrimary else palette.ctaContent
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .testTag("btn_link_locations_to_region")
                ) {
                    Icon(
                        imageVector = if (isSelectionMode) Icons.Default.Close else Icons.Default.AddLink,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSelectionMode) {
                            when {
                                isAr -> "إلغاء"
                                isFr -> "Annuler"
                                else -> "Cancel"
                            }
                        } else {
                            when {
                                isAr -> "ربط مواقع"
                                isFr -> "Lier lieux"
                                else -> "Link Region"
                            }
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        maxLines = 1
                    )
                }
            }

            if (isSelectionMode) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.sagePillBg.copy(alpha = if (isDarkTheme) 0.35f else 0.7f))
                        .border(1.dp, regionAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                        .testTag("edit_locations_selection_bar"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when {
                                isAr -> "اختر المواقع المراد ربطها (${selectedEventIds.size})"
                                isFr -> "Sélectionnez les lieux (${selectedEventIds.size})"
                                else -> "Select locations to link (${selectedEventIds.size})"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onSelectAllPinned,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_select_all_pinned_locations")
                        ) {
                            Text(
                                text = when {
                                    isAr -> "تحديد الكل"
                                    isFr -> "Tout"
                                    else -> "Select All"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onToggleSelectionMode,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_cancel_region_selection")
                        ) {
                            Text(
                                text = when {
                                    isAr -> "إغلاق"
                                    isFr -> "Fermer"
                                    else -> "Close"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkSecondary
                            )
                        }
                        Button(
                            onClick = onConfirmSelectionForRegion,
                            enabled = selectedEventIds.isNotEmpty(),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ctaBackground,
                                contentColor = palette.ctaContent
                            ),
                            modifier = Modifier
                                .weight(1.4f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_confirm_selected_for_region")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddLink,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isAr -> "ربط بمنطقة واحدة"
                                    isFr -> "Lier à une zone"
                                    else -> "Link to One Region"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (linkedRegions.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_locations_regions_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    linkedRegions.forEach { region ->
                        val isRegionSelected = selectedRegionFilter.equals(region.name, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isRegionSelected) regionAccent.copy(alpha = if (isDarkTheme) 0.16f else 0.11f)
                                    else palette.softSurface
                                )
                                .border(
                                    width = if (isRegionSelected) 1.5.dp else 1.dp,
                                    color = if (isRegionSelected) regionAccent else palette.cardBorder,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clickable { onToggleRegionFilter(region.name) }
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                .testTag("edit_locations_region_chip_${region.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = regionAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = region.name,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlusJakartaSans,
                                        color = palette.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            isAr -> "${region.events.size} مواقع مرتبطة"
                                            isFr -> "${region.events.size} lieux liés"
                                            else -> "${region.events.size} linked location(s)"
                                        },
                                        fontSize = 10.5.sp,
                                        fontFamily = PlusJakartaSans,
                                        color = palette.inkSecondary,
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onRenameRegionClick(region.name) },
                                    modifier = Modifier.testTag("btn_rename_region_${region.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = when {
                                            isAr -> "إعادة تسمية المنطقة"
                                            isFr -> "Renommer la zone"
                                            else -> "Rename region"
                                        },
                                        tint = palette.inkSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDissolveRegionClick(region.name) },
                                    modifier = Modifier.testTag("btn_dissolve_region_${region.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LinkOff,
                                        contentDescription = when {
                                            isAr -> "فك ربط المنطقة"
                                            isFr -> "Dissocier la zone"
                                            else -> "Unlink region"
                                        },
                                        tint = palette.crimsonAccent,
                                        modifier = Modifier.size(17.dp)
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
