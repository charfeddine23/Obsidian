package com.example.data.roadmap

import com.example.data.profile.SkipKeyType

// ==========================================
// 3. MONTHLY TASKS POOL (250 SYSTEMIC MILESTONES)
// ==========================================

private val monthlyContexts = listOf(
    "المرحلة التأسيسية" to "Foundation Phase",
    "البناء المنهجي" to "Systematic Build",
    "التكامل الشهري" to "Monthly Integration",
    "عمق النظام" to "System Depth",
    "الاستقرار الممتد" to "Extended Stability",
    "إدارة الدورة" to "Cycle Management",
    "مسار الصمود" to "Endurance Path",
    "هندسة الطاقة" to "Energy Engineering",
    "تحصين الشهر" to "Monthly Fortification",
    "ذروة التقدم" to "Progression Peak"
)

internal fun TaskPools.buildMonthlyTasksImpl(): List<TaskItem> {
    val blueprints = mutableListOf<TaskPools.TaskBlueprint>()

    // 1. Monthly Deflame Progression (55 tasks: 15..85)
    for (k in 0 until 55) {
        val target = 15 + (k * 71 / 55)
        val (ctxAr, ctxEn) = monthlyContexts[k % monthlyContexts.size]
        val rank = (k / monthlyContexts.size) + 1
        val tier = when {
            target <= 32 -> 1
            target <= 58 -> 2
            else -> 3
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "إنجاز $target عملية Deflame شهرية — $ctxAr ($rank)",
                description = "حافظ على التوازن التراكمي للشعلة بإتمام $target تخفيضاً خلال هذا الشهر",
                titleEn = "Monthly Deflame Milestone (${target}x) — $ctxEn ($rank)",
                descriptionEn = "Maintain cumulative flame balance by completing $target Deflame cooldowns this month.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 15 + target * 3 + (k % 2),
                actionTag = "DEFLAME"
            )
        )
    }

    // 2. Monthly Girl Progression (55 tasks: 15..85)
    for (k in 0 until 55) {
        val target = 15 + (k * 71 / 55)
        val (ctxAr, ctxEn) = monthlyContexts[(k + 3) % monthlyContexts.size]
        val rank = (k / monthlyContexts.size) + 1
        val tier = when {
            target <= 32 -> 1
            target <= 58 -> 2
            else -> 3
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "إنجاز $target تبريد Girl شهري — $ctxAr ($rank)",
                description = "نفّذ $target جولة تبريد منتظمة عبر زر Girl على مدار الشهر الكامل",
                titleEn = "Monthly Girl Cooldown (${target}x) — $ctxEn ($rank)",
                descriptionEn = "Execute $target steady Girl cooldown rounds across the full monthly cycle.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 17 + target * 3 + (k % 2),
                actionTag = "GIRL"
            )
        )
    }

    // 3. Monthly Balance Discipline (40 tasks: 15..75)
    for (k in 0 until 40) {
        val target = 15 + (k * 61 / 40)
        val (ctxAr, ctxEn) = monthlyContexts[(k + 5) % monthlyContexts.size]
        val rank = (k / monthlyContexts.size) + 1
        val tier = when {
            target <= 30 -> 1
            target <= 52 -> 2
            else -> 3
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "موازنة نظام شهرية ($target دورة) — $ctxAr ($rank)",
                description = "ارفع كفاءة التحكم الحراري عبر $target عملية موازنة بين Deflame وGirl في الشهر",
                titleEn = "Monthly System Balance ($target Cycles) — $ctxEn ($rank)",
                descriptionEn = "Boost thermal control efficiency via $target combined Deflame/Girl rounds this month.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 25 + target * 4,
                actionTag = "BALANCE"
            )
        )
    }

    // 4. Monthly Strike Milestones (40 tasks: 8..40)
    for (k in 0 until 40) {
        val target = 8 + (k * 33 / 40)
        val (ctxAr, ctxEn) = monthlyContexts[(k + 2) % monthlyContexts.size]
        val rank = (k / monthlyContexts.size) + 1
        val tier = when {
            target <= 15 -> 1
            target <= 27 -> 2
            else -> 3
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "تراكم $target سترايك خلال الشهر — $ctxAr ($rank)",
                description = "سجّل $target ضربات موثقة موزعة بانتظام عبر أسابيع الشهر الأربعة",
                titleEn = "Monthly Strike Accumulation ($target Strikes) — $ctxEn ($rank)",
                descriptionEn = "Log $target verified strikes evenly paced across all four weeks of the month.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 30 + target * 6,
                actionTag = "STRIKE"
            )
        )
    }

    // 5. Monthly Shield Defense Milestones (20 tasks: 2..8 shields)
    for (k in 0 until 20) {
        val target = 2 + (k * 7 / 20)
        val (ctxAr, ctxEn) = monthlyContexts[k % monthlyContexts.size]
        val tier = when {
            target <= 3 -> 1
            target <= 5 -> 2
            else -> 3
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "تحصين شهري شامل ($target دروع) — $ctxAr #${k + 1}",
                description = "فعّل $target دروع حماية خلال الشهر لضمان بقاء السلسلة محمية من الخمول",
                titleEn = "Monthly Shield Bastion ($target Shields) — $ctxEn #${k + 1}",
                descriptionEn = "Activate $target protective shields this month to keep your streak guarded.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 35 + target * 28 + k,
                actionTag = "SHIELD"
            )
        )
    }

    // 6. Monthly Potion Deployment (15 tasks: 2..6 potions)
    for (k in 0 until 15) {
        val target = 2 + (k * 5 / 15)
        val (ctxAr, ctxEn) = monthlyContexts[k % monthlyContexts.size]
        val tier = if (target <= 3) 2 else 3
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "تكتيك الجرعات الشهري ($target جرعات) — $ctxAr",
                description = "استهلك $target جرعات سيبرانية في المفاصل الزمنية للشهر لتحقيق أقصى عائد",
                titleEn = "Monthly Potion Tactics ($target Potions) — $ctxEn",
                descriptionEn = "Deploy $target cyber potions at strategic moments throughout the month.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 110 + target * 25 + k,
                actionTag = "POTION"
            )
        )
    }

    // 7. Monthly Key Economy (10 tasks: 2..6 keys)
    for (k in 0 until 10) {
        val target = 2 + (k * 5 / 10)
        val (ctxAr, ctxEn) = monthlyContexts[k % monthlyContexts.size]
        val tier = if (target <= 3) 2 else 3
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "إدارة مفاتيح التجاوز الشهرية ($target مفاتيح) — $ctxAr",
                description = "وظّف $target مفاتيح تجاوز خلال الشهر لفتح اختناقات التقدم وحصد الـ XP",
                titleEn = "Monthly Skip-Key Economy ($target Keys) — $ctxEn",
                descriptionEn = "Use $target skip keys across the month to clear bottlenecks and harvest XP.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 100 + target * 24 + k,
                actionTag = "KEY"
            )
        )
    }

    // 8. Monthly Database Growth & Roadmap Progression (15 tasks: 8 PERSON + 7 ROADMAP)
    for (k in 0 until 8) {
        val target = 4 + (k * 12 / 8)
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "توسعة السجلات الشهرية ($target ملفات جديدة)",
                description = "أضف $target أفراد جدد إلى شبكة السجلات والتحليل خلال الشهر الحالي",
                titleEn = "Monthly Roster Expansion ($target Profiles)",
                descriptionEn = "Add $target new individuals to your database and analytics network this month.",
                targetCount = target,
                difficultyTier = when {
                    target <= 6 -> 1
                    target <= 10 -> 2
                    else -> 3
                },
                difficultyScore = 45 + target * 14,
                actionTag = "PERSON"
            )
        )
    }
    for (k in 0 until 7) {
        val target = 20 + k * 8
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "درع الاستمرارية الشهري ($target جولة متزنة) — مستوى #${k + 1}",
                description = "حافظ على إيقاع التحكم الحراري بتسجيل $target جولة Deflame أو Girl خلال الشهر الكامل",
                titleEn = "Monthly Continuity Guard ($target Balanced Rounds) — Stage #${k + 1}",
                descriptionEn = "Sustain thermal regulation with $target combined Deflame or Girl rounds this month.",
                targetCount = target,
                difficultyTier = if (target <= 36) 2 else 3,
                difficultyScore = 90 + (3 + k * 3) * 10,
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
        val xp = TaskPools.MONTHLY_XP_LIST[i]
        TaskItem(
            id = "monthly_${i + 1}",
            period = TaskPeriod.MONTHLY,
            title = bp.title,
            description = bp.description,
            xpBounty = xp,
            targetCount = bp.targetCount,
            requiredSkipKey = if (xp < 400) SkipKeyType.BRONZE else SkipKeyType.SILVER,
            actionTag = bp.actionTag,
            difficultyTier = bp.difficultyTier,
            titleEn = bp.titleEn,
            descriptionEn = bp.descriptionEn
        )
    }
}

