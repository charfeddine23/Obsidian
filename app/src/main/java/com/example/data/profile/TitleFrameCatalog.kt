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
import com.example.ui.theme.NeonRose
import com.example.ui.theme.NeonViolet

/**
 * Progressive luxury tiers for Avatar Frames linked automatically to each Title.
 */
enum class FrameLuxuryTier(
    val tierIndex: Int,
    val labelAr: String,
    val labelFr: String,
    val labelEn: String
) {
    NONE(0, "بلا إطار", "Sans cadre", "No Frame"),
    ORDINARY(1, "إطار عادي", "Cadre Ordinaire", "Ordinary Frame"),
    REFINED(2, "إطار مصقول", "Cadre Raffiné", "Refined Frame"),
    PRISM(3, "إطار موشوري", "Cadre Prismatique", "Prismatic Frame"),
    IMPERIAL(4, "إطار إمبراطوري", "Cadre Impérial", "Imperial Crown Frame"),
    DEMONIC_WINGS(5, "أجنحة الشيطان المتحركة", "Ailes Démoniaques Animées", "Animated Demonic Wings"),
    MYTHIC_SPECIAL(6, "إطار أسطوري خاص", "Cadre Mythique Spécial", "Mythic Relic Frame");

    fun getLocalizedLabel(lang: String): String = when (lang) {
        "ar" -> labelAr
        "fr" -> labelFr
        else -> labelEn
    }
}

enum class FrameOrnamentStyle {
    MINIMAL_HAIRLINE,
    METALLIC_TICKS,
    CHEVRON_PRONG,
    ORBITAL_PRISM,
    SOVEREIGN_CROWN,
    ABYSSAL_DEMON_WINGS,
    HELLFIRE_DEMON_WINGS,
    TRIPLE_STRIKE_SEAL,
    CHOKED_COBRA,
    MAIDENS_TORMENTOR,
    QUAD_STRIKE_AEGIS,
    PENTA_STRIKE_CATACLYSM,
    ZONE_OVERLORD,
    MIDNIGHT_PHANTOM,
    PHOENIX_REBORN,
    GLACIAL_SOVEREIGN,
    VARIETY_STRIKER,
    FIRST_STRIKE_APEX
}

data class TitleFrameSpec(
    val titleId: Int,
    val tier: FrameLuxuryTier,
    val style: FrameOrnamentStyle,
    val frameNameAr: String,
    val frameNameFr: String,
    val frameNameEn: String,
    val primaryColorDark: Color,
    val secondaryColorDark: Color,
    val accentColorDark: Color,
    val emberColorDark: Color,
    val primaryColorLight: Color,
    val secondaryColorLight: Color,
    val accentColorLight: Color,
    val emberColorLight: Color,
    val ringThicknessDp: Float,
    val notchCount: Int,
    val gemCount: Int,
    val hasSweepGlow: Boolean,
    val hasOrbitingSparks: Boolean,
    val hasFloatingEmbers: Boolean,
    val hasCrownHorns: Boolean,
    val hasAnimatedDemonicWings: Boolean,
    val wingPinionCount: Int = 0
) {
    fun getLocalizedFrameName(lang: String): String = when (lang) {
        "ar" -> frameNameAr
        "fr" -> frameNameFr
        else -> frameNameEn
    }

    fun primaryColor(isDarkTheme: Boolean): Color =
        if (isDarkTheme) primaryColorDark else primaryColorLight

    fun secondaryColor(isDarkTheme: Boolean): Color =
        if (isDarkTheme) secondaryColorDark else secondaryColorLight

    fun accentColor(isDarkTheme: Boolean): Color =
        if (isDarkTheme) accentColorDark else accentColorLight

    fun emberColor(isDarkTheme: Boolean): Color =
        if (isDarkTheme) emberColorDark else emberColorLight
}

object TitleFrameCatalog {

    private data class PaletteQuad(
        val primaryDark: Color,
        val secondaryDark: Color,
        val accentDark: Color,
        val emberDark: Color,
        val primaryLight: Color,
        val secondaryLight: Color,
        val accentLight: Color,
        val emberLight: Color
    )

