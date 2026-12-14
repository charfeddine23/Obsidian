package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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

@Composable
fun LinkPersonToGDialog(
    individuals: List<Individual>,
    sourceGDisplayName: String = "Source G",
    initialStrikerId: Long?,
    initialReceiverId: Long?,
    currentLang: String,
    isDarkTheme: Boolean,
    existingLinks: List<GraphPersonLink> = emptyList(),
    onRemoveLink: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onConfirmLink: (striker: Individual, receiver: Individual, label: String, weight: Int) -> Unit,
    onConfirmDoubleStrike: (
        strikerA: Individual,
        strikerB: Individual,
        targetG: Individual?,
        label: String,
        strikeCount: Int
    ) -> Unit = { _, _, _, _, _ -> }
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val individualsById = remember(individuals) { individuals.associateBy { it.id } }

    var selectedStrikerId by remember(individuals, initialStrikerId) {
        mutableStateOf(
            initialStrikerId?.takeIf { individualsById.containsKey(it) }
                ?: individuals.firstOrNull { KnowledgeGraphManager.isStrikerCategory(it.type) }?.id
        )
    }
    var selectedReceiverId by remember(individuals, initialReceiverId) {
        mutableStateOf(
            initialReceiverId?.takeIf { individualsById.containsKey(it) }
                ?: individuals.firstOrNull { KnowledgeGraphManager.isReceiverCategoryG(it.type) }?.id
        )
    }

    var isDoubleStrikeMode by remember { mutableStateOf(false) }
    var doubleStrikerAId by remember { mutableStateOf<Long?>(null) }
    var doubleStrikerBId by remember { mutableStateOf<Long?>(null) }

    var activePickerMode by remember { mutableStateOf<GraphPickerMode?>(null) }

    var weight by remember { mutableIntStateOf(1) }
    var noteLabel by remember { mutableStateOf("") }

    val cardBg = if (isDarkTheme) Color(0xFF0E131D) else Color(0xFFFFFFFF)
    val softBg = if (isDarkTheme) Color(0xFF151C29) else Color(0xFFF6F5F1)
    val borderCol = if (isDarkTheme) Color(0xFF253042) else Color(0xFFE5E3DB)
    val inkPrimary = if (isDarkTheme) Color(0xFFF4F6FA) else Color(0xFF161819)
    val inkMuted = if (isDarkTheme) Color(0xFF8E99AD) else Color(0xFF6B736E)
    val amberAccent = if (isDarkTheme) Color(0xFFF6BA59) else Color(0xFFC68B2C)
    val emeraldAccent = if (isDarkTheme) Color(0xFF22C58A) else Color(0xFF0E9B75)
    val lavenderAccent = if (isDarkTheme) Color(0xFFA855F7) else Color(0xFF7E22CE)
    val doubleCoral = if (isDarkTheme) Color(0xFFEF4444) else Color(0xFFDC2626)
    val sourceGColor = if (isDarkTheme) Color(0xFFFF8C42) else Color(0xFFD96B27)

    val selectedStriker = selectedStrikerId?.let { individualsById[it] }
    val selectedReceiver = selectedReceiverId?.let { individualsById[it] }
    val doubleA = doubleStrikerAId?.let { individualsById[it] }
    val doubleB = doubleStrikerBId?.let { individualsById[it] }

    val isSameCatLink = !isDoubleStrikeMode &&
        selectedStriker != null &&
        selectedReceiver != null &&
        KnowledgeGraphManager.isSameCategory(selectedStriker.type, selectedReceiver.type)

    val canConfirm = if (isDoubleStrikeMode) {
        doubleA != null && doubleB != null && doubleA.id != doubleB.id
    } else {
        selectedStriker != null &&
            selectedReceiver != null &&
            KnowledgeGraphManager.canLinkIndividuals(selectedStriker, selectedReceiver)
    }

    val headerAccent = if (isDoubleStrikeMode) doubleCoral else lavenderAccent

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
                                .background(headerAccent.copy(alpha = 0.16f))
                                .border(1.dp, headerAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddLink,
                                contentDescription = null,
                                tint = headerAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = when {
                                    isDoubleStrikeMode && isAr -> "الضربة المزدوجة (x2)"
                                    isDoubleStrikeMode -> "Double Strike (x2)"
                                    isSameCatLink && isAr -> "ربط نفس الصنف"
                                    isSameCatLink -> "Link Same Category"
                                    isAr -> "ربط Striker ← Receiver"
                                    isFr -> "Lier Striker → Receiver"
                                    else -> "Link Striker → Receiver"
                                },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlayfairDisplay,
                                color = inkPrimary
                            )
                            Text(
                                text = when {
                                    isAr -> "اختر الضارب والمستلم أو اضغط x2 لاختيار فردين"
                                    isFr -> "Choisissez Striker, Receiver ou x2 pour deux"
                                    else -> "Tap Striker, Receiver, or x2 to pick a pair"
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Slot 1: Striker
                    GraphSlotSelectorCard(
                        slotTitle = "Striker",
                        valueText = when {
                            !isDoubleStrikeMode && selectedStriker != null ->
                                "${selectedStriker.fullName} (${selectedStriker.type})"
                            isDoubleStrikeMode && doubleA != null && doubleB != null ->
                                if (isAr) "تم التفعيل عبر x2 (${doubleA.fullName} و ${doubleB.fullName})"
                                else "Paired via x2 (${doubleA.fullName} & ${doubleB.fullName})"
                            else -> if (isAr) "اضغط لاختيار الضارب من جميع الأصناف" else "Tap to choose Striker (all categories)"
                        },
                        badgeText = if (!isDoubleStrikeMode && selectedStriker != null) selectedStriker.type else "1",
                        accentColor = lavenderAccent,
                        isActive = !isDoubleStrikeMode && selectedStriker != null,
                        softBg = softBg,
                        borderCol = borderCol,
                        inkPrimary = inkPrimary,
                        inkMuted = inkMuted,
                        onClick = { activePickerMode = GraphPickerMode.SINGLE_STRIKER },
                        modifier = Modifier.testTag("kg_slot_striker")
                    )

                    // Slot 2: Receiver
                    GraphSlotSelectorCard(
                        slotTitle = "Receiver",
                        valueText = when {
                            selectedReceiver != null -> "${selectedReceiver.fullName} (${selectedReceiver.type})"
                            isDoubleStrikeMode -> "$sourceGDisplayName (${if (isAr) "الهدف الرئيسي" else "Source G"})"
                            else -> if (isAr) "اضغط لاختيار المستقبل" else "Tap to choose Receiver"
                        },
                        badgeText = selectedReceiver?.type ?: if (isDoubleStrikeMode) "G" else "2",
                        accentColor = if (isSameCatLink) lavenderAccent else if (isDoubleStrikeMode && selectedReceiver == null) sourceGColor else emeraldAccent,
                        isActive = selectedReceiver != null || isDoubleStrikeMode,
                        softBg = softBg,
                        borderCol = borderCol,
                        inkPrimary = inkPrimary,
                        inkMuted = inkMuted,
                        onClick = { activePickerMode = GraphPickerMode.SINGLE_RECEIVER },
                        modifier = Modifier.testTag("kg_slot_receiver")
                    )

                    // Slot 3: x2 (Choose 2 individuals)
                    GraphSlotSelectorCard(
                        slotTitle = "x2",
                        valueText = when {
                            isDoubleStrikeMode && doubleA != null && doubleB != null ->
                                "${doubleA.fullName} (${doubleA.type}) ⚡ ${doubleB.fullName} (${doubleB.type})"
                            else -> if (isAr) "اضغط لاختيار فردين لضربة مزدوجة" else "Tap to select 2 individuals"
                        },
                        badgeText = "2×",
                        accentColor = doubleCoral,
                        isActive = isDoubleStrikeMode && doubleA != null && doubleB != null,
                        softBg = softBg,
                        borderCol = borderCol,
                        inkPrimary = inkPrimary,
                        inkMuted = inkMuted,
                        onClick = { activePickerMode = GraphPickerMode.DOUBLE_STRIKER_PAIR },
                        modifier = Modifier.testTag("kg_slot_x2")
                    )

                    // Weight / Count stepper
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
                            text = if (isDoubleStrikeMode) {
                                if (isAr) "تكرار الضربة المزدوجة" else "Double Strike Count"
                            } else {
                                if (isAr) "قوة / وزن الرابط" else "Link Weight"
                            },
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
                                text = if (isDoubleStrikeMode) "2×$weight" else "×$weight",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = headerAccent,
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
                            focusedBorderColor = headerAccent,
                            unfocusedBorderColor = borderCol,
                            focusedLabelColor = headerAccent,
                            unfocusedLabelColor = inkMuted,
                            focusedTextColor = inkPrimary,
                            unfocusedTextColor = inkPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (canConfirm) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(headerAccent.copy(alpha = 0.12f))
                                .border(1.dp, headerAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isDoubleStrikeMode && doubleA != null && doubleB != null) {
                                val targetLabel = selectedReceiver?.fullName ?: sourceGDisplayName
                                Text(
                                    text = "${doubleA.fullName} ⚡ ${doubleB.fullName}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = doubleCoral,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = inkMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = targetLabel,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedReceiver != null) emeraldAccent else sourceGColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (selectedStriker != null && selectedReceiver != null) {
                                Text(
                                    text = "${selectedStriker.fullName} (${selectedStriker.type})",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = lavenderAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                if (isSameCatLink) {
                                    Text(
                                        text = "↔",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = lavenderAccent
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
                                    text = "${selectedReceiver.fullName} (${selectedReceiver.type})",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSameCatLink) lavenderAccent else emeraldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
                                val p1 = individualsById[link.strikerId]
                                val p2 = individualsById[link.receiverId]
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
                                            color = lavenderAccent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onRemoveLink(link.id) },
                                            modifier = Modifier
                                                .size(40.dp)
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
                            if (isDoubleStrikeMode && doubleA != null && doubleB != null) {
                                onConfirmDoubleStrike(doubleA, doubleB, selectedReceiver, noteLabel.trim(), weight)
                            } else if (selectedStriker != null && selectedReceiver != null) {
                                onConfirmLink(selectedStriker, selectedReceiver, noteLabel.trim(), weight)
                            }
                        },
                        enabled = canConfirm,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDoubleStrikeMode) doubleCoral else lavenderAccent,
                            contentColor = Color.White,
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
                                isDoubleStrikeMode && isAr -> "ربط x2"
                                isDoubleStrikeMode -> "Link x2"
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

    activePickerMode?.let { pickerMode ->
        GraphIndividualPickerDialog(
            mode = pickerMode,
            individuals = individuals,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            sourceGDisplayName = sourceGDisplayName,
            allowSourceG = pickerMode == GraphPickerMode.SINGLE_RECEIVER && isDoubleStrikeMode,
            isSourceGSelected = isDoubleStrikeMode && selectedReceiverId == null,
            initialSelectedIds = when (pickerMode) {
                GraphPickerMode.SINGLE_STRIKER -> listOfNotNull(selectedStrikerId)
                GraphPickerMode.SINGLE_RECEIVER -> listOfNotNull(selectedReceiverId)
                GraphPickerMode.DOUBLE_STRIKER_PAIR,
                GraphPickerMode.SWAP_PAIR -> listOfNotNull(doubleStrikerAId, doubleStrikerBId)
            },
            lockedPartner = if (pickerMode == GraphPickerMode.SINGLE_RECEIVER && !isDoubleStrikeMode) {
                selectedStriker
            } else {
                null
            },
            onlyGReceivers = pickerMode == GraphPickerMode.SINGLE_RECEIVER && isDoubleStrikeMode,
            onDismiss = { activePickerMode = null },
            onSelectSingle = { picked ->
                when (pickerMode) {
                    GraphPickerMode.SINGLE_STRIKER -> {
                        isDoubleStrikeMode = false
                        selectedStrikerId = picked.id
                        val curRec = selectedReceiverId?.let { individualsById[it] }
                        if (curRec != null && !KnowledgeGraphManager.canLinkIndividuals(picked, curRec)) {
                            selectedReceiverId = null
                        }
                    }
                    GraphPickerMode.SINGLE_RECEIVER -> {
                        selectedReceiverId = picked.id
                    }
                    GraphPickerMode.DOUBLE_STRIKER_PAIR,
                    GraphPickerMode.SWAP_PAIR -> Unit
                }
                activePickerMode = null
            },
            onSelectSourceG = {
                selectedReceiverId = null
                activePickerMode = null
            },
            onConfirmPair = { first, second ->
                isDoubleStrikeMode = true
                doubleStrikerAId = first.id
                doubleStrikerBId = second.id
                val curRec = selectedReceiverId?.let { individualsById[it] }
                if (curRec != null && !KnowledgeGraphManager.isReceiverCategoryG(curRec.type)) {
                    selectedReceiverId = null
                }
                activePickerMode = null
            }
        )
    }
}

@Composable
fun GraphSlotSelectorCard(
    slotTitle: String,
    valueText: String,
    badgeText: String,
    accentColor: Color,
    isActive: Boolean,
    softBg: Color,
    borderCol: Color,
    inkPrimary: Color,
    inkMuted: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActive) accentColor.copy(alpha = 0.11f) else softBg)
            .border(
                width = if (isActive) 1.3.dp else 1.dp,
                color = if (isActive) accentColor.copy(alpha = 0.65f) else borderCol,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accentColor.copy(alpha = 0.18f))
                .border(1.dp, accentColor.copy(alpha = 0.50f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeText,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = PlusJakartaSans,
                color = accentColor
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = slotTitle,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = accentColor
            )
            Text(
                text = valueText,
                fontSize = 13.5.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                fontFamily = PlusJakartaSans,
                color = if (isActive) inkPrimary else inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = slotTitle,
            tint = if (isActive) accentColor else inkMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

