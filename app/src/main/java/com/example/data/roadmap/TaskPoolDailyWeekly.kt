package com.example.data.roadmap

import com.example.data.profile.SkipKeyType

// ==========================================
// 1. DAILY TASKS POOL (250 REALISTIC 24H TASKS)
// ==========================================

private val dailyContexts = listOf(
    "النبضة الصباحية" to "Morning Pulse",
    "تهدئة الظهيرة" to "Midday Cooldown",
    "موازنة المساء" to "Evening Balance",
    "بروتوكول الأمان" to "Safety Protocol",
    "تثبيت النواة" to "Core Stabilization",
    "تبريد فوري" to "Instant Chill",
    "حاجز الانضباط" to "Discipline Barrier",
    "ضبط التردد" to "Frequency Tuning",
    "حماية الشعلة" to "Flame Guard",
    "تصفية الشحنات" to "Charge Purge",
    "إعادة المعايرة" to "Recalibration",
    "تأمين السلسلة" to "Streak Lock",
    "التحكم الدقيق" to "Precision Control",
    "مراقبة الاستقرار" to "Stability Check",
    "ختم اليوم" to "Day Seal"
)

private val dailySingleShieldContexts = listOf(
    "الحفاظ على الدرع النشط اليوم" to "Keep Active Shield Today",
    "تأمين الشعلة بدرع حماية لـ 24 ساعة" to "Secure Flame with 24h Shield",
    "تفعيل حاجز الوقاية ضد غرامة الخمول" to "Activate Inactivity Penalty Barrier",
    "صيانة الدرع الواقي للنظام اليوم" to "Maintain System Defense Shield Today",
    "إبقاء الشعلة تحت الحماية الدرعية" to "Keep Flame Under Shield Cover",
    "تغطية دورة اليوم بدرع حماية واحد" to "Cover Today's Cycle with One Shield",
    "درع الثبات اليومي ضد ارتفاع الخمول" to "Daily Stability Shield vs Inactivity",
    "تحصين السلسلة بدرع واحد فعال" to "Fortify Streak with 1 Active Shield",
    "تثبيت دفاعات الشعلة لليوم الكامل" to "Lock Flame Defenses for Full Day",
    "درع الوقاية الأول لصد نقاط الخمول" to "First Defense Shield vs +3 Penalty",
    "تفعيل خط الدفاع الدرعي اليوم" to "Engage Shield Defense Line Today",
    "تأمين النقاط عبر درع حماية نشط" to "Secure Score via Active Shield",
    "درع الاستقرار اليومي للشعلة" to "Daily Flame Stability Shield",
    "مراقبة الدرع الفعال وتجنب التراكم" to "Verify Active Shield & Prevent Drift",
    "حماية الـ 24 ساعة بدرع واحد مفعّل" to "24h Protection with One Active Shield",
    "تفعيل الدرع الوقائي في الفترة الصباحية" to "Morning Shield Activation",
    "تفعيل الدرع الوقائي في الفترة المسائية" to "Evening Shield Activation",
    "تأمين الرصيد ضد غرامة +3 نقاط اليومية" to "Block Daily +3 Inactivity Penalty",
    "التحقق من استمرار صلاحية الدرع اليوم" to "Confirm Active Shield Coverage",
    "تغطية اليوم بدرع السلسلة الوقائي" to "Cover Day with Streak Shield"
)

