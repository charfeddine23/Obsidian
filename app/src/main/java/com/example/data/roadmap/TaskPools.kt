package com.example.data.roadmap

/**
 * 1000-Task Matrix & Exponential Roadmap XP Engine for StrikePulse:
 * - Exactly 1000 Tasks across 4 Categories (250 Daily, 250 Weekly, 250 Monthly, 250 Annual/Everlasting)
 * - Total XP Pool across all 1000 tasks: Exactly 434,725 XP
 * - 500 Stations Exponential Curve: Station 1 = 1,345 XP, Station 500 = 1,000,000 XP
 * - Realistic Timeframe Scaling:
 *   * Daily (5 active slots): Light, practical 24h micro-discipline & single-action triggers
 *   * Weekly (7 active slots): 7-day consistency, streaks, strategic potions & moderate key allocation
 *   * Monthly (10 active slots): Medium-term systemic progression & structured milestones
 *   * Eternal (all 250 displayed at once): Timeless open-ended macro-achievements with no deadline (skip-keys strictly prohibited)
 * - Progressive Ordering: Catalogs and active slices are strictly ordered from easiest to hardest,
 *   with XP rewards scaling monotonically with true effort.
 */
object TaskPools {

    const val TOTAL_TASKS_COUNT = 1000
    const val CATEGORY_TASKS_COUNT = 250
    const val TOTAL_XP_POOL = 434725L
    const val BASE_STATIONS_COUNT = 500
    const val TOTAL_STATIONS_COUNT = 700
    const val ROADMAP_LEVEL_1_XP = 1345L
    const val ROADMAP_LEVEL_500_XP = 1_000_000L
    const val ROADMAP_LEVEL_700_XP = 20_000_000L
    const val DAILY_FULFILLMENT_WINDOW_MILLIS = 24L * 60L * 60L * 1000L
    const val WEEKLY_FULFILLMENT_WINDOW_MILLIS = 7L * 24L * 60L * 60L * 1000L
    const val MONTHLY_FULFILLMENT_WINDOW_MILLIS = 30L * 24L * 60L * 60L * 1000L

    internal data class TaskBlueprint(
        val title: String,
        val description: String,
        val titleEn: String,
        val descriptionEn: String,
        val targetCount: Int,
        val difficultyTier: Int,  // 1 = Easy, 2 = Medium, 3 = Challenging, 4 = Elite
        val difficultyScore: Int, // Fine-grained effort score for monotonic ordering & XP mapping
        val actionTag: String
    )

    // ==========================================
    // 5-TIER REWARD MATRIX (BILINGUAL)
    // ==========================================

