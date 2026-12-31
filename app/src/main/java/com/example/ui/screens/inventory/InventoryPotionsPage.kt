package com.example.ui.screens.inventory

import android.view.SoundEffectConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.profile.PotionType
import com.example.data.profile.ProfileManager
import com.example.ui.theme.DayCyan
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.util.HapticHelper

private enum class PotionGridKind {
    PULSE,
    SHADOW,
    GABRIEL,
    CRYO,
    ETERNAL
}

@Composable
fun PotionsSubPage(
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    pulseElixirCount: Int,
    pulseUsesLeft: Int,
    shadowSerumCount: Int,
    isShadowActive: Boolean,
    gabrielDropletCount: Int,
    isGabrielActive: Boolean,
    cryoInfusionCount: Int,
    hasCryoArmed: Boolean,
    eternalRebirthCount: Int,
    hasRebirthImmunity: Boolean,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onShowTooltip: (InventoryTooltipSpec) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    val showPulse = pulseElixirCount > 0 || pulseUsesLeft > 0
    val showShadow = shadowSerumCount > 0 || isShadowActive
    val showGabriel = gabrielDropletCount > 0 || isGabrielActive
    val showCryo = cryoInfusionCount > 0 || hasCryoArmed
    val showEternal = eternalRebirthCount > 0 || hasRebirthImmunity

    val visiblePotions = remember(showPulse, showShadow, showGabriel, showCryo, showEternal) {
        buildList {
            if (showPulse) add(PotionGridKind.PULSE)
            if (showShadow) add(PotionGridKind.SHADOW)
            if (showGabriel) add(PotionGridKind.GABRIEL)
            if (showCryo) add(PotionGridKind.CRYO)
            if (showEternal) add(PotionGridKind.ETERNAL)
        }
    }
    val ownedTotal = pulseElixirCount + shadowSerumCount + gabrielDropletCount + cryoInfusionCount + eternalRebirthCount
    val scaffoldPadding = LocalScaffoldContentPadding.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .testTag("inv_subpage_potions"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 12.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SubPageTopBar(
                title = locText(currentLang, "العقاقير", "Potions", "Potions"),
                subtitle = locText(
                    currentLang,
                    "العقاقير المتوفرة: $ownedTotal",
                    "Potions disponibles : $ownedTotal",
                    "Owned Potions: $ownedTotal"
                ),
                accentColor = if (isDarkTheme) NeonCyan else DayCyan,
                icon = Icons.Default.Science,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                isHapticEnabled = isHapticEnabled,
                onBack = onBack,
                onOpenGuide = onOpenGuide
            )
        }

        if (visiblePotions.isEmpty()) {
            item {
                EmptyInventoryCategoryCard(
                    icon = Icons.Default.Science,
                    title = locText(
                        currentLang,
                        "لا توجد عقاقير في مخزونك حالياً",
                        "Aucune potion dans votre inventaire",
                        "No Potions in Your Inventory Yet"
                    ),
                    subtitle = locText(
                        currentLang,
                        "افتح المحطات في خارطة الطريق لكسب العقاقير والجرعات السيبرانية.",
                        "Débloquez des stations dans la Feuille de route pour gagner des potions.",
                        "Unlock Roadmap stations to earn cybernetic potions and activate them here."
                    ),
                    accentColor = if (isDarkTheme) NeonCyan else DayCyan,
                    isDarkTheme = isDarkTheme,
                    testTag = "inv_potions_empty_state"
                )
            }
        } else {
            items(
                items = visiblePotions.chunked(2),
                key = { row -> row.joinToString("_") { it.name } }
            ) { rowPotions ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowPotions.forEach { kind ->
                        when (kind) {
                            PotionGridKind.PULSE -> InventoryPotionCard(
                                title = PotionType.PULSE_ELIXIR.getLocalizedName(currentLang),
                                subtitle = locText(currentLang, "الفئة الأولى", "Niveau 1", "Tier 1"),
                                rarity = locText(currentLang, "شائع", "COMMON", "COMMON"),
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                count = pulseElixirCount,
                                statusBadge = if (pulseUsesLeft > 0) {
                                    locText(
                                        currentLang,
                                        "نشط ($pulseUsesLeft استخدامات)",
                                        "Actif ($pulseUsesLeft util.)",
                                        "Active ($pulseUsesLeft uses)"
                                    )
                                } else null,
                                accentColor = PotionType.PULSE_ELIXIR.adaptiveColor(isDarkTheme),
                                icon = Icons.Default.Bolt,
                                canActivate = pulseElixirCount > 0,
                                onActivate = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    ProfileManager.usePulseElixir(context)
                                },
                                onLongPress1s = {
                                    onShowTooltip(InventoryTooltipFactory.forPotion(PotionType.PULSE_ELIXIR, currentLang))
                                },
                                cardTag = "inv_potion_pulse",
                                activateBtnTag = "inv_activate_potion_pulse",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            PotionGridKind.SHADOW -> InventoryPotionCard(
                                title = PotionType.SHADOW_GRIP_SERUM.getLocalizedName(currentLang),
                                subtitle = locText(currentLang, "الفئة الثانية", "Niveau 2", "Tier 2"),
                                rarity = locText(currentLang, "غير شائع", "UNCOMMON", "UNCOMMON"),
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                count = shadowSerumCount,
                                statusBadge = if (isShadowActive) {
                                    locText(
                                        currentLang,
                                        "نشط (تبطيء 50%)",
                                        "Actif (-50 %)",
                                        "Active (50% Slow)"
                                    )
                                } else null,
                                accentColor = PotionType.SHADOW_GRIP_SERUM.adaptiveColor(isDarkTheme),
                                icon = Icons.Default.Science,
                                canActivate = shadowSerumCount > 0 && !isShadowActive,
                                onActivate = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    ProfileManager.useShadowSerum(context)
                                },
                                onLongPress1s = {
                                    onShowTooltip(InventoryTooltipFactory.forPotion(PotionType.SHADOW_GRIP_SERUM, currentLang))
                                },
                                cardTag = "inv_potion_shadow",
                                activateBtnTag = "inv_activate_potion_shadow",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            PotionGridKind.GABRIEL -> InventoryPotionCard(
                                title = PotionType.GABRIEL_PURITY_DROPLET.getLocalizedName(currentLang),
                                subtitle = locText(currentLang, "الفئة الثالثة", "Niveau 3", "Tier 3"),
                                rarity = locText(currentLang, "نادر", "RARE", "RARE"),
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                count = gabrielDropletCount,
                                statusBadge = if (isGabrielActive) {
                                    locText(
                                        currentLang,
                                        "نشط تلقائياً (+50%)",
                                        "Actif Auto (+50 %)",
                                        "Auto-Active (+50%)"
                                    )
                                } else null,
                                accentColor = PotionType.GABRIEL_PURITY_DROPLET.adaptiveColor(isDarkTheme),
                                icon = Icons.Default.WaterDrop,
                                canActivate = false,
                                onActivate = {},
                                onLongPress1s = {
                                    onShowTooltip(InventoryTooltipFactory.forPotion(PotionType.GABRIEL_PURITY_DROPLET, currentLang))
                                },
                                cardTag = "inv_potion_gabriel",
                                activateBtnTag = "inv_activate_potion_gabriel",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            PotionGridKind.CRYO -> InventoryPotionCard(
                                title = PotionType.ABSOLUTE_CRYO_INFUSION.getLocalizedName(currentLang),
                                subtitle = locText(currentLang, "الفئة الرابعة", "Niveau 4", "Tier 4"),
                                rarity = locText(currentLang, "ملحمي", "EPIC", "EPIC"),
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                count = cryoInfusionCount,
                                statusBadge = if (hasCryoArmed) {
                                    locText(
                                        currentLang,
                                        "مسلّح (+100)",
                                        "Armé (+100)",
                                        "Armed (+100)"
                                    )
                                } else null,
                                accentColor = PotionType.ABSOLUTE_CRYO_INFUSION.adaptiveColor(isDarkTheme),
                                icon = Icons.Default.AcUnit,
                                canActivate = cryoInfusionCount > 0 && !hasCryoArmed,
                                onActivate = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    ProfileManager.useCryoInfusion(context)
                                },
                                onLongPress1s = {
                                    onShowTooltip(InventoryTooltipFactory.forPotion(PotionType.ABSOLUTE_CRYO_INFUSION, currentLang))
                                },
                                cardTag = "inv_potion_cryo",
                                activateBtnTag = "inv_activate_potion_cryo",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )

                            PotionGridKind.ETERNAL -> EternalResurgenceLegendaryCard(
                                currentLang = currentLang,
                                count = eternalRebirthCount,
                                isActiveImmunity = hasRebirthImmunity,
                                onActivate = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    ProfileManager.useEternalRebirth(context)
                                },
                                onLongPress1s = {
                                    onShowTooltip(InventoryTooltipFactory.forPotion(PotionType.ETERNAL_REBIRTH_ELIXIR, currentLang))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                    if (rowPotions.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}