internal fun TaskPools.buildDailyTasksImpl(): List<TaskItem> {
    val blueprints = mutableListOf<TaskPools.TaskBlueprint>()

    // 1. Deflame Micro-Discipline (60 tasks: targets 1..8)
    val deflameDistribution = listOf(
        1 to 15, 2 to 12, 3 to 10, 4 to 8, 5 to 6, 6 to 4, 7 to 3, 8 to 2
    )
    deflameDistribution.forEach { (target, count) ->
        for (k in 0 until count) {
            val (ctxAr, ctxEn) = dailyContexts[(k + target) % dailyContexts.size]
            val tier = when {
                target <= 2 -> 1
                target <= 4 -> 2
                else -> 3
            }
            val countLabel = if (target == 1) "مرة واحدة" else "$target مرات"
            val enLabel = if (target == 1) "once" else "$target times"
            blueprints.add(
                TaskPools.TaskBlueprint(
                    title = "تبريد Deflame ($countLabel) — $ctxAr",
                    description = "اضغط على زر التخفيض Deflame $countLabel خلال اليوم للحفاظ على هدوء الشعلة ($ctxAr)",
                    titleEn = "Deflame Cooldown ($enLabel) — $ctxEn",
                    descriptionEn = "Tap the Deflame cooldown button $enLabel today to keep flame energy calm ($ctxEn).",
                    targetCount = target,
                    difficultyTier = tier,
                    difficultyScore = 10 + target * 14 + k,
                    actionTag = "DEFLAME"
                )
            )
        }
    }

    // 2. Girl Cooldown Micro-Discipline (60 tasks: targets 1..8)
    val girlDistribution = listOf(
        1 to 15, 2 to 12, 3 to 10, 4 to 8, 5 to 6, 6 to 4, 7 to 3, 8 to 2
    )
    girlDistribution.forEach { (target, count) ->
        for (k in 0 until count) {
            val (ctxAr, ctxEn) = dailyContexts[(k + target + 5) % dailyContexts.size]
            val tier = when {
                target <= 2 -> 1
                target <= 4 -> 2
                else -> 3
            }
            val countLabel = if (target == 1) "مرة واحدة" else "$target مرات"
            val enLabel = if (target == 1) "once" else "$target times"
            blueprints.add(
                TaskPools.TaskBlueprint(
                    title = "تبريد Girl ($countLabel) — $ctxAr",
                    description = "نفّذ تبريد النظام بالضغط على زر Girl $countLabel اليوم ضمن مسار ($ctxAr)",
                    titleEn = "Girl Cooldown ($enLabel) — $ctxEn",
                    descriptionEn = "Perform system cooldown using the Girl button $enLabel today ($ctxEn).",
                    targetCount = target,
                    difficultyTier = tier,
                    difficultyScore = 12 + target * 14 + k,
                    actionTag = "GIRL"
                )
            )
        }
    }

    // 3. Alternating Thermal Balance (45 tasks: targets 1..6)
    val balanceDistribution = listOf(
        1 to 12, 2 to 10, 3 to 9, 4 to 6, 5 to 5, 6 to 3
    )
    balanceDistribution.forEach { (target, count) ->
        for (k in 0 until count) {
            val (ctxAr, ctxEn) = dailyContexts[(k * 2 + target) % dailyContexts.size]
            val tier = when {
                target <= 2 -> 1
                target <= 4 -> 2
                else -> 3
            }
            val label = if (target == 1) "دورة واحدة" else "$target دورات"
            val enLabel = if (target == 1) "1 cycle" else "$target cycles"
            blueprints.add(
                TaskPools.TaskBlueprint(
                    title = "توازن حراري ($label) — $ctxAr",
                    description = "نفّذ $label من التبريد والتخفيض (Deflame أو Girl) اليوم لضبط الإيقاع ($ctxAr)",
                    titleEn = "Thermal Balance ($enLabel) — $ctxEn",
                    descriptionEn = "Complete $enLabel of Deflame or Girl cooldown today to balance rhythm ($ctxEn).",
                    targetCount = target,
                    difficultyTier = tier,
                    difficultyScore = 18 + target * 16 + k,
                    actionTag = "BALANCE"
                )
            )
        }
    }

    // 4. Realistic Daily Strikes (35 tasks: 1..3 strikes max per day)
    val strikeContexts = listOf(
        "الضربة النظيفة" to "Clean Strike",
        "تركيز الهدف" to "Target Focus",
        "تنفيذ دقيق" to "Precision Hit",
        "اختراق يومي" to "Daily Breakthrough",
        "نبضة الحسم" to "Decisive Pulse",
        "انضباط المسار" to "Track Discipline",
        "تسجيل موثق" to "Verified Log",
        "توقيت مثالي" to "Optimal Timing",
        "دقة الإصابة" to "Pinpoint Accuracy",
        "تثبيت السجل" to "Record Lock",
        "ضربة الاستهلال" to "Opening Strike",
        "ضربة الختام" to "Closing Strike",
        "مسار الصمود" to "Endurance Path",
        "ضربة الكفاءة" to "Efficiency Strike",
        "إنجاز فوري" to "Instant Execution",
        "تحدي اليوم" to "Today's Challenge",
        "إشارة التأكيد" to "Confirm Signal",
        "مناورة سريعة" to "Swift Maneuver"
    )
    for (k in 0 until 18) {
        val (sAr, sEn) = strikeContexts[k]
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "تسجيل سترايك واحد اليوم — $sAr",
                description = "نفّذ ضربة واحدة موثقة بالتاريخ والوقت دون تعريض الشعلة للضغط المفرط",
                titleEn = "Log 1 Strike Today — $sEn",
                descriptionEn = "Register 1 timestamped strike without exposing the flame to overload.",
                targetCount = 1,
                difficultyTier = 1,
                difficultyScore = 22 + k,
                actionTag = "STRIKE"
            )
        )
    }
    for (k in 0 until 11) {
        val (sAr, sEn) = strikeContexts[k]
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "تنفيذ سترايكين (2) منضبطين اليوم — $sAr",
                description = "سجّل ضربتين خلال 24 ساعة مع جاهزية الدرع الوقائي للحفاظ على الاستقرار",
                titleEn = "Log 2 Controlled Strikes Today — $sEn",
                descriptionEn = "Record 2 strikes within 24 hours while keeping protective stability ready.",
                targetCount = 2,
                difficultyTier = 2,
                difficultyScore = 68 + k * 2,
                actionTag = "STRIKE"
            )
        )
    }
    for (k in 0 until 6) {
        val (sAr, sEn) = strikeContexts[k]
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "ثلاثية يومية (3 سترايك) لتفعيل الدرع — $sAr",
                description = "سجّل 3 سترايكات اليوم لتفعيل درع الـ 7 أيام التلقائي دون تجاوز حد الحمل الأقصى",
                titleEn = "Daily Trio (3 Strikes) Shield Trigger — $sEn",
                descriptionEn = "Log 3 strikes today to trigger the automatic 7-day shield safely below overload.",
                targetCount = 3,
                difficultyTier = 3,
                difficultyScore = 115 + k * 3,
                actionTag = "STRIKE"
            )
        )
    }

    // 5. Daily Protective Shield Maintenance (20 tasks: strictly 1 action)
    dailySingleShieldContexts.forEachIndexed { idx, (labelAr, labelEn) ->
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = labelAr,
                description = "فعّل درع حماية واحداً أو حافظ على بقاء درعك نشطاً لحماية الشعلة من غرامة الـ +3 نقاط اليوم",
                titleEn = labelEn,
                descriptionEn = "Activate 1 protective shield or keep an active barrier to prevent today's +3 inactivity penalty.",
                targetCount = 1,
                difficultyTier = 1,
                difficultyScore = 16 + idx * 2,
                actionTag = "SHIELD"
            )
        )
    }

    // 6. Daily Profile Logging (14 tasks: 1..2 individuals)
    for (k in 0 until 10) {
        val (ctxAr, ctxEn) = dailyContexts[k]
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "إضافة فرد واحد للسجلات اليوم — $ctxAr",
                description = "أضف ملفاً جديداً واحداً إلى السجلات مع احتساب الحجم والتعزيز تلقائياً",
                titleEn = "Add 1 Profile to Roster Today — $ctxEn",
                descriptionEn = "Add 1 new profile to records with automatic Size and Boost calculation.",
                targetCount = 1,
                difficultyTier = 1,
                difficultyScore = 30 + k * 2,
                actionTag = "PERSON"
            )
        )
    }
    for (k in 0 until 4) {
        val (ctxAr, ctxEn) = dailyContexts[k + 10]
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "توثيق فردين (2) في السجلات اليوم — $ctxAr",
                description = "سجّل شخصين جديدين في قاعدة البيانات خلال اليوم ($ctxAr)",
                titleEn = "Log 2 New Profiles Today — $ctxEn",
                descriptionEn = "Register 2 new individuals in the database today ($ctxEn).",
                targetCount = 2,
                difficultyTier = 2,
                difficultyScore = 76 + k * 3,
                actionTag = "PERSON"
            )
        )
    }

    // 7. Single Tactical Skip-Key Use (8 tasks: strictly 1 key max)
    val singleKeyLabels = listOf(
        "استخدام مفتاح تجاوز واحد بتكتيك — فك العقدة" to "Use 1 Tactical Skip Key — Unblock Path",
        "تخطي مهمة متوقفة بمفتاح واحد — تسريع المسار" to "Bypass 1 Stalled Task — Speed Boost",
        "استثمار مفتاح تجاوز فردي اليوم — كفاءة XP" to "Invest 1 Skip Key Today — XP Efficiency",
        "تفعيل مفتاح واحد عند الحاجة — إدارة الموارد" to "Use 1 Key on Demand — Resource Flow",
        "استعمال مفتاح تجاوز منفرد — توفير الجهد" to "Spend 1 Single Skip Key — Save Effort",
        "تحرير مهمة عالقة بمفتاح واحد — مرونة يومية" to "Clear 1 Blocker with 1 Key — Flexibility",
        "صرف مفتاح واحد بحكمة اليوم — خطة التقدم" to "Allocate 1 Key Wisely — Growth Plan",
        "استخدام مفتاح تجاوز واحد اليوم — دعم المحطة" to "Deploy 1 Skip Key Today — Station Support"
    )
    singleKeyLabels.forEachIndexed { idx, (labelAr, labelEn) ->
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = labelAr,
                description = "استعمل مفتاح تجاوز واحداً فقط عند الحاجة لتحصيل نقاط XP دون هدر المخزون",
                titleEn = labelEn,
                descriptionEn = "Use just 1 skip key strategically to earn instant XP without wasting inventory.",
                targetCount = 1,
                difficultyTier = 2,
                difficultyScore = 58 + idx * 2,
                actionTag = "KEY"
            )
        )
    }

    // 8. Daily Tactical Potion / Station Claim (8 tasks: 1 action)
    for (k in 0 until 4) {
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "تفعيل جرعة سيبرانية واحدة اليوم — تعزيز #${k + 1}",
                description = "استفد من المخزون السيبراني بتفعيل جرعة واحدة داعمة للشعلة أو التبريد",
                titleEn = "Activate 1 Cyber Potion Today — Boost #${k + 1}",
                descriptionEn = "Use 1 potion from your cyber inventory to boost flame stability or cooldown.",
                targetCount = 1,
                difficultyTier = 2,
                difficultyScore = 64 + k * 3,
                actionTag = "POTION"
            )
        )
    }
    for (k in 0 until 4) {
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "ضبط تردد التهدئة (ضغطتان) — مسار التوازن #${k + 1}",
                description = "نفّذ ضغطتي تهدئة اليوم عبر زر Deflame أو Girl لتعزيز الانضباط اليومي",
                titleEn = "Precision Cooldown Duo (2x) — Balance Route #${k + 1}",
                descriptionEn = "Complete 2 Deflame or Girl cooldown taps today to reinforce daily discipline.",
                targetCount = 2,
                difficultyTier = 2,
                difficultyScore = 60 + k * 3,
                actionTag = "BALANCE"
            )
        )
    }

    val sorted = blueprints
        .take(TaskPools.CATEGORY_TASKS_COUNT)
        .sortedWith(
            compareBy<TaskPools.TaskBlueprint> { it.difficultyTier }
                .thenBy { it.difficultyScore }
                .thenBy { it.targetCount }
                .thenBy { it.title }
        )

    return sorted.mapIndexed { i, bp ->
        val xp = TaskPools.DAILY_XP_LIST[i]
        TaskItem(
            id = "daily_${i + 1}",
            period = TaskPeriod.DAILY,
            title = bp.title,
            description = bp.description,
            xpBounty = xp,
            targetCount = bp.targetCount,
            requiredSkipKey = if (xp < 150) SkipKeyType.WOODEN else SkipKeyType.BRONZE,
            actionTag = bp.actionTag,
            difficultyTier = bp.difficultyTier,
            titleEn = bp.titleEn,
            descriptionEn = bp.descriptionEn
        )
    }
}