    val HIERARCHICAL_REWARDS = listOf(
        // Tier 1: 24h Protective Shield
        StationReward(
            type = RewardType.SHIELD_24H,
            title = "درع حماية 24 ساعة (يُخزن في المخزون)",
            description = "يُضاف إلى مخزون الدروع لتفعيله يدوياً وحماية الشعلة لمدة 24 ساعة",
            iconName = "shield_24h",
            quantity = 1,
            titleEn = "24h Protective Shield (Inventory)",
            descriptionEn = "Stored in your Shield Inventory for manual activation to pause +3 daily inactivity for 24h"
        ),
        // Tier 2: Wooden Skip Key
        StationReward(
            type = RewardType.KEY_WOODEN,
            title = "مفتاح تجاوز خشبي (Wooden Key)",
            description = "مفتاح باستعمال واحد لتجاوز المهام اليومية مع حصد نقاط XP فورياً",
            iconName = "key_wooden",
            quantity = 1,
            titleEn = "Wooden Skip Key",
            descriptionEn = "Single-use key to bypass eligible tasks and claim XP immediately"
        ),
        // Tier 3: Pulse Elixir
        StationReward(
            type = RewardType.POTION_PULSE_ELIXIR,
            title = "إكسير النبض (Pulse Elixir)",
            description = "يضيف +5 نقاط إضافية لزر التبريد Deflame للـ 3 تفعيلات القادمة",
            iconName = "potion_pulse",
            quantity = 1,
            titleEn = "Pulse Elixir",
            descriptionEn = "Adds +5 bonus cooldown power to your next 3 Deflame activations"
        ),
        // Tier 1: 48h Shield
        StationReward(
            type = RewardType.SHIELD_48H,
            title = "درع حماية 48 ساعة (يُخزن في المخزون)",
            description = "يُضاف إلى مخزون الدروع لتفعيله يدوياً وحماية الشعلة لمدة يومين كاملين",
            iconName = "shield_48h",
            quantity = 1,
            titleEn = "48h Protective Shield (Inventory)",
            descriptionEn = "Stored in your Shield Inventory for manual activation to guard flame for 2 full days"
        ),
        // Tier 2: Bronze Skip Key
        StationReward(
            type = RewardType.KEY_BRONZE,
            title = "مفتاح تجاوز برونزي (Bronze Key)",
            description = "مفتاح استثنائي باستعمالين لتجاوز المهام وحصد نقاط XP فورياً",
            iconName = "key_bronze",
            quantity = 1,
            titleEn = "Bronze Skip Key",
            descriptionEn = "Tactical key with 2 skip charges for eligible tasks with instant XP"
        ),
        // Tier 3: Shadow-Grip Serum
        StationReward(
            type = RewardType.POTION_SHADOW_SERUM,
            title = "مصل قبضة الظل (Shadow-Grip Serum)",
            description = "يقلل وتيرة صعود نقاط الخمول بنسبة 50% لمدة 3 أيام متتالية",
            iconName = "potion_shadow",
            quantity = 1,
            titleEn = "Shadow-Grip Serum",
            descriptionEn = "Reduces inactivity flame buildup rate by 50% for 3 consecutive days"
        ),
        // Tier 1: 72h Shield
        StationReward(
            type = RewardType.SHIELD_72H,
            title = "درع حماية 72 ساعة (يُخزن في المخزون)",
            description = "يُضاف إلى مخزون الدروع لتفعيله يدوياً وحماية الشعلة لـ 3 أيام متتالية",
            iconName = "shield_72h",
            quantity = 1,
            titleEn = "72h Protective Shield (Inventory)",
            descriptionEn = "Stored in your Shield Inventory for manual activation for 3 consecutive days of protection"
        ),
        // Tier 2: Silver Skip Key
        StationReward(
            type = RewardType.KEY_SILVER,
            title = "مفتاح تجاوز فضي (Silver Key)",
            description = "مفتاح متقدم بثلاثة استعمالات لتجاوز المهام وحصد نقاط XP فورياً",
            iconName = "key_silver",
            quantity = 1,
            titleEn = "Silver Skip Key",
            descriptionEn = "Advanced key with 3 skip charges for tough eligible tasks with instant XP"
        ),
        // Tier 3: Gabriel's Purity Droplet
        StationReward(
            type = RewardType.POTION_GABRIEL_DROPLET,
            title = "قطرة نقاء جبريل (Gabriel's Droplet)",
            description = "تُسرّع نمو نقاط الشعلة بنسبة 50% لمدة 7 أيام (تفعيل تلقائي وفوري)",
            iconName = "potion_gabriel",
            quantity = 1,
            titleEn = "Gabriel's Purity Droplet",
            descriptionEn = "Accelerates daily flame energy growth by 50% for 7 days (instant auto-activation)"
        ),
        // Tier 3: Absolute Cryo-Infusion
        StationReward(
            type = RewardType.POTION_CRYO_INFUSION,
            title = "الحقن التجميدي المطلق (Cryo-Infusion)",
            description = "+100 نقطة بونص لتعزيز الستريك التالي (تفعيل اختياري)",
            iconName = "potion_cryo",
            quantity = 1,
            titleEn = "Absolute Cryo-Infusion",
            descriptionEn = "+100 bonus stability boost for your next strike (manual activation)"
        )
    )

