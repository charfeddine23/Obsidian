package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.graph.DoubleStrikeLink
import com.example.data.graph.GraphPersonLink
import com.example.data.graph.SwapStrikeLink
import com.example.data.model.Individual
import com.example.data.model.StrikeEvent
import com.example.data.repository.IndividualRepository

private const val INSTANT_TRIPLE_WINDOW_MILLIS = 2_000L
private const val LAZY_TRIPLE_WINDOW_MILLIS = 86_400_000L
private const val COBRA_SIZE_THRESHOLD = 200.0
private const val ANACONDA_SIZE_THRESHOLD = 250.0
private const val HUSBAND_STRIKE_THRESHOLD = 60
private const val NETWORK_HUB_PEERS_THRESHOLD = 3

@Immutable
data class StrikerBackgroundPalette(
    val deepBase: Color,
    val midTone: Color,
    val highlight: Color,
    val accentGlow: Color,
    val borderColor: Color
)

/**
 * Dynamic achievement backgrounds for the Striker Dossier screen,
 * ordered from highest prestige to lowest so the rarest unlocked background
 * automatically activates by default.
 */
enum class StrikerDossierBackground(
    val prestige: Int,
    val icon: ImageVector,
    val palette: StrikerBackgroundPalette
) {
    COMPLETE_LEGEND(
        prestige = 10,
        icon = Icons.Default.AutoAwesome,
        palette = StrikerBackgroundPalette(
            deepBase = Color(0xFF171104),
            midTone = Color(0xFF4A3508),
            highlight = Color(0xFFF59E0B),
            accentGlow = Color(0xFFFEF08A),
            borderColor = Color(0xFFFACC15)
        )
    ),
    PREGNANT_MAKER(
        prestige = 9,
        icon = Icons.Default.WorkspacePremium,
        palette = StrikerBackgroundPalette(
            deepBase = Color(0xFF1A0714),
            midTone = Color(0xFF5A1038),
            highlight = Color(0xFFE11D74),
            accentGlow = Color(0xFFFDE68A),
            borderColor = Color(0xFFF59E0B)
        )
    ),
    ANACONDA(
        prestige = 8,
        icon = Icons.Default.Psychology,
        palette = StrikerBackgroundPalette(
            deepBase = Color(0xFF071A12),
            midTone = Color(0xFF153E2A),
            highlight = Color(0xFF3F6212),
            accentGlow = Color(0xFFD9B24C),
            borderColor = Color(0xFFEAB308)
        )
    ),
    HUSBAND(
        prestige = 7,
        icon = Icons.Default.Favorite,
        palette = StrikerBackgroundPalette(
            deepBase = Color(0xFF0B1120),
            midTone = Color(0xFF1F2A44),
            highlight = Color(0xFFB45309),
            accentGlow = Color(0xFFFCD34D),
            borderColor = Color(0xFFFBBF24)
        )
    ),
    COBRA(
        prestige = 6,
        icon = Icons.Default.LocalFireDepartment,
        palette = StrikerBackgroundPalette(
            deepBase = Color(0xFF061614),
            midTone = Color(0xFF0B3B31),
            highlight = Color(0xFF10B981),
            accentGlow = Color(0xFFA3E635),
            borderColor = Color(0xFF34D399)
        )
    ),
    NETWORK_HUB(
        prestige = 5,
        icon = Icons.Default.Hub,
        palette = StrikerBackgroundPalette(
            deepBase = Color(0xFF0E0B26),
            midTone = Color(0xFF281C61),
            highlight = Color(0xFF7C3AED),
            accentGlow = Color(0xFFC4B5FD),
            borderColor = Color(0xFFA78BFA)
        )
    ),
    SWAP_PARTNER(
        prestige = 4,
        icon = Icons.AutoMirrored.Filled.CompareArrows,
        palette = StrikerBackgroundPalette(
            deepBase = Color(0xFF08141E),
            midTone = Color(0xFF1E2042),
            highlight = Color(0xFF06B6D4),
            accentGlow = Color(0xFFF472B6),
            borderColor = Color(0xFFE879F9)
        )
    ),
    COLLABORATOR(
        prestige = 3,
        icon = Icons.Default.GroupWork,
        palette = StrikerBackgroundPalette(
            deepBase = Color(0xFF081226),
            midTone = Color(0xFF162B54),
            highlight = Color(0xFF0284C7),
            accentGlow = Color(0xFF38BDF8),
            borderColor = Color(0xFF22D3EE)
        )
    ),
    TRIPLE_STRIKER(
        prestige = 2,
        icon = Icons.Default.Bolt,
        palette = StrikerBackgroundPalette(
            deepBase = Color(0xFF16080E),
            midTone = Color(0xFF3B0D1E),
            highlight = Color(0xFFDC2626),
            accentGlow = Color(0xFF60A5FA),
            borderColor = Color(0xFFF87171)
        )
    ),
    LAZY_TRIPLE_STRIKER(
        prestige = 1,
        icon = Icons.Default.HourglassBottom,
        palette = StrikerBackgroundPalette(
            deepBase = Color(0xFF1C1410),
            midTone = Color(0xFF3F261A),
            highlight = Color(0xFFD97706),
            accentGlow = Color(0xFFFDBA74),
            borderColor = Color(0xFFFB923C)
        )
    );

    fun localizedTitle(isAr: Boolean, isFr: Boolean): String = when (this) {
        COMPLETE_LEGEND -> when {
            isAr -> "الأسطورة الكاملة"
            isFr -> "Légende Complète"
            else -> "Complete Legend"
        }
        PREGNANT_MAKER -> when {
            isAr -> "الذي جعلك حامل"
            isFr -> "Maître Complet F"
            else -> "The One Who Got You Pregnant"
        }
        ANACONDA -> when {
            isAr -> "ثعبان الأناكوندا"
            isFr -> "Anaconda"
            else -> "Anaconda"
        }
        HUSBAND -> when {
            isAr -> "الزوج"
            isFr -> "L'Époux"
            else -> "Husband"
        }
        COBRA -> when {
            isAr -> "أفعى الكوبرا"
            isFr -> "Cobra"
            else -> "Cobra"
        }
        NETWORK_HUB -> when {
            isAr -> "محور الشبكة"
            isFr -> "Nœud du Réseau"
            else -> "Network Hub"
        }
        SWAP_PARTNER -> when {
            isAr -> "شريك التبادل"
            isFr -> "Partenaire d'Échange"
            else -> "Swap Partner"
        }
        COLLABORATOR -> when {
            isAr -> "المتعاون"
            isFr -> "Collaborateur ×2"
            else -> "Collaborator"
        }
        TRIPLE_STRIKER -> when {
            isAr -> "الضارب الثلاثي"
            isFr -> "Triple Frappe"
            else -> "Triple Striker"
        }
        LAZY_TRIPLE_STRIKER -> when {
            isAr -> "الضارب الثلاثي المتكاسل"
            isFr -> "Triple Frappe 24h"
            else -> "Lazy Triple Striker"
        }
    }

    fun localizedCondition(isAr: Boolean, isFr: Boolean): String = when (this) {
        COMPLETE_LEGEND -> when {
            isAr -> "إكمال جميع عناصر التقييم الثلاثة"
            isFr -> "Compléter tous les éléments S, C et F"
            else -> "Complete all S, C, and F score tags"
        }
        PREGNANT_MAKER -> when {
            isAr -> "إكمال جميع عناصر تقييم F"
            isFr -> "Compléter tous les éléments F"
            else -> "Complete all F-score tags"
        }
        ANACONDA -> when {
            isAr -> "الحجم أكبر من 250"
            isFr -> "Taille supérieure à 250"
            else -> "Size above 250"
        }
        HUSBAND -> when {
            isAr -> "أكثر من 60 ضربة"
            isFr -> "Plus de 60 frappes"
            else -> "More than 60 strikes"
        }
        COBRA -> when {
            isAr -> "الحجم أكبر من 200"
            isFr -> "Taille supérieure à 200"
            else -> "Size above 200"
        }
        NETWORK_HUB -> when {
            isAr -> "الارتباط مع 3 أشخاص في الرسم المعرفي"
            isFr -> "Relié à 3 personnes dans le graphe"
            else -> "Connected to 3 peers in the graph"
        }
        SWAP_PARTNER -> when {
            isAr -> "وجود رابط تبادل في الرسم المعرفي"
            isFr -> "Lien d'échange dans le graphe"
            else -> "Has a swap link in the graph"
        }
        COLLABORATOR -> when {
            isAr -> "وجود رابط مزدوج في الرسم المعرفي"
            isFr -> "Lien double ×2 dans le graphe"
            else -> "Has a ×2 link in the graph"
        }
        TRIPLE_STRIKER -> when {
            isAr -> "3 ضربات في نفس اللحظة"
            isFr -> "3 frappes au même instant"
            else -> "3 strikes at the same moment"
        }
        LAZY_TRIPLE_STRIKER -> when {
            isAr -> "3 ضربات خلال 24 ساعة"
            isFr -> "3 frappes en 24 heures"
            else -> "3 strikes within 24 hours"
        }
    }

    fun shortBadgeText(isAr: Boolean, isFr: Boolean): String = when (this) {
        COMPLETE_LEGEND -> "S+C+F"
        PREGNANT_MAKER -> when {
            isAr -> "كل F"
            isFr -> "F MAX"
            else -> "ALL F"
        }
        ANACONDA -> "> 250"
        HUSBAND -> "> 60"
        COBRA -> "> 200"
        NETWORK_HUB -> "3+"
        SWAP_PARTNER -> "⇄"
        COLLABORATOR -> "×2"
        TRIPLE_STRIKER -> "×3"
        LAZY_TRIPLE_STRIKER -> "×3 / 24h"
    }
}

