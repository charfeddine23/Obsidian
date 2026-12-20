package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import com.example.data.model.Individual
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.PlusJakartaSans
import com.example.util.HapticHelper

@Composable
internal fun StrikerDetailSpecsTab(
    individual: Individual,
    palette: EditorialProfilePalette,
    editorialAccent: Color,
    editorialInk: Color,
    accentAmber: Color,
    isDarkTheme: Boolean,
    isAr: Boolean,
    isFr: Boolean,
    context: Context,
    isHapticFeedbackEnabled: Boolean,
    onEditInfoClick: () -> Unit,
    onOpenQuickDimensions: () -> Unit,
    onSelectScoreCategory: (String) -> Unit
) {
    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("person_specs_panel_${individual.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeaderRow(
                icon = Icons.Default.Straighten,
                title = when {
                    isAr -> "المقاييس والتقييمات الفنية"
                    isFr -> "Mesures & Évaluations"
                    else -> "Measurements & Tactical Ratings"
                },
                accent = editorialAccent,
                actionLabel = when {
                    isAr -> "تعديل"
                    isFr -> "Modifier"
                    else -> "Edit Info"
                },
                actionTestTag = "striker_detail_edit_specs_btn",
                isDarkTheme = isDarkTheme,
                onActionClick = {
                    HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                    onEditInfoClick()
                }
            )

            // Dimensions 3-up row (tap any dimension tile for quick inline adjustment)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                        onOpenQuickDimensions()
                    }
                    .testTag("striker_detail_dimensions_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DimensionTile(
                    label = stringResource(R.string.length),
                    value = "${individual.length}",
                    accent = editorialInk,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.weight(1f)
                )
                DimensionTile(
                    label = stringResource(R.string.width),
                    value = "${individual.width}",
                    accent = editorialInk,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.weight(1f)
                )
                DimensionTile(
                    label = stringResource(R.string.size),
                    value = "${individual.size}",
                    accent = editorialAccent,
                    isDarkTheme = isDarkTheme,
                    modifier = Modifier.weight(1f)
                )
            }

            // Dtype Specification Banner (tap to edit dimensions & Dtype)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.sagePillBg.copy(alpha = 0.72f))
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                    .clickable {
                        HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                        onOpenQuickDimensions()
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("striker_detail_dtype_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.dtype),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkMuted
                )
                Text(
                    text = individual.dType.ifBlank { "—" },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // S / C / F Bars (tap any row to edit tactical points directly)
            EditorialInnerPanel(
                palette = palette,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.scores_breakdown),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkMuted
                        )
                        Text(
                            text = when {
                                isAr -> "اضغط للتعديل المباشر"
                                isFr -> "Appuyer pour éditer"
                                else -> "Tap any score to edit"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = editorialAccent
                        )
                    }
                    ScoreBarRow(
                        label = "S",
                        value = individual.sScore,
                        maxScale = if (individual.sTags.isNotBlank() || individual.sScore <= Individual.S_SCORE_BUTTONS.size) {
                            Individual.S_SCORE_BUTTONS.size.toDouble()
                        } else {
                            100.0
                        },
                        tagsRaw = individual.sTags,
                        accent = editorialInk,
                        isDarkTheme = isDarkTheme,
                        testTag = "striker_detail_score_row_s",
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onSelectScoreCategory("S")
                        }
                    )
                    ScoreBarRow(
                        label = "C",
                        value = individual.cScore,
                        maxScale = if (individual.cTags.isNotBlank() || individual.cScore <= Individual.C_SCORE_BUTTONS.size) {
                            Individual.C_SCORE_BUTTONS.size.toDouble()
                        } else {
                            100.0
                        },
                        tagsRaw = individual.cTags,
                        accent = accentAmber,
                        isDarkTheme = isDarkTheme,
                        testTag = "striker_detail_score_row_c",
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onSelectScoreCategory("C")
                        }
                    )
                    ScoreBarRow(
                        label = "F",
                        value = individual.fScore,
                        maxScale = if (individual.fTags.isNotBlank() || individual.fScore <= Individual.F_SCORE_BUTTONS.size) {
                            Individual.F_SCORE_BUTTONS.size.toDouble()
                        } else {
                            100.0
                        },
                        tagsRaw = individual.fTags,
                        accent = editorialAccent,
                        isDarkTheme = isDarkTheme,
                        testTag = "striker_detail_score_row_f",
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                            onSelectScoreCategory("F")
                        }
                    )
                }
            }

            // Formula Summary Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = editorialAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${individual.boost} × ${individual.strikeCount}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary
                    )
                }
                Text(
                    text = "= ${individual.totalScore}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkPrimary
                )
            }
        }
    }
}
