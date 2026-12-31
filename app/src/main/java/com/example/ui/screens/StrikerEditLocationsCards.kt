package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.LocationOff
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.repository.IndividualRepository
import com.example.ui.components.BatchStrikeLocationDialogHost
import com.example.ui.components.StrikeEventLocationDialogHost
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import java.util.Locale

@Composable
internal fun EditLocationsKpiTile(
    label: String,
    value: String,
    accent: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = PlusJakartaSans,
            color = accent,
            maxLines = 1
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = PlusJakartaSans,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun StrikeLocationEditCard(
    index: Int,
    event: StrikeEvent,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    isSelectionMode: Boolean,
    isBatchLocationSelection: Boolean,
    isSelectedForBatch: Boolean,
    onToggleSelect: () -> Unit,
    onEditOrAddLocation: () -> Unit,
    onOpenRegionLink: () -> Unit,
    onUnlinkRegion: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isHistorical = IndividualRepository.isHistoricalStrikeType(event.strikeType)
    val categoryColor = when {
        event.isFirstStrike -> palette.amberAccent
        isHistorical -> palette.verifiedEmerald
        else -> palette.sagePillText
    }
    val categoryLabel = when {
        event.isFirstStrike -> "First Strike"
        isHistorical -> when {
            isAr -> "تاريخي"
            isFr -> "Historique"
            else -> "Historical"
        }
        else -> when {
            isAr -> "روتيني"
            isFr -> "Routinier"
            else -> "Routine"
        }
    }

    val coordsText = if (event.hasLocation && event.lat != null && event.lng != null) {
        String.format(Locale.US, "%.5f, %.5f", event.lat, event.lng)
    } else null

    val selectionAccent = if (isBatchLocationSelection) palette.amberAccent else palette.verifiedEmerald

    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelectionMode) {
                    Modifier.clickable(onClick = onToggleSelect)
                } else {
                    Modifier
                }
            )
            .testTag("edit_locations_strike_row_${event.id}"),
        cornerRadius = 20.dp,
        contentPadding = 14.dp,
        borderColor = when {
            isSelectedForBatch -> selectionAccent
            event.hasLocation -> categoryColor.copy(alpha = 0.42f)
            else -> palette.cardBorder
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isSelectionMode) {
                        IconButton(
                            onClick = onToggleSelect,
                            modifier = Modifier.testTag(
                                if (isBatchLocationSelection) {
                                    "edit_locations_batch_select_row_${event.id}"
                                } else {
                                    "edit_locations_select_row_${event.id}"
                                }
                            )
                        ) {
                            Icon(
                                imageVector = if (isSelectedForBatch) {
                                    Icons.Default.CheckBox
                                } else {
                                    Icons.Default.CheckBoxOutlineBlank
                                },
                                contentDescription = if (isAr) "تحديد الضربة" else "Select strike",
                                tint = if (isSelectedForBatch) selectionAccent else palette.inkMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.softSurface)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "#$index",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                    }
                    EditorialPillBadge(
                        text = categoryLabel,
                        palette = palette,
                        dotColor = categoryColor
                    )
                    Text(
                        text = "+${event.count}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (event.time.isNotBlank()) "${event.date} • ${event.time}" else event.date,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (event.notes.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Notes,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(14.dp)
                    )
                    Text(
                        text = event.notes,
                        fontSize = 11.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        lineHeight = 16.sp
                    )
                }
            }

            if (event.hasLocation && event.regionName.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.verifiedEmerald.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                        .border(1.dp, palette.verifiedEmerald.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                        .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                        .testTag("edit_locations_row_region_badge_${event.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = null,
                            tint = palette.verifiedEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "المنطقة: ${event.regionName}"
                                isFr -> "Zone : ${event.regionName}"
                                else -> "Region: ${event.regionName}"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.verifiedEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onUnlinkRegion,
                        modifier = Modifier.testTag("btn_unlink_strike_region_${event.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.LinkOff,
                            contentDescription = when {
                                isAr -> "فك ربط المنطقة"
                                isFr -> "Dissocier de la zone"
                                else -> "Unlink from region"
                            },
                            tint = palette.crimsonAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.softSurface)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (event.hasLocation) palette.sagePillBg else palette.cardBackground)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (event.hasLocation) Icons.Default.LocationOn else Icons.Default.LocationOff,
                            contentDescription = null,
                            tint = if (event.hasLocation) categoryColor else palette.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (event.hasLocation) {
                                event.placeName.ifBlank { coordsText ?: "" }
                            } else {
                                when {
                                    isAr -> "بدون موقع مسجّل"
                                    isFr -> "Aucun lieu enregistré"
                                    else -> "No location set"
                                }
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = if (event.hasLocation) palette.inkPrimary else palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (coordsText != null) {
                            Text(
                                text = coordsText,
                                fontSize = 10.5.sp,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!event.hasLocation) {
                        Button(
                            onClick = onEditOrAddLocation,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ctaBackground,
                                contentColor = palette.ctaContent
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_edit_strike_location_${event.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddLocationAlt,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = when {
                                    isAr -> "إضافة موقع"
                                    isFr -> "Ajouter"
                                    else -> "Add Location"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (event.hasLocation && !isSelectionMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEditOrAddLocation,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, categoryColor.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_edit_strike_location_${event.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditLocationAlt,
                                contentDescription = null,
                                tint = categoryColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.size(5.dp))
                            Text(
                                text = when {
                                    isAr -> "تعديل الموقع"
                                    isFr -> "Modifier"
                                    else -> "Edit"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenRegionLink,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            border = BorderStroke(
                                1.dp,
                                palette.verifiedEmerald.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("btn_assign_strike_region_${event.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddLink,
                                contentDescription = null,
                                tint = palette.verifiedEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.size(5.dp))
                            Text(
                                text = if (event.regionName.isNotBlank()) {
                                    when {
                                        isAr -> "تغيير المنطقة"
                                        isFr -> "Changer zone"
                                        else -> "Change Region"
                                    }
                                } else {
                                    when {
                                        isAr -> "ربط بمنطقة"
                                        isFr -> "Lier zone"
                                        else -> "Link Region"
                                    }
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StrikerEditLocationsDialogsHost(
    individual: Individual,
    personStrikeEvents: List<StrikeEvent>,
    pinnedEvents: List<StrikeEvent>,
    existingRegionSuggestions: List<String>,
    selectedRegionFilter: String?,
    batchEventsForLocationAssign: List<StrikeEvent>?,
    strikeEventForLocationEdit: StrikeEvent?,
    regionDialogEvents: List<StrikeEvent>?,
    regionToRename: String?,
    currentLang: String,
    isDarkTheme: Boolean,
    viewModel: IndividualViewModel,
    onBatchDone: () -> Unit,
    onBatchDismiss: () -> Unit,
    onSingleDone: () -> Unit,
    onRegionDone: () -> Unit,
    onRegionDismiss: () -> Unit,
    onRegionRenamed: (String) -> Unit,
    onRenameDismiss: () -> Unit
) {
    // Batch Location Add / Edit Dialog Host (Same location for multiple selected strikes)
    batchEventsForLocationAssign?.let { chosenEvents ->
        BatchStrikeLocationDialogHost(
            targetEvents = chosenEvents,
            ownerPerson = individual,
            personStrikeEvents = personStrikeEvents,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onConfirm = { lat, lng, place ->
                viewModel.updateStrikeEventsLocationBatch(
                    eventIds = chosenEvents.map { it.id },
                    lat = lat,
                    lng = lng,
                    placeName = place
                )
                onBatchDone()
            },
            onClear = {
                viewModel.updateStrikeEventsLocationBatch(
                    eventIds = chosenEvents.map { it.id },
                    lat = null,
                    lng = null,
                    placeName = ""
                )
                onBatchDone()
            },
            onDismiss = onBatchDismiss
        )
    }

    // Location Add / Edit Dialog Host
    strikeEventForLocationEdit?.let { targetEvent ->
        StrikeEventLocationDialogHost(
            targetEvent = targetEvent,
            ownerPerson = individual,
            personStrikeEvents = personStrikeEvents,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onConfirm = { lat, lng, place, isFirstStrike ->
                viewModel.updateStrikeEventLocation(
                    eventId = targetEvent.id,
                    lat = lat,
                    lng = lng,
                    placeName = place,
                    isFirstStrike = isFirstStrike
                )
                onSingleDone()
            },
            onClear = {
                viewModel.updateStrikeEventLocation(
                    eventId = targetEvent.id,
                    lat = null,
                    lng = null,
                    placeName = "",
                    isFirstStrike = targetEvent.isFirstStrike
                )
                onSingleDone()
            },
            onDismiss = onSingleDone
        )
    }

    // Link Multiple Locations to Single Region Dialog
    regionDialogEvents?.let { initialEvents ->
        RegionLinkDialog(
            initialSelectedEvents = initialEvents,
            allPinnedEvents = pinnedEvents,
            existingRegionSuggestions = existingRegionSuggestions,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onConfirm = { selectedIds, regionName ->
                viewModel.linkLocationsToRegion(selectedIds, regionName)
                onRegionDone()
            },
            onDismiss = onRegionDismiss
        )
    }

    // Rename Region Dialog
    regionToRename?.let { oldName ->
        RenameRegionDialog(
            oldName = oldName,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onConfirm = { newName ->
                viewModel.renameLocationRegion(individual.id, oldName, newName)
                if (selectedRegionFilter.equals(oldName, ignoreCase = true)) {
                    onRegionRenamed(newName)
                }
                onRenameDismiss()
            },
            onDismiss = onRenameDismiss
        )
    }
}

