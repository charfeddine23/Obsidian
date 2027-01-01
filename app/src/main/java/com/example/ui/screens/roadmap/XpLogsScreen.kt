package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.shape.CircleShape
import com.example.data.roadmap.XpHistoryEntry
import com.example.data.roadmap.XpSourceCategory
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun XpLogsContent(
    viewModel: IndividualViewModel,
    topHeaderClearanceDp: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    val context = LocalContext.current
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val xpHistory by viewModel.xpHistory.collectAsStateWithLifecycle()
    val totalXp by viewModel.totalXp.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf<XpSourceCategory?>(null) }

    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

    val filteredLogs = remember(xpHistory, selectedCategory) {
        if (selectedCategory == null) {
            xpHistory
        } else {
            xpHistory.filter { it.category == selectedCategory }
        }
    }

    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val cyanTone = palette.sagePillText
    val emeraldTone = palette.verifiedEmerald
    val descColor = palette.inkSecondary

    val scaffoldPadding = LocalScaffoldContentPadding.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("xp_logs_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 14.dp,
                    end = 14.dp,
                    top = topHeaderClearanceDp
                )
        ) {

            // 2. SUMMARY COUNTERS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                XpLogSummaryCard(
                    value = nf.format(totalXp.coerceAtLeast(0L)),
                    label = when {
                        isAr -> "إجمالي XP المكتسب"
                        isFr -> "Total XP gagné"
                        else -> "Total XP Earned"
                    },
                    accentColor = emeraldTone,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("xp_logs_stat_total")
                )
                XpLogSummaryCard(
                    value = "${xpHistory.size}",
                    label = when {
                        isAr -> "عدد عمليات التحصل"
                        isFr -> "Événements XP"
                        else -> "XP Events Logged"
                    },
                    accentColor = cyanTone,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("xp_logs_stat_count")
                )
            }

            // 3. CATEGORY FILTER CHIPS
            val filters = listOf(
                null to (if (isAr) "الكل" else if (isFr) "Tout" else "All"),
                XpSourceCategory.TASK to (if (isAr) "المهام" else if (isFr) "Missions" else "Tasks"),
                XpSourceCategory.STRIKE to (if (isAr) "السترايك" else "Strikes"),
                XpSourceCategory.PERSON to (if (isAr) "الأفراد" else if (isFr) "Individus" else "People"),
                XpSourceCategory.DEFLAME to "Deflame",
                XpSourceCategory.GIRL to "Girl",
                XpSourceCategory.SKIP_KEY to (if (isAr) "مفاتيح التخطي" else if (isFr) "Clés" else "Skip Keys"),
                XpSourceCategory.RETROACTIVE to (if (isAr) "المزامنة" else if (isFr) "Synchro" else "Sync")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                filters.forEach { (cat, label) ->
                    val isSelected = selectedCategory == cat
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) palette.ctaBackground else palette.cardBackground)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) palette.ctaBackground else palette.cardBorder,
                                shape = RoundedCornerShape(50)
                            )
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                selectedCategory = cat
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontFamily = PlusJakartaSans,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) palette.ctaContent else descColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // 4. XP LOG LIST
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (filteredLogs.isEmpty()) {
                    EditorialSectionCard(
                        palette = palette,
                        cornerRadius = 22.dp,
                        contentPadding = 28.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = descColor,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = when {
                                    isAr -> "لا توجد عمليات XP مسجلة هنا بعد. سيظهر كل XP تحصلت عليه مع سببه هنا."
                                    isFr -> "Aucun journal XP enregistré ici pour l'instant."
                                    else -> "No XP gains logged here yet. Every XP earned and its reason will appear here."
                                },
                                fontSize = 13.5.sp,
                                fontFamily = PlayfairDisplay,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("xp_logs_list"),
                        contentPadding = PaddingValues(
                            top = 2.dp,
                            bottom = scaffoldPadding.calculateBottomPadding() + 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredLogs, key = { it.id }) { entry ->
                            XpLogDetailCard(
                                entry = entry,
                                formattedTime = dateFmt.format(Date(entry.timestamp)),
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun XpLogSummaryCard(
    value: String,
    label: String,
    accentColor: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    EditorialSectionCard(
        palette = palette,
        cornerRadius = 20.dp,
        contentPadding = 14.dp,
        modifier = modifier
    ) {
        Text(
            text = value,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = PlayfairDisplay,
            color = accentColor
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.SemiBold,
            color = palette.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun XpLogDetailCard(
    entry: XpHistoryEntry,
    formattedTime: String,
    currentLang: String,
    isDarkTheme: Boolean
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"

    val emeraldTone = palette.verifiedEmerald
    val cyanTone = palette.sagePillText
    val violetTone = palette.inkPrimary
    val orangeTone = palette.amberAccent
    val goldTone = palette.amberAccent
    val negColor = palette.crimsonAccent

    val (icon, accent, categoryLabel) = when (entry.category) {
        XpSourceCategory.TASK -> Triple(
            Icons.Default.TaskAlt,
            emeraldTone,
            if (isAr) "مهمة" else if (isFr) "Mission" else "Task"
        )
        XpSourceCategory.SKIP_KEY -> Triple(
            Icons.Default.VpnKey,
            goldTone,
            if (isAr) "مفتاح تخطي" else if (isFr) "Clé" else "Skip Key"
        )
        XpSourceCategory.DEFLAME -> Triple(
            Icons.Default.AcUnit,
            cyanTone,
            "Deflame"
        )
        XpSourceCategory.GIRL -> Triple(
            Icons.Default.Female,
            if (isDarkTheme) Color(0xFFF472B6) else Color(0xFFBE185D),
            "Girl"
        )
        XpSourceCategory.STRIKE -> Triple(
            Icons.Default.Bolt,
            orangeTone,
            if (isAr) "سترايك" else "Strike"
        )
        XpSourceCategory.PERSON -> Triple(
            Icons.Default.PersonAdd,
            violetTone,
            if (isAr) "فرد جديد" else if (isFr) "Individu" else "Person"
        )
        XpSourceCategory.RETROACTIVE -> Triple(
            Icons.Default.History,
            cyanTone,
            if (isAr) "مزامنة" else if (isFr) "Synchro" else "Sync"
        )
        XpSourceCategory.SYSTEM -> Triple(
            Icons.Default.AutoAwesome,
            palette.inkSecondary,
            if (isAr) "النظام" else if (isFr) "Système" else "System"
        )
    }

    val amountPrefix = if (entry.amount >= 0L) "+" else ""
    val amountColor = if (entry.amount >= 0L) accent else negColor
    val sourceText = entry.getLocalizedConcernedParty(currentLang)
    val reasonText = entry.getLocalizedDetail(currentLang)

    EditorialSectionCard(
        palette = palette,
        cornerRadius = 18.dp,
        contentPadding = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.softSurface)
                    .border(1.dp, palette.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = categoryLabel,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EditorialPillBadge(
                        text = categoryLabel,
                        palette = palette,
                        backgroundColor = palette.sagePillBg,
                        textColor = accent
                    )
                    Text(
                        text = formattedTime,
                        fontSize = 9.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkMuted,
                        maxLines = 1
                    )
                }

                Text(
                    text = sourceText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlayfairDisplay,
                    color = palette.inkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (reasonText.isNotBlank()) {
                    Text(
                        text = when {
                            isAr -> "السبب: $reasonText"
                            isFr -> "Raison : $reasonText"
                            else -> "Reason: $reasonText"
                        },
                        fontSize = 11.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(amountColor.copy(alpha = 0.12f))
                    .border(1.dp, amountColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$amountPrefix${entry.amount} XP",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = PlusJakartaSans,
                    color = amountColor,
                    maxLines = 1
                )
            }
        }
    }
}
