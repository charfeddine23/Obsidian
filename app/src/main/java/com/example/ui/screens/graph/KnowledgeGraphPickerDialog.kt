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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrackChanges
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.model.Individual
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.CosmicDarkSurface
import com.example.ui.theme.CosmicDarkSurfaceElevated
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayGlassBg
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayRose
import com.example.ui.theme.GlassDarkBorder
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose

enum class GraphPickerMode {
    SINGLE_STRIKER,
    SINGLE_RECEIVER,
    DOUBLE_STRIKER_PAIR,
    SWAP_PAIR
}

@Composable
fun GraphIndividualPickerDialog(
    mode: GraphPickerMode,
    individuals: List<Individual>,
    currentLang: String,
    isDarkTheme: Boolean,
    sourceGDisplayName: String = "Source G",
    allowSourceG: Boolean = false,
    isSourceGSelected: Boolean = false,
    initialSelectedIds: List<Long> = emptyList(),
    lockedPartner: Individual? = null,
    onlyGReceivers: Boolean = false,
    onDismiss: () -> Unit,
    onSelectSingle: (Individual) -> Unit = {},
    onSelectSourceG: () -> Unit = {},
    onConfirmPair: (Individual, Individual) -> Unit = { _, _ -> }
) {
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    val isPairMode = mode == GraphPickerMode.DOUBLE_STRIKER_PAIR || mode == GraphPickerMode.SWAP_PAIR
    val selectedPairIds = remember(mode, initialSelectedIds) {
        mutableStateListOf<Long>().apply {
            if (isPairMode) {
                initialSelectedIds.distinct().take(2).forEach { add(it) }
            }
        }
    }

    val cardBg = if (isDarkTheme) CosmicDarkSurface else Color(0xFFFFFFFF)
    val surfaceElevated = if (isDarkTheme) CosmicDarkSurfaceElevated else DayGlassBg
    val cardItemBg = if (isDarkTheme) Color(0xFF131B23) else Color(0xFFFAFBFC)
    val borderCol = if (isDarkTheme) GlassDarkBorder else Color(0xFFE2E8F0)
    val inkPrimary = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val inkMuted = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF64748B)
    val amberAccent = if (isDarkTheme) NeonAmber else DayOrange
    val emeraldAccent = if (isDarkTheme) NeonEmerald else DayEmerald
    val lavenderAccent = if (isDarkTheme) Color(0xFFA855F7) else Color(0xFF7E22CE)
    val sameCatAccent = if (isDarkTheme) Color(0xFF22D3EE) else Color(0xFF0284C7)
    val doubleCoral = if (isDarkTheme) NeonRose else DayRose
    val sourceGColor = if (isDarkTheme) NeonCyan else DayCyan
    val swapTeal = if (isDarkTheme) NeonEmerald else DayEmerald

    val modeAccent = when (mode) {
        GraphPickerMode.SINGLE_STRIKER -> lavenderAccent
        GraphPickerMode.SINGLE_RECEIVER -> emeraldAccent
        GraphPickerMode.DOUBLE_STRIKER_PAIR -> doubleCoral
        GraphPickerMode.SWAP_PAIR -> swapTeal
    }

    fun categoryColor(cat: String): Color = when (cat.trim().uppercase()) {
        "G" -> emeraldAccent
        "M" -> amberAccent
        "TS" -> lavenderAccent
        "FG" -> sameCatAccent
        else -> sourceGColor
    }

    val orderedCategories = remember(individuals, onlyGReceivers) {
        val preferredOrder = listOf("M", "TS", "FG", "G")
        val present = individuals
            .filter { !onlyGReceivers || KnowledgeGraphManager.isReceiverCategoryG(it.type) }
            .map { it.type.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .distinct()
        val head = preferredOrder.filter { it in present }
        val tail = present.filterNot { it in preferredOrder }.sorted()
        head + tail
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val filteredIndividuals = remember(individuals, selectedCategory, normalizedQuery, onlyGReceivers) {
        individuals.filter { person ->
            val gOnlyMatch = !onlyGReceivers || KnowledgeGraphManager.isReceiverCategoryG(person.type)
            val catMatch = selectedCategory == "ALL" ||
                person.type.trim().equals(selectedCategory, ignoreCase = true)
            val queryMatch = normalizedQuery.isEmpty() ||
                person.fullName.lowercase().contains(normalizedQuery) ||
                person.type.lowercase().contains(normalizedQuery) ||
                person.phoneNumber.lowercase().contains(normalizedQuery)
            gOnlyMatch && catMatch && queryMatch
        }
    }

    val groupedByCategory = remember(filteredIndividuals, orderedCategories) {
        val byCat = filteredIndividuals.groupBy { it.type.trim().uppercase().ifBlank { "OTHER" } }
        val keys = (orderedCategories + byCat.keys).distinct().filter { byCat.containsKey(it) }
        keys.map { cat -> cat to (byCat[cat] ?: emptyList()) }
    }

    fun isEligible(person: Individual): Boolean = when (mode) {
        GraphPickerMode.SINGLE_STRIKER -> {
            lockedPartner == null || KnowledgeGraphManager.canLinkIndividuals(person, lockedPartner)
        }
        GraphPickerMode.SINGLE_RECEIVER -> {
            if (onlyGReceivers) {
                KnowledgeGraphManager.isReceiverCategoryG(person.type)
            } else {
                lockedPartner == null || KnowledgeGraphManager.canLinkIndividuals(lockedPartner, person)
            }
        }
        GraphPickerMode.DOUBLE_STRIKER_PAIR -> true
        GraphPickerMode.SWAP_PAIR -> true
    }

    fun ineligibilityLabel(person: Individual): String? {
        if (isEligible(person)) return null
        return when (mode) {
            GraphPickerMode.SINGLE_STRIKER,
            GraphPickerMode.SINGLE_RECEIVER -> {
                if (mode == GraphPickerMode.SINGLE_RECEIVER && onlyGReceivers) {
                    if (isAr) "فئة G فقط" else "G only"
                } else if (lockedPartner != null && person.id == lockedPartner.id) {
                    if (isAr) "مختار بالفعل" else "Selected"
                } else {
                    null
                }
            }
            GraphPickerMode.DOUBLE_STRIKER_PAIR,
            GraphPickerMode.SWAP_PAIR -> null
        }
    }

    val individualsById = remember(individuals) { individuals.associateBy { it.id } }
    val pairA = selectedPairIds.getOrNull(0)?.let { individualsById[it] }
    val pairB = selectedPairIds.getOrNull(1)?.let { individualsById[it] }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .heightIn(min = 380.dp, max = 700.dp)
                .testTag("kg_picker_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = cardBg,
            border = BorderStroke(1.dp, borderCol)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Luxury Header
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
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            modeAccent.copy(alpha = 0.24f),
                                            modeAccent.copy(alpha = 0.08f)
                                        )
                                    )
                                )
                                .border(1.dp, modeAccent.copy(alpha = 0.48f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (mode) {
                                    GraphPickerMode.SINGLE_STRIKER -> Icons.Default.PersonSearch
                                    GraphPickerMode.SINGLE_RECEIVER -> Icons.Default.TrackChanges
                                    GraphPickerMode.DOUBLE_STRIKER_PAIR -> Icons.Default.Bolt
                                    GraphPickerMode.SWAP_PAIR -> Icons.Default.SwapHoriz
                                },
                                contentDescription = null,
                                tint = modeAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = when (mode) {
                                        GraphPickerMode.SINGLE_STRIKER -> when {
                                            isAr -> "اختر الضارب • Striker"
                                            isFr -> "Choisir Striker"
                                            else -> "Select Striker"
                                        }
                                        GraphPickerMode.SINGLE_RECEIVER -> when {
                                            isAr -> "اختر المستقبل • Receiver"
                                            isFr -> "Choisir Receiver"
                                            else -> "Select Receiver"
                                        }
                                        GraphPickerMode.DOUBLE_STRIKER_PAIR -> when {
                                            isAr -> "ضربة مزدوجة • x2"
                                            isFr -> "Double Frappe • x2"
                                            else -> "Double Strike • x2"
                                        }
                                        GraphPickerMode.SWAP_PAIR -> when {
                                            isAr -> "ضربتان متبادلتان • Swap"
                                            isFr -> "Échange mutuel • Swap"
                                            else -> "Mutual Swap • ⇄"
                                        }
                                    },
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlayfairDisplay,
                                    color = inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isPairMode) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(modeAccent.copy(alpha = 0.18f))
                                            .border(1.dp, modeAccent.copy(alpha = 0.45f), RoundedCornerShape(50))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                            .testTag("kg_picker_pair_counter")
                                    ) {
                                        Text(
                                            text = "${selectedPairIds.size}/2",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = PlusJakartaSans,
                                            color = modeAccent
                                        )
                                    }
                                }
                            }
                            Text(
                                text = when (mode) {
                                    GraphPickerMode.SINGLE_STRIKER -> if (isAr) {
                                        "جميع الأصناف مع البحث الفوري (${individuals.size})"
                                    } else {
                                        "All categories • ${individuals.size} individuals"
                                    }
                                    GraphPickerMode.SINGLE_RECEIVER -> if (onlyGReceivers) {
                                        if (isAr) {
                                            "فئة G فقط أو G المصدر"
                                        } else {
                                            "Category G or Source G only"
                                        }
                                    } else if (isAr) {
                                        "اختر المستلم من جميع الأصناف (${individuals.size})"
                                    } else {
                                        "Pick receiver from all categories (${individuals.size})"
                                    }
                                    GraphPickerMode.DOUBLE_STRIKER_PAIR -> if (isAr) {
                                        "اختر فردين معاً من القائمة لتكوين ضربة مزدوجة"
                                    } else {
                                        "Select 2 individuals to pair for x2 strike"
                                    }
                                    GraphPickerMode.SWAP_PAIR -> if (isAr) {
                                        "اختر الشخصين اللذين أخذا ضربتين متبادلتين"
                                    } else {
                                        "Select 2 people who exchanged mutual strikes"
                                    }
                                },
                                fontSize = 11.5.sp,
                                fontFamily = PlusJakartaSans,
                                color = inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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

                // Top Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = when {
                                isAr -> "ابحث بالاسم أو الصنف أو الرقم..."
                                isFr -> "Rechercher nom, catégorie..."
                                else -> "Search name, category, phone..."
                            },
                            fontSize = 13.sp,
                            fontFamily = PlusJakartaSans,
                            color = inkMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = modeAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isAr) "مسح" else "Clear",
                                    tint = inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = modeAccent,
                        unfocusedBorderColor = borderCol,
                        focusedContainerColor = surfaceElevated,
                        unfocusedContainerColor = surfaceElevated,
                        focusedTextColor = inkPrimary,
                        unfocusedTextColor = inkPrimary,
                        cursorColor = modeAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kg_picker_search_input")
                )

                // All Categories Filter Strip
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    item {
                        val isAll = selectedCategory == "ALL"
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (isAll) modeAccent.copy(alpha = 0.20f) else surfaceElevated)
                                .border(
                                    1.dp,
                                    if (isAll) modeAccent else borderCol,
                                    RoundedCornerShape(50)
                                )
                                .clickable { selectedCategory = "ALL" }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("kg_picker_cat_ALL"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isAr) "الكل (${individuals.size})" else "All (${individuals.size})",
                                fontSize = 12.sp,
                                fontWeight = if (isAll) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = PlusJakartaSans,
                                color = if (isAll) modeAccent else inkPrimary
                            )
                        }
                    }

                    items(orderedCategories) { cat ->
                        val catColor = categoryColor(cat)
                        val count = individuals.count { it.type.trim().equals(cat, ignoreCase = true) }
                        val selected = selectedCategory.equals(cat, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) catColor.copy(alpha = 0.20f) else surfaceElevated)
                                .border(
                                    1.dp,
                                    if (selected) catColor else borderCol,
                                    RoundedCornerShape(50)
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("kg_picker_cat_$cat"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$cat ($count)",
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontFamily = PlusJakartaSans,
                                color = if (selected) catColor else inkPrimary
                            )
                        }
                    }
                }

                // Scrollable Categorized List
                GraphPickerListContent(
                    allowSourceG = allowSourceG,
                    selectedCategory = selectedCategory,
                    normalizedQuery = normalizedQuery,
                    sourceGDisplayName = sourceGDisplayName,
                    isSourceGSelected = isSourceGSelected,
                    groupedByCategory = groupedByCategory,
                    isPairMode = isPairMode,
                    selectedPairIds = selectedPairIds,
                    initialSelectedIds = initialSelectedIds,
                    isAr = isAr,
                    cardItemBg = cardItemBg,
                    surfaceElevated = surfaceElevated,
                    borderCol = borderCol,
                    inkPrimary = inkPrimary,
                    inkMuted = inkMuted,
                    amberAccent = amberAccent,
                    sourceGColor = sourceGColor,
                    modeAccent = modeAccent,
                    categoryColor = ::categoryColor,
                    isEligible = ::isEligible,
                    ineligibilityLabel = ::ineligibilityLabel,
                    onSelectSourceG = onSelectSourceG,
                    onSelectSingle = onSelectSingle,
                    onTogglePair = { personId ->
                        if (personId in selectedPairIds) {
                            selectedPairIds.remove(personId)
                        } else if (selectedPairIds.size < 2) {
                            selectedPairIds.add(personId)
                        } else {
                            selectedPairIds.removeAt(0)
                            selectedPairIds.add(personId)
                        }
                    },
                    modifier = Modifier.weight(1f, fill = false)
                )

                // Footer
                if (isPairMode) {
                    val pairSymbol = if (mode == GraphPickerMode.SWAP_PAIR) "⇄" else "⚡"
                    if (pairA != null || pairB != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(modeAccent.copy(alpha = 0.12f))
                                .border(1.dp, modeAccent.copy(alpha = 0.38f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = when {
                                    pairA != null && pairB != null ->
                                        "${pairA.fullName} (${pairA.type}) $pairSymbol ${pairB.fullName} (${pairB.type})"
                                    pairA != null ->
                                        if (isAr) "${pairA.fullName} • اختر الفرد الثاني" else "${pairA.fullName} • Pick 2nd person"
                                    else -> ""
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = modeAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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
                                if (pairA != null && pairB != null) {
                                    onConfirmPair(pairA, pairB)
                                }
                            },
                            enabled = pairA != null && pairB != null,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = modeAccent,
                                contentColor = Color.White,
                                disabledContainerColor = borderCol,
                                disabledContentColor = inkMuted
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("kg_picker_confirm_pair_btn")
                        ) {
                            Text(
                                text = when {
                                    isAr -> "تأكيد (${selectedPairIds.size}/2)"
                                    isFr -> "Confirmer (${selectedPairIds.size}/2)"
                                    else -> "Confirm (${selectedPairIds.size}/2)"
                                },
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier
                            .fillMaxWidth()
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
                }
            }
        }
    }
}