    private val NO_TITLE_FRAME = TitleFrameSpec(
        titleId = 0,
        tier = FrameLuxuryTier.NONE,
        style = FrameOrnamentStyle.MINIMAL_HAIRLINE,
        frameNameAr = "إطار بسيط",
        frameNameFr = "Cadre minimal",
        frameNameEn = "Minimal Ring",
        primaryColorDark = Color(0xFF475569),
        secondaryColorDark = Color(0xFF334155),
        accentColorDark = Color(0xFF64748B),
        emberColorDark = Color.Transparent,
        primaryColorLight = Color(0xFFCBD5E1),
        secondaryColorLight = Color(0xFF94A3B8),
        accentColorLight = Color(0xFF64748B),
        emberColorLight = Color.Transparent,
        ringThicknessDp = 1.2f,
        notchCount = 0,
        gemCount = 0,
        hasSweepGlow = false,
        hasOrbitingSparks = false,
        hasFloatingEmbers = false,
        hasCrownHorns = false,
        hasAnimatedDemonicWings = false
    )

    private val commonNames = listOf(
        Triple("إطار الفولاذ الصامت", "Cadre Acier Calme", "Plain Steel Ring"),
        Triple("إطار الرصد الرمادي", "Cadre Veille Grise", "Slate Observer Rim"),
        Triple("إطار التتبع المعدني", "Cadre Piste Métal", "Brushed Alloy Band"),
        Triple("إطار الشرارة الأولى", "Cadre Étincelle", "First Spark Bevel"),
        Triple("إطار النبض الساكن", "Cadre Pouls Sobriété", "Quiet Pulse Frame"),
        Triple("إطار الصمود البسيط", "Cadre Tenace Simple", "Steadfast Pewter Rim"),
        Triple("إطار العتمة الهادئة", "Cadre Ombre Douce", "Obsidian Dusk Ring"),
        Triple("إطار العبور الفضي", "Cadre Passage Argent", "Silver Transit Band"),
        Triple("إطار سهر النجوم", "Cadre Veilleur Nocturne", "Nightwatch Edge"),
        Triple("إطار البداية المصقول", "Cadre Départ Net", "Initiate Forged Ring")
    )

    private val uncommonNames = listOf(
        Triple("إطار كاسر الروتين", "Cadre Briseur", "Jade Breaker Ring"),
        Triple("إطار النبض المتصاعد", "Cadre Pouls Montant", "Emerald Surge Rim"),
        Triple("إطار التأهب الأخضر", "Cadre Alerte Émeraude", "Vanguard Verdant Frame"),
        Triple("إطار ترويض الشرارة", "Cadre Dompteur", "Tempered Mint Halo"),
        Triple("إطار حصاد العزم", "Cadre Moisson", "Resolve Jade Bezel"),
        Triple("إطار العنيد الصاعد", "Cadre Tenace", "Forest Aegis Rim"),
        Triple("إطار صقل الإرادة", "Cadre Volonté", "Teal Precision Ring"),
        Triple("إطار درع اليقظة", "Cadre Égide", "Sentinel Emerald Frame"),
        Triple("إطار فارس الظل", "Cadre Chevalier Ombre", "Shadow-Jade Crest"),
        Triple("إطار خامد اللهب", "Cadre Calme Braise", "Quenched Core Halo")
    )

    private val rareNames = listOf(
        Triple("إطار الانضباط السماوي", "Cadre Discipline Cyan", "Cobalt Discipline Prism"),
        Triple("إطار قاهر النكسات", "Cadre Vainqueur Azur", "Azure Vanquisher Ring"),
        Triple("إطار مهندس السيطرة", "Cadre Architecte Bleu", "Control Matrix Halo"),
        Triple("إطار صائد التردد", "Cadre Chasseur Glace", "Cryo Hunter Orbit"),
        Triple("إطار العزيمة الفولاذية", "Cadre Acier Bleu", "Titanium Pulse Prism"),
        Triple("إطار عاصفة الردع", "Cadre Tempête Cyan", "Storm Deterrence Frame"),
        Triple("إطار البوابة الحصينة", "Cadre Porte Bastion", "Bastion Gate Halo"),
        Triple("إطار السلسلة الذهبية", "Cadre Chaîne Astrale", "Astral Streak Prism"),
        Triple("إطار الجلمود الموشوري", "Cadre Granit Cristal", "Crystalline Monolith"),
        Triple("إطار كاسر القيود", "Cadre Brise-Chaîne", "Plasma Chain Breaker"),
        Triple("إطار حاكم الطاقة", "Cadre Gouverneur", "Overdrive Orbit Frame"),
        Triple("إطار ماحي التراجع", "Cadre Annihilateur", "Hyper-Cyan Citadel"),
        Triple("إطار صاهر الأوهام", "Cadre Brasier Saphir", "Sapphire Nova Halo"),
        Triple("إطار الحصن السيبراني", "Cadre Bastion Cyber", "Cyber Bastion Frame"),
        Triple("إطار عملاق الإرادة", "Cadre Titan Volonté", "Titan Astral Halo")
    )