    fun getRewardForStation(stationId: Int): StationReward {
        return when {
            stationId == 500 -> StationReward(
                type = RewardType.POTION_ETERNAL_REBIRTH,
                title = "جرعة الانبعاث الأبدي + لقب سيد النقوشة",
                description = "الجائزة الكبرى للمحطة 500: تمنح درع مناعة أبدي ضد التصفير ولقب سيد النقوشة (Gary Master)",
                iconName = "potion_rebirth",
                quantity = 1,
                titleEn = "Eternal Resurgence Potion + Gary Master Title",
                descriptionEn = "Station 500 Grand Prize: Grants permanent reset immunity shield and the legendary Gary Master title"
            )
            stationId == 700 -> StationReward(
                type = RewardType.POTION_ETERNAL_REBIRTH,
                title = "تاج الهاوية المتجمدة: محطة 700",
                description = "قمة العصر الجليدي المطلقة (20 مليون XP): جرعتا انبعاث أبدي لحصانة مطلقة وسط الجليد السحيق",
                iconName = "potion_rebirth",
                quantity = 2,
                titleEn = "Frozen Abyss Crown: Station 700",
                descriptionEn = "Ultimate Glacial Summit (20M XP): 2x Eternal Resurgence Potions for absolute deep-freeze mastery"
            )
            stationId == 600 -> StationReward(
                type = RewardType.POTION_CRYO_INFUSION,
                title = "قلب التجميد السحيق: محطة 600",
                description = "منتصف العصر الجليدي: 3 جرعات حقن تجميدي مطلق لتبريد أعتى التقلبات",
                iconName = "potion_cryo",
                quantity = 3,
                titleEn = "Deep Cryo Core: Station 600",
                descriptionEn = "Permafrost Midpoint Milestone: 3x Absolute Cryo-Infusion boosts forged in eternal ice"
            )
            stationId > 500 && stationId % 20 == 0 -> StationReward(
                type = RewardType.KEY_SILVER,
                title = "نخبة العصر الجليدي: محطة #$stationId",
                description = "معلم جليدي متقدم: 3 مفاتيح فضية محفورة بالصقيع لتجاوز المهام وحصد الـ XP",
                iconName = "key_silver",
                quantity = 3,
                titleEn = "Glacial Elite Milestone: Station #$stationId",
                descriptionEn = "Deep Permafrost Milestone: 3x Frost-Forged Silver Skip Keys for instant XP mastery"
            )
            stationId > 500 && stationId % 10 == 0 -> StationReward(
                type = RewardType.POTION_CRYO_INFUSION,
                title = "صقيع الأعماق: محطة #$stationId",
                description = "جائزة المنطقة الجليدية كل 10 مستويات: جرعتا حقن تجميدي مطلق لتعزيز الثبات",
                iconName = "potion_cryo",
                quantity = 2,
                titleEn = "Permafrost Vault: Station #$stationId",
                descriptionEn = "Glacial Tier Milestone: 2x Absolute Cryo-Infusion vials sealed in glacial crystal"
            )
            stationId % 20 == 0 -> StationReward(
                type = RewardType.KEY_SILVER,
                title = "مكافأة نخبوية: محطة #$stationId",
                description = "جائزة المحطة العشرينية: مفتاحان فضيان لتجاوز المهام وفتح ألقاب وأفاتار حصرية في الملف الشخصي",
                iconName = "key_silver",
                quantity = 2,
                titleEn = "Elite Milestone: Station #$stationId",
                descriptionEn = "Every-20-Station Reward: 2x Silver Skip Keys plus exclusive Profile Title & Avatar unlocks"
            )
            else -> {
                val idx = (stationId - 1) % HIERARCHICAL_REWARDS.size
                val base = HIERARCHICAL_REWARDS[idx]
                if (stationId > BASE_STATIONS_COUNT) base.copy(quantity = 2) else base
            }
        }
    }

    /**
     * Smooth Exponential Wavy Roadmap XP Curve (700 Stations):
     * - Station 1: exactly 1,345 XP
     * - Stations 2..499: smooth monotonically rising progression
     * - Station 500: exactly 1,000,000 XP
     * - Stations 501..699: glacial zone continuation scaling exponentially
     * - Station 700: exactly 20,000,000 XP
     */
    fun getRequiredXpForStation(stationId: Int): Long {
        val s = stationId.coerceIn(1, TOTAL_STATIONS_COUNT)
        if (s == 1) return ROADMAP_LEVEL_1_XP
        if (s == BASE_STATIONS_COUNT) return ROADMAP_LEVEL_500_XP
        if (s == TOTAL_STATIONS_COUNT) return ROADMAP_LEVEL_700_XP
        return if (s < BASE_STATIONS_COUNT) {
            val ratio = ROADMAP_LEVEL_500_XP.toDouble() / ROADMAP_LEVEL_1_XP.toDouble()
            val power = (s - 1.0) / (BASE_STATIONS_COUNT - 1.0)
            Math.round(ROADMAP_LEVEL_1_XP.toDouble() * Math.pow(ratio, power))
        } else {
            val ratio = ROADMAP_LEVEL_700_XP.toDouble() / ROADMAP_LEVEL_500_XP.toDouble()
            val power = (s - BASE_STATIONS_COUNT).toDouble() / (TOTAL_STATIONS_COUNT - BASE_STATIONS_COUNT).toDouble()
            Math.round(ROADMAP_LEVEL_500_XP.toDouble() * Math.pow(ratio, power))
        }
    }

