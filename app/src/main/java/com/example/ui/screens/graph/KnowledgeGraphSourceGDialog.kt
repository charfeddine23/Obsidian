package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.graph.SourceGProfile
import com.example.data.model.Individual
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.ui.theme.CosmicDarkSurface
import com.example.ui.theme.CosmicDarkSurfaceElevated
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayGlassSurfaceElevated
import com.example.ui.theme.DayOrange
import com.example.ui.theme.GlassDarkBorder
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonEmerald

@Composable
fun SourceGEditorDialog(
    initialProfile: SourceGProfile,
    totalIndividualsCount: Int,
    currentLang: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onSave: (SourceGProfile) -> Unit
) {
    val cardBg = if (isDarkTheme) CosmicDarkSurface else Color(0xFFFFFFFF)
    val borderCol = if (isDarkTheme) GlassDarkBorder else Color(0xFFE2E8F0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("kg_source_g_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = cardBg,
            border = BorderStroke(1.dp, borderCol)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                SourceGProfileFormContent(
                    initialProfile = initialProfile,
                    totalIndividualsCount = totalIndividualsCount,
                    currentLang = currentLang,
                    isDarkTheme = isDarkTheme,
                    showCloseButton = true,
                    onCancel = onDismiss,
                    onSave = onSave
                )
            }
        }
    }
}

