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
    val gReceivers = remember(individuals) {
        individuals.filter { KnowledgeGraphManager.isReceiverCategoryG(it.type) }
    }

    var selectedStrikerAId by remember { mutableStateOf<Long?>(null) }
    var selectedStrikerBId by remember { mutableStateOf<Long?>(null) }
    var selectedTargetGId by remember(gReceivers, initialTargetGId) {
        mutableStateOf(
            initialTargetGId?.takeIf { id -> gReceivers.any { it.id == id } }
        )
    }

    var activePickerMode by remember { mutableStateOf<GraphPickerMode?>(null) }
    var showExistingDoubleLinksDialog by remember { mutableStateOf(false) }

    val cardBg = if (isDarkTheme) Color(0xFF0E131D) else Color(0xFFFFFFFF)
    val softBg = if (isDarkTheme) Color(0xFF151C29) else Color(0xFFF6F5F1)
    val borderCol = if (isDarkTheme) Color(0xFF253042) else Color(0xFFE5E3DB)
    val inkPrimary = if (isDarkTheme) Color(0xFFF4F6FA) else Color(0xFF161819)
    val inkMuted = if (isDarkTheme) Color(0xFF8E99AD) else Color(0xFF6B736E)
    val doubleRed = if (isDarkTheme) Color(0xFFEF4444) else Color(0xFFDC2626)
    val emeraldAccent = if (isDarkTheme) Color(0xFF22C58A) else Color(0xFF0E9B75)
    val sourceGColor = if (isDarkTheme) Color(0xFFFF8C42) else Color(0xFFD96B27)

    val strikerA = selectedStrikerAId?.let { individualsById[it] }
    val strikerB = selectedStrikerBId?.let { if (it != selectedStrikerAId) individualsById[it] else null }
    val targetG = selectedTargetGId?.let { id -> gReceivers.find { it.id == id } }
    val canConfirm = strikerA != null &&
        strikerB != null &&
        (targetG == null || (targetG.id != strikerA.id && targetG.id != strikerB.id))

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
                                .background(doubleRed.copy(alpha = 0.16f))
                                .border(1.dp, doubleRed.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = doubleRed,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Double Strike (2×)",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = inkPrimary
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("kg_ds_dialog_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isAr) "إغلاق" else "Close",
                            tint = inkMuted
                        )
                    }
                }

                // 1) 2x Strikers (starts empty; allows all categories)
                GraphSlotSelectorCard(
                    slotTitle = "2x Strikers",
                    valueText = if (strikerA != null && strikerB != null) {
                        "${strikerA.fullName} (${strikerA.type}) ⚡ ${strikerB.fullName} (${strikerB.type})"
                    } else {
                        if (isAr) "فارغ — اختر فردين من جميع الأصناف" else "Empty — Tap to select 2 (all categories)"
                    },
                    badgeText = "2×",
                    accentColor = doubleRed,
                    isActive = strikerA != null && strikerB != null,
                    softBg = softBg,
                    borderCol = borderCol,
                    inkPrimary = inkPrimary,
                    inkMuted = inkMuted,
                    onClick = { activePickerMode = GraphPickerMode.DOUBLE_STRIKER_PAIR },
                    modifier = Modifier.testTag("kg_ds_slot_pair")
                )

                // 2) Receiver (G category only or Source G)
                GraphSlotSelectorCard(
                    slotTitle = "Receiver (G)",
                    valueText = targetG?.let { "${it.fullName} (G)" }
                        ?: "$sourceGDisplayName (${if (isAr) "فئة G فقط" else "Source G • G only"})",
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

                // 3) Create 2x Link
                Button(
                    onClick = {
                        if (strikerA != null && strikerB != null) {
                            onConfirmDoubleStrike(strikerA, strikerB, targetG, "", 1)
                        }
                    },
                    enabled = canConfirm,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = doubleRed,
                        contentColor = Color.White,
                        disabledContainerColor = borderCol,
                        disabledContentColor = inkMuted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("kg_ds_confirm_btn")
                ) {
                    Text(
                        text = if (isAr) "إنشاء ضربة مزدوجة" else if (isFr) "Créer Double 2×" else "Create 2× Link",
                        fontSize = 15.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 4) Links (opens existing 2x links list with cancel/delete)
                OutlinedButton(
                    onClick = { showExistingDoubleLinksDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, borderCol),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("kg_ds_open_existing_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Links",
                            fontSize = 15.sp,
                            color = inkPrimary,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(doubleRed.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${existingDoubleStrikes.size}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = doubleRed
                            )
                        }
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
                if (selectedTargetGId == first.id || selectedTargetGId == second.id) {
                    selectedTargetGId = null
                }
                activePickerMode = null
            }
        )
    }

    if (showExistingDoubleLinksDialog) {
        ExistingDoubleStrikesDialog(
            individualsById = individualsById,
            sourceGDisplayName = sourceGDisplayName,
            existingDoubleStrikes = existingDoubleStrikes,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onRemoveDoubleStrike = onRemoveDoubleStrike,
            onDismiss = { showExistingDoubleLinksDialog = false }
        )
    }
}

@Composable
private fun ExistingDoubleStrikesDialog(
    individualsById: Map<Long, Individual>,
    sourceGDisplayName: String,
    existingDoubleStrikes: List<DoubleStrikeLink>,
    currentLang: String,
    isDarkTheme: Boolean,
    onRemoveDoubleStrike: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val cardBg = if (isDarkTheme) Color(0xFF0E131D) else Color(0xFFFFFFFF)
    val softBg = if (isDarkTheme) Color(0xFF151C29) else Color(0xFFF6F5F1)
    val borderCol = if (isDarkTheme) Color(0xFF253042) else Color(0xFFE5E3DB)
    val inkPrimary = if (isDarkTheme) Color(0xFFF4F6FA) else Color(0xFF161819)
    val inkMuted = if (isDarkTheme) Color(0xFF8E99AD) else Color(0xFF6B736E)
    val doubleRed = if (isDarkTheme) Color(0xFFEF4444) else Color(0xFFDC2626)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("kg_existing_ds_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = cardBg,
            border = BorderStroke(1.dp, borderCol)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isAr) "الضربات المزدوجة (${existingDoubleStrikes.size})" else "Double Links (${existingDoubleStrikes.size})",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = inkPrimary
                    )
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

                if (existingDoubleStrikes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(softBg)
                            .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                isAr -> "لا توجد ضربات مزدوجة حالياً."
                                isFr -> "Aucune double frappe active."
                                else -> "No active double strikes."
                            },
                            fontSize = 13.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = inkMuted
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        existingDoubleStrikes.forEach { ds ->
                            val a = individualsById[ds.strikerAId]
                            val b = individualsById[ds.strikerBId]
                            val target = ds.targetGId?.let { id -> individualsById[id]?.fullName } ?: sourceGDisplayName
                            if (a != null && b != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(softBg)
                                        .border(1.dp, borderCol, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "⚡ ${a.fullName} (${a.type}) + ${b.fullName} (${b.type}) → $target",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = PlusJakartaSans,
                                        color = doubleRed,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onRemoveDoubleStrike(ds.id) },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("kg_remove_ds_${ds.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LinkOff,
                                            contentDescription = if (isAr) "إلغاء الضربة" else "Remove Double Strike",
                                            tint = doubleRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("kg_existing_ds_close_btn")
                ) {
                    Text(
                        text = when {
                            isAr -> "رجوع"
                            isFr -> "Retour"
                            else -> "Back"
                        },
                        color = inkPrimary,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