@Immutable
data class StrikerDossierBackgroundProgress(
    val background: StrikerDossierBackground,
    val unlocked: Boolean,
    val current: Int,
    val target: Int
) {
    val progressFraction: Float
        get() = if (unlocked) 1f
        else if (target <= 0) 0f
        else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)

    fun counterLabel(): String = "${current.coerceAtMost(target)} / $target"
}

/**
 * Evaluates all dynamic dossier backgrounds unlocked by [individual].
 * Returned list is sorted from highest prestige to lowest.
 */
fun evaluateStrikerDossierBackgrounds(
    individual: Individual,
    strikeEvents: List<StrikeEvent>,
    doubleStrikes: List<DoubleStrikeLink>,
    swapStrikes: List<SwapStrikeLink> = emptyList(),
    graphLinks: List<GraphPersonLink> = emptyList()
): List<StrikerDossierBackground> {
    return evaluateStrikerDossierProgress(
        individual = individual,
        strikeEvents = strikeEvents,
        doubleStrikes = doubleStrikes,
        swapStrikes = swapStrikes,
        graphLinks = graphLinks
    )
        .filter { it.unlocked }
        .map { it.background }
        .sortedByDescending { it.prestige }
}

/**
 * Evaluates unlock status and live numeric progress for every dynamic dossier background.
 * Returned list is ordered from highest prestige to lowest.
 */
