package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.flame.DateRangeConfig
import com.example.data.flame.FlameRecalculationResult
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import java.util.Locale

@Composable
internal fun StreakPreviewCalculationCard(
    previewResult: FlameRecalculationResult,
    palette: EditorialProfilePalette,
    previewCardBg: Color,
    mainTextColor: Color,
    secondaryTextColor: Color,
    accentEmerald: Color,
    accentAmber: Color,
    accentRose: Color,
    girlAccent: Color,
    deflameAccent: Color,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean
) {
    // LIVE AUTOMATIC PREVIEW CARD
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(previewCardBg)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
            .padding(14.dp)
            .testTag("preview_calculation_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        isAr -> "المعاينة الحسابية التلقائية"
                        isFr -> "Aperçu du calcul"
                        else -> "Calculation Preview"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = mainTextColor,
                    fontFamily = PlayfairDisplay
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.sagePillBg)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = when {
                            isAr -> "تلقائي ودقيق"
                            isFr -> "Auto & Vérifié"
                            else -> "Auto & Verified"
                        },
                        fontSize = 10.sp,
                        color = accentEmerald,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            PreviewLineRow(
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                tint = accentAmber,
                label = when {
                    isAr -> "الأيام (${previewResult.daysElapsed}ي • ${previewResult.inactivityStartDate}→${previewResult.inactivityEndDate}):"
                    else -> "Days (${previewResult.daysElapsed}d • ${previewResult.inactivityStartDate}→${previewResult.inactivityEndDate}):"
                },
                value = "+${previewResult.inactivityPointsAdded.toInt()} " + if (isAr) "نقطة" else "PTS",
                isDarkTheme = isDarkTheme
            )

            PreviewLineRow(
                icon = Icons.AutoMirrored.Filled.TrendingDown,
                tint = accentRose,
                label = when {
                    isAr -> "الضربات (${previewResult.totalStrikesCount} • ${previewResult.strikesStartDate}→${previewResult.strikesEndDate}):"
                    else -> "Strikes (${previewResult.totalStrikesCount} • ${previewResult.strikesStartDate}→${previewResult.strikesEndDate}):"
                },
                value = "-${String.format(Locale.US, "%.1f", previewResult.totalDeductions)} " + if (isAr) "نقطة" else "PTS",
                isDarkTheme = isDarkTheme
            )

            if (previewResult.girlPerMonth > 0 || previewResult.girlPressesCount > 0) {
                val perPressFormatted = if (previewResult.girlPointsPerPress % 1.0 == 0.0) {
                    "${previewResult.girlPointsPerPress.toInt()}"
                } else {
                    String.format(Locale.US, "%.1f", previewResult.girlPointsPerPress)
                }
                PreviewLineRow(
                    icon = Icons.Default.Favorite,
                    tint = girlAccent,
                    label = when {
                        isAr -> "Girl (${previewResult.girlPressesCount}×-$perPressFormatted • ${previewResult.girlStartDate}→${previewResult.girlEndDate}):"
                        else -> "Girl (${previewResult.girlPressesCount}×-$perPressFormatted • ${previewResult.girlStartDate}→${previewResult.girlEndDate}):"
                    },
                    value = "-${String.format(Locale.US, "%.1f", previewResult.girlPointsDeducted)} " + if (isAr) "نقطة" else "PTS",
                    isDarkTheme = isDarkTheme
                )
            }

            if (previewResult.deflamePerMonth > 0 || previewResult.deflamePressesCount > 0) {
                PreviewLineRow(
                    icon = Icons.Default.AcUnit,
                    tint = deflameAccent,
                    label = when {
                        isAr -> "Deflame (${previewResult.deflamePressesCount}× • ${previewResult.deflameStartDate}→${previewResult.deflameEndDate}):"
                        else -> "Deflame (${previewResult.deflamePressesCount}× • ${previewResult.deflameStartDate}→${previewResult.deflameEndDate}):"
                    },
                    value = "-${String.format(Locale.US, "%.1f", previewResult.deflamePointsDeducted)} " + if (isAr) "نقطة" else "PTS",
                    isDarkTheme = isDarkTheme
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(palette.dividerColor)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        isAr -> "ذروة الشعلة المقدرة:"
                        isFr -> "Pic estimé :"
                        else -> "Estimated Peak:"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentAmber
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", previewResult.estimatedPeakScore)} " + if (isAr) "نقطة" else "PTS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentAmber,
                    fontFamily = PlusJakartaSans
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        isAr -> "إجمالي الإطفاء:"
                        isFr -> "Total éteint :"
                        else -> "Total Extinguished:"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryTextColor
                )
                Text(
                    text = "-${String.format(Locale.US, "%.1f", previewResult.totalExtinguishedPoints)} " + if (isAr) "نقطة" else "PTS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = secondaryTextColor,
                    fontFamily = PlusJakartaSans
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        isAr -> "النتيجة النهائية للشعلة:"
                        isFr -> "Score final :"
                        else -> "Resulting Flame Score:"
                    },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = mainTextColor
                )
                Text(
                    text = if (isAr) {
                        "${String.format(Locale.US, "%.1f", previewResult.resultingScore)} نقطة"
                    } else {
                        "${String.format(Locale.US, "%.1f", previewResult.resultingScore)} PTS"
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = mainTextColor,
                    fontFamily = PlayfairDisplay
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StreakDatePickerDialogHost(
    target: PickerTarget,
    globalStartDate: String,
    globalEndDate: String,
    todayStr: String,
    inactivityRange: DateRangeConfig,
    strikesRange: DateRangeConfig,
    girlRange: DateRangeConfig,
    deflameRange: DateRangeConfig,
    palette: EditorialProfilePalette,
    mainTextColor: Color,
    secondaryTextColor: Color,
    mutedTextColor: Color,
    accentCyan: Color,
    accentAmber: Color,
    isAr: Boolean,
    isFr: Boolean,
    onPicked: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val (currentSelectedStr, minBoundStr) = when (target) {
        PickerTarget.GLOBAL_END -> globalEndDate to globalStartDate
        PickerTarget.INACTIVITY_END -> inactivityRange.endDate to globalStartDate
        PickerTarget.STRIKES_END -> strikesRange.endDate to globalStartDate
        PickerTarget.GIRL_START -> girlRange.startDate to null
        PickerTarget.GIRL_END -> girlRange.endDate to girlRange.startDate
        PickerTarget.DEFLAME_START -> deflameRange.startDate to null
        PickerTarget.DEFLAME_END -> deflameRange.endDate to deflameRange.startDate
    }

    val initialUtcMillis = remember(target, currentSelectedStr) {
        dateStringToUtcMidnightMillis(currentSelectedStr) ?: todayUtcMidnightMillis()
    }
    val todayUtcMillis = remember { todayUtcMidnightMillis() }
    val minUtcMillis = remember(minBoundStr) {
        minBoundStr?.let { dateStringToUtcMidnightMillis(it) }
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val notFuture = utcTimeMillis <= todayUtcMillis
                val afterMin = minUtcMillis == null || utcTimeMillis >= minUtcMillis
                return notFuture && afterMin
            }
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val pickedMillis = datePickerState.selectedDateMillis ?: initialUtcMillis
                    val pickedStr = utcMidnightMillisToDateString(pickedMillis).coerceMax(todayStr)
                    onPicked(pickedStr)
                },
                modifier = Modifier.testTag("calendar_confirm_btn")
            ) {
                Text(
                    text = when {
                        isAr -> "تأكيد"
                        isFr -> "Confirmer"
                        else -> "Confirm"
                    },
                    color = accentCyan,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = when {
                        isAr -> "إلغاء"
                        isFr -> "Annuler"
                        else -> "Cancel"
                    },
                    color = mutedTextColor
                )
            }
        },
        colors = DatePickerDefaults.colors(
            containerColor = palette.cardBackground
        )
    ) {
        DatePicker(
            state = datePickerState,
            showModeToggle = false,
            colors = DatePickerDefaults.colors(
                containerColor = palette.cardBackground,
                titleContentColor = palette.inkSecondary,
                headlineContentColor = mainTextColor,
                weekdayContentColor = mutedTextColor,
                subheadContentColor = secondaryTextColor,
                yearContentColor = mainTextColor,
                currentYearContentColor = mainTextColor,
                selectedYearContentColor = palette.ctaContent,
                selectedYearContainerColor = palette.ctaBackground,
                dayContentColor = mainTextColor,
                disabledDayContentColor = mutedTextColor.copy(alpha = 0.35f),
                selectedDayContentColor = palette.ctaContent,
                selectedDayContainerColor = palette.ctaBackground,
                todayContentColor = accentAmber,
                todayDateBorderColor = accentAmber
            )
        )
    }
}
