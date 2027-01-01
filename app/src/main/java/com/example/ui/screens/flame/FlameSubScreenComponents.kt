package com.example.ui.screens

import android.view.SoundEffectConstants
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.flame.FlameLogEntry
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.util.HapticHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun FlameSubScreenBackButton(
    currentLang: String,
    accentColor: Color,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    testTag: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(palette.cardBackground)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
            .clickable {
                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                view.playSoundEffect(SoundEffectConstants.CLICK)
                onNavigateBack()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = when {
                isAr -> "رجوع"
                isFr -> "Retour"
                else -> "Back"
            },
            tint = palette.inkPrimary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = when {
                isAr -> "الشعلة"
                isFr -> "Flamme"
                else -> "Flame"
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlusJakartaSans,
            color = palette.inkPrimary
        )
    }
}

/**
 * Liquid Glass audit card for each recorded Flame event
 */
@Composable
internal fun FlameAuditLogItemCard(
    entry: FlameLogEntry,
    currentLang: String = "ar",
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val isAr = currentLang == "ar"
    val timeFormat = remember { SimpleDateFormat("yyyy-MM-dd • HH:mm:ss", Locale.US) }
    val timeStr = remember(entry.timestamp) { timeFormat.format(Date(entry.timestamp)) }

    val cyanAccent = if (isDarkTheme) NeonCyan else DayCyan
    val emeraldAccent = if (isDarkTheme) NeonEmerald else DayEmerald
    val roseAccent = if (isDarkTheme) NeonRose else DayRose
    val amberAccent = if (isDarkTheme) NeonAmber else DayOrange
    val purpleAccent = if (isDarkTheme) Color(0xFFA855F7) else DayPurple

    val icon: ImageVector
    val iconColor: Color
    val iconBgColor: Color

    when (entry.reason) {
        "INACTIVITY" -> {
            icon = Icons.Default.Schedule
            iconColor = cyanAccent
            iconBgColor = cyanAccent.copy(alpha = 0.16f)
        }
        "STREAK_SHIELD" -> {
            icon = Icons.Default.Shield
            iconColor = emeraldAccent
            iconBgColor = emeraldAccent.copy(alpha = 0.16f)
        }
        "CONTACT_CALL" -> {
            icon = Icons.Default.Call
            iconColor = emeraldAccent
            iconBgColor = emeraldAccent.copy(alpha = 0.16f)
        }
        "STRIKE_DEDUCTION" -> {
            icon = Icons.Default.LocalFireDepartment
            iconColor = roseAccent
            iconBgColor = roseAccent.copy(alpha = 0.16f)
        }
        "RETROACTIVE" -> {
            icon = Icons.Default.Shield
            iconColor = purpleAccent
            iconBgColor = purpleAccent.copy(alpha = 0.16f)
        }
        "DEFLAME" -> {
            icon = Icons.Default.AcUnit
            iconColor = cyanAccent
            iconBgColor = cyanAccent.copy(alpha = 0.16f)
        }
        "GIRL" -> {
            icon = Icons.Default.Favorite
            iconColor = roseAccent
            iconBgColor = roseAccent.copy(alpha = 0.16f)
        }
        "STRIKE_DELETED_REFUND", "STRIKE_RESTORED_UNDO" -> {
            icon = Icons.AutoMirrored.Filled.Undo
            iconColor = amberAccent
            iconBgColor = amberAccent.copy(alpha = 0.16f)
        }
        "DOUBLE_STRIKE" -> {
            icon = Icons.Default.Bolt
            iconColor = amberAccent
            iconBgColor = amberAccent.copy(alpha = 0.16f)
        }
        "MULTI_STRIKE_COMBO" -> {
            icon = Icons.Default.LocalFireDepartment
            iconColor = if (isDarkTheme) Color(0xFFF472B6) else Color(0xFFBE185D)
            iconBgColor = (if (isDarkTheme) Color(0xFFEC4899) else Color(0xFFBE185D)).copy(alpha = 0.16f)
        }
        "EXTREME_OVERLOAD" -> {
            icon = Icons.Default.Warning
            iconColor = roseAccent
            iconBgColor = roseAccent.copy(alpha = 0.16f)
        }
        else -> {
            icon = Icons.Default.Tune
            iconColor = cyanAccent
            iconBgColor = cyanAccent.copy(alpha = 0.16f)
        }
    }

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isPositive = entry.change > 0
    val isZero = entry.change == 0.0
    val deltaColor = if (isPositive) amberAccent else if (entry.change < 0) cyanAccent else purpleAccent
    val deltaSign = if (isPositive) "+" else ""

    EditorialSectionCard(
        palette = palette,
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = 14.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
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
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(iconBgColor)
                            .border(1.dp, iconColor.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = entry.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            color = palette.inkPrimary
                        )
                        Text(
                            text = timeStr,
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
                        )
                    }
                }

                EditorialPillBadge(
                    text = if (isZero) {
                        if (isAr) "0.0 محمي" else "0.0 PROTECTED"
                    } else {
                        if (isAr) "$deltaSign${String.format(Locale.US, "%.1f", entry.change)} نقطة"
                        else "$deltaSign${String.format(Locale.US, "%.1f", entry.change)} PTS"
                    },
                    palette = palette,
                    backgroundColor = deltaColor.copy(alpha = if (isDarkTheme) 0.16f else 0.11f),
                    textColor = deltaColor,
                    borderColor = deltaColor.copy(alpha = 0.35f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (entry.details.isNotBlank()) {
                    Text(
                        text = entry.details,
                        fontSize = 11.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                EditorialPillBadge(
                    text = if (isAr) {
                        "الإجمالي: ${String.format(Locale.US, "%.1f", entry.resultingScore)} نقطة"
                    } else {
                        "Total: ${String.format(Locale.US, "%.1f", entry.resultingScore)} pts"
                    },
                    palette = palette
                )
            }
        }
    }
}
