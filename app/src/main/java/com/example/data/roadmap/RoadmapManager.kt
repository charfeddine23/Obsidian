package com.example.data.roadmap

import android.content.Context
import android.content.SharedPreferences
import com.example.data.flame.FlameManager
import com.example.data.profile.PotionType
import com.example.data.profile.ProfileManager
import com.example.data.profile.SkipKeyType
import com.example.data.withStateLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Singleton state and persistence manager for:
 * - 500-Station Wavy Roadmap & Station Claims (Smooth exponential XP scaling from 1,345 to 1,000,000 XP)
 * - 1000-Task Matrix & Progression Engine
 * - Carry-Over & Non-Repeating Consumption Rotation Engine:
 *   * Daily (5), Weekly (7), Monthly (10): completed/skipped tasks vanish immediately and never repeat;
 *     uncompleted pending tasks persist across cycles; open slots refill dynamically on new cycles.
 *   * Annual (250): all 250 shown from day one; skip-keys prohibited; completed tasks archive to the bottom.
 * - Cyber Inventory (Skip Keys & Protective Shields)
 */
object RoadmapManager {

    private const val PREFS_NAME = "strikepulse_roadmap_prefs"

    internal const val KEY_TOTAL_XP = "key_total_xp"
    internal const val KEY_CLAIMED_STATIONS = "key_claimed_stations"
    internal const val KEY_COMPLETED_TASK_IDS = "key_completed_task_ids"
    internal const val KEY_COMPLETED_TASK_TIMESTAMPS = "key_completed_task_timestamps"
    internal const val KEY_LAST_DAILY_DATE = "key_last_daily_date"
    internal const val KEY_LAST_WEEKLY_CODE = "key_last_weekly_code"
    internal const val KEY_LAST_MONTHLY_CODE = "key_last_monthly_code"
    internal const val KEY_DAILY_TASKS_JSON = "key_daily_tasks_json"
    internal const val KEY_WEEKLY_TASKS_JSON = "key_weekly_tasks_json"
    internal const val KEY_MONTHLY_TASKS_JSON = "key_monthly_tasks_json"
    internal const val KEY_YEARLY_TASKS_JSON = "key_yearly_tasks_json"

    // Shields Inventory
    internal const val KEY_SHIELDS_24H = "key_shields_24h"
    internal const val KEY_SHIELDS_48H = "key_shields_48h"
    internal const val KEY_SHIELDS_72H = "key_shields_72h"
    internal const val KEY_XP_HISTORY_JSON = "key_xp_history_json"
    internal const val MAX_XP_HISTORY_ENTRIES = 5000

    // Flows (Tasks XP strictly starts at 0L; Roadmap stations only act as unlock thresholds)
    internal val _totalXp = MutableStateFlow(0L)
    val totalXp: StateFlow<Long> = _totalXp.asStateFlow()

    internal val _xpHistory = MutableStateFlow<List<XpHistoryEntry>>(emptyList())
    val xpHistory: StateFlow<List<XpHistoryEntry>> = _xpHistory.asStateFlow()

    internal val _claimedStations = MutableStateFlow<Set<Int>>(emptySet())
    val claimedStations: StateFlow<Set<Int>> = _claimedStations.asStateFlow()

    internal val _completedTaskIds = MutableStateFlow<Set<String>>(emptySet())
    val completedTaskIds: StateFlow<Set<String>> = _completedTaskIds.asStateFlow()

    internal val _completedTaskTimestamps = MutableStateFlow<Map<String, Long>>(emptyMap())
    val completedTaskTimestamps: StateFlow<Map<String, Long>> = _completedTaskTimestamps.asStateFlow()

    internal val _dailyTasks = MutableStateFlow<List<TaskItem>>(emptyList())
    val dailyTasks: StateFlow<List<TaskItem>> = _dailyTasks.asStateFlow()

    internal val _weeklyTasks = MutableStateFlow<List<TaskItem>>(emptyList())
    val weeklyTasks: StateFlow<List<TaskItem>> = _weeklyTasks.asStateFlow()

    internal val _monthlyTasks = MutableStateFlow<List<TaskItem>>(emptyList())
    val monthlyTasks: StateFlow<List<TaskItem>> = _monthlyTasks.asStateFlow()

    internal val _yearlyTasks = MutableStateFlow<List<TaskItem>>(emptyList())
    val yearlyTasks: StateFlow<List<TaskItem>> = _yearlyTasks.asStateFlow()
    val everlastingTasks: StateFlow<List<TaskItem>> = _yearlyTasks.asStateFlow()