    private val legendaryNames = listOf(
        Triple("إطار الصمود الملكي", "Cadre Résilience Or", "Gilded Resilience Crown"),
        Triple("إطار قاهر بافوميت", "Cadre Pourfendeur", "Baphomet Slayer Crest"),
        Triple("إطار مشعل النقاء", "Cadre Flambeau", "Purity Torch Sovereign"),
        Triple("إطار النور المتوهج", "Cadre Lumière Or", "Incandescent Imperial Rim"),
        Triple("إطار الأفق النيوني", "Cadre Aile Néon", "Solar Wing Aureole"),
        Triple("إطار التوازن الأسمى", "Cadre Harmonie Royale", "Harmony Sovereign Crown"),
        Triple("إطار الهاوية المذهّبة", "Cadre Abîme Doré", "Golden Abyss Imperial"),
        Triple("إطار التاج الناري", "Cadre Couronne Feu", "Blazing Crown Sentinel"),
        Triple("إطار الجوهر الأسمى", "Cadre Essence Pure", "Supreme Essence Aureole"),
        Triple("إطار المختار الألفي", "Cadre Élu Millénaire", "Millennium Chosen Crest"),
        Triple("إطار سفير السماوات", "Cadre Ambassadeur", "Celestial Sovereign Halo"),
        Triple("إطار نجم الأفق", "Cadre Étoile Horizon", "Horizon Star Crown"),
        Triple("إطار عرش الثبات", "Cadre Trône Éternel", "Eternal Throne Imperial"),
        Triple("إطار الأسطورة الخالدة", "Cadre Légende Immortelle", "Immortal Sovereign Crest")
    )

    private val commonPalettes = listOf(
        PaletteQuad(Color(0xFF94A3B8), Color(0xFF64748B), Color(0xFFCBD5E1), Color.Transparent, Color(0xFF64748B), Color(0xFF94A3B8), Color(0xFF475569), Color.Transparent),
        PaletteQuad(Color(0xFFA1A1AA), Color(0xFF71717A), Color(0xFFD4D4D8), Color.Transparent, Color(0xFF52525B), Color(0xFF71717A), Color(0xFF3F3F46), Color.Transparent),
        PaletteQuad(Color(0xFF9CA3AF), Color(0xFF4B5563), Color(0xFFE5E7EB), Color.Transparent, Color(0xFF4B5563), Color(0xFF6B7280), Color(0xFF374151), Color.Transparent),
        PaletteQuad(Color(0xFFA8A29E), Color(0xFF78716C), Color(0xFFD6D3D1), Color.Transparent, Color(0xFF57534E), Color(0xFF78716C), Color(0xFF44403C), Color.Transparent),
        PaletteQuad(Color(0xFF93C5FD).copy(alpha = 0.7f), Color(0xFF64748B), Color(0xFFCBD5E1), Color.Transparent, Color(0xFF475569), Color(0xFF64748B), Color(0xFF334155), Color.Transparent)
    )

    private val uncommonPalettes = listOf(
        PaletteQuad(NeonEmerald, Color(0xFF059669), Color(0xFF6EE7B7), Color(0xFF34D399), DayEmerald, Color(0xFF047857), Color(0xFF10B981), Color(0xFF059669)),
        PaletteQuad(Color(0xFF2DD4BF), Color(0xFF0D9488), Color(0xFF99F6E4), Color(0xFF14B8A6), Color(0xFF0F766E), Color(0xFF115E59), Color(0xFF0D9488), Color(0xFF14B8A6)),
        PaletteQuad(Color(0xFF4ADE80), Color(0xFF16A34A), Color(0xFFBBF7D0), Color(0xFF22C55E), Color(0xFF15803D), Color(0xFF166534), Color(0xFF16A34A), Color(0xFF22C55E))
    )

