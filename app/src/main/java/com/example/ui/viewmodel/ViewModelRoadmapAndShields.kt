package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.example.data.flame.DateRangeConfig
import com.example.data.flame.FlameManager
import com.example.data.flame.FlameRecalculationResult
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.profile.TitleFrameCatalog
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.XpCalculationEngine
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun IndividualViewModel.previewStartDateRecalculationImpl(
    startDateStr: String,
    girlPerMonth: Int = 0,
    deflamePerMonth: Int = 0,
    endDateStr: String? = null,
    inactivityRange: DateRangeConfig? = null,
    strikesRange: DateRangeConfig? = null,
    girlRange: DateRangeConfig? = null,
    deflameRange: DateRangeConfig? = null,
    girlDeductionPerPress: Double = girlDeductionPoints.value
): FlameRecalculationResult {
    val eventsForCalc = allStrikeEventsUnlimited.value.ifEmpty { allStrikeEvents.value }
    return FlameManager.previewRecalculation(
        startDateStr = startDateStr,
        strikeEvents = eventsForCalc,
        girlPerMonth = girlPerMonth,
        deflamePerMonth = deflamePerMonth,
        endDateStr = endDateStr,
        inactivityRange = inactivityRange,
        strikesRange = strikesRange,
        girlRange = girlRange,
        deflameRange = deflameRange,
        individuals = allIndividuals.value,
        girlDeductionPerPress = girlDeductionPerPress
    )
}

internal fun IndividualViewModel.recalculateFlameScoreFromStartDateImpl(
    startDateStr: String,
    girlPerMonth: Int = 0,
    deflamePerMonth: Int = 0,
    endDateStr: String? = null,
    inactivityRange: DateRangeConfig? = null,
    strikesRange: DateRangeConfig? = null,
    girlRange: DateRangeConfig? = null,
    deflameRange: DateRangeConfig? = null,
    girlDeductionPerPress: Double = girlDeductionPoints.value
): FlameRecalculationResult {
    if (!isCloudMutationAllowed()) {
        return previewStartDateRecalculation(
            startDateStr, girlPerMonth, deflamePerMonth, endDateStr,
            inactivityRange, strikesRange, girlRange, deflameRange, girlDeductionPerPress
        )
    }
    val eventsForCalc = allStrikeEventsUnlimited.value.ifEmpty { allStrikeEvents.value }
    val result = FlameManager.recalculateFromStartDate(
        context = getApplication(),
        startDateStr = startDateStr,
        strikeEvents = eventsForCalc,
        lang = currentLanguage.value,
        girlPerMonth = girlPerMonth,
        deflamePerMonth = deflamePerMonth,
        endDateStr = endDateStr,
        inactivityRange = inactivityRange,
        strikesRange = strikesRange,
        girlRange = girlRange,
        deflameRange = deflameRange,
        individuals = allIndividuals.value,
        girlDeductionPerPress = girlDeductionPerPress
    )
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            XpCalculationEngine.syncRetroactiveTelemetry(
                context = getApplication(),
                trackingStartDate = result.startDate,
                flameLogs = FlameManager.flameLogs.value,
                strikeEvents = repository.getAllStrikeEventsList(),
                individuals = repository.getAllIndividualsList(),
                recalculateExact = true,
                trackingEndDate = endDateStr?.takeIf { it.isNotBlank() }?.let { result.endDate },
                strikesStartDate = result.strikesStartDate,
                strikesEndDate = if (strikesRange?.isCustom == true) result.strikesEndDate else endDateStr?.takeIf { it.isNotBlank() }?.let { result.endDate },
                girlStartDate = result.girlStartDate,
                girlEndDate = result.girlEndDate,
                deflameStartDate = result.deflameStartDate,
                deflameEndDate = result.deflameEndDate,
                includeAllHistoricalStrikes = (strikesRange?.isCustom != true),
                includeAllIndividuals = true,
                triggerReasonAr = "إعادة حساب تواريخ ومعدلات الشعلة",
                triggerReasonEn = "Flame streak dates & rates recalculation"
            )
        }
        scheduleSubsystemsCloudSync()
        val formattedScore = if (result.resultingScore % 1.0 == 0.0) "${result.resultingScore.toInt()}" else String.format(Locale.US, "%.1f", result.resultingScore)
        val msg = when (currentLanguage.value) {
            "ar" -> buildString {
                append("تمت إعادة حساب نقاط الشعلة بنجاح: $formattedScore نقطة (+${result.inactivityPointsAdded.toInt()} خمول، -${String.format(Locale.US, "%.1f", result.totalDeductions)} سترايك")
                if (result.girlPressesCount > 0) append("، -${result.girlPointsDeducted.toInt()} Girl [×${result.girlPressesCount}]")
                if (result.deflamePressesCount > 0) append("، -${result.deflamePointsDeducted.toInt()} Deflame [×${result.deflamePressesCount}]")
                append(")")
            }
            "fr" -> "Score recalculé avec succès : $formattedScore pts"
            else -> buildString {
                append("Flame score recalculated: $formattedScore pts (+${result.inactivityPointsAdded.toInt()} inactivity, -${String.format(Locale.US, "%.1f", result.totalDeductions)} strikes")
                if (result.girlPressesCount > 0) append(", -${result.girlPointsDeducted.toInt()} Girl [×${result.girlPressesCount}]")
                if (result.deflamePressesCount > 0) append(", -${result.deflamePointsDeducted.toInt()} Deflame [×${result.deflamePressesCount}]")
                append(")")
            }
        }
        emitMessage(msg)
    }
    return result
}

