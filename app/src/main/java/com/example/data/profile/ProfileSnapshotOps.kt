package com.example.data.profile

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.data.local.safeGetBoolean
import com.example.data.local.safeGetInt
import com.example.data.local.safeGetLong
import com.example.data.local.safeGetString
import com.example.data.withStateLock
import org.json.JSONArray
import org.json.JSONObject

/**
 * Resets consumables (potions, active potion effects, and skip-keys) to zero,
 * and clears/locks all unlocked Titles and Avatars back to their initial starter state.
 */
internal fun ProfileManager.resetAllProgressToZeroImpl(context: Context) = withStateLock {
    init(context)

    val initialAvatar = ProfileMasterInventory.MASTER_AVATARS.first()
    val initialTitle = ProfileMasterInventory.MASTER_TITLES.first()

    _equippedAvatar.value = initialAvatar
    _equippedTitle.value = initialTitle
    _equippedFrameTitle.value = initialTitle
    _useGoogleAccountPhoto.value = true
    _unlockedAvatarIds.value = setOf(initialAvatar.id)
    _unlockedTitleIds.value = setOf(initialTitle.id)
    _titleRegrindTargets.value = emptyMap()
    _specialTitleStrikerNames.value = emptyMap()

    _pulseElixirCount.value = 0
    _shadowSerumCount.value = 0
    _gabrielDropletCount.value = 0
    _cryoInfusionCount.value = 0
    _eternalRebirthCount.value = 0

    _pulseElixirUsesLeft.value = 0
    _shadowSerumExpiresAt.value = null
    _gabrielDropletExpiresAt.value = null
    _hasCryoBuffArmed.value = false
    _hasRebirthImmunity.value = false

    _woodenKeysCount.value = 0
    _bronzeKeysCount.value = 0
    _silverKeysCount.value = 0

    getPrefs(context).edit()
        .putString(KEY_EQUIPPED_AVATAR_ID, initialAvatar.id)
        .putBoolean(KEY_USE_GOOGLE_PHOTO, true)
        .putInt(KEY_EQUIPPED_TITLE_ID, initialTitle.id)
        .putString(KEY_TITLE_OVERRIDE_MODE, TITLE_MODE_AUTO)
        .putString(KEY_FRAME_OVERRIDE_MODE, FRAME_MODE_AUTO)
        .remove(KEY_EQUIPPED_FRAME_TITLE_ID)
        .putStringSet(KEY_UNLOCKED_AVATARS, setOf(initialAvatar.id))
        .putStringSet(KEY_UNLOCKED_TITLES, setOf(initialTitle.id.toString()))
        .remove(KEY_TITLE_REGRIND_TARGETS_JSON)
        .remove(KEY_SPECIAL_TITLE_STRIKER_NAMES_JSON)
        .putInt(KEY_POTION_PULSE_ELIXIR, 0)
        .putInt(KEY_POTION_SHADOW_SERUM, 0)
        .putInt(KEY_POTION_GABRIEL_DROPLET, 0)
        .putInt(KEY_POTION_CRYO_INFUSION, 0)
        .putInt(KEY_POTION_ETERNAL_REBIRTH, 0)
        .putInt(KEY_PULSE_ELIXIR_USES_LEFT, 0)
        .remove(KEY_SHADOW_SERUM_EXPIRES_AT)
        .remove(KEY_GABRIEL_DROPLET_EXPIRES_AT)
        .remove(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT)
        .putBoolean(KEY_HAS_CRYO_BUFF_ARMED, false)
        .putBoolean(KEY_HAS_REBIRTH_ACTIVE, false)
        .putInt(KEY_KEYS_WOODEN, 0)
        .putInt(KEY_KEYS_BRONZE, 0)
        .putInt(KEY_KEYS_SILVER, 0)
        .putInt(KEY_GLACIAL_CONTROL_ACTIONS_COUNT, 0)
        .putInt(KEY_MIDNIGHT_STRIKE_COUNT, 0)
        .putBoolean(KEY_HAS_PENDING_OVERLOAD_RECOVERY, false)
        .apply()
}

