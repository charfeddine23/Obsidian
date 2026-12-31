package com.example.data.profile

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.data.withStateLock
import com.example.data.local.safeGetBoolean
import com.example.data.local.safeGetInt
import com.example.data.local.safeGetLong
import com.example.data.local.safeGetString
import com.example.data.local.safeGetStringSet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * State & Persistence Manager for User Profile, Equipped Avatars, Active Titles,
 * Cybernetic Potions, and Skip-Keys Inventory.
 */
object ProfileManager {

    private const val PREFS_NAME = "strikepulse_profile_prefs"

    internal const val KEY_USER_NAME = "key_user_name"
    internal const val KEY_EQUIPPED_AVATAR_ID = "key_equipped_avatar_id"
    internal const val KEY_EQUIPPED_TITLE_ID = "key_equipped_title_id"
    internal const val KEY_UNLOCKED_AVATARS = "key_unlocked_avatars"
    internal const val KEY_UNLOCKED_TITLES = "key_unlocked_titles"
    internal const val KEY_TITLE_REGRIND_TARGETS_JSON = "key_title_regrind_targets_json"
    internal const val KEY_SPECIAL_TITLE_STRIKER_NAMES_JSON = "key_special_title_striker_names_json"
    internal const val KEY_GOOGLE_PHOTO_URL = "key_google_photo_url"
    internal const val KEY_USE_GOOGLE_PHOTO = "key_use_google_photo"
    internal const val KEY_FRAME_OVERRIDE_MODE = "key_frame_override_mode"
    internal const val KEY_EQUIPPED_FRAME_TITLE_ID = "key_equipped_frame_title_id"
    internal const val KEY_TITLE_OVERRIDE_MODE = "key_title_override_mode"

    internal const val FRAME_MODE_AUTO = "auto"
    internal const val FRAME_MODE_MANUAL = "manual"
    internal const val FRAME_MODE_DISABLED = "disabled"

    internal const val TITLE_MODE_AUTO = "auto"
    internal const val TITLE_MODE_MANUAL = "manual"
    internal const val TITLE_MODE_DISABLED = "disabled"

    const val MILESTONE_PEAK_REGRIND_FLAME_GAIN: Long = 5_000L

    // Potions Inventory (Capacity cap: 3 per item)
    internal const val KEY_POTION_PULSE_ELIXIR = "key_potion_pulse_elixir"
    internal const val KEY_POTION_SHADOW_SERUM = "key_potion_shadow_serum"
    internal const val KEY_POTION_GABRIEL_DROPLET = "key_potion_gabriel_droplet"
    internal const val KEY_POTION_CRYO_INFUSION = "key_potion_cryo_infusion"
    internal const val KEY_POTION_ETERNAL_REBIRTH = "key_potion_eternal_rebirth"

    // Active Potions Effects
    internal const val KEY_PULSE_ELIXIR_USES_LEFT = "key_pulse_elixir_uses_left"
    internal const val KEY_SHADOW_SERUM_EXPIRES_AT = "key_shadow_serum_expires_at"
    internal const val KEY_GABRIEL_DROPLET_EXPIRES_AT = "key_gabriel_droplet_expires_at"
    internal const val KEY_CRYO_INFUSION_AUTO_EXPIRES_AT = "key_cryo_infusion_auto_expires_at"
    internal const val KEY_HAS_CRYO_BUFF_ARMED = "key_has_cryo_buff_armed"
    internal const val KEY_HAS_REBIRTH_ACTIVE = "key_has_rebirth_active"

    // Skip Keys Inventory (Capacity cap: 30 keys per type)
    internal const val KEY_KEYS_WOODEN = "key_keys_wooden"
    internal const val KEY_KEYS_BRONZE = "key_keys_bronze"
    internal const val KEY_KEYS_SILVER = "key_keys_silver"

    // Special Mythic Frame Challenge Trackers
    internal const val KEY_GLACIAL_CONTROL_ACTIONS_COUNT = "key_glacial_control_actions_count"
    internal const val KEY_MIDNIGHT_STRIKE_COUNT = "key_midnight_strike_count"
    internal const val KEY_HAS_PENDING_OVERLOAD_RECOVERY = "key_has_pending_overload_recovery"
    const val GLACIAL_SOVEREIGN_ACTION_THRESHOLD = 10
    const val MIDNIGHT_PHANTOM_STRIKE_THRESHOLD = 3

