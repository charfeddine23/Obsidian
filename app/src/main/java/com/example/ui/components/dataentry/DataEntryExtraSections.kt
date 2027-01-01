package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import java.util.Locale

@Composable
internal fun DataEntryLocationSection(
    firstStrikeLat: Double?,
    firstStrikeLng: Double?,
    firstStrikePlaceName: String,
    currentLang: String,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    accentCyan: Color,
    accentRose: Color,
    palette: EditorialProfilePalette,
    onClearLocation: () -> Unit,
    onPickLocation: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("data_entry_location_card"),
        shape = RoundedCornerShape(22.dp),
        darkTheme = isDarkTheme
    ) {
        val hasCoords = firstStrikeLat != null && firstStrikeLng != null

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DataEntrySectionHeader(
                icon = Icons.Default.LocationOn,
                title = when (currentLang) {
                    "ar" -> "موقع الضربة الأولى"
                    "fr" -> "Lieu du premier strike"
                    else -> "First-Strike Location"
                },
                subtitle = if (hasCoords) {
                    val coords = String.format(Locale.US, "%.4f, %.4f", firstStrikeLat, firstStrikeLng)
                    if (firstStrikePlaceName.isNotBlank()) "$firstStrikePlaceName ($coords)" else coords
                } else {
                    when (currentLang) {
                        "ar" -> "اختياري — حدّد الموقع على الخريطة الحرارية"
                        "fr" -> "Optionnel — choisissez un point sur la carte"
                        else -> "Optional — pin coordinates on the heatmap"
                    }
                },
                accent = accentCyan,
                isDarkTheme = isDarkTheme,
                trailing = if (hasCoords) {
                    {
                        IconButton(
                            onClick = onClearLocation,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(accentRose.copy(alpha = if (isDarkTheme) 0.14f else 0.08f))
                                .border(1.dp, accentRose.copy(alpha = 0.28f), CircleShape)
                                .testTag("btn_clear_first_strike_location")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = if (isAr) "مسح الموقع" else "Clear Location",
                                tint = accentRose,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    null
                }
            )

            GlassOutlinedButton(
                onClick = onPickLocation,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, palette.cardBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = palette.sagePillBg,
                    contentColor = palette.inkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_pick_first_strike_location")
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = palette.inkPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        hasCoords && isAr -> "تغيير الموقع على الخريطة"
                        hasCoords && isFr -> "Modifier sur la carte"
                        hasCoords -> "Change Location on Map"
                        isAr -> "تحديد على الخريطة"
                        isFr -> "Choisir sur la carte"
                        else -> "Pick on Map"
                    },
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DataEntryHistoricalSection(
    viewModel: IndividualViewModel,
    historicalEntries: List<Pair<Int, Int>>,
    totalHistoricalStrikes: Int,
    currentYear: Int,
    inputYear: String,
    inputStrikeCount: String,
    inlineEditingYear: Int?,
    inlineEditYearText: String,
    inlineEditCountText: String,
    error: String?,
    currentLang: String,
    isAr: Boolean,
    isDarkTheme: Boolean,
    accentCyan: Color,
    accentEmerald: Color,
    accentAmber: Color,
    borderSubtle: Color,
    palette: EditorialProfilePalette,
    fieldColors: TextFieldColors,
    historicalBringIntoViewRequester: BringIntoViewRequester,
    onInputYearChange: (String) -> Unit,
    onInputStrikeCountChange: (String) -> Unit,
    onYearFocusChange: (Boolean) -> Unit,
    onCountFocusChange: (Boolean) -> Unit,
    onPendingDraftChange: (Boolean) -> Unit,
    onInlineEditingYearChange: (Int?) -> Unit,
    onInlineEditYearTextChange: (String) -> Unit,
    onInlineEditCountTextChange: (String) -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(historicalBringIntoViewRequester)
            .testTag("historical_strikes_section"),
        shape = RoundedCornerShape(22.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DataEntrySectionHeader(
                icon = Icons.Default.History,
                title = stringResource(R.string.historical_strikes_title),
                subtitle = stringResource(R.string.historical_strikes_desc),
                accent = accentAmber,
                isDarkTheme = isDarkTheme,
                trailing = if (totalHistoricalStrikes > 0) {
                    {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(palette.sagePillBg)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isAr) "المجموع: $totalHistoricalStrikes" else "Total: $totalHistoricalStrikes",
                                fontSize = 11.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    null
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = inputYear,
                    onValueChange = { newValue ->
                        onInputYearChange(newValue)
                        onPendingDraftChange(true)
                        if (error != null) viewModel.formError.value = null
                    },
                    label = { Text(stringResource(R.string.year)) },
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { focusState ->
                            onYearFocusChange(focusState.isFocused)
                        }
                        .testTag("input_historical_year"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = inputStrikeCount,
                    onValueChange = { newValue ->
                        onInputStrikeCountChange(newValue)
                        onPendingDraftChange(true)
                        if (error != null) viewModel.formError.value = null
                    },
                    label = { Text(stringResource(R.string.strikes_amount)) },
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { focusState ->
                            onCountFocusChange(focusState.isFocused)
                        }
                        .testTag("input_historical_count"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(currentYear, currentYear - 1, currentYear - 2, currentYear - 3).forEach { yr ->
                    val selectedYr = inputYear.trim() == yr.toString()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selectedYr) palette.ctaBackground
                                else palette.softSurface
                            )
                            .border(
                                width = 1.dp,
                                color = if (selectedYr) palette.ctaBackground else borderSubtle,
                                shape = RoundedCornerShape(50)
                            )
                            .clickable {
                                onInputYearChange(yr.toString())
                                onPendingDraftChange(true)
                                if (error != null) viewModel.formError.value = null
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$yr",
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            color = if (selectedYr) palette.ctaContent else palette.inkSecondary,
                            fontWeight = if (selectedYr) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            GlassButton(
                onClick = {
                    val y = IndividualViewModel.parseLocalizedInt(inputYear)
                    val c = IndividualViewModel.parseLocalizedInt(inputStrikeCount)
                    if (y != null && y in 1950..2100 && c != null && c in 1..100_000) {
                        viewModel.addHistoricalYearEntry(y, c)
                        onPendingDraftChange(false)
                        viewModel.formError.value = null
                        onInputYearChange((y - 1).coerceIn(1950, 2100).toString())
                        onInputStrikeCountChange("10")
                    } else {
                        viewModel.formError.value = when (currentLang) {
                            "ar" -> "يرجى إدخال سنة صحيحة (1950-2100) وعدد ضربات صالح"
                            "fr" -> "Veuillez saisir une année valide (1950-2100) et un nombre positif"
                            else -> "Please enter a valid year (1950-2100) and strike count"
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_historical_entry_btn"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ctaBackground,
                    contentColor = palette.ctaContent
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.add_year_entry),
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    maxLines = 1
                )
            }

            if (historicalEntries.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    historicalEntries.forEachIndexed { index, (yr, cnt) ->
                        val isRowEditing = inlineEditingYear == yr
                        HistoricalStrikeEntryCard(
                            year = yr,
                            count = cnt,
                            isRowEditing = isRowEditing,
                            inlineEditYearText = inlineEditYearText,
                            inlineEditCountText = inlineEditCountText,
                            accentCyan = accentCyan,
                            accentEmerald = accentEmerald,
                            isDarkTheme = isDarkTheme,
                            isAr = isAr,
                            currentLang = currentLang,
                            onDecrement = {
                                if (cnt > 1) {
                                    viewModel.setHistoricalYearEntry(yr, cnt - 1)
                                }
                            },
                            onIncrement = {
                                viewModel.setHistoricalYearEntry(yr, (cnt + 1).coerceAtMost(100_000))
                            },
                            onToggleEdit = {
                                if (isRowEditing) {
                                    onInlineEditingYearChange(null)
                                } else {
                                    onInlineEditingYearChange(yr)
                                    onInlineEditYearTextChange(yr.toString())
                                    onInlineEditCountTextChange(cnt.toString())
                                }
                            },
                            onRemove = {
                                if (isRowEditing) onInlineEditingYearChange(null)
                                viewModel.removeHistoricalYearEntry(index)
                            },
                            onEditYearChange = onInlineEditYearTextChange,
                            onEditCountChange = onInlineEditCountTextChange,
                            onApplyEdit = {
                                val parsedYear = IndividualViewModel.parseLocalizedInt(inlineEditYearText)
                                val parsedCount = IndividualViewModel.parseLocalizedInt(inlineEditCountText)
                                if (parsedYear != null && parsedYear in 1950..2100 && parsedCount != null && parsedCount in 1..100_000) {
                                    viewModel.updateHistoricalYearEntry(yr, parsedYear, parsedCount)
                                    onInlineEditingYearChange(null)
                                    viewModel.formError.value = null
                                } else {
                                    viewModel.formError.value = when (currentLang) {
                                        "ar" -> "يرجى إدخال سنة صحيحة (1950-2100) وعدد ضربات صالح"
                                        "fr" -> "Veuillez saisir une année valide (1950-2100) et un nombre positif"
                                        else -> "Please enter a valid year (1950-2100) and strike count"
                                    }
                                }
                            },
                            onCancelEdit = { onInlineEditingYearChange(null) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DataEntryFooterBar(
    viewModel: IndividualViewModel,
    isSaving: Boolean,
    isEditing: Boolean,
    currentLang: String,
    inlineEditingYear: Int?,
    inlineEditYearText: String,
    inlineEditCountText: String,
    hasPendingHistoricalDraft: Boolean,
    inputYear: String,
    inputStrikeCount: String,
    palette: EditorialProfilePalette,
    onDismiss: () -> Unit,
    onInlineEditingYearChange: (Int?) -> Unit,
    onPendingDraftChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassOutlinedButton(
            onClick = onDismiss,
            enabled = !isSaving,
            border = BorderStroke(1.dp, palette.cardBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = palette.softSurface,
                contentColor = palette.inkPrimary
            ),
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .testTag("cancel_btn"),
            shape = RoundedCornerShape(50)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.cancel),
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }

        GlassButton(
            onClick = {
                if (inlineEditingYear != null) {
                    val parsedYear = IndividualViewModel.parseLocalizedInt(inlineEditYearText)
                    val parsedCount = IndividualViewModel.parseLocalizedInt(inlineEditCountText)
                    if (parsedYear != null && parsedYear in 1950..2100 && parsedCount != null && parsedCount in 1..100_000) {
                        viewModel.updateHistoricalYearEntry(inlineEditingYear, parsedYear, parsedCount)
                        onInlineEditingYearChange(null)
                        viewModel.formError.value = null
                    } else {
                        viewModel.formError.value = when (currentLang) {
                            "ar" -> "يرجى إدخال سنة صحيحة (1950-2100) وعدد ضربات صالح"
                            "fr" -> "Veuillez saisir une année valide (1950-2100) et un nombre positif"
                            else -> "Please enter a valid year (1950-2100) and strike count"
                        }
                        return@GlassButton
                    }
                }
                if (hasPendingHistoricalDraft && (inputYear.isNotBlank() || inputStrikeCount.isNotBlank())) {
                    val pendingY = IndividualViewModel.parseLocalizedInt(inputYear)
                    val pendingC = IndividualViewModel.parseLocalizedInt(inputStrikeCount)
                    if (pendingY != null && pendingY in 1950..2100 && pendingC != null && pendingC in 1..100_000) {
                        viewModel.addHistoricalYearEntry(pendingY, pendingC)
                        onPendingDraftChange(false)
                        viewModel.formError.value = null
                    } else {
                        viewModel.formError.value = when (currentLang) {
                            "ar" -> "يرجى إدخال سنة صحيحة (1950-2100) وعدد ضربات صالح"
                            "fr" -> "Veuillez saisir une année valide (1950-2100) et un nombre positif"
                            else -> "Please enter a valid year (1950-2100) and strike count"
                        }
                        return@GlassButton
                    }
                }
                viewModel.saveCurrentForm {
                    onDismiss()
                }
            },
            enabled = !isSaving,
            modifier = Modifier
                .weight(1.85f)
                .height(52.dp)
                .testTag("save_record_btn"),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.ctaBackground,
                contentColor = palette.ctaContent
            )
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = LocalContentColor.current
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isEditing) stringResource(R.string.update_record) else stringResource(R.string.save_record),
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