internal fun ProfileManager.exportSnapshotImpl(context: Context): JSONObject = withStateLock {
    init(context)
    val prefs = getPrefs(context)
    JSONObject().apply {
        put("userName", _userName.value)
        put("equippedAvatarId", _equippedAvatar.value.id)
        put("equippedTitleId", _equippedTitle.value.id)
        put("titleOverrideMode", prefs.safeGetString(KEY_TITLE_OVERRIDE_MODE, TITLE_MODE_AUTO) ?: TITLE_MODE_AUTO)
        put("frameOverrideMode", prefs.safeGetString(KEY_FRAME_OVERRIDE_MODE, FRAME_MODE_AUTO) ?: FRAME_MODE_AUTO)
        put("equippedFrameTitleId", _equippedFrameTitle.value.id)
        put("useGoogleAccountPhoto", _useGoogleAccountPhoto.value)
        _googlePhotoUrl.value?.let { put("googlePhotoUrl", it) }
        put("unlockedAvatarIds", JSONArray(_unlockedAvatarIds.value.sorted()))
        put("unlockedTitleIds", JSONArray(_unlockedTitleIds.value.sorted()))
        put("titleRegrindTargets", regrindTargetsToJson(_titleRegrindTargets.value))
        put("specialTitleStrikerNames", specialStrikerNamesToJson(_specialTitleStrikerNames.value))

        put("pulseElixirCount", _pulseElixirCount.value)
        put("shadowSerumCount", _shadowSerumCount.value)
        put("gabrielDropletCount", _gabrielDropletCount.value)
        put("cryoInfusionCount", _cryoInfusionCount.value)
        put("eternalRebirthCount", _eternalRebirthCount.value)

        put("pulseElixirUsesLeft", _pulseElixirUsesLeft.value)
        put("shadowSerumExpiresAt", _shadowSerumExpiresAt.value ?: 0L)
        put("gabrielDropletExpiresAt", _gabrielDropletExpiresAt.value ?: 0L)
        put("cryoInfusionAutoExpiresAt", prefs.safeGetLong(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT, 0L))
        put("hasCryoBuffArmed", _hasCryoBuffArmed.value)
        put("hasRebirthImmunity", _hasRebirthImmunity.value)

        put("woodenKeysCount", _woodenKeysCount.value)
        put("bronzeKeysCount", _bronzeKeysCount.value)
        put("silverKeysCount", _silverKeysCount.value)
        put("glacialControlActionsCount", prefs.safeGetInt(KEY_GLACIAL_CONTROL_ACTIONS_COUNT, 0))
        put("midnightStrikeCount", prefs.safeGetInt(KEY_MIDNIGHT_STRIKE_COUNT, 0))
        put("hasPendingOverloadRecovery", prefs.safeGetBoolean(KEY_HAS_PENDING_OVERLOAD_RECOVERY, false))
    }
}