@Composable
fun SourceGProfileFormContent(
    initialProfile: SourceGProfile,
    totalIndividualsCount: Int,
    currentLang: String,
    isDarkTheme: Boolean,
    titleOverride: String? = null,
    subtitleOverride: String? = null,
    showCloseButton: Boolean = false,
    nameInputTestTag: String = "kg_source_g_name_input",
    phoneInputTestTag: String = "kg_source_g_phone_input",
    notesInputTestTag: String = "kg_source_g_notes_input",
    cancelBtnTestTag: String = "kg_source_g_cancel_btn",
    saveBtnTestTag: String = "kg_source_g_save_btn",
    onCancel: () -> Unit,
    onSave: (SourceGProfile) -> Unit
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    var name by remember(initialProfile) { mutableStateOf(initialProfile.name) }
    var phone by remember(initialProfile) { mutableStateOf(initialProfile.phoneNumber) }
    var lengthStr by remember(initialProfile) {
        mutableStateOf(if (initialProfile.length > 0.0) Individual.formatNumber(initialProfile.length) else "")
    }
    var widthStr by remember(initialProfile) {
        mutableStateOf(if (initialProfile.width > 0.0) Individual.formatNumber(initialProfile.width) else "")
    }
    var sStr by remember(initialProfile) {
        mutableStateOf(if (initialProfile.sScore > 0.0) Individual.formatNumber(initialProfile.sScore) else "")
    }
    var fStr by remember(initialProfile) {
        mutableStateOf(if (initialProfile.fScore > 0.0) Individual.formatNumber(initialProfile.fScore) else "")
    }
    var cStr by remember(initialProfile) {
        mutableStateOf(if (initialProfile.cScore > 0.0) Individual.formatNumber(initialProfile.cScore) else "")
    }
    var notes by remember(initialProfile) { mutableStateOf(initialProfile.notes) }

    val parsedLength = IndividualViewModel.parseLocalizedDouble(lengthStr)?.coerceAtLeast(0.0) ?: 0.0
    val parsedWidth = IndividualViewModel.parseLocalizedDouble(widthStr)?.coerceAtLeast(0.0) ?: 0.0
    val parsedS = IndividualViewModel.parseLocalizedDouble(sStr)?.coerceAtLeast(0.0) ?: 0.0
    val parsedF = IndividualViewModel.parseLocalizedDouble(fStr)?.coerceAtLeast(0.0) ?: 0.0
    val parsedC = IndividualViewModel.parseLocalizedDouble(cStr)?.coerceAtLeast(0.0) ?: 0.0
    val previewSize = Individual.calculateSize(parsedLength, parsedWidth)
    val previewBoost = Individual.calculateBoost(parsedS, parsedF, parsedC, previewSize)

    val softBg = if (isDarkTheme) CosmicDarkSurfaceElevated else DayGlassSurfaceElevated
    val borderCol = if (isDarkTheme) GlassDarkBorder else Color(0xFFE2E8F0)
    val inkPrimary = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val inkMuted = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val amberAccent = if (isDarkTheme) NeonAmber else DayOrange
    val emeraldAccent = if (isDarkTheme) NeonEmerald else DayEmerald

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = amberAccent,
        unfocusedBorderColor = borderCol,
        focusedLabelColor = amberAccent,
        unfocusedLabelColor = inkMuted,
        focusedTextColor = inkPrimary,
        unfocusedTextColor = inkPrimary,
        cursorColor = amberAccent
    )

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
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(amberAccent.copy(alpha = 0.16f))
                        .border(1.dp, amberAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Hub,
                        contentDescription = null,
                        tint = amberAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = titleOverride ?: when {
                            isAr -> "معلومات G المصدر"
                            isFr -> "Profil G Source"
                            else -> "Source G Profile"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = inkPrimary
                    )
                    Text(
                        text = subtitleOverride ?: when {
                            isAr -> "الشخص المركزي الذي ضربه جميع القائمة ($totalIndividualsCount)"
                            isFr -> "Nœud central frappé par toute la liste ($totalIndividualsCount)"
                            else -> "Central hub struck by everyone in list ($totalIndividualsCount)"
                        },
                        fontSize = 11.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = inkMuted
                    )
                }
            }

            if (showCloseButton) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isAr) "إغلاق" else "Close",
                        tint = inkMuted
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(softBg)
                .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (isAr) "الحجم المحسوب" else "Size",
                    fontSize = 10.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = inkMuted
                )
                Text(
                    text = Individual.formatNumber(previewSize),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = inkPrimary
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "BOOST",
                    fontSize = 10.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = inkMuted
                )
                Text(
                    text = Individual.formatNumber(previewBoost),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = amberAccent
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isAr) "الروابط المركزية" else "Hub Links",
                    fontSize = 10.5.sp,
                    fontFamily = PlusJakartaSans,
                    color = inkMuted
                )
                Text(
                    text = "$totalIndividualsCount",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = emeraldAccent
                )
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(if (isAr) "الاسم / اللقب" else "Name / Alias") },
            placeholder = { Text(if (isAr) "مثال: G المصدر" else "e.g. Source G") },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(nameInputTestTag)
        )

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text(if (isAr) "رقم الهاتف" else "Phone Number") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(phoneInputTestTag)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = lengthStr,
                onValueChange = { lengthStr = it },
                label = { Text(if (isAr) "الطول" else "Length") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = widthStr,
                onValueChange = { widthStr = it },
                label = { Text(if (isAr) "العرض" else "Width") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = sStr,
                onValueChange = { sStr = it },
                label = { Text("S") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = fStr,
                onValueChange = { fStr = it },
                label = { Text("F") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = cStr,
                onValueChange = { cStr = it },
                label = { Text("C") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(if (isAr) "ملاحظات وتفاصيل" else "Notes & Context") },
            minLines = 2,
            maxLines = 4,
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(notesInputTestTag)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, borderCol),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag(cancelBtnTestTag)
            ) {
                Text(
                    text = when {
                        isAr -> "إلغاء"
                        isFr -> "Annuler"
                        else -> "Cancel"
                    },
                    color = inkPrimary,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = {
                    onSave(
                        initialProfile.copy(
                            name = name.trim(),
                            phoneNumber = phone.trim(),
                            length = parsedLength,
                            width = parsedWidth,
                            sScore = parsedS,
                            fScore = parsedF,
                            cScore = parsedC,
                            notes = notes.trim()
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = amberAccent,
                    contentColor = Color(0xFF14110B)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag(saveBtnTestTag)
            ) {
                Text(
                    text = when {
                        isAr -> "حفظ المعلومات"
                        isFr -> "Enregistrer"
                        else -> "Save Info"
                    },
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