    // StateFlows
    internal val _userName = MutableStateFlow("Cyber Striker")
    val userName: StateFlow<String> = _userName.asStateFlow()

    internal val _equippedAvatar = MutableStateFlow(ProfileMasterInventory.MASTER_AVATARS.first())
    val equippedAvatar: StateFlow<AvatarItem> = _equippedAvatar.asStateFlow()

    internal val _equippedTitle = MutableStateFlow(ProfileMasterInventory.MASTER_TITLES.first())
    val equippedTitle: StateFlow<TitleItem> = _equippedTitle.asStateFlow()

    internal val _equippedFrameTitle = MutableStateFlow(ProfileMasterInventory.MASTER_TITLES.first())
    val equippedFrameTitle: StateFlow<TitleItem> = _equippedFrameTitle.asStateFlow()

    internal val _unlockedAvatarIds = MutableStateFlow<Set<String>>(setOf("av_core_node"))
    val unlockedAvatarIds: StateFlow<Set<String>> = _unlockedAvatarIds.asStateFlow()

    internal val _unlockedTitleIds = MutableStateFlow<Set<Int>>(setOf(1))
    val unlockedTitleIds: StateFlow<Set<Int>> = _unlockedTitleIds.asStateFlow()

    internal val _titleRegrindTargets = MutableStateFlow<Map<Int, TitleRegrindTarget>>(emptyMap())
    val titleRegrindTargets: StateFlow<Map<Int, TitleRegrindTarget>> = _titleRegrindTargets.asStateFlow()

    internal val _specialTitleStrikerNames = MutableStateFlow<Map<Int, String>>(emptyMap())
    val specialTitleStrikerNames: StateFlow<Map<Int, String>> = _specialTitleStrikerNames.asStateFlow()

    internal val _googlePhotoUrl = MutableStateFlow<String?>(null)
    val googlePhotoUrl: StateFlow<String?> = _googlePhotoUrl.asStateFlow()

    internal val _useGoogleAccountPhoto = MutableStateFlow(true)
    val useGoogleAccountPhoto: StateFlow<Boolean> = _useGoogleAccountPhoto.asStateFlow()

    // Potions Inventory Counts (0..3)
    internal val _pulseElixirCount = MutableStateFlow(0)
    val pulseElixirCount: StateFlow<Int> = _pulseElixirCount.asStateFlow()

    internal val _shadowSerumCount = MutableStateFlow(0)
    val shadowSerumCount: StateFlow<Int> = _shadowSerumCount.asStateFlow()

    internal val _gabrielDropletCount = MutableStateFlow(0)
    val gabrielDropletCount: StateFlow<Int> = _gabrielDropletCount.asStateFlow()

    internal val _cryoInfusionCount = MutableStateFlow(0)
    val cryoInfusionCount: StateFlow<Int> = _cryoInfusionCount.asStateFlow()

    internal val _eternalRebirthCount = MutableStateFlow(0)
    val eternalRebirthCount: StateFlow<Int> = _eternalRebirthCount.asStateFlow()

    // Active Effects Live State
    internal val _pulseElixirUsesLeft = MutableStateFlow(0)
    val pulseElixirUsesLeft: StateFlow<Int> = _pulseElixirUsesLeft.asStateFlow()

    internal val _shadowSerumExpiresAt = MutableStateFlow<Long?>(null)
    val shadowSerumExpiresAt: StateFlow<Long?> = _shadowSerumExpiresAt.asStateFlow()

    internal val _gabrielDropletExpiresAt = MutableStateFlow<Long?>(null)
    val gabrielDropletExpiresAt: StateFlow<Long?> = _gabrielDropletExpiresAt.asStateFlow()

    internal val _hasCryoBuffArmed = MutableStateFlow(false)
    val hasCryoBuffArmed: StateFlow<Boolean> = _hasCryoBuffArmed.asStateFlow()

    internal val _hasRebirthImmunity = MutableStateFlow(false)
    val hasRebirthImmunity: StateFlow<Boolean> = _hasRebirthImmunity.asStateFlow()

    // Keys Counts (0..30)
    internal val _woodenKeysCount = MutableStateFlow(0)
    val woodenKeysCount: StateFlow<Int> = _woodenKeysCount.asStateFlow()

