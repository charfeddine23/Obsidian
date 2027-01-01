package com.example.ui.components

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.R
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.ui.map.MapStyleHelper
import com.example.ui.theme.EditorialProfilePalette

@Composable
internal fun HistoricalStrikeYearRow(
    yr: Int,
    cnt: Int,
    isRowEditing: Boolean,
    inlineYearText: String,
    inlineCountText: String,
    isAr: Boolean,
    isDarkTheme: Boolean,
    palette: EditorialProfilePalette,
    accentCyan: Color,
    accentEmerald: Color,
    accentRose: Color,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onToggleEdit: () -> Unit,
    onRemove: () -> Unit,
    onInlineYearChange: (String) -> Unit,
    onInlineCountChange: (String) -> Unit,
    onApplyInlineEdit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.softSurface)
            .border(
                1.dp,
                if (isRowEditing) palette.inkPrimary else palette.cardBorder,
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (isAr) "سنة $yr : " else "Year $yr : ",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentCyan
                )
                Text(
                    text = if (isAr) "$cnt ضربة" else "$cnt strikes",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentEmerald
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                IconButton(
                    onClick = onDecrement,
                    enabled = cnt > 1,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dec_person_hist_year_$yr")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isDarkTheme) Color(0x1EFFFFFF) else Color(0xFFE2E8F0)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = if (isAr) "إنقاص" else "Decrease",
                            tint = if (cnt > 1) accentCyan else accentCyan.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("inc_person_hist_year_$yr")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isDarkTheme) Color(0x1EFFFFFF) else Color(0xFFE2E8F0)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = if (isAr) "زيادة" else "Increase",
                            tint = accentEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleEdit,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("edit_person_hist_year_$yr")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isRowEditing) accentCyan.copy(alpha = 0.2f) else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = if (isAr) "تعديل" else "Edit",
                            tint = accentCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("remove_person_hist_year_$yr")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isAr) "حذف" else "Remove",
                        tint = accentRose,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        if (isRowEditing) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inlineYearText,
                    onValueChange = onInlineYearChange,
                    label = { Text(stringResource(R.string.year), fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("person_hist_edit_year_$yr")
                )
                OutlinedTextField(
                    value = inlineCountText,
                    onValueChange = onInlineCountChange,
                    label = { Text(stringResource(R.string.strikes_amount), fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("person_hist_edit_count_$yr")
                )
                IconButton(
                    onClick = onApplyInlineEdit,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("person_hist_edit_apply_$yr")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accentEmerald.copy(alpha = 0.22f))
                            .border(1.dp, accentEmerald, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = if (isAr) "تأكيد" else "Apply",
                            tint = accentEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StrikeEventLocationDialogHost(
    targetEvent: StrikeEvent,
    ownerPerson: Individual?,
    personStrikeEvents: List<StrikeEvent>,
    currentLang: String,
    isDarkTheme: Boolean,
    onConfirm: (lat: Double?, lng: Double?, placeName: String, isFirstStrike: Boolean) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val isAr = currentLang == "ar"
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            dialogWindow?.setBackgroundDrawableResource(android.R.color.transparent)
        }
        val ownerMappedPoints = remember(targetEvent, ownerPerson, personStrikeEvents) {
            MapStyleHelper.collectAllMappedPoints(
                listOfNotNull(ownerPerson),
                personStrikeEvents
            )
        }
        FirstStrikeLocationPickerDialog(
            initialLat = targetEvent.lat ?: ownerPerson?.firstStrikeLat,
            initialLng = targetEvent.lng ?: ownerPerson?.firstStrikeLng,
            initialPlaceName = targetEvent.placeName.ifBlank { ownerPerson?.firstStrikePlaceName.orEmpty() },
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            titleOverride = if (isAr) {
                "موقع السترايك (${targetEvent.individualName})"
            } else {
                "Strike Location (${targetEvent.individualName})"
            },
            allowCategorySelection = true,
            initialIsFirstStrike = targetEvent.isFirstStrike,
            personName = targetEvent.individualName,
            existingPersonLocations = ownerMappedPoints,
            onConfirmWithCategory = onConfirm,
            onConfirm = { _, _, _ -> Unit },
            onClear = onClear,
            onDismiss = onDismiss
        )
    }
}

@Composable
fun BatchStrikeLocationDialogHost(
    targetEvents: List<StrikeEvent>,
    ownerPerson: Individual?,
    personStrikeEvents: List<StrikeEvent>,
    currentLang: String,
    isDarkTheme: Boolean,
    onConfirm: (lat: Double, lng: Double, placeName: String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    if (targetEvents.isEmpty()) return
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val count = targetEvents.size
    val seedEvent = targetEvents.firstOrNull { it.hasLocation } ?: targetEvents.first()
    val seedLat = seedEvent.lat ?: ownerPerson?.firstStrikeLat
    val seedLng = seedEvent.lng ?: ownerPerson?.firstStrikeLng
    val seedPlace = seedEvent.placeName.ifBlank { ownerPerson?.firstStrikePlaceName.orEmpty() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            dialogWindow?.setBackgroundDrawableResource(android.R.color.transparent)
        }
        val ownerMappedPoints = remember(ownerPerson, personStrikeEvents) {
            MapStyleHelper.collectAllMappedPoints(
                listOfNotNull(ownerPerson),
                personStrikeEvents
            )
        }
        FirstStrikeLocationPickerDialog(
            initialLat = seedLat,
            initialLng = seedLng,
            initialPlaceName = seedPlace,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            titleOverride = when {
                isAr -> "موقع مشترك لـ $count ضربات (${seedEvent.individualName})"
                isFr -> "Lieu commun pour $count strikes (${seedEvent.individualName})"
                else -> "Shared Location for $count Strikes (${seedEvent.individualName})"
            },
            confirmLabelOverride = when {
                isAr -> "تطبيق على $count ضربات"
                isFr -> "Appliquer à $count strikes"
                else -> "Apply to $count Strikes"
            },
            allowCategorySelection = false,
            initialIsFirstStrike = false,
            personName = seedEvent.individualName,
            existingPersonLocations = ownerMappedPoints,
            onConfirmWithCategory = null,
            onConfirm = onConfirm,
            onClear = onClear,
            onDismiss = onDismiss
        )
    }
}
