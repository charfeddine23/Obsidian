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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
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
import androidx.compose.ui.draw.alpha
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

    val cardBg = if (isDarkTheme) Color(0xFF0C111B) else Color(0xFFFFFFFF)
    val surfaceElevated = if (isDarkTheme) Color(0xFF141B29) else Color(0xFFF7F5F0)
    val cardItemBg = if (isDarkTheme) Color(0xFF111826) else Color(0xFFFAF9F6)
    val borderCol = if (isDarkTheme) Color(0xFF243044) else Color(0xFFE4E1D8)
    val inkPrimary = if (isDarkTheme) Color(0xFFF4F6FA) else Color(0xFF161819)
    val inkMuted = if (isDarkTheme) Color(0xFF8E99AD) else Color(0xFF6B736E)
    val amberAccent = if (isDarkTheme) Color(0xFFF6BA59) else Color(0xFFC68B2C)
    val emeraldAccent = if (isDarkTheme) Color(0xFF22C58A) else Color(0xFF0E9B75)
    val lavenderAccent = if (isDarkTheme) Color(0xFFA855F7) else Color(0xFF7E22CE)
    val sameCatAccent = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0284C7)
    val doubleCoral = if (isDarkTheme) Color(0xFFEF4444) else Color(0xFFDC2626)
    val sourceGColor = if (isDarkTheme) Color(0xFFFF8C42) else Color(0xFFD96B27)
    val swapTeal = if (isDarkTheme) Color(0xFF22C55E) else Color(0xFF16A34A)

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

    val orderedCategories = remember(individuals) {
        val preferredOrder = listOf("M", "TS", "FG", "G")
        val present = individuals.map { it.type.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .distinct()
        val head = preferredOrder.filter { it in present }
        val tail = present.filterNot { it in preferredOrder }.sorted()
        head + tail
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val filteredIndividuals = remember(individuals, selectedCategory, normalizedQuery) {
        individuals.filter { person ->
            val catMatch = selectedCategory == "ALL" ||
                person.type.trim().equals(selectedCategory, ignoreCase = true)
            val queryMatch = normalizedQuery.isEmpty() ||
                person.fullName.lowercase().contains(normalizedQuery) ||
                person.type.lowercase().contains(normalizedQuery) ||
                person.phoneNumber.lowercase().contains(normalizedQuery)
            catMatch && queryMatch
        }
    }

    val groupedByCategory = remember(filteredIndividuals, orderedCategories, onlyGReceivers, lockedPartner, mode) {
        val byCat = filteredIndividuals.groupBy { it.type.trim().uppercase().ifBlank { "OTHER" } }
        val keys = (orderedCategories + byCat.keys).distinct().filter { byCat.containsKey(it) }
        val mapped = keys.map { cat -> cat to (byCat[cat] ?: emptyList()) }
        if (onlyGReceivers) {
            mapped.sortedByDescending { (cat, _) -> KnowledgeGraphManager.isReceiverCategoryG(cat) }
        } else if (lockedPartner != null) {
            mapped.sortedByDescending { (cat, _) ->
                KnowledgeGraphManager.isReceiverCategoryG(cat) ||
                    KnowledgeGraphManager.isSameCategory(lockedPartner.type, cat)
            }
        } else {
            mapped
        }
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
        GraphPickerMode.DOUBLE_STRIKER_PAIR -> {
            KnowledgeGraphManager.isStrikerCategory(person.type)
        }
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
                    if (isAr) "نفس الشخص" else "Selected"
                } else if (lockedPartner != null) {
                    if (isAr) "G أو ${lockedPartner.type}" else "G or ${lockedPartner.type}"
                } else {
                    null
                }
            }
            GraphPickerMode.DOUBLE_STRIKER_PAIR -> {
                if (isAr) "هدف G" else "Target G"
            }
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
                                    GraphPickerMode.SINGLE_RECEIVER -> if (isAr) {
                                        "اختر المستلم من جميع الأصناف (${individuals.size})"
                                    } else {
                                        "Pick receiver from categories (${individuals.size})"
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
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 180.dp, max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    if (allowSourceG && selectedCategory == "ALL" &&
                        (normalizedQuery.isEmpty() || sourceGDisplayName.lowercase().contains(normalizedQuery) || "source g".contains(normalizedQuery))
                    ) {
                        item(key = "source_g_option") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSourceGSelected) sourceGColor.copy(alpha = 0.16f) else cardItemBg
                                    )
                                    .border(
                                        width = if (isSourceGSelected) 1.5.dp else 1.dp,
                                        color = if (isSourceGSelected) sourceGColor else borderCol,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectSourceG() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("kg_picker_source_g"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(sourceGColor.copy(alpha = 0.20f))
                                        .border(1.2.dp, sourceGColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Hub,
                                        contentDescription = null,
                                        tint = sourceGColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sourceGDisplayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlusJakartaSans,
                                        color = inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isAr) "الهدف المركزي الرئيسي للضربة المزدوجة" else "Central Hub Target",
                                        fontSize = 11.sp,
                                        fontFamily = PlusJakartaSans,
                                        color = sourceGColor
                                    )
                                }
                                if (isSourceGSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = sourceGColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (groupedByCategory.isEmpty()) {
                        item(key = "empty_results") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(surfaceElevated)
                                    .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isAr) "لا توجد نتائج مطابقة للبحث." else "No matching individuals found.",
                                    fontSize = 13.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = inkMuted
                                )
                            }
                        }
                    } else {
                        groupedByCategory.forEach { (cat, groupPeople) ->
                            val catColor = categoryColor(cat)
                            item(key = "header_$cat") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(catColor)
                                    )
                                    Text(
                                        text = if (isAr) "صنف $cat" else "Category $cat",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlusJakartaSans,
                                        color = catColor
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(1.dp)
                                            .background(borderCol.copy(alpha = 0.6f))
                                    )
                                    Text(
                                        text = "${groupPeople.size}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = PlusJakartaSans,
                                        color = inkMuted
                                    )
                                }
                            }

                            items(
                                items = groupPeople,
                                key = { "person_${it.id}" }
                            ) { person ->
                                val eligible = isEligible(person)
                                val pairIndex = selectedPairIds.indexOf(person.id)
                                val isSingleSelected = !isPairMode && person.id in initialSelectedIds
                                val isSelected = if (isPairMode) {
                                    pairIndex >= 0
                                } else {
                                    isSingleSelected
                                }
                                val itemAccent = when {
                                    isPairMode && pairIndex == 0 -> amberAccent
                                    isPairMode && pairIndex == 1 -> modeAccent
                                    isSelected -> modeAccent
                                    else -> catColor
                                }
                                val hintTag = ineligibilityLabel(person)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 58.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            when {
                                                isSelected -> itemAccent.copy(alpha = 0.14f)
                                                else -> cardItemBg
                                            }
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) itemAccent else borderCol,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .alpha(if (eligible) 1f else 0.45f)
                                        .clickable(enabled = eligible) {
                                            if (isPairMode) {
                                                if (person.id in selectedPairIds) {
                                                    selectedPairIds.remove(person.id)
                                                } else if (selectedPairIds.size < 2) {
                                                    selectedPairIds.add(person.id)
                                                } else {
                                                    selectedPairIds.removeAt(0)
                                                    selectedPairIds.add(person.id)
                                                }
                                            } else {
                                                onSelectSingle(person)
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("kg_picker_item_${person.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(catColor.copy(alpha = 0.16f))
                                            .border(1.dp, catColor.copy(alpha = 0.55f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = person.type.trim().uppercase().take(2),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = PlusJakartaSans,
                                            color = catColor
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = person.fullName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = PlusJakartaSans,
                                            color = inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "⚡ ${Individual.formatNumber(person.boost)}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = PlusJakartaSans,
                                                color = amberAccent
                                            )
                                            Text(
                                                text = "${person.strikeCount}×",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = PlusJakartaSans,
                                                color = inkMuted
                                            )
                                            if (hintTag != null) {
                                                Text(
                                                    text = "• $hintTag",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    fontFamily = PlusJakartaSans,
                                                    color = inkMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            } else if (person.phoneNumber.isNotBlank()) {
                                                Text(
                                                    text = person.phoneNumber,
                                                    fontSize = 10.5.sp,
                                                    fontFamily = PlusJakartaSans,
                                                    color = inkMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    if (isPairMode) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) itemAccent else surfaceElevated
                                                )
                                                .border(
                                                    1.2.dp,
                                                    if (isSelected) itemAccent else borderCol,
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Text(
                                                    text = "${pairIndex + 1}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontFamily = PlusJakartaSans,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    } else if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = itemAccent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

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
