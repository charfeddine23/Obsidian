package com.example.data.profile

import android.content.Context
import com.example.data.flame.FlameManager
import com.example.data.local.safeGetString
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.TaskPools
import com.example.data.withStateLock

/**
 * Retroactively claims & unlocks any locked title (including special challenge frames)
 * when the user holds it for 10 seconds to recover past achievements.
 */
internal fun ProfileManager.claimPastTitleImpl(
    context: Context,
    titleId: Int,
    strikerName: String? = null
): TitleItem? = withStateLock {
    init(context)
    val spec = findTitleSpec(titleId) ?: return@withStateLock null
    val prefs = getPrefs(context)

    if (_titleRegrindTargets.value.containsKey(spec.id)) {
        val updatedTargets = _titleRegrindTargets.value.toMutableMap().apply { remove(spec.id) }
        _titleRegrindTargets.value = updatedTargets
        prefs.edit().apply {
            if (updatedTargets.isNotEmpty()) {
                putString(KEY_TITLE_REGRIND_TARGETS_JSON, regrindTargetsToJson(updatedTargets).toString())
            } else {
                remove(KEY_TITLE_REGRIND_TARGETS_JSON)
            }
            apply()
        }
    }

    val trimmedStriker = strikerName?.trim().orEmpty()
    if (
        trimmedStriker.isNotBlank() &&
        spec.id in listOf(
            ProfileMasterInventory.TITLE_ID_TRIPLE_SAME_STRIKER,
            ProfileMasterInventory.TITLE_ID_QUAD_SAME_STRIKER,
            ProfileMasterInventory.TITLE_ID_PENTA_SAME_STRIKER
        ) &&
        _specialTitleStrikerNames.value[spec.id] != trimmedStriker
    ) {
        val updatedNames = _specialTitleStrikerNames.value.toMutableMap().apply {
            put(spec.id, trimmedStriker)
        }
        _specialTitleStrikerNames.value = updatedNames
        prefs.edit()
            .putString(KEY_SPECIAL_TITLE_STRIKER_NAMES_JSON, specialStrikerNamesToJson(updatedNames).toString())
            .apply()
    }

    unlockTitle(context, spec.id)
    spec
}

/**
 * Resets an unlocked title back to Locked so the user can re-grind for it cleanly.
 * Should ONLY be invoked from the Profile Titles long-press (10s) gesture.
 */
internal fun ProfileManager.resetTitleForReGrindImpl(context: Context, titleId: Int): TitleRegrindTarget? = withStateLock {
    init(context)
    if (!_unlockedTitleIds.value.contains(titleId)) return@withStateLock null
    val titleSpec = findTitleSpec(titleId) ?: return@withStateLock null

    RoadmapManager.init(context)
    FlameManager.init(context)

    val target = if (titleSpec.id == ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) {
        val baselineFlame = FlameManager.totalPointsGained.value
            .toLong()
            .coerceAtLeast(0L)
        TitleRegrindTarget(
            titleId = titleSpec.id,
            baselineProgress = baselineFlame,
            requiredGain = ProfileManager.MILESTONE_PEAK_REGRIND_FLAME_GAIN
        )
    } else {
        val station = titleSpec.unlockStation ?: 1
        val baselineXp = RoadmapManager.totalXp.value.coerceAtLeast(0L)
        val reqXp = TaskPools.getRequiredXpForStation(station)
            .coerceAtLeast(TaskPools.ROADMAP_LEVEL_1_XP)
        TitleRegrindTarget(
            titleId = titleSpec.id,
            baselineProgress = baselineXp,
            requiredGain = reqXp
        )
    }

    val updatedUnlocked = _unlockedTitleIds.value.toMutableSet().apply { remove(titleId) }
    _unlockedTitleIds.value = updatedUnlocked

    val updatedTargets = _titleRegrindTargets.value.toMutableMap().apply {
        put(titleId, target)
    }
    _titleRegrindTargets.value = updatedTargets

    val prefs = getPrefs(context)
    val currentTitleMode = prefs.safeGetString(KEY_TITLE_OVERRIDE_MODE, TITLE_MODE_AUTO) ?: TITLE_MODE_AUTO
    val newEquipped = when {
        currentTitleMode == TITLE_MODE_DISABLED -> ProfileMasterInventory.NO_TITLE_PLACEHOLDER
        _equippedTitle.value.id != titleId && updatedUnlocked.contains(_equippedTitle.value.id) -> _equippedTitle.value
        else -> strongestTitleForUnlocked(updatedUnlocked)
    }
    val titleResetToAuto = _equippedTitle.value.id == titleId
    _equippedTitle.value = newEquipped

    val currentMode = prefs.safeGetString(KEY_FRAME_OVERRIDE_MODE, FRAME_MODE_AUTO) ?: FRAME_MODE_AUTO
    val nextFrame = if (currentMode == FRAME_MODE_DISABLED) {
        ProfileMasterInventory.NO_TITLE_PLACEHOLDER
    } else if (_equippedFrameTitle.value.id == titleId || !_unlockedTitleIds.value.contains(_equippedFrameTitle.value.id)) {
        strongestTitleForUnlocked(updatedUnlocked)
    } else {
        _equippedFrameTitle.value
    }
    _equippedFrameTitle.value = nextFrame

    prefs.edit().apply {
        putStringSet(KEY_UNLOCKED_TITLES, updatedUnlocked.map { it.toString() }.toSet())
        if (newEquipped.id > 0) {
            putInt(KEY_EQUIPPED_TITLE_ID, newEquipped.id)
        } else {
            remove(KEY_EQUIPPED_TITLE_ID)
        }
        if (titleResetToAuto && currentTitleMode != TITLE_MODE_DISABLED) {
            putString(KEY_TITLE_OVERRIDE_MODE, TITLE_MODE_AUTO)
        }
        putString(KEY_TITLE_REGRIND_TARGETS_JSON, regrindTargetsToJson(updatedTargets).toString())
        if (currentMode != FRAME_MODE_DISABLED && nextFrame.id == strongestTitleForUnlocked(updatedUnlocked).id && currentMode == FRAME_MODE_AUTO) {
            putString(KEY_FRAME_OVERRIDE_MODE, FRAME_MODE_AUTO)
            remove(KEY_EQUIPPED_FRAME_TITLE_ID)
        }
        apply()
    }

    target
}