internal fun IndividualViewModel.activateManualShieldImpl() {
    if (!isCloudMutationAllowed()) return
    val success = FlameManager.activateManualShield(getApplication(), days = 3)
    if (success) scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        if (success) {
            val msg = when (currentLanguage.value) {
                "ar" -> "تم تفعيل درع السلسلة بنجاح (3 أيام حماية)"
                "fr" -> "Bouclier de série activé avec succès (3 jours)"
                else -> "Streak Shield activated successfully (3 days protection)"
            }
            emitMessage(msg)
        }
    }
}

internal fun IndividualViewModel.activate1DayShieldImpl() {
    if (!isCloudMutationAllowed()) return
    val success = FlameManager.activate1DayShield(getApplication())
    if (success) scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        if (success) {
            val msg = when (currentLanguage.value) {
                "ar" -> "تم تفعيل درع 24 ساعة بنجاح"
                "fr" -> "Bouclier 24h activé avec succès"
                else -> "24h Shield activated successfully"
            }
            emitMessage(msg)
        }
    }
}

internal fun IndividualViewModel.activate48hShieldImpl() {
    if (!isCloudMutationAllowed()) return
    val success = FlameManager.activate48hShield(getApplication())
    if (success) scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        if (success) {
            val msg = when (currentLanguage.value) {
                "ar" -> "تم تفعيل درع 48 ساعة بنجاح"
                "fr" -> "Bouclier 48h activé avec succès"
                else -> "48h Shield activated successfully"
            }
            emitMessage(msg)
        }
    }
}

