package com.example.ui.components

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.R
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.repository.IndividualRepository
import com.example.ui.map.MapStyleHelper
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayRose
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import java.util.Calendar
import java.util.Locale

@Composable
fun PersonHistoricalStrikesEditorDialog(
    individual: Individual,
    personStrikeEvents: List<StrikeEvent>,
    initialHistoricalByYear: List<Pair<Int, Int>> = emptyList(),
    onLoadHistoricalFromDb: (suspend () -> List<Pair<Int, Int>>)? = null,
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (List<Pair<Int, Int>>) -> Unit
) {
    val context = LocalContext.current
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val accentEmerald = if (isDarkTheme) NeonEmerald else DayEmerald
    val accentAmber = if (isDarkTheme) NeonAmber else DayOrange
    val accentRose = if (isDarkTheme) NeonRose else DayRose

    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val initialHistorical = remember(individual.id, initialHistoricalByYear, personStrikeEvents) {
        if (initialHistoricalByYear.isNotEmpty()) {
            initialHistoricalByYear.sortedByDescending { it.first }
        } else {
            personStrikeEvents
                .filter { IndividualRepository.isHistoricalStrikeType(it.strikeType) && it.count > 0 }
                .groupBy { it.year }
                .mapValues { (_, list) -> list.sumOf { it.count } }
                .toList()
                .sortedByDescending { it.first }
        }
    }

    var entries by remember(individual.id) { mutableStateOf(initialHistorical) }
    var hasModifiedEntries by remember(individual.id) { mutableStateOf(false) }
    var loadedDbBaseline by remember(individual.id) { mutableStateOf<List<Pair<Int, Int>>?>(null) }

    LaunchedEffect(initialHistorical) {
        if (!hasModifiedEntries && loadedDbBaseline == null) {
            entries = initialHistorical
        }
    }

    LaunchedEffect(individual.id) {
        if (onLoadHistoricalFromDb != null) {
            val dbEntries = try {
                onLoadHistoricalFromDb()
            } catch (_: Exception) {
                null
            }
            if (dbEntries != null) {
                loadedDbBaseline = dbEntries
                if (!hasModifiedEntries) {
                    entries = dbEntries
                }
            }
        }
    }

    val effectiveBaseline = loadedDbBaseline ?: initialHistorical
    val nonHistoricalBaseline = remember(individual.id, individual.strikeCount, effectiveBaseline) {
        val histSum = effectiveBaseline.sumOf { it.second }
        (individual.strikeCount - histSum).coerceAtLeast(0)
    }

    var newYearInput by remember { mutableStateOf((currentYear - 1).toString()) }
    var newCountInput by remember { mutableStateOf("5") }
    var hasPendingNewInput by remember(individual.id) { mutableStateOf(false) }
    var inlineEditingYear by remember { mutableStateOf<Int?>(null) }
    var inlineYearText by remember { mutableStateOf("") }
    var inlineCountText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val historicalSum = entries.sumOf { it.second }
    val projectedTotal = nonHistoricalBaseline + historicalSum

    val sheetGradient = if (isDarkTheme) {
        Brush.verticalGradient(listOf(Color(0xF60F172A), Color(0xFA060A13)))
    } else {
        Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5F9)))
    }
    val borderBrush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (isDarkTheme) 0.45f else 0.9f),
            accentCyan.copy(alpha = 0.6f),
            accentEmerald.copy(alpha = 0.5f)
        )
    )

    val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("person_historical_strikes_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            shadowElevation = if (useCustomGlass) 0.dp else 18.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (useCustomGlass) Modifier
                        else Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(sheetGradient)
                            .border(1.1.dp, borderBrush, RoundedCornerShape(24.dp))
                    )
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accentCyan.copy(alpha = 0.18f))
                                    .border(1.dp, accentCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = accentCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = when {
                                        isAr -> "الضربات التاريخية حسب السنة"
                                        isFr -> "Strikes historiques par année"
                                        else -> "Historical Strikes by Year"
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = PlusJakartaSans,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = individual.fullName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_close_person_hist_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (useCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = accentCyan,
                                            isDarkTheme = isDarkTheme,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 12.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accentCyan.copy(alpha = 0.12f))
                                            .border(1.dp, accentCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(
                                    text = when {
                                        isAr -> "التاريخية"
                                        isFr -> "Historique"
                                        else -> "Historical"
                                    },
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$historicalSum",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = accentCyan
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (useCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = accentAmber,
                                            isDarkTheme = isDarkTheme,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 12.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accentAmber.copy(alpha = 0.12f))
                                            .border(1.dp, accentAmber.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(
                                    text = when {
                                        isAr -> "المباشرة"
                                        isFr -> "Directs"
                                        else -> "Live/Base"
                                    },
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$nonHistoricalBaseline",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = accentAmber
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (useCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = accentEmerald,
                                            isDarkTheme = isDarkTheme,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 12.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accentEmerald.copy(alpha = 0.14f))
                                            .border(1.dp, accentEmerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(
                                    text = when {
                                        isAr -> "الإجمالي"
                                        isFr -> "Total"
                                        else -> "New Total"
                                    },
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$projectedTotal",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = accentEmerald
                                )
                            }
                        }
                    }

                    // Live Points Impact Preview
                    val deltaStrikes = projectedTotal - individual.strikeCount
                    val deltaPoints = kotlin.math.round(deltaStrikes * individual.boost * 10.0) / 10.0
                    val impactColor = when {
                        deltaStrikes > 0 -> accentEmerald
                        deltaStrikes < 0 -> accentRose
                        else -> accentCyan
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (useCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = impactColor,
                                        isDarkTheme = isDarkTheme,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 10.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(impactColor.copy(alpha = if (isDarkTheme) 0.14f else 0.10f))
                                        .border(0.8.dp, impactColor.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                isAr -> "التأثير المباشر على النتيجة:"
                                isFr -> "Impact sur le score :"
                                else -> "Score Impact Preview:"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${if (deltaStrikes >= 0) "+" else ""}$deltaStrikes × ${Individual.formatNumber(individual.boost)} = ${if (deltaPoints >= 0) "+" else ""}${Individual.formatNumber(deltaPoints)} pts",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = PlusJakartaSans,
                            color = impactColor
                        )
                    }

                    if (entries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (useCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = accentCyan,
                                            isDarkTheme = isDarkTheme,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 12.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isDarkTheme) Color(0x18FFFFFF) else Color(0xFFF1F5F9))
                                    }
                                )
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    isAr -> "لا توجد سنوات مضافة بعد. أضف سنة وعدد ضرباتها أدناه."
                                    isFr -> "Aucune année enregistrée. Ajoutez une année ci-dessous."
                                    else -> "No historical years yet. Add a year and strike count below."
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 230.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            entries.forEach { (yr, cnt) ->
                                val isRowEditing = inlineEditingYear == yr
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (useCustomGlass) {
                                                Modifier.liquidGlassSurface(
                                                    accentColor = if (isRowEditing) accentCyan else accentEmerald,
                                                    isDarkTheme = isDarkTheme,
                                                    selected = isRowEditing,
                                                    isInnerPanel = true,
                                                    cornerRadiusOverrideDp = 12.dp
                                                )
                                            } else {
                                                Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isDarkTheme) Color(0x281E293B) else Color(0xFFF1F5F9))
                                                    .border(
                                                        1.dp,
                                                        if (isRowEditing) accentCyan else accentEmerald.copy(alpha = 0.4f),
                                                        RoundedCornerShape(12.dp)
                                                    )
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                            Text(
                                                text = if (isAr) "سنة $yr : " else "Year $yr : ",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accentCyan
                                            )
                                            Text(
                                                text = if (isAr) "$cnt ضربة" else "$cnt strikes",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = accentEmerald
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    if (cnt > 1) {
                                                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                                        hasModifiedEntries = true
                                                        entries = entries.map { (y, c) -> if (y == yr) y to (c - 1) else y to c }
                                                    }
                                                },
                                                enabled = cnt > 1,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("dec_person_hist_year_$yr")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isDarkTheme) Color(0x1EFFFFFF) else Color(0xFFE2E8F0)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Remove,
                                                        contentDescription = if (isAr) "إنقاص" else "Decrease",
                                                        tint = if (cnt > 1) accentCyan else accentCyan.copy(alpha = 0.35f),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                                    hasModifiedEntries = true
                                                    entries = entries.map { (y, c) -> if (y == yr) y to (c + 1).coerceAtMost(100_000) else y to c }
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("inc_person_hist_year_$yr")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isDarkTheme) Color(0x1EFFFFFF) else Color(0xFFE2E8F0)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = if (isAr) "زيادة" else "Increase",
                                                        tint = accentEmerald,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (isRowEditing) {
                                                        inlineEditingYear = null
                                                    } else {
                                                        inlineEditingYear = yr
                                                        inlineYearText = yr.toString()
                                                        inlineCountText = cnt.toString()
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("edit_person_hist_year_$yr")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isRowEditing) accentCyan.copy(alpha = 0.2f) else Color.Transparent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Edit,
                                                        contentDescription = if (isAr) "تعديل" else "Edit",
                                                        tint = accentCyan,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (isRowEditing) inlineEditingYear = null
                                                    hasModifiedEntries = true
                                                    entries = entries.filterNot { it.first == yr }
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("remove_person_hist_year_$yr")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = if (isAr) "حذف" else "Remove",
                                                    tint = accentRose,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (isRowEditing) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = inlineYearText,
                                                onValueChange = {
                                                    inlineYearText = it
                                                    validationError = null
                                                },
                                                label = { Text(stringResource(R.string.year), fontSize = 11.sp) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("person_hist_edit_year_$yr")
                                            )
                                            OutlinedTextField(
                                                value = inlineCountText,
                                                onValueChange = {
                                                    inlineCountText = it
                                                    validationError = null
                                                },
                                                label = { Text(stringResource(R.string.strikes_amount), fontSize = 11.sp) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("person_hist_edit_count_$yr")
                                            )
                                            IconButton(
                                                onClick = {
                                                    val py = IndividualViewModel.parseLocalizedInt(inlineYearText)
                                                    val pc = IndividualViewModel.parseLocalizedInt(inlineCountText)
                                                    if (py != null && py in 1950..2100 && pc != null && pc in 1..100_000) {
                                                        val updated = entries.filterNot { it.first == yr }.toMutableList()
                                                        val existingIdx = updated.indexOfFirst { it.first == py }
                                                        if (existingIdx >= 0) {
                                                            updated[existingIdx] = py to (updated[existingIdx].second + pc)
                                                        } else {
                                                            updated.add(py to pc)
                                                        }
                                                        hasModifiedEntries = true
                                                        entries = updated.sortedByDescending { it.first }
                                                        inlineEditingYear = null
                                                        validationError = null
                                                    } else {
                                                        validationError = if (isAr) {
                                                            "يرجى إدخال سنة (1950-2100) وعدد ضربات صالح"
                                                        } else {
                                                            "Enter a valid year (1950-2100) and positive count"
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("person_hist_edit_apply_$yr")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(accentEmerald.copy(alpha = 0.22f))
                                                        .border(1.dp, accentEmerald, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = if (isAr) "تأكيد" else "Apply",
                                                        tint = accentEmerald,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newYearInput,
                            onValueChange = {
                                newYearInput = it
                                hasPendingNewInput = true
                                validationError = null
                            },
                            label = { Text(stringResource(R.string.year)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("person_hist_add_year_input")
                        )
                        OutlinedTextField(
                            value = newCountInput,
                            onValueChange = {
                                newCountInput = it
                                hasPendingNewInput = true
                                validationError = null
                            },
                            label = { Text(stringResource(R.string.strikes_amount)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("person_hist_add_count_input")
                        )
                        GlassButton(
                            onClick = {
                                val y = IndividualViewModel.parseLocalizedInt(newYearInput)
                                val c = IndividualViewModel.parseLocalizedInt(newCountInput)
                                if (y != null && y in 1950..2100 && c != null && c in 1..100_000) {
                                    val updated = entries.toMutableList()
                                    val idx = updated.indexOfFirst { it.first == y }
                                    if (idx >= 0) {
                                        updated[idx] = y to (updated[idx].second + c)
                                    } else {
                                        updated.add(y to c)
                                    }
                                    hasModifiedEntries = true
                                    hasPendingNewInput = false
                                    entries = updated.sortedByDescending { it.first }
                                    newYearInput = (y - 1).coerceIn(1950, 2100).toString()
                                    newCountInput = "5"
                                    validationError = null
                                } else {
                                    validationError = if (isAr) {
                                        "يرجى إدخال سنة (1950-2100) وعدد ضربات صالح"
                                    } else {
                                        "Enter a valid year (1950-2100) and positive count"
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentCyan,
                                contentColor = Color(0xFF021B26)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("person_hist_add_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (0..6).map { currentYear - it }.forEach { yr ->
                            val isSelectedYr = newYearInput == yr.toString()
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (useCustomGlass) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = accentCyan,
                                                isDarkTheme = isDarkTheme,
                                                selected = isSelectedYr,
                                                isButton = true,
                                                isInnerPanel = true,
                                                cornerRadiusOverrideDp = 10.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isSelectedYr) accentCyan.copy(alpha = 0.22f)
                                                    else if (isDarkTheme) Color(0x18FFFFFF) else Color(0xFFE2E8F0)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isSelectedYr) accentCyan else if (isDarkTheme) Color(0x28FFFFFF) else Color(0xFFCBD5E1),
                                                    RoundedCornerShape(8.dp)
                                                )
                                        }
                                    )
                                    .clickable {
                                        newYearInput = yr.toString()
                                        hasPendingNewInput = true
                                        validationError = null
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$yr",
                                    fontSize = 11.5.sp,
                                    color = accentCyan,
                                    fontWeight = if (isSelectedYr) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError ?: "",
                            color = accentRose,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassOutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(R.string.cancel))
                        }
                        GlassButton(
                            onClick = {
                                val finalEntries = entries.toMutableList()
                                val editingYr = inlineEditingYear
                                if (editingYr != null) {
                                    val py = IndividualViewModel.parseLocalizedInt(inlineYearText)
                                    val pc = IndividualViewModel.parseLocalizedInt(inlineCountText)
                                    if (py != null && py in 1950..2100 && pc != null && pc in 1..100_000) {
                                        finalEntries.removeAll { it.first == editingYr }
                                        val existingIdx = finalEntries.indexOfFirst { it.first == py }
                                        if (existingIdx >= 0) {
                                            finalEntries[existingIdx] = py to (finalEntries[existingIdx].second + pc)
                                        } else {
                                            finalEntries.add(py to pc)
                                        }
                                        inlineEditingYear = null
                                        hasModifiedEntries = true
                                    } else {
                                        validationError = if (isAr) {
                                            "يرجى إدخال سنة (1950-2100) وعدد ضربات صالح"
                                        } else {
                                            "Enter a valid year (1950-2100) and positive count"
                                        }
                                        return@GlassButton
                                    }
                                }

                                val shouldAutoCommitNew = (hasPendingNewInput && (newYearInput.isNotBlank() || newCountInput.isNotBlank())) ||
                                    (!hasModifiedEntries && finalEntries.isEmpty() && effectiveBaseline.isEmpty() &&
                                        newYearInput.isNotBlank() && newCountInput.isNotBlank())
                                if (shouldAutoCommitNew) {
                                    val y = IndividualViewModel.parseLocalizedInt(newYearInput)
                                    val c = IndividualViewModel.parseLocalizedInt(newCountInput)
                                    if (y != null && y in 1950..2100 && c != null && c in 1..100_000) {
                                        val idx = finalEntries.indexOfFirst { it.first == y }
                                        if (idx >= 0) {
                                            finalEntries[idx] = y to (finalEntries[idx].second + c)
                                        } else {
                                            finalEntries.add(y to c)
                                        }
                                        hasModifiedEntries = true
                                        hasPendingNewInput = false
                                    } else {
                                        validationError = if (isAr) {
                                            "يرجى إدخال سنة (1950-2100) وعدد ضربات صالح"
                                        } else {
                                            "Enter a valid year (1950-2100) and positive count"
                                        }
                                        return@GlassButton
                                    }
                                }

                                validationError = null
                                entries = finalEntries.sortedByDescending { it.first }
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                onSave(entries)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentEmerald,
                                contentColor = Color(0xFF022015)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.5f)
                                .height(48.dp)
                                .testTag("btn_save_person_yearly_strikes")
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isAr -> "حفظ الضربات السنوية"
                                    isFr -> "Enregistrer"
                                    else -> "Save Changes"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PersonMultiStrikeDialog(
    individual: Individual,
    personStrikeEvents: List<StrikeEvent> = emptyList(),
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirmAdd: (
        count: Int,
        isFirstStrike: Boolean,
        lat: Double?,
        lng: Double?,
        placeName: String
    ) -> Unit
) {
    val context = LocalContext.current
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val accentCyan = if (isDarkTheme) NeonCyan else DayCyan
    val firstStrikeAccent = if (isDarkTheme) NeonAmber else DayOrange
    val routineMagenta = if (isDarkTheme) Color(0xFFD946EF) else Color(0xFFA21CAF)
    val panelBg = if (isDarkTheme) Color(0xFA0B1324) else Color(0xFAFFFFFF)
    val useCustomGlass = LocalLiquidGlassConfig.current.customGlassEnabled

    var isFirstStrike by remember(individual.id) {
        mutableStateOf(!individual.hasFirstStrikeLocation && individual.strikeCount == 0)
    }
    var countText by remember { mutableStateOf("2") }
    var pickedLat by remember(individual.id) { mutableStateOf(individual.firstStrikeLat) }
    var pickedLng by remember(individual.id) { mutableStateOf(individual.firstStrikeLng) }
    var pickedPlace by remember(individual.id) { mutableStateOf(individual.firstStrikePlaceName) }
    var showMapPicker by remember { mutableStateOf(false) }

    val parsedCount = (IndividualViewModel.parseLocalizedInt(countText) ?: 1).coerceIn(1, 500)
    val activeAccent = if (isFirstStrike) firstStrikeAccent else routineMagenta

    Dialog(
        onDismissRequest = {
            if (showMapPicker) {
                showMapPicker = false
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            dialogWindow?.setBackgroundDrawableResource(android.R.color.transparent)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(onClick = {
                    if (!showMapPicker) onDismiss()
                }),
            contentAlignment = Alignment.Center
        ) {
            GlassSurface(
                shape = RoundedCornerShape(24.dp),
                color = panelBg,
                shadowElevation = if (useCustomGlass) 0.dp else 20.dp,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 460.dp)
                    .clickable(enabled = false, onClick = {})
                    .then(
                        if (useCustomGlass) Modifier
                        else Modifier.border(
                            1.3.dp,
                            Brush.linearGradient(listOf(firstStrikeAccent, routineMagenta)),
                            RoundedCornerShape(24.dp)
                        )
                    )
                    .testTag("person_multi_strike_dialog")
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isAr -> "إضافة عدة سترايكات"
                                    isFr -> "Ajouter plusieurs strikes"
                                    else -> "Add Multiple Strikes"
                                },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = PlusJakartaSans,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = individual.fullName,
                                fontSize = 12.sp,
                                color = accentCyan,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = null)
                        }
                    }

                    Text(
                        text = when {
                            isAr -> "نوع السترايك"
                            isFr -> "Type de strike"
                            else -> "Strike Category"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .then(
                                    if (useCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = firstStrikeAccent,
                                            isDarkTheme = isDarkTheme,
                                            selected = isFirstStrike,
                                            isButton = true,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 14.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (isFirstStrike) firstStrikeAccent.copy(alpha = 0.22f)
                                                else if (isDarkTheme) Color(0x1E1E293B) else Color(0xFFF1F5F9)
                                            )
                                            .border(
                                                if (isFirstStrike) 1.5.dp else 1.dp,
                                                if (isFirstStrike) firstStrikeAccent else accentCyan.copy(alpha = 0.25f),
                                                RoundedCornerShape(14.dp)
                                            )
                                    }
                                )
                                .clickable { isFirstStrike = true }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("multi_strike_type_first"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "First Strike",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isFirstStrike) firstStrikeAccent else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isAr) "ضربة أولى (هالة حرارية)" else "Thermal Aura",
                                    fontSize = 9.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .then(
                                    if (useCustomGlass) {
                                        Modifier.liquidGlassSurface(
                                            accentColor = routineMagenta,
                                            isDarkTheme = isDarkTheme,
                                            selected = !isFirstStrike,
                                            isButton = true,
                                            isInnerPanel = true,
                                            cornerRadiusOverrideDp = 14.dp
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (!isFirstStrike) routineMagenta.copy(alpha = 0.22f)
                                                else if (isDarkTheme) Color(0x1E1E293B) else Color(0xFFF1F5F9)
                                            )
                                            .border(
                                                if (!isFirstStrike) 1.5.dp else 1.dp,
                                                if (!isFirstStrike) routineMagenta else accentCyan.copy(alpha = 0.25f),
                                                RoundedCornerShape(14.dp)
                                            )
                                    }
                                )
                                .clickable { isFirstStrike = false }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("multi_strike_type_routine"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = when {
                                        isAr -> "سترايك روتيني"
                                        isFr -> "Strike routinier"
                                        else -> "Routine Strike"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (!isFirstStrike) routineMagenta else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isAr) "خريطة حرارية طيفية (سناب ماب)" else "Snap-Style Spectral Heat",
                                    fontSize = 9.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Text(
                        text = when {
                            isAr -> "عدد السترايكات"
                            isFr -> "Nombre de strikes"
                            else -> "Number of Strikes"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val next = (parsedCount - 1).coerceAtLeast(1)
                                countText = next.toString()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isDarkTheme) Color(0x20FFFFFF) else Color(0xFFE2E8F0))
                                .testTag("multi_strike_dec_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Remove, contentDescription = "Decrease")
                        }
                        OutlinedTextField(
                            value = countText,
                            onValueChange = { raw ->
                                if (raw.length <= 3) countText = raw.filter { it.isDigit() }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("multi_strike_count_input")
                        )
                        IconButton(
                            onClick = {
                                val next = (parsedCount + 1).coerceAtMost(500)
                                countText = next.toString()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(activeAccent.copy(alpha = 0.2f))
                                .testTag("multi_strike_inc_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = "Increase", tint = activeAccent)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 2, 3, 5, 10).forEach { preset ->
                            val selected = parsedCount == preset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (useCustomGlass) {
                                            Modifier.liquidGlassSurface(
                                                accentColor = activeAccent,
                                                isDarkTheme = isDarkTheme,
                                                selected = selected,
                                                isButton = true,
                                                isInnerPanel = true,
                                                cornerRadiusOverrideDp = 10.dp
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (selected) activeAccent.copy(alpha = 0.22f)
                                                    else if (isDarkTheme) Color(0x18FFFFFF) else Color(0xFFE2E8F0)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (selected) activeAccent else Color.Transparent,
                                                    RoundedCornerShape(10.dp)
                                                )
                                        }
                                    )
                                    .clickable { countText = preset.toString() }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+$preset",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) activeAccent else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .then(
                                if (useCustomGlass) {
                                    Modifier.liquidGlassSurface(
                                        accentColor = activeAccent,
                                        isDarkTheme = isDarkTheme,
                                        isButton = true,
                                        isInnerPanel = true,
                                        cornerRadiusOverrideDp = 14.dp
                                    )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isDarkTheme) Color(0x1E1E293B) else Color(0xFFF1F5F9))
                                        .border(1.dp, activeAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                }
                            )
                            .clickable { showMapPicker = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("btn_pick_multi_strike_location"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAr) "موقع السترايك على الخريطة" else "Map Location",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = activeAccent
                                )
                                Text(
                                    text = if (pickedLat != null && pickedLng != null) {
                                        pickedPlace.ifBlank {
                                            String.format(Locale.US, "%.4f, %.4f", pickedLat, pickedLng)
                                        }
                                    } else if (isAr) {
                                        "اضغط لاختيار الموقع على الخريطة"
                                    } else {
                                        "Tap to pick map location"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = if (pickedLat != null) {
                                if (isAr) "تغيير" else "Change"
                            } else {
                                if (isAr) "تحديد" else "Pick"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = activeAccent
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassOutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(R.string.cancel))
                        }
                        GlassButton(
                            onClick = {
                                HapticHelper.triggerStrikeHaptic(context, isHapticEnabled)
                                onConfirmAdd(
                                    parsedCount,
                                    isFirstStrike,
                                    pickedLat,
                                    pickedLng,
                                    pickedPlace
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = activeAccent,
                                contentColor = if (isFirstStrike) Color(0xFF031521) else Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.5f)
                                .height(48.dp)
                                .testTag("btn_confirm_multi_strike")
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isAr -> "إضافة (+$parsedCount)"
                                    isFr -> "Ajouter (+$parsedCount)"
                                    else -> "Add (+$parsedCount)"
                                },
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            if (showMapPicker) {
                val personExistingLocations = remember(individual, personStrikeEvents) {
                    MapStyleHelper.collectAllMappedPoints(
                        listOf(individual),
                        personStrikeEvents
                    )
                }
                FirstStrikeLocationPickerDialog(
                    initialLat = pickedLat,
                    initialLng = pickedLng,
                    initialPlaceName = pickedPlace,
                    currentLang = currentLang,
                    isDarkTheme = isDarkTheme,
                    allowCategorySelection = true,
                    initialIsFirstStrike = isFirstStrike,
                    personName = individual.fullName,
                    existingPersonLocations = personExistingLocations,
                    onConfirmWithCategory = { lat, lng, place, first ->
                        pickedLat = lat
                        pickedLng = lng
                        pickedPlace = place
                        isFirstStrike = first
                        showMapPicker = false
                    },
                    onConfirm = { _, _, _ -> Unit },
                    onClear = {
                        pickedLat = null
                        pickedLng = null
                        pickedPlace = ""
                        showMapPicker = false
                    },
                    onDismiss = { showMapPicker = false }
                )
            }
        }
    }
}

@Composable
fun PersonFirstStrikeLocationDialogHost(
    target: Individual,
    personStrikeEvents: List<StrikeEvent>,
    currentLang: String,
    isDarkTheme: Boolean,
    onConfirm: (lat: Double?, lng: Double?, placeName: String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            dialogWindow?.setBackgroundDrawableResource(android.R.color.transparent)
        }
        val personMappedPoints = remember(target, personStrikeEvents) {
            MapStyleHelper.collectAllMappedPoints(
                listOf(target),
                personStrikeEvents
            )
        }
        FirstStrikeLocationPickerDialog(
            initialLat = target.firstStrikeLat,
            initialLng = target.firstStrikeLng,
            initialPlaceName = target.firstStrikePlaceName,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            personName = target.fullName,
            existingPersonLocations = personMappedPoints,
            onConfirm = onConfirm,
            onClear = onClear,
            onDismiss = onDismiss
        )
    }
}

@Composable
fun StrikeEventLocationDialogHost(
    targetEvent: StrikeEvent,
    ownerPerson: Individual?,
    personStrikeEvents: List<StrikeEvent>,
    currentLang: String,
    isDarkTheme: Boolean,
    onConfirm: (lat: Double?, lng: Double?, placeName: String, isFirstStrike: Boolean) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val isAr = currentLang == "ar"
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            dialogWindow?.setBackgroundDrawableResource(android.R.color.transparent)
        }
        val ownerMappedPoints = remember(targetEvent, ownerPerson, personStrikeEvents) {
            MapStyleHelper.collectAllMappedPoints(
                listOfNotNull(ownerPerson),
                personStrikeEvents
            )
        }
        FirstStrikeLocationPickerDialog(
            initialLat = targetEvent.lat ?: ownerPerson?.firstStrikeLat,
            initialLng = targetEvent.lng ?: ownerPerson?.firstStrikeLng,
            initialPlaceName = targetEvent.placeName.ifBlank { ownerPerson?.firstStrikePlaceName.orEmpty() },
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            titleOverride = if (isAr) {
                "موقع السترايك (${targetEvent.individualName})"
            } else {
                "Strike Location (${targetEvent.individualName})"
            },
            allowCategorySelection = true,
            initialIsFirstStrike = targetEvent.isFirstStrike,
            personName = targetEvent.individualName,
            existingPersonLocations = ownerMappedPoints,
            onConfirmWithCategory = onConfirm,
            onConfirm = { _, _, _ -> Unit },
            onClear = onClear,
            onDismiss = onDismiss
        )
    }
}