    fun getRemainingPoolCount(period: TaskPeriod): Int {
        val completed = _completedTaskIds.value
        return when (period) {
            TaskPeriod.DAILY -> TaskPools.ALL_DAILY_TASKS.count { !completed.contains(it.id) }
            TaskPeriod.WEEKLY -> TaskPools.ALL_WEEKLY_TASKS.count { !completed.contains(it.id) }
            TaskPeriod.MONTHLY -> TaskPools.ALL_MONTHLY_TASKS.count { !completed.contains(it.id) }
            TaskPeriod.YEARLY, TaskPeriod.EVERLASTING -> TaskPools.ALL_EVERLASTING_TASKS.count { !completed.contains(it.id) }
        }
    }

    // Inventory Skip Keys (Single source of truth via ProfileManager: Wooden, Bronze, Silver)
    val woodenKeysCount: StateFlow<Int> get() = ProfileManager.woodenKeysCount
    val bronzeKeysCount: StateFlow<Int> get() = ProfileManager.bronzeKeysCount
    val silverKeysCount: StateFlow<Int> get() = ProfileManager.silverKeysCount

    // Shields Inventory
    internal val _shields24h = MutableStateFlow(0)
    val shields24h: StateFlow<Int> = _shields24h.asStateFlow()

    internal val _shields48h = MutableStateFlow(0)
    val shields48h: StateFlow<Int> = _shields48h.asStateFlow()

    internal val _shields72h = MutableStateFlow(0)
    val shields72h: StateFlow<Int> = _shields72h.asStateFlow()

    internal var isInitialized = false

    internal fun getPrefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun init(context: Context) = withStateLock {
        initImpl(context)
    }

    @JvmOverloads
    fun refreshCyclesIfNeeded(context: Context, nowMillis: Long = System.currentTimeMillis()) = withStateLock {
        refreshCyclesIfNeededImpl(context, nowMillis)
    }

    fun resetForTesting(context: Context) = withStateLock {
        resetForTestingImpl(context)
    }

    fun resetStateForFreshOnlineSession(context: Context) = withStateLock {
        resetStateForFreshOnlineSessionImpl(context)
    }

    /**
     * Clears all displayed in-memory and cached local Roadmap XP, stations, tasks, and shields
     * when offline so zero user/progression data renders without internet.
     */
    fun clearForOfflineState(context: Context) = withStateLock {
        clearForOfflineStateImpl(context)
    }

    fun resetInventoryToZero(context: Context) = withStateLock {
        resetInventoryToZeroImpl(context)
    }

    /**
     * Hard reset / wipe of all task completion states across Daily, Weekly, Monthly, and Annual pools.
     * Triggered by 5-second long-press on the Profile card.
     * Note: Permanent Titles & Avatars in ProfileManager remain untouched.
     */
    fun hardResetAllTaskCompletionStates(context: Context) = withStateLock {
        hardResetAllTaskCompletionStatesImpl(context)
    }

    fun syncShieldInventoryCounts(
        context: Context,
        shields24h: Int,
        shields48h: Int,
        shields72h: Int
    ) = withStateLock {
        syncShieldInventoryCountsImpl(context, shields24h, shields48h, shields72h)
    }

    /**
     * Literally resets all Roadmap levels, XP (back to 0 XP / Station 0), claimed stations,
     * completed tasks, and shield inventory counts back to zero.
     */
    @JvmOverloads
    fun resetAllLevelsToZero(
        context: Context,
        excludedPersonIds: Set<Long> = emptySet()
    ) = withStateLock {
        resetAllLevelsToZeroImpl(context, excludedPersonIds)
    }

    data class StageXpProgress(
        val unlockedStationId: Int,
        val nextStationId: Int,
        val currentStageXp: Long,
        val nextStageRequiredXp: Long,
        val remainingXpForNextStage: Long,
        val progressFraction: Float
    )

    /**
     * Calculates the highest unlocked station (0 to 700) using non-cumulative per-stage XP:
     * unlocking station `k` consumes `getRequiredXpForStation(k)` XP so station `k + 1`
     * must be earned from 0 XP up to `getRequiredXpForStation(k + 1)`.
     */
    fun calculateUnlockedStationId(currentXp: Long): Int {
        val safeXp = currentXp.coerceAtLeast(0L)
        for (s in TaskPools.TOTAL_STATIONS_COUNT downTo 1) {
            if (safeXp >= TaskPools.getCumulativeXpForStation(s)) {
                return s
            }
        }
        return 0
    }

