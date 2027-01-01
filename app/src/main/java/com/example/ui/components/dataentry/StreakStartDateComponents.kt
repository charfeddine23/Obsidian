package com.example.ui.components

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.flame.DateRangeConfig
import com.example.data.flame.FlameRecalculationResult
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal enum class PickerTarget {
    GLOBAL_END,
    INACTIVITY_END,
    STRIKES_END,
    GIRL_START,
    GIRL_END,
    DEFLAME_START,
    DEFLAME_END
}

@Composable
internal fun StreakPerElementDateCardsSection(
    previewResult: FlameRecalculationResult,
    globalStartDate: String,
    globalEndDate: String,
    todayStr: String,
    defaultGirlStart: String,
    defaultDeflameStart: String,
    inactivityRange: DateRangeConfig,
    strikesRange: DateRangeConfig,
    girlRange: DateRangeConfig,
    deflameRange: DateRangeConfig,
    girlPerMonthInput: String,
    deflamePerMonthInput: String,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    accentAmber: Color,
    accentRose: Color,
    girlAccent: Color,
    deflameAccent: Color,
    mainTextColor: Color,
    mutedTextColor: Color,
    palette: EditorialProfilePalette,
    focusManager: FocusManager,
    onInactivityRangeChange: (DateRangeConfig) -> Unit,
    onStrikesRangeChange: (DateRangeConfig) -> Unit,
    onGirlRangeChange: (DateRangeConfig) -> Unit,
    onDeflameRangeChange: (DateRangeConfig) -> Unit,
    onGirlPerMonthChange: (String) -> Unit,
    onDeflamePerMonthChange: (String) -> Unit,
    onOpenPicker: (PickerTarget) -> Unit
) {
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
            onInactivityRangeChange(
                if (enabled) {
                    DateRangeConfig(
                        startDate = globalStartDate,
                        endDate = inactivityRange.endDate.ifBlank { globalEndDate }.coerceInRange(globalStartDate, todayStr),
                        isCustom = true
                    )
                } else {
                    inactivityRange.copy(startDate = globalStartDate, isCustom = false)
                }
            )
        },
        onPickStart = {},
        onPickEnd = { onOpenPicker(PickerTarget.INACTIVITY_END) }
    )

    Spacer(modifier = Modifier.height(8.dp))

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
            onStrikesRangeChange(
                if (enabled) {
                    DateRangeConfig(
                        startDate = globalStartDate,
                        endDate = strikesRange.endDate.ifBlank { globalEndDate }.coerceInRange(globalStartDate, todayStr),
                        isCustom = true
                    )
                } else {
                    strikesRange.copy(startDate = globalStartDate, isCustom = false)
                }
            )
        },
        onPickStart = {},
        onPickEnd = { onOpenPicker(PickerTarget.STRIKES_END) }
    )

    Spacer(modifier = Modifier.height(8.dp))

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
            onGirlRangeChange(
                if (enabled) {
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
            )
        },
        onPickStart = { onOpenPicker(PickerTarget.GIRL_START) },
        onPickEnd = { onOpenPicker(PickerTarget.GIRL_END) },
        extraContent = {
            OutlinedTextField(
                value = girlPerMonthInput,
                onValueChange = { raw ->
                    onGirlPerMonthChange(raw.filter { it.isDigit() }.take(4))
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
            onDeflameRangeChange(
                if (enabled) {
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
            )
        },
        onPickStart = { onOpenPicker(PickerTarget.DEFLAME_START) },
        onPickEnd = { onOpenPicker(PickerTarget.DEFLAME_END) },
        extraContent = {
            OutlinedTextField(
                value = deflamePerMonthInput,
                onValueChange = { raw ->
                    onDeflamePerMonthChange(raw.filter { it.isDigit() }.take(4))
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
}

@Composable
internal fun CalendarDateButton(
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
internal fun PerElementDateCard(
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
internal fun PreviewLineRow(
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

internal fun localTodayString(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

internal fun daysBetweenStrings(fromStr: String, toStr: String): Int {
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

internal fun dateStringToUtcMidnightMillis(dateStr: String): Long? {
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

internal fun utcMidnightMillisToDateString(utcMillis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(utcMillis))
}

internal fun todayUtcMidnightMillis(): Long {
    return dateStringToUtcMidnightMillis(localTodayString()) ?: System.currentTimeMillis()
}

internal fun String.coerceMax(maxDateStr: String): String {
    return if (this.isBlank() || this > maxDateStr) maxDateStr else this
}

internal fun String.coerceInRange(minDateStr: String, maxDateStr: String): String {
    if (this.isBlank()) return maxDateStr
    return when {
        this < minDateStr -> minDateStr
        this > maxDateStr -> maxDateStr
        else -> this
    }
}
