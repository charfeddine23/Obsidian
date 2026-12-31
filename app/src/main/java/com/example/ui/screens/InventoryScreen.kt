package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.flame.FlameManager
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.profile.TitleFrameCatalog
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.screens.inventory.AvatarsSubPage
import com.example.ui.screens.inventory.FramesSubPage
import com.example.ui.screens.inventory.InventoryTooltipSheetContent
import com.example.ui.screens.inventory.InventoryTooltipSpec
import com.example.ui.screens.inventory.KeysSubPage
import com.example.ui.screens.inventory.PotionsSubPage
import com.example.ui.screens.inventory.ShieldsSubPage
import com.example.ui.screens.inventory.TitlesSubPage
import com.example.ui.screens.inventory.locText
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import kotlinx.coroutines.delay

enum class InventoryCategory {
    SHIELDS,
    KEYS,
    POTIONS,
    TITLES,
    AVATARS,
    FRAMES
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    viewModel: IndividualViewModel,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()

    // Active sub-category state (`null` = 4-container Hub)
    var activeCategory by remember { mutableStateOf<InventoryCategory?>(null) }

    // Intercept system back button inside any category sub-page to return to Hub
    BackHandler(enabled = activeCategory != null) {
        activeCategory = null
    }

    // Shields State
    val isShieldActive by viewModel.isStreakShieldActive.collectAsStateWithLifecycle()
    val activeShieldExpiresAt by viewModel.activeShieldExpiresAt.collectAsStateWithLifecycle()
    val activeShieldType by viewModel.activeShieldType.collectAsStateWithLifecycle()
    val shields24h by viewModel.available1DayShields.collectAsStateWithLifecycle()
    val shields48h by viewModel.available48hShields.collectAsStateWithLifecycle()
    val shields72h by viewModel.availableManualShields.collectAsStateWithLifecycle()
    val sevenDayAutoTriggers by viewModel.sevenDayAutoShieldCount.collectAsStateWithLifecycle()

    var remainingMillis by remember { mutableLongStateOf(FlameManager.getActiveShieldRemainingMillis()) }
    LaunchedEffect(isShieldActive, activeShieldExpiresAt) {
        if (isShieldActive) {
            while (true) {
                remainingMillis = FlameManager.getActiveShieldRemainingMillis()
                if (activeShieldExpiresAt != null && remainingMillis <= 0L) break
                delay(1000L)
            }
        } else {
            remainingMillis = 0L
        }
    }
    val shieldActuallyActive = isShieldActive && (activeShieldExpiresAt == null || remainingMillis > 0L)

    // Skip Keys State
    val woodenKeys by ProfileManager.woodenKeysCount.collectAsStateWithLifecycle()
    val bronzeKeys by ProfileManager.bronzeKeysCount.collectAsStateWithLifecycle()
    val silverKeys by ProfileManager.silverKeysCount.collectAsStateWithLifecycle()

    // Potions State
    val pulseElixirCount by ProfileManager.pulseElixirCount.collectAsStateWithLifecycle()
    val pulseUsesLeft by ProfileManager.pulseElixirUsesLeft.collectAsStateWithLifecycle()
    val shadowSerumCount by ProfileManager.shadowSerumCount.collectAsStateWithLifecycle()
    val shadowSerumExp by ProfileManager.shadowSerumExpiresAt.collectAsStateWithLifecycle()
    val gabrielDropletCount by ProfileManager.gabrielDropletCount.collectAsStateWithLifecycle()
    val gabrielDropletExp by ProfileManager.gabrielDropletExpiresAt.collectAsStateWithLifecycle()
    val cryoInfusionCount by ProfileManager.cryoInfusionCount.collectAsStateWithLifecycle()
    val hasCryoArmed by ProfileManager.hasCryoBuffArmed.collectAsStateWithLifecycle()
    val eternalRebirthCount by ProfileManager.eternalRebirthCount.collectAsStateWithLifecycle()
    val hasRebirthImmunity by ProfileManager.hasRebirthImmunity.collectAsStateWithLifecycle()

    val isShadowActive = shadowSerumExp != null && System.currentTimeMillis() < (shadowSerumExp ?: 0L)
    val isGabrielActive = gabrielDropletExp != null && System.currentTimeMillis() < (gabrielDropletExp ?: 0L)

    // Titles, Frames & Avatars State
    val unlockedTitleIds by ProfileManager.unlockedTitleIds.collectAsStateWithLifecycle()
    val equippedTitle by ProfileManager.equippedTitle.collectAsStateWithLifecycle()
    val equippedFrameTitle by ProfileManager.equippedFrameTitle.collectAsStateWithLifecycle()
    val specialTitleStrikerNames by ProfileManager.specialTitleStrikerNames.collectAsStateWithLifecycle()
    val unlockedAvatarIds by ProfileManager.unlockedAvatarIds.collectAsStateWithLifecycle()
    val equippedAvatar by ProfileManager.equippedAvatar.collectAsStateWithLifecycle()
    val googlePhotoUrl by ProfileManager.googlePhotoUrl.collectAsStateWithLifecycle()
    val useGoogleAccountPhoto by ProfileManager.useGoogleAccountPhoto.collectAsStateWithLifecycle()

