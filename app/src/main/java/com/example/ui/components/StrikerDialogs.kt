package com.example.ui.components

import android.util.Log
import android.view.ViewGroup
import kotlinx.coroutines.CancellationException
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
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import java.util.Calendar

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
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val accentCyan = palette.inkPrimary
    val accentEmerald = palette.verifiedEmerald
    val accentAmber = palette.amberAccent
    val accentRose = palette.crimsonAccent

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
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("StrikerDialogs", "Failed to load historical entries", e)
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
            color = palette.cardBackground,
            shadowElevation = 12.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.cardBackground)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(24.dp))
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
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.sagePillBg)
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = palette.inkPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = when {
                                        isAr -> "الضربات التاريخية حسب السنة"
                                        isFr -> "Strikes historiques par année"
                                        else -> "Historical Strikes by Year"
                                    },
                                    fontSize = 18.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlayfairDisplay,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = individual.fullName,
                                    fontSize = 12.sp,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, CircleShape)
                                .testTag("btn_close_person_hist_dialog")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cancel),
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(18.dp)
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Column {
                                Text(
                                    text = when {
                                        isAr -> "التاريخية"
                                        isFr -> "Historique"
                                        else -> "Historical"
                                    },
                                    fontSize = 10.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkMuted
                                )
                                Text(
                                    text = "$historicalSum",
                                    fontSize = 17.sp,
                                    fontFamily = PlayfairDisplay,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.inkPrimary
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Column {
                                Text(
                                    text = when {
                                        isAr -> "المباشرة"
                                        isFr -> "Directs"
                                        else -> "Live/Base"
                                    },
                                    fontSize = 10.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkMuted
                                )
                                Text(
                                    text = "$nonHistoricalBaseline",
                                    fontSize = 17.sp,
                                    fontFamily = PlayfairDisplay,
                                    fontWeight = FontWeight.Bold,
                                    color = accentAmber
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.sagePillBg)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Column {
                                Text(
                                    text = when {
                                        isAr -> "الإجمالي"
                                        isFr -> "Total"
                                        else -> "New Total"
                                    },
                                    fontSize = 10.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.sagePillText
                                )
                                Text(
                                    text = "$projectedTotal",
                                    fontSize = 17.sp,
                                    fontFamily = PlayfairDisplay,
                                    fontWeight = FontWeight.Bold,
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
                        else -> palette.inkPrimary
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.softSurface)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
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
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inkSecondary
                        )
                        Text(
                            text = "${if (deltaStrikes >= 0) "+" else ""}$deltaStrikes × ${Individual.formatNumber(individual.boost)} = ${if (deltaPoints >= 0) "+" else ""}${Individual.formatNumber(deltaPoints)} pts",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = impactColor
                        )
                    }

                    if (entries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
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
                                fontFamily = PlusJakartaSans,
                                color = palette.inkSecondary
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
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.softSurface)
                                        .border(
                                            1.dp,
                                            if (isRowEditing) palette.inkPrimary else palette.cardBorder,
                                            RoundedCornerShape(14.dp)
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
                                containerColor = palette.ctaBackground,
                                contentColor = palette.ctaContent
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(52.dp)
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
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (isSelectedYr) palette.ctaBackground
                                        else palette.softSurface
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelectedYr) palette.ctaBackground else palette.cardBorder,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        newYearInput = yr.toString()
                                        hasPendingNewInput = true
                                        validationError = null
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$yr",
                                    fontSize = 11.5.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = if (isSelectedYr) palette.ctaContent else palette.inkSecondary,
                                    fontWeight = if (isSelectedYr) FontWeight.Bold else FontWeight.Medium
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
                            shape = RoundedCornerShape(50)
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
                                containerColor = palette.ctaBackground,
                                contentColor = palette.ctaContent
                            ),
                            shape = RoundedCornerShape(50),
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
                                fontFamily = PlusJakartaSans,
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

@Composable
fun BatchStrikeLocationDialogHost(
    targetEvents: List<StrikeEvent>,
    ownerPerson: Individual?,
    personStrikeEvents: List<StrikeEvent>,
    currentLang: String,
    isDarkTheme: Boolean,
    onConfirm: (lat: Double, lng: Double, placeName: String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    if (targetEvents.isEmpty()) return
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val count = targetEvents.size
    val seedEvent = targetEvents.firstOrNull { it.hasLocation } ?: targetEvents.first()
    val seedLat = seedEvent.lat ?: ownerPerson?.firstStrikeLat
    val seedLng = seedEvent.lng ?: ownerPerson?.firstStrikeLng
    val seedPlace = seedEvent.placeName.ifBlank { ownerPerson?.firstStrikePlaceName.orEmpty() }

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
        val ownerMappedPoints = remember(ownerPerson, personStrikeEvents) {
            MapStyleHelper.collectAllMappedPoints(
                listOfNotNull(ownerPerson),
                personStrikeEvents
            )
        }
        FirstStrikeLocationPickerDialog(
            initialLat = seedLat,
            initialLng = seedLng,
            initialPlaceName = seedPlace,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            titleOverride = when {
                isAr -> "موقع مشترك لـ $count ضربات (${seedEvent.individualName})"
                isFr -> "Lieu commun pour $count strikes (${seedEvent.individualName})"
                else -> "Shared Location for $count Strikes (${seedEvent.individualName})"
            },
            confirmLabelOverride = when {
                isAr -> "تطبيق على $count ضربات"
                isFr -> "Appliquer à $count strikes"
                else -> "Apply to $count Strikes"
            },
            allowCategorySelection = false,
            initialIsFirstStrike = false,
            personName = seedEvent.individualName,
            existingPersonLocations = ownerMappedPoints,
            onConfirmWithCategory = null,
            onConfirm = onConfirm,
            onClear = onClear,
            onDismiss = onDismiss
        )
    }
}