    private val rarePalettes = listOf(
        PaletteQuad(NeonCyan, Color(0xFF0284C7), Color(0xFFA5F3FC), Color(0xFF38BDF8), DayCyan, Color(0xFF0369A1), Color(0xFF0284C7), Color(0xFF0EA5E9)),
        PaletteQuad(Color(0xFF60A5FA), Color(0xFF2563EB), Color(0xFFBFDBFE), Color(0xFF38BDF8), Color(0xFF1D4ED8), Color(0xFF1E40AF), Color(0xFF2563EB), Color(0xFF3B82F6)),
        PaletteQuad(Color(0xFF22D3EE), Color(0xFF4F46E5), Color(0xFFE0F2FE), Color(0xFF818CF8), Color(0xFF0284C7), Color(0xFF4338CA), Color(0xFF0369A1), Color(0xFF6366F1))
    )

    private val legendaryPalettes = listOf(
        PaletteQuad(NeonAmber, Color(0xFFEA580C), Color(0xFFFDE68A), Color(0xFFF97316), DayOrange, Color(0xFFB45309), Color(0xFFD97706), Color(0xFFEA580C)),
        PaletteQuad(Color(0xFFFBBF24), Color(0xFFDC2626), Color(0xFFFEF08A), Color(0xFFFB7185), Color(0xFFB45309), Color(0xFF991B1B), Color(0xFFD97706), Color(0xFFDC2626)),
        PaletteQuad(Color(0xFFF59E0B), Color(0xFF9333EA), Color(0xFFFDE047), Color(0xFFC084FC), Color(0xFFB45309), Color(0xFF6B21A8), Color(0xFFD97706), Color(0xFF9333EA))
    )

    private val cachedSpecs: Map<Int, TitleFrameSpec> by lazy {
        buildMap {
            put(0, NO_TITLE_FRAME)
            ProfileMasterInventory.MASTER_TITLES.forEach { title ->
                put(title.id, createSpecForTitle(title))
            }
            put(
                ProfileMasterInventory.MILESTONE_PEAK_TITLE.id,
                createSpecForTitle(ProfileMasterInventory.MILESTONE_PEAK_TITLE)
            )
            ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES.forEach { title ->
                put(title.id, createSpecForTitle(title))
            }
        }
    }

    fun frameForTitle(title: TitleItem): TitleFrameSpec =
        cachedSpecs[title.id] ?: createSpecForTitle(title)

    fun frameForTitleId(titleId: Int): TitleFrameSpec =
        cachedSpecs[titleId] ?: NO_TITLE_FRAME

    fun allDefinedFrames(): List<TitleFrameSpec> =
        (listOf(ProfileMasterInventory.NO_TITLE_PLACEHOLDER) +
            ProfileMasterInventory.MASTER_TITLES +
            ProfileMasterInventory.MILESTONE_PEAK_TITLE +
            ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES).map(::frameForTitle)

    private fun createSpecForTitle(title: TitleItem): TitleFrameSpec {
        if (title.id == 0) return NO_TITLE_FRAME

        when (title.id) {
            ProfileMasterInventory.TITLE_ID_TRIPLE_SAME_STRIKER -> return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.IMPERIAL,
                style = FrameOrnamentStyle.TRIPLE_STRIKE_SEAL,
                frameNameAr = "إطار الثلاثية القرمزية الفخم",
                frameNameFr = "Cadre Triade Pourpre Royal",
                frameNameEn = "Crimson Triad Royal Crest",
                primaryColorDark = Color(0xFFF43F5E),
                secondaryColorDark = NeonAmber,
                accentColorDark = Color(0xFFFEF08A),
                emberColorDark = Color(0xFFFB7185),
                primaryColorLight = DayRose,
                secondaryColorLight = DayOrange,
                accentColorLight = Color(0xFFD97706),
                emberColorLight = Color(0xFFE11D48),
                ringThicknessDp = 2.9f,
                notchCount = 9,
                gemCount = 3,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = true,
                hasCrownHorns = true,
                hasAnimatedDemonicWings = false
            )

            ProfileMasterInventory.TITLE_ID_CHOKED_COBRA -> return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.MYTHIC_SPECIAL,
                style = FrameOrnamentStyle.CHOKED_COBRA,
                frameNameAr = "إطار الأفعى الكوبرا المختنقة",
                frameNameFr = "Cadre Cobra Étranglé",
                frameNameEn = "Choked Cobra Coil",
                primaryColorDark = NeonEmerald,
                secondaryColorDark = NeonCyan,
                accentColorDark = Color(0xFFA7F3D0),
                emberColorDark = Color(0xFFA855F7),
                primaryColorLight = DayEmerald,
                secondaryColorLight = DayCyan,
                accentColorLight = Color(0xFF047857),
                emberColorLight = DayPurple,
                ringThicknessDp = 3.0f,
                notchCount = 12,
                gemCount = 4,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = true,
                hasCrownHorns = false,
                hasAnimatedDemonicWings = false
            )