    internal val _bronzeKeysCount = MutableStateFlow(0)
    val bronzeKeysCount: StateFlow<Int> = _bronzeKeysCount.asStateFlow()

    internal val _silverKeysCount = MutableStateFlow(0)
    val silverKeysCount: StateFlow<Int> = _silverKeysCount.asStateFlow()

    internal var isInitialized = false

    internal fun getPrefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun init(context: Context) = withStateLock {
        if (isInitialized) return@withStateLock
        val prefs = getPrefs(context)

        _userName.value = prefs.safeGetString(KEY_USER_NAME, "Cyber Striker") ?: "Cyber Striker"

        // Unlocked sets
        val savedAvatars = prefs.safeGetStringSet(KEY_UNLOCKED_AVATARS, null) ?: setOf("av_core_node")
        _unlockedAvatarIds.value = savedAvatars

        val savedTitles = prefs.safeGetStringSet(KEY_UNLOCKED_TITLES, null) ?: setOf("1")
        _unlockedTitleIds.value = savedTitles.mapNotNull { it.toIntOrNull() }.toSet()

        _titleRegrindTargets.value = parseRegrindTargets(prefs.safeGetString(KEY_TITLE_REGRIND_TARGETS_JSON, null))
        _specialTitleStrikerNames.value = parseSpecialStrikerNames(prefs.safeGetString(KEY_SPECIAL_TITLE_STRIKER_NAMES_JSON, null))

        // Equipped avatar & Google account photo override
        val eqAvId = prefs.safeGetString(KEY_EQUIPPED_AVATAR_ID, "av_core_node") ?: "av_core_node"
        _equippedAvatar.value = ProfileMasterInventory.MASTER_AVATARS.find { it.id == eqAvId }
            ?: ProfileMasterInventory.MASTER_AVATARS.first()
        _googlePhotoUrl.value = normalizeGooglePhotoUrl(prefs.safeGetString(KEY_GOOGLE_PHOTO_URL, null))
        _useGoogleAccountPhoto.value = prefs.safeGetBoolean(KEY_USE_GOOGLE_PHOTO, true)

        // Equipped title: respects user manual selection or disabled override, otherwise defaults to strongest
        val strongestTitle = strongestTitleForUnlocked(_unlockedTitleIds.value)
        val titleMode = prefs.safeGetString(KEY_TITLE_OVERRIDE_MODE, TITLE_MODE_AUTO) ?: TITLE_MODE_AUTO
        val eqTitleId = prefs.safeGetInt(KEY_EQUIPPED_TITLE_ID, strongestTitle.id)
        val resolvedTitle = when (titleMode) {
            TITLE_MODE_DISABLED -> ProfileMasterInventory.NO_TITLE_PLACEHOLDER
            TITLE_MODE_MANUAL -> if (_unlockedTitleIds.value.contains(eqTitleId)) {
                findTitleSpec(eqTitleId) ?: strongestTitle
            } else {
                strongestTitle
            }
            else -> strongestTitle
        }
        _equippedTitle.value = resolvedTitle
        if (titleMode == TITLE_MODE_AUTO && eqTitleId != strongestTitle.id) {
            prefs.edit().putInt(KEY_EQUIPPED_TITLE_ID, strongestTitle.id).apply()
        }

        // Equipped avatar frame: respects user Activate/Deactivate override in Inventory -> Frames
        _equippedFrameTitle.value = resolveEquippedFrameTitle(prefs, _unlockedTitleIds.value, strongestTitle)

        // Potions counts
        _pulseElixirCount.value = prefs.safeGetInt(KEY_POTION_PULSE_ELIXIR, 0)
        _shadowSerumCount.value = prefs.safeGetInt(KEY_POTION_SHADOW_SERUM, 0)
        _gabrielDropletCount.value = prefs.safeGetInt(KEY_POTION_GABRIEL_DROPLET, 0)
        _cryoInfusionCount.value = prefs.safeGetInt(KEY_POTION_CRYO_INFUSION, 0)
        _eternalRebirthCount.value = prefs.safeGetInt(KEY_POTION_ETERNAL_REBIRTH, 0)

        // Active Potion effects
        _pulseElixirUsesLeft.value = prefs.safeGetInt(KEY_PULSE_ELIXIR_USES_LEFT, 0)

        val now = System.currentTimeMillis()
        val sExp = prefs.safeGetLong(KEY_SHADOW_SERUM_EXPIRES_AT, 0L)
        _shadowSerumExpiresAt.value = if (sExp > now) sExp else null

        val gExp = prefs.safeGetLong(KEY_GABRIEL_DROPLET_EXPIRES_AT, 0L)
        _gabrielDropletExpiresAt.value = if (gExp > now) gExp else null

        _hasCryoBuffArmed.value = prefs.safeGetBoolean(KEY_HAS_CRYO_BUFF_ARMED, false)
        _hasRebirthImmunity.value = prefs.safeGetBoolean(KEY_HAS_REBIRTH_ACTIVE, false)

        // Keys counts
        _woodenKeysCount.value = prefs.safeGetInt(KEY_KEYS_WOODEN, 0)
        _bronzeKeysCount.value = prefs.safeGetInt(KEY_KEYS_BRONZE, 0)
        _silverKeysCount.value = prefs.safeGetInt(KEY_KEYS_SILVER, 0)

        checkAndAutoArmCryoIfExpired(prefs, now)
        isInitialized = true
    }