    /**
     * Returns the player's current-stage XP progress starting from 0 for the next locked station.
     */
    fun getStageProgress(currentXp: Long): StageXpProgress {
        val safeXp = currentXp.coerceAtLeast(0L)
        val unlocked = calculateUnlockedStationId(safeXp)
        if (unlocked >= TaskPools.TOTAL_STATIONS_COUNT) {
            val maxReq = TaskPools.getRequiredXpForStation(TaskPools.TOTAL_STATIONS_COUNT)
            return StageXpProgress(
                unlockedStationId = TaskPools.TOTAL_STATIONS_COUNT,
                nextStationId = TaskPools.TOTAL_STATIONS_COUNT,
                currentStageXp = maxReq,
                nextStageRequiredXp = maxReq,
                remainingXpForNextStage = 0L,
                progressFraction = 1f
            )
        }
        val nextId = unlocked + 1
        val consumedCumulative = TaskPools.getCumulativeXpForStation(unlocked)
        val stageXp = (safeXp - consumedCumulative).coerceAtLeast(0L)
        val nextReq = TaskPools.getRequiredXpForStation(nextId).coerceAtLeast(1L)
        val remaining = (nextReq - stageXp).coerceAtLeast(0L)
        val fraction = (stageXp.toFloat() / nextReq.toFloat()).coerceIn(0f, 1f)
        return StageXpProgress(
            unlockedStationId = unlocked,
            nextStationId = nextId,
            currentStageXp = stageXp,
            nextStageRequiredXp = nextReq,
            remainingXpForNextStage = remaining,
            progressFraction = fraction
        )
    }

    fun generateStations(totalXp: Long, claimedStations: Set<Int>): List<RoadmapStation> {
        val safeXp = totalXp.coerceAtLeast(0L)
        return (1..TaskPools.TOTAL_STATIONS_COUNT).map { id ->
            val stageCost = TaskPools.getRequiredXpForStation(id)
            val cumulativeCost = TaskPools.getCumulativeXpForStation(id)
            val state = when {
                claimedStations.contains(id) -> StationState.CLAIMED
                safeXp >= cumulativeCost -> StationState.UNLOCKED
                else -> StationState.LOCKED
            }
            RoadmapStation(
                id = id,
                requiredTotalXp = stageCost,
                state = state,
                reward = TaskPools.getRewardForStation(id)
            )
        }
    }

    fun getStationState(stationId: Int): StationState {
        if (_claimedStations.value.contains(stationId)) return StationState.CLAIMED
        val cumulativeReq = TaskPools.getCumulativeXpForStation(stationId)
        return if (_totalXp.value >= cumulativeReq) StationState.UNLOCKED else StationState.LOCKED
    }

    fun addXp(context: Context, amount: Int): Long = withStateLock {
        addXp(context, amount.toLong())
    }

    fun addXp(context: Context, amount: Long): Long = withStateLock {
        addXp(
            context = context,
            amount = amount,
            category = XpSourceCategory.SYSTEM,
            concernedParty = "تعديل النظام / مكافأة مباشرة",
            concernedPartyEn = "System / Direct Reward",
            detail = "",
            detailEn = ""
        )
    }

    fun addXp(
        context: Context,
        amount: Long,
        category: XpSourceCategory,
        concernedParty: String,
        concernedPartyEn: String = concernedParty,
        detail: String = "",
        detailEn: String = detail
    ): Long = withStateLock {
        initImpl(context)
        val newXp = (_totalXp.value + amount).coerceAtLeast(0L)
        _totalXp.value = newXp
        val editor = getPrefs(context).edit().putLong(KEY_TOTAL_XP, newXp)

        if (amount != 0L) {
            val now = System.currentTimeMillis()
            val entry = XpHistoryEntry(
                id = "${now}_${(1000..9999).random()}_${_xpHistory.value.size}",
                amount = amount,
                category = category,
                concernedParty = concernedParty.ifBlank { "النظام" },
                concernedPartyEn = concernedPartyEn.ifBlank { concernedParty.ifBlank { "System" } },
                detail = detail,
                detailEn = detailEn,
                timestamp = now
            )
            val updatedHistory = (listOf(entry) + _xpHistory.value).take(MAX_XP_HISTORY_ENTRIES)
            _xpHistory.value = updatedHistory
            editor.putString(KEY_XP_HISTORY_JSON, xpHistoryToJsonArrayImpl(updatedHistory).toString())
        }

        editor.apply()
        ProfileManager.onTotalXpUpdated(context, newXp)
        evaluateMilestoneFeatsImpl(
            context = context,
            flameScore = FlameManager.flameScore.value,
            totalXp = newXp,
            hasRebirthImmunity = ProfileManager.hasRebirthImmunity.value
        )
        newXp
    }