    private val CUMULATIVE_STATION_XP: LongArray by lazy {
        LongArray(TOTAL_STATIONS_COUNT + 1).apply {
            this[0] = 0L
            for (s in 1..TOTAL_STATIONS_COUNT) {
                this[s] = this[s - 1] + getRequiredXpForStation(s)
            }
        }
    }

    /**
     * Cumulative lifetime XP required to unlock [stationId] (0..700) when each stage
     * resets its XP progress bar to 0 upon completion and consumes its own cost.
     */
    fun getCumulativeXpForStation(stationId: Int): Long {
        return CUMULATIVE_STATION_XP[stationId.coerceIn(0, TOTAL_STATIONS_COUNT)]
    }

    // ==========================================
    // MATHEMATICALLY EXACT XP GENERATOR
    // ==========================================

    private fun generateExactXpList(n: Int, minV: Int, maxV: Int, targetSum: Int): List<Int> {
        val vals = IntArray(n) { i ->
            Math.round(minV + (maxV - minV).toDouble() * i / (n - 1)).toInt()
        }
        var diff = targetSum - vals.sum()
        var idx = 1
        while (diff != 0) {
            val step = if (diff > 0) 1 else -1
            if (vals[idx] + step in minV..maxV) {
                vals[idx] += step
                diff -= step
            }
            idx = (idx % (n - 2)) + 1
        }
        return vals.sorted()
    }

    val DAILY_XP_LIST: List<Int> = generateExactXpList(250, 50, 240, 36250)
    val WEEKLY_XP_LIST: List<Int> = generateExactXpList(250, 100, 290, 48750)
    val MONTHLY_XP_LIST: List<Int> = generateExactXpList(250, 200, 635, 104375)
    val EVERLASTING_XP_LIST: List<Int> = generateExactXpList(250, 500, 1480, 245350)

    val ALL_DAILY_TASKS: List<TaskItem> by lazy { buildDailyTasksImpl() }
    val ALL_WEEKLY_TASKS: List<TaskItem> by lazy { buildWeeklyTasksImpl() }
    val ALL_MONTHLY_TASKS: List<TaskItem> by lazy { buildMonthlyTasksImpl() }
    val ALL_EVERLASTING_TASKS: List<TaskItem> by lazy { buildEverlastingTasksImpl() }

    val ALL_1000_TASKS: List<TaskItem> by lazy {
        ALL_DAILY_TASKS + ALL_WEEKLY_TASKS + ALL_MONTHLY_TASKS + ALL_EVERLASTING_TASKS
    }

    private val taskByIdMap: Map<String, TaskItem> by lazy {
        ALL_1000_TASKS.associateBy { it.id }
    }

    fun findById(id: String): TaskItem? = taskByIdMap[id]

    // ==========================================
    // DATE SEED, GRANT SCHEDULE & COOLDOWN DELEGATES
    // ==========================================

    fun todayDateString(nowMillis: Long = System.currentTimeMillis()): String =
        todayDateStringImpl(nowMillis)

    fun daysBetweenDateStrings(startDate: String?, endDate: String): Int =
        daysBetweenDateStringsImpl(startDate, endDate)

    /**
     * Sunday-anchored Weekly cycle key (every Sunday 00:00 starts a new Weekly grant window).
     */
    fun currentWeekString(nowMillis: Long = System.currentTimeMillis()): String =
        currentWeekStringImpl(nowMillis)

    fun weeksBetweenWeekStrings(startWeek: String?, endWeek: String): Int =
        weeksBetweenWeekStringsImpl(startWeek, endWeek)

    /**
     * 1st-of-month anchored Monthly cycle key (the 1st of each month starts a new Monthly grant window).
     */
    fun currentMonthString(nowMillis: Long = System.currentTimeMillis()): String =
        currentMonthStringImpl(nowMillis)

    fun monthsBetweenMonthStrings(startMonth: String?, endMonth: String): Int =
        monthsBetweenMonthStringsImpl(startMonth, endMonth)