fun evaluateStrikerDossierProgress(
    individual: Individual,
    strikeEvents: List<StrikeEvent>,
    doubleStrikes: List<DoubleStrikeLink>,
    swapStrikes: List<SwapStrikeLink> = emptyList(),
    graphLinks: List<GraphPersonLink> = emptyList()
): List<StrikerDossierBackgroundProgress> {
    val parsedS = Individual.parseScoreTags(individual.sTags, Individual.S_SCORE_BUTTONS)
    val parsedC = Individual.parseScoreTags(individual.cTags, Individual.C_SCORE_BUTTONS)
    val parsedF = Individual.parseScoreTags(individual.fTags, Individual.F_SCORE_BUTTONS)
    val totalTargetRatings = Individual.S_SCORE_BUTTONS.size +
        Individual.C_SCORE_BUTTONS.size +
        Individual.F_SCORE_BUTTONS.size
    val totalCompletedRatings = parsedS.size + parsedC.size + parsedF.size
    val allFUnlocked = Individual.F_SCORE_BUTTONS.isNotEmpty() && parsedF.size >= Individual.F_SCORE_BUTTONS.size
    val allRatingsUnlocked = totalTargetRatings > 0 &&
        parsedS.size >= Individual.S_SCORE_BUTTONS.size &&
        parsedC.size >= Individual.C_SCORE_BUTTONS.size &&
        parsedF.size >= Individual.F_SCORE_BUTTONS.size

    val anacondaUnlocked = individual.size > ANACONDA_SIZE_THRESHOLD
    val cobraUnlocked = individual.size > COBRA_SIZE_THRESHOLD
    val husbandUnlocked = individual.strikeCount > HUSBAND_STRIKE_THRESHOLD

    val hasDoubleLink = doubleStrikes.any { ds ->
        ds.strikerAId == individual.id || ds.strikerBId == individual.id
    }
    val hasSwapLink = swapStrikes.any { sw ->
        sw.personAId == individual.id || sw.personBId == individual.id
    }

    val connectedPeers = buildSet {
        graphLinks.forEach { link ->
            when (individual.id) {
                link.strikerId -> add(link.receiverId)
                link.receiverId -> add(link.strikerId)
            }
        }
        doubleStrikes.forEach { ds ->
            when (individual.id) {
                ds.strikerAId -> add(ds.strikerBId)
                ds.strikerBId -> add(ds.strikerAId)
            }
        }
        swapStrikes.forEach { sw ->
            when (individual.id) {
                sw.personAId -> add(sw.personBId)
                sw.personBId -> add(sw.personAId)
            }
        }
        remove(individual.id)
    }
    val networkHubUnlocked = connectedPeers.size >= NETWORK_HUB_PEERS_THRESHOLD

    val liveEvents = strikeEvents
        .filter {
            it.individualId == individual.id &&
                it.count > 0 &&
                !IndividualRepository.isHistoricalStrikeType(it.strikeType)
        }
        .sortedBy { it.timestamp }

    val maxInstantCount = maxTripleAtSameMomentCount(liveEvents).coerceAtMost(3)
    val instantTripleUnlocked = maxInstantCount >= 3
    val max24hCount = maxOf(
        maxInstantCount,
        maxCountInRollingWindow(liveEvents, LAZY_TRIPLE_WINDOW_MILLIS)
    ).coerceAtMost(3)
    val lazyTripleUnlocked = instantTripleUnlocked || max24hCount >= 3

    return listOf(
        StrikerDossierBackgroundProgress(
            background = StrikerDossierBackground.COMPLETE_LEGEND,
            unlocked = allRatingsUnlocked,
            current = totalCompletedRatings,
            target = totalTargetRatings.coerceAtLeast(1)
        ),
        StrikerDossierBackgroundProgress(
            background = StrikerDossierBackground.PREGNANT_MAKER,
            unlocked = allFUnlocked,
            current = parsedF.size,
            target = Individual.F_SCORE_BUTTONS.size.coerceAtLeast(1)
        ),
        StrikerDossierBackgroundProgress(
            background = StrikerDossierBackground.ANACONDA,
            unlocked = anacondaUnlocked,
            current = individual.size.toInt().coerceAtLeast(0),
            target = ANACONDA_SIZE_THRESHOLD.toInt() + 1
        ),
        StrikerDossierBackgroundProgress(
            background = StrikerDossierBackground.HUSBAND,
            unlocked = husbandUnlocked,
            current = individual.strikeCount.coerceAtLeast(0),
            target = HUSBAND_STRIKE_THRESHOLD + 1
        ),
        StrikerDossierBackgroundProgress(
            background = StrikerDossierBackground.COBRA,
            unlocked = cobraUnlocked,
            current = individual.size.toInt().coerceAtLeast(0),
            target = COBRA_SIZE_THRESHOLD.toInt() + 1
        ),
        StrikerDossierBackgroundProgress(
            background = StrikerDossierBackground.NETWORK_HUB,
            unlocked = networkHubUnlocked,
            current = connectedPeers.size,
            target = NETWORK_HUB_PEERS_THRESHOLD
        ),
        StrikerDossierBackgroundProgress(
            background = StrikerDossierBackground.SWAP_PARTNER,
            unlocked = hasSwapLink,
            current = if (hasSwapLink) 1 else 0,
            target = 1
        ),
        StrikerDossierBackgroundProgress(
            background = StrikerDossierBackground.COLLABORATOR,
            unlocked = hasDoubleLink,
            current = if (hasDoubleLink) 1 else 0,
            target = 1
        ),
        StrikerDossierBackgroundProgress(
            background = StrikerDossierBackground.TRIPLE_STRIKER,
            unlocked = instantTripleUnlocked,
            current = maxInstantCount,
            target = 3
        ),
        StrikerDossierBackgroundProgress(
            background = StrikerDossierBackground.LAZY_TRIPLE_STRIKER,
            unlocked = lazyTripleUnlocked,
            current = max24hCount,
            target = 3
        )
    ).sortedByDescending { it.background.prestige }
}

