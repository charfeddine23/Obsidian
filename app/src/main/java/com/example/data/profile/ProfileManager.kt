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

    private const val KEY_USER_NAME = "key_user_name"
    private const val KEY_EQUIPPED_AVATAR_ID = "key_equipped_avatar_id"
    private const val KEY_EQUIPPED_TITLE_ID = "key_equipped_title_id"
    private const val KEY_UNLOCKED_AVATARS = "key_unlocked_avatars"
    private const val KEY_UNLOCKED_TITLES = "key_unlocked_titles"
    private const val KEY_TITLE_REGRIND_TARGETS_JSON = "key_title_regrind_targets_json"
    private const val KEY_SPECIAL_TITLE_STRIKER_NAMES_JSON = "key_special_title_striker_names_json"
    private const val KEY_GOOGLE_PHOTO_URL = "key_google_photo_url"
    private const val KEY_USE_GOOGLE_PHOTO = "key_use_google_photo"
    private const val KEY_FRAME_OVERRIDE_MODE = "key_frame_override_mode"
    private const val KEY_EQUIPPED_FRAME_TITLE_ID = "key_equipped_frame_title_id"
    private const val KEY_TITLE_OVERRIDE_MODE = "key_title_override_mode"

    private const val FRAME_MODE_AUTO = "auto"
    private const val FRAME_MODE_MANUAL = "manual"
    private const val FRAME_MODE_DISABLED = "disabled"

    private const val TITLE_MODE_AUTO = "auto"
    private const val TITLE_MODE_MANUAL = "manual"
    private const val TITLE_MODE_DISABLED = "disabled"

    const val MILESTONE_PEAK_REGRIND_FLAME_GAIN: Long = 5_000L

    // Potions Inventory (Capacity cap: 3 per item)
    private const val KEY_POTION_PULSE_ELIXIR = "key_potion_pulse_elixir"
    private const val KEY_POTION_SHADOW_SERUM = "key_potion_shadow_serum"
    private const val KEY_POTION_GABRIEL_DROPLET = "key_potion_gabriel_droplet"
    private const val KEY_POTION_CRYO_INFUSION = "key_potion_cryo_infusion"
    private const val KEY_POTION_ETERNAL_REBIRTH = "key_potion_eternal_rebirth"

    // Active Potions Effects
    private const val KEY_PULSE_ELIXIR_USES_LEFT = "key_pulse_elixir_uses_left"
    private const val KEY_SHADOW_SERUM_EXPIRES_AT = "key_shadow_serum_expires_at"
    private const val KEY_GABRIEL_DROPLET_EXPIRES_AT = "key_gabriel_droplet_expires_at"
    private const val KEY_CRYO_INFUSION_AUTO_EXPIRES_AT = "key_cryo_infusion_auto_expires_at"
    private const val KEY_HAS_CRYO_BUFF_ARMED = "key_has_cryo_buff_armed"
    private const val KEY_HAS_REBIRTH_ACTIVE = "key_has_rebirth_active"

    // Skip Keys Inventory (Capacity cap: 30 keys per type)
    private const val KEY_KEYS_WOODEN = "key_keys_wooden"
    private const val KEY_KEYS_BRONZE = "key_keys_bronze"
    private const val KEY_KEYS_SILVER = "key_keys_silver"

    // Special Mythic Frame Challenge Trackers
    private const val KEY_GLACIAL_CONTROL_ACTIONS_COUNT = "key_glacial_control_actions_count"
    private const val KEY_MIDNIGHT_STRIKE_COUNT = "key_midnight_strike_count"
    private const val KEY_HAS_PENDING_OVERLOAD_RECOVERY = "key_has_pending_overload_recovery"
    const val GLACIAL_SOVEREIGN_ACTION_THRESHOLD = 10
    const val MIDNIGHT_PHANTOM_STRIKE_THRESHOLD = 3

    // StateFlows
    private val _userName = MutableStateFlow("Cyber Striker")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _equippedAvatar = MutableStateFlow(ProfileMasterInventory.MASTER_AVATARS.first())
    val equippedAvatar: StateFlow<AvatarItem> = _equippedAvatar.asStateFlow()

    private val _equippedTitle = MutableStateFlow(ProfileMasterInventory.MASTER_TITLES.first())
    val equippedTitle: StateFlow<TitleItem> = _equippedTitle.asStateFlow()

    private val _equippedFrameTitle = MutableStateFlow(ProfileMasterInventory.MASTER_TITLES.first())
    val equippedFrameTitle: StateFlow<TitleItem> = _equippedFrameTitle.asStateFlow()

    private val _unlockedAvatarIds = MutableStateFlow<Set<String>>(setOf("av_core_node"))
    val unlockedAvatarIds: StateFlow<Set<String>> = _unlockedAvatarIds.asStateFlow()

    private val _unlockedTitleIds = MutableStateFlow<Set<Int>>(setOf(1))
    val unlockedTitleIds: StateFlow<Set<Int>> = _unlockedTitleIds.asStateFlow()

    private val _titleRegrindTargets = MutableStateFlow<Map<Int, TitleRegrindTarget>>(emptyMap())
    val titleRegrindTargets: StateFlow<Map<Int, TitleRegrindTarget>> = _titleRegrindTargets.asStateFlow()

    private val _specialTitleStrikerNames = MutableStateFlow<Map<Int, String>>(emptyMap())
    val specialTitleStrikerNames: StateFlow<Map<Int, String>> = _specialTitleStrikerNames.asStateFlow()

    private val _googlePhotoUrl = MutableStateFlow<String?>(null)
    val googlePhotoUrl: StateFlow<String?> = _googlePhotoUrl.asStateFlow()

    private val _useGoogleAccountPhoto = MutableStateFlow(true)
    val useGoogleAccountPhoto: StateFlow<Boolean> = _useGoogleAccountPhoto.asStateFlow()

    // Potions Inventory Counts (0..3)
    private val _pulseElixirCount = MutableStateFlow(0)
    val pulseElixirCount: StateFlow<Int> = _pulseElixirCount.asStateFlow()

    private val _shadowSerumCount = MutableStateFlow(0)
    val shadowSerumCount: StateFlow<Int> = _shadowSerumCount.asStateFlow()

    private val _gabrielDropletCount = MutableStateFlow(0)
    val gabrielDropletCount: StateFlow<Int> = _gabrielDropletCount.asStateFlow()

    private val _cryoInfusionCount = MutableStateFlow(0)
    val cryoInfusionCount: StateFlow<Int> = _cryoInfusionCount.asStateFlow()

    private val _eternalRebirthCount = MutableStateFlow(0)
    val eternalRebirthCount: StateFlow<Int> = _eternalRebirthCount.asStateFlow()

    // Active Effects Live State
    private val _pulseElixirUsesLeft = MutableStateFlow(0)
    val pulseElixirUsesLeft: StateFlow<Int> = _pulseElixirUsesLeft.asStateFlow()

    private val _shadowSerumExpiresAt = MutableStateFlow<Long?>(null)
    val shadowSerumExpiresAt: StateFlow<Long?> = _shadowSerumExpiresAt.asStateFlow()

    private val _gabrielDropletExpiresAt = MutableStateFlow<Long?>(null)
    val gabrielDropletExpiresAt: StateFlow<Long?> = _gabrielDropletExpiresAt.asStateFlow()

    private val _hasCryoBuffArmed = MutableStateFlow(false)
    val hasCryoBuffArmed: StateFlow<Boolean> = _hasCryoBuffArmed.asStateFlow()

    private val _hasRebirthImmunity = MutableStateFlow(false)
    val hasRebirthImmunity: StateFlow<Boolean> = _hasRebirthImmunity.asStateFlow()

    // Keys Counts (0..30)
    private val _woodenKeysCount = MutableStateFlow(0)
    val woodenKeysCount: StateFlow<Int> = _woodenKeysCount.asStateFlow()

    private val _bronzeKeysCount = MutableStateFlow(0)
    val bronzeKeysCount: StateFlow<Int> = _bronzeKeysCount.asStateFlow()

    private val _silverKeysCount = MutableStateFlow(0)
    val silverKeysCount: StateFlow<Int> = _silverKeysCount.asStateFlow()

    private var isInitialized = false

    private fun getPrefs(context: Context): SharedPreferences {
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

    private fun checkAndAutoArmCryoIfExpired(prefs: SharedPreferences, now: Long = System.currentTimeMillis()) {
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

    private const val CRYO_AUTO_TRIGGER_DELAY_MILLIS = 30L * 24L * 3600L * 1000L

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
    fun resetTitleForReGrind(context: Context, titleId: Int): TitleRegrindTarget? = withStateLock {
        init(context)
        if (!_unlockedTitleIds.value.contains(titleId)) return@withStateLock null
        val titleSpec = findTitleSpec(titleId) ?: return@withStateLock null

        com.example.data.roadmap.RoadmapManager.init(context)
        com.example.data.flame.FlameManager.init(context)

        val target = if (titleSpec.id == ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) {
            val baselineFlame = com.example.data.flame.FlameManager.totalPointsGained.value
                .toLong()
                .coerceAtLeast(0L)
            TitleRegrindTarget(
                titleId = titleSpec.id,
                baselineProgress = baselineFlame,
                requiredGain = MILESTONE_PEAK_REGRIND_FLAME_GAIN
            )
        } else {
            val station = titleSpec.unlockStation ?: 1
            val baselineXp = com.example.data.roadmap.RoadmapManager.totalXp.value.coerceAtLeast(0L)
            val reqXp = com.example.data.roadmap.TaskPools.getRequiredXpForStation(station)
                .coerceAtLeast(com.example.data.roadmap.TaskPools.ROADMAP_LEVEL_1_XP)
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
    fun onTotalXpUpdated(context: Context, currentTotalXp: Long) = withStateLock {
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
    fun checkMilestonePeakUnlock(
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

    fun grantPotion(context: Context, type: PotionType, qty: Int = 1, notifyRoadmapTask: Boolean = true) = withStateLock {
        init(context)
        val prefs = getPrefs(context)
        when (type) {
            PotionType.PULSE_ELIXIR -> {
                val newCount = (_pulseElixirCount.value + qty).coerceAtMost(3)
                _pulseElixirCount.value = newCount
                prefs.edit().putInt(KEY_POTION_PULSE_ELIXIR, newCount).apply()
            }
            PotionType.SHADOW_GRIP_SERUM -> {
                val newCount = (_shadowSerumCount.value + qty).coerceAtMost(3)
                _shadowSerumCount.value = newCount
                prefs.edit().putInt(KEY_POTION_SHADOW_SERUM, newCount).apply()
            }
            PotionType.GABRIEL_PURITY_DROPLET -> {
                // Instantly auto-activates upon receipt (stacks duration by quantity)!
                activateGabrielDroplet(context, qty = qty, notifyRoadmapTask = notifyRoadmapTask)
            }
            PotionType.ABSOLUTE_CRYO_INFUSION -> {
                val newCount = (_cryoInfusionCount.value + qty).coerceAtMost(3)
                _cryoInfusionCount.value = newCount
                val now = System.currentTimeMillis()
                val existingAutoAt = prefs.safeGetLong(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT, 0L)
                prefs.edit().apply {
                    putInt(KEY_POTION_CRYO_INFUSION, newCount)
                    if (newCount > 0 && existingAutoAt <= 0L) {
                        putLong(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT, now + CRYO_AUTO_TRIGGER_DELAY_MILLIS)
                    }
                    apply()
                }
            }
            PotionType.ETERNAL_REBIRTH_ELIXIR -> {
                val newCount = (_eternalRebirthCount.value + qty).coerceAtMost(3)
                _eternalRebirthCount.value = newCount
                prefs.edit().putInt(KEY_POTION_ETERNAL_REBIRTH, newCount).apply()
            }
        }
    }

    fun usePulseElixir(context: Context): Boolean = withStateLock {
        init(context)
        if (_pulseElixirCount.value <= 0) return@withStateLock false
        val newCount = _pulseElixirCount.value - 1
        val stackedUses = _pulseElixirUsesLeft.value.coerceAtLeast(0) + 3
        _pulseElixirCount.value = newCount
        _pulseElixirUsesLeft.value = stackedUses
        getPrefs(context).edit()
            .putInt(KEY_POTION_PULSE_ELIXIR, newCount)
            .putInt(KEY_PULSE_ELIXIR_USES_LEFT, stackedUses)
            .apply()
        com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "POTION")
        true
    }

    /**
     * Checks if Pulse Elixir is active for Deflame. Consumes 1 use and returns +5.0 bonus.
     */
    fun consumePulseElixirUseIfActive(context: Context): Double = withStateLock {
        init(context)
        if (_pulseElixirUsesLeft.value > 0) {
            val left = _pulseElixirUsesLeft.value - 1
            _pulseElixirUsesLeft.value = left
            getPrefs(context).edit().putInt(KEY_PULSE_ELIXIR_USES_LEFT, left).apply()
            return@withStateLock 5.0
        }
        0.0
    }

    fun useShadowSerum(context: Context): Boolean = withStateLock {
        init(context)
        if (_shadowSerumCount.value <= 0) return@withStateLock false
        val newCount = _shadowSerumCount.value - 1
        val now = System.currentTimeMillis()
        val base = maxOf(now, _shadowSerumExpiresAt.value ?: now)
        val exp = base + 3L * 24L * 3600L * 1000L
        _shadowSerumCount.value = newCount
        _shadowSerumExpiresAt.value = exp
        getPrefs(context).edit()
            .putInt(KEY_POTION_SHADOW_SERUM, newCount)
            .putLong(KEY_SHADOW_SERUM_EXPIRES_AT, exp)
            .apply()
        com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "POTION")
        true
    }

    fun isShadowSerumActive(): Boolean {
        val exp = _shadowSerumExpiresAt.value ?: return false
        return System.currentTimeMillis() < exp
    }

    @JvmOverloads
    fun activateGabrielDroplet(context: Context, qty: Int = 1, notifyRoadmapTask: Boolean = true) = withStateLock {
        init(context)
        val safeQty = qty.coerceAtLeast(1)
        val now = System.currentTimeMillis()
        val base = maxOf(now, _gabrielDropletExpiresAt.value ?: now)
        val exp = base + (safeQty * 7L * 24L * 3600L * 1000L)
        _gabrielDropletExpiresAt.value = exp
        getPrefs(context).edit()
            .putLong(KEY_GABRIEL_DROPLET_EXPIRES_AT, exp)
            .apply()
        if (notifyRoadmapTask) {
            com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "POTION")
        }
    }

    fun isGabrielDropletActive(): Boolean {
        val exp = _gabrielDropletExpiresAt.value ?: return false
        return System.currentTimeMillis() < exp
    }

    fun useCryoInfusion(context: Context): Boolean = withStateLock {
        init(context)
        if (_cryoInfusionCount.value <= 0) return@withStateLock false
        val newCount = _cryoInfusionCount.value - 1
        _cryoInfusionCount.value = newCount
        _hasCryoBuffArmed.value = true
        val now = System.currentTimeMillis()
        getPrefs(context).edit().apply {
            putInt(KEY_POTION_CRYO_INFUSION, newCount)
            putBoolean(KEY_HAS_CRYO_BUFF_ARMED, true)
            if (newCount > 0) {
                putLong(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT, now + CRYO_AUTO_TRIGGER_DELAY_MILLIS)
            } else {
                remove(KEY_CRYO_INFUSION_AUTO_EXPIRES_AT)
            }
            apply()
        }
        com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "POTION")
        recordGlacialControlAction(context)
        true
    }

    fun consumeCryoBuffIfArmed(context: Context): Double = withStateLock {
        init(context)
        val prefs = getPrefs(context)
        checkAndAutoArmCryoIfExpired(prefs, System.currentTimeMillis())
        if (_hasCryoBuffArmed.value) {
            _hasCryoBuffArmed.value = false
            prefs.edit().putBoolean(KEY_HAS_CRYO_BUFF_ARMED, false).apply()
            return@withStateLock 100.0
        }
        0.0
    }

    fun useEternalRebirth(context: Context): Boolean = withStateLock {
        init(context)
        if (_eternalRebirthCount.value <= 0) return@withStateLock false
        val newCount = _eternalRebirthCount.value - 1
        _eternalRebirthCount.value = newCount
        _hasRebirthImmunity.value = true
        val editor = getPrefs(context).edit()
            .putInt(KEY_POTION_ETERNAL_REBIRTH, newCount)
            .putBoolean(KEY_HAS_REBIRTH_ACTIVE, true)
            .putBoolean(KEY_HAS_PENDING_OVERLOAD_RECOVERY, false)
        if (_titleRegrindTargets.value.containsKey(50)) {
            val updated = _titleRegrindTargets.value.toMutableMap().apply { remove(50) }
            _titleRegrindTargets.value = updated
            editor.putString(KEY_TITLE_REGRIND_TARGETS_JSON, regrindTargetsToJson(updated).toString())
        }
        editor.apply()
        unlockTitle(context, 50) // Unlock Gary Master
        unlockChallengeTitle(context, ProfileMasterInventory.TITLE_ID_PHOENIX_REBORN)
        com.example.data.roadmap.RoadmapManager.onActionOccurred(context, "POTION")
        com.example.data.roadmap.RoadmapManager.evaluateMilestoneFeats(context, hasRebirthImmunity = true)
        true
    }

    // SKIP KEYS INVENTORY (Cap: 30 keys per type)

    fun grantSkipKeys(context: Context, type: SkipKeyType, qty: Int = 1) = withStateLock {
        init(context)
        val prefs = getPrefs(context)
        when (type) {
            SkipKeyType.WOODEN -> {
                val count = (_woodenKeysCount.value + qty).coerceAtMost(30)
                _woodenKeysCount.value = count
                prefs.edit().putInt(KEY_KEYS_WOODEN, count).apply()
            }
            SkipKeyType.BRONZE -> {
                val count = (_bronzeKeysCount.value + qty).coerceAtMost(30)
                _bronzeKeysCount.value = count
                prefs.edit().putInt(KEY_KEYS_BRONZE, count).apply()
            }
            SkipKeyType.SILVER -> {
                val count = (_silverKeysCount.value + qty).coerceAtMost(30)
                _silverKeysCount.value = count
                prefs.edit().putInt(KEY_KEYS_SILVER, count).apply()
            }
        }
    }

    fun consumeSkipKey(context: Context, type: SkipKeyType): Boolean = withStateLock {
        init(context)
        val prefs = getPrefs(context)
        when (type) {
            SkipKeyType.WOODEN -> {
                if (_woodenKeysCount.value > 0) {
                    val count = _woodenKeysCount.value - 1
                    _woodenKeysCount.value = count
                    prefs.edit().putInt(KEY_KEYS_WOODEN, count).apply()
                    true
                } else false
            }
            SkipKeyType.BRONZE -> {
                if (_bronzeKeysCount.value > 0) {
                    val count = _bronzeKeysCount.value - 1
                    _bronzeKeysCount.value = count
                    prefs.edit().putInt(KEY_KEYS_BRONZE, count).apply()
                    true
                } else false
            }
            SkipKeyType.SILVER -> {
                if (_silverKeysCount.value > 0) {
                    val count = _silverKeysCount.value - 1
                    _silverKeysCount.value = count
                    prefs.edit().putInt(KEY_KEYS_SILVER, count).apply()
                    true
                } else false
            }
        }
    }

    fun resetSkipKeysToZero(context: Context) = withStateLock {
        init(context)
        _woodenKeysCount.value = 0
        _bronzeKeysCount.value = 0
        _silverKeysCount.value = 0
        getPrefs(context).edit()
            .putInt(KEY_KEYS_WOODEN, 0)
            .putInt(KEY_KEYS_BRONZE, 0)
            .putInt(KEY_KEYS_SILVER, 0)
            .apply()
    }

    /**
     * Resets consumables (potions, active potion effects, and skip-keys) to zero,
     * and clears/locks all unlocked Titles and Avatars back to their initial starter state.
     */
    fun resetAllProgressToZero(context: Context) = withStateLock {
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

    fun exportSnapshot(context: Context): JSONObject = withStateLock {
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

    fun restoreSnapshot(context: Context, json: JSONObject, replaceExisting: Boolean) = withStateLock {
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

    private fun resolveEquippedFrameTitle(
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

    private fun findTitleSpec(titleId: Int): TitleItem? = when (titleId) {
        ProfileMasterInventory.MILESTONE_PEAK_TITLE.id -> ProfileMasterInventory.MILESTONE_PEAK_TITLE
        else -> ProfileMasterInventory.MASTER_TITLES.find { it.id == titleId }
            ?: ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES.find { it.id == titleId }
    }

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

    private fun parseRegrindTargets(rawJson: String?): Map<Int, TitleRegrindTarget> {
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

    private fun regrindTargetsToJson(map: Map<Int, TitleRegrindTarget>): JSONArray {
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

    private fun parseSpecialStrikerNames(rawJson: String?): Map<Int, String> {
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

    private fun specialStrikerNamesToJson(map: Map<Int, String>): JSONObject {
        val obj = JSONObject()
        map.entries.sortedBy { it.key }.forEach { (titleId, name) ->
            val trimmed = name.trim()
            if (trimmed.isNotBlank()) {
                obj.put(titleId.toString(), trimmed)
            }
        }
        return obj
    }

    private fun normalizeGooglePhotoUrl(rawUrl: String?): String? {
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

    fun resetForTesting(context: Context) = withStateLock {
        isInitialized = false
        init(context)
    }

    /**
     * Clears all cached local Profile state in memory and SharedPreferences when offline
     * so zero personal or progression data renders without internet.
     */
    fun clearForOfflineState(context: Context) = withStateLock {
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
}
