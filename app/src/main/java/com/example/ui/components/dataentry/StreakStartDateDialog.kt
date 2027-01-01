package com.example.ui.components

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.flame.DateRangeConfig
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreakStartDateDialog(
    viewModel: IndividualViewModel,
    onDismiss: () -> Unit,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val focusManager = LocalFocusManager.current
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val savedConfig = remember { viewModel.getSavedRecalculationConfig() }
    val todayStr = remember { localTodayString() }

    val globalStartDate = com.example.data.flame.FlameManager.DEFAULT_MAIN_START_DATE
    var globalEndDate by remember {
        mutableStateOf(
            savedConfig.globalEndDate.coerceInRange(globalStartDate, todayStr)
        )
    }

    // Per-element custom date range states
    var inactivityRange by remember {
        mutableStateOf(
            savedConfig.inactivityRange?.takeIf { it.isCustom }?.copy(startDate = globalStartDate)
                ?: DateRangeConfig(globalStartDate, globalEndDate, isCustom = false)
        )
    }
    var strikesRange by remember {
        mutableStateOf(
            savedConfig.strikesRange?.takeIf { it.isCustom }?.copy(startDate = globalStartDate)
                ?: DateRangeConfig(globalStartDate, globalEndDate, isCustom = false)
        )
    }
    val defaultGirlStart = com.example.data.flame.FlameManager.DEFAULT_GIRL_START_DATE.coerceMax(todayStr)
    val defaultDeflameStart = com.example.data.flame.FlameManager.DEFAULT_DEFLAME_START_DATE.coerceMax(todayStr)

    var girlRange by remember {
        mutableStateOf(
            savedConfig.girlRange
                ?: DateRangeConfig(defaultGirlStart, globalEndDate, isCustom = true)
        )
    }
    var deflameRange by remember {
        mutableStateOf(
            savedConfig.deflameRange
                ?: DateRangeConfig(defaultDeflameStart, globalEndDate, isCustom = true)
        )
    }

    var girlPerMonthInput by remember {
        mutableStateOf(if (savedConfig.girlPerMonth > 0) savedConfig.girlPerMonth.toString() else "")
    }
    var deflamePerMonthInput by remember {
        mutableStateOf(if (savedConfig.deflamePerMonth > 0) savedConfig.deflamePerMonth.toString() else "")
    }

    val girlPerMonth = girlPerMonthInput.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val deflamePerMonth = deflamePerMonthInput.toIntOrNull()?.coerceAtLeast(0) ?: 0

    var activePickerTarget by remember { mutableStateOf<PickerTarget?>(null) }

    val allStrikeEvents by viewModel.allStrikeEventsUnlimited.collectAsStateWithLifecycle()
    val allIndividuals by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val girlDeductionPoints by viewModel.girlDeductionPoints.collectAsStateWithLifecycle()

    val previewResult = remember(
        globalStartDate,
        globalEndDate,
        inactivityRange,
        strikesRange,
        girlRange,
        deflameRange,
        girlPerMonth,
        deflamePerMonth,
        allStrikeEvents,
        allIndividuals,
        girlDeductionPoints
    ) {
        viewModel.previewStartDateRecalculation(
            startDateStr = globalStartDate,
            girlPerMonth = girlPerMonth,
            deflamePerMonth = deflamePerMonth,
            endDateStr = globalEndDate,
            inactivityRange = inactivityRange,
            strikesRange = strikesRange,
            girlRange = girlRange,
            deflameRange = deflameRange,
            girlDeductionPerPress = girlDeductionPoints
        )
    }

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val effectiveLayoutDirection = if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr
    val accentCyan = palette.inkPrimary
    val accentEmerald = palette.verifiedEmerald
    val accentAmber = palette.amberAccent
    val accentRose = palette.crimsonAccent
    val girlAccent = palette.crimsonAccent
    val deflameAccent = palette.sagePillText

    val dialogBg = palette.cardBackground
    val mainTextColor = palette.inkPrimary
    val secondaryTextColor = palette.inkSecondary
    val mutedTextColor = palette.inkMuted
    val sectionBgColor = palette.softSurface
    val previewCardBg = palette.softSurface

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides effectiveLayoutDirection) {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .heightIn(max = 760.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = 1.dp,
                        color = palette.cardBorder,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .testTag("streak_start_date_dialog"),
                shape = RoundedCornerShape(24.dp),
                color = dialogBg,
                tonalElevation = 0.dp,
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(palette.sagePillBg)
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = accentAmber,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = when {
                                        isAr -> "فترة بداية ونهاية العد"
                                        isFr -> "Période de calcul"
                                        else -> "Streak Date Range"
                                    },
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = mainTextColor,
                                    fontFamily = PlayfairDisplay
                                )
                                Text(
                                    text = when {
                                        isAr -> "تحديد من التقويم وتخصيص لكل عنصر"
                                        isFr -> "Sélection par calendrier & par élément"
                                        else -> "Calendar-only & per-element ranges"
                                    },
                                    fontSize = 11.5.sp,
                                    color = secondaryTextColor,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_close_start_date_dialog")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(palette.softSurface)
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = when {
                                        isAr -> "إغلاق"
                                        isFr -> "Fermer"
                                        else -> "Close"
                                    },
                                    tint = mainTextColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = when {
                            isAr -> "بداية العد الرئيسية ثابتة (1998-01-01)، واختر تاريخ النهاية أو خصص التواريخ لكل عنصر من التقويم."
                            isFr -> "La date de début principale est fixée (1998-01-01) ; choisissez la date de fin ou personnalisez chaque élément."
                            else -> "Main Start Date is fixed to 1998-01-01; pick the End Date or customize per-element dates from the calendar."
                        },
                        fontSize = 12.sp,
                        color = secondaryTextColor,
                        fontFamily = PlusJakartaSans,
                        lineHeight = 17.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // MAIN GLOBAL DATE RANGE CARD (CALENDAR PICKER ONLY)
                    val globalDaysCount = remember(globalStartDate, globalEndDate) {
                        daysBetweenStrings(globalStartDate, globalEndDate)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(sectionBgColor)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DateRange,
                                        contentDescription = null,
                                        tint = accentCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = when {
                                            isAr -> "الفترة الزمنية الرئيسية"
                                            isFr -> "Période principale"
                                            else -> "Main Counting Period"
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = mainTextColor,
                                        fontFamily = PlusJakartaSans
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(palette.sagePillBg)
                                        .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isAr -> "$globalDaysCount يوم"
                                            isFr -> "$globalDaysCount j"
                                            else -> "$globalDaysCount days"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = PlusJakartaSans,
                                        color = palette.sagePillText
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CalendarDateButton(
                                    label = when {
                                        isAr -> "تاريخ بداية العد"
                                        isFr -> "Date de début"
                                        else -> "Start Date"
                                    },
                                    dateStr = globalStartDate,
                                    accentColor = accentCyan,
                                    isDarkTheme = isDarkTheme,
                                    testTag = "btn_pick_global_start_date",
                                    onClick = {},
                                    isLocked = true,
                                    lockedBadgeText = when {
                                        isAr -> "ثابت"
                                        isFr -> "Fixe"
                                        else -> "Locked"
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                CalendarDateButton(
                                    label = when {
                                        isAr -> "تاريخ نهاية العد"
                                        isFr -> "Date de fin"
                                        else -> "End Date"
                                    },
                                    dateStr = globalEndDate,
                                    accentColor = accentEmerald,
                                    isDarkTheme = isDarkTheme,
                                    testTag = "btn_pick_global_end_date",
                                    onClick = { activePickerTarget = PickerTarget.GLOBAL_END },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // PER-ELEMENT DATE CUSTOMIZATION SECTION HEADER
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                isAr -> "تخصيص التاريخ لكل عنصر على حدة"
                                isFr -> "Dates personnalisées par élément"
                                else -> "Customize Dates Per Element"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = secondaryTextColor
                        )
                        Text(
                            text = when {
                                isAr -> "اختيار من التقويم"
                                isFr -> "Calendrier uniquement"
                                else -> "Calendar only"
                            },
                            fontSize = 10.sp,
                            color = mutedTextColor
                        )
                    }

                    StreakPerElementDateCardsSection(
                        previewResult = previewResult,
                        globalStartDate = globalStartDate,
                        globalEndDate = globalEndDate,
                        todayStr = todayStr,
                        defaultGirlStart = defaultGirlStart,
                        defaultDeflameStart = defaultDeflameStart,
                        inactivityRange = inactivityRange,
                        strikesRange = strikesRange,
                        girlRange = girlRange,
                        deflameRange = deflameRange,
                        girlPerMonthInput = girlPerMonthInput,
                        deflamePerMonthInput = deflamePerMonthInput,
                        isAr = isAr,
                        isFr = isFr,
                        isDarkTheme = isDarkTheme,
                        accentAmber = accentAmber,
                        accentRose = accentRose,
                        girlAccent = girlAccent,
                        deflameAccent = deflameAccent,
                        mainTextColor = mainTextColor,
                        mutedTextColor = mutedTextColor,
                        palette = palette,
                        focusManager = focusManager,
                        onInactivityRangeChange = { inactivityRange = it },
                        onStrikesRangeChange = { strikesRange = it },
                        onGirlRangeChange = { girlRange = it },
                        onDeflameRangeChange = { deflameRange = it },
                        onGirlPerMonthChange = { girlPerMonthInput = it },
                        onDeflamePerMonthChange = { deflamePerMonthInput = it },
                        onOpenPicker = { activePickerTarget = it }
                    )


                    Spacer(modifier = Modifier.height(14.dp))

                    StreakPreviewCalculationCard(
                        previewResult = previewResult,
                        palette = palette,
                        previewCardBg = previewCardBg,
                        mainTextColor = mainTextColor,
                        secondaryTextColor = secondaryTextColor,
                        accentEmerald = accentEmerald,
                        accentAmber = accentAmber,
                        accentRose = accentRose,
                        girlAccent = girlAccent,
                        deflameAccent = deflameAccent,
                        isDarkTheme = isDarkTheme,
                        isAr = isAr,
                        isFr = isFr
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassOutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_cancel_start_date"),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = palette.softSurface,
                                contentColor = palette.inkPrimary
                            )
                        ) {
                            Text(
                                text = when {
                                    isAr -> "إلغاء"
                                    isFr -> "Annuler"
                                    else -> "Cancel"
                                },
                                color = palette.inkPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = PlusJakartaSans,
                                fontSize = 13.sp
                            )
                        }

                        GlassButton(
                            onClick = {
                                viewModel.recalculateFlameScoreFromStartDate(
                                    startDateStr = globalStartDate,
                                    girlPerMonth = girlPerMonth,
                                    deflamePerMonth = deflamePerMonth,
                                    endDateStr = globalEndDate,
                                    inactivityRange = inactivityRange,
                                    strikesRange = strikesRange,
                                    girlRange = girlRange,
                                    deflameRange = deflameRange,
                                    girlDeductionPerPress = girlDeductionPoints
                                )
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .testTag("btn_apply_start_date"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ctaBackground,
                                contentColor = palette.ctaContent,
                                disabledContainerColor = palette.ctaBackground.copy(alpha = 0.45f)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = palette.ctaContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isAr -> "تطبيق وإعادة الحساب"
                                    isFr -> "Appliquer et recalculer"
                                    else -> "Apply & Recalculate"
                                },
                                color = palette.ctaContent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                fontFamily = PlusJakartaSans
                            )
                        }
                    }
                }
            }
        }
    }

    // CALENDAR-ONLY PICKER DIALOG (Material 3 Calendar Grid with Dark Liquid Glass styling)
    activePickerTarget?.let { target ->
        StreakDatePickerDialogHost(
            target = target,
            globalStartDate = globalStartDate,
            globalEndDate = globalEndDate,
            todayStr = todayStr,
            inactivityRange = inactivityRange,
            strikesRange = strikesRange,
            girlRange = girlRange,
            deflameRange = deflameRange,
            palette = palette,
            mainTextColor = mainTextColor,
            secondaryTextColor = secondaryTextColor,
            mutedTextColor = mutedTextColor,
            accentCyan = accentCyan,
            accentAmber = accentAmber,
            isAr = isAr,
            isFr = isFr,
            onPicked = { pickedStr ->
                when (target) {
                    PickerTarget.GLOBAL_END -> {
                        globalEndDate = pickedStr.coerceInRange(globalStartDate, todayStr)
                    }
                    PickerTarget.INACTIVITY_END -> {
                        inactivityRange = inactivityRange.copy(
                            startDate = globalStartDate,
                            endDate = pickedStr.coerceInRange(globalStartDate, todayStr),
                            isCustom = true
                        )
                    }
                    PickerTarget.STRIKES_END -> {
                        strikesRange = strikesRange.copy(
                            startDate = globalStartDate,
                            endDate = pickedStr.coerceInRange(globalStartDate, todayStr),
                            isCustom = true
                        )
                    }
                    PickerTarget.GIRL_START -> {
                        val nextEnd = if (girlRange.endDate < pickedStr) pickedStr else girlRange.endDate
                        girlRange = girlRange.copy(startDate = pickedStr, endDate = nextEnd, isCustom = true)
                    }
                    PickerTarget.GIRL_END -> {
                        girlRange = girlRange.copy(
                            endDate = pickedStr.coerceInRange(girlRange.startDate, todayStr),
                            isCustom = true
                        )
                    }
                    PickerTarget.DEFLAME_START -> {
                        val nextEnd = if (deflameRange.endDate < pickedStr) pickedStr else deflameRange.endDate
                        deflameRange = deflameRange.copy(startDate = pickedStr, endDate = nextEnd, isCustom = true)
                    }
                    PickerTarget.DEFLAME_END -> {
                        deflameRange = deflameRange.copy(
                            endDate = pickedStr.coerceInRange(deflameRange.startDate, todayStr),
                            isCustom = true
                        )
                    }
                }
                activePickerTarget = null
            },
            onDismiss = { activePickerTarget = null }
        )
    }
}