internal fun IndividualViewModel.hardResetAllTaskCompletionStatesImpl() {
    if (!isCloudMutationAllowed()) return
    RoadmapManager.hardResetAllTaskCompletionStates(getApplication())
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val msg = when (currentLanguage.value) {
            "ar" -> "تم تصفير وإعادة ضبط كافة حالات إنجاز المهام بنجاح! ⚡"
            "fr" -> "Toutes les missions ont été réinitialisées avec succès ! ⚡"
            else -> "All task completion states have been hard-reset! ⚡"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.grant1DayShieldImpl(count: Int = 1) {
    if (!isCloudMutationAllowed()) return
    val newCount = FlameManager.grant1DayShield(getApplication(), count)
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val msg = when (currentLanguage.value) {
            "ar" -> "تمت إضافة درع 1 يوم إلى مخزونك (المتوفر: $newCount)"
            "fr" -> "Bouclier 1 jour ajouté à votre inventaire (Dispo : $newCount)"
            else -> "1-Day Shield added to your inventory (Available: $newCount)"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.setStreakShieldActiveImpl(active: Boolean) {
    if (!isCloudMutationAllowed()) return
    FlameManager.setStreakShieldActive(getApplication(), active)
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val msg = when (currentLanguage.value) {
            "ar" -> if (active) "تم تفعيل درع السلسلة (إيقاف الخمول مؤقتاً)" else "تم إلغاء درع السلسلة (استئناف الخمول)"
            "fr" -> if (active) "Bouclier de série activé (pause inactivité)" else "Bouclier de série désactivé"
            else -> if (active) "Streak Shield Activated (Inactivity paused)" else "Streak Shield Deactivated"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.claimStationImpl(stationId: Int) {
    if (!isCloudMutationAllowed()) return
    val reward = RoadmapManager.claimStationReward(getApplication(), stationId)
    if (reward != null) {
        scheduleSubsystemsCloudSync()
        val lang = currentLanguage.value
        val localizedTitle = reward.getLocalizedTitle(lang)
        viewModelScope.launch {
            val msg = when (lang) {
                "ar" -> "تم جني مكافأة المحطة $stationId: $localizedTitle"
                "fr" -> "Récompense de la station $stationId réclamée : $localizedTitle"
                else -> "Station $stationId Reward Claimed: $localizedTitle"
            }
            emitMessage(msg)
        }
    }
}

internal fun IndividualViewModel.claimTaskRewardImpl(taskId: String) {
    if (!isCloudMutationAllowed()) return
    val success = RoadmapManager.claimTaskReward(getApplication(), taskId)
    if (success) {
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "تم جمع مكافأة المهمة وإضافة نقاط الـ XP بنجاح! ⚡"
                "fr" -> "Récompense collectée et XP ajouté avec succès ! ⚡"
                else -> "Task reward collected and XP awarded! ⚡"
            }
            emitMessage(msg)
        }
    }
}

internal fun IndividualViewModel.completeTaskImpl(taskId: String) {
    if (!isCloudMutationAllowed()) return
    val success = RoadmapManager.completeTask(getApplication(), taskId)
    if (success) {
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "تم إنجاز المهمة وحصد نقاط الـ XP بنجاح! ⚡"
                "fr" -> "Mission accomplie et XP récolté avec succès ! ⚡"
                else -> "Task Completed and XP awarded successfully! ⚡"
            }
            emitMessage(msg)
        }
    }
}

internal fun IndividualViewModel.toggleTaskCompletionLedgerImpl(taskId: String) {
    if (!isCloudMutationAllowed()) return
    val newCompletedState = RoadmapManager.toggleTaskCompletionPreservingXp(getApplication(), taskId)
    if (newCompletedState != null) {
        scheduleSubsystemsCloudSync()
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> if (newCompletedState) {
                    "تم تعيين المهمة كمنجزة مع الحفاظ الكامل على رصيد XP المكتسب ✓"
                } else {
                    "تمت إعادة المهمة إلى غير منجزة مع بقاء كامل XP المكتسب محفوظاً ↺"
                }
                "fr" -> if (newCompletedState) {
                    "Mission marquée terminée (XP acquis conservé intact) ✓"
                } else {
                    "Mission remise en attente (XP acquis conservé intact) ↺"
                }
                else -> if (newCompletedState) {
                    "Task marked completed (all earned XP kept intact) ✓"
                } else {
                    "Task marked uncompleted (all earned XP kept intact) ↺"
                }
            }
            emitMessage(msg)
        }
    }
}

internal fun IndividualViewModel.useSkipKeyForTaskImpl(taskId: String) {
    if (!isCloudMutationAllowed()) return
    val allTasks = RoadmapManager.dailyTasks.value + RoadmapManager.weeklyTasks.value + RoadmapManager.monthlyTasks.value + RoadmapManager.yearlyTasks.value
    val task = allTasks.find { it.id == taskId }
    if (task != null && !task.canBeSkipped) {
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "مهام الأبدية لا تقبل التجاوز بالمفاتيح! تتطلب إنجازاً فعلياً."
                "fr" -> "Les missions éternelles ne peuvent pas être passées avec des clés !"
                else -> "Eternal tasks cannot be skipped using keys! Real completion is required."
            }
            emitMessage(msg)
        }
        return
    }
    if (task != null && task.isLocked()) {
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "هذه المهمة قيد الانتظار حتى موعد منح المهام الجديد"
                "fr" -> "Cette mission attend le prochain cycle d'attribution"
                else -> "This task is waiting for its next cycle unlock window"
            }
            emitMessage(msg)
        }
        return
    }

    val success = RoadmapManager.useSkipKeyForTask(getApplication(), taskId)
    if (success) scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        if (success) {
            val msg = when (currentLanguage.value) {
                "ar" -> "تم استخدام مفتاح التجاوز وحصد نقاط الـ XP فورياً! 🔑"
                "fr" -> "Clé de passe utilisée et XP récolté immédiatement ! 🔑"
                else -> "Skip Key used and XP awarded instantly! 🔑"
            }
            emitMessage(msg)
        } else {
            val msg = when (currentLanguage.value) {
                "ar" -> "لا تملك مفتاح تجاوز مناسباً لهذه المهمة"
                "fr" -> "Aucune clé de passe correspondante disponible"
                else -> "No suitable skip key available for this task"
            }
            emitMessage(msg)
        }
    }
}

