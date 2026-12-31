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
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.flame.ActiveShieldType
import com.example.data.flame.FlameManager
import com.example.data.profile.SkipKeyType
import com.example.ui.theme.DayCyan
import com.example.ui.theme.DayEmerald
import com.example.ui.theme.DayOrange
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper

private sealed interface ShieldGridEntry {
    val id: String

    data object Luxury7Day : ShieldGridEntry {
        override val id: String = "shield_7day"
    }

    data class Manual(
        override val id: String,
        val title: String,
        val rarity: String,
        val count: Int,
        val isCurrentlyActive: Boolean,
        val accentColor: Color,
        val icon: ImageVector,
        val cardTag: String,
        val activateBtnTag: String,
        val onActivate: () -> Unit,
        val onLongPress1s: () -> Unit
    ) : ShieldGridEntry
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun ShieldsSubPage(
    viewModel: IndividualViewModel,
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    shieldActuallyActive: Boolean,
    activeShieldType: ActiveShieldType,
    remainingMillis: Long,
    shields24h: Int,
    shields48h: Int,
    shields72h: Int,
    sevenDayAutoTriggers: Int,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onShowTooltip: (InventoryTooltipSpec) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    val shieldEntries: List<ShieldGridEntry> = remember(
        currentLang,
        isDarkTheme,
        isHapticEnabled,
        shieldActuallyActive,
        activeShieldType,
        shields24h,
        shields48h,
        shields72h
    ) {
        listOf(
            ShieldGridEntry.Luxury7Day,
            ShieldGridEntry.Manual(
                id = "shield_24h",
                title = locText(currentLang, "درع الـ 24 ساعة", "Bouclier 24h", "24h Protective Shield"),
                rarity = locText(currentLang, "شائع • يدوي", "COMMUN • MANUEL", "COMMON • MANUAL"),
                count = shields24h,
                isCurrentlyActive = shieldActuallyActive && activeShieldType == ActiveShieldType.SHIELD_24H,
                accentColor = if (isDarkTheme) NeonCyan else DayCyan,
                icon = Icons.Default.Shield,
                cardTag = "inv_shield_24h",
                activateBtnTag = "inv_activate_shield_24h",
                onActivate = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    viewModel.activate1DayShield()
                },
                onLongPress1s = { onShowTooltip(InventoryTooltipFactory.for24hShield(currentLang)) }
            ),
            ShieldGridEntry.Manual(
                id = "shield_48h",
                title = locText(currentLang, "درع الـ 48 ساعة", "Bouclier 48h", "48h Protective Shield"),
                rarity = locText(currentLang, "غير شائع • يدوي", "PEU COMMUN • MANUEL", "UNCOMMON • MANUAL"),
                count = shields48h,
                isCurrentlyActive = shieldActuallyActive && activeShieldType == ActiveShieldType.SHIELD_48H,
                accentColor = if (isDarkTheme) NeonEmerald else DayEmerald,
                icon = Icons.Default.Shield,
                cardTag = "inv_shield_48h",
                activateBtnTag = "inv_activate_shield_48h",
                onActivate = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    viewModel.activate48hShield()
                },
                onLongPress1s = { onShowTooltip(InventoryTooltipFactory.for48hShield(currentLang)) }
            ),
            ShieldGridEntry.Manual(
                id = "shield_72h",
                title = locText(currentLang, "درع الـ 72 ساعة", "Bouclier 72h", "72h Protective Shield"),
                rarity = locText(currentLang, "نادر • يدوي", "RARE • MANUEL", "RARE • MANUAL"),
                count = shields72h,
                isCurrentlyActive = shieldActuallyActive && activeShieldType == ActiveShieldType.SHIELD_72H,
                accentColor = if (isDarkTheme) NeonAmber else DayOrange,
                icon = Icons.Default.VerifiedUser,
                cardTag = "inv_shield_72h",
                activateBtnTag = "inv_activate_shield_72h",
                onActivate = {
                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    viewModel.activateManualShield()
                },
                onLongPress1s = { onShowTooltip(InventoryTooltipFactory.for72hShield(currentLang)) }
            )
        )
    }

    val scaffoldPadding = LocalScaffoldContentPadding.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .testTag("inv_subpage_shields"),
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
                title = locText(currentLang, "الدروع", "Boucliers", "Shields"),
                subtitle = if (shieldActuallyActive) {
                    val label = if (currentLang == "ar") activeShieldType.labelAr else activeShieldType.labelEn
                    locText(
                        currentLang,
                        "نشط: $label (${FlameManager.formatRemaining(remainingMillis)})",
                        "Actif : $label (${FlameManager.formatRemaining(remainingMillis)})",
                        "Active: $label (${FlameManager.formatRemaining(remainingMillis)})"
                    )
                } else {
                    locText(
                        currentLang,
                        "جميع الدروع والكميات المتوفرة",
                        "Tous les boucliers et quantités",
                        "All shields & available quantities"
                    )
                },
                accentColor = if (isDarkTheme) NeonEmerald else DayEmerald,
                icon = Icons.Default.Shield,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                isHapticEnabled = isHapticEnabled,
                onBack = onBack,
                onOpenGuide = onOpenGuide
            )
        }

        items(
            items = shieldEntries.chunked(2),
            key = { row -> row.joinToString("_") { it.id } }
        ) { rowEntries ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowEntries.forEach { entry ->
                    when (entry) {
                        ShieldGridEntry.Luxury7Day -> {
                            val is7dActive = shieldActuallyActive && activeShieldType == ActiveShieldType.SHIELD_7D_AUTO
                            Luxury7DayAutoShieldCard(
                                currentLang = currentLang,
                                isActiveNow = is7dActive,
                                remainingText = if (is7dActive) FlameManager.formatRemaining(remainingMillis) else null,
                                totalTriggeredCount = sevenDayAutoTriggers,
                                onLongPress1s = { onShowTooltip(InventoryTooltipFactory.for7DayAutoShield(currentLang)) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }

                        is ShieldGridEntry.Manual -> {
                            InventoryShieldCard(
                                title = entry.title,
                                rarity = entry.rarity,
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                count = entry.count,
                                isCurrentlyActive = entry.isCurrentlyActive,
                                accentColor = entry.accentColor,
                                icon = entry.icon,
                                onActivate = entry.onActivate,
                                onLongPress1s = entry.onLongPress1s,
                                cardTag = entry.cardTag,
                                activateBtnTag = entry.activateBtnTag,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
                if (rowEntries.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
fun KeysSubPage(
    currentLang: String,
    isDarkTheme: Boolean,
    isHapticEnabled: Boolean,
    woodenKeys: Int,
    bronzeKeys: Int,
    silverKeys: Int,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onShowTooltip: (InventoryTooltipSpec) -> Unit
) {
    val ownedKeys = remember(woodenKeys, bronzeKeys, silverKeys) {
        buildList {
            if (woodenKeys > 0) add(SkipKeyType.WOODEN to woodenKeys)
            if (bronzeKeys > 0) add(SkipKeyType.BRONZE to bronzeKeys)
            if (silverKeys > 0) add(SkipKeyType.SILVER to silverKeys)
        }
    }
    val totalKeys = woodenKeys + bronzeKeys + silverKeys
    val scaffoldPadding = LocalScaffoldContentPadding.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .testTag("inv_subpage_keys"),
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
                title = locText(currentLang, "المفاتيح", "Clés", "Keys"),
                subtitle = locText(
                    currentLang,
                    "المفاتيح المتوفرة لديك: $totalKeys",
                    "Clés possédées : $totalKeys",
                    "Owned Keys: $totalKeys"
                ),
                accentColor = if (isDarkTheme) NeonAmber else DayOrange,
                icon = Icons.Default.VpnKey,
                currentLang = currentLang,
                isDarkTheme = isDarkTheme,
                isHapticEnabled = isHapticEnabled,
                onBack = onBack,
                onOpenGuide = onOpenGuide
            )
        }

        if (ownedKeys.isEmpty()) {
            item {
                EmptyInventoryCategoryCard(
                    icon = Icons.Default.VpnKey,
                    title = locText(
                        currentLang,
                        "لا توجد مفاتيح في مخزونك حالياً",
                        "Aucune clé dans votre inventaire",
                        "No Keys in Your Inventory Yet"
                    ),
                    subtitle = locText(
                        currentLang,
                        "احصد مفاتيح التجاوز من محطات خارطة الطريق لتظهر هنا.",
                        "Gagnez des clés via les stations de la Feuille de route pour les voir ici.",
                        "Earn Skip-Keys from Roadmap stations to see them listed here."
                    ),
                    accentColor = if (isDarkTheme) NeonAmber else DayOrange,
                    isDarkTheme = isDarkTheme,
                    testTag = "inv_keys_empty_state"
                )
            }
        } else {
            items(
                items = ownedKeys.chunked(2),
                key = { row -> row.joinToString("_") { it.first.id } }
            ) { rowKeys ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowKeys.forEach { (type, count) ->
                        val (rarity, usesLabel, accent, tag) = when (type) {
                            SkipKeyType.WOODEN -> Quad(
                                locText(currentLang, "شائع", "COMMUN", "COMMON"),
                                locText(currentLang, "استخدام واحد لكل مفتاح", "1 Utilisation / clé", "1 Use per key"),
                                if (isDarkTheme) Color(0xFFD97706) else Color(0xFFB45309),
                                "inv_key_wooden"
                            )
                            SkipKeyType.BRONZE -> Quad(
                                locText(currentLang, "غير شائع", "PEU COMMUN", "UNCOMMON"),
                                locText(currentLang, "استخدامان لكل مفتاح", "2 Utilisations / clé", "2 Uses per key"),
                                if (isDarkTheme) Color(0xFFF59E0B) else DayOrange,
                                "inv_key_bronze"
                            )
                            SkipKeyType.SILVER -> Quad(
                                locText(currentLang, "نادر", "RARE", "RARE"),
                                locText(currentLang, "3 استخدامات لكل مفتاح", "3 Utilisations / clé", "3 Uses per key"),
                                if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFF475569),
                                "inv_key_silver"
                            )
                        }

                        InventoryKeyCard(
                            title = type.getLocalizedName(currentLang),
                            rarity = rarity,
                            usesLabel = usesLabel,
                            count = count,
                            accentColor = accent,
                            isDarkTheme = isDarkTheme,
                            onLongPress1s = { onShowTooltip(InventoryTooltipFactory.forSkipKey(type, currentLang)) },
                            testTag = tag,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    if (rowKeys.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}
