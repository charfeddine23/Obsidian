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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.graph.SwapStrikeLink
import com.example.data.model.Individual
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.CosmicDarkSurface
import com.example.ui.theme.CosmicDarkSurfaceElevated
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayGlassSurfaceElevated
import com.example.ui.theme.GlassDarkBorder
import com.example.ui.theme.NeonEmerald

@Composable
fun SwapStrikeLinkDialog(
    individuals: List<Individual>,
    initialPersonAId: Long? = null,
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
    var selectedPersonBId by remember(individuals, initialPersonAId, initialPersonBId) {
        mutableStateOf(
            initialPersonBId?.takeIf { it != initialPersonAId && individualsById.containsKey(it) }
        )
    }

    var showPairPicker by remember { mutableStateOf(false) }
    var showExistingSwapDialog by remember { mutableStateOf(false) }

    val cardBg = if (isDarkTheme) CosmicDarkSurface else Color(0xFFFFFFFF)
    val softBg = if (isDarkTheme) CosmicDarkSurfaceElevated else DayGlassSurfaceElevated
    val borderCol = if (isDarkTheme) GlassDarkBorder else Color(0xFFE2E8F0)
    val inkPrimary = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val inkMuted = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val swapGreen = if (isDarkTheme) NeonEmerald else DayEmerald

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
                                .background(swapGreen.copy(alpha = 0.16f))
                                .border(1.dp, swapGreen.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = swapGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Swap (⇄)",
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
                            .testTag("kg_swap_dialog_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isAr) "إغلاق" else "Close",
                            tint = inkMuted
                        )
                    }
                }

                // 1) Swap Pair (starts empty; allows all categories)
                if (individuals.size < 2) {
                    Text(
                        text = if (isAr) {
                            "يلزم وجود شخصين على الأقل في السجل لإنشاء ربط Swap."
                        } else {
                            "At least two individuals are required for a Swap link."
                        },
                        fontSize = 12.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = inkMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(softBg)
                            .padding(14.dp)
                    )
                } else {
                    GraphSlotSelectorCard(
                        slotTitle = "Swap Pair",
                        valueText = if (personA != null && personB != null) {
                            "${personA.fullName} (${personA.type}) ⇄ ${personB.fullName} (${personB.type})"
                        } else {
                            if (isAr) "فارغ — اختر الشخصين من جميع الأصناف" else "Empty — Tap to select 2 (all categories)"
                        },
                        badgeText = "⇄",
                        accentColor = swapGreen,
                        isActive = personA != null && personB != null,
                        softBg = softBg,
                        borderCol = borderCol,
                        inkPrimary = inkPrimary,
                        inkMuted = inkMuted,
                        onClick = { showPairPicker = true },
                        modifier = Modifier.testTag("kg_swap_slot_pair")
                    )
                }

                // 2) Create Swap
                Button(
                    onClick = {
                        if (personA != null && personB != null) {
                            onConfirmSwapStrike(personA, personB, "", 1)
                        }
                    },
                    enabled = canConfirm,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = swapGreen,
                        contentColor = Color.White,
                        disabledContainerColor = borderCol,
                        disabledContentColor = inkMuted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("kg_swap_confirm_btn")
                ) {
                    Text(
                        text = when {
                            isAr -> "إنشاء Swap"
                            isFr -> "Créer Swap"
                            else -> "Create Swap"
                        },
                        fontSize = 15.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 3) Links (opens active Swap links list with cancel/delete)
                OutlinedButton(
                    onClick = { showExistingSwapDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, borderCol),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("kg_swap_open_existing_btn")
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
                                .background(swapGreen.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${existingSwapStrikes.size}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = PlusJakartaSans,
                                color = swapGreen
                            )
                        }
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

    if (showExistingSwapDialog) {
        ExistingSwapStrikesDialog(
            individualsById = individualsById,
            existingSwapStrikes = existingSwapStrikes,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onRemoveSwapStrike = onRemoveSwapStrike,
            onDismiss = { showExistingSwapDialog = false }
        )
    }
}

@Composable
private fun ExistingSwapStrikesDialog(
    individualsById: Map<Long, Individual>,
    existingSwapStrikes: List<SwapStrikeLink>,
    currentLang: String,
    isDarkTheme: Boolean,
    onRemoveSwapStrike: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val cardBg = if (isDarkTheme) CosmicDarkSurface else Color(0xFFFFFFFF)
    val softBg = if (isDarkTheme) CosmicDarkSurfaceElevated else DayGlassSurfaceElevated
    val borderCol = if (isDarkTheme) GlassDarkBorder else Color(0xFFE2E8F0)
    val inkPrimary = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val inkMuted = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val swapGreen = if (isDarkTheme) NeonEmerald else DayEmerald

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("kg_existing_swap_dialog"),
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
                        text = if (isAr) "روابط Swap (${existingSwapStrikes.size})" else "Swap Links (${existingSwapStrikes.size})",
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

                if (existingSwapStrikes.isEmpty()) {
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
                                isAr -> "لا توجد روابط Swap حالياً."
                                isFr -> "Aucun lien Swap actif."
                                else -> "No active Swap links."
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
                        existingSwapStrikes.forEach { sw ->
                            val a = individualsById[sw.personAId]
                            val b = individualsById[sw.personBId]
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
                                        text = "⇄ ${a.fullName} (${a.type}) ⇄ ${b.fullName} (${b.type})",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = PlusJakartaSans,
                                        color = swapGreen,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onRemoveSwapStrike(sw.id) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("kg_remove_swap_${sw.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LinkOff,
                                            contentDescription = if (isAr) "إلغاء Swap" else "Remove Swap",
                                            tint = swapGreen,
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
                        .testTag("kg_existing_swap_close_btn")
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
