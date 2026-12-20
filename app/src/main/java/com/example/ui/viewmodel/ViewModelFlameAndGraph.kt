package com.example.ui.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.data.flame.FlameManager
import com.example.data.graph.KnowledgeGraphManager
import com.example.data.graph.SourceGProfile
import com.example.data.model.Individual
import com.example.data.profile.ProfileManager
import java.util.Locale
import kotlinx.coroutines.launch

internal fun IndividualViewModel.deflameImpl(points: Double = 3.0) {
    if (!isCloudMutationAllowed()) return
    if (FlameManager.flameScore.value <= 0.0) {
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "نقاط الشعلة وصلت بالفعل إلى 0.0"
                "fr" -> "Le score de flamme est déjà à 0.0"
                else -> "Flame score is already at 0.0"
            }
            emitMessage(msg)
        }
        return
    }
    val pulseBonus = if (ProfileManager.pulseElixirUsesLeft.value > 0) 5.0 else 0.0
    val effectivePoints = (points + pulseBonus).coerceAtLeast(0.1)
    val newScore = FlameManager.deflame(getApplication(), points)
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val formatted = if (effectivePoints % 1.0 == 0.0) {
            "${effectivePoints.toInt()}"
        } else {
            String.format(Locale.US, "%.1f", effectivePoints)
        }
        val msg = when (currentLanguage.value) {
            "ar" -> "تم خفض الشعلة (-$formatted): ${String.format(Locale.US, "%.1f", newScore)}"
            "fr" -> "Déflamme (-$formatted pts) : ${String.format(Locale.US, "%.1f", newScore)}"
            else -> "Deflame (-$formatted pts): ${String.format(Locale.US, "%.1f", newScore)}"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.setGirlDeductionPointsImpl(points: Double) {
    if (!isCloudMutationAllowed()) return
    val saved = FlameManager.setGirlDeductionPoints(getApplication(), points)
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val formatted = if (saved % 1.0 == 0.0) "${saved.toInt()}" else String.format(Locale.US, "%.1f", saved)
        val msg = when (currentLanguage.value) {
            "ar" -> "تم تحديث خصم Girl إلى (-$formatted) للضغطة القادمة"
            "fr" -> "Déduction Girl mise à jour (-$formatted pts) pour le prochain appui"
            else -> "Girl deduction updated (-$formatted pts) for next tap"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.girlImpl(points: Double? = null) {
    if (!isCloudMutationAllowed()) return
    if (FlameManager.flameScore.value <= 0.0) {
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "نقاط الشعلة وصلت بالفعل إلى 0.0"
                "fr" -> "Le score de flamme est déjà à 0.0"
                else -> "Flame score is already at 0.0"
            }
            emitMessage(msg)
        }
        return
    }
    val resolvedPoints = (points ?: FlameManager.girlDeductionPoints.value).coerceAtLeast(0.1)
    val newScore = FlameManager.girl(getApplication(), resolvedPoints)
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val formatted = if (resolvedPoints % 1.0 == 0.0) {
            "${resolvedPoints.toInt()}"
        } else {
            String.format(Locale.US, "%.1f", resolvedPoints)
        }
        val msg = when (currentLanguage.value) {
            "ar" -> "تبريد Girl (-$formatted): ${String.format(Locale.US, "%.1f", newScore)}"
            "fr" -> "Action Girl (-$formatted pts) : ${String.format(Locale.US, "%.1f", newScore)}"
            else -> "Girl cooldown (-$formatted pts): ${String.format(Locale.US, "%.1f", newScore)}"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.updateSourceGProfileImpl(profile: SourceGProfile) {
    if (!isCloudMutationAllowed()) return
    val saved = KnowledgeGraphManager.updateSourceG(getApplication(), profile)
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val label = saved.displayName(currentLanguage.value == "ar")
        val msg = when (currentLanguage.value) {
            "ar" -> "تم حفظ معلومات $label"
            "fr" -> "Informations de $label enregistrées"
            else -> "Saved $label info"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.addKnowledgeGraphLinkImpl(
    striker: Individual,
    receiver: Individual,
    label: String = "",
    strikeWeight: Int = 1
): Boolean {
    if (!isCloudMutationAllowed()) return false
    if (!KnowledgeGraphManager.canLinkIndividuals(striker, receiver)) {
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "اختر شخصين مختلفين لإنشاء الرابط"
                "fr" -> "Sélectionnez deux personnes distinctes pour créer un lien"
                else -> "Select two distinct individuals to create a link"
            }
            emitMessage(msg)
        }
        return false
    }
    val link = KnowledgeGraphManager.addOrUpdateLink(
        context = getApplication(),
        striker = striker,
        receiver = receiver,
        label = label,
        strikeWeight = strikeWeight
    ) ?: return false
    scheduleSubsystemsCloudSync()
    val sameCat = KnowledgeGraphManager.isSameCategory(striker.type, receiver.type)
    viewModelScope.launch {
        val msg = if (sameCat) {
            when (currentLanguage.value) {
                "ar" -> "تم ربط ${striker.fullName} ↔ ${receiver.fullName} (${striker.type}) ×${link.strikeWeight}"
                "fr" -> "${striker.fullName} ↔ ${receiver.fullName} (${striker.type}) ×${link.strikeWeight}"
                else -> "Linked ${striker.fullName} ↔ ${receiver.fullName} (${striker.type}) ×${link.strikeWeight}"
            }
        } else {
            when (currentLanguage.value) {
                "ar" -> "تم ربط ${striker.fullName} ← ${receiver.fullName} (×${link.strikeWeight})"
                "fr" -> "${striker.fullName} lié à ${receiver.fullName} (×${link.strikeWeight})"
                else -> "Linked ${striker.fullName} → ${receiver.fullName} (×${link.strikeWeight})"
            }
        }
        emitMessage(msg)
    }
    return true
}

internal fun IndividualViewModel.removeKnowledgeGraphLinkImpl(linkId: String) {
    if (!isCloudMutationAllowed()) return
    KnowledgeGraphManager.removeLink(getApplication(), linkId)
    scheduleSubsystemsCloudSync()
}

internal fun IndividualViewModel.addKnowledgeGraphDoubleStrikeImpl(
    strikerA: Individual,
    strikerB: Individual,
    targetG: Individual? = null,
    label: String = "",
    strikeCount: Int = 1
): Boolean {
    if (!isCloudMutationAllowed()) return false
    if (strikerA.id == strikerB.id) {
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "اختر شخصين مختلفين لتسجيل الضربة المزدوجة"
                "fr" -> "Sélectionnez deux personnes distinctes pour la double frappe"
                else -> "Select two distinct strikers for a Double Strike"
            }
            emitMessage(msg)
        }
        return false
    }
    if (targetG != null && !KnowledgeGraphManager.isReceiverCategoryG(targetG.type)) {
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "الهدف المستلم للضربة المزدوجة يجب أن يكون من فئة G أو G المصدر"
                "fr" -> "La cible doit être de catégorie G ou G Source"
                else -> "Double Strike target must be category G or Source G"
            }
            emitMessage(msg)
        }
        return false
    }
    if (targetG != null && (targetG.id == strikerA.id || targetG.id == strikerB.id)) {
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "اختر مستقبلاً من فئة G مختلفاً عن الضاربين"
                "fr" -> "Choisissez une cible G distincte des deux frappeurs"
                else -> "Select a G receiver distinct from the two strikers"
            }
            emitMessage(msg)
        }
        return false
    }
    val created = KnowledgeGraphManager.addOrUpdateDoubleStrike(
        context = getApplication(),
        strikerA = strikerA,
        strikerB = strikerB,
        targetG = targetG,
        label = label,
        strikeCount = strikeCount
    ) ?: return false
    scheduleSubsystemsCloudSync()
    val targetName = targetG?.fullName
        ?: KnowledgeGraphManager.state.value.sourceG.displayName(currentLanguage.value == "ar")
    viewModelScope.launch {
        val msg = when (currentLanguage.value) {
            "ar" -> "ضربة مزدوجة: ${strikerA.fullName} ⚡ ${strikerB.fullName} ← $targetName (×${created.strikeCount})"
            "fr" -> "Double frappe : ${strikerA.fullName} ⚡ ${strikerB.fullName} → $targetName (×${created.strikeCount})"
            else -> "Double Strike: ${strikerA.fullName} ⚡ ${strikerB.fullName} → $targetName (×${created.strikeCount})"
        }
        emitMessage(msg)
    }
    return true
}

