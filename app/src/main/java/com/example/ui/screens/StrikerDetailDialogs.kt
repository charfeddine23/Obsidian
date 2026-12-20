package com.example.ui.screens

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.components.PersonHistoricalStrikesEditorDialog
import com.example.ui.components.QuickDimensionsEditSheet
import com.example.ui.components.QuickPhoneEditSheet
import com.example.ui.components.ScoreCategorySelectorPopup
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper

@Composable
internal fun StrikerDetailDialogs(
    individual: Individual,
    personStrikeEvents: List<StrikeEvent>,
    personHistoricalByYear: List<Pair<Int, Int>>,
    viewModel: IndividualViewModel,
    currentLang: String,
    isAr: Boolean,
    isFr: Boolean,
    isDarkTheme: Boolean,
    isHapticFeedbackEnabled: Boolean,
    context: Context,
    accentEmerald: Color,
    accentRose: Color,
    accentSky: Color,
    accentAmber: Color,
    accentViolet: Color,
    showDeleteConfirmDialog: Boolean,
    onDismissDeleteConfirm: () -> Unit,
    onDeleted: () -> Unit,
    showHistoricalEditDialog: Boolean,
    onDismissHistoricalEdit: () -> Unit,
    pendingHistoricalAdjust: PendingHistoricalAdjust?,
    onClearPendingHistoricalAdjust: () -> Unit,
    showQuickDimensionsSheet: Boolean,
    onDismissQuickDimensions: () -> Unit,
    showQuickPhoneSheet: Boolean,
    onDismissQuickPhone: () -> Unit,
    editingScoreCategory: String?,
    onDismissEditingScoreCategory: () -> Unit
) {
    if (showDeleteConfirmDialog) {
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.confirm_delete_title),
            message = "${stringResource(R.string.confirm_delete_msg)}\n(${individual.fullName})",
            confirmLabel = stringResource(R.string.delete),
            cancelLabel = stringResource(R.string.cancel),
            icon = Icons.Default.Delete,
            accentColor = accentRose,
            isDestructive = true,
            isDarkTheme = isDarkTheme,
            confirmTestTag = "confirm_delete_btn",
            onConfirm = {
                viewModel.deleteIndividual(individual)
                onDismissDeleteConfirm()
                onDeleted()
            },
            onDismiss = onDismissDeleteConfirm
        )
    }

    if (showHistoricalEditDialog) {
        PersonHistoricalStrikesEditorDialog(
            individual = individual,
            personStrikeEvents = personStrikeEvents,
            initialHistoricalByYear = personHistoricalByYear,
            onLoadHistoricalFromDb = { viewModel.loadHistoricalStrikesByYear(individual.id) },
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            isHapticEnabled = isHapticFeedbackEnabled,
            onDismiss = onDismissHistoricalEdit,
            onSave = { editedEntries ->
                viewModel.saveHistoricalStrikesForPerson(individual.id, editedEntries) {
                    onDismissHistoricalEdit()
                }
            }
        )
    }

    pendingHistoricalAdjust?.let { adjust ->
        val nextCount = (adjust.currentCount + adjust.delta).coerceAtLeast(0)
        val isIncrement = adjust.delta > 0
        val confirmAccent = if (isIncrement) accentEmerald else accentRose
        LuxuryGlassConfirmDialog(
            title = when {
                isAr && isIncrement -> "تأكيد إضافة ضربة (${adjust.year})"
                isAr -> "تأكيد إنقاص ضربة (${adjust.year})"
                isFr && isIncrement -> "Confirmer l'ajout (${adjust.year})"
                isFr -> "Confirmer la baisse (${adjust.year})"
                isIncrement -> "Confirm Strike Increase (${adjust.year})"
                else -> "Confirm Strike Decrease (${adjust.year})"
            },
            message = when {
                isAr && nextCount == 0 ->
                    "هل تريد إنقاص ضربات سنة ${adjust.year} من ${adjust.currentCount} إلى 0 وإزالة هذه السنة من السجل؟"
                isAr && isIncrement ->
                    "هل تريد زيادة ضربات سنة ${adjust.year} من ${adjust.currentCount} إلى $nextCount؟"
                isAr ->
                    "هل تريد إنقاص ضربات سنة ${adjust.year} من ${adjust.currentCount} إلى $nextCount؟"
                isFr && nextCount == 0 ->
                    "Réduire ${adjust.year} de ${adjust.currentCount} à 0 et supprimer cette année ?"
                isFr ->
                    "Modifier ${adjust.year} de ${adjust.currentCount} à $nextCount ?"
                nextCount == 0 ->
                    "Decrease ${adjust.year} from ${adjust.currentCount} to 0 and remove this year entry?"
                else ->
                    "Update ${adjust.year} strikes from ${adjust.currentCount} to $nextCount?"
            },
            confirmLabel = when {
                isAr && isIncrement -> "تأكيد الزيادة (+1)"
                isAr -> "تأكيد الإنقاص (-1)"
                isFr -> "Confirmer"
                isIncrement -> "Confirm (+1)"
                else -> "Confirm (-1)"
            },
            cancelLabel = stringResource(R.string.cancel),
            icon = if (isIncrement) Icons.Default.Add else Icons.Default.Remove,
            accentColor = confirmAccent,
            isDestructive = !isIncrement,
            isDarkTheme = isDarkTheme,
            dialogTestTag = "hist_adjust_confirm_dialog",
            confirmTestTag = "btn_confirm_hist_adjust",
            cancelTestTag = "btn_cancel_hist_adjust",
            onConfirm = {
                HapticHelper.triggerActionHaptic(context, isHapticFeedbackEnabled)
                val updated = personHistoricalByYear.mapNotNull { (y, c) ->
                    if (y == adjust.year) {
                        val next = c + adjust.delta
                        if (next > 0) y to next else null
                    } else {
                        y to c
                    }
                }
                viewModel.saveHistoricalStrikesForPerson(individual.id, updated)
                onClearPendingHistoricalAdjust()
            },
            onDismiss = onClearPendingHistoricalAdjust
        )
    }

    if (showQuickDimensionsSheet) {
        QuickDimensionsEditSheet(
            individual = individual,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            isHapticEnabled = isHapticFeedbackEnabled,
            onDismiss = onDismissQuickDimensions,
            onSave = { l, w, dt ->
                viewModel.updateIndividualDimensions(individual.id, l, w, dt)
                onDismissQuickDimensions()
            }
        )
    }

    if (showQuickPhoneSheet) {
        QuickPhoneEditSheet(
            individual = individual,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            isHapticEnabled = isHapticFeedbackEnabled,
            onDismiss = onDismissQuickPhone,
            onSave = { phone ->
                viewModel.updateIndividualPhone(individual.id, phone)
                onDismissQuickPhone()
            }
        )
    }

    editingScoreCategory?.let { catKey ->
        val buttons = when (catKey) {
            "S" -> Individual.S_SCORE_BUTTONS
            "C" -> Individual.C_SCORE_BUTTONS
            else -> Individual.F_SCORE_BUTTONS
        }
        val initialRaw = when (catKey) {
            "S" -> individual.sTags
            "C" -> individual.cTags
            else -> individual.fTags
        }
        val initialScore = when (catKey) {
            "S" -> individual.sScore
            "C" -> individual.cScore
            else -> individual.fScore
        }
        val initialSelected = remember(individual.id, catKey, initialRaw) {
            Individual.parseScoreTags(initialRaw, buttons)
        }
        var draftSelection by remember(individual.id, catKey, initialRaw) {
            mutableStateOf(initialSelected)
        }
        val isLegacy = draftSelection.isEmpty() && initialSelected.isEmpty() && initialScore > 0.0
        val displayText = if (isLegacy) {
            Individual.formatNumber(initialScore)
        } else {
            draftSelection.size.toString()
        }
        val catAccent = when (catKey) {
            "S" -> accentSky
            "C" -> accentAmber
            else -> accentViolet
        }
        ScoreCategorySelectorPopup(
            categoryKey = catKey,
            buttons = buttons,
            selectedButtons = draftSelection,
            scoreDisplayText = displayText,
            isLegacyManual = isLegacy,
            accent = catAccent,
            currentLang = currentLang,
            isDarkTheme = isDarkTheme,
            onToggleButton = { label ->
                draftSelection = draftSelection.toMutableSet().apply {
                    if (!add(label)) remove(label)
                }
            },
            onDismiss = {
                if (draftSelection != initialSelected) {
                    viewModel.updateIndividualScoreCategory(individual.id, catKey, draftSelection)
                }
                onDismissEditingScoreCategory()
            }
        )
    }
}