    /**
     * Next midnight (12:00 AM of tomorrow) in epoch millis for Daily replacement tasks.
     */
    fun nextDailyResetMillis(nowMillis: Long = System.currentTimeMillis()): Long =
        nextDailyResetMillisImpl(nowMillis)

    /**
     * Next Sunday at 12:00 AM (00:00:00) in epoch millis for Weekly replacement tasks.
     */
    fun nextSundayResetMillis(nowMillis: Long = System.currentTimeMillis()): Long =
        nextSundayResetMillisImpl(nowMillis)

    /**
     * 1st day of next month at 12:00 AM (00:00:00) in epoch millis for Monthly replacement tasks.
     */
    fun nextMonthlyResetMillis(nowMillis: Long = System.currentTimeMillis()): Long =
        nextMonthlyResetMillisImpl(nowMillis)

    fun getNextCycleResetMillis(period: TaskPeriod, nowMillis: Long = System.currentTimeMillis()): Long =
        getNextCycleResetMillisImpl(period, nowMillis)

    fun formatRemainingCountdown(unlockAtMillis: Long, nowMillis: Long, lang: String): String =
        formatRemainingCountdownImpl(unlockAtMillis, nowMillis, lang)

    fun sortTasksProgressively(tasks: List<TaskItem>, nowMillis: Long = System.currentTimeMillis()): List<TaskItem> =
        sortTasksProgressivelyImpl(tasks, nowMillis)

    /**
     * Carries over all active, ready-to-claim, or still-cooling tasks from [existingPending],
     * clears expired cooldown locks once [nowMillis] >= unlockAtMillis, permanently excludes
     * anything in [completedIds], and dynamically fills open slots up to [batchSize].
     */
    fun fillActiveBatch(
        period: TaskPeriod,
        existingPending: List<TaskItem>,
        completedIds: Set<String>,
        seedKey: String,
        batchSize: Int,
        nowMillis: Long = System.currentTimeMillis(),
        expireStaleDailyProgress: Boolean = false,
        expireStaleWeeklyProgress: Boolean = false,
        expireStaleMonthlyProgress: Boolean = false
    ): List<TaskItem> = fillActiveBatchImpl(
        period = period,
        existingPending = existingPending,
        completedIds = completedIds,
        seedKey = seedKey,
        batchSize = batchSize,
        nowMillis = nowMillis,
        expireStaleDailyProgress = expireStaleDailyProgress,
        expireStaleWeeklyProgress = expireStaleWeeklyProgress,
        expireStaleMonthlyProgress = expireStaleMonthlyProgress
    )

    /**
     * Draws a single fresh replacement task after claiming/skipping a Daily, Weekly, or Monthly task.
     * The new task is stamped with [unlockAtMillis] (midnight / Sunday / 1st of month) so it displays
     * a live countdown timer until the user is permitted to complete it.
     */
    fun drawReplacementTask(
        period: TaskPeriod,
        excludedIds: Set<String>,
        unlockAtMillis: Long,
        seedMillis: Long = System.currentTimeMillis()
    ): TaskItem? = drawReplacementTaskImpl(period, excludedIds, unlockAtMillis, seedMillis)

    fun getRotatedDailyTasks(completedIds: Set<String>, dateStr: String = todayDateString()): List<TaskItem> =
        fillActiveBatch(TaskPeriod.DAILY, emptyList(), completedIds, dateStr, 5)

    fun getRotatedWeeklyTasks(completedIds: Set<String>, weekStr: String = currentWeekString()): List<TaskItem> =
        fillActiveBatch(TaskPeriod.WEEKLY, emptyList(), completedIds, weekStr, 7)

    fun getRotatedMonthlyTasks(completedIds: Set<String>, monthStr: String = currentMonthString()): List<TaskItem> =
        fillActiveBatch(TaskPeriod.MONTHLY, emptyList(), completedIds, monthStr, 10)

    /**
     * Eternal Master Goals Tasks (No deadline / No time limit):
     * - Unclaimed tasks (PENDING & READY_TO_CLAIM) remain open forever until genuinely achieved.
     * - Once claimed ("جمع"), completed Eternal tasks leave this active list and transfer directly
     *   to the Tasks Ledger ("دفتر المهام المنجزة").
     */
    fun getEverlastingTasks(
        completedIds: Set<String>,
        existingSaved: List<TaskItem> = emptyList()
    ): List<TaskItem> = getEverlastingTasksImpl(completedIds, existingSaved)
}