    internal fun checkAndAutoArmCryoIfExpired(prefs: SharedPreferences, now: Long = System.currentTimeMillis()) {
        if (_hasCryoBuffArmed.value || _cryoInfusionCount.value <= 0) return
        val autoAt = prefs.safeGetLong(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT, 0L)
        if (autoAt > 0L && now >= autoAt) {
            val nextCount = (_cryoInfusionCount.value - 1).coerceAtLeast(0)
            _cryoInfusionCount.value = nextCount
            _hasCryoBuffArmed.value = true
            prefs.edit().apply {
                putInt(KEY_POTION_CRYO_INFUSION, nextCount)
                putBoolean(KEY_HAS_CRYO_BUFF_ARMED, true)
                if (nextCount > 0) {
                    putLong(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT, now + CRYO_AUTO_TRIGGER_DELAY_MILLIS)
                } else {
                    remove(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT)
                }
                apply()
            }
        }
    }

    internal const val CRYO_AUTO_TRIGGER_DELAY_MILLIS = 30L * 24L * 3600L * 1000L

    fun setUserName(context: Context, name: String) = withStateLock {
        init(context)
        val trimmed = name.trim().ifBlank { "Cyber Striker" }
        _userName.value = trimmed
        getPrefs(context).edit().putString(KEY_USER_NAME, trimmed).apply()
    }

    fun isPlaceholderUserName(name: String?): Boolean {
        val trimmed = name?.trim().orEmpty()
        return trimmed.isEmpty() ||
            trimmed.equals("Cyber Striker", ignoreCase = true) ||
            trimmed.equals("Obsidian User", ignoreCase = true)
    }

    fun resolveDisplayName(
        rawProfileName: String?,
        googleDisplayName: String?,
        googleEmail: String?,
        fallback: String = "Obsidian User"
    ): String {
        val trimmedProfile = rawProfileName?.trim().orEmpty()
        if (!isPlaceholderUserName(trimmedProfile)) return trimmedProfile
        val googleName = googleDisplayName?.trim().orEmpty()
        if (googleName.isNotEmpty()) return googleName
        val emailPrefix = googleEmail?.substringBefore("@")?.trim().orEmpty()
        if (emailPrefix.isNotEmpty()) return emailPrefix
        return fallback
    }

    fun syncGoogleAccountNameIfDefault(
        context: Context,
        displayName: String?,
        email: String?
    ) = withStateLock {
        init(context)
        if (!isPlaceholderUserName(_userName.value)) return@withStateLock
        val candidate = displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore("@")?.trim()?.takeIf { it.isNotBlank() }
            ?: return@withStateLock
        if (_userName.value == candidate) return@withStateLock
        _userName.value = candidate
        getPrefs(context).edit().putString(KEY_USER_NAME, candidate).apply()
    }

    fun updateGooglePhotoUrl(context: Context, photoUrl: String?) = withStateLock {
        init(context)
        val normalized = normalizeGooglePhotoUrl(photoUrl)
        if (_googlePhotoUrl.value == normalized) return@withStateLock
        _googlePhotoUrl.value = normalized
        getPrefs(context).edit().apply {
            if (normalized != null) {
                putString(KEY_GOOGLE_PHOTO_URL, normalized)
            } else {
                remove(KEY_GOOGLE_PHOTO_URL)
            }
            apply()
        }
    }