internal fun ProfileManager.restoreSnapshotImpl(context: Context, json: JSONObject, replaceExisting: Boolean) = withStateLock {
    init(context)
    val prefs = getPrefs(context)
    val now = System.currentTimeMillis()

    val importedName = json.optString("userName", "").trim().ifBlank { _userName.value }
    val importedAvatarsArr = json.optJSONArray("unlockedAvatarIds")
    val importedAvatars = mutableSetOf("av_core_node")
    if (importedAvatarsArr != null) {
        for (i in 0 until importedAvatarsArr.length()) {
            importedAvatarsArr.optString(i).takeIf { it.isNotBlank() }?.let { importedAvatars.add(it) }
        }
    }
    val importedTitlesArr = json.optJSONArray("unlockedTitleIds")
    val importedTitles = if (importedTitlesArr != null) {
        mutableSetOf<Int>().apply {
            for (i in 0 until importedTitlesArr.length()) {
                val tid = importedTitlesArr.optInt(i, -1)
                if (tid > 0) add(tid)
            }
        }
    } else {
        mutableSetOf(1)
    }

    val importedRegrindMap = parseRegrindTargets(json.optJSONArray("titleRegrindTargets")?.toString())
    val importedSpecialNames = parseSpecialStrikerNames(json.optJSONObject("specialTitleStrikerNames")?.toString())

    val finalAvatars = if (replaceExisting) importedAvatars else (_unlockedAvatarIds.value + importedAvatars)
    val finalTitles = if (replaceExisting) importedTitles else (_unlockedTitleIds.value + importedTitles)
    val finalRegrindTargets = if (replaceExisting) {
        importedRegrindMap.filterKeys { !finalTitles.contains(it) }
    } else {
        (_titleRegrindTargets.value + importedRegrindMap).filterKeys { !finalTitles.contains(it) }
    }
    val finalSpecialNames = if (replaceExisting) {
        importedSpecialNames.filterKeys { finalTitles.contains(it) }
    } else {
        (_specialTitleStrikerNames.value + importedSpecialNames).filterKeys { finalTitles.contains(it) }
    }

    val eqAvId = json.optString("equippedAvatarId", _equippedAvatar.value.id)
    val resolvedAvatar = ProfileMasterInventory.MASTER_AVATARS.find { it.id == eqAvId && finalAvatars.contains(it.id) }
        ?: ProfileMasterInventory.MASTER_AVATARS.first()

    val strongestResolvedTitle = strongestTitleForUnlocked(finalTitles)
    val importedTitleMode = json.optString("titleOverrideMode", "").ifBlank { TITLE_MODE_AUTO }
    val importedTitleId = json.optInt("equippedTitleId", strongestResolvedTitle.id)
    val resolvedTitleMode = when (importedTitleMode) {
        TITLE_MODE_DISABLED -> TITLE_MODE_DISABLED
        TITLE_MODE_MANUAL -> if (finalTitles.contains(importedTitleId)) TITLE_MODE_MANUAL else TITLE_MODE_AUTO
        else -> TITLE_MODE_AUTO
    }
    val resolvedTitle = when (resolvedTitleMode) {
        TITLE_MODE_DISABLED -> ProfileMasterInventory.NO_TITLE_PLACEHOLDER
        TITLE_MODE_MANUAL -> findTitleSpec(importedTitleId) ?: strongestResolvedTitle
        else -> strongestResolvedTitle
    }

    val importedFrameMode = json.optString("frameOverrideMode", "").ifBlank { FRAME_MODE_AUTO }
    val importedFrameId = json.optInt("equippedFrameTitleId", strongestResolvedTitle.id)
    val resolvedFrameMode = when (importedFrameMode) {
        FRAME_MODE_DISABLED -> FRAME_MODE_DISABLED
        FRAME_MODE_MANUAL -> if (finalTitles.contains(importedFrameId)) FRAME_MODE_MANUAL else FRAME_MODE_AUTO
        else -> FRAME_MODE_AUTO
    }
    val resolvedFrameTitle = when (resolvedFrameMode) {
        FRAME_MODE_DISABLED -> ProfileMasterInventory.NO_TITLE_PLACEHOLDER
        FRAME_MODE_MANUAL -> findTitleSpec(importedFrameId) ?: strongestResolvedTitle
        else -> strongestResolvedTitle
    }

    val pulse = if (replaceExisting) json.optInt("pulseElixirCount", 0) else maxOf(_pulseElixirCount.value, json.optInt("pulseElixirCount", 0))
    val shadow = if (replaceExisting) json.optInt("shadowSerumCount", 0) else maxOf(_shadowSerumCount.value, json.optInt("shadowSerumCount", 0))
    val gabriel = if (replaceExisting) json.optInt("gabrielDropletCount", 0) else maxOf(_gabrielDropletCount.value, json.optInt("gabrielDropletCount", 0))
    val cryo = if (replaceExisting) json.optInt("cryoInfusionCount", 0) else maxOf(_cryoInfusionCount.value, json.optInt("cryoInfusionCount", 0))
    val eternal = if (replaceExisting) json.optInt("eternalRebirthCount", 0) else maxOf(_eternalRebirthCount.value, json.optInt("eternalRebirthCount", 0))

    val pulseUses = if (replaceExisting) json.optInt("pulseElixirUsesLeft", 0) else maxOf(_pulseElixirUsesLeft.value, json.optInt("pulseElixirUsesLeft", 0))
    val rawShadowExp = json.optLong("shadowSerumExpiresAt", 0L)
    val shadowExp = if (replaceExisting) rawShadowExp else maxOf(_shadowSerumExpiresAt.value ?: 0L, rawShadowExp)
    val rawGabrielExp = json.optLong("gabrielDropletExpiresAt", 0L)
    val gabrielExp = if (replaceExisting) rawGabrielExp else maxOf(_gabrielDropletExpiresAt.value ?: 0L, rawGabrielExp)
    val rawCryoAutoExp = json.optLong("cryoInfusionAutoExpiresAt", 0L)
    val cryoAutoExp = if (replaceExisting) {
        rawCryoAutoExp
    } else {
        maxOf(prefs.safeGetLong(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT, 0L), rawCryoAutoExp)
    }

    val cryoArmed = if (replaceExisting) json.optBoolean("hasCryoBuffArmed", false) else (_hasCryoBuffArmed.value || json.optBoolean("hasCryoBuffArmed", false))
    val rebirthImmune = if (replaceExisting) json.optBoolean("hasRebirthImmunity", false) else (_hasRebirthImmunity.value || json.optBoolean("hasRebirthImmunity", false))

    val wooden = if (replaceExisting) json.optInt("woodenKeysCount", 0) else maxOf(_woodenKeysCount.value, json.optInt("woodenKeysCount", 0))
    val bronze = if (replaceExisting) json.optInt("bronzeKeysCount", 0) else maxOf(_bronzeKeysCount.value, json.optInt("bronzeKeysCount", 0))
    val silver = if (replaceExisting) json.optInt("silverKeysCount", 0) else maxOf(_silverKeysCount.value, json.optInt("silverKeysCount", 0))
    val glacialCount = if (replaceExisting) json.optInt("glacialControlActionsCount", 0) else maxOf(prefs.safeGetInt(KEY_GLACIAL_CONTROL_ACTIONS_COUNT, 0), json.optInt("glacialControlActionsCount", 0))
    val midnightCount = if (replaceExisting) json.optInt("midnightStrikeCount", 0) else maxOf(prefs.safeGetInt(KEY_MIDNIGHT_STRIKE_COUNT, 0), json.optInt("midnightStrikeCount", 0))
    val pendingOverloadRecovery = if (replaceExisting) json.optBoolean("hasPendingOverloadRecovery", false) else (prefs.safeGetBoolean(KEY_HAS_PENDING_OVERLOAD_RECOVERY, false) || json.optBoolean("hasPendingOverloadRecovery", false))

    val resolvedUseGooglePhoto = if (json.has("useGoogleAccountPhoto")) {
        json.optBoolean("useGoogleAccountPhoto", true)
    } else if (replaceExisting) {
        true
    } else {
        _useGoogleAccountPhoto.value
    }
    val importedPhotoUrl = normalizeGooglePhotoUrl(json.optString("googlePhotoUrl", ""))
    val resolvedGooglePhotoUrl = if (json.has("googlePhotoUrl") && importedPhotoUrl != null) {
        importedPhotoUrl
    } else if (replaceExisting && json.has("googlePhotoUrl")) {
        null
    } else {
        _googlePhotoUrl.value ?: importedPhotoUrl
    }

    _userName.value = importedName
    _unlockedAvatarIds.value = finalAvatars
    _unlockedTitleIds.value = finalTitles
    _titleRegrindTargets.value = finalRegrindTargets
    _specialTitleStrikerNames.value = finalSpecialNames
    _equippedAvatar.value = resolvedAvatar
    _equippedTitle.value = resolvedTitle
    _equippedFrameTitle.value = resolvedFrameTitle
    _useGoogleAccountPhoto.value = resolvedUseGooglePhoto
    _googlePhotoUrl.value = resolvedGooglePhotoUrl

    _pulseElixirCount.value = pulse.coerceIn(0, 3)
    _shadowSerumCount.value = shadow.coerceIn(0, 3)
    _gabrielDropletCount.value = gabriel.coerceIn(0, 3)
    _cryoInfusionCount.value = cryo.coerceIn(0, 3)
    _eternalRebirthCount.value = eternal.coerceIn(0, 3)

    _pulseElixirUsesLeft.value = pulseUses.coerceAtLeast(0)
    _shadowSerumExpiresAt.value = if (shadowExp > now) shadowExp else null
    _gabrielDropletExpiresAt.value = if (gabrielExp > now) gabrielExp else null
    _hasCryoBuffArmed.value = cryoArmed
    _hasRebirthImmunity.value = rebirthImmune

    _woodenKeysCount.value = wooden.coerceIn(0, 30)
    _bronzeKeysCount.value = bronze.coerceIn(0, 30)
    _silverKeysCount.value = silver.coerceIn(0, 30)

    prefs.edit().apply {
        putString(KEY_USER_NAME, _userName.value)
        putStringSet(KEY_UNLOCKED_AVATARS, _unlockedAvatarIds.value)
        putStringSet(KEY_UNLOCKED_TITLES, _unlockedTitleIds.value.map { it.toString() }.toSet())
        if (finalRegrindTargets.isNotEmpty()) {
            putString(KEY_TITLE_REGRIND_TARGETS_JSON, regrindTargetsToJson(finalRegrindTargets).toString())
        } else {
            remove(KEY_TITLE_REGRIND_TARGETS_JSON)
        }
        if (finalSpecialNames.isNotEmpty()) {
            putString(KEY_SPECIAL_TITLE_STRIKER_NAMES_JSON, specialStrikerNamesToJson(finalSpecialNames).toString())
        } else {
            remove(KEY_SPECIAL_TITLE_STRIKER_NAMES_JSON)
        }
        putString(KEY_EQUIPPED_AVATAR_ID, resolvedAvatar.id)
        putInt(KEY_EQUIPPED_TITLE_ID, resolvedTitle.id)
        putString(KEY_TITLE_OVERRIDE_MODE, resolvedTitleMode)
        putString(KEY_FRAME_OVERRIDE_MODE, resolvedFrameMode)
        if (resolvedFrameMode == FRAME_MODE_MANUAL) {
            putInt(KEY_EQUIPPED_FRAME_TITLE_ID, resolvedFrameTitle.id)
        } else {
            remove(KEY_EQUIPPED_FRAME_TITLE_ID)
        }
        putBoolean(KEY_USE_GOOGLE_PHOTO, resolvedUseGooglePhoto)
        if (resolvedGooglePhotoUrl != null) {
            putString(KEY_GOOGLE_PHOTO_URL, resolvedGooglePhotoUrl)
        } else {
            remove(KEY_GOOGLE_PHOTO_URL)
        }
        putInt(KEY_POTION_PULSE_ELIXIR, _pulseElixirCount.value)
        putInt(KEY_POTION_SHADOW_SERUM, _shadowSerumCount.value)
        putInt(KEY_POTION_GABRIEL_DROPLET, _gabrielDropletCount.value)
        putInt(KEY_POTION_CRYO_INFUSION, _cryoInfusionCount.value)
        putInt(KEY_POTION_ETERNAL_REBIRTH, _eternalRebirthCount.value)
        putInt(KEY_PULSE_ELIXIR_USES_LEFT, _pulseElixirUsesLeft.value)
        val shadowExpires = _shadowSerumExpiresAt.value
        val gabrielExpires = _gabrielDropletExpiresAt.value
        if (shadowExpires != null) putLong(KEY_SHADOW_SERUM_EXPIRES_AT, shadowExpires) else remove(KEY_SHADOW_SERUM_EXPIRES_AT)
        if (gabrielExpires != null) putLong(KEY_GABRIEL_DROPLET_EXPIRES_AT, gabrielExpires) else remove(KEY_GABRIEL_DROPLET_EXPIRES_AT)
        if (cryoAutoExp > 0L) putLong(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT, cryoAutoExp) else remove(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT)
        putBoolean(KEY_HAS_CRYO_BUFF_ARMED, _hasCryoBuffArmed.value)
        putBoolean(KEY_HAS_REBIRTH_ACTIVE, _hasRebirthImmunity.value)
        putInt(KEY_KEYS_WOODEN, _woodenKeysCount.value)
        putInt(KEY_KEYS_BRONZE, _bronzeKeysCount.value)
        putInt(KEY_KEYS_SILVER, _silverKeysCount.value)
        putInt(KEY_GLACIAL_CONTROL_ACTIONS_COUNT, glacialCount.coerceAtLeast(0))
        putInt(KEY_MIDNIGHT_STRIKE_COUNT, midnightCount.coerceAtLeast(0))
        putBoolean(KEY_HAS_PENDING_OVERLOAD_RECOVERY, pendingOverloadRecovery)
        apply()
    }
}