internal fun IndividualViewModel.removeKnowledgeGraphDoubleStrikeImpl(doubleStrikeId: String) {
    if (!isCloudMutationAllowed()) return
    KnowledgeGraphManager.removeDoubleStrike(getApplication(), doubleStrikeId)
    scheduleSubsystemsCloudSync()
}

internal fun IndividualViewModel.addKnowledgeGraphSwapStrikeImpl(
    personA: Individual,
    personB: Individual,
    label: String = "",
    strikeCount: Int = 1
): Boolean {
    if (!isCloudMutationAllowed()) return false
    if (personA.id == personB.id) {
        viewModelScope.launch {
            val msg = when (currentLanguage.value) {
                "ar" -> "اختر شخصين مختلفين لتسجيل الضربتين المتبادلتين"
                "fr" -> "Sélectionnez deux personnes distinctes pour un échange"
                else -> "Select two distinct individuals for a mutual Swap"
            }
            emitMessage(msg)
        }
        return false
    }
    val created = KnowledgeGraphManager.addOrUpdateSwapStrike(
        context = getApplication(),
        personA = personA,
        personB = personB,
        label = label,
        strikeCount = strikeCount
    ) ?: return false
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val msg = when (currentLanguage.value) {
            "ar" -> "ضربتان متبادلتان: ${personA.fullName} ⇄ ${personB.fullName} (×${created.strikeCount})"
            "fr" -> "Échange : ${personA.fullName} ⇄ ${personB.fullName} (×${created.strikeCount})"
            else -> "Mutual Swap: ${personA.fullName} ⇄ ${personB.fullName} (×${created.strikeCount})"
        }
        emitMessage(msg)
    }
    return true
}