    // 1-Second Long-Press Tooltip Sheet State & Guide Dialog State
    var selectedTooltip by remember { mutableStateOf<InventoryTooltipSpec?>(null) }
    var showLongPressGuideDialog by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val rtlSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

    val navigateToCategory: (InventoryCategory) -> Unit = { category ->
        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
        view.playSoundEffect(SoundEffectConstants.CLICK)
        activeCategory = category
    }

    val palette = rememberEditorialProfilePalette(isDarkTheme)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .clipToBounds()
            .testTag("inventory_screen")
    ) {
        AnimatedContent(
            targetState = activeCategory,
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
            transitionSpec = {
                val forward = targetState != null && initialState == null
                val dir = (if (forward) 1 else -1) * rtlSign
                val enter = fadeIn(
                    animationSpec = tween(durationMillis = 155, delayMillis = 65, easing = FastOutSlowInEasing)
                ) + slideInHorizontally(
                    animationSpec = tween(durationMillis = 170, delayMillis = 65, easing = FastOutSlowInEasing)
                ) { fullWidth -> dir * (fullWidth / 14) }
                val exit = fadeOut(
                    animationSpec = tween(durationMillis = 65, easing = FastOutLinearInEasing)
                ) + slideOutHorizontally(
                    animationSpec = tween(durationMillis = 70, easing = FastOutLinearInEasing)
                ) { fullWidth -> -dir * (fullWidth / 18) }
                enter.togetherWith(exit).using(SizeTransform(clip = true))
            },
            label = "inventory_category_transition"
        ) { category ->
            when (category) {
                null -> {
                    val isGooglePhotoActive = useGoogleAccountPhoto && !googlePhotoUrl.isNullOrBlank()
                    val activeAvatarName = if (isGooglePhotoActive) {
                        locText(currentLang, "صورة حساب Google", "Photo Google", "Google Photo")
                    } else {
                        equippedAvatar.getLocalizedName(currentLang)
                    }
                    val activeFrameLabel = if (equippedFrameTitle.id == 0) {
                        locText(currentLang, "معطّل", "Désactivé", "Disabled")
                    } else {
                        TitleFrameCatalog.frameForTitle(equippedFrameTitle).getLocalizedFrameName(currentLang)
                    }
                    InventoryHubContent(
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        shieldActuallyActive = shieldActuallyActive,
                        shieldRemainingMillis = remainingMillis,
                        totalManualShields = shields24h + shields48h + shields72h,
                        totalKeys = woodenKeys + bronzeKeys + silverKeys,
                        totalPotions = pulseElixirCount + shadowSerumCount + gabrielDropletCount + cryoInfusionCount + eternalRebirthCount,
                        unlockedTitlesCount = unlockedTitleIds.size,
                        totalTitlesCount = ProfileMasterInventory.MASTER_TITLES.size + 1 + ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES.size,
                        equippedTitleName = equippedTitle.getLocalizedTitle(currentLang),
                        equippedFrameTitle = equippedFrameTitle,
                        activeFrameName = activeFrameLabel,
                        unlockedAvatarsCount = unlockedAvatarIds.size,
                        totalAvatarsCount = ProfileMasterInventory.MASTER_AVATARS.size,
                        equippedAvatar = equippedAvatar,
                        equippedAvatarName = activeAvatarName,
                        equippedAvatarIconName = equippedAvatar.badgeIconName,
                        googlePhotoUrl = googlePhotoUrl,
                        useGoogleAccountPhoto = useGoogleAccountPhoto,
                        onSelectCategory = navigateToCategory,
                        onShowTooltip = { selectedTooltip = it }
                    )
                }

                InventoryCategory.SHIELDS -> {
                    ShieldsSubPage(
                        viewModel = viewModel,
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        isHapticEnabled = isHapticEnabled,
                        shieldActuallyActive = shieldActuallyActive,
                        activeShieldType = activeShieldType,
                        remainingMillis = remainingMillis,
                        shields24h = shields24h,
                        shields48h = shields48h,
                        shields72h = shields72h,
                        sevenDayAutoTriggers = sevenDayAutoTriggers,
                        onBack = { activeCategory = null },
                        onOpenGuide = { showLongPressGuideDialog = true },
                        onShowTooltip = { selectedTooltip = it }
                    )
                }

                InventoryCategory.KEYS -> {
                    KeysSubPage(
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        isHapticEnabled = isHapticEnabled,
                        woodenKeys = woodenKeys,
                        bronzeKeys = bronzeKeys,
                        silverKeys = silverKeys,
                        onBack = { activeCategory = null },
                        onOpenGuide = { showLongPressGuideDialog = true },
                        onShowTooltip = { selectedTooltip = it }
                    )
                }

                InventoryCategory.POTIONS -> {
                    PotionsSubPage(
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        isHapticEnabled = isHapticEnabled,
                        pulseElixirCount = pulseElixirCount,
                        pulseUsesLeft = pulseUsesLeft,
                        shadowSerumCount = shadowSerumCount,
                        isShadowActive = isShadowActive,
                        gabrielDropletCount = gabrielDropletCount,
                        isGabrielActive = isGabrielActive,
                        cryoInfusionCount = cryoInfusionCount,
                        hasCryoArmed = hasCryoArmed,
                        eternalRebirthCount = eternalRebirthCount,
                        hasRebirthImmunity = hasRebirthImmunity,
                        onBack = { activeCategory = null },
                        onOpenGuide = { showLongPressGuideDialog = true },
                        onShowTooltip = { selectedTooltip = it }
                    )
                }

                InventoryCategory.TITLES -> {
                    TitlesSubPage(
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        isHapticEnabled = isHapticEnabled,
                        unlockedTitleIds = unlockedTitleIds,
                        equippedTitle = equippedTitle,
                        specialTitleStrikerNames = specialTitleStrikerNames,
                        onBack = { activeCategory = null },
                        onOpenGuide = { showLongPressGuideDialog = true },
                        onShowTooltip = { selectedTooltip = it }
                    )
                }

                InventoryCategory.AVATARS -> {
                    AvatarsSubPage(
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        isHapticEnabled = isHapticEnabled,
                        unlockedAvatarIds = unlockedAvatarIds,
                        equippedAvatar = equippedAvatar,
                        googlePhotoUrl = googlePhotoUrl,
                        useGoogleAccountPhoto = useGoogleAccountPhoto,
                        onBack = { activeCategory = null },
                        onOpenGuide = { showLongPressGuideDialog = true },
                        onShowTooltip = { selectedTooltip = it }
                    )
                }

                InventoryCategory.FRAMES -> {
                    FramesSubPage(
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        isHapticEnabled = isHapticEnabled,
                        unlockedTitleIds = unlockedTitleIds,
                        equippedFrameTitle = equippedFrameTitle,
                        equippedAvatar = equippedAvatar,
                        googlePhotoUrl = googlePhotoUrl,
                        useGoogleAccountPhoto = useGoogleAccountPhoto,
                        onBack = { activeCategory = null },
                        onOpenGuide = { showLongPressGuideDialog = true },
                        onShowTooltip = { selectedTooltip = it }
                    )
                }
            }
        }
    }

    // 1-Second Long-Press Editorial Detail ModalBottomSheet
    selectedTooltip?.let { spec ->
        ModalBottomSheet(
            onDismissRequest = { selectedTooltip = null },
            sheetState = sheetState,
            containerColor = palette.cardBackground,
            scrimColor = if (isDarkTheme) Color(0x99050708) else Color(0x52181A1C),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = null
        ) {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240)),
                exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.95f)
            ) {
                InventoryTooltipSheetContent(
                    spec = spec,
                    currentLang = currentLang,
                    isDarkTheme = isDarkTheme,
                    onClose = { selectedTooltip = null },
                    onClaimLockedTitle = { lockedTitleId ->
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                        viewModel.claimPastTitle(lockedTitleId)
                        selectedTooltip = null
                    }
                )
            }
        }
    }

    // Guiding Tooltip Hint Dialog (1 second)
    if (showLongPressGuideDialog) {
        LuxuryGlassConfirmDialog(
            title = locText(currentLang, "دليل الاستخدام", "Guide d'utilisation", "Usage Guide"),
            message = locText(
                currentLang,
                "اضغط لمدة ثانية واحدة متواصلة على أي عنصر لمعرفة الشرح وكيفية الحصول عليه.",
                "Maintenez la pression pendant 1 seconde sur n'importe quel élément pour afficher son explication et comment l'obtenir.",
                "Press and hold any item for 1 second to view its explanation and how to obtain it."
            ),
            confirmLabel = locText(currentLang, "حسناً", "Compris", "Got It"),
            icon = Icons.Default.TouchApp,
            accentColor = palette.inkPrimary,
            isDestructive = false,
            isDarkTheme = isDarkTheme,
            useDialogWindow = false,
            confirmTestTag = "inventory_guide_ok_btn",
            onConfirm = { showLongPressGuideDialog = false },
            onDismiss = { showLongPressGuideDialog = false }
        )
    }
}