internal fun ProfileManager.resolveEquippedFrameTitle(
    prefs: SharedPreferences,
    unlockedIds: Set<Int>,
    strongestTitle: TitleItem
): TitleItem {
    val mode = prefs.safeGetString(KEY_FRAME_OVERRIDE_MODE, FRAME_MODE_AUTO) ?: FRAME_MODE_AUTO
    return when (mode) {
        FRAME_MODE_DISABLED -> ProfileMasterInventory.NO_TITLE_PLACEHOLDER
        FRAME_MODE_MANUAL -> {
            val frameId = prefs.safeGetInt(KEY_EQUIPPED_FRAME_TITLE_ID, strongestTitle.id)
            if (unlockedIds.contains(frameId)) findTitleSpec(frameId) ?: strongestTitle else strongestTitle
        }
        else -> strongestTitle
    }
}

internal fun findTitleSpec(titleId: Int): TitleItem? = when (titleId) {
    ProfileMasterInventory.MILESTONE_PEAK_TITLE.id -> ProfileMasterInventory.MILESTONE_PEAK_TITLE
    else -> ProfileMasterInventory.MASTER_TITLES.find { it.id == titleId }
        ?: ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES.find { it.id == titleId }
}

internal fun parseRegrindTargets(rawJson: String?): Map<Int, TitleRegrindTarget> {
    if (rawJson.isNullOrBlank()) return emptyMap()
    return try {
        val arr = JSONArray(rawJson)
        val result = mutableMapOf<Int, TitleRegrindTarget>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val titleId = obj.optInt("titleId", -1)
            val baseline = obj.optLong("baselineProgress", 0L).coerceAtLeast(0L)
            val required = obj.optLong("requiredGain", 0L)
            if (titleId > 0 && required > 0L) {
                result[titleId] = TitleRegrindTarget(
                    titleId = titleId,
                    baselineProgress = baseline,
                    requiredGain = required
                )
            }
        }
        result
    } catch (e: Exception) {
        Log.w("ProfileManager", "Failed to parse regrind targets (${e.javaClass.simpleName})")
        emptyMap()
    }
}

