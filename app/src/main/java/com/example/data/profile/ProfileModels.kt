package com.example.data.profile

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.DayPurple
import com.example.ui.theme.DayRose
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet

/**
 * Rarity tiers for Titles & Avatars in the StrikePulse Cyberpunk Master Inventory.
 */
enum class TitleRarity(
    val labelAr: String,
    val labelEn: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color,
    val borderComplexity: Int // 1..4 (controls halo pulses & rings)
) {
    COMMON("شائع", "Common", Color(0xFF94A3B8), Color(0xFF64748B), Color(0x6694A3B8), 1),
    UNCOMMON("غير شائع", "Uncommon", NeonEmerald, Color(0xFF059669), Color(0x8810B981), 2),
    RARE("نادر", "Rare", NeonCyan, Color(0xFF0284C7), Color(0xAA00E5FF), 3),
    LEGENDARY("أسطوري", "Legendary", NeonAmber, Color(0xFFEA580C), Color(0xCCF59E0B), 4),
    ULTIMATE("مطلق", "Ultimate", NeonViolet, Color(0xFFEC4899), Color(0xEED946EF), 4),
    MILESTONE_PEAK("قمة المجد", "Apex Milestone", Color(0xFFFF453A), NeonAmber, Color(0xFFFF5555), 4);

    fun adaptiveColor(isDarkTheme: Boolean): Color = if (isDarkTheme) primaryColor else when (this) {
        COMMON -> Color(0xFF475569)
        UNCOMMON -> DayEmerald
        RARE -> DayCyan
        LEGENDARY -> DayOrange
        ULTIMATE -> DayPurple
        MILESTONE_PEAK -> DayRose
    }
}

data class TitleItem(
    val id: Int,
    val titleAr: String,
    val titleEn: String,
    val rarity: TitleRarity,
    val unlockStation: Int? = null,
    val isMilestone: Boolean = false,
    val description: String = "",
    val descriptionEn: String = description
) {
    fun getLocalizedTitle(lang: String): String = when {
        id == 0 && lang == "fr" -> "Aucun titre"
        lang == "ar" -> titleAr
        else -> titleEn
    }
    fun getLocalizedDescription(lang: String): String = when {
        id == 0 && lang == "fr" -> "Débloquez ou sélectionnez un titre pour l'équiper."
        lang == "ar" -> description
        else -> descriptionEn
    }
}

data class TitleRegrindTarget(
    val titleId: Int,
    val baselineProgress: Long,
    val requiredGain: Long
)

enum class AvatarRarity(
    val labelAr: String,
    val labelEn: String,
    val primaryColor: Color,
    val glowColor: Color
) {
    COMMON("شائع", "Common", Color(0xFF94A3B8), Color(0x6694A3B8)),
    UNCOMMON("غير شائع", "Uncommon", NeonEmerald, Color(0x8810B981)),
    RARE("نادر", "Rare", NeonCyan, Color(0xAA00E5FF)),
    LEGENDARY("أسطوري", "Legendary", NeonAmber, Color(0xCCF59E0B));

    fun getLocalizedLabel(lang: String): String = if (lang == "ar") labelAr else labelEn

    fun adaptiveColor(isDarkTheme: Boolean): Color = if (isDarkTheme) primaryColor else when (this) {
        COMMON -> Color(0xFF475569)
        UNCOMMON -> DayEmerald
        RARE -> DayCyan
        LEGENDARY -> DayOrange
    }
}

data class AvatarItem(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val rarity: AvatarRarity,
    val unlockStation: Int = 1,
    val badgeIconName: String = "bolt"
) {
    fun getLocalizedName(lang: String): String = if (lang == "ar") nameAr else nameEn
}

