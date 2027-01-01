package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayPurple
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import java.util.Locale
import com.example.ui.theme.DayRose

@Composable
fun StrikeLogItem(
    event: StrikeEvent,
    onDeleteClick: (() -> Unit)? = null,
    onEditLocation: (() -> Unit)? = null,
    darkTheme: Boolean = LocalAppDarkTheme.current,
    isAr: Boolean = true,
    forceOpaque: Boolean = false
) {
    val palette = rememberEditorialProfilePalette(darkTheme)
    val isHistorical = !event.isFirstStrike && IndividualRepository.isHistoricalStrikeType(event.strikeType)
    val firstAmber = palette.amberAccent
    val histEmerald = palette.verifiedEmerald
    val routineMagenta = Color(0xFFD946EF)
    val boltColor = when {
        event.isFirstStrike -> firstAmber
        isHistorical -> histEmerald
        darkTheme -> routineMagenta
        else -> DayPurple
    }
    val boltBg = boltColor.copy(alpha = if (darkTheme) 0.16f else 0.11f)
    val cardBorder = when {
        event.isFirstStrike -> firstAmber.copy(alpha = 0.42f)
        isHistorical -> histEmerald.copy(alpha = 0.38f)
        else -> palette.cardBorder
    }
    val yearColor = palette.amberAccent
    val countColor = palette.verifiedEmerald
    val countBg = countColor.copy(alpha = if (darkTheme) 0.16f else 0.11f)
    val locCyan = if (darkTheme) NeonCyan else DayCyan

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color(0x12000000),
                spotColor = Color(0x16000000)
            )
            .clip(RoundedCornerShape(20.dp))
            .background(palette.cardBackground)
            .border(1.dp, cardBorder, RoundedCornerShape(20.dp))
            .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 8.dp)
            .testTag("recent_strike_item_${event.id}")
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
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(boltBg)
                        .border(1.dp, boltColor.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = boltColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = event.individualName,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlayfairDisplay,
                            fontSize = 14.5.sp,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        EditorialPillBadge(
                            text = when {
                                event.isFirstStrike -> "First"
                                isHistorical -> if (isAr) "تاريخي" else "Historical"
                                isAr -> "روتيني"
                                else -> "Routine"
                            },
                            palette = palette,
                            backgroundColor = boltColor.copy(alpha = 0.13f),
                            textColor = boltColor,
                            borderColor = boltColor.copy(alpha = 0.35f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${event.date} • ${event.time}",
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "[${event.year}]",
                            fontSize = 10.5.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            color = yearColor
                        )
                    }
                    if (onEditLocation != null || event.hasLocation) {
                        val locLabel = if (event.hasLocation) {
                            event.placeName.ifBlank {
                                String.format(Locale.US, "%.4f, %.4f", event.lat, event.lng)
                            }
                        } else if (isAr) {
                            "تحديد الموقع"
                        } else {
                            "Pin Location"
                        }
                        Box(
                            modifier = Modifier
                                .then(
                                    if (onEditLocation != null) {
                                        Modifier
                                            .heightIn(min = 48.dp)
                                            .minimumInteractiveComponentSize()
                                            .clickable(onClick = onEditLocation)
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("strike_event_loc_btn_${event.id}"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (event.hasLocation) palette.sagePillBg else palette.softSurface)
                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = if (event.hasLocation) Icons.Default.LocationOn else Icons.Default.AddLocationAlt,
                                    contentDescription = null,
                                    tint = if (event.hasLocation) palette.verifiedEmerald else locCyan,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = locLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = PlusJakartaSans,
                                    color = if (event.hasLocation) palette.sagePillText else locCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(countBg)
                        .border(1.dp, countColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "+${event.count}",
                        fontSize = 12.5.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Black,
                        color = countColor
                    )
                }

                if (onDeleteClick != null) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_strike_btn_${event.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.delete),
                            tint = palette.crimsonAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableStrikeLogItem(
    event: StrikeEvent,
    onRequestDelete: (StrikeEvent) -> Unit,
    onEditLocation: ((StrikeEvent) -> Unit)? = null,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = LocalAppDarkTheme.current,
    isAr: Boolean = true,
    forceOpaque: Boolean = false
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { dismissValue ->
            if (dismissValue == SwipeToDismissBoxValue.EndToStart || dismissValue == SwipeToDismissBoxValue.StartToEnd) {
                // Keep card settled until biometric fingerprint confirmation succeeds
                onRequestDelete(event)
                false
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
        backgroundContent = {
            val direction = dismissState.dismissDirection
            if (direction == SwipeToDismissBoxValue.StartToEnd || direction == SwipeToDismissBoxValue.EndToStart) {
                val alignment = if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(DayRose)
                        .padding(horizontal = 20.dp),
                    contentAlignment = alignment
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = stringResource(R.string.delete),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.delete),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    ) {
        StrikeLogItem(
            event = event,
            onDeleteClick = { onRequestDelete(event) },
            onEditLocation = onEditLocation?.let { cb -> { cb(event) } },
            darkTheme = darkTheme,
            isAr = isAr,
            forceOpaque = forceOpaque
        )
    }
}
