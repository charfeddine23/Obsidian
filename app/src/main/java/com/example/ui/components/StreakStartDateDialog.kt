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

private enum class PickerTarget {
    GLOBAL_END,
    INACTIVITY_END,
    STRIKES_END,
    GIRL_START,
    GIRL_END,
    DEFLAME_START,
    DEFLAME_END
}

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

                    // ELEMENT 1: INACTIVITY / STREAK DAYS (+3 PTS / DAY)
                    PerElementDateCard(
                        title = when {
                            isAr -> "أيام السلسلة (+3 نقاط/يوم)"
                            isFr -> "Jours d'inactivité (+3 pts/j)"
                            else -> "Streak Days (+3 PTS/day)"
                        },
                        subtitle = "${previewResult.daysElapsed} " + (if (isAr) "يوم" else if (isFr) "jours" else "days") +
                            " • +${previewResult.inactivityPointsAdded.toInt()} " + (if (isAr) "نقطة" else "PTS"),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        accentColor = accentAmber,
                        isDarkTheme = isDarkTheme,
                        range = inactivityRange,
                        globalStartDate = globalStartDate,
                        globalEndDate = globalEndDate,
                        isAr = isAr,
                        isFr = isFr,
                        toggleTestTag = "toggle_custom_inactivity",
                        startBtnTestTag = "btn_pick_inactivity_start",
                        endBtnTestTag = "btn_pick_inactivity_end",
                        isStartLocked = true,
                        startLockedBadgeText = when {
                            isAr -> "ثابت"
                            isFr -> "Fixe"
                            else -> "Locked"
                        },
                        onToggleCustom = { enabled ->
                            inactivityRange = if (enabled) {
                                DateRangeConfig(
                                    startDate = globalStartDate,
                                    endDate = inactivityRange.endDate.ifBlank { globalEndDate }.coerceInRange(globalStartDate, todayStr),
                                    isCustom = true
                                )
                            } else {
                                inactivityRange.copy(startDate = globalStartDate, isCustom = false)
                            }
                        },
                        onPickStart = {},
                        onPickEnd = { activePickerTarget = PickerTarget.INACTIVITY_END }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // ELEMENT 2: DETECTED STRIKES
                    PerElementDateCard(
                        title = when {
                            isAr -> "الضربات المسجلة (Strikes)"
                            isFr -> "Strikes détectés"
                            else -> "Recorded Strikes"
                        },
                        subtitle = "${previewResult.totalStrikesCount} " +
                            (if (isAr) "سترايك" else "strikes") +
                            " • -${String.format(Locale.US, "%.1f", previewResult.totalDeductions)} " +
                            (if (isAr) "نقطة" else "PTS"),
                        icon = Icons.Default.Bolt,
                        accentColor = accentRose,
                        isDarkTheme = isDarkTheme,
                        range = strikesRange,
                        globalStartDate = globalStartDate,
                        globalEndDate = globalEndDate,
                        isAr = isAr,
                        isFr = isFr,
                        toggleTestTag = "toggle_custom_strikes",
                        startBtnTestTag = "btn_pick_strikes_start",
                        endBtnTestTag = "btn_pick_strikes_end",
                        isStartLocked = true,
                        startLockedBadgeText = when {
                            isAr -> "ثابت"
                            isFr -> "Fixe"
                            else -> "Locked"
                        },
                        onToggleCustom = { enabled ->
                            strikesRange = if (enabled) {
                                DateRangeConfig(
                                    startDate = globalStartDate,
                                    endDate = strikesRange.endDate.ifBlank { globalEndDate }.coerceInRange(globalStartDate, todayStr),
                                    isCustom = true
                                )
                            } else {
                                strikesRange.copy(startDate = globalStartDate, isCustom = false)
                            }
                        },
                        onPickStart = {},
                        onPickEnd = { activePickerTarget = PickerTarget.STRIKES_END }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // ELEMENT 3: GIRL BUTTON PRESSES + PER-ELEMENT DATES
                    PerElementDateCard(
                        title = when {
                            isAr -> "مرات الضغط على زر Girl"
                            isFr -> "Appuis bouton Girl"
                            else -> "Girl Button Presses"
                        },
                        subtitle = "${previewResult.girlPressesCount} " +
                            (if (isAr) "مرة" else if (isFr) "fois" else "presses") +
                            " • ${previewResult.girlDaysElapsed} " +
                            (if (isAr) "يوم" else if (isFr) "j" else "d") +
                            " • -${String.format(Locale.US, "%.1f", previewResult.girlPointsDeducted)} " +
                            (if (isAr) "نقطة" else "PTS"),
                        icon = Icons.Default.Favorite,
                        accentColor = girlAccent,
                        isDarkTheme = isDarkTheme,
                        range = girlRange,
                        globalStartDate = globalStartDate,
                        globalEndDate = globalEndDate,
                        isAr = isAr,
                        isFr = isFr,
                        toggleTestTag = "toggle_custom_girl",
                        startBtnTestTag = "btn_pick_girl_start",
                        endBtnTestTag = "btn_pick_girl_end",
                        onToggleCustom = { enabled ->
                            girlRange = if (enabled) {
                                val nextStart = girlRange.startDate
                                    .takeIf { it.isNotBlank() && it != globalStartDate }
                                    ?: defaultGirlStart
                                val nextEnd = girlRange.endDate
                                    .ifBlank { globalEndDate }
                                    .coerceInRange(nextStart, todayStr)
                                DateRangeConfig(
                                    startDate = nextStart.coerceMax(todayStr),
                                    endDate = nextEnd,
                                    isCustom = true
                                )
                            } else {
                                girlRange.copy(isCustom = false)
                            }
                        },
                        onPickStart = { activePickerTarget = PickerTarget.GIRL_START },
                        onPickEnd = { activePickerTarget = PickerTarget.GIRL_END },
                        extraContent = {
                            OutlinedTextField(
                                value = girlPerMonthInput,
                                onValueChange = { raw ->
                                    girlPerMonthInput = raw.filter { it.isDigit() }.take(4)
                                },
                                label = {
                                    Text(
                                        text = when {
                                            isAr -> "عدد مرات الضغط على Girl في الشهر"
                                            isFr -> "Appuis Girl par mois"
                                            else -> "Girl presses per month"
                                        },
                                        color = girlAccent.copy(alpha = 0.9f),
                                        fontSize = 11.5.sp
                                    )
                                },
                                placeholder = { Text("0", color = mutedTextColor.copy(alpha = 0.6f)) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = mainTextColor,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlusJakartaSans
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("girl_per_month_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.inkPrimary,
                                    unfocusedBorderColor = palette.cardBorder,
                                    focusedContainerColor = palette.cardBackground,
                                    unfocusedContainerColor = palette.cardBackground,
                                    cursorColor = palette.inkPrimary
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next
                                )
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // ELEMENT 4: DEFLAME BUTTON PRESSES + PER-ELEMENT DATES
                    PerElementDateCard(
                        title = when {
                            isAr -> "مرات الضغط على زر Deflame"
                            isFr -> "Appuis bouton Deflame"
                            else -> "Deflame Button Presses"
                        },
                        subtitle = "${previewResult.deflamePressesCount} " +
                            (if (isAr) "مرة خلال" else if (isFr) "fois sur" else "presses over") +
                            " ${previewResult.deflameDaysElapsed} " +
                            (if (isAr) "يوم" else if (isFr) "j" else "d"),
                        icon = Icons.Default.AcUnit,
                        accentColor = deflameAccent,
                        isDarkTheme = isDarkTheme,
                        range = deflameRange,
                        globalStartDate = globalStartDate,
                        globalEndDate = globalEndDate,
                        isAr = isAr,
                        isFr = isFr,
                        toggleTestTag = "toggle_custom_deflame",
                        startBtnTestTag = "btn_pick_deflame_start",
                        endBtnTestTag = "btn_pick_deflame_end",
                        onToggleCustom = { enabled ->
                            deflameRange = if (enabled) {
                                val nextStart = deflameRange.startDate
                                    .takeIf { it.isNotBlank() && it != globalStartDate }
                                    ?: defaultDeflameStart
                                val nextEnd = deflameRange.endDate
                                    .ifBlank { globalEndDate }
                                    .coerceInRange(nextStart, todayStr)
                                DateRangeConfig(
                                    startDate = nextStart.coerceMax(todayStr),
                                    endDate = nextEnd,
                                    isCustom = true
                                )
                            } else {
                                deflameRange.copy(isCustom = false)
                            }
                        },
                        onPickStart = { activePickerTarget = PickerTarget.DEFLAME_START },
                        onPickEnd = { activePickerTarget = PickerTarget.DEFLAME_END },
                        extraContent = {
                            OutlinedTextField(
                                value = deflamePerMonthInput,
                                onValueChange = { raw ->
                                    deflamePerMonthInput = raw.filter { it.isDigit() }.take(4)
                                },
                                label = {
                                    Text(
                                        text = when {
                                            isAr -> "عدد مرات الضغط على Deflame في الشهر"
                                            isFr -> "Appuis Deflame par mois"
                                            else -> "Deflame presses per month"
                                        },
                                        color = deflameAccent.copy(alpha = 0.9f),
                                        fontSize = 11.5.sp
                                    )
                                },
                                placeholder = { Text("0", color = mutedTextColor.copy(alpha = 0.6f)) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = mainTextColor,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlusJakartaSans
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("deflame_per_month_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.inkPrimary,
                                    unfocusedBorderColor = palette.cardBorder,
                                    focusedContainerColor = palette.cardBackground,
                                    unfocusedContainerColor = palette.cardBackground,
                                    cursorColor = palette.inkPrimary
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { focusManager.clearFocus() }
                                )
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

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
            onDismissRequest = { activePickerTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedMillis = datePickerState.selectedDateMillis ?: initialUtcMillis
                        val pickedStr = utcMidnightMillisToDateString(pickedMillis).coerceMax(todayStr)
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
                TextButton(onClick = { activePickerTarget = null }) {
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
}

@Composable
private fun CalendarDateButton(
    label: String,
    dateStr: String,
    accentColor: Color,
    isDarkTheme: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLocked: Boolean = false,
    lockedBadgeText: String? = null
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val effectiveAccent = if (isLocked) palette.inkMuted else accentColor
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .minimumInteractiveComponentSize()
            .semantics(mergeDescendants = true) {}
            .clip(RoundedCornerShape(14.dp))
            .background(palette.cardBackground)
            .border(
                width = 1.dp,
                color = if (isLocked) palette.cardBorder else effectiveAccent.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp)
            )
            .then(if (isLocked) Modifier else Modifier.clickable(onClick = onClick))
            .padding(horizontal = 10.dp, vertical = 9.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (isLocked) palette.softSurface else palette.sagePillBg)
                .border(1.dp, palette.cardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.CalendarMonth,
                contentDescription = label,
                tint = effectiveAccent,
                modifier = Modifier.size(15.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = palette.inkMuted,
                    fontFamily = PlusJakartaSans,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isLocked && !lockedBadgeText.isNullOrBlank()) {
                    Text(
                        text = lockedBadgeText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.sagePillText,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = dateStr,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = PlusJakartaSans,
                color = palette.inkPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PerElementDateCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    isDarkTheme: Boolean,
    range: DateRangeConfig,
    globalStartDate: String,
    globalEndDate: String,
    isAr: Boolean,
    isFr: Boolean,
    toggleTestTag: String,
    startBtnTestTag: String,
    endBtnTestTag: String,
    onToggleCustom: (Boolean) -> Unit,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
    isStartLocked: Boolean = false,
    startLockedBadgeText: String? = null,
    extraContent: (@Composable () -> Unit)? = null
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val activeStart = if (range.isCustom) range.startDate else globalStartDate
    val activeEnd = if (range.isCustom) range.endDate else globalEndDate
    val cardBg = palette.softSurface
    val defaultBorder = palette.cardBorder
    val titleColor = palette.inkPrimary
    val mutedColor = palette.inkMuted

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(
                width = 1.dp,
                color = if (range.isCustom) accentColor.copy(alpha = 0.55f) else defaultBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.sagePillBg)
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            fontSize = 10.5.sp,
                            color = accentColor,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = when {
                            isAr -> "تخصيص"
                            isFr -> "Perso"
                            else -> "Custom"
                        },
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (range.isCustom) accentColor else mutedColor
                    )
                    Switch(
                        checked = range.isCustom,
                        onCheckedChange = onToggleCustom,
                        modifier = Modifier.testTag(toggleTestTag),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.verifiedEmerald,
                            uncheckedThumbColor = mutedColor,
                            uncheckedTrackColor = palette.cardBackground,
                            uncheckedBorderColor = palette.cardBorder
                        )
                    )
                }
            }

            if (extraContent != null) {
                extraContent()
            }

            if (!range.isCustom) {
                Text(
                    text = when {
                        isAr -> "يتبع الفترة الرئيسية: $activeStart ← $activeEnd"
                        isFr -> "Suit la période principale : $activeStart → $activeEnd"
                        else -> "Using main range: $activeStart → $activeEnd"
                    },
                    fontSize = 10.5.sp,
                    color = mutedColor
                )
            }

            AnimatedVisibility(visible = range.isCustom) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalendarDateButton(
                        label = when {
                            isAr -> "من (التقويم)"
                            isFr -> "Début"
                            else -> "From"
                        },
                        dateStr = range.startDate,
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        testTag = startBtnTestTag,
                        onClick = onPickStart,
                        isLocked = isStartLocked,
                        lockedBadgeText = startLockedBadgeText,
                        modifier = Modifier.weight(1f)
                    )
                    CalendarDateButton(
                        label = when {
                            isAr -> "إلى (التقويم)"
                            isFr -> "Fin"
                            else -> "To"
                        },
                        dateStr = range.endDate,
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        testTag = endBtnTestTag,
                        onClick = onPickEnd,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewLineRow(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    isDarkTheme: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                color = if (isDarkTheme) Color.White.copy(alpha = 0.88f) else Color(0xFF334155),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

private fun localTodayString(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

private fun daysBetweenStrings(fromStr: String, toStr: String): Int {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val from = sdf.parse(fromStr) ?: return 0
        val to = sdf.parse(toStr) ?: return 0
        kotlin.math.round((to.time - from.time) / (24.0 * 3600.0 * 1000.0)).toInt().coerceAtLeast(0)
    } catch (e: Exception) {
        Log.w("StreakStartDateDialog", "Failed to compute days between dates", e)
        0
    }
}

private fun dateStringToUtcMidnightMillis(dateStr: String): Long? {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        sdf.parse(dateStr.trim())?.time
    } catch (e: Exception) {
        Log.w("StreakStartDateDialog", "Failed to parse UTC date string", e)
        null
    }
}

private fun utcMidnightMillisToDateString(utcMillis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(utcMillis))
}

private fun todayUtcMidnightMillis(): Long {
    return dateStringToUtcMidnightMillis(localTodayString()) ?: System.currentTimeMillis()
}

private fun String.coerceMax(maxDateStr: String): String {
    return if (this.isBlank() || this > maxDateStr) maxDateStr else this
}

private fun String.coerceInRange(minDateStr: String, maxDateStr: String): String {
    if (this.isBlank()) return maxDateStr
    return when {
        this < minDateStr -> minDateStr
        this > maxDateStr -> maxDateStr
        else -> this
    }
}