    fun setUseGoogleAccountPhoto(context: Context, enabled: Boolean) = withStateLock {
        init(context)
        if (_useGoogleAccountPhoto.value == enabled) return@withStateLock
        _useGoogleAccountPhoto.value = enabled
        getPrefs(context).edit().putBoolean(KEY_USE_GOOGLE_PHOTO, enabled).apply()
    }

    fun isGooglePhotoCurrentlyActive(): Boolean =
        _useGoogleAccountPhoto.value && !_googlePhotoUrl.value.isNullOrBlank()

    fun equipAvatar(context: Context, avatarId: String): Boolean = withStateLock {
        init(context)
        if (!_unlockedAvatarIds.value.contains(avatarId)) return@withStateLock false
        val av = ProfileMasterInventory.MASTER_AVATARS.find { it.id == avatarId } ?: return@withStateLock false
        _equippedAvatar.value = av
        _useGoogleAccountPhoto.value = false
        getPrefs(context).edit()
            .putString(KEY_EQUIPPED_AVATAR_ID, avatarId)
            .putBoolean(KEY_USE_GOOGLE_PHOTO, false)
            .apply()
        true
    }

    fun equipTitle(context: Context, titleId: Int): Boolean = withStateLock {
        init(context)
        if (!_unlockedTitleIds.value.contains(titleId)) return@withStateLock false
        val strongest = strongestTitleForUnlocked(_unlockedTitleIds.value)
        if (strongest.id == 0) return@withStateLock false
        _equippedTitle.value = strongest
        getPrefs(context).edit().putInt(KEY_EQUIPPED_TITLE_ID, strongest.id).apply()
        titleId == strongest.id
    }

    /**
     * Activates any unlocked title independently from the active Avatar Frame,
     * or passes titleId == 0 to deactivate the displayed title.
     */
    fun selectTitle(context: Context, titleId: Int): Boolean = withStateLock {
        init(context)
        if (titleId == 0) {
            _equippedTitle.value = ProfileMasterInventory.NO_TITLE_PLACEHOLDER
            getPrefs(context).edit()
                .putString(KEY_TITLE_OVERRIDE_MODE, TITLE_MODE_DISABLED)
                .remove(KEY_EQUIPPED_TITLE_ID)
                .apply()
            return@withStateLock true
        }
        if (!_unlockedTitleIds.value.contains(titleId)) return@withStateLock false
        val spec = findTitleSpec(titleId) ?: return@withStateLock false
        _equippedTitle.value = spec
        getPrefs(context).edit()
            .putString(KEY_TITLE_OVERRIDE_MODE, TITLE_MODE_MANUAL)
            .putInt(KEY_EQUIPPED_TITLE_ID, spec.id)
            .apply()
        true
    }

    fun deactivateTitle(context: Context) {
        selectTitle(context, 0)
    }

    fun unlockAvatar(context: Context, avatarId: String) = withStateLock {
        init(context)
        val updated = _unlockedAvatarIds.value.toMutableSet()
        if (updated.add(avatarId)) {
            _unlockedAvatarIds.value = updated
            getPrefs(context).edit().putStringSet(KEY_UNLOCKED_AVATARS, updated).apply()
        }
    }

    fun activateFrame(context: Context, titleId: Int): Boolean = withStateLock {
        init(context)
        if (!_unlockedTitleIds.value.contains(titleId)) return@withStateLock false
        val spec = findTitleSpec(titleId) ?: return@withStateLock false
        _equippedFrameTitle.value = spec
        getPrefs(context).edit()
            .putString(KEY_FRAME_OVERRIDE_MODE, FRAME_MODE_MANUAL)
            .putInt(KEY_EQUIPPED_FRAME_TITLE_ID, spec.id)
            .apply()
        true
    }

    fun deactivateFrame(context: Context) = withStateLock {
        init(context)
        _equippedFrameTitle.value = ProfileMasterInventory.NO_TITLE_PLACEHOLDER
        getPrefs(context).edit()
            .putString(KEY_FRAME_OVERRIDE_MODE, FRAME_MODE_DISABLED)
            .remove(KEY_EQUIPPED_FRAME_TITLE_ID)
            .apply()
    }

