package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.example.data.map.NominatimGeocoder
import com.example.data.model.Individual
import com.example.data.repository.IndividualRepository
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun IndividualViewModel.addHistoricalYearEntryImpl(year: Int, count: Int) {
    if (year !in 1950..2100 || count <= 0) return
    hasEditedHistoricalEntriesInForm = true
    val current = formHistoricalEntries.value.toMutableList()
    val existingIndex = current.indexOfFirst { it.first == year }
    if (existingIndex >= 0) {
        val updated = current[existingIndex].second + count
        current[existingIndex] = Pair(year, updated)
    } else {
        current.add(Pair(year, count))
    }
    formHistoricalEntries.value = current.sortedByDescending { it.first }
}

internal fun IndividualViewModel.setHistoricalYearEntryImpl(year: Int, count: Int) {
    if (year !in 1950..2100) return
    hasEditedHistoricalEntriesInForm = true
    val current = formHistoricalEntries.value.toMutableList()
    val existingIndex = current.indexOfFirst { it.first == year }
    if (count <= 0) {
        if (existingIndex >= 0) current.removeAt(existingIndex)
    } else if (existingIndex >= 0) {
        current[existingIndex] = Pair(year, count)
    } else {
        current.add(Pair(year, count))
    }
    formHistoricalEntries.value = current.sortedByDescending { it.first }
}

internal fun IndividualViewModel.updateHistoricalYearEntryImpl(oldYear: Int, newYear: Int, newCount: Int) {
    if (newYear !in 1950..2100) return
    hasEditedHistoricalEntriesInForm = true
    val current = formHistoricalEntries.value.toMutableList()
    current.removeAll { it.first == oldYear }
    if (newCount > 0) {
        val dupIdx = current.indexOfFirst { it.first == newYear }
        if (dupIdx >= 0) {
            current[dupIdx] = Pair(newYear, current[dupIdx].second + newCount)
        } else {
            current.add(Pair(newYear, newCount))
        }
    }
    formHistoricalEntries.value = current.sortedByDescending { it.first }
}

internal fun IndividualViewModel.removeHistoricalYearEntryImpl(index: Int) {
    val current = formHistoricalEntries.value.toMutableList()
    if (index in current.indices) {
        hasEditedHistoricalEntriesInForm = true
        current.removeAt(index)
        formHistoricalEntries.value = current
    }
}

internal fun IndividualViewModel.saveHistoricalStrikesForPersonImpl(
    individualId: Long,
    entries: List<Pair<Int, Int>>,
    onSuccess: () -> Unit = {}
) {
    if (!isCloudMutationAllowed()) return
    val lang = currentLanguage.value
    viewModelScope.launch {
        try {
            withContext(Dispatchers.IO) {
                val appCtx = getApplication<Application>()
                val oldHistTotal = repository.getHistoricalStrikesByYear(individualId).sumOf { it.second.coerceAtLeast(0) }
                val newHistTotal = entries.filter { it.first in 1950..2100 && it.second > 0 }.sumOf { it.second }
                val addedHistUnits = (newHistTotal - oldHistTotal).coerceAtLeast(0)
                val personName = repository.getIndividualById(individualId)?.fullName
                repository.replaceHistoricalStrikesForIndividual(individualId, entries, lang)
                try {
                    if (addedHistUnits > 0 && XpCalculationEngine.isBaselineResetActive(appCtx)) {
                        XpCalculationEngine.onStrikeRecorded(appCtx, addedHistUnits, personName)
                        RoadmapManager.advanceEternalActionBy(appCtx, "STRIKE", addedHistUnits)
                    } else {
                        syncTelemetryWithEngine(
                            recalculateExactIfDated = false,
                            triggerPersonName = personName,
                            triggerReasonAr = if (addedHistUnits > 0) {
                                "إضافة $addedHistUnits ضربة تاريخية سنوية"
                            } else {
                                "تحديث سجل الضربات السنوية"
                            },
                            triggerReasonEn = if (addedHistUnits > 0) {
                                "Added $addedHistUnits yearly historical strikes"
                            } else {
                                "Updated yearly historical strikes"
                            }
                        )
                    }
                } catch (e: Exception) {
                    Log.w("IndividualViewModel", "Telemetry sync skipped after historical strike update (${e.javaClass.simpleName})")
                }
            }
            val msg = when (lang) {
                "ar" -> "تم تحديث سجل الضربات السنوية وحفظه"
                "fr" -> "Strikes historiques par année mis à jour"
                else -> "Historical strikes by year saved"
            }
            emitMessage(msg)
            if (isAutoCloudSyncEnabled.value && cloudRepository?.currentUidOrNull() != null) {
                syncAllToCloud(silent = true)
            }
            onSuccess()
        } catch (e: Exception) {
            val errMsg = when (lang) {
                "ar" -> "تعذر حفظ الضربات التاريخية: ${e.localizedMessage ?: "خطأ غير متوقع"}"
                "fr" -> "Impossible d'enregistrer les strikes historiques : ${e.localizedMessage ?: "Erreur"}"
                else -> "Could not save historical strikes: ${e.localizedMessage ?: "Unexpected error"}"
            }
            emitMessage(errMsg)
        }
    }
}