/**
 * Checks whether any titles reset for re-grind have met their newly earned XP target.
 */
internal fun ProfileManager.onTotalXpUpdatedImpl(context: Context, currentTotalXp: Long) = withStateLock {
    init(context)
    val targets = _titleRegrindTargets.value
    if (targets.isEmpty()) return@withStateLock

    var modified = false
    val updatedTargets = targets.toMutableMap()
    val titlesToUnlock = mutableListOf<Int>()

    for ((titleId, target) in targets) {
        if (titleId == ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) continue
        if (currentTotalXp < target.baselineProgress) {
            updatedTargets[titleId] = target.copy(baselineProgress = currentTotalXp.coerceAtLeast(0L))
            modified = true
            continue
        }
        val gained = currentTotalXp - target.baselineProgress
        if (gained >= target.requiredGain) {
            updatedTargets.remove(titleId)
            titlesToUnlock.add(titleId)
            modified = true
        }
    }

    if (modified) {
        _titleRegrindTargets.value = updatedTargets
        getPrefs(context).edit()
            .putString(KEY_TITLE_REGRIND_TARGETS_JSON, regrindTargetsToJson(updatedTargets).toString())
            .apply()
    }
    titlesToUnlock.forEach { tid -> unlockTitle(context, tid) }
}

/**
 * Called whenever Flame score hits 20,000 points or flame points accrue.
 * Unlocks the exclusive peak milestone title "سيد الجمر التائب", respecting any active re-grind challenge.
 */
internal fun ProfileManager.checkMilestonePeakUnlockImpl(
    context: Context,
    flameScore: Double,
    totalGainedPoints: Double = 0.0
): Boolean = withStateLock {
    init(context)
    val peakId = ProfileMasterInventory.MILESTONE_PEAK_TITLE.id
    if (_unlockedTitleIds.value.contains(peakId)) return@withStateLock false

    val activeTarget = _titleRegrindTargets.value[peakId]
    if (activeTarget != null) {
        val currentTotalGained = totalGainedPoints.toLong().coerceAtLeast(0L)
        if (currentTotalGained < activeTarget.baselineProgress) {
            val updated = _titleRegrindTargets.value.toMutableMap().apply {
                put(peakId, activeTarget.copy(baselineProgress = currentTotalGained))
            }
            _titleRegrindTargets.value = updated
            getPrefs(context).edit()
                .putString(KEY_TITLE_REGRIND_TARGETS_JSON, regrindTargetsToJson(updated).toString())
                .apply()
            return@withStateLock false
        }
        val gained = currentTotalGained - activeTarget.baselineProgress
        if (flameScore >= 20000.0 && gained >= activeTarget.requiredGain) {
            val updated = _titleRegrindTargets.value.toMutableMap().apply { remove(peakId) }
            _titleRegrindTargets.value = updated
            getPrefs(context).edit()
                .putString(KEY_TITLE_REGRIND_TARGETS_JSON, regrindTargetsToJson(updated).toString())
                .apply()
            unlockTitle(context, peakId)
            return@withStateLock true
        }
        return@withStateLock false
    }

    if (flameScore >= 20000.0) {
        unlockTitle(context, peakId)
        return@withStateLock true
    }
    false
}