            ProfileMasterInventory.TITLE_ID_MAIDENS_TORMENTOR -> return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.MYTHIC_SPECIAL,
                style = FrameOrnamentStyle.MAIDENS_TORMENTOR,
                frameNameAr = "إطار معذب الفتيات",
                frameNameFr = "Cadre Bourreau des Cœurs",
                frameNameEn = "Maidens' Tormentor Aureole",
                primaryColorDark = Color(0xFFFB7185),
                secondaryColorDark = Color(0xFFFBBF24),
                accentColorDark = Color(0xFFFCE7F3),
                emberColorDark = Color(0xFFF472B6),
                primaryColorLight = Color(0xFFBE185D),
                secondaryColorLight = Color(0xFFD97706),
                accentColorLight = Color(0xFFF43F5E),
                emberColorLight = DayRose,
                ringThicknessDp = 3.0f,
                notchCount = 10,
                gemCount = 4,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = true,
                hasCrownHorns = false,
                hasAnimatedDemonicWings = false
            )

            ProfileMasterInventory.TITLE_ID_QUAD_SAME_STRIKER -> return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.DEMONIC_WINGS,
                style = FrameOrnamentStyle.QUAD_STRIKE_AEGIS,
                frameNameAr = "إطار الرباعية السماوية المجنّح",
                frameNameFr = "Cadre Ailes Quadruple Égide",
                frameNameEn = "Quadruple Winged Aegis",
                primaryColorDark = NeonViolet,
                secondaryColorDark = NeonAmber,
                accentColorDark = Color(0xFFFEF9C3),
                emberColorDark = Color(0xFFE879F9),
                primaryColorLight = DayPurple,
                secondaryColorLight = DayOrange,
                accentColorLight = Color(0xFFB45309),
                emberColorLight = Color(0xFF9333EA),
                ringThicknessDp = 3.1f,
                notchCount = 12,
                gemCount = 4,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = true,
                hasCrownHorns = true,
                hasAnimatedDemonicWings = true,
                wingPinionCount = 3
            )

            ProfileMasterInventory.TITLE_ID_PENTA_SAME_STRIKER -> return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.DEMONIC_WINGS,
                style = FrameOrnamentStyle.PENTA_STRIKE_CATACLYSM,
                frameNameAr = "إطار إمبراطور الخماسية الملكي المجنّح",
                frameNameFr = "Cadre Impérial Penta Cataclysme",
                frameNameEn = "Penta Cataclysm Winged Crown",
                primaryColorDark = Color(0xFFF59E0B),
                secondaryColorDark = Color(0xFFFF2E54),
                accentColorDark = Color(0xFFFFFBEB),
                emberColorDark = Color(0xFFD946EF),
                primaryColorLight = DayOrange,
                secondaryColorLight = DayRose,
                accentColorLight = Color(0xFFB45309),
                emberColorLight = DayPurple,
                ringThicknessDp = 3.4f,
                notchCount = 15,
                gemCount = 5,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = true,
                hasCrownHorns = true,
                hasAnimatedDemonicWings = true,
                wingPinionCount = 4
            )

            ProfileMasterInventory.TITLE_ID_ZONE_OVERLORD -> return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.MYTHIC_SPECIAL,
                style = FrameOrnamentStyle.ZONE_OVERLORD,
                frameNameAr = "إطار رادار المناطق الإمبراطوري",
                frameNameFr = "Cadre Radar des Zones",
                frameNameEn = "Zone Overlord Orbital Radar",
                primaryColorDark = NeonEmerald,
                secondaryColorDark = NeonAmber,
                accentColorDark = Color(0xFFA7F3D0),
                emberColorDark = NeonCyan,
                primaryColorLight = DayEmerald,
                secondaryColorLight = DayOrange,
                accentColorLight = Color(0xFF047857),
                emberColorLight = DayCyan,
                ringThicknessDp = 3.1f,
                notchCount = 12,
                gemCount = 4,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = false,
                hasCrownHorns = false,
                hasAnimatedDemonicWings = false
            )

            ProfileMasterInventory.TITLE_ID_MIDNIGHT_PHANTOM -> return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.MYTHIC_SPECIAL,
                style = FrameOrnamentStyle.MIDNIGHT_PHANTOM,
                frameNameAr = "إطار هلال منتصف الليل",
                frameNameFr = "Cadre Croissant de Minuit",
                frameNameEn = "Midnight Crescent Aureole",
                primaryColorDark = Color(0xFF6366F1),
                secondaryColorDark = Color(0xFFE2E8F0),
                accentColorDark = Color(0xFFF8FAFC),
                emberColorDark = Color(0xFFA855F7),
                primaryColorLight = Color(0xFF4338CA),
                secondaryColorLight = Color(0xFF475569),
                accentColorLight = Color(0xFF312E81),
                emberColorLight = DayPurple,
                ringThicknessDp = 3.0f,
                notchCount = 12,
                gemCount = 3,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = true,
                hasCrownHorns = false,
                hasAnimatedDemonicWings = false
            )

            ProfileMasterInventory.TITLE_ID_PHOENIX_REBORN -> return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.MYTHIC_SPECIAL,
                style = FrameOrnamentStyle.PHOENIX_REBORN,
                frameNameAr = "إطار أجنحة العنقاء المتوهجة",
                frameNameFr = "Cadre Ailes du Phénix",
                frameNameEn = "Phoenix Reborn Blaze Wings",
                primaryColorDark = Color(0xFFF59E0B),
                secondaryColorDark = Color(0xFFEF4444),
                accentColorDark = Color(0xFFFEF08A),
                emberColorDark = Color(0xFFFF6B00),
                primaryColorLight = DayOrange,
                secondaryColorLight = DayRose,
                accentColorLight = Color(0xFFB45309),
                emberColorLight = Color(0xFFEA580C),
                ringThicknessDp = 3.2f,
                notchCount = 14,
                gemCount = 5,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = true,
                hasCrownHorns = false,
                hasAnimatedDemonicWings = false,
                wingPinionCount = 4
            )

            ProfileMasterInventory.TITLE_ID_GLACIAL_SOVEREIGN -> return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.MYTHIC_SPECIAL,
                style = FrameOrnamentStyle.GLACIAL_SOVEREIGN,
                frameNameAr = "إطار الصقيع الكريستالي الملكي",
                frameNameFr = "Cadre Souverain Glaciaire",
                frameNameEn = "Glacial Sovereign Frost Crown",
                primaryColorDark = Color(0xFF22D3EE),
                secondaryColorDark = Color(0xFFE0F2FE),
                accentColorDark = Color(0xFFFFFFFF),
                emberColorDark = Color(0xFF38BDF8),
                primaryColorLight = DayCyan,
                secondaryColorLight = Color(0xFF0284C7),
                accentColorLight = Color(0xFF0369A1),
                emberColorLight = Color(0xFF0EA5E9),
                ringThicknessDp = 3.1f,
                notchCount = 12,
                gemCount = 6,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = true,
                hasCrownHorns = false,
                hasAnimatedDemonicWings = false
            )

            ProfileMasterInventory.TITLE_ID_VARIETY_STRIKER -> return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.MYTHIC_SPECIAL,
                style = FrameOrnamentStyle.VARIETY_STRIKER,
                frameNameAr = "إطار الدروع المتشابكة الفولاذي",
                frameNameFr = "Cadre Boucliers Entrelacés",
                frameNameEn = "Interlocking Steel Aegis",
                primaryColorDark = Color(0xFF3B82F6),
                secondaryColorDark = NeonAmber,
                accentColorDark = Color(0xFFE2E8F0),
                emberColorDark = Color(0xFF60A5FA),
                primaryColorLight = Color(0xFF1D4ED8),
                secondaryColorLight = DayOrange,
                accentColorLight = Color(0xFF475569),
                emberColorLight = Color(0xFF2563EB),
                ringThicknessDp = 3.1f,
                notchCount = 10,
                gemCount = 5,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = false,
                hasCrownHorns = false,
                hasAnimatedDemonicWings = false
            )

            ProfileMasterInventory.TITLE_ID_FIRST_STRIKE_APEX -> return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.MYTHIC_SPECIAL,
                style = FrameOrnamentStyle.FIRST_STRIKE_APEX,
                frameNameAr = "إطار عدسة القناص التاجي",
                frameNameFr = "Cadre Viseur Royal",
                frameNameEn = "First Strike Apex Reticle",
                primaryColorDark = NeonAmber,
                secondaryColorDark = Color(0xFFFF2E54),
                accentColorDark = Color(0xFFFEF08A),
                emberColorDark = Color(0xFFF59E0B),
                primaryColorLight = DayOrange,
                secondaryColorLight = DayRose,
                accentColorLight = Color(0xFFB45309),
                emberColorLight = Color(0xFFE11D48),
                ringThicknessDp = 3.3f,
                notchCount = 16,
                gemCount = 4,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = true,
                hasCrownHorns = false,
                hasAnimatedDemonicWings = false
            )
        }

        if (title.rarity == TitleRarity.MILESTONE_PEAK || title.id == 100) {
            return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.DEMONIC_WINGS,
                style = FrameOrnamentStyle.HELLFIRE_DEMON_WINGS,
                frameNameAr = "أجنحة سيد الجمر الشيطانية الأسطورية",
                frameNameFr = "Ailes Démoniaques Solaire-Braise",
                frameNameEn = "Hellfire Sovereign Demon Wings",
                primaryColorDark = Color(0xFFFF3B30),
                secondaryColorDark = NeonAmber,
                accentColorDark = Color(0xFFFFE082),
                emberColorDark = Color(0xFFFF6B00),
                primaryColorLight = DayRose,
                secondaryColorLight = DayOrange,
                accentColorLight = Color(0xFFD97706),
                emberColorLight = Color(0xFFEA580C),
                ringThicknessDp = 3.2f,
                notchCount = 16,
                gemCount = 8,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = true,
                hasCrownHorns = true,
                hasAnimatedDemonicWings = true,
                wingPinionCount = 4
            )
        }

        if (title.rarity == TitleRarity.ULTIMATE || title.id == 50) {
            return TitleFrameSpec(
                titleId = title.id,
                tier = FrameLuxuryTier.DEMONIC_WINGS,
                style = FrameOrnamentStyle.ABYSSAL_DEMON_WINGS,
                frameNameAr = "أجنحة الشيطان الكريستالية المطلقة",
                frameNameFr = "Ailes Démoniaques Abyssales",
                frameNameEn = "Abyssal Sovereign Demon Wings",
                primaryColorDark = NeonViolet,
                secondaryColorDark = NeonRose,
                accentColorDark = Color(0xFFF5D0FE),
                emberColorDark = Color(0xFFE879F9),
                primaryColorLight = DayPurple,
                secondaryColorLight = DayRose,
                accentColorLight = Color(0xFF9333EA),
                emberColorLight = Color(0xFFDB2777),
                ringThicknessDp = 3.0f,
                notchCount = 12,
                gemCount = 6,
                hasSweepGlow = true,
                hasOrbitingSparks = true,
                hasFloatingEmbers = true,
                hasCrownHorns = true,
                hasAnimatedDemonicWings = true,
                wingPinionCount = 3
            )
        }

        return when (title.rarity) {
            TitleRarity.COMMON -> {
                val idx = (title.id - 1).coerceIn(0, commonNames.lastIndex)
                val name = commonNames[idx]
                val pal = commonPalettes[idx % commonPalettes.size]
                TitleFrameSpec(
                    titleId = title.id,
                    tier = FrameLuxuryTier.ORDINARY,
                    style = FrameOrnamentStyle.METALLIC_TICKS,
                    frameNameAr = name.first,
                    frameNameFr = name.second,
                    frameNameEn = name.third,
                    primaryColorDark = pal.primaryDark,
                    secondaryColorDark = pal.secondaryDark,
                    accentColorDark = pal.accentDark,
                    emberColorDark = pal.emberDark,
                    primaryColorLight = pal.primaryLight,
                    secondaryColorLight = pal.secondaryLight,
                    accentColorLight = pal.accentLight,
                    emberColorLight = pal.emberLight,
                    ringThicknessDp = 1.4f + (idx * 0.08f),
                    notchCount = if (idx == 0) 0 else (idx % 4) + 1,
                    gemCount = 0,
                    hasSweepGlow = idx >= 6,
                    hasOrbitingSparks = false,
                    hasFloatingEmbers = false,
                    hasCrownHorns = false,
                    hasAnimatedDemonicWings = false
                )
            }

            TitleRarity.UNCOMMON -> {
                val idx = (title.id - 11).coerceIn(0, uncommonNames.lastIndex)
                val name = uncommonNames[idx]
                val pal = uncommonPalettes[idx % uncommonPalettes.size]
                TitleFrameSpec(
                    titleId = title.id,
                    tier = FrameLuxuryTier.REFINED,
                    style = FrameOrnamentStyle.CHEVRON_PRONG,
                    frameNameAr = name.first,
                    frameNameFr = name.second,
                    frameNameEn = name.third,
                    primaryColorDark = pal.primaryDark,
                    secondaryColorDark = pal.secondaryDark,
                    accentColorDark = pal.accentDark,
                    emberColorDark = pal.emberDark,
                    primaryColorLight = pal.primaryLight,
                    secondaryColorLight = pal.secondaryLight,
                    accentColorLight = pal.accentLight,
                    emberColorLight = pal.emberLight,
                    ringThicknessDp = 1.9f + (idx * 0.06f),
                    notchCount = 4 + (idx % 5),
                    gemCount = if (idx >= 5) 2 else 0,
                    hasSweepGlow = true,
                    hasOrbitingSparks = idx >= 7,
                    hasFloatingEmbers = false,
                    hasCrownHorns = false,
                    hasAnimatedDemonicWings = false
                )
            }

            TitleRarity.RARE -> {
                val idx = (title.id - 21).coerceIn(0, rareNames.lastIndex)
                val name = rareNames[idx]
                val pal = rarePalettes[idx % rarePalettes.size]
                TitleFrameSpec(
                    titleId = title.id,
                    tier = FrameLuxuryTier.PRISM,
                    style = FrameOrnamentStyle.ORBITAL_PRISM,
                    frameNameAr = name.first,
                    frameNameFr = name.second,
                    frameNameEn = name.third,
                    primaryColorDark = pal.primaryDark,
                    secondaryColorDark = pal.secondaryDark,
                    accentColorDark = pal.accentDark,
                    emberColorDark = pal.emberDark,
                    primaryColorLight = pal.primaryLight,
                    secondaryColorLight = pal.secondaryLight,
                    accentColorLight = pal.accentLight,
                    emberColorLight = pal.emberLight,
                    ringThicknessDp = 2.3f + (idx * 0.04f),
                    notchCount = 6 + (idx % 6),
                    gemCount = 2 + (idx % 3) * 2,
                    hasSweepGlow = true,
                    hasOrbitingSparks = true,
                    hasFloatingEmbers = idx >= 10,
                    hasCrownHorns = false,
                    hasAnimatedDemonicWings = false
                )
            }

            TitleRarity.LEGENDARY -> {
                val idx = (title.id - 36).coerceIn(0, legendaryNames.lastIndex)
                val name = legendaryNames[idx]
                val pal = legendaryPalettes[idx % legendaryPalettes.size]
                TitleFrameSpec(
                    titleId = title.id,
                    tier = FrameLuxuryTier.IMPERIAL,
                    style = FrameOrnamentStyle.SOVEREIGN_CROWN,
                    frameNameAr = name.first,
                    frameNameFr = name.second,
                    frameNameEn = name.third,
                    primaryColorDark = pal.primaryDark,
                    secondaryColorDark = pal.secondaryDark,
                    accentColorDark = pal.accentDark,
                    emberColorDark = pal.emberDark,
                    primaryColorLight = pal.primaryLight,
                    secondaryColorLight = pal.secondaryLight,
                    accentColorLight = pal.accentLight,
                    emberColorLight = pal.emberLight,
                    ringThicknessDp = 2.6f + (idx * 0.04f),
                    notchCount = 8 + (idx % 5) * 2,
                    gemCount = 4 + (idx % 3) * 2,
                    hasSweepGlow = true,
                    hasOrbitingSparks = true,
                    hasFloatingEmbers = true,
                    hasCrownHorns = idx >= 8,
                    hasAnimatedDemonicWings = false
                )
            }

            TitleRarity.ULTIMATE, TitleRarity.MILESTONE_PEAK -> {
                frameForTitleId(if (title.rarity == TitleRarity.MILESTONE_PEAK) 100 else 50)
            }
        }
    }
}