internal fun IndividualViewModel.toggleSButtonImpl(buttonLabel: String) {
    if (buttonLabel !in Individual.S_SCORE_BUTTONS) return
    _isSLegacyManual.value = false
    val updated = formSelectedSButtons.value.toMutableSet().apply {
        if (!add(buttonLabel)) remove(buttonLabel)
    }
    formSelectedSButtons.value = updated
    formSScore.value = updated.size.toString()
}

internal fun IndividualViewModel.toggleCButtonImpl(buttonLabel: String) {
    if (buttonLabel !in Individual.C_SCORE_BUTTONS) return
    _isCLegacyManual.value = false
    val updated = formSelectedCButtons.value.toMutableSet().apply {
        if (!add(buttonLabel)) remove(buttonLabel)
    }
    formSelectedCButtons.value = updated
    formCScore.value = updated.size.toString()
}

internal fun IndividualViewModel.toggleFButtonImpl(buttonLabel: String) {
    if (buttonLabel !in Individual.F_SCORE_BUTTONS) return
    _isFLegacyManual.value = false
    val updated = formSelectedFButtons.value.toMutableSet().apply {
        if (!add(buttonLabel)) remove(buttonLabel)
    }
    formSelectedFButtons.value = updated
    formFScore.value = updated.size.toString()
}

internal fun IndividualViewModel.initFormForNewImpl() {
    editingId = null
    formName.value = ""
    formPhoneNumber.value = ""
    formType.value = "M"
    formLength.value = "25.0"
    formWidth.value = "12.0"
    formDType.value = ""
    _isSLegacyManual.value = false
    _isCLegacyManual.value = false
    _isFLegacyManual.value = false
    formSelectedSButtons.value = emptySet()
    formSelectedCButtons.value = emptySet()
    formSelectedFButtons.value = emptySet()
    formSScore.value = "0"
    formFScore.value = "0"
    formCScore.value = "0"
    formError.value = null
    formFirstStrikeLat.value = null
    formFirstStrikeLng.value = null
    formFirstStrikePlaceName.value = ""
    hasEditedHistoricalEntriesInForm = false
    formHistoricalBaselineForEdit = emptyList()
    formHistoricalEntries.value = emptyList()
}

internal fun IndividualViewModel.initFormForEditImpl(individual: Individual) {
    editingId = individual.id
    formName.value = individual.fullName
    formPhoneNumber.value = individual.phoneNumber
    formType.value = individual.type
    formLength.value = individual.length.toString()
    formWidth.value = individual.width.toString()
    formDType.value = individual.dType
    val parsedS = Individual.parseScoreTags(individual.sTags, Individual.S_SCORE_BUTTONS)
    val parsedC = Individual.parseScoreTags(individual.cTags, Individual.C_SCORE_BUTTONS)
    val parsedF = Individual.parseScoreTags(individual.fTags, Individual.F_SCORE_BUTTONS)
    val legacyS = parsedS.isEmpty() && individual.sScore > 0.0
    val legacyC = parsedC.isEmpty() && individual.cScore > 0.0
    val legacyF = parsedF.isEmpty() && individual.fScore > 0.0
    _isSLegacyManual.value = legacyS
    _isCLegacyManual.value = legacyC
    _isFLegacyManual.value = legacyF
    formSelectedSButtons.value = parsedS
    formSelectedCButtons.value = parsedC
    formSelectedFButtons.value = parsedF
    formSScore.value = if (legacyS) individual.sScore.toString() else parsedS.size.toString()
    formFScore.value = if (legacyF) individual.fScore.toString() else parsedF.size.toString()
    formCScore.value = if (legacyC) individual.cScore.toString() else parsedC.size.toString()
    formFirstStrikeLat.value = individual.firstStrikeLat
    formFirstStrikeLng.value = individual.firstStrikeLng
    formFirstStrikePlaceName.value = individual.firstStrikePlaceName
    formError.value = null
    hasEditedHistoricalEntriesInForm = false

    val quickFromSql = historicalStrikesByIndividual.value[individual.id].orEmpty()
    val quickSnapshot = if (quickFromSql.isNotEmpty()) {
        quickFromSql
    } else {
        allStrikeEvents.value
            .filter { it.individualId == individual.id && IndividualRepository.isHistoricalStrikeType(it.strikeType) }
            .groupBy { it.year }
            .mapValues { (_, rows) -> rows.sumOf { it.count.coerceAtLeast(1) } }
            .entries
            .filter { it.value > 0 }
            .sortedByDescending { it.key }
            .map { it.key to it.value }
    }
    formHistoricalBaselineForEdit = quickSnapshot
    formHistoricalEntries.value = quickSnapshot

    val targetId = individual.id
    viewModelScope.launch {
        val exactDbList = withContext(Dispatchers.IO) {
            repository.getHistoricalStrikesByYear(targetId)
        }
        if (editingId == targetId && !hasEditedHistoricalEntriesInForm) {
            formHistoricalBaselineForEdit = exactDbList
            formHistoricalEntries.value = exactDbList
        }
    }
}

