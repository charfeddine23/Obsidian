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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.StrikeEvent
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RegionLinkDialog(
    initialSelectedEvents: List<StrikeEvent>,
    allPinnedEvents: List<StrikeEvent>,
    existingRegionSuggestions: List<String>,
    currentLang: String,
    isDarkTheme: Boolean,
    onConfirm: (selectedEventIds: List<Long>, regionName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val palette = rememberEditorialProfilePalette(isDarkTheme)

    val initialCommonRegion = remember(initialSelectedEvents) {
        val distinct = initialSelectedEvents.map { it.regionName.trim() }.filter { it.isNotBlank() }.distinct()
        if (distinct.size == 1) distinct.first() else ""
    }
    var regionNameInput by remember(initialSelectedEvents) { mutableStateOf(initialCommonRegion) }
    var checkedEventIds by remember(initialSelectedEvents) {
        mutableStateOf(initialSelectedEvents.map { it.id }.toSet())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EditorialSectionCard(
            palette = palette,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 520.dp)
                .testTag("region_link_dialog"),
            cornerRadius = 24.dp,
            contentPadding = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when {
                            isAr -> "ربط المواقع بمنطقة واحدة"
                            isFr -> "Lier les lieux à une zone"
                            else -> "Link Locations to Region"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    EditorialPillBadge(
                        text = when {
                            isAr -> "${checkedEventIds.size} محددة"
                            isFr -> "${checkedEventIds.size} choisis"
                            else -> "${checkedEventIds.size} selected"
                        },
                        palette = palette,
                        dotColor = palette.verifiedEmerald
                    )
                }

                OutlinedTextField(
                    value = regionNameInput,
                    onValueChange = { regionNameInput = it.take(120) },
                    singleLine = true,
                    label = {
                        Text(
                            text = when {
                                isAr -> "اسم المنطقة"
                                isFr -> "Nom de la zone"
                                else -> "Region Name"
                            },
                            fontFamily = PlusJakartaSans
                        )
                    },
                    placeholder = {
                        Text(
                            text = when {
                                isAr -> "مثال: وسط المدينة، الجامعة..."
                                isFr -> "Ex : Centre-ville, Campus..."
                                else -> "e.g., Downtown, Campus..."
                            },
                            fontFamily = PlusJakartaSans
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.verifiedEmerald,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary,
                        focusedLabelColor = palette.verifiedEmerald,
                        unfocusedLabelColor = palette.inkMuted
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("region_name_input")
                )

                if (existingRegionSuggestions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = when {
                                isAr -> "مناطق موجودة (اضغط للاختيار):"
                                isFr -> "Zones existantes :"
                                else -> "Existing regions (tap to reuse):"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            existingRegionSuggestions.forEachIndexed { idx, suggestion ->
                                val isSel = regionNameInput.trim().equals(suggestion, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (isSel) palette.verifiedEmerald.copy(alpha = 0.16f)
                                            else palette.softSurface
                                        )
                                        .border(
                                            width = if (isSel) 1.4.dp else 1.dp,
                                            color = if (isSel) palette.verifiedEmerald else palette.cardBorder,
                                            shape = RoundedCornerShape(50)
                                        )
                                        .clickable { regionNameInput = suggestion }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("region_suggestion_chip_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = suggestion,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                        fontFamily = PlusJakartaSans,
                                        color = if (isSel) palette.verifiedEmerald else palette.inkPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                if (allPinnedEvents.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = when {
                                isAr -> "المواقع المرتبطة بهذه المنطقة:"
                                isFr -> "Lieux à inclure dans cette zone :"
                                else -> "Locations to link in this region:"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allPinnedEvents.forEach { ev ->
                                val isChecked = checkedEventIds.contains(ev.id)
                                val label = ev.placeName.ifBlank {
                                    if (ev.lat != null && ev.lng != null) {
                                        String.format(Locale.US, "%.4f, %.4f", ev.lat, ev.lng)
                                    } else {
                                        ev.date
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isChecked) palette.sagePillBg.copy(alpha = 0.65f)
                                            else palette.softSurface
                                        )
                                        .border(
                                            1.dp,
                                            if (isChecked) palette.verifiedEmerald.copy(alpha = 0.5f) else palette.cardBorder,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            checkedEventIds = if (isChecked) {
                                                checkedEventIds - ev.id
                                            } else {
                                                checkedEventIds + ev.id
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("edit_locations_dialog_loc_${ev.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                        contentDescription = null,
                                        tint = if (isChecked) palette.verifiedEmerald else palette.inkMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = PlusJakartaSans,
                                            color = palette.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = buildString {
                                            append(ev.date)
                                            if (ev.regionName.isNotBlank()) {
                                                append(" • ")
                                                append(ev.regionName)
                                            }
                                        }
                                        Text(
                                            text = sub,
                                            fontSize = 10.sp,
                                            fontFamily = PlusJakartaSans,
                                            color = palette.inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("btn_cancel_region_link")
                    ) {
                        Text(
                            text = when {
                                isAr -> "إلغاء"
                                isFr -> "Annuler"
                                else -> "Cancel"
                            },
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                    }
                    Button(
                        onClick = {
                            val clean = regionNameInput.trim()
                            if (clean.isNotBlank() && checkedEventIds.isNotEmpty()) {
                                onConfirm(checkedEventIds.toList(), clean)
                            }
                        },
                        enabled = regionNameInput.isNotBlank() && checkedEventIds.isNotEmpty(),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ctaBackground,
                            contentColor = palette.ctaContent
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("btn_save_region_link")
                    ) {
                        Text(
                            text = when {
                                isAr -> "حفظ الربط"
                                isFr -> "Enregistrer"
                                else -> "Save Link"
                            },
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun RenameRegionDialog(
    oldName: String,
    currentLang: String,
    isDarkTheme: Boolean,
    onConfirm: (newName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    var newNameInput by remember(oldName) { mutableStateOf(oldName) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EditorialSectionCard(
            palette = palette,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp)
                .testTag("rename_region_dialog"),
            cornerRadius = 22.dp,
            contentPadding = 18.dp
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = when {
                        isAr -> "إعادة تسمية المنطقة"
                        isFr -> "Renommer la zone"
                        else -> "Rename Region"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkPrimary
                )
                OutlinedTextField(
                    value = newNameInput,
                    onValueChange = { newNameInput = it.take(120) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.verifiedEmerald,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.inkPrimary,
                        unfocusedTextColor = palette.inkPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_region_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = when {
                                isAr -> "إلغاء"
                                isFr -> "Annuler"
                                else -> "Cancel"
                            },
                            color = palette.inkSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            val clean = newNameInput.trim()
                            if (clean.isNotBlank()) onConfirm(clean)
                        },
                        enabled = newNameInput.isNotBlank(),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ctaBackground,
                            contentColor = palette.ctaContent
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("btn_confirm_rename_region")
                    ) {
                        Text(
                            text = when {
                                isAr -> "حفظ"
                                isFr -> "Enregistrer"
                                else -> "Save"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