    fun unlockTitle(context: Context, titleId: Int) = withStateLock {
        init(context)
        val spec = findTitleSpec(titleId) ?: return@withStateLock
        val updated = _unlockedTitleIds.value.toMutableSet()
        val newlyAdded = updated.add(spec.id)
        if (newlyAdded) {
            _unlockedTitleIds.value = updated
        }
        val prefs = getPrefs(context)
        val strongest = strongestTitleForUnlocked(updated)
        val titleMode = prefs.safeGetString(KEY_TITLE_OVERRIDE_MODE, TITLE_MODE_AUTO) ?: TITLE_MODE_AUTO
        val resolvedTitle = when (titleMode) {
            TITLE_MODE_DISABLED -> ProfileMasterInventory.NO_TITLE_PLACEHOLDER
            TITLE_MODE_MANUAL -> if (updated.contains(_equippedTitle.value.id)) _equippedTitle.value else strongest
            else -> strongest
        }
        val equippedChanged = _equippedTitle.value.id != resolvedTitle.id
        if (equippedChanged) {
            _equippedTitle.value = resolvedTitle
        }

        val mode = prefs.safeGetString(KEY_FRAME_OVERRIDE_MODE, FRAME_MODE_AUTO) ?: FRAME_MODE_AUTO
        val resolvedFrame = when (mode) {
            FRAME_MODE_DISABLED -> ProfileMasterInventory.NO_TITLE_PLACEHOLDER
            FRAME_MODE_MANUAL -> {
                val manualId = prefs.safeGetInt(KEY_EQUIPPED_FRAME_TITLE_ID, strongest.id)
                if (updated.contains(manualId)) findTitleSpec(manualId) ?: strongest else strongest
            }
            else -> strongest
        }
        val frameChanged = _equippedFrameTitle.value.id != resolvedFrame.id
        if (frameChanged) {
            _equippedFrameTitle.value = resolvedFrame
        }

        if (newlyAdded || equippedChanged) {
            prefs.edit().apply {
                if (newlyAdded) {
                    putStringSet(KEY_UNLOCKED_TITLES, updated.map { it.toString() }.toSet())
                }
                if (equippedChanged) {
                    putInt(KEY_EQUIPPED_TITLE_ID, resolvedTitle.id)
                }
                apply()
            }
        }
    }

    /**
     * Unlocks a special multi-strike challenge title (3, 4, or 5 strikes from one person in a day)
     * and binds the striker's dynamic display name above the title.
     */
    fun unlockSpecialStrikerTitle(context: Context, titleId: Int, strikerName: String) = withStateLock {
        init(context)
        val trimmedName = strikerName.trim()
        val prefs = getPrefs(context)
        if (trimmedName.isNotBlank() && _specialTitleStrikerNames.value[titleId] != trimmedName) {
            val updatedNames = _specialTitleStrikerNames.value.toMutableMap().apply {
                put(titleId, trimmedName)
            }
            _specialTitleStrikerNames.value = updatedNames
            prefs.edit()
                .putString(KEY_SPECIAL_TITLE_STRIKER_NAMES_JSON, specialStrikerNamesToJson(updatedNames).toString())
                .apply()
        }
        if (_titleRegrindTargets.value.containsKey(titleId)) {
            val updatedTargets = _titleRegrindTargets.value.toMutableMap().apply { remove(titleId) }
            _titleRegrindTargets.value = updatedTargets
            prefs.edit()
                .putString(KEY_TITLE_REGRIND_TARGETS_JSON, regrindTargetsToJson(updatedTargets).toString())
                .apply()
        }
        unlockTitle(context, titleId)
    }

    fun unlockChallengeTitle(context: Context, titleId: Int) = withStateLock {
        init(context)
        if (_titleRegrindTargets.value.containsKey(titleId)) {
            val updatedTargets = _titleRegrindTargets.value.toMutableMap().apply { remove(titleId) }
            _titleRegrindTargets.value = updatedTargets
            getPrefs(context).edit()
                .putString(KEY_TITLE_REGRIND_TARGETS_JSON, regrindTargetsToJson(updatedTargets).toString())
                .apply()
        }
        unlockTitle(context, titleId)
    }

