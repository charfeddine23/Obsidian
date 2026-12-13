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

@OptIn(ExperimentalLayoutApi::class)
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
    var selectedStrikerBId by remember(strikers, selectedStrikerAId) {
        mutableStateOf(
            strikers.firstOrNull { it.id != selectedStrikerAId }?.id
        )
    }
    // null = Source G
    var selectedTargetGId by remember(gReceivers, initialTargetGId) {
        mutableStateOf(
            initialTargetGId?.takeIf { id -> gReceivers.any { it.id == id } }
        )
    }
    var strikeCount by remember { mutableIntStateOf(1) }
    var noteLabel by remember { mutableStateOf("") }

    val cardBg = if (isDarkTheme) Color(0xFF0E131D) else Color(0xFFFFFFFF)
    val softBg = if (isDarkTheme) Color(0xFF151C29) else Color(0xFFF6F5F1)
    val borderCol = if (isDarkTheme) Color(0xFF253042) else Color(0xFFE5E3DB)
    val inkPrimary = if (isDarkTheme) Color(0xFFF4F6FA) else Color(0xFF161819)
    val inkMuted = if (isDarkTheme) Color(0xFF8E99AD) else Color(0xFF6B736E)
    val doubleCoral = if (isDarkTheme) Color(0xFFFF5A6E) else Color(0xFFD63B52)
    val amberAccent = if (isDarkTheme) Color(0xFFF6BA59) else Color(0xFFC68B2C)
    val emeraldAccent = if (isDarkTheme) Color(0xFF22C58A) else Color(0xFF0E9B75)
    val sourceGColor = if (isDarkTheme) Color(0xFFFF8C42) else Color(0xFFD96B27)

    val strikerA = strikers.find { it.id == selectedStrikerAId }
    val strikerB = strikers.find { it.id == selectedStrikerBId && it.id != selectedStrikerAId }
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Text(
                        text = when {
                            isAr -> "1. الضارب الأول"
                            isFr -> "1. Premier frappeur"
                            else -> "1. First Striker"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = amberAccent
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        strikers.forEach { person ->
                            val selected = person.id == selectedStrikerAId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) amberAccent.copy(alpha = 0.22f) else softBg)
                                    .border(
                                        1.dp,
                                        if (selected) amberAccent else borderCol,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        selectedStrikerAId = person.id
                                        if (selectedStrikerBId == person.id) {
                                            selectedStrikerBId = strikers.firstOrNull { it.id != person.id }?.id
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("kg_ds_striker1_${person.id}")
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

                    Text(
                        text = when {
                            isAr -> "2. الضارب الثاني (الشريك)"
                            isFr -> "2. Second frappeur (Partenaire)"
                            else -> "2. Second Striker (Partner)"
                        },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = doubleCoral
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        strikers.filter { it.id != selectedStrikerAId }.forEach { person ->
                            val selected = person.id == selectedStrikerBId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) doubleCoral.copy(alpha = 0.22f) else softBg)
                                    .border(
                                        1.dp,
                                        if (selected) doubleCoral else borderCol,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable { selectedStrikerBId = person.id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("kg_ds_striker2_${person.id}")
                            ) {
                                Text(
                                    text = "${person.fullName} (${person.type})",
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontFamily = PlusJakartaSans,
                                    color = if (selected) doubleCoral else inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Text(
                        text = when {
                            isAr -> "3. الهدف المستلم للضربة (G أو G المصدر)"
                            isFr -> "3. Cible G (G ou G Source)"
                            else -> "3. Target Receiver (G or Source G)"
                        },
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
                        val sourceSelected = selectedTargetGId == null
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sourceSelected) sourceGColor.copy(alpha = 0.22f) else softBg)
                                .border(
                                    1.dp,
                                    if (sourceSelected) sourceGColor else borderCol,
                                    RoundedCornerShape(50)
                                )
                                .clickable { selectedTargetGId = null }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("kg_ds_target_source_g")
                        ) {
                            Text(
                                text = sourceGDisplayName,
                                fontSize = 12.sp,
                                fontWeight = if (sourceSelected) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = PlusJakartaSans,
                                color = if (sourceSelected) sourceGColor else inkPrimary
                            )
                        }

                        gReceivers.forEach { person ->
                            val selected = person.id == selectedTargetGId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) emeraldAccent.copy(alpha = 0.22f) else softBg)
                                    .border(
                                        1.dp,
                                        if (selected) emeraldAccent else borderCol,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable { selectedTargetGId = person.id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("kg_ds_target_g_${person.id}")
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

                // Double strike count stepper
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
                            val a = individuals.find { it.id == ds.strikerAId }
                            val b = individuals.find { it.id == ds.strikerBId }
                            val target = ds.targetGId?.let { id -> individuals.find { it.id == id }?.fullName } ?: sourceGDisplayName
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
                                            .size(32.dp)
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
}