internal fun regrindTargetsToJson(map: Map<Int, TitleRegrindTarget>): JSONArray {
    val arr = JSONArray()
    map.values.sortedBy { it.titleId }.forEach { target ->
        arr.put(JSONObject().apply {
            put("titleId", target.titleId)
            put("baselineProgress", target.baselineProgress)
            put("requiredGain", target.requiredGain)
        })
    }
    return arr
}

internal fun parseSpecialStrikerNames(rawJson: String?): Map<Int, String> {
    if (rawJson.isNullOrBlank()) return emptyMap()
    return try {
        val obj = JSONObject(rawJson)
        val result = mutableMapOf<Int, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val titleId = k.toIntOrNull() ?: continue
            val name = obj.optString(k, "").trim()
            if (name.isNotBlank()) {
                result[titleId] = name
            }
        }
        result
    } catch (e: Exception) {
        Log.w("ProfileManager", "Failed to parse special title striker names (${e.javaClass.simpleName})")
        emptyMap()
    }
}

internal fun specialStrikerNamesToJson(map: Map<Int, String>): JSONObject {
    val obj = JSONObject()
    map.entries.sortedBy { it.key }.forEach { (titleId, name) ->
        val trimmed = name.trim()
        if (trimmed.isNotBlank()) {
            obj.put(titleId.toString(), trimmed)
        }
    }
    return obj
}