enum class PotionType(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val durationLabelAr: String,
    val durationLabelEn: String,
    val color: Color
) {
    PULSE_ELIXIR(
        id = "potion_pulse_elixir",
        nameAr = "إكسير النبض",
        nameEn = "Pulse Elixir",
        descriptionAr = "يمنح +5 نقاط إضافية لزر التبريد (Deflame) للـ 3 تفعيلات القادمة، ثم يختفي تلقائياً.",
        descriptionEn = "Grants +5 bonus points to the Deflame cooldown button for the next 3 activations, then expires automatically.",
        durationLabelAr = "3 استخدامات",
        durationLabelEn = "3 Uses",
        color = Color(0xFF38BDF8)
    ),
    SHADOW_GRIP_SERUM(
        id = "potion_shadow_serum",
        nameAr = "مصل قبضة الظل",
        nameEn = "Shadow-Grip Serum",
        descriptionAr = "يقلل وتيرة صعود نقاط الشعلة بنسبة 50% لمدة 3 أيام.",
        descriptionEn = "Reduces Flame score daily climb rate by 50% for 3 consecutive days.",
        durationLabelAr = "3 أيام",
        durationLabelEn = "3 Days",
        color = Color(0xFFA855F7)
    ),
    GABRIEL_PURITY_DROPLET(
        id = "potion_gabriel_droplet",
        nameAr = "قطرة نقاء جبريل",
        nameEn = "Gabriel's Purity Droplet",
        descriptionAr = "تُسرّع نمو نقاط الشعلة بنسبة 50% لمدة 7 أيام (تفعيل تلقائي وفوري عند الاستلام).",
        descriptionEn = "Accelerates Flame score growth by 50% for 7 days (instant automatic activation upon receipt).",
        durationLabelAr = "7 أيام",
        durationLabelEn = "7 Days",
        color = Color(0xFFFACC15)
    ),
    ABSOLUTE_CRYO_INFUSION(
        id = "potion_cryo_infusion",
        nameAr = "الحقن التجميدي المطلق",
        nameEn = "Absolute Cryo-Infusion",
        descriptionAr = "يضيف +100 نقطة مكافأة لتعزيز الستريك التالي (اختياري، ويتفعل تلقائياً بعد 30 يوماً إذا لم يُستخدم).",
        descriptionEn = "Adds +100 bonus points to amplify your next strike (optional activation; auto-triggers after 30 days if unused).",
        durationLabelAr = "استخدام فردي",
        durationLabelEn = "Single Use",
        color = Color(0xFF00E5FF)
    ),
    ETERNAL_REBIRTH_ELIXIR(
        id = "potion_eternal_rebirth",
        nameAr = "جرعة الانبعاث الأبدي",
        nameEn = "Eternal Resurgence Potion",
        descriptionAr = "الجائزة الكبرى للمحطة 500 (1×) والمحطة 700 (2×): تمنح درع مناعة أبدي ضد التصفير ولقب سيد النقوشة (Gary Master).",
        descriptionEn = "Grand Reward of Station 500 (1x) & Station 700 (2x): grants eternal immunity against system resets and unlocks the Gary Master title.",
        durationLabelAr = "أبدي",
        durationLabelEn = "Eternal",
        color = Color(0xFFFF007A)
    );

    fun getLocalizedName(lang: String): String = if (lang == "ar") nameAr else nameEn
    fun getLocalizedDescription(lang: String): String = if (lang == "ar") descriptionAr else descriptionEn
    fun getLocalizedDuration(lang: String): String = if (lang == "ar") durationLabelAr else durationLabelEn

    fun adaptiveColor(isDarkTheme: Boolean): Color = if (isDarkTheme) color else when (this) {
        PULSE_ELIXIR -> DayCyan
        SHADOW_GRIP_SERUM -> DayPurple
        GABRIEL_PURITY_DROPLET -> Color(0xFFB45309)
        ABSOLUTE_CRYO_INFUSION -> Color(0xFF0369A1)
        ETERNAL_REBIRTH_ELIXIR -> DayRose
    }
}