private fun maxTripleAtSameMomentCount(sortedLiveEvents: List<StrikeEvent>): Int {
    if (sortedLiveEvents.isEmpty()) return 0
    var maxCount = sortedLiveEvents.maxOf { it.count.coerceAtLeast(1) }

    // Same exact (date, time) string
    val byExactDateTime = sortedLiveEvents
        .filter { it.date.isNotBlank() && it.time.isNotBlank() }
        .groupBy { "${it.date.trim()}|${it.time.trim()}" }
    byExactDateTime.values.forEach { group ->
        val groupSum = group.sumOf { it.count.coerceAtLeast(1) }
        if (groupSum > maxCount) maxCount = groupSum
    }

    // Normalized batch rows stored as timestamp, timestamp+1, timestamp+2 (within 2s burst)
    val burstMax = maxCountInRollingWindow(sortedLiveEvents, INSTANT_TRIPLE_WINDOW_MILLIS)
    return maxOf(maxCount, burstMax)
}

private fun maxCountInRollingWindow(sortedLiveEvents: List<StrikeEvent>, windowMillis: Long): Int {
    if (sortedLiveEvents.isEmpty()) return 0
    var left = 0
    var runningCount = 0
    var best = 0
    for (right in sortedLiveEvents.indices) {
        runningCount += sortedLiveEvents[right].count.coerceAtLeast(1)
        val rightTs = sortedLiveEvents[right].timestamp
        while (left < right && (rightTs - sortedLiveEvents[left].timestamp) > windowMillis) {
            runningCount -= sortedLiveEvents[left].count.coerceAtLeast(1)
            left++
        }
        if (runningCount > best) best = runningCount
    }
    return best
}
