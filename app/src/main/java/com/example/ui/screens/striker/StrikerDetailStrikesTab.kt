package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Individual
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.PlusJakartaSans
import com.example.util.HapticHelper
import kotlin.math.roundToInt

@Composable
internal fun StrikerDetailStrikesTab(
    individual: Individual,
    personHistoricalByYear: List<Pair<Int, Int>>,
    firstStrikesCount: Int,
    routineStrikesCount: Int,
    historicalStrikesCount: Int,
    totalEventsCount: Int,
    pinnedLocationsCount: Int,
    palette: EditorialProfilePalette,
    editorialAccent: Color,
    editorialInk: Color,
    accentAmber: Color,
    accentRose: Color,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    context: Context,
    isHapticFeedbackEnabled: Boolean,
    onOpenHistoricalEditor: () -> Unit,
    onRequestHistoricalAdjust: (PendingHistoricalAdjust) -> Unit,
    onNavigateToStrikesLog: (Long) -> Unit
) {
    // 5A. Historical Strikes by Year (Executive Audit Ledger)
    val peakHistEntry = remember(personHistoricalByYear) {
        personHistoricalByYear.maxByOrNull { it.second }
    }
    val maxHistCount = (peakHistEntry?.second ?: 1).coerceAtLeast(1)
    val histSharePct = remember(historicalStrikesCount, individual.strikeCount) {
        if (individual.strikeCount > 0) {
            ((historicalStrikesCount * 100f) / individual.strikeCount).roundToInt().coerceIn(0, 100)
        } else 0
    }

    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("person_yearly_strikes_panel_${individual.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeaderRow(
                icon = Icons.Default.History,
                title = when {
                    isAr -> "الضربات التاريخية حسب السنة"
                    isFr -> "Strikes historiques par année"
                    else -> "Historical Strikes by Year"
                },
                accent = editorialAccent,
                actionLabel = when {
                    personHistoricalByYear.isEmpty() && isAr -> "إضافة سنة"
                    personHistoricalByYear.isEmpty() && isFr -> "Ajouter"
                    personHistoricalByYear.isEmpty() -> "Add Year"
                    isAr -> "إدارة"
                    isFr -> "Gérer"
                    else -> "Manage"
                },
                actionTestTag = "btn_edit_person_yearly_strikes_${individual.id}",
                isDarkTheme = isDarkTheme,
                onActionClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                    onOpenHistoricalEditor()
                }
            )

            if (personHistoricalByYear.isEmpty()) {
                EditorialInnerPanel(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.sagePillBg)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = editorialAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = when {
                                    isAr -> "لا توجد سنوات تاريخية مسجلة"
                                    isFr -> "Aucune année historique enregistrée"
                                    else -> "No historical years logged"
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkPrimary
                            )
                            Text(
                                text = when {
                                    isAr -> "أضف سنوات سابقة لمراجعة التوزيع السنوي وحساب النقاط التاريخية"
                                    isFr -> "Ajoutez des années antérieures pour suivre la répartition annuelle"
                                    else -> "Log prior years to review annual distribution and edit totals cleanly"
                                },
                                fontSize = 11.sp,
                                color = palette.inkMuted,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            } else {
                // 3-Column Analytics Summary Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoricalStatMiniTile(
                        label = when {
                            isAr -> "السنوات"
                            isFr -> "Années"
                            else -> "Years"
                        },
                        value = "${personHistoricalByYear.size}",
                        subValue = "${personHistoricalByYear.last().first}–${personHistoricalByYear.first().first}",
                        accent = editorialInk,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.weight(1f)
                    )
                    HistoricalStatMiniTile(
                        label = when {
                            isAr -> "الإجمالي التاريخي"
                            isFr -> "Total hist."
                            else -> "Historical"
                        },
                        value = "$historicalStrikesCount",
                        subValue = "$histSharePct%",
                        accent = editorialAccent,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.weight(1f)
                    )
                    HistoricalStatMiniTile(
                        label = when {
                            isAr -> "سنة الذروة"
                            isFr -> "Pic annuel"
                            else -> "Peak Year"
                        },
                        value = "${peakHistEntry?.first ?: "—"}",
                        subValue = peakHistEntry?.let { "${it.second}×" } ?: "",
                        accent = accentAmber,
                        isDarkTheme = isDarkTheme,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (personHistoricalByYear.size >= 2) {
                    HistoricalAnnualTrendChart(
                        yearlyData = personHistoricalByYear.sortedBy { it.first },
                        accentCyan = editorialAccent,
                        accentAmber = accentAmber,
                        isDarkTheme = isDarkTheme,
                        isAr = isAr
                    )
                }

                // Chronological Year-by-Year Breakdown Rows with Inline +/- Controls
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    personHistoricalByYear.forEach { (yr, cnt) ->
                        val isPeak = peakHistEntry?.first == yr && personHistoricalByYear.size > 1
                        val sharePct = if (historicalStrikesCount > 0) {
                            ((cnt * 100f) / historicalStrikesCount).roundToInt().coerceIn(0, 100)
                        } else 0
                        val yearPoints = ((cnt * individual.boost) * 10.0).roundToInt() / 10.0
                        HistoricalYearLedgerRow(
                            year = yr,
                            count = cnt,
                            maxCount = maxHistCount,
                            sharePct = sharePct,
                            pointsContribution = yearPoints,
                            isPeakYear = isPeak,
                            individualId = individual.id,
                            isDarkTheme = isDarkTheme,
                            isAr = isAr,
                            isFr = isFr,
                            accentCyan = editorialAccent,
                            accentEmerald = editorialAccent,
                            accentAmber = accentAmber,
                            accentRose = accentRose,
                            onIncrement = {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                onRequestHistoricalAdjust(
                                    PendingHistoricalAdjust(
                                        year = yr,
                                        currentCount = cnt,
                                        delta = 1
                                    )
                                )
                            },
                            onDecrement = {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                onRequestHistoricalAdjust(
                                    PendingHistoricalAdjust(
                                        year = yr,
                                        currentCount = cnt,
                                        delta = -1
                                    )
                                )
                            },
                            onOpenEditor = {
                                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                                onOpenHistoricalEditor()
                            }
                        )
                    }
                }
            }
        }
    }

    // 5B. Strikes Log & Events Navigation Button Card (Opens Dedicated Page)
    EditorialSectionCard(
        palette = palette,
        onClick = {
            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
            onNavigateToStrikesLog(individual.id)
        },
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("btn_open_strikes_log_${individual.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                    imageVector = Icons.Default.Whatshot,
                    contentDescription = null,
                    tint = accentAmber,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = when {
                        isAr -> "سجل السترايكات والتسجيلات"
                        isFr -> "Journal des strikes & activités"
                        else -> "Strikes Log & Events"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkPrimary
                )
                Text(
                    text = when {
                        isAr -> "أولى: $firstStrikesCount • روتيني: $routineStrikesCount • تاريخي: $historicalStrikesCount"
                        isFr -> "Premier: $firstStrikesCount • Routinier: $routineStrikesCount • Hist.: $historicalStrikesCount"
                        else -> "First: $firstStrikesCount • Routine: $routineStrikesCount • Historical: $historicalStrikesCount"
                    },
                    fontSize = 11.sp,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.softSurface)
                            .border(0.8.dp, palette.cardBorder, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = when {
                                isAr -> "$totalEventsCount تسجيل"
                                isFr -> "$totalEventsCount événements"
                                else -> "$totalEventsCount events"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.inkSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.sagePillBg)
                            .border(0.8.dp, palette.cardBorder, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = when {
                                isAr -> "$pinnedLocationsCount مواقع"
                                isFr -> "$pinnedLocationsCount lieux"
                                else -> "$pinnedLocationsCount pinned"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = editorialAccent
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.ctaBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = when {
                        isAr -> "فتح سجل السترايكات"
                        isFr -> "Ouvrir le journal"
                        else -> "Open Strikes Log"
                    },
                    tint = palette.ctaContent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