    fun addKey(context: Context, keyType: SkipKeyType, qty: Int = 1) = withStateLock {
        initImpl(context)
        ProfileManager.grantSkipKeys(context, keyType, qty)
    }

    fun claimStationReward(context: Context, stationId: Int): StationReward? = withStateLock {
        initImpl(context)
        val state = getStationState(stationId)
        if (state != StationState.UNLOCKED) return@withStateLock null

        val reward = TaskPools.getRewardForStation(stationId)
        val updatedSet = _claimedStations.value.toMutableSet()
        updatedSet.add(stationId)
        _claimedStations.value = updatedSet

        val strSet = updatedSet.map { it.toString() }.toSet()
        getPrefs(context).edit().putStringSet(KEY_CLAIMED_STATIONS, strSet).apply()

        applyReward(context, reward)
        ProfileManager.onStationUnlocked(context, stationId)
        // Roadmap stations are strictly one-way unlock thresholds fueled by Tasks XP;
        // claiming a station NEVER awards XP or triggers any tasks.
        reward
    }

    private fun applyReward(context: Context, reward: StationReward) {
        when (reward.type) {
            RewardType.SHIELD_24H -> {
                val total = FlameManager.grant1DayShield(context, reward.quantity)
                _shields24h.value = total
                getPrefs(context).edit().putInt(KEY_SHIELDS_24H, total).apply()
            }
            RewardType.SHIELD_48H -> {
                val total = FlameManager.grant48hShield(context, reward.quantity)
                _shields48h.value = total
                getPrefs(context).edit().putInt(KEY_SHIELDS_48H, total).apply()
            }
            RewardType.SHIELD_72H -> {
                val total = FlameManager.grantManualShield(
                    context = context,
                    days = 3,
                    count = reward.quantity,
                    reason = "Roadmap Station Reward"
                )
                _shields72h.value = total
                getPrefs(context).edit().putInt(KEY_SHIELDS_72H, total).apply()
            }
            RewardType.KEY_WOODEN -> ProfileManager.grantSkipKeys(context, SkipKeyType.WOODEN, reward.quantity)
            RewardType.KEY_BRONZE -> ProfileManager.grantSkipKeys(context, SkipKeyType.BRONZE, reward.quantity)
            RewardType.KEY_SILVER -> ProfileManager.grantSkipKeys(context, SkipKeyType.SILVER, reward.quantity)
            RewardType.POTION_PULSE_ELIXIR -> ProfileManager.grantPotion(context, PotionType.PULSE_ELIXIR, reward.quantity, notifyRoadmapTask = false)
            RewardType.POTION_SHADOW_SERUM -> ProfileManager.grantPotion(context, PotionType.SHADOW_GRIP_SERUM, reward.quantity, notifyRoadmapTask = false)
            RewardType.POTION_GABRIEL_DROPLET -> ProfileManager.grantPotion(context, PotionType.GABRIEL_PURITY_DROPLET, reward.quantity, notifyRoadmapTask = false)
            RewardType.POTION_CRYO_INFUSION -> ProfileManager.grantPotion(context, PotionType.ABSOLUTE_CRYO_INFUSION, reward.quantity, notifyRoadmapTask = false)
            RewardType.POTION_ETERNAL_REBIRTH -> ProfileManager.grantPotion(context, PotionType.ETERNAL_REBIRTH_ELIXIR, reward.quantity, notifyRoadmapTask = false)
            RewardType.REWARD_AVATAR, RewardType.REWARD_TITLE -> Unit
        }
    }

    /**
     * Collects ("جمع") a task that has reached READY_TO_CLAIM via user actions:
     * - Awards XP bounty.
     * - Records task permanently in completedTaskIds & completedTaskTimestamps (visible in Tasks Ledger).
     * - For Daily / Weekly / Monthly: replaces slot immediately with a fresh non-repeating task
     *   locked with a countdown until next midnight (Daily), Sunday 12 AM (Weekly), or 1st of month (Monthly).
     * - For Eternal / Annual: transfers directly out of the active Eternal list into the Completed Tasks Ledger.
     */
    fun claimTaskReward(context: Context, taskId: String): Boolean = withStateLock {
        finalizeAndReplaceTaskImpl(context, taskId, allowPendingDirect = false)
    }

