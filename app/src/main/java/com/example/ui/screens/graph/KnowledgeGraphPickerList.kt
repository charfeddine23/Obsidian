package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.ui.theme.PlusJakartaSans

@Composable
internal fun GraphPickerListContent(
    allowSourceG: Boolean,
    selectedCategory: String,
    normalizedQuery: String,
    sourceGDisplayName: String,
    isSourceGSelected: Boolean,
    groupedByCategory: List<Pair<String, List<Individual>>>,
    isPairMode: Boolean,
    selectedPairIds: List<Long>,
    initialSelectedIds: List<Long>,
    isAr: Boolean,
    cardItemBg: Color,
    surfaceElevated: Color,
    borderCol: Color,
    inkPrimary: Color,
    inkMuted: Color,
    amberAccent: Color,
    sourceGColor: Color,
    modeAccent: Color,
    categoryColor: (String) -> Color,
    isEligible: (Individual) -> Boolean,
    ineligibilityLabel: (Individual) -> String?,
    onSelectSourceG: () -> Unit,
    onSelectSingle: (Individual) -> Unit,
    onTogglePair: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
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
                                    onTogglePair(person.id)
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
}