internal fun IndividualViewModel.saveCurrentFormImpl(onSuccess: () -> Unit) {
    if (_isSavingForm.value) return
    if (!isCloudMutationAllowed()) return

    val lang = currentLanguage.value
    val name = formName.value.trim()
    val phone = formPhoneNumber.value.trim()
    if (name.isEmpty()) {
        formError.value = when (lang) {
            "ar" -> "الاسم واللقب حقل إلزامي."
            "fr" -> "Le nom complet est obligatoire."
            else -> "Full name is required."
        }
        return
    }

    val length = IndividualViewModel.parseLocalizedDouble(formLength.value)
    val width = IndividualViewModel.parseLocalizedDouble(formWidth.value)
    val s = IndividualViewModel.parseLocalizedDouble(formSScore.value)
    val f = IndividualViewModel.parseLocalizedDouble(formFScore.value)
    val c = IndividualViewModel.parseLocalizedDouble(formCScore.value)

    if (length == null || length <= 0 || !length.isFinite() || width == null || width <= 0 || !width.isFinite()) {
        formError.value = when (lang) {
            "ar" -> "يجب إدخال أبعاد موجبة صحيحة."
            "fr" -> "Veuillez entrer des dimensions valides et positives."
            else -> "Please enter valid positive dimensions."
        }
        return
    }
    if (s == null || !s.isFinite() || f == null || !f.isFinite() || c == null || !c.isFinite()) {
        formError.value = when (lang) {
            "ar" -> "يرجى إدخال قيم صحيحة للدرجات (S, F, C)."
            "fr" -> "Veuillez entrer des scores valides (S, F, C)."
            else -> "Please enter valid score values (S, F, C)."
        }
        return
    }

    formError.value = null
    _isSavingForm.value = true

    val currentEditingId = editingId
    val isNewRecord = currentEditingId == null || currentEditingId == 0L
    val historicalSnapshot = formHistoricalEntries.value.toList()
    val historicalChanged = !isNewRecord &&
        (hasEditedHistoricalEntriesInForm || historicalSnapshot != formHistoricalBaselineForEdit)
    val historicalStrikesTotal = historicalSnapshot.sumOf { it.second.toLong().coerceAtLeast(0L) }
        .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val safeType = formType.value.takeIf { it in Individual.VALID_TYPES } ?: "M"
    val calculatedSize = Individual.calculateSize(length, width)
    val calculatedBoost = Individual.calculateBoost(s, f, c, calculatedSize)

    val existingStrikeCount = if (!isNewRecord) {
        allIndividuals.value.find { it.id == currentEditingId }?.strikeCount ?: 0
    } else {
        0
    }
    val effectiveStrikeCount = if (!isNewRecord) {
        existingStrikeCount
    } else {
        historicalStrikesTotal
    }

    val locLat = formFirstStrikeLat.value?.takeIf { it.isFinite() && it in -90.0..90.0 }
    val locLng = formFirstStrikeLng.value?.takeIf { it.isFinite() && it in -180.0..180.0 }
    val cleanPlace = NominatimGeocoder.stripTifinagh(formFirstStrikePlaceName.value)

    val individualToSave = Individual(
        id = currentEditingId ?: 0L,
        fullName = name,
        phoneNumber = phone,
        type = safeType,
        length = length,
        width = width,
        size = calculatedSize,
        sScore = s,
        fScore = f,
        cScore = c,
        boost = calculatedBoost,
        strikeCount = effectiveStrikeCount,
        firstStrikeLat = if (locLat != null && locLng != null) locLat else null,
        firstStrikeLng = if (locLat != null && locLng != null) locLng else null,
        firstStrikePlaceName = cleanPlace,
        sTags = if (_isSLegacyManual.value) "" else Individual.encodeScoreTags(
            formSelectedSButtons.value,
            Individual.S_SCORE_BUTTONS
        ),
        cTags = if (_isCLegacyManual.value) "" else Individual.encodeScoreTags(
            formSelectedCButtons.value,
            Individual.C_SCORE_BUTTONS
        ),
        fTags = if (_isFLegacyManual.value) "" else Individual.encodeScoreTags(
            formSelectedFButtons.value,
            Individual.F_SCORE_BUTTONS
        ),
        dType = formDType.value.trim().take(80)
    )

    viewModelScope.launch {
        try {
            var savedEffectiveId: Long? = null
            withContext(Dispatchers.IO) {
                val activeEditingId = currentEditingId?.takeIf { !isNewRecord }
                val preparedIndividual = if (activeEditingId != null) {
                    val dbPerson = repository.getIndividualById(activeEditingId)
                    if (dbPerson != null) {
                        individualToSave.copy(strikeCount = dbPerson.strikeCount)
                    } else {
                        individualToSave
                    }
                } else {
                    individualToSave
                }
                val savedId = repository.save(preparedIndividual)
                val effectiveId = activeEditingId ?: savedId
                savedEffectiveId = effectiveId

                val appCtx = getApplication<Application>()
                val oldHistTotalForSave = if (activeEditingId != null && historicalChanged) {
                    repository.getHistoricalStrikesByYear(activeEditingId).sumOf { it.second.coerceAtLeast(0) }
                } else {
                    0
                }

                if (isNewRecord) {
                    if (historicalSnapshot.isNotEmpty()) {
                        repository.recordHistoricalStrikes(effectiveId, historicalSnapshot, lang)
                    }
                } else if (historicalChanged) {
                    repository.replaceHistoricalStrikesForIndividual(effectiveId, historicalSnapshot, lang)
                }

                if (isNewRecord) {
                    RoadmapManager.onActionOccurred(appCtx, "PERSON")
                    XpCalculationEngine.onNewPersonAdded(
                        context = appCtx,
                        size = preparedIndividual.size,
                        personName = preparedIndividual.fullName
                    )
                } else {
                    XpCalculationEngine.excludeBaselinePersonIdIfResetActive(appCtx, effectiveId)
                }

                if ((isNewRecord && historicalSnapshot.isNotEmpty()) || historicalChanged) {
                    try {
                        val newHistTotal = historicalSnapshot.filter { it.first in 1950..2100 && it.second > 0 }.sumOf { it.second }
                        val addedHistUnits = (newHistTotal - oldHistTotalForSave).coerceAtLeast(0)
                        if (addedHistUnits > 0 && XpCalculationEngine.isBaselineResetActive(appCtx)) {
                            XpCalculationEngine.onStrikeRecorded(appCtx, addedHistUnits, preparedIndividual.fullName)
                            RoadmapManager.advanceEternalActionBy(appCtx, "STRIKE", addedHistUnits)
                        } else {
                            syncTelemetryWithEngine(
                                recalculateExactIfDated = false,
                                triggerPersonName = preparedIndividual.fullName,
                                triggerReasonAr = if (isNewRecord) {
                                    "إضافة $addedHistUnits ضربة تاريخية مع الفرد الجديد"
                                } else if (addedHistUnits > 0) {
                                    "إضافة $addedHistUnits ضربة تاريخية أثناء تعديل السجل"
                                } else {
                                    "تحديث الضربات التاريخية للفرد"
                                },
                                triggerReasonEn = if (isNewRecord) {
                                    "Added $addedHistUnits historical strikes with new person"
                                } else if (addedHistUnits > 0) {
                                    "Added $addedHistUnits historical strikes while editing record"
                                } else {
                                    "Updated historical strikes for person"
                                }
                            )
                        }
                    } catch (e: Exception) {
                        Log.w("IndividualViewModel", "Telemetry sync skipped after save (${e.javaClass.simpleName})")
                    }
                }
            }

            val savedMsg = when (lang) {
                "ar" -> "تم حفظ السجل بنجاح"
                "fr" -> "Enregistrement sauvegardé avec succès"
                else -> "Record saved successfully"
            }
            val savedId = savedEffectiveId ?: 0L
            emitMessage(savedMsg)
            _isDataEntryOpen.value = false
            if (!historicalChanged && savedId > 0L) {
                syncIndividualToCloudAsync(savedId)
                scheduleSubsystemsCloudSync()
            } else if (isAutoCloudSyncEnabled.value && cloudRepository?.currentUidOrNull() != null) {
                syncAllToCloud(silent = true)
            }
            onSuccess()
        } catch (e: Exception) {
            formError.value = when (lang) {
                "ar" -> "تعذر حفظ السجل: ${e.localizedMessage ?: "خطأ غير متوقع"}"
                "fr" -> "Impossible d'enregistrer : ${e.localizedMessage ?: "Erreur inattendue"}"
                else -> "Could not save record: ${e.localizedMessage ?: "Unexpected error"}"
            }
        } finally {
            _isSavingForm.value = false
        }
    }
}