enum class SkipKeyType(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val maxUses: Int,
    val color: Color
) {
    WOODEN("key_wooden", "مفتاح خشبي", "Wooden Key", 1, Color(0xFFB45309)),
    BRONZE("key_bronze", "مفتاح برونزي", "Bronze Key", 2, Color(0xFFD97706)),
    SILVER("key_silver", "مفتاح فضي", "Silver Key", 3, Color(0xFFCBD5E1));

    fun getLocalizedName(lang: String): String = if (lang == "ar") nameAr else nameEn
}

object ProfileMasterInventory {

    // Placeholder used when all unlocked titles are reset for re-grind
    val NO_TITLE_PLACEHOLDER = TitleItem(
        id = 0,
        titleAr = "بدون لقب",
        titleEn = "No Title",
        rarity = TitleRarity.COMMON,
        unlockStation = null,
        description = "تم تصفير الألقاب لإعادة الكسب — افتح أي لقب مجدداً لتجهيزه.",
        descriptionEn = "Titles reset for re-grind — earn XP to unlock a title again."
    )

    // MILESTONE TITLE (20,000 PTS PEAK FLAME SCORE)
    val MILESTONE_PEAK_TITLE = TitleItem(
        id = 100,
        titleAr = "سيد الجمر التائب",
        titleEn = "Eternal Repentant Ember Sovereign",
        rarity = TitleRarity.MILESTONE_PEAK,
        unlockStation = null,
        isMilestone = true,
        description = "يُفتح حصرياً عند بلوغ رصيد الشعلة الأقصى 20,000 نقطة. يحمل هالة نارية سائلة ذهبية وحمراء ديناميكية.",
        descriptionEn = "Unlocked exclusively upon reaching the maximum 20,000 PTS Flame Score. Features a dynamic molten gold and crimson halo."
    )

    const val TITLE_ID_TRIPLE_SAME_STRIKER = 101
    const val TITLE_ID_CHOKED_COBRA = 102
    const val TITLE_ID_MAIDENS_TORMENTOR = 103
    const val TITLE_ID_QUAD_SAME_STRIKER = 104
    const val TITLE_ID_PENTA_SAME_STRIKER = 105
    const val TITLE_ID_ZONE_OVERLORD = 106
    const val TITLE_ID_MIDNIGHT_PHANTOM = 107
    const val TITLE_ID_PHOENIX_REBORN = 108
    const val TITLE_ID_GLACIAL_SOVEREIGN = 109
    const val TITLE_ID_VARIETY_STRIKER = 110
    const val TITLE_ID_FIRST_STRIKE_APEX = 111

