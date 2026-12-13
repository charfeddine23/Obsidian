package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.graph.GraphPersonLink
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.graph.SourceGProfile
import com.example.data.model.Individual
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel

@Composable
fun SourceGEditorDialog(
    initialProfile: SourceGProfile,
    totalIndividualsCount: Int,
    currentLang: String,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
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

    val cardBg = if (isDarkTheme) Color(0xFF0E131D) else Color(0xFFFFFFFF)
    val softBg = if (isDarkTheme) Color(0xFF151C29) else Color(0xFFF6F5F1)
    val borderCol = if (isDarkTheme) Color(0xFF253042) else Color(0xFFE5E3DB)
    val inkPrimary = if (isDarkTheme) Color(0xFFF4F6FA) else Color(0xFF161819)
    val inkMuted = if (isDarkTheme) Color(0xFF8E99AD) else Color(0xFF6B736E)
    val amberAccent = if (isDarkTheme) Color(0xFFF6BA59) else Color(0xFFC68B2C)
    val emeraldAccent = if (isDarkTheme) Color(0xFF22C58A) else Color(0xFF0E9B75)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = amberAccent,
        unfocusedBorderColor = borderCol,
        focusedLabelColor = amberAccent,
        unfocusedLabelColor = inkMuted,
        focusedTextColor = inkPrimary,
        unfocusedTextColor = inkPrimary,
        cursorColor = amberAccent
    )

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
            border = androidx.compose.foundation.BorderStroke(1.dp, borderCol)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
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
                                text = when {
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
                                text = when {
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

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isAr) "إغلاق" else "Close",
                            tint = inkMuted
                        )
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
                        .testTag("kg_source_g_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (isAr) "رقم الهاتف" else "Phone Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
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
                        .testTag("kg_source_g_notes_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, borderCol),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("kg_source_g_cancel_btn")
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
                            .testTag("kg_source_g_save_btn")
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LinkPersonToGDialog(
    individuals: List<Individual>,
    initialStrikerId: Long?,
    initialReceiverId: Long?,
    currentLang: String,
    isDarkTheme: Boolean,
    existingLinks: List<GraphPersonLink> = emptyList(),
    onRemoveLink: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onConfirmLink: (striker: Individual, receiver: Individual, label: String, weight: Int) -> Unit
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val strikers = remember(individuals) {
        individuals.filter { KnowledgeGraphManager.isStrikerCategory(it.type) }
    }
    val gReceivers = remember(individuals) {
        individuals.filter { KnowledgeGraphManager.isReceiverCategoryG(it.type) }
    }
    val availableCategories = remember(individuals) {
        individuals.map { it.type.trim().uppercase() }.filter { it.isNotEmpty() }.distinct()
    }
    val defaultSameCategory = remember(individuals, availableCategories) {
        availableCategories.firstOrNull { cat ->
            individuals.count { it.type.trim().equals(cat, ignoreCase = true) } >= 2
        } ?: availableCategories.firstOrNull().orEmpty()
    }

    var isSameCategoryMode by remember { mutableStateOf(false) }
    var selectedCategory by remember(defaultSameCategory) { mutableStateOf(defaultSameCategory) }

    val sameCatCandidates = remember(individuals, selectedCategory) {
        individuals.filter { it.type.trim().equals(selectedCategory, ignoreCase = true) }
    }

    var selectedStrikerId by remember(strikers, initialStrikerId) {
        mutableStateOf(
            initialStrikerId?.takeIf { id -> strikers.any { it.id == id } }
                ?: strikers.firstOrNull()?.id
        )
    }
    var selectedReceiverId by remember(gReceivers, initialReceiverId) {
        mutableStateOf(
            initialReceiverId?.takeIf { id -> gReceivers.any { it.id == id } }
                ?: gReceivers.firstOrNull()?.id
        )
    }

    var samePersonAId by remember(sameCatCandidates) {
        mutableStateOf(sameCatCandidates.firstOrNull()?.id)
    }
    var samePersonBId by remember(sameCatCandidates, samePersonAId) {
        mutableStateOf(sameCatCandidates.firstOrNull { it.id != samePersonAId }?.id)
    }

    var weight by remember { mutableIntStateOf(1) }
    var noteLabel by remember { mutableStateOf("") }

    val cardBg = if (isDarkTheme) Color(0xFF0E131D) else Color(0xFFFFFFFF)
    val softBg = if (isDarkTheme) Color(0xFF151C29) else Color(0xFFF6F5F1)
    val borderCol = if (isDarkTheme) Color(0xFF253042) else Color(0xFFE5E3DB)
    val inkPrimary = if (isDarkTheme) Color(0xFFF4F6FA) else Color(0xFF161819)
    val inkMuted = if (isDarkTheme) Color(0xFF8E99AD) else Color(0xFF6B736E)
    val amberAccent = if (isDarkTheme) Color(0xFFF6BA59) else Color(0xFFC68B2C)
    val emeraldAccent = if (isDarkTheme) Color(0xFF22C58A) else Color(0xFF0E9B75)
    val lavenderAccent = if (isDarkTheme) Color(0xFF9B8AFB) else Color(0xFF6D5BD0)
    val sameCatAccent = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)

    val selectedStriker = strikers.find { it.id == selectedStrikerId }
    val selectedReceiver = gReceivers.find { it.id == selectedReceiverId }
    val selectedSameA = sameCatCandidates.find { it.id == samePersonAId }
    val selectedSameB = sameCatCandidates.find { it.id == samePersonBId && it.id != samePersonAId }

    val firstToConfirm = if (isSameCategoryMode) selectedSameA else selectedStriker
    val secondToConfirm = if (isSameCategoryMode) selectedSameB else selectedReceiver
    val canConfirm = firstToConfirm != null && secondToConfirm != null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("kg_link_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = cardBg,
            border = androidx.compose.foundation.BorderStroke(1.dp, borderCol)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .padding(18.dp),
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
                                .background((if (isSameCategoryMode) sameCatAccent else lavenderAccent).copy(alpha = 0.16f))
                                .border(1.dp, (if (isSameCategoryMode) sameCatAccent else lavenderAccent).copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddLink,
                                contentDescription = null,
                                tint = if (isSameCategoryMode) sameCatAccent else lavenderAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = when {
                                    isSameCategoryMode && isAr -> "ربط شخصين من نفس الصنف"
                                    isSameCategoryMode && isFr -> "Lier la même catégorie"
                                    isSameCategoryMode -> "Link Same Category"
                                    isAr -> "ربط ضارب ← مستقبل G"
                                    isFr -> "Lier Frappeur → Receveur G"
                                    else -> "Link Striker → G Receiver"
                                },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlayfairDisplay,
                                color = inkPrimary
                            )
                            Text(
                                text = when {
                                    isSameCategoryMode && isAr -> "ربط أي شخصين ينتميان إلى نفس الفئة"
                                    isSameCategoryMode -> "Connect any two people sharing the same category"
                                    isAr -> "المستقبلون فئة G فقط والضاربون باقي الفئات"
                                    isFr -> "Receveurs : catégorie G • Frappeurs : autres catégories"
                                    else -> "Receivers: G category • Strikers: M, TS, FG"
                                },
                                fontSize = 11.5.sp,
                                fontFamily = PlusJakartaSans,
                                color = inkMuted
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isAr) "إغلاق" else "Close",
                            tint = inkMuted
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                // Mode Switch: Striker -> G  vs  Same Category <->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(softBg)
                        .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (!isSameCategoryMode) lavenderAccent.copy(alpha = 0.22f) else Color.Transparent)
                            .border(
                                1.dp,
                                if (!isSameCategoryMode) lavenderAccent else Color.Transparent,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { isSameCategoryMode = false }
                            .padding(vertical = 9.dp)
                            .testTag("kg_link_mode_striker_to_g"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isAr) "ضارب ← G" else "Striker → G",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = if (!isSameCategoryMode) lavenderAccent else inkMuted,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSameCategoryMode) sameCatAccent.copy(alpha = 0.22f) else Color.Transparent)
                            .border(
                                1.dp,
                                if (isSameCategoryMode) sameCatAccent else Color.Transparent,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { isSameCategoryMode = true }
                            .padding(vertical = 9.dp)
                            .testTag("kg_link_mode_same_category"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isAr) "نفس الصنف ↔" else "Same Category",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = if (isSameCategoryMode) sameCatAccent else inkMuted,
                            maxLines = 1
                        )
                    }
                }

                if (isSameCategoryMode) {
                    Text(
                        text = if (isAr) "اختر الصنف" else "Select Category",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = sameCatAccent
                    )
                    if (availableCategories.isEmpty()) {
                        Text(
                            text = if (isAr) "لا يوجد أشخاص في السجل بعد." else "No individuals in records yet.",
                            fontSize = 12.sp,
                            color = inkMuted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(softBg)
                                .padding(12.dp)
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableCategories.forEach { cat ->
                                val count = individuals.count { it.type.trim().equals(cat, ignoreCase = true) }
                                val selected = selectedCategory.equals(cat, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) sameCatAccent.copy(alpha = 0.22f) else softBg)
                                        .border(
                                            1.dp,
                                            if (selected) sameCatAccent else borderCol,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable { selectedCategory = cat }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                        .testTag("kg_same_cat_pill_$cat")
                                ) {
                                    Text(
                                        text = "$cat ($count)",
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontFamily = PlusJakartaSans,
                                        color = if (selected) sameCatAccent else inkPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (sameCatCandidates.size < 2) {
                        Text(
                            text = if (isAr) {
                                "يلزم شخصان على الأقل من صنف $selectedCategory للربط بينهما."
                            } else {
                                "At least 2 people in category $selectedCategory are required to link."
                            },
                            fontSize = 12.sp,
                            color = inkMuted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(softBg)
                                .padding(12.dp)
                        )
                    } else {
                        Text(
                            text = if (isAr) "1. الشخص الأول ($selectedCategory)" else "1. First Person ($selectedCategory)",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = sameCatAccent
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            sameCatCandidates.forEach { person ->
                                val selected = person.id == samePersonAId
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) sameCatAccent.copy(alpha = 0.22f) else softBg)
                                        .border(
                                            1.dp,
                                            if (selected) sameCatAccent else borderCol,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable {
                                            samePersonAId = person.id
                                            if (samePersonBId == person.id) {
                                                samePersonBId = sameCatCandidates.firstOrNull { it.id != person.id }?.id
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("kg_same_pick_a_${person.id}")
                                ) {
                                    Text(
                                        text = "${person.fullName} (${person.type})",
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontFamily = PlusJakartaSans,
                                        color = if (selected) sameCatAccent else inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (isAr) "2. الشخص الثاني ($selectedCategory)" else "2. Second Person ($selectedCategory)",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = emeraldAccent
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            sameCatCandidates.filter { it.id != samePersonAId }.forEach { person ->
                                val selected = person.id == samePersonBId
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) emeraldAccent.copy(alpha = 0.22f) else softBg)
                                        .border(
                                            1.dp,
                                            if (selected) emeraldAccent else borderCol,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable { samePersonBId = person.id }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("kg_same_pick_b_${person.id}")
                                ) {
                                    Text(
                                        text = "${person.fullName} (${person.type})",
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontFamily = PlusJakartaSans,
                                        color = if (selected) emeraldAccent else inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Striker selector (non-G categories)
                    Text(
                        text = when {
                            isAr -> "1. الضارب (M / TS / FG)"
                            isFr -> "1. Frappeur (M / TS / FG)"
                            else -> "1. Striker (M / TS / FG)"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = amberAccent
                    )
                    if (strikers.isEmpty()) {
                        Text(
                            text = when {
                                isAr -> "لا يوجد أشخاص من فئات M أو TS أو FG في السجل بعد."
                                else -> "No M, TS, or FG strikers found in records yet."
                            },
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            color = inkMuted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(softBg)
                                .padding(12.dp)
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            strikers.forEach { person ->
                                val selected = person.id == selectedStrikerId
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (selected) amberAccent.copy(alpha = 0.22f) else softBg
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) amberAccent else borderCol,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable { selectedStrikerId = person.id }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("kg_pick_striker_${person.id}")
                                ) {
                                    Text(
                                        text = "${person.fullName} (${person.type})",
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontFamily = PlusJakartaSans,
                                        color = if (selected) amberAccent else inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Receiver selector (G category ONLY)
                    Text(
                        text = when {
                            isAr -> "2. المستقبل للضربات (فئة G)"
                            isFr -> "2. Receveur des strikes (Catégorie G)"
                            else -> "2. Strike Receiver (Category G)"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = emeraldAccent
                    )
                    if (gReceivers.isEmpty()) {
                        Text(
                            text = when {
                                isAr -> "لا يوجد أشخاص من فئة G في السجل بعد. أضف شخصاً بفئة G أولاً."
                                else -> "No G category individuals found yet. Add a G record first."
                            },
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            color = inkMuted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(softBg)
                                .padding(12.dp)
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            gReceivers.forEach { person ->
                                val selected = person.id == selectedReceiverId
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (selected) emeraldAccent.copy(alpha = 0.22f) else softBg
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) emeraldAccent else borderCol,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable { selectedReceiverId = person.id }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("kg_pick_receiver_${person.id}")
                                ) {
                                    Text(
                                        text = "${person.fullName} (G)",
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontFamily = PlusJakartaSans,
                                        color = if (selected) emeraldAccent else inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Strike weight + label
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(softBg)
                        .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isAr) "قوة / وزن الرابط" else "Link Weight",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = inkPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (weight > 1) weight-- },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(cardBg)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = if (isAr) "إنقاص" else "Decrease",
                                tint = inkPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "×$weight",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = if (isSameCategoryMode) sameCatAccent else lavenderAccent,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        IconButton(
                            onClick = { if (weight < 99) weight++ },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(cardBg)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = if (isAr) "زيادة" else "Increase",
                                tint = inkPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = noteLabel,
                    onValueChange = { noteLabel = it },
                    label = { Text(if (isAr) "وصف الرابط (اختياري)" else "Link Note (Optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isSameCategoryMode) sameCatAccent else lavenderAccent,
                        unfocusedBorderColor = borderCol,
                        focusedLabelColor = if (isSameCategoryMode) sameCatAccent else lavenderAccent,
                        unfocusedLabelColor = inkMuted,
                        focusedTextColor = inkPrimary,
                        unfocusedTextColor = inkPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (firstToConfirm != null && secondToConfirm != null) {
                    val previewAccent = if (isSameCategoryMode) sameCatAccent else lavenderAccent
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(previewAccent.copy(alpha = 0.12f))
                            .border(1.dp, previewAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "${firstToConfirm.fullName} (${firstToConfirm.type})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSameCategoryMode) sameCatAccent else amberAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        if (isSameCategoryMode) {
                            Text(
                                text = "↔",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = sameCatAccent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = lavenderAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${secondToConfirm.fullName} (${secondToConfirm.type})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = emeraldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (existingLinks.isNotEmpty()) {
                    Text(
                        text = if (isAr) "الروابط الحالية (${existingLinks.size})" else "Active Links (${existingLinks.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = inkMuted
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(softBg)
                            .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingLinks.forEach { link ->
                            val p1 = individuals.find { it.id == link.strikerId }
                            val p2 = individuals.find { it.id == link.receiverId }
                            if (p1 != null && p2 != null) {
                                val same = KnowledgeGraphManager.isSameCategory(p1.type, p2.type)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cardBg)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${p1.fullName} (${p1.type}) ${if (same) "↔" else "→"} ${p2.fullName} (${p2.type}) ×${link.strikeWeight}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = PlusJakartaSans,
                                        color = if (same) sameCatAccent else inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onRemoveLink(link.id) },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("kg_remove_link_${link.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LinkOff,
                                            contentDescription = if (isAr) "حذف الرابط" else "Remove Link",
                                            tint = Color(0xFFF05252),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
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
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, borderCol),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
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
                            if (firstToConfirm != null && secondToConfirm != null) {
                                onConfirmLink(firstToConfirm, secondToConfirm, noteLabel.trim(), weight)
                            }
                        },
                        enabled = canConfirm,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSameCategoryMode) sameCatAccent else amberAccent,
                            contentColor = Color(0xFF14110B),
                            disabledContainerColor = borderCol,
                            disabledContentColor = inkMuted
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("kg_link_confirm_btn")
                    ) {
                        Text(
                            text = when {
                                isAr -> "تأكيد الربط"
                                isFr -> "Lier"
                                else -> "Create Link"
                            },
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