internal fun IndividualViewModel.removeKnowledgeGraphSwapStrikeImpl(swapStrikeId: String) {
    if (!isCloudMutationAllowed()) return
    KnowledgeGraphManager.removeSwapStrike(getApplication(), swapStrikeId)
    scheduleSubsystemsCloudSync()
}

internal fun IndividualViewModel.saveKnowledgeGraphNodePositionImpl(nodeKey: String, x: Float, y: Float) {
    if (!isCloudMutationAllowed(emitBlockedMessage = false)) return
    KnowledgeGraphManager.saveNodePosition(getApplication(), nodeKey, x, y)
}

internal fun IndividualViewModel.setFlameScoreImpl(score: Double) {
    if (FlameManager.isSimulating.value) {
        FlameManager.previewSimulatedScore(getApplication(), score)
        return
    }
    if (!isCloudMutationAllowed()) return
    val label = if (currentLanguage.value == "ar") "محاكي النقاط التفاعلي" else "Interactive Score Simulator"
    FlameManager.setScore(getApplication(), score, "SIMULATION", label)
    scheduleSubsystemsCloudSync()
}

internal fun IndividualViewModel.clearFlameLogsImpl() {
    if (!isCloudMutationAllowed()) return
    FlameManager.clearLogs(getApplication())
    scheduleSubsystemsCloudSync()
}