    val SPECIAL_CHALLENGE_TITLES = listOf(
        TitleItem(
            id = TITLE_ID_TRIPLE_SAME_STRIKER,
            titleAr = "مُتَوَّج الثلاثية القرمزية",
            titleEn = "Crimson Triad Sovereign",
            rarity = TitleRarity.LEGENDARY,
            unlockStation = null,
            isMilestone = true,
            description = "يُمنح تلقائياً مع إطار فخم عند تلقي 3 ضربات من نفس الشخص في نفس اليوم، ويحمل اسم الضارب فوق اللقب.",
            descriptionEn = "Awarded automatically with a royal frame upon receiving 3 strikes from the same person in one day, displaying the striker's name above."
        ),
        TitleItem(
            id = TITLE_ID_CHOKED_COBRA,
            titleAr = "مُروِّض الأفعى الكوبرا المختنقة",
            titleEn = "Choked Cobra Subduer",
            rarity = TitleRarity.ULTIMATE,
            unlockStation = null,
            isMilestone = true,
            description = "يُفتح تلقائياً مع إطار الأفعى الكوبرا المختنقة عند الضغط على زر التبريد (Deflame) 5 مرات خلال 24 ساعة.",
            descriptionEn = "Unlocked automatically with the Choked Cobra Coil frame by pressing the Deflame button 5 times within 24 hours."
        ),
        TitleItem(
            id = TITLE_ID_MAIDENS_TORMENTOR,
            titleAr = "معذب الفتيات",
            titleEn = "Maidens' Tormentor",
            rarity = TitleRarity.ULTIMATE,
            unlockStation = null,
            isMilestone = true,
            description = "يُفتح تلقائياً مع إطار «معذب الفتيات» المرسوم بشكل امرأة فخمة باسطة يديها فوق رأسك عند الضغط على زر Girl 5 مرات خلال 24 ساعة.",
            descriptionEn = "Unlocked automatically with the Maidens' Tormentor frame upon pressing the Girl button 5 times within 24 hours."
        ),
        TitleItem(
            id = TITLE_ID_QUAD_SAME_STRIKER,
            titleAr = "سيد العاصفة الرباعية",
            titleEn = "Quadruple Surge Sovereign",
            rarity = TitleRarity.ULTIMATE,
            unlockStation = null,
            isMilestone = true,
            description = "يُمنح مع إطار فخم بأجنحة ذهبية-بنفسجية عند تلقي 4 ضربات من نفس الشخص في نفس اليوم، مع إبراز اسم الضارب فوق اللقب.",
            descriptionEn = "Awarded with an ornate four-wing aegis frame upon receiving 4 strikes from the same person in one day, bearing the striker's name above."
        ),
        TitleItem(
            id = TITLE_ID_PENTA_SAME_STRIKER,
            titleAr = "إمبراطور الخماسية المطلقة",
            titleEn = "Penta Cataclysm Emperor",
            rarity = TitleRarity.MILESTONE_PEAK,
            unlockStation = null,
            isMilestone = true,
            description = "أفخم لقب وإطار للضربات المتتالية: يُفتح عند تلقي 5 ضربات من نفس الشخص في نفس اليوم، متوجاً باسم الضارب فوق اللقب.",
            descriptionEn = "The pinnacle multi-strike crest & winged crown frame, unlocked upon receiving 5 strikes from the same person in one day."
        ),
        TitleItem(
            id = TITLE_ID_ZONE_OVERLORD,
            titleAr = "سيد المناطق",
            titleEn = "Zone Overlord",
            rarity = TitleRarity.LEGENDARY,
            unlockStation = null,
            isMilestone = true,
            description = "يُفتح تلقائياً مع إطار رادار المناطق عند ربط 3 مناطق مختلفة أو ربط 5 مواقع على الأقل بمنطقة واحدة في تعديل المواقع.",
            descriptionEn = "Unlocked automatically with the Zone Overlord Radar frame by linking 3 distinct regions or 5+ locations into one region in Edit locations."
        ),
        TitleItem(
            id = TITLE_ID_MIDNIGHT_PHANTOM,
            titleAr = "شبح منتصف الليل",
            titleEn = "Midnight Phantom",
            rarity = TitleRarity.LEGENDARY,
            unlockStation = null,
            isMilestone = true,
            description = "يُفتح تلقائياً مع إطار هلال منتصف الليل عند تسجيل 3 ضربات في نافذة منتصف الليل (00:00 – 03:59).",
            descriptionEn = "Unlocked automatically with the Midnight Crescent frame upon logging 3 strikes during the midnight window (00:00–03:59)."
        ),
        TitleItem(
            id = TITLE_ID_PHOENIX_REBORN,
            titleAr = "العنقاء العائد",
            titleEn = "Phoenix Reborn",
            rarity = TitleRarity.ULTIMATE,
            unlockStation = null,
            isMilestone = true,
            description = "يُفتح تلقائياً مع أجنحة العنقاء المتوهجة عند تفعيل جرعة الانبعاث الأبدي أو النهوض ومواصلة التقدم بعد التحميل الزائد الأقصى.",
            descriptionEn = "Unlocked automatically with Phoenix Blaze Wings upon using Eternal Rebirth or recovering after an Extreme Overload reset."
        ),
        TitleItem(
            id = TITLE_ID_GLACIAL_SOVEREIGN,
            titleAr = "الصقيع الملكي",
            titleEn = "Glacial Sovereign",
            rarity = TitleRarity.ULTIMATE,
            unlockStation = null,
            isMilestone = true,
            description = "يُفتح تلقائياً مع إطار الصقيع الكريستالي عند تنفيذ 10 إجراءات تبريد وحماية (الدروع، جرعة Cryo، أو Deflame).",
            descriptionEn = "Unlocked automatically with the Glacial Frost Crown upon performing 10 combined cooling & defense actions (Shields, Cryo-Infusion, or Deflame)."
        ),
        TitleItem(
            id = TITLE_ID_VARIETY_STRIKER,
            titleAr = "سيد السجل",
            titleEn = "Multi-Target Sovereign",
            rarity = TitleRarity.LEGENDARY,
            unlockStation = null,
            isMilestone = true,
            description = "يُفتح تلقائياً مع إطار الدروع المتشابكة الفولاذي عند تلقي ضربات من 5 أشخاص مختلفين في يوم واحد.",
            descriptionEn = "Unlocked automatically with the Interlocking Steel Aegis frame upon receiving strikes from 5 distinct individuals in one calendar day."
        ),
        TitleItem(
            id = TITLE_ID_FIRST_STRIKE_APEX,
            titleAr = "القنّاص الأول",
            titleEn = "First Strike Apex",
            rarity = TitleRarity.MILESTONE_PEAK,
            unlockStation = null,
            isMilestone = true,
            description = "تاج القناص الخرائطي الأسمى: يُفتح تلقائياً عند توثيق 5 مواقع «First Strike» مختلفة على الخريطة.",
            descriptionEn = "The supreme cartographic mastery title: unlocked automatically upon documenting 5 distinct First Strike locations on the map."
        )
    )