internal fun normalizeGooglePhotoUrl(rawUrl: String?): String? {
    val trimmed = rawUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
    if (!trimmed.startsWith("https://", ignoreCase = true) &&
        !trimmed.startsWith("http://", ignoreCase = true)
    ) {
        return null
    }
    return if (trimmed.contains("googleusercontent.com", ignoreCase = true) &&
        trimmed.endsWith("=s96-c")
    ) {
        trimmed.removeSuffix("=s96-c") + "=s256-c"
    } else {
        trimmed
    }
}

/**
 * Clears all cached local Profile state in memory and SharedPreferences when offline
 * so zero personal or progression data renders without internet.
 */
internal fun ProfileManager.clearForOfflineStateImpl(context: Context) = withStateLock {
    _userName.value = ""
    _equippedAvatar.value = ProfileMasterInventory.MASTER_AVATARS.first()
    _equippedTitle.value = ProfileMasterInventory.NO_TITLE_PLACEHOLDER
    _equippedFrameTitle.value = ProfileMasterInventory.NO_TITLE_PLACEHOLDER
    _unlockedAvatarIds.value = emptySet()
    _unlockedTitleIds.value = emptySet()
    _titleRegrindTargets.value = emptyMap()
    _specialTitleStrikerNames.value = emptyMap()
    _googlePhotoUrl.value = null
    _useGoogleAccountPhoto.value = false

    _pulseElixirCount.value = 0
    _shadowSerumCount.value = 0
    _gabrielDropletCount.value = 0
    _cryoInfusionCount.value = 0
    _eternalRebirthCount.value = 0

    _pulseElixirUsesLeft.value = 0
    _shadowSerumExpiresAt.value = null
    _gabrielDropletExpiresAt.value = null
    _hasCryoBuffArmed.value = false
    _hasRebirthImmunity.value = false

    _woodenKeysCount.value = 0
    _bronzeKeysCount.value = 0
    _silverKeysCount.value = 0

    getPrefs(context).edit().clear().apply()
    isInitialized = true
}
