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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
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
import com.example.data.graph.SwapStrikeLink
import com.example.data.model.Individual
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans

@Composable
fun SwapStrikeLinkDialog(
    individuals: List<Individual>,
    initialPersonAId: Long?,
    initialPersonBId: Long? = null,
    currentLang: String,
    isDarkTheme: Boolean,
    existingSwapStrikes: List<SwapStrikeLink> = emptyList(),
    onRemoveSwapStrike: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onConfirmSwapStrike: (personA: Individual, personB: Individual, label: String, strikeCount: Int) -> Unit
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val individualsById = remember(individuals) { individuals.associateBy { it.id } }

    var selectedPersonAId by remember(individuals, initialPersonAId) {
        mutableStateOf(
            initialPersonAId?.takeIf { individualsById.containsKey(it) }
        )
    }
    var selectedPersonBId by remember(individuals, initialPersonBId) {
        mutableStateOf(
            initialPersonBId?.takeIf { it != initialPersonAId && individualsById.containsKey(it) }
        )
    }

    var showPairPicker by remember { mutableStateOf(false) }
    var strikeCount by remember { mutableIntStateOf(1) }
    var noteLabel by remember { mutableStateOf("") }

    val cardBg = if (isDarkTheme) Color(0xFF0E131D) else Color(0xFFFFFFFF)
    val softBg = if (isDarkTheme) Color(0xFF151C29) else Color(0xFFF6F5F1)
    val borderCol = if (isDarkTheme) Color(0xFF253042) else Color(0xFFE5E3DB)
    val inkPrimary = if (isDarkTheme) Color(0xFFF4F6FA) else Color(0xFF161819)
    val inkMuted = if (isDarkTheme) Color(0xFF8E99AD) else Color(0xFF6B736E)
    val swapTeal = if (isDarkTheme) Color(0xFF22C55E) else Color(0xFF16A34A)

    val personA = selectedPersonAId?.let { individualsById[it] }
    val personB = selectedPersonBId?.let { if (it != selectedPersonAId) individualsById[it] else null }
    val canConfirm = personA != null && personB != null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("kg_swap_dialog"),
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
                                .background(swapTeal.copy(alpha = 0.16f))
                                .border(1.dp, swapTeal.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = swapTeal,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = when {
                                    isAr -> "ضربتان متبادلتان (Swap)"
                                    isFr -> "Échange mutuel (Swap)"
                                    else -> "Mutual Strike Swap"
                                },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlayfairDisplay,
                                color = inkPrimary
                            )
                            Text(
                                text = when {
                                    isAr -> "ربط شخصين أخذا ضربتين متبادلتين بينهما"
                                    isFr -> "Relier deux personnes ayant échangé des coups"
                                    else -> "Link two people who exchanged mutual strikes"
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
                    if (individuals.size < 2) {
                        Text(
                            text = when {
                                isAr -> "يلزم وجود شخصين على الأقل في السجل لإنشاء ربط Swap."
                                else -> "At least two individuals are required for a Swap link."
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
                            slotTitle = if (isAr) "الشخصان المتبادلان (Swap)" else "Mutual Pair (Swap)",
                            valueText = if (personA != null && personB != null) {
                                "${personA.fullName} (${personA.type}) ⇄ ${personB.fullName} (${personB.type})"
                            } else {
                                if (isAr) "اضغط لاختيار الشخصين من جميع الأصناف" else "Tap to choose 2 individuals"
                            },
                            badgeText = "⇄",
                            accentColor = swapTeal,
                            isActive = personA != null && personB != null,
                            softBg = softBg,
                            borderCol = borderCol,
                            inkPrimary = inkPrimary,
                            inkMuted = inkMuted,
                            onClick = { showPairPicker = true },
                            modifier = Modifier.testTag("kg_swap_slot_pair")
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
                            text = if (isAr) "عدد الضربات المتبادلة" else "Mutual Exchanges",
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
                                text = "⇄×$strikeCount",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = swapTeal,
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
                        label = { Text(if (isAr) "ملاحظة التبادل (اختياري)" else "Swap Note (Optional)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = swapTeal,
                            unfocusedBorderColor = borderCol,
                            focusedLabelColor = swapTeal,
                            unfocusedLabelColor = inkMuted,
                            focusedTextColor = inkPrimary,
                            unfocusedTextColor = inkPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (personA != null && personB != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(swapTeal.copy(alpha = 0.12f))
                                .border(1.dp, swapTeal.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "${personA.fullName} (${personA.type}) ⇄ ${personB.fullName} (${personB.type})",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = swapTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (existingSwapStrikes.isNotEmpty()) {
                        Text(
                            text = if (isAr) "الروابط المتبادلة الحالية (${existingSwapStrikes.size})" else "Active Swaps (${existingSwapStrikes.size})",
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
                            existingSwapStrikes.forEach { sw ->
                                val a = individualsById[sw.personAId]
                                val b = individualsById[sw.personBId]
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
                                            text = "⇄ ${a.fullName} (${a.type}) + ${b.fullName} (${b.type}) ×${sw.strikeCount}",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = PlusJakartaSans,
                                            color = swapTeal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onRemoveSwapStrike(sw.id) },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("kg_remove_swap_${sw.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LinkOff,
                                                contentDescription = if (isAr) "حذف" else "Remove",
                                                tint = swapTeal,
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
                            if (personA != null && personB != null) {
                                onConfirmSwapStrike(personA, personB, noteLabel.trim(), strikeCount)
                            }
                        },
                        enabled = canConfirm,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = swapTeal,
                            contentColor = Color.White,
                            disabledContainerColor = borderCol,
                            disabledContentColor = inkMuted
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("kg_swap_confirm_btn")
                    ) {
                        Text(
                            text = when {
                                isAr -> "تأكيد Swap"
                                isFr -> "Lier Swap"
                                else -> "Link Swap"
                            },
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showPairPicker) {
        GraphIndividualPickerDialog(
            mode = GraphPickerMode.SWAP_PAIR,
            individuals = individuals,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            initialSelectedIds = listOfNotNull(selectedPersonAId, selectedPersonBId),
            onDismiss = { showPairPicker = false },
            onConfirmPair = { first, second ->
                selectedPersonAId = first.id
                selectedPersonBId = second.id
                showPairPicker = false
            }
        )
    }
}