internal fun IndividualViewModel.resetAllGameLevelsToZeroImpl() {
    if (!isCloudMutationAllowed()) return
    val app = getApplication<Application>()
    viewModelScope.launch {
        val existingIds = withContext(Dispatchers.IO) {
            repository.getAllIndividualsList().map { it.id }.toSet()
        }
        RoadmapManager.resetAllLevelsToZero(app, existingIds)
        FlameManager.resetAllLevelsToZero(app)
        ProfileManager.resetAllProgressToZero(app)
        scheduleSubsystemsCloudSync()
        val msg = when (currentLanguage.value) {
            "ar" -> "تم تصفير كافة المستويات والمخزون وإعادة قفل الألقاب والأفاتارات إلى حالتها الأولية (مع الحفاظ على الأفراد وسجلات السترايك)!"
            "fr" -> "Tous les niveaux, consommables, titres et avatars ont été réinitialisés à l'état initial (individus et strikes conservés) !"
            else -> "All game levels, consumables, titles & avatars reset to initial state (individuals & strike logs preserved)!"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.resetTitleForReGrindImpl(titleId: Int) {
    if (!isCloudMutationAllowed()) return
    val app = getApplication<Application>()
    val target = ProfileManager.resetTitleForReGrind(app, titleId) ?: return
    scheduleSubsystemsCloudSync()
    val titleSpec = if (titleId == ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) {
        ProfileMasterInventory.MILESTONE_PEAK_TITLE
    } else {
        ProfileMasterInventory.MASTER_TITLES.find { it.id == titleId }
    }
    val titleName = titleSpec?.getLocalizedTitle(currentLanguage.value).orEmpty()
    viewModelScope.launch {
        val msg = when (currentLanguage.value) {
            "ar" -> if (titleId == ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) {
                "تم تصفير اللقب «$titleName»! اكسب ${target.requiredGain} نقطة شعلة وبلغ 20,000 لاستعادته."
            } else {
                "تم تصفير اللقب «$titleName»! اجمع ${target.requiredGain} XP جديدة لاستعادته."
            }
            "fr" -> if (titleId == ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) {
                "Titre « $titleName » réinitialisé ! Gagnez ${target.requiredGain} pts de flamme à 20 000 pts."
            } else {
                "Titre « $titleName » réinitialisé ! Gagnez ${target.requiredGain} XP pour le regagner."
            }
            else -> if (titleId == ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) {
                "Title \"$titleName\" reset! Gain ${target.requiredGain} flame pts (at 20k+) to re-unlock."
            } else {
                "Title \"$titleName\" reset! Earn ${target.requiredGain} XP to re-unlock."
            }
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.claimPastTitleImpl(titleId: Int) {
    if (!isCloudMutationAllowed()) return
    val app = getApplication<Application>()
    val strikeThreshold = when (titleId) {
        ProfileMasterInventory.TITLE_ID_TRIPLE_SAME_STRIKER -> 3
        ProfileMasterInventory.TITLE_ID_QUAD_SAME_STRIKER -> 4
        ProfileMasterInventory.TITLE_ID_PENTA_SAME_STRIKER -> 5
        else -> null
    }

    val matchedStrikerName = if (strikeThreshold != null) {
        val events = allStrikeEventsUnlimited.value.ifEmpty { allStrikeEvents.value }
        val bestSameDayEventGroup = events
            .filter { it.individualName.isNotBlank() }
            .groupBy { ev ->
                val key = if (ev.individualId > 0L) "id:${ev.individualId}" else "name:${ev.individualName.trim().lowercase(Locale.ROOT)}"
                ev.date to key
            }
            .values
            .mapNotNull { group ->
                val totalCount = group.sumOf { it.count.coerceAtLeast(1) }
                if (totalCount >= strikeThreshold) {
                    val displayName = group.lastOrNull { it.individualName.isNotBlank() }?.individualName?.trim().orEmpty()
                    val dateStr = group.maxOfOrNull { it.date }.orEmpty()
                    Triple(dateStr, totalCount, displayName)
                } else null
            }
            .maxWithOrNull(compareBy<Triple<String, Int, String>> { it.first }.thenBy { it.second })

        bestSameDayEventGroup?.third?.takeIf { it.isNotBlank() }
            ?: allIndividuals.value
                .filter { it.strikeCount >= strikeThreshold && it.fullName.isNotBlank() }
                .maxByOrNull { it.strikeCount }
                ?.fullName
                ?.trim()
    } else null

    val claimed = ProfileManager.claimPastTitle(app, titleId, matchedStrikerName) ?: return
    scheduleSubsystemsCloudSync()
    val titleName = claimed.getLocalizedTitle(currentLanguage.value)
    val frameName = TitleFrameCatalog.frameForTitle(claimed).getLocalizedFrameName(currentLanguage.value)
    viewModelScope.launch {
        val msg = when (currentLanguage.value) {
            "ar" -> "تمت المطالبة بـ «$titleName» وإطار «$frameName» بنجاح!"
            "fr" -> "Titre « $titleName » et cadre « $frameName » réclamés !"
            else -> "Claimed \"$titleName\" & frame \"$frameName\"!"
        }
        emitMessage(msg)
    }
}