    /**
     * Completes/collects a task directly (supports both READY_TO_CLAIM and direct programmatic completion).
     */
    fun completeTask(context: Context, taskId: String): Boolean = withStateLock {
        finalizeAndReplaceTaskImpl(context, taskId, allowPendingDirect = true)
    }

    /**
     * Consumes an Inventory Skip Key (Wooden, Bronze, or Silver) to skip a Daily, Weekly, or Monthly task:
     * - Locked replacement tasks cannot be skipped until their cycle window opens.
     * - Permanently enters completedTaskIds + Tasks Ledger and draws 1 replacement task locked until next cycle.
     * - Eternal / Yearly tasks cannot be skipped.
     */
    fun useSkipKeyForTask(context: Context, taskId: String): Boolean = withStateLock {
        useSkipKeyForTaskImpl(context, taskId)
    }

    /**
     * Auto-increments progress for matching UNLOCKED pending tasks across D/W/M and Eternal pools.
     * - When a task reaches its targetCount, it enters READY_TO_CLAIM and stays visible until the user
     *   explicitly taps Collect ("جمع"). No XP is awarded until collection.
     * - Locked replacement tasks (unlockAtMillis > now) do not progress until their grant timer expires.
     */
    @JvmOverloads
    fun onActionOccurred(context: Context, actionType: String, nowMillis: Long = System.currentTimeMillis()) = withStateLock {
        onActionOccurredImpl(context, actionType, nowMillis)
    }

    /**
     * Builds a complete 1,000-task snapshot for the Tasks Ledger ("دفتر المهام المنجزة") showing
     * every completed, ready-to-claim, active in-progress, cooldown-waiting, and remaining pool task
     * along with its live progress counts.
     */
    fun getTasksLedgerSnapshot(): List<TaskLedgerEntry> = getTasksLedgerSnapshotImpl()

    /**
     * Toggles any task card state (uncompleted <-> completed) via the Tasks Ledger 10-second
     * long-press interaction while strictly preserving all previously earned XP and XP history.
     *
     * @return `true` if the task is now COMPLETED, `false` if now UNCOMPLETED, or `null` if not found.
     */
    fun toggleTaskCompletionPreservingXp(context: Context, taskId: String): Boolean? = withStateLock {
        toggleTaskCompletionPreservingXpImpl(context, taskId)
    }

    /**
     * Evaluates the 15 Eternal apex feats ("GENERAL" tag) against live Flame Score,
     * Biological Testosterone calibration percentage, and Station 500 + Eternal Rebirth merit.
     * Ignored while FlameManager simulation preview mode is active.
     */
    @JvmOverloads
    fun evaluateMilestoneFeats(
        context: Context,
        flameScore: Double = FlameManager.flameScore.value,
        totalXp: Long = _totalXp.value,
        hasRebirthImmunity: Boolean = ProfileManager.hasRebirthImmunity.value
    ) = withStateLock {
        evaluateMilestoneFeatsImpl(context, flameScore, totalXp, hasRebirthImmunity)
    }

    /**
     * Synchronizes cumulative counts from persisted database Records (individuals, strikes, and
     * genuine non-estimate Deflame / Girl logs) into uncompleted Eternal ("الدائمة / الأبدية") tasks.
     * Daily, Weekly, and Monthly rotational tasks remain strictly scoped to live in-cycle actions.
     */
    @JvmOverloads
    fun syncEternalTasksFromRecords(
        context: Context,
        totalPersons: Int,
        totalStrikes: Int,
        totalDeflame: Int = 0,
        totalGirl: Int = 0
    ) = withStateLock {
        syncEternalTasksFromRecordsImpl(context, totalPersons, totalStrikes, totalDeflame, totalGirl)
    }

    /**
     * Advances matching pending Eternal tasks by [delta] units in one pass (used when historical
     * records are added after a baseline reset).
     */
    fun advanceEternalActionBy(
        context: Context,
        actionType: String,
        delta: Int
    ) = withStateLock {
        advanceEternalActionByImpl(context, actionType, delta)
    }

    fun exportSnapshot(context: Context): JSONObject = withStateLock {
        exportSnapshotImpl(context)
    }

    fun restoreSnapshot(context: Context, json: JSONObject, replaceExisting: Boolean) = withStateLock {
        restoreSnapshotImpl(context, json, replaceExisting)
    }
}