// ==========================================
// 4. ETERNAL TASKS POOL (250 TIMELESS MACRO-ACHIEVEMENTS, NO TIME LIMIT, NO SKIPS ALLOWED)
// ==========================================

private val annualTiers = listOf(
    "الأساس الأبدي" to "Eternal Foundation",
    "الالتزام المستدام" to "Sustained Commitment",
    "السيطرة الاستراتيجية" to "Strategic Control",
    "المجد السيبراني" to "Cyber Glory",
    "الذروة الأبدية" to "Eternal Zenith"
)

internal fun TaskPools.buildEverlastingTasksImpl(): List<TaskItem> {
    val blueprints = mutableListOf<TaskPools.TaskBlueprint>()

    // 1. Eternal Macro Strikes Ladder (55 tasks: 10 -> 500 verified cumulative strikes)
    for (k in 0 until 55) {
        val target = 10 + (k * 490 / 54)
        val (phaseAr, phaseEn) = annualTiers[(k * annualTiers.size / 55).coerceAtMost(4)]
        val tier = when {
            target <= 60 -> 1
            target <= 175 -> 2
            target <= 325 -> 3
            else -> 4
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "إنجاز أبدي: $target سترايك موثق ($phaseAr)",
                description = "تحقيق حاجز $target سترايك فعلي وحقيقي بلا وقت محدد ودون أي مفتاح تجاوز",
                titleEn = "Eternal Achievement: $target Verified Strikes ($phaseEn)",
                descriptionEn = "Reach $target genuine logged strikes with no time limit — skip keys prohibited.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 50 + target * 2,
                actionTag = "STRIKE"
            )
        )
    }

    // 2. Eternal Macro Deflame Discipline (45 tasks: 50 -> 1000 cumulative actions)
    for (k in 0 until 45) {
        val target = 50 + (k * 950 / 44)
        val (phaseAr, phaseEn) = annualTiers[(k * annualTiers.size / 45).coerceAtMost(4)]
        val tier = when {
            target <= 180 -> 1
            target <= 450 -> 2
            target <= 750 -> 3
            else -> 4
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "سيادة التبريد الأبدية: $target ضغطة Deflame ($phaseAr)",
                description = "إتمام $target عملية تخفيض حراري فعلية عبر زر Deflame على امتداد رحلتك بلا وقت محدد",
                titleEn = "Eternal Deflame Mastery: $target Presses ($phaseEn)",
                descriptionEn = "Complete $target genuine Deflame cooldowns along your timeless journey.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 45 + target,
                actionTag = "DEFLAME"
            )
        )
    }

    // 3. Eternal Macro Girl Discipline (45 tasks: 50 -> 1000 cumulative actions)
    for (k in 0 until 45) {
        val target = 50 + (k * 950 / 44)
        val (phaseAr, phaseEn) = annualTiers[(k * annualTiers.size / 45).coerceAtMost(4)]
        val tier = when {
            target <= 180 -> 1
            target <= 450 -> 2
            target <= 750 -> 3
            else -> 4
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "انضباط Girl الأبدي: $target عملية تبريد ($phaseAr)",
                description = "تسجيل $target تفعيل تبريد فعلي لزر Girl على امتداد مسارك الأبدي بلا مهلة زمنية",
                titleEn = "Eternal Girl Discipline: $target Cooldowns ($phaseEn)",
                descriptionEn = "Log $target real Girl cooldown activations along your timeless path.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 47 + target,
                actionTag = "GIRL"
            )
        )
    }

    // 4. Eternal Thermal Balance (30 tasks: 50 -> 800 cumulative actions)
    for (k in 0 until 30) {
        val target = 50 + (k * 750 / 29)
        val (phaseAr, phaseEn) = annualTiers[(k * annualTiers.size / 30).coerceAtMost(4)]
        val tier = when {
            target <= 150 -> 1
            target <= 360 -> 2
            target <= 600 -> 3
            else -> 4
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "الاتزان الحراري الأبدي: $target دورة ($phaseAr)",
                description = "الجمع الموثق بين Deflame وGirl بواقع $target عملية متوازنة دون حد زمني",
                titleEn = "Eternal Thermal Equilibrium: $target Cycles ($phaseEn)",
                descriptionEn = "Accumulate $target combined Deflame and Girl balance cycles with no deadline.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 60 + target + (target / 4),
                actionTag = "BALANCE"
            )
        )
    }

    // 5. Eternal Archive Expansion (25 tasks: 5 -> 120 registered profiles)
    for (k in 0 until 25) {
        val target = 5 + (k * 115 / 24)
        val (phaseAr, phaseEn) = annualTiers[(k * annualTiers.size / 25).coerceAtMost(4)]
        val tier = when {
            target <= 20 -> 1
            target <= 55 -> 2
            target <= 90 -> 3
            else -> 4
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "شبكة السجلات الأبدية: $target ملفاً مسجلاً ($phaseAr)",
                description = "بناء وتوثيق $target ملفات مكتملة البيانات داخل قاعدة بيانات التطبيق بلا وقت محدد",
                titleEn = "Eternal Archive Network: $target Profiles ($phaseEn)",
                descriptionEn = "Build and document $target complete individual profiles in the database with no time limit.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 80 + target * 8,
                actionTag = "PERSON"
            )
        )
    }

    // 6. Eternal Shield & Potion Mastery (20 tasks: 10 SHIELD + 10 POTION)
    for (k in 0 until 10) {
        val target = 5 + k * 3
        val tier = when {
            target <= 10 -> 1
            target <= 18 -> 2
            target <= 25 -> 3
            else -> 4
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "درع الصمود الأبدي: تفعيل $target دروع حماية",
                description = "حماية استمرارية الشعلة عبر $target تفعيلات فعلية للدروع الواقية على مدى مسارك المفتوح",
                titleEn = "Eternal Resilience Shield: $target Activations",
                descriptionEn = "Guard your flame continuity through $target real protective shield activations with no deadline.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 120 + target * 28,
                actionTag = "SHIELD"
            )
        )
    }
    for (k in 0 until 10) {
        val target = 3 + k * 2
        val tier = when {
            target <= 7 -> 2
            target <= 15 -> 3
            else -> 4
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "الخيمياء السيبرانية الأبدية: $target جرعات مفعّلة",
                description = "استخدام $target جرعات تكتيكية حقيقية من مخزونك لدعم التقدم الأبدي بلا وقت محدد",
                titleEn = "Eternal Cyber Alchemy: $target Potions Used",
                descriptionEn = "Activate $target real tactical potions from your inventory with no time limit.",
                targetCount = target,
                difficultyTier = tier,
                difficultyScore = 220 + target * 40,
                actionTag = "POTION"
            )
        )
    }

    // 7. Eternal Cumulative Cooldown & Discipline Pacts (15 tasks: 90 -> 1650 cumulative rounds)
    val disciplineMilestones = listOf(90, 160, 240, 330, 420, 520, 620, 730, 840, 960, 1080, 1200, 1350, 1500, 1650)
    disciplineMilestones.forEachIndexed { idx, cycleTarget ->
        val tier = when {
            idx <= 2 -> 1
            idx <= 6 -> 2
            idx <= 11 -> 3
            else -> 4
        }
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = "ميثاق الانضباط الأبدي: إتمام $cycleTarget دورة تبريد وتوازن",
                description = "الالتزام المستدام بتنفيذ $cycleTarget عملية تبريد وتخفيض متزنة بلا وقت محدد (دون أي مفاتيح تجاوز)",
                titleEn = "Eternal Discipline Pact: $cycleTarget Cooldown & Balance Cycles",
                descriptionEn = "Sustain open-ended commitment with $cycleTarget balanced Deflame/Girl actions — no deadline, no skip keys.",
                targetCount = cycleTarget,
                difficultyTier = tier,
                difficultyScore = 100 + idx * 75,
                actionTag = "BALANCE"
            )
        )
    }

    // 8. Annual Apex Flame & Bio-Calibration Feats (15 tasks: Genuine high-tier mastery)
    data class ApexFeat(
        val titleAr: String,
        val descAr: String,
        val titleEn: String,
        val descEn: String,
        val tier: Int,
        val score: Int
    )
    val apexFeats = listOf(
        ApexFeat(
            "الاستقرار النوراني الأول: بلوغ 1,500 نقطة شعلة",
            "رفع رصيد الشعلة الفعلي إلى 1,500 نقطة والحفاظ على نقاء المسار",
            "First Luminous Stability: 1,500 Flame Pts",
            "Raise your live flame score to 1,500 pts with genuine consistency.",
            1, 180
        ),
        ApexFeat(
            "عتبة الشعلة النورانية: بلوغ 2,000 نقطة صافية",
            "تجاوز حاجز 2,000 نقطة والدخول إلى مسار النور والثبات",
            "Luminous Threshold: 2,000 Pure Flame Pts",
            "Cross 2,000 flame pts and step onto the Light Path.",
            1, 240
        ),
        ApexFeat(
            "معايرة حيوية متقدمة: بلوغ 60% تيستوستيرون",
            "ضبط المؤشر الحيوي عبر الالتزام الحقيقي للوصول إلى 60% تيستوستيرون",
            "Bio Calibration: 60% Testosterone",
            "Calibrate your biological index through real discipline to 60% Testosterone.",
            2, 360
        ),
        ApexFeat(
            "الارتقاء النوراني: بلوغ 3,500 نقطة شعلة",
            "تعزيز الانضباط اليومي حتى الوصول الفعلي لـ 3,500 نقطة",
            "Radiant Ascent: 3,500 Flame Pts",
            "Sustain daily discipline to reach 3,500 live flame points.",
            2, 440
        ),
        ApexFeat(
            "معايرة حيوية عالية: بلوغ 75% تيستوستيرون",
            "الحفاظ على الانضباط المتراكم لرفع المؤشر إلى 75% تيستوستيرون",
            "High Bio Calibration: 75% Testosterone",
            "Maintain cumulative momentum to raise your index to 75% Testosterone.",
            2, 540
        ),
        ApexFeat(
            "صمود منتصف الطريق: بلوغ 5,000 نقطة شعلة",
            "تحقيق نصف المسافة نحو ذروة النور (5,000 PTS) بجهد فعلي متواصل",
            "Midway Steadfastness: 5,000 Flame Pts",
            "Achieve 5,000 live flame pts through uninterrupted effort.",
            2, 620
        ),
        ApexFeat(
            "السيادة الحيوية: بلوغ 90% تيستوستيرون",
            "الوصول إلى مستوى 90% تيستوستيرون في سجل التطورات الجينية",
            "Biological Sovereignty: 90% Testosterone",
            "Reach the 90% Testosterone mark in the biological progression tracker.",
            3, 740
        ),
        ApexFeat(
            "إشراق النخبة: بلوغ 7,500 نقطة شعلة",
            "بلوغ 7,500 نقطة في عداد الشعلة دون تصفير أو حمل زائد",
            "Elite Radiance: 7,500 Flame Pts",
            "Reach 7,500 flame points without resets or overload.",
            3, 820
        ),
        ApexFeat(
            "نقاء الـ DNA الكامل: بلوغ 100% تيستوستيرون",
            "إتقان المؤشر الجيني للوصول إلى رتبة هرقل (100% تيستوستيرون)",
            "100% Pure Calibration: Hercules Tier",
            "Master your biological progression to unlock Hercules Tier (100% Testosterone).",
            3, 900
        ),
        ApexFeat(
            "قمة جبريل النورانية: بلوغ 10,000 نقطة شعلة",
            "الارتقاء الحقيقي بالشعلة إلى 10,000 نقطة وتفعيل الهالة البيضاء",
            "Gabriel Luminous Summit: 10,000 Flame Pts",
            "Elevate your flame to 10,000 pts and awaken the pure white aura.",
            3, 960
        ),
        ApexFeat(
            "الصعود الأسمى: بلوغ 12,500 نقطة شعلة",
            "الاستمرار في الصمود والانضباط بعد تجاوز حاجز العشرة آلاف نقطة",
            "Supreme Ascent: 12,500 Flame Pts",
            "Continue steadfast discipline well past the 10,000 point threshold.",
            4, 1050
        ),
        ApexFeat(
            "حارس النور الأعلى: بلوغ 15,000 نقطة شعلة",
            "بلوغ 15,000 نقطة صافية عبر الالتزام المستدام والمفتوح بلا وقت محدد",
            "High Light Guardian: 15,000 Flame Pts",
            "Reach 15,000 pure points through sustained timeless commitment.",
            4, 1120
        ),
        ApexFeat(
            "أفق الكمال: بلوغ 17,500 نقطة شعلة",
            "الاقتراب من القمة المطلقة بتجميع 17,500 نقطة موثقة",
            "Horizon of Perfection: 17,500 Flame Pts",
            "Approach the absolute summit with 17,500 verified points.",
            4, 1190
        ),
        ApexFeat(
            "سيد الجمر التائب: بلوغ 20,000 نقطة شعلة",
            "تحقيق الحد الأقصى التاريخي (20,000 PTS) وفتح اللقب الحصري الأسطوري",
            "Lord of Penitent Embers: 20,000 Flame Pts",
            "Reach the 20,000 PTS maximum and unlock the legendary exclusive title.",
            4, 1260
        ),
        ApexFeat(
            "الخلود السيبراني الكامل: إتمام ذروة الانبعاث الأبدي",
            "الوصول إلى المحطة 500 وتفعيل جرعة الانبعاث الأبدي بإنجاز فعلي خالص",
            "Eternal Resurgence Pinnacle: Station 500",
            "Reach Station 500 and awaken the Eternal Resurgence Potion purely by merit.",
            4, 1320
        )
    )
    apexFeats.forEach { feat ->
        blueprints.add(
            TaskPools.TaskBlueprint(
                title = feat.titleAr,
                description = feat.descAr,
                titleEn = feat.titleEn,
                descriptionEn = feat.descEn,
                targetCount = 1,
                difficultyTier = feat.tier,
                difficultyScore = feat.score,
                actionTag = "GENERAL"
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
        val xp = TaskPools.EVERLASTING_XP_LIST[i]
        TaskItem(
            id = "everlasting_${i + 1}",
            period = TaskPeriod.EVERLASTING,
            title = bp.title,
            description = bp.description,
            xpBounty = xp,
            targetCount = bp.targetCount,
            requiredSkipKey = SkipKeyType.SILVER,
            actionTag = bp.actionTag,
            difficultyTier = bp.difficultyTier,
            titleEn = bp.titleEn,
            descriptionEn = bp.descriptionEn,
            unlockAtMillis = 0L,
            progressStartedAtMillis = 0L
        )
    }
}
