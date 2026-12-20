package com.example.ui.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.data.flame.FlameManager
import com.example.data.map.NominatimGeocoder
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.profile.ProfileManager
import com.example.data.repository.IndividualRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun IndividualViewModel.recordStrikesWithLocationImpl(
    id: Long,
    delta: Int = 1,
    isFirstStrike: Boolean = false,
    lat: Double? = null,
    lng: Double? = null,
    placeName: String = ""
) {
    if (!isCloudMutationAllowed()) return
    val lang = currentLanguage.value
    val validLat = lat?.takeIf { it.isFinite() && it in -90.0..90.0 }
    val validLng = lng?.takeIf { it.isFinite() && it in -180.0..180.0 }
    val cleanPlace = NominatimGeocoder.stripTifinagh(placeName)
    viewModelScope.launch {
        val target = repository.getIndividualById(id)
        val latestBefore = repository.getLatestStrikeDate()
        val eventId = repository.incrementStrike(
            id = id,
            delta = delta,
            isFirstStrike = isFirstStrike,
            lat = validLat,
            lng = validLng,
            placeName = cleanPlace
        )

        if (target != null) {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val strikesToday = repository.getEventsForDate(today)

            val result = FlameManager.onStrikeRegistered(
                context = getApplication(),
                strikeDate = today,
                boost = target.boost,
                personName = target.fullName,
                latestDateBeforeInsert = latestBefore,
                strikesToday = strikesToday,
                strikeCount = delta
            )
            ProfileManager.recordMidnightWindowStrike(getApplication(), count = delta)
            evaluateMapAndStrikeSpecialFrames()

            if (result.penaltyDeducted > 0.0 || result.cryoBonusApplied > 0.0) {
                val notesStr = buildString {
                    append("PENALTY:${result.penaltyDeducted}")
                    if (result.cryoBonusApplied > 0.0) {
                        append("|CRYO:${result.cryoBonusApplied}")
                    }
                    append("|RULE:${result.ruleApplied}")
                }
                repository.updateEventNotes(eventId, notesStr)
            }

            val typeTag = if (isFirstStrike) {
                when (lang) {
                    "ar" -> "First Strike"
                    "fr" -> "Premier Strike"
                    else -> "First Strike"
                }
            } else {
                when (lang) {
                    "ar" -> "سترايك روتيني"
                    "fr" -> "Strike routinier"
                    else -> "Routine Strike"
                }
            }
            val placeSuffix = if (validLat != null && validLng != null) {
                " • ${cleanPlace.ifBlank { String.format(Locale.US, "%.4f, %.4f", validLat, validLng) }}"
            } else {
                ""
            }

            val msg = when (result.ruleApplied) {
                "DOUBLE_STRIKE" -> {
                    when (lang) {
                        "ar" -> "عقوبة الضربة المزدوجة! (-${String.format(Locale.US, "%.1f", result.penaltyDeducted)} نقطة) وفتح درع 3 أيام$placeSuffix"
                        "fr" -> "Pénalité Double Strike ! (-${String.format(Locale.US, "%.1f", result.penaltyDeducted)} pts) & Bouclier 3j débloqué$placeSuffix"
                        else -> "Double Strike Penalty! (-${String.format(Locale.US, "%.1f", result.penaltyDeducted)} pts) & 3-Day Shield unlocked$placeSuffix"
                    }
                }
                "MULTI_STRIKE_COMBO" -> {
                    when (lang) {
                        "ar" -> "كومبو ضربات متعددة! (-${String.format(Locale.US, "%.1f", result.penaltyDeducted)} نقطة) وتفعيل درع 7 أيام تلقائياً$placeSuffix"
                        "fr" -> "Combo Multi-Strikes ! (-${String.format(Locale.US, "%.1f", result.penaltyDeducted)} pts) & Bouclier 7j activé$placeSuffix"
                        else -> "Multi-Strike Combo! (-${String.format(Locale.US, "%.1f", result.penaltyDeducted)} pts) & 7-Day Shield auto-activated$placeSuffix"
                    }
                }
                "EXTREME_OVERLOAD" -> {
                    when (lang) {
                        "ar" -> "تحميل زائد أقصى! تم تصفير نقاط الشعلة إلى 0 وتجميد النار"
                        "fr" -> "Surcharge Extrême ! Score réinitialisé à 0 et flamme gelée"
                        else -> "Extreme System Overload! Flame score reset to 0 & flame frozen"
                    }
                }
                else -> when (lang) {
                    "ar" -> "تم تسجيل +$delta ($typeTag - ${target.fullName})$placeSuffix"
                    "fr" -> "Enregistré +$delta ($typeTag - ${target.fullName})$placeSuffix"
                    else -> "Recorded +$delta ($typeTag - ${target.fullName})$placeSuffix"
                }
            }
            emitMessage(msg)
            syncStrikeEventAndPersonAsync(id, eventId)
            scheduleSubsystemsCloudSync()
        }
    }
}