    // 50 MASTER TITLES
    val MASTER_TITLES = listOf(
        // COMMON (1..10)
        TitleItem(1, "المبتدئ العادي", "Ordinary Novice", TitleRarity.COMMON, 1),
        TitleItem(2, "المراقب الصامت", "Silent Observer", TitleRarity.COMMON, 10),
        TitleItem(3, "مقتفي الأثر", "Trace Tracker", TitleRarity.COMMON, 20),
        TitleItem(4, "جامع الشرارات", "Spark Collector", TitleRarity.COMMON, 30),
        TitleItem(5, "حارس النبض", "Pulse Sentry", TitleRarity.COMMON, 40),
        TitleItem(6, "المكافح الهادئ", "Quiet Struggler", TitleRarity.COMMON, 50),
        TitleItem(7, "صامد في العتمة", "Darkness Endurer", TitleRarity.COMMON, 60),
        TitleItem(8, "عابر المحطات", "Station Crosser", TitleRarity.COMMON, 70),
        TitleItem(9, "المستيقظ ليلاً", "Night Awakened", TitleRarity.COMMON, 80),
        TitleItem(10, "ناشئ الدرب", "Path Initiate", TitleRarity.COMMON, 90),

        // UNCOMMON (11..20)
        TitleItem(11, "كاسر الروتين", "Routine Breaker", TitleRarity.UNCOMMON, 100),
        TitleItem(12, "نبض متصاعد", "Rising Pulse", TitleRarity.UNCOMMON, 115),
        TitleItem(13, "المتأهب للنزال", "Battle Ready", TitleRarity.UNCOMMON, 130),
        TitleItem(14, "مروض الشرارة", "Spark Tamer", TitleRarity.UNCOMMON, 145),
        TitleItem(15, "حاصد العزم", "Resolve Harvester", TitleRarity.UNCOMMON, 160),
        TitleItem(16, "عنيد المسار", "Path Stubborn", TitleRarity.UNCOMMON, 175),
        TitleItem(17, "صاقل الإرادة", "Will Refiner", TitleRarity.UNCOMMON, 190),
        TitleItem(18, "درع اليقظة", "Vigilance Aegis", TitleRarity.UNCOMMON, 205),
        TitleItem(19, "فارس الظل الخافت", "Faint Shadow Knight", TitleRarity.UNCOMMON, 220),
        TitleItem(20, "مطفئ اللهب الصغير", "Ember Quencher", TitleRarity.UNCOMMON, 235),

        // RARE (21..35)
        TitleItem(21, "سيد الانضباط الصارم", "Strict Discipline Master", TitleRarity.RARE, 250),
        TitleItem(22, "قاهر النكسة العابرة", "Relapse Vanquisher", TitleRarity.RARE, 265),
        TitleItem(23, "مهندس السيطرة", "Control Architect", TitleRarity.RARE, 280),
        TitleItem(24, "صائد التردد", "Hesitation Hunter", TitleRarity.RARE, 295),
        TitleItem(25, "فولاذي العزيمة", "Steel Will", TitleRarity.RARE, 310),
        TitleItem(26, "عاصف الردع", "Deterrence Storm", TitleRarity.RARE, 325),
        TitleItem(27, "حارس البوابة الحصينة", "Fortress Gate Keeper", TitleRarity.RARE, 340),
        TitleItem(28, "منقذ السلسلة الذهبية", "Golden Streak Savior", TitleRarity.RARE, 355),
        TitleItem(29, "جلمود الصخر", "Granite Boulder", TitleRarity.RARE, 370),
        TitleItem(30, "كاسر قيود الظلال", "Shadow Chain Breaker", TitleRarity.RARE, 385),
        TitleItem(31, "المتحكم في الطاقات", "Energy Governor", TitleRarity.RARE, 400),
        TitleItem(32, "مبيد التراجع", "Retreat Annihilator", TitleRarity.RARE, 415),
        TitleItem(33, "حارق الأوهام", "Illusion Scorcher", TitleRarity.RARE, 430),
        TitleItem(34, "المحصن السيبراني", "Cyber Bastion", TitleRarity.RARE, 445),
        TitleItem(35, "عملاق الإرادة", "Titan of Will", TitleRarity.RARE, 455),

        // LEGENDARY (36..49)
        TitleItem(36, "أسطورة الصمود المطلق", "Legend of Pure Resilience", TitleRarity.LEGENDARY, 460),
        TitleItem(37, "قاهر بافوميت", "Baphomet Conqueror", TitleRarity.LEGENDARY, 465),
        TitleItem(38, "حامل مشعل النقاء", "Purity Torchbearer", TitleRarity.LEGENDARY, 470),
        TitleItem(39, "سيد النور المتوهج", "Incandescent Light Lord", TitleRarity.LEGENDARY, 475),
        TitleItem(40, "صاحب الجناح النيوني الأبدي", "Eternal Neon Wing Sovereign", TitleRarity.LEGENDARY, 480),
        TitleItem(41, "مهندس التوازن البيولوجي", "Biological Harmony Architect", TitleRarity.LEGENDARY, 485),
        TitleItem(42, "قاهر الهاوية الرقمية", "Digital Abyss Vanquisher", TitleRarity.LEGENDARY, 488),
        TitleItem(43, "حارس التاج الناري", "Flame Crown Sentinel", TitleRarity.LEGENDARY, 490),
        TitleItem(44, "الجوهر النقي الأسمى", "Supreme Pure Essence", TitleRarity.LEGENDARY, 492),
        TitleItem(45, "المصطفى من بين الألف", "Chosen of the Millennium", TitleRarity.LEGENDARY, 494),
        TitleItem(46, "سفير السماوات والأرض", "Ambassador of Heavens", TitleRarity.LEGENDARY, 496),
        TitleItem(47, "نجم الأفق الذي لا ينطفئ", "Unquenchable Horizon Star", TitleRarity.LEGENDARY, 497),
        TitleItem(48, "عرش الثبات الأبدي", "Throne of Eternal Steadfastness", TitleRarity.LEGENDARY, 498),
        TitleItem(49, "أسطورة الستريك الخالدة", "Immortal Streak Legend", TitleRarity.LEGENDARY, 499),

        // ULTIMATE / RANK 50 (STATION 500)
        TitleItem(
            id = 50,
            titleAr = "سيد النقوشة (Gary Master)",
            titleEn = "Gary Master",
            rarity = TitleRarity.ULTIMATE,
            unlockStation = 500,
            description = "اللقب الأسمى والأعلى في التطبيق. يُفتح عند إتمام المحطة 500 واستخدام جرعة الانبعاث الأبدي.",
            descriptionEn = "The supreme apex title in Obsidian. Unlocked by reaching Station 500 and activating the Eternal Resurgence Potion."
        )
    )