    /**
     * Tracks cooling & defensive control actions (Streak Shields, Cryo-Infusion, Deflame presses).
     * Unlocks Glacial Sovereign (#109) at 10 combined actions.
     */
    fun recordGlacialControlAction(context: Context, increment: Int = 1): Int = withStateLock {
        init(context)
        val prefs = getPrefs(context)
        val next = (prefs.safeGetInt(KEY_GLACIAL_CONTROL_ACTIONS_COUNT, 0) + increment.coerceAtLeast(1))
            .coerceAtLeast(0)
        prefs.edit().putInt(KEY_GLACIAL_CONTROL_ACTIONS_COUNT, next).apply()
        if (next >= GLACIAL_SOVEREIGN_ACTION_THRESHOLD) {
            unlockChallengeTitle(context, ProfileMasterInventory.TITLE_ID_GLACIAL_SOVEREIGN)
        }
        next
    }

    /**
     * Tracks live strikes logged during the midnight window (00:00..03:59).
     * Unlocks Midnight Phantom (#107) at 3 midnight strikes.
     */
    fun recordMidnightWindowStrike(
        context: Context,
        count: Int = 1,
        hourOfDay: Int = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    ): Int = withStateLock {
        init(context)
        val prefs = getPrefs(context)
        val current = prefs.safeGetInt(KEY_MIDNIGHT_STRIKE_COUNT, 0)
        if (hourOfDay !in 0..3) return@withStateLock current
        val next = (current + count.coerceAtLeast(1)).coerceAtLeast(0)
        prefs.edit().putInt(KEY_MIDNIGHT_STRIKE_COUNT, next).apply()
        if (next >= MIDNIGHT_PHANTOM_STRIKE_THRESHOLD) {
            unlockChallengeTitle(context, ProfileMasterInventory.TITLE_ID_MIDNIGHT_PHANTOM)
        }
        next
    }

    fun checkMidnightStrikeTotalFromHistory(context: Context, totalMidnightStrikes: Int) = withStateLock {
        init(context)
        if (totalMidnightStrikes >= MIDNIGHT_PHANTOM_STRIKE_THRESHOLD) {
            val prefs = getPrefs(context)
            val saved = prefs.safeGetInt(KEY_MIDNIGHT_STRIKE_COUNT, 0)
            if (totalMidnightStrikes > saved) {
                prefs.edit().putInt(KEY_MIDNIGHT_STRIKE_COUNT, totalMidnightStrikes).apply()
            }
            unlockChallengeTitle(context, ProfileMasterInventory.TITLE_ID_MIDNIGHT_PHANTOM)
        }
    }

    fun markExtremeOverloadExperienced(context: Context) = withStateLock {
        init(context)
        getPrefs(context).edit().putBoolean(KEY_HAS_PENDING_OVERLOAD_RECOVERY, true).apply()
    }

    fun onOverloadRecoveryAction(context: Context) = withStateLock {
        init(context)
        val prefs = getPrefs(context)
        if (prefs.safeGetBoolean(KEY_HAS_PENDING_OVERLOAD_RECOVERY, false)) {
            prefs.edit().putBoolean(KEY_HAS_PENDING_OVERLOAD_RECOVERY, false).apply()
            unlockChallengeTitle(context, ProfileMasterInventory.TITLE_ID_PHOENIX_REBORN)
        }
    }

    /**
     * Retroactively claims & unlocks any locked title (including special challenge frames)
     * when the user holds it for 10 seconds to recover past achievements.
     */
    fun claimPastTitle(
        context: Context,
        titleId: Int,
        strikerName: String? = null
    ): TitleItem? = claimPastTitleImpl(context, titleId, strikerName)

    /**
     * Resets an unlocked title back to Locked so the user can re-grind for it cleanly.
     * Should ONLY be invoked from the Profile Titles long-press (10s) gesture.
     */
    fun resetTitleForReGrind(context: Context, titleId: Int): TitleRegrindTarget? =
        resetTitleForReGrindImpl(context, titleId)

    /**
     * Checks whether any titles reset for re-grind have met their newly earned XP target.
     */
    fun onTotalXpUpdated(context: Context, currentTotalXp: Long) =
        onTotalXpUpdatedImpl(context, currentTotalXp)

    /**
     * Called whenever Flame score hits 20,000 points or flame points accrue.
     * Unlocks the exclusive peak milestone title "سيد الجمر التائب", respecting any active re-grind challenge.
     */
    fun checkMilestonePeakUnlock(
        context: Context,
        flameScore: Double,
        totalGainedPoints: Double = 0.0
    ): Boolean = checkMilestonePeakUnlockImpl(context, flameScore, totalGainedPoints)