internal fun IndividualViewModel.deleteIndividualImpl(individual: Individual) {
    if (!isCloudMutationAllowed()) return
    viewModelScope.launch {
        val eventIds = withContext(Dispatchers.IO) {
            repository.getEventsForIndividualList(individual.id).map { it.id }
        }
        repository.delete(individual)
        cloudRepository?.takeIf { isAutoCloudSyncEnabled.value && it.currentUidOrNull() != null }
            ?.let { repo ->
                withContext(Dispatchers.IO) {
                    val ok = repo.deleteIndividualAndEvents(individual.id, eventIds)
                    if (ok) {
                        lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                    } else {
                        enqueueCloudRetry(deleteIndividualEvents = mapOf(individual.id to eventIds))
                    }
                }
            }
        if (_selectedStrikeId.value == individual.id) {
            _selectedStrikeId.value = null
        }
        if (_personAId.value == individual.id) {
            _personAId.value = null
        }
        if (_personBId.value == individual.id) {
            _personBId.value = null
        }
        val msg = when (currentLanguage.value) {
            "ar" -> "تم حذف السجل وكافة الضربات المرتبطة به (${individual.fullName})"
            "fr" -> "Enregistrement et tous les strikes associés supprimés (${individual.fullName})"
            else -> "Record and all associated strikes deleted (${individual.fullName})"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.updatePersonFirstStrikeLocationImpl(
    individualId: Long,
    lat: Double?,
    lng: Double?,
    placeName: String
) {
    if (!isCloudMutationAllowed()) return
    val lang = currentLanguage.value
    val validCoords = lat != null && lng != null && lat.isFinite() && lng.isFinite()
    val cleanPlace = NominatimGeocoder.stripTifinagh(placeName)
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            repository.updateFirstStrikeLocation(
                individualId = individualId,
                lat = if (validCoords) lat else null,
                lng = if (validCoords) lng else null,
                placeName = if (validCoords) cleanPlace else ""
            )
            if (validCoords) {
                evaluateMapAndStrikeSpecialFrames()
            }
        }
        syncIndividualToCloudAsync(individualId)
        val msg = if (validCoords) {
            when (lang) {
                "ar" -> "تم حفظ موقع الضربة الأولى: ${cleanPlace.ifBlank { "%.4f, %.4f".format(Locale.US, lat, lng) }}"
                "fr" -> "Lieu du premier strike enregistré : ${cleanPlace.ifBlank { "%.4f, %.4f".format(Locale.US, lat, lng) }}"
                else -> "First-strike location saved: ${cleanPlace.ifBlank { "%.4f, %.4f".format(Locale.US, lat, lng) }}"
            }
        } else {
            when (lang) {
                "ar" -> "تم مسح موقع الضربة الأولى"
                "fr" -> "Lieu du premier strike effacé"
                else -> "First-strike location cleared"
            }
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.updateIndividualScoreCategoryImpl(
    individualId: Long,
    categoryKey: String,
    selectedButtons: Set<String>
) {
    if (!isCloudMutationAllowed()) return
    val lang = currentLanguage.value
    val key = categoryKey.uppercase(Locale.US)
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            val existing = repository.getIndividualById(individualId) ?: return@withContext
            val updated = when (key) {
                "S" -> {
                    val valid = selectedButtons.filter { it in Individual.S_SCORE_BUTTONS }.toSet()
                    existing.copy(
                        sScore = valid.size.toDouble(),
                        sTags = Individual.encodeScoreTags(valid, Individual.S_SCORE_BUTTONS)
                    )
                }
                "C" -> {
                    val valid = selectedButtons.filter { it in Individual.C_SCORE_BUTTONS }.toSet()
                    existing.copy(
                        cScore = valid.size.toDouble(),
                        cTags = Individual.encodeScoreTags(valid, Individual.C_SCORE_BUTTONS)
                    )
                }
                "F" -> {
                    val valid = selectedButtons.filter { it in Individual.F_SCORE_BUTTONS }.toSet()
                    existing.copy(
                        fScore = valid.size.toDouble(),
                        fTags = Individual.encodeScoreTags(valid, Individual.F_SCORE_BUTTONS)
                    )
                }
                else -> existing
            }
            repository.save(updated)
        }
        syncIndividualToCloudAsync(individualId)
        val msg = when (lang) {
            "ar" -> "تم تحديث نقاط الفئة $key بنجاح"
            "fr" -> "Score $key mis à jour"
            else -> "$key score updated"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.updateIndividualDimensionsImpl(
    individualId: Long,
    length: Double,
    width: Double,
    dType: String? = null
) {
    if (!isCloudMutationAllowed()) return
    if (!length.isFinite() || length <= 0.0 || !width.isFinite() || width <= 0.0) return
    val lang = currentLanguage.value
    val cleanedDType = dType?.trim()?.take(80)
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            val existing = repository.getIndividualById(individualId) ?: return@withContext
            repository.save(
                existing.copy(
                    length = length,
                    width = width,
                    dType = cleanedDType ?: existing.dType
                )
            )
        }
        syncIndividualToCloudAsync(individualId)
        val msg = when (lang) {
            "ar" -> "تم تحديث الأبعاد وحساب الحجم وBOOST تلقائياً"
            "fr" -> "Dimensions et BOOST mis à jour"
            else -> "Dimensions and BOOST updated"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.updateIndividualPhoneImpl(
    individualId: Long,
    phoneNumber: String
) {
    if (!isCloudMutationAllowed()) return
    val lang = currentLanguage.value
    val cleaned = phoneNumber.trim()
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            val existing = repository.getIndividualById(individualId) ?: return@withContext
            repository.save(existing.copy(phoneNumber = cleaned))
        }
        syncIndividualToCloudAsync(individualId)
        val msg = when {
            cleaned.isBlank() && lang == "ar" -> "تم مسح رقم الهاتف"
            cleaned.isBlank() && lang == "fr" -> "Numéro supprimé"
            cleaned.isBlank() -> "Phone number cleared"
            lang == "ar" -> "تم حفظ رقم الهاتف"
            lang == "fr" -> "Numéro enregistré"
            else -> "Phone number saved"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.updateStrikeEventLocationImpl(
    eventId: Long,
    lat: Double?,
    lng: Double?,
    placeName: String,
    isFirstStrike: Boolean
) {
    if (!isCloudMutationAllowed()) return
    val lang = currentLanguage.value
    val validCoords = lat != null && lng != null && lat.isFinite() && lng.isFinite()
    val cleanPlace = NominatimGeocoder.stripTifinagh(placeName)
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            repository.updateStrikeEventLocationAndCategory(
                eventId = eventId,
                lat = if (validCoords) lat else null,
                lng = if (validCoords) lng else null,
                placeName = if (validCoords) cleanPlace else "",
                isFirstStrike = isFirstStrike
            )
            val repo = cloudRepository
            if (repo != null && isAutoCloudSyncEnabled.value && repo.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked) {
                val updatedEvent = repository.getStrikeEventById(eventId)
                if (updatedEvent != null) {
                    val owner = repository.getIndividualById(updatedEvent.individualId)
                    val ok = repo.upsertBatch(
                        individuals = listOfNotNull(owner),
                        strikeEvents = listOf(updatedEvent)
                    )
                    if (ok) {
                        lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                    } else {
                        enqueueCloudRetry(
                            individualIds = listOfNotNull(owner?.id),
                            eventIds = listOf(updatedEvent.id)
                        )
                    }
                }
            }
            if (validCoords && isFirstStrike) {
                evaluateMapAndStrikeSpecialFrames()
            }
        }
        val msg = if (validCoords) {
            when (lang) {
                "ar" -> "تم حفظ موقع السترايك على الخريطة: ${cleanPlace.ifBlank { "%.4f, %.4f".format(Locale.US, lat, lng) }}"
                "fr" -> "Lieu du strike enregistré : ${cleanPlace.ifBlank { "%.4f, %.4f".format(Locale.US, lat, lng) }}"
                else -> "Strike location pinned on map: ${cleanPlace.ifBlank { "%.4f, %.4f".format(Locale.US, lat, lng) }}"
            }
        } else {
            when (lang) {
                "ar" -> "تم مسح موقع السترايك"
                "fr" -> "Lieu du strike effacé"
                else -> "Strike location cleared"
            }
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.updateStrikeEventsLocationBatchImpl(
    eventIds: List<Long>,
    lat: Double?,
    lng: Double?,
    placeName: String
) {
    if (!isCloudMutationAllowed()) return
    val uniqueIds = eventIds.distinct()
    if (uniqueIds.isEmpty()) return
    val lang = currentLanguage.value
    val validCoords = lat != null && lng != null && lat.isFinite() && lng.isFinite()
    val cleanPlace = NominatimGeocoder.stripTifinagh(placeName).trim()
    viewModelScope.launch {
        val updatedEvents = withContext(Dispatchers.IO) {
            val updated = repository.updateStrikeEventsLocationBatch(
                eventIds = uniqueIds,
                lat = if (validCoords) lat else null,
                lng = if (validCoords) lng else null,
                placeName = if (validCoords) cleanPlace else ""
            )
            val repo = cloudRepository
            if (repo != null && isAutoCloudSyncEnabled.value && repo.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked && updated.isNotEmpty()) {
                val owners = updated.map { it.individualId }.distinct().mapNotNull { repository.getIndividualById(it) }
                val ok = repo.upsertBatch(individuals = owners, strikeEvents = updated)
                if (ok) {
                    lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                } else {
                    enqueueCloudRetry(
                        individualIds = owners.map { it.id },
                        eventIds = updated.map { it.id }
                    )
                }
            }
            if (validCoords && updated.any { it.isFirstStrike }) {
                evaluateMapAndStrikeSpecialFrames()
            }
            updated
        }
        if (updatedEvents.isNotEmpty()) {
            val count = updatedEvents.size
            val label = cleanPlace.ifBlank {
                if (validCoords) "%.4f, %.4f".format(Locale.US, lat, lng) else ""
            }
            emitMessage(
                if (validCoords) {
                    when (lang) {
                        "ar" -> "تم تعيين الموقع ($label) لـ $count ضربات"
                        "fr" -> "Lieu ($label) appliqué à $count strikes"
                        else -> "Location ($label) assigned to $count strike(s)"
                    }
                } else {
                    when (lang) {
                        "ar" -> "تم مسح الموقع لـ $count ضربات"
                        "fr" -> "Lieu effacé pour $count strikes"
                        else -> "Location cleared for $count strike(s)"
                    }
                }
            )
        }
    }
}

internal fun IndividualViewModel.linkLocationsToRegionImpl(eventIds: List<Long>, regionName: String) {
    if (!isCloudMutationAllowed()) return
    val lang = currentLanguage.value
    val cleanRegion = NominatimGeocoder.stripTifinagh(regionName)
        .trim()
        .take(120)
    if (eventIds.isEmpty() || cleanRegion.isBlank()) return
    viewModelScope.launch {
        val updatedEvents = withContext(Dispatchers.IO) {
            val updated = repository.linkStrikeEventsToRegion(eventIds, cleanRegion)
            val repo = cloudRepository
            if (repo != null && isAutoCloudSyncEnabled.value && repo.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked && updated.isNotEmpty()) {
                val ok = repo.upsertBatch(strikeEvents = updated)
                if (ok) {
                    lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                } else {
                    enqueueCloudRetry(eventIds = updated.map { it.id })
                }
            }
            if (updated.isNotEmpty()) {
                evaluateMapAndStrikeSpecialFrames()
            }
            updated
        }
        if (updatedEvents.isNotEmpty()) {
            val count = updatedEvents.size
            emitMessage(
                when (lang) {
                    "ar" -> "تم ربط $count موقع بمنطقة: $cleanRegion"
                    "fr" -> "$count lieux liés à la zone : $cleanRegion"
                    else -> "$count location(s) linked to region: $cleanRegion"
                }
            )
        }
    }
}

internal fun IndividualViewModel.unlinkLocationFromRegionImpl(eventId: Long) {
    if (!isCloudMutationAllowed()) return
    val lang = currentLanguage.value
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            val updated = repository.unlinkStrikeEventRegion(eventId)
            val repo = cloudRepository
            if (updated != null && repo != null && isAutoCloudSyncEnabled.value && repo.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked) {
                val ok = repo.upsertStrikeEvent(updated)
                if (ok) {
                    lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                } else {
                    enqueueCloudRetry(eventIds = listOf(updated.id))
                }
            }
        }
        emitMessage(
            when (lang) {
                "ar" -> "تم فك ربط الموقع من المنطقة"
                "fr" -> "Lieu dissocié de la zone"
                else -> "Location unlinked from region"
            }
        )
    }
}

internal fun IndividualViewModel.dissolveLocationRegionImpl(individualId: Long, regionName: String) {
    if (!isCloudMutationAllowed()) return
    val lang = currentLanguage.value
    val clean = regionName.trim()
    if (clean.isBlank()) return
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            val updated = repository.dissolveRegionForIndividual(individualId, clean)
            val repo = cloudRepository
            if (repo != null && isAutoCloudSyncEnabled.value && repo.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked && updated.isNotEmpty()) {
                val ok = repo.upsertBatch(strikeEvents = updated)
                if (ok) {
                    lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                } else {
                    enqueueCloudRetry(eventIds = updated.map { it.id })
                }
            }
        }
        emitMessage(
            when (lang) {
                "ar" -> "تم فك ربط جميع مواقع منطقة: $clean"
                "fr" -> "Zone dissociée : $clean"
                else -> "Region unlinked: $clean"
            }
        )
    }
}

internal fun IndividualViewModel.renameLocationRegionImpl(individualId: Long, oldName: String, newName: String) {
    if (!isCloudMutationAllowed()) return
    val lang = currentLanguage.value
    val cleanNew = NominatimGeocoder.stripTifinagh(newName).trim().take(120)
    if (oldName.isBlank() || cleanNew.isBlank()) return
    viewModelScope.launch {
        val updated = withContext(Dispatchers.IO) {
            val list = repository.renameRegionForIndividual(individualId, oldName, cleanNew)
            val repo = cloudRepository
            if (repo != null && isAutoCloudSyncEnabled.value && repo.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked && list.isNotEmpty()) {
                val ok = repo.upsertBatch(strikeEvents = list)
                if (ok) {
                    lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                } else {
                    enqueueCloudRetry(eventIds = list.map { it.id })
                }
            }
            list
        }
        if (updated.isNotEmpty()) {
            emitMessage(
                when (lang) {
                    "ar" -> "تم تحديث اسم المنطقة إلى: $cleanNew"
                    "fr" -> "Zone renommée en : $cleanNew"
                    else -> "Region renamed to: $cleanNew"
                }
            )
        }
    }
}

internal fun IndividualViewModel.deleteStrikeEventImpl(event: StrikeEvent) {
    if (!isCloudMutationAllowed()) return
    viewModelScope.launch {
        val isHistoricalWithoutPenalty = IndividualRepository.isHistoricalStrikeType(event.strikeType) &&
            !event.notes.contains("PENALTY:")
        val penaltyValue = if (isHistoricalWithoutPenalty) {
            0.0
        } else {
            val effective = event.getEffectivePenalty()
            if (effective > 0.0) {
                effective
            } else if (event.performanceValue > 0.0) {
                event.performanceValue
            } else {
                repository.getIndividualById(event.individualId)?.boost ?: 0.0
            }
        }

        // 1. Update database
        repository.deleteStrikeEvent(event)
        cloudRepository?.takeIf { isAutoCloudSyncEnabled.value && it.currentUidOrNull() != null && _isNetworkOnline.value && !isOfflineBlanked }
            ?.let { repo ->
                withContext(Dispatchers.IO) {
                    val delOk = repo.deleteStrikeEvent(event.id)
                    val person = repository.getIndividualById(event.individualId)
                    val personOk = person?.let { repo.upsertIndividual(it) } ?: true
                    if (delOk && personOk) {
                        lastLocalCloudWriteCompletedAtMillis = System.currentTimeMillis()
                    } else {
                        enqueueCloudRetry(
                            individualIds = if (!personOk) listOfNotNull(person?.id) else emptyList(),
                            deleteEventIds = if (!delOk) listOf(event.id) else emptyList()
                        )
                    }
                }
            }

        // 2. Automatically add penalty value back to the Flame Score (Flame Score + penaltyValue) & update UI
        if (penaltyValue > 0.0) {
            FlameManager.onStrikeDeleted(
                context = getApplication(),
                penaltyValue = penaltyValue,
                personName = event.individualName,
                strikeDate = event.date
            )
        }
        scheduleSubsystemsCloudSync()

        val msg = if (penaltyValue > 0.0) {
            when (currentLanguage.value) {
                "ar" -> "تم حذف الضربة واستعادة نقاط الشعلة (+${String.format(Locale.US, "%.1f", penaltyValue)})"
                "fr" -> "Strike supprimé et points de flamme restitués (+${String.format(Locale.US, "%.1f", penaltyValue)})"
                else -> "Strike deleted & flame points restored (+${String.format(Locale.US, "%.1f", penaltyValue)})"
            }
        } else {
            when (currentLanguage.value) {
                "ar" -> "تم حذف الضربة دون تغيير نقاط الشعلة"
                "fr" -> "Strike supprimé sans modifier le score de flamme"
                else -> "Strike deleted without altering flame score"
            }
        }
        val undoLabel = when (currentLanguage.value) {
            "ar" -> "تراجع"
            "fr" -> "Annuler"
            else -> "Undo"
        }
        _uiEvents.emit(
            UiEvent.ShowUndoSnackbar(
                message = msg,
                actionLabel = undoLabel,
                strikeEvent = event
            )
        )
    }
}

internal fun IndividualViewModel.undoDeleteStrikeEventImpl(event: StrikeEvent) {
    if (!isCloudMutationAllowed()) return
    viewModelScope.launch {
        val isHistoricalWithoutPenalty = IndividualRepository.isHistoricalStrikeType(event.strikeType) &&
            !event.notes.contains("PENALTY:")
        val penaltyValue = if (isHistoricalWithoutPenalty) {
            0.0
        } else {
            val effective = event.getEffectivePenalty()
            if (effective > 0.0) {
                effective
            } else if (event.performanceValue > 0.0) {
                event.performanceValue
            } else {
                repository.getIndividualById(event.individualId)?.boost ?: 0.0
            }
        }

        // 1. Restore to database
        val restoredId = repository.restoreStrikeEvent(event)
        syncStrikeEventAndPersonAsync(event.individualId, restoredId)

        // 2. Re-apply penalty deduction to Flame Score
        if (penaltyValue > 0.0) {
            FlameManager.onStrikeRestoredAfterUndo(
                context = getApplication(),
                penaltyValue = penaltyValue,
                personName = event.individualName
            )
        }
        scheduleSubsystemsCloudSync()

        val msg = when (currentLanguage.value) {
            "ar" -> "تمت استعادة الضربة بنجاح (+${event.count} - ${event.individualName})"
            "fr" -> "Strike restauré avec succès (+${event.count} - ${event.individualName})"
            else -> "Strike restored successfully (+${event.count} - ${event.individualName})"
        }
        emitMessage(msg)
    }
}