    // 20 PROFILE AVATARS (5 COMMON, 5 UNCOMMON, 5 RARE, 5 LEGENDARY)
    val MASTER_AVATARS = listOf(
        // COMMON (5)
        AvatarItem("av_core_node", "العقدة المركزية", "Core Node", AvatarRarity.COMMON, 1, "hub"),
        AvatarItem("av_std_circuit", "الدائرة القياسية", "Standard Circuit", AvatarRarity.COMMON, 5, "memory"),
        AvatarItem("av_raw_carbon", "الكربون الخام", "Raw Carbon", AvatarRarity.COMMON, 15, "diamond"),
        AvatarItem("av_binary_ghost", "شبح الثنائي", "Binary Ghost", AvatarRarity.COMMON, 25, "code"),
        AvatarItem("av_iron_crescent", "الهلال الحديدي", "Iron Crescent", AvatarRarity.COMMON, 35, "shield"),

        // UNCOMMON (5)
        AvatarItem("av_strike_gaze", "نظرة السترايك", "Strike Gaze", AvatarRarity.UNCOMMON, 55, "visibility"),
        AvatarItem("av_dormant_helix", "اللولب الخامل", "Dormant Helix", AvatarRarity.UNCOMMON, 75, "dna"),
        AvatarItem("av_coolant_valve", "صمام التبريد", "Coolant Valve", AvatarRarity.UNCOMMON, 95, "ac_unit"),
        AvatarItem("av_shielded_node", "العقدة المحصنة", "Shielded Node", AvatarRarity.UNCOMMON, 120, "security"),
        AvatarItem("av_neon_pulse", "النبض النيوني", "Neon Pulse", AvatarRarity.UNCOMMON, 150, "bolt"),

        // RARE (5)
        AvatarItem("av_shadow_claw", "مخلب الظل السيبراني", "Cyber-Shadow Claw", AvatarRarity.RARE, 180, "pan_tool"),
        AvatarItem("av_bio_matrix", "مصفوفة التدفق الحيوي", "Bio-Flow Matrix", AvatarRarity.RARE, 220, "biotech"),
        AvatarItem("av_overclock_core", "النواة فائقة التردد", "Overclocked Core", AvatarRarity.RARE, 260, "speed"),
        AvatarItem("av_thor_spark", "شرارة ثور", "Thor’s Spark", AvatarRarity.RARE, 300, "electric_bolt"),
        AvatarItem("av_abyss_watcher", "راصد الهاوية", "Abyss Watcher", AvatarRarity.RARE, 340, "visibility"),

        // LEGENDARY (5)
        AvatarItem("av_gabriel_wings", "أجنحة جبريل المضيئة", "Gabriel’s Wings", AvatarRarity.LEGENDARY, 380, "flutter_dash"),
        AvatarItem("av_baphomet_throne", "عرش بافوميت", "Baphomet Throne", AvatarRarity.LEGENDARY, 420, "coronavirus"),
        AvatarItem("av_gary_crest", "شعار سيد النقوشة", "Gary Master Crest", AvatarRarity.LEGENDARY, 460, "military_tech"),
        AvatarItem("av_abs_genesis", "التكوين المطلق", "Absolute Genesis", AvatarRarity.LEGENDARY, 490, "all_inclusive"),
        AvatarItem("av_eternal_flame", "ذروة اللهب الأبدي", "Eternal Flame Apex", AvatarRarity.LEGENDARY, 500, "local_fire_department")
    )
}
