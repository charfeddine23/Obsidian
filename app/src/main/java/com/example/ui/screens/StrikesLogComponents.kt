package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.StrikeEvent
import com.example.data.repository.IndividualRepository
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import java.util.Locale

@Composable
internal fun StrikesLogKpiTile(
    label: String,
    value: String,
    accent: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.softSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = PlusJakartaSans,
            color = accent,
            maxLines = 1
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = PlusJakartaSans,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun StrikesLogEventCard(
    event: StrikeEvent,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    accentCyan: Color,
    accentAmber: Color,
    accentEmerald: Color,
    accentRose: Color,
    routineMagenta: Color,
    onEditLocation: () -> Unit,
    onDeleteEvent: () -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isHistorical = IndividualRepository.isHistoricalStrikeType(event.strikeType)
    val catColor = when {
        event.isFirstStrike -> accentAmber
        isHistorical -> accentEmerald
        else -> palette.sagePillText
    }
    val catLabel = when {
        event.isFirstStrike -> "First Strike"
        isHistorical -> when {
            isAr -> "تاريخي"
            isFr -> "Historique"
            else -> "Historical"
        }
        else -> when {
            isAr -> "روتيني"
            isFr -> "Routinier"
            else -> "Routine"
        }
    }
    val locText = if (event.hasLocation) {
        event.placeName.ifBlank {
            String.format(Locale.US, "%.4f, %.4f", event.lat, event.lng)
        }
    } else when {
        isAr -> "إضافة موقع"
        isFr -> "Ajouter un lieu"
        else -> "Add Location"
    }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("person_strike_event_row_${event.id}"),
        shape = RoundedCornerShape(22.dp),
        darkTheme = isDarkTheme
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    EditorialPillBadge(
                        text = catLabel,
                        palette = palette,
                        dotColor = catColor
                    )
                    Text(
                        text = "+${event.count}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (event.time.isNotBlank()) "${event.date} • ${event.time}" else event.date,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onDeleteEvent,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_delete_strike_event_${event.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.delete),
                        tint = accentRose.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (event.notes.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Notes,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(14.dp)
                    )
                    Text(
                        text = event.notes,
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        lineHeight = 16.sp
                    )
                }
            }

            if (event.hasLocation && event.lat != null && event.lng != null) {
                Text(
                    text = String.format(Locale.US, "%.5f, %.5f", event.lat, event.lng),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkMuted
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "BOOST: ${event.performanceValue}",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(palette.sagePillBg)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                        .clickable(onClick = onEditLocation)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("btn_edit_person_strike_loc_${event.id}")
                ) {
                    Icon(
                        imageVector = if (event.hasLocation) Icons.Default.LocationOn else Icons.Default.AddLocationAlt,
                        contentDescription = null,
                        tint = if (event.hasLocation) catColor else palette.sagePillText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = locText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = PlusJakartaSans,
                        color = palette.sagePillText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 175.dp)
                    )
                    if (event.hasLocation) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = when {
                                isAr -> "تعديل الموقع"
                                isFr -> "Modifier le lieu"
                                else -> "Edit Location"
                            },
                            tint = catColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