// ==========================================
// 2. WEEKLY TASKS POOL (250 7-DAY CONSISTENCY TASKS)
// ==========================================

private val weeklyContexts = listOf(
    "اتساق الأسبوع" to "Weekly Consistency",
    "موجة الثبات" to "Steadiness Wave",
    "إيقاع الـ 7 أيام" to "7-Day Rhythm",
    "بروتوكول الاستمرارية" to "Continuity Protocol",
    "دورة الصمود" to "Endurance Cycle",
    "انضباط الوسط" to "Midweek Discipline",
    "توازن المدى" to "Range Balance",
    "مناورة التراكم" to "Stacking Maneuver",
    "انضباط الجولات" to "Round Discipline",
    "درع الاستقرار" to "Stability Bastion",
    "خط التبريد" to "Cooling Line",
    "حزمة الإتقان" to "Mastery Pack",
    "خطة التحصين" to "Fortification Plan",
    "استراتيجية النبض" to "Pulse Strategy",
    "الذروة الأسبوعية" to "Weekly Peak"
)

internal fun TaskPools.buildWeeklyTasksImpl(): List<TaskItem> {
    val blueprints = mutableListOf<TaskPools.TaskBlueprint>()

    // 1. Weekly Deflame Consistency (55 tasks: 4..21 across 7 days)
    for (k in 0 until 55) {
        val target = 4 + (k * 18 / 55)
        val (ctxAr, ctxEn) = weeklyContexts[k % weeklyContexts.size]
        val sub = (k / weeklyContexts.size) + 1
        val tier = when {
            target <= 8 -> 1
            target <= 14 -> 2
            else -> 3
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "تبريد Deflame ($target مرة أسبوعياً) — $ctxAr ($sub)",
                description = "وزّع $target عمليات تخفيض عبر زر Deflame على مدار أيام الأسبوع ($ctxAr)",
                titleEn = "Weekly Deflame (${target}x) — $ctxEn ($sub)",
                descriptionEn = "Distribute $target Deflame cooldown actions across the 7-day cycle ($ctxEn).",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 15 + target * 9 + (k % 3),
                actionTag = "DEFLAME"
            )
        )
    }

    // 2. Weekly Girl Consistency (55 tasks: 4..21 across 7 days)
    for (k in 0 until 55) {
        val target = 4 + (k * 18 / 55)
        val (ctxAr, ctxEn) = weeklyContexts[(k + 4) % weeklyContexts.size]
        val sub = (k / weeklyContexts.size) + 1
        val tier = when {
            target <= 8 -> 1
            target <= 14 -> 2
            else -> 3
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "تبريد Girl ($target مرة أسبوعياً) — $ctxAr ($sub)",
                description = "حافظ على هدوء النظام بواقع $target ضغطات تبريد موزعة خلال 7 أيام ($ctxAr)",
                titleEn = "Weekly Girl Cooldown (${target}x) — $ctxEn ($sub)",
                descriptionEn = "Keep system energy calm with $target Girl cooldown presses across 7 days ($ctxEn).",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 17 + target * 9 + (k % 3),
                actionTag = "GIRL"
            )
        )
    }

    // 3. Weekly Alternating Balance (40 tasks: 4..18 across 7 days)
    for (k in 0 until 40) {
        val target = 4 + (k * 15 / 40)
        val (ctxAr, ctxEn) = weeklyContexts[(k + 7) % weeklyContexts.size]
        val sub = (k / weeklyContexts.size) + 1
        val tier = when {
            target <= 7 -> 1
            target <= 12 -> 2
            else -> 3
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "انضباط حراري أسبوعي ($target خطوة) — $ctxAr ($sub)",
                description = "نفّذ $target جولة تبريد وتخفيض متزنة خلال الأسبوع للحفاظ على مسار الشعلة",
                titleEn = "Weekly Thermal Discipline ($target Steps) — $ctxEn ($sub)",
                descriptionEn = "Complete $target balanced Deflame/Girl cooldown steps this week ($ctxEn).",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 24 + target * 10 + (k % 2),
                actionTag = "BALANCE"
            )
        )
    }

    // 4. Weekly Balanced Strikes (40 tasks: 2..12 strikes across 7 days)
    for (k in 0 until 40) {
        val target = 2 + (k * 11 / 40)
        val (ctxAr, ctxEn) = weeklyContexts[(k + 2) % weeklyContexts.size]
        val sub = (k / weeklyContexts.size) + 1
        val tier = when {
            target <= 4 -> 1
            target <= 8 -> 2
            else -> 3
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "تنفيذ $target سترايك خلال الأسبوع — $ctxAr ($sub)",
                description = "سجّل $target ضربات موزعة بذكاء على أيام الأسبوع السبعة دون إفراط يومي",
                titleEn = "Log $target Weekly Strikes — $ctxEn ($sub)",
                descriptionEn = "Register $target well-paced strikes across the week without daily overload.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 26 + target * 15 + (k % 2),
                actionTag = "STRIKE"
            )
        )
    }

    // 5. Weekly Streak & Shield Maintenance (22 tasks: 1..3 activations)
    for (k in 0 until 22) {
        val target = 1 + (k * 3 / 22)
        val (ctxAr, ctxEn) = weeklyContexts[k % weeklyContexts.size]
        val tier = if (target == 1) 1 else if (target == 2) 2 else 3
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "حماية السلسلة بالدرع ($target مرات أسبوعياً) — $ctxAr",
                description = "أمّن أسبوعك عبر تفعيل الدروع الوقائية ($target مرات) ومنع تراكم نقاط الخمول",
                titleEn = "Weekly Shield Defense (${target}x) — $ctxEn",
                descriptionEn = "Protect your weekly streak with $target shield activations against inactivity accrual.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 30 + target * 40 + k,
                actionTag = "SHIELD"
            )
        )
    }

    // 6. Strategic Weekly Potions Usage (16 tasks: 1..3 potions)
    val potionNames = listOf(
        "إكسير النبض" to "Pulse Elixir",
        "مصل قبضة الظل" to "Shadow Serum",
        "قطرة جبريل" to "Gabriel's Droplet",
        "الحقن التجميدي" to "Cryo-Infusion"
    )
    for (k in 0 until 16) {
        val target = 1 + (k * 3 / 16)
        val (pAr, pEn) = potionNames[k % potionNames.size]
        val cycle = (k / potionNames.size) + 1
        val tier = if (target == 1) 2 else 3
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "توظيف الجرعات الاستراتيجي (${target}x — $pAr #$cycle)",
                description = "فعّل $target من الجرعات السيبرانية في الأوقات الحرجة لتعظيم فائدة الأسبوع",
                titleEn = "Strategic Potion Timing (${target}x — $pEn #$cycle)",
                descriptionEn = "Activate $target cyber potions at optimal moments this week.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 70 + target * 35 + k,
                actionTag = "POTION"
            )
        )
    }

    // 7. Moderate Weekly Key Allocation (12 tasks: 1..3 keys)
    for (k in 0 until 12) {
        val target = 1 + (k * 3 / 12)
        val (ctxAr, ctxEn) = weeklyContexts[(k + 9) % weeklyContexts.size]
        val tier = if (target <= 2) 2 else 3
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "تخصيص معتدل للمفاتيح ($target مفتاح) — $ctxAr",
                description = "وزّع استخدام $target مفاتيح تجاوز خلال الأسبوع لتجاوز المهام الصعبة بحكمة",
                titleEn = "Moderate Key Allocation ($target Keys) — $ctxEn",
                descriptionEn = "Allocate $target skip keys wisely across the week to clear tough bottlenecks.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 60 + target * 32 + k,
                actionTag = "KEY"
            )
        )
    }

    // 8. Weekly Records & Roadmap Stations (10 tasks: 5 PERSON + 5 ROADMAP)
    for (k in 0 until 5) {
        val target = 2 + k
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "توسيع السجلات الأسبوعي ($target أفراد)",
                description = "سجّل $target ملفات جديدة في السجلات خلال دورة هذا الأسبوع",
                titleEn = "Weekly Roster Growth ($target Profiles)",
                descriptionEn = "Register $target new individuals in your records during this week's cycle.",
                targetCount = target,
                difficultyTier = if (target <= 3) 1 else 2,
                difficultyScore = 40 + target * 18,
                actionTag = "PERSON"
            )
        )
    }
    for (k in 0 until 5) {
        val target = 5 + k * 2
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "تثبيت التوازن الأسبوعي ($target خطوات متواصلة) — تحدي #${k + 1}",
                description = "حافظ على ثبات المؤشر خلال الأسبوع بتنفيذ $target جولات تبريد وتخفيض (Deflame أو Girl)",
                titleEn = "Weekly Equilibrium Lock ($target Steps) — Trial #${k + 1}",
                descriptionEn = "Maintain weekly meter stability by completing $target Deflame/Girl cooldown steps.",
                targetCount = target,
                difficultyTier = if (target <= 7) 2 else 3,
                difficultyScore = 65 + (k + 1) * 22,
                actionTag = "BALANCE"
            )
        )
    }

    val sorted = blueprints
        .take(TaskPools.CATEGORY_TASKS_COUNT)
        .sortedWith(
            compareBy<TaskPools.TaskBlueprint> { it.difficultyTier }
                .thenBy { it.difficultyScore }
                .thenBy { it.targetCount }
                .thenBy { it.title }
        )

    return sorted.mapIndexed { i, bp ->
        val xp = TaskPools.WEEKLY_XP_LIST[i]
        TaskItem(
            id = "weekly_${i + 1}",
            period = TaskPeriod.WEEKLY,
            title = bp.title,
            description = bp.description,
            xpBounty = xp,
            targetCount = bp.targetCount,
            requiredSkipKey = when {
                xp < 155 -> SkipKeyType.WOODEN
                xp < 230 -> SkipKeyType.BRONZE
                else -> SkipKeyType.SILVER
            },
            actionTag = bp.actionTag,
            difficultyTier = bp.difficultyTier,
            titleEn = bp.titleEn,
            descriptionEn = bp.descriptionEn
        )
    }
}