    /**
     * Unlocks rewards associated with reaching a roadmap station (Avatars & Titles).
     * Titles currently in an active Re-Grind challenge are skipped until their fresh XP target is met.
     */
    fun onStationUnlocked(context: Context, stationId: Int) = withStateLock {
        init(context)
        val activeRegrindIds = _titleRegrindTargets.value.keys
        // Unlock matching titles (skipping any title intentionally reset for re-grind)
        ProfileMasterInventory.MASTER_TITLES.forEach { t ->
            if (t.unlockStation != null && t.unlockStation <= stationId && !activeRegrindIds.contains(t.id)) {
                unlockTitle(context, t.id)
            }
        }
        // Unlock matching avatars
        ProfileMasterInventory.MASTER_AVATARS.forEach { av ->
            if (av.unlockStation <= stationId) {
                unlockAvatar(context, av.id)
            }
        }
    }

    // POTIONS INVENTORY & USE

    fun grantPotion(context: Context, type: PotionType, qty: Int = 1, notifyRoadmapTask: Boolean = true) =
        grantPotionImpl(context, type, qty, notifyRoadmapTask)

    fun usePulseElixir(context: Context): Boolean = usePulseElixirImpl(context)

    /**
     * Checks if Pulse Elixir is active for Deflame. Consumes 1 use and returns +5.0 bonus.
     */
    fun consumePulseElixirUseIfActive(context: Context): Double = consumePulseElixirUseIfActiveImpl(context)

    fun useShadowSerum(context: Context): Boolean = useShadowSerumImpl(context)

    fun isShadowSerumActive(): Boolean = isShadowSerumActiveImpl()

    @JvmOverloads
    fun activateGabrielDroplet(context: Context, qty: Int = 1, notifyRoadmapTask: Boolean = true) =
        activateGabrielDropletImpl(context, qty, notifyRoadmapTask)

    fun isGabrielDropletActive(): Boolean = isGabrielDropletActiveImpl()

    fun useCryoInfusion(context: Context): Boolean = useCryoInfusionImpl(context)

    fun consumeCryoBuffIfArmed(context: Context): Double = consumeCryoBuffIfArmedImpl(context)

    fun useEternalRebirth(context: Context): Boolean = useEternalRebirthImpl(context)

    // SKIP KEYS INVENTORY (Cap: 30 keys per type)

    fun grantSkipKeys(context: Context, type: SkipKeyType, qty: Int = 1) =
        grantSkipKeysImpl(context, type, qty)

    fun consumeSkipKey(context: Context, type: SkipKeyType): Boolean =
        consumeSkipKeyImpl(context, type)

    fun resetSkipKeysToZero(context: Context) = resetSkipKeysToZeroImpl(context)

    /**
     * Resets consumables (potions, active potion effects, and skip-keys) to zero,
     * and clears/locks all unlocked Titles and Avatars back to their initial starter state.
     */
    fun resetAllProgressToZero(context: Context) = resetAllProgressToZeroImpl(context)

    fun exportSnapshot(context: Context): JSONObject = exportSnapshotImpl(context)

    fun restoreSnapshot(context: Context, json: JSONObject, replaceExisting: Boolean) =
        restoreSnapshotImpl(context, json, replaceExisting)

    fun titleStrengthKey(title: TitleItem): Int =
        if (title.id == 0) -1 else (title.rarity.ordinal * 1_000) + title.id

    fun strongestTitleForUnlocked(unlockedIds: Set<Int>): TitleItem {
        if (unlockedIds.isEmpty()) return ProfileMasterInventory.NO_TITLE_PLACEHOLDER
        val allCandidates = ProfileMasterInventory.MASTER_TITLES +
            ProfileMasterInventory.MILESTONE_PEAK_TITLE +
            ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES
        return allCandidates
            .filter { unlockedIds.contains(it.id) }
            .maxByOrNull { titleStrengthKey(it) }
            ?: ProfileMasterInventory.NO_TITLE_PLACEHOLDER
    }

    fun resetForTesting(context: Context) = withStateLock {
        isInitialized = false
        init(context)
    }

    /**
     * Clears all cached local Profile state in memory and SharedPreferences when offline
     * so zero personal or progression data renders without internet.
     */
    fun clearForOfflineState(context: Context) = clearForOfflineStateImpl(context)
}
