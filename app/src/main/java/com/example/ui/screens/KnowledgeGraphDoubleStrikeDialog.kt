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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.graph.DoubleStrikeLink
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.model.Individual
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans

@Composable
fun DoubleStrikeLinkDialog(
    individuals: List<Individual>,
    sourceGDisplayName: String,
    initialStrikerAId: Long?,
    initialTargetGId: Long?,
    currentLang: String,
    isDarkTheme: Boolean,
    existingDoubleStrikes: List<DoubleStrikeLink> = emptyList(),
    onRemoveDoubleStrike: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onConfirmDoubleStrike: (
        strikerA: Individual,
        strikerB: Individual,
        targetG: Individual?,
        label: String,
        strikeCount: Int
    ) -> Unit
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val individualsById = remember(individuals) { individuals.associateBy { it.id } }
    val strikers = remember(individuals) {
        individuals.filter { KnowledgeGraphManager.isStrikerCategory(it.type) }
    }
    val gReceivers = remember(individuals) {
        individuals.filter { KnowledgeGraphManager.isReceiverCategoryG(it.type) }
    }

    var selectedStrikerAId by remember(strikers, initialStrikerAId) {
        mutableStateOf(
            initialStrikerAId?.takeIf { id -> strikers.any { it.id == id } }
                ?: strikers.firstOrNull()?.id
        )
    }
    var selectedStrikerBId by remember(strikers, initialStrikerAId) {
        mutableStateOf(
            strikers.firstOrNull { it.id != selectedStrikerAId }?.id
        )
    }
    var selectedTargetGId by remember(gReceivers, initialTargetGId) {
        mutableStateOf(
            initialTargetGId?.takeIf { id -> gReceivers.any { it.id == id } }
        )
    }

    var activePickerMode by remember { mutableStateOf<GraphPickerMode?>(null) }
    var strikeCount by remember { mutableIntStateOf(1) }
    var noteLabel by remember { mutableStateOf("") }

    val cardBg = if (isDarkTheme) Color(0xFF0E131D) else Color(0xFFFFFFFF)
    val softBg = if (isDarkTheme) Color(0xFF151C29) else Color(0xFFF6F5F1)
    val borderCol = if (isDarkTheme) Color(0xFF253042) else Color(0xFFE5E3DB)
    val inkPrimary = if (isDarkTheme) Color(0xFFF4F6FA) else Color(0xFF161819)
    val inkMuted = if (isDarkTheme) Color(0xFF8E99AD) else Color(0xFF6B736E)
    val doubleCoral = if (isDarkTheme) Color(0xFFEF4444) else Color(0xFFDC2626)
    val emeraldAccent = if (isDarkTheme) Color(0xFF22C58A) else Color(0xFF0E9B75)
    val sourceGColor = if (isDarkTheme) Color(0xFFFF8C42) else Color(0xFFD96B27)

    val strikerA = selectedStrikerAId?.let { individualsById[it] }?.takeIf { KnowledgeGraphManager.isStrikerCategory(it.type) }
    val strikerB = selectedStrikerBId?.let { if (it != selectedStrikerAId) individualsById[it] else null }?.takeIf { KnowledgeGraphManager.isStrikerCategory(it.type) }
    val targetG = selectedTargetGId?.let { id -> gReceivers.find { it.id == id } }
    val canConfirm = strikerA != null && strikerB != null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("kg_double_strike_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = cardBg,
            border = BorderStroke(1.dp, borderCol)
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
                                .background(doubleCoral.copy(alpha = 0.16f))
                                .border(1.dp, doubleCoral.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = doubleCoral,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = when {
                                    isAr -> "الضربة المزدوجة (2×)"
                                    isFr -> "Double Frappe (2×)"
                                    else -> "Double Strike (2×)"
                                },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlayfairDisplay,
                                color = inkPrimary
                            )
                            Text(
                                text = when {
                                    isAr -> "ربط شخصين يضربان G مع بعض"
                                    isFr -> "Associer deux frappeurs visant un G"
                                    else -> "Pair two strikers who strike G together"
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
                    if (strikers.size < 2) {
                        Text(
                            text = when {
                                isAr -> "يلزم وجود ضاربين اثنين على الأقل (M / TS / FG) لإنشاء ضربة مزدوجة."
                                isFr -> "Au moins deux frappeurs (M / TS / FG) sont requis."
                                else -> "At least two strikers (M / TS / FG) are required for a Double Strike."
                            },
                            fontSize = 12.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = inkMuted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(softBg)
                                .padding(14.dp)
                        )
                    } else {
                        GraphSlotSelectorCard(
                            slotTitle = if (isAr) "الضاربان (x2)" else "2× Strikers",
                            valueText = if (strikerA != null && strikerB != null) {
                                "${strikerA.fullName} (${strikerA.type}) ⚡ ${strikerB.fullName} (${strikerB.type})"
                            } else {
                                if (isAr) "اضغط لاختيار فردين من القائمة" else "Tap to choose 2 strikers"
                            },
                            badgeText = "2×",
                            accentColor = doubleCoral,
                            isActive = strikerA != null && strikerB != null,
                            softBg = softBg,
                            borderCol = borderCol,
                            inkPrimary = inkPrimary,
                            inkMuted = inkMuted,
                            onClick = { activePickerMode = GraphPickerMode.DOUBLE_STRIKER_PAIR },
                            modifier = Modifier.testTag("kg_ds_slot_pair")
                        )

                        GraphSlotSelectorCard(
                            slotTitle = "Receiver",
                            valueText = targetG?.let { "${it.fullName} (G)" }
                                ?: "$sourceGDisplayName (${if (isAr) "الهدف الرئيسي" else "Source G"})",
                            badgeText = "G",
                            accentColor = if (targetG != null) emeraldAccent else sourceGColor,
                            isActive = true,
                            softBg = softBg,
                            borderCol = borderCol,
                            inkPrimary = inkPrimary,
                            inkMuted = inkMuted,
                            onClick = { activePickerMode = GraphPickerMode.SINGLE_RECEIVER },
                            modifier = Modifier.testTag("kg_ds_slot_target")
                        )
                    }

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
                            text = if (isAr) "تكرار الضربة المزدوجة" else "Double Strike Count",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = PlusJakartaSans,
                            color = inkPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (strikeCount > 1) strikeCount-- },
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
                                text = "2×$strikeCount",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = doubleCoral,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            IconButton(
                                onClick = { if (strikeCount < 99) strikeCount++ },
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
                        label = { Text(if (isAr) "وصف الضربة المزدوجة (اختياري)" else "Double Strike Note (Optional)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = doubleCoral,
                            unfocusedBorderColor = borderCol,
                            focusedLabelColor = doubleCoral,
                            unfocusedLabelColor = inkMuted,
                            focusedTextColor = inkPrimary,
                            unfocusedTextColor = inkPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (strikerA != null && strikerB != null) {
                        val targetName = targetG?.fullName ?: sourceGDisplayName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(doubleCoral.copy(alpha = 0.12f))
                                .border(1.dp, doubleCoral.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "${strikerA.fullName} ⚡ ${strikerB.fullName}",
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
                                text = targetName,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (targetG != null) emeraldAccent else sourceGColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (existingDoubleStrikes.isNotEmpty()) {
                        Text(
                            text = if (isAr) "الضربات المزدوجة الحالية (${existingDoubleStrikes.size})" else "Active 2× Strikes (${existingDoubleStrikes.size})",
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
                            existingDoubleStrikes.forEach { ds ->
                                val a = individualsById[ds.strikerAId]
                                val b = individualsById[ds.strikerBId]
                                val target = ds.targetGId?.let { id -> individualsById[id]?.fullName } ?: sourceGDisplayName
                                if (a != null && b != null) {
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
                                            text = "⚡ ${a.fullName} + ${b.fullName} → $target (2×${ds.strikeCount})",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = PlusJakartaSans,
                                            color = doubleCoral,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onRemoveDoubleStrike(ds.id) },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("kg_remove_ds_${ds.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LinkOff,
                                                contentDescription = if (isAr) "حذف" else "Remove",
                                                tint = doubleCoral,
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
                        border = BorderStroke(1.dp, borderCol),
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
                            if (strikerA != null && strikerB != null) {
                                onConfirmDoubleStrike(strikerA, strikerB, targetG, noteLabel.trim(), strikeCount)
                            }
                        },
                        enabled = canConfirm,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = doubleCoral,
                            contentColor = Color.White,
                            disabledContainerColor = borderCol,
                            disabledContentColor = inkMuted
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("kg_ds_confirm_btn")
                    ) {
                        Text(
                            text = when {
                                isAr -> "ربط الضربة المزدوجة"
                                isFr -> "Créer Double"
                                else -> "Link 2× Strike"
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
            allowSourceG = pickerMode == GraphPickerMode.SINGLE_RECEIVER,
            isSourceGSelected = selectedTargetGId == null,
            initialSelectedIds = when (pickerMode) {
                GraphPickerMode.DOUBLE_STRIKER_PAIR -> listOfNotNull(selectedStrikerAId, selectedStrikerBId)
                GraphPickerMode.SINGLE_RECEIVER -> listOfNotNull(selectedTargetGId)
                else -> emptyList()
            },
            onlyGReceivers = pickerMode == GraphPickerMode.SINGLE_RECEIVER,
            onDismiss = { activePickerMode = null },
            onSelectSingle = { picked ->
                selectedTargetGId = picked.id
                activePickerMode = null
            },
            onSelectSourceG = {
                selectedTargetGId = null
                activePickerMode = null
            },
            onConfirmPair = { first, second ->
                selectedStrikerAId = first.id
                selectedStrikerBId = second.id
                activePickerMode = null
            }
        )
    }
}
