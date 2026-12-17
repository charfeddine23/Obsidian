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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.flame.FlameManager
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.profile.TitleFrameCatalog
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.components.TitleAvatarFrame
import com.example.ui.components.getAvatarVector
import com.example.ui.screens.inventory.AvatarsSubPage
import com.example.ui.screens.inventory.FramesSubPage
import com.example.ui.screens.inventory.InventoryCategoryTile
import com.example.ui.screens.inventory.InventoryTooltipSheetContent
import com.example.ui.screens.inventory.InventoryTooltipSpec
import com.example.ui.screens.inventory.KeysSubPage
import com.example.ui.screens.inventory.PotionsSubPage
import com.example.ui.screens.inventory.ShieldsSubPage
import com.example.ui.screens.inventory.TitlesSubPage
import com.example.ui.screens.inventory.locText
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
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

@Composable
private fun InventoryHubContent(
    currentLang: String,
    isDarkTheme: Boolean,
    shieldActuallyActive: Boolean,
    shieldRemainingMillis: Long,
    totalManualShields: Int,
    totalKeys: Int,
    totalPotions: Int,
    unlockedTitlesCount: Int,
    totalTitlesCount: Int,
    equippedTitleName: String,
    equippedFrameTitle: com.example.data.profile.TitleItem,
    activeFrameName: String,
    unlockedAvatarsCount: Int,
    totalAvatarsCount: Int,
    equippedAvatar: com.example.data.profile.AvatarItem,
    equippedAvatarName: String,
    equippedAvatarIconName: String,
    googlePhotoUrl: String?,
    useGoogleAccountPhoto: Boolean,
    onSelectCategory: (InventoryCategory) -> Unit,
    onShowTooltip: (InventoryTooltipSpec) -> Unit
) {
    val scaffoldPadding = LocalScaffoldContentPadding.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val emeraldAccent = palette.verifiedEmerald
    val cyanAccent = if (isDarkTheme) Color(0xFF38BDF8) else Color(0xFF0369A1)
    val violetAccent = if (isDarkTheme) Color(0xFFA78BFA) else Color(0xFF6D28D9)
    val amberAccent = palette.amberAccent
    val pinkAccent = if (isDarkTheme) Color(0xFFF472B6) else Color(0xFFBE185D)
    val frameGoldAccent = if (isDarkTheme) Color(0xFFFBBF24) else Color(0xFFB45309)
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .testTag("inventory_hub"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 12.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Active / Equipped Loadout Summary Strip
        item {
            EditorialSectionCard(
                palette = palette,
                cornerRadius = 20.dp,
                contentPadding = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inv_active_loadout_strip")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TitleAvatarFrame(
                                title = equippedFrameTitle,
                                size = 44.dp,
                                isDarkTheme = isDarkTheme,
                                wingSpreadFactor = 0.55f,
                                tagPrefix = "inv_hub_frame"
                            ) { portraitSize ->
                                Box(
                                    modifier = Modifier
                                        .size(portraitSize)
                                        .clip(CircleShape)
                                        .background(palette.sagePillBg)
                                        .border(1.dp, palette.cardBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    com.example.ui.components.ObsidianAvatarMedia(
                                        avatar = equippedAvatar,
                                        googlePhotoUrl = googlePhotoUrl,
                                        useGoogleAccountPhoto = useGoogleAccountPhoto,
                                        contentDescription = equippedAvatarName,
                                        iconTint = palette.sagePillText,
                                        iconSize = portraitSize * 0.52f,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = equippedTitleName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlayfairDisplay,
                                color = palette.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = equippedAvatarName,
                                fontSize = 11.sp,
                                fontFamily = PlusJakartaSans,
                                color = palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    EditorialPillBadge(
                        text = if (shieldActuallyActive) {
                            FlameManager.formatRemaining(shieldRemainingMillis)
                        } else {
                            locText(currentLang, "جاهز", "Prêt", "Ready")
                        },
                        palette = palette,
                        backgroundColor = if (shieldActuallyActive) {
                            palette.verifiedEmerald.copy(alpha = 0.14f)
                        } else {
                            palette.sagePillBg
                        },
                        textColor = if (shieldActuallyActive) palette.verifiedEmerald else palette.sagePillText,
                        borderColor = if (shieldActuallyActive) {
                            palette.verifiedEmerald.copy(alpha = 0.45f)
                        } else {
                            palette.cardBorder
                        },
                        dotColor = if (shieldActuallyActive) palette.verifiedEmerald else null
                    )
                }
            }
        }

        // Subtle 1-second long-press hint row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.TouchApp,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = locText(
                        currentLang,
                        "اضغط مطولاً (1 ثانية) على أي عنصر للشرح وكيفية الحصول عليه",
                        "Appui long (1s) sur tout élément pour l'explication et l'obtention",
                        "Hold any item for 1s to view explanation & how to obtain"
                    ),
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    color = palette.inkMuted,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Row 1: Shields + Keys side-by-side
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InventoryCategoryTile(
                    modifier = Modifier.weight(1f),
                    title = locText(currentLang, "الدروع", "Boucliers", "Shields"),
                    subtitle = locText(
                        currentLang,
                        "4 أنواع • تفعيل يدوي وتلقائي",
                        "4 types • Manuel & Auto",
                        "4 Tiers • Manual & Auto"
                    ),
                    badgeText = "×$totalManualShields",
                    icon = Icons.Default.Shield,
                    accentColor = emeraldAccent,
                    secondaryColor = cyanAccent,
                    isDarkTheme = isDarkTheme,
                    testTag = "inv_cat_shields",
                    onClick = { onSelectCategory(InventoryCategory.SHIELDS) },
                    onLongPress1s = {
                        onShowTooltip(
                            InventoryTooltipSpec(
                                title = locText(currentLang, "قسم الدروع", "Catégorie Boucliers", "Shields Category"),
                                subtitle = locText(currentLang, "حماية الشعلة", "Protection Flamme", "Flame Defense"),
                                rarityLabel = locText(currentLang, "4 دروع", "4 BOUCLIERS", "4 SHIELDS"),
                                accentColor = emeraldAccent,
                                secondaryColor = cyanAccent,
                                icon = Icons.Default.Shield,
                                mechanics = locText(
                                    currentLang,
                                    "يعرض كل الدروع الوقائية المتوفرة في اللعبة مع كمياتها وإمكانية تفعيل الدروع اليدوية.",
                                    "Affiche tous les boucliers du jeu, leurs quantités et l'activation manuelle.",
                                    "Displays all protective shields in the game with owned quantities and manual activation."
                                ),
                                bonuses = locText(
                                    currentLang,
                                    "توقف الدروع تراكم +3 نقاط خمول يومية لحماية استقرار رصيد الشعلة.",
                                    "Stoppe l'accumulation de +3 points d'inactivité par jour.",
                                    "Halts +3 daily inactivity accrual to safeguard your Flame score."
                                ),
                                expirationRules = locText(
                                    currentLang,
                                    "دروع 24س و48س و72س يدوية التفعيل، بينما درع 7 أيام يتفعّل تلقائياً.",
                                    "24h, 48h, 72h sont manuels ; 7 jours est automatique.",
                                    "24h, 48h & 72h shields activate manually; 7-Day shield triggers automatically."
                                ),
                                howToObtain = locText(
                                    currentLang,
                                    "تُكتسب الدروع من محطات خارطة الطريق أو عبر كومبو 3-5 سترايكات يومية.",
                                    "Obtenus via les stations de la Feuille de route ou combos 3-5 strikes.",
                                    "Earned from Roadmap Station rewards or 3–5 same-day strike combos."
                                )
                            )
                        )
                    }
                )

                InventoryCategoryTile(
                    modifier = Modifier.weight(1f),
                    title = locText(currentLang, "المفاتيح", "Clés", "Keys"),
                    subtitle = locText(
                        currentLang,
                        "مفاتيح تجاوز المهام المتوفرة",
                        "Clés de passe disponibles",
                        "Owned task skip-keys"
                    ),
                    badgeText = "×$totalKeys",
                    icon = Icons.Default.VpnKey,
                    accentColor = amberAccent,
                    secondaryColor = Color(0xFFEA580C),
                    isDarkTheme = isDarkTheme,
                    testTag = "inv_cat_keys",
                    onClick = { onSelectCategory(InventoryCategory.KEYS) },
                    onLongPress1s = {
                        onShowTooltip(
                            InventoryTooltipSpec(
                                title = locText(currentLang, "قسم المفاتيح", "Catégorie Clés", "Keys Category"),
                                subtitle = locText(currentLang, "مفاتيح التجاوز", "Clés de passe", "Skip-Keys"),
                                rarityLabel = locText(currentLang, "مملوك فقط", "POSSÉDÉES", "OWNED ONLY"),
                                accentColor = amberAccent,
                                secondaryColor = Color(0xFFEA580C),
                                icon = Icons.Default.VpnKey,
                                mechanics = locText(
                                    currentLang,
                                    "يعرض فقط المفاتيح التي تمتلكها حالياً في مخزونك لتجاوز المهام اليومية والأسبوعية والشهرية.",
                                    "Affiche uniquement les clés actuellement en votre possession.",
                                    "Shows only the Skip-Keys you currently own in your inventory."
                                ),
                                bonuses = locText(
                                    currentLang,
                                    "تُكمل المهام المؤهلة فوراً وتمنح كامل نقاط الخبرة (XP) الخاصة بها.",
                                    "Valide instantanément une mission éligible avec toute son XP.",
                                    "Completes eligible recurring tasks immediately with full XP."
                                ),
                                expirationRules = locText(
                                    currentLang,
                                    "الحد الأقصى 30 مفتاحاً لكل فئة؛ لا يمكن استخدامها في المهام السنوية.",
                                    "Max 30 clés par niveau ; exclut les missions annuelles.",
                                    "Max 30 keys per tier; Annual tasks are excluded."
                                ),
                                howToObtain = locText(
                                    currentLang,
                                    "تُمنح كمكافآت من محطات خارطة الطريق (خاصة المحطات 2، 5، 8 وكل محطة عشرينية ×20).",
                                    "Obtenues aux stations de la Feuille de route (2, 5, 8 et multiples de 20).",
                                    "Earned from Roadmap Station rewards (Stations 2, 5, 8 cycles & 20th milestones)."
                                )
                            )
                        )
                    }
                )
            }
        }

        // Row 2: Potions + Titles side-by-side
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InventoryCategoryTile(
                    modifier = Modifier.weight(1f),
                    title = locText(currentLang, "العقاقير", "Potions", "Potions"),
                    subtitle = locText(
                        currentLang,
                        "جرعاتك المتوفرة مع التفعيل",
                        "Vos potions avec activation",
                        "Owned elixirs & activation"
                    ),
                    badgeText = "×$totalPotions",
                    icon = Icons.Default.Science,
                    accentColor = cyanAccent,
                    secondaryColor = violetAccent,
                    isDarkTheme = isDarkTheme,
                    testTag = "inv_cat_potions",
                    onClick = { onSelectCategory(InventoryCategory.POTIONS) },
                    onLongPress1s = {
                        onShowTooltip(
                            InventoryTooltipSpec(
                                title = locText(currentLang, "قسم العقاقير", "Catégorie Potions", "Potions Category"),
                                subtitle = locText(currentLang, "الجرعات السيبرانية", "Élixirs Cyber", "Cybernetic Elixirs"),
                                rarityLabel = locText(currentLang, "5 فئات", "5 NIVEAUX", "5 TIERS"),
                                accentColor = cyanAccent,
                                secondaryColor = violetAccent,
                                icon = Icons.Default.Science,
                                mechanics = locText(
                                    currentLang,
                                    "يعرض العقاقير المتوفرة لديك مع أزرار التفعيل الفوري للعقاقير القابلة للاستخدام.",
                                    "Affiche les potions en stock avec boutons d'activation disponibles.",
                                    "Displays your owned & active potions with instant activation buttons."
                                ),
                                bonuses = locText(
                                    currentLang,
                                    "تُعزز زر التبريد، تبطئ الخمول، تسلّح الستريك (+100)، أو تمنح مناعة أبدية.",
                                    "Booste Deflame, ralentit l'inactivité, arme le prochain strike (+100) ou protège à vie.",
                                    "Boosts Deflame, slows inactivity, arms next strike (+100), or grants eternal immunity."
                                ),
                                expirationRules = locText(
                                    currentLang,
                                    "السعة القصوى 3 جرعات لكل نوع؛ ولكل عقار مدة مفعول مخصصة.",
                                    "Capacité max de 3 flacons par type.",
                                    "Max capacity 3 bottles per potion tier."
                                ),
                                howToObtain = locText(
                                    currentLang,
                                    "تُكتسب من محطات خارطة الطريق (3، 6، 9، 10 والمحطة الكبرى 500).",
                                    "Obtenues aux stations (3, 6, 9, 10 et station clé 500).",
                                    "Earned from Roadmap Station rewards (3, 6, 9, 10 cycles & Milestone Station 500)."
                                )
                            )
                        )
                    }
                )

                InventoryCategoryTile(
                    modifier = Modifier.weight(1f),
                    title = locText(currentLang, "الألقاب", "Titres", "Titles"),
                    subtitle = equippedTitleName,
                    badgeText = "$unlockedTitlesCount/$totalTitlesCount",
                    icon = Icons.Default.MilitaryTech,
                    accentColor = violetAccent,
                    secondaryColor = pinkAccent,
                    isDarkTheme = isDarkTheme,
                    testTag = "inv_cat_titles",
                    onClick = { onSelectCategory(InventoryCategory.TITLES) },
                    onLongPress1s = {
                        onShowTooltip(
                            InventoryTooltipSpec(
                                title = locText(currentLang, "قسم الألقاب", "Catégorie Titres", "Titles Category"),
                                subtitle = locText(currentLang, "كل ألقاب اللعبة", "Tous les titres", "All Game Titles"),
                                rarityLabel = "$unlockedTitlesCount / $totalTitlesCount",
                                accentColor = violetAccent,
                                secondaryColor = pinkAccent,
                                icon = Icons.Default.MilitaryTech,
                                mechanics = locText(
                                    currentLang,
                                    "يعرض كل الألقاب الموجودة في اللعبة ($totalTitlesCount لقباً) مع إمكانية تفعيل أي لقب مفتوح مباشرة.",
                                    "Affiche tous les titres du jeu ($totalTitlesCount) et permet d'activer ceux débloqués.",
                                    "Lists all $totalTitlesCount titles in the game and lets you activate any unlocked title directly."
                                ),
                                bonuses = locText(
                                    currentLang,
                                    "يُزيّن ملفك الشخصي وهالتك البصرية النادرة في بطاقة الملف الشخصي.",
                                    "Affiche votre rang et halo lumineux sur la carte de profil.",
                                    "Displays your prestige rank and rarity halo across your Profile."
                                ),
                                expirationRules = locText(
                                    currentLang,
                                    "الألقاب المفتوحة دائمة ولا تنتهي صلاحيتها ويمكن التبديل بينها في أي وقت.",
                                    "Les titres débloqués sont permanents et interchangeables à tout moment.",
                                    "Unlocked titles are permanent and can be swapped anytime."
                                ),
                                howToObtain = locText(
                                    currentLang,
                                    "تُفتح بتقدمك عبر محطات خارطة الطريق (1 إلى 500) أو ببلوغ 20,000 نقطة شعلة.",
                                    "Débloqués via les stations (1 à 500) ou à 20 000 pts Flamme.",
                                    "Unlocked by advancing through Roadmap Stations (1–500) or reaching 20,000 Flame Score."
                                )
                            )
                        )
                    }
                )
            }
        }

        // Row 3: Avatars + Frames side-by-side
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InventoryCategoryTile(
                    modifier = Modifier.weight(1f),
                    title = locText(currentLang, "الأفاتار", "Avatars", "Avatars"),
                    subtitle = equippedAvatarName,
                    badgeText = "$unlockedAvatarsCount/$totalAvatarsCount",
                    icon = getAvatarVector(equippedAvatarIconName),
                    avatarPhotoUrl = if (useGoogleAccountPhoto) googlePhotoUrl else null,
                    accentColor = pinkAccent,
                    secondaryColor = violetAccent,
                    isDarkTheme = isDarkTheme,
                    testTag = "inv_cat_avatars",
                    onClick = { onSelectCategory(InventoryCategory.AVATARS) },
                    onLongPress1s = {
                        onShowTooltip(
                            InventoryTooltipSpec(
                                title = locText(currentLang, "قسم الأفاتار", "Catégorie Avatars", "Avatars Category"),
                                subtitle = locText(currentLang, "كل أفاتارات اللعبة", "Tous les avatars", "All Game Avatars"),
                                rarityLabel = "$unlockedAvatarsCount / $totalAvatarsCount",
                                accentColor = pinkAccent,
                                secondaryColor = violetAccent,
                                icon = getAvatarVector(equippedAvatarIconName),
                                mechanics = locText(
                                    currentLang,
                                    "يجمع كل أفاتارات اللعبة ($totalAvatarsCount أفاتاراً) من الشائع إلى الأسطوري مع إمكانية تفعيل أي أفاتار متوفر.",
                                    "Rassemble tous les avatars du jeu ($totalAvatarsCount) et permet d'équiper ceux débloqués.",
                                    "Collects all $totalAvatarsCount avatars in the game with instant activation for unlocked avatars."
                                ),
                                bonuses = locText(
                                    currentLang,
                                    "يغيّر أيقونة وهالة حسابك في الشريط العلوي والملف الشخصي حسب ندرة الأفاتار.",
                                    "Personnalise l'icône et le halo de votre profil selon sa rareté.",
                                    "Customizes your top bar and profile badge icon with rarity-based neon glow."
                                ),
                                expirationRules = locText(
                                    currentLang,
                                    "الأفاتارات المفتوحة دائمة ولا تنتهي صلاحيتها ويمكن التبديل بينها في أي وقت.",
                                    "Les avatars débloqués sont permanents et interchangeables à tout moment.",
                                    "Unlocked avatars are permanent and can be swapped anytime."
                                ),
                                howToObtain = locText(
                                    currentLang,
                                    "تُفتح الأفاتارات تلقائياً عند التقدم عبر محطات خارطة الطريق (من المحطة #1 حتى المحطة #500).",
                                    "Débloqués automatiquement en progressant sur les stations (1 à 500).",
                                    "Unlocked automatically by progressing through Roadmap Stations (Station #1 to #500)."
                                )
                            )
                        )
                    }
                )

                InventoryCategoryTile(
                    modifier = Modifier.weight(1f),
                    title = locText(currentLang, "الإطارات", "Cadres", "Frames"),
                    subtitle = activeFrameName,
                    badgeText = "$unlockedTitlesCount/$totalTitlesCount",
                    icon = Icons.Default.AutoAwesome,
                    accentColor = frameGoldAccent,
                    secondaryColor = pinkAccent,
                    isDarkTheme = isDarkTheme,
                    testTag = "inv_cat_frames",
                    onClick = { onSelectCategory(InventoryCategory.FRAMES) },
                    onLongPress1s = {
                        onShowTooltip(
                            InventoryTooltipSpec(
                                title = locText(currentLang, "قسم الإطارات", "Catégorie Cadres", "Frames Category"),
                                subtitle = locText(currentLang, "إطارات الأفاتار", "Cadres d'Avatar", "Avatar Frames"),
                                rarityLabel = "$unlockedTitlesCount / $totalTitlesCount",
                                accentColor = frameGoldAccent,
                                secondaryColor = pinkAccent,
                                icon = Icons.Default.AutoAwesome,
                                mechanics = locText(
                                    currentLang,
                                    "يعرض جميع الإطارات مع ترتيب الإطارات المفتوحة أولاً وزر تفعيل أو تعطيل لكل إطار.",
                                    "Affiche tous les cadres (débloqués en premier) avec bouton Activer/Désactiver.",
                                    "Displays all frames with unlocked ones first and Activate/Deactivate controls."
                                ),
                                bonuses = locText(
                                    currentLang,
                                    "يزيّن صورتك الشخصية في الرئيسية والملف الشخصي بالإطار المختار.",
                                    "Décore votre avatar sur l'accueil et le profil avec le cadre choisi.",
                                    "Decorates your avatar across Home, Top Bar, and Profile with your selected frame."
                                ),
                                expirationRules = locText(
                                    currentLang,
                                    "يمكنك التبديل بين الإطارات المفتوحة أو تعطيل الإطار في أي وقت.",
                                    "Vous pouvez changer ou désactiver votre cadre à tout moment.",
                                    "Switch between unlocked frames or deactivate the active frame anytime."
                                ),
                                howToObtain = locText(
                                    currentLang,
                                    "يُفتح كل إطار مع اللقب المرتبط به من خارطة الطريق أو التحديات الخاصة أو الضغط 10 ثوانٍ.",
                                    "Chaque cadre se débloque avec son titre via la Feuille de route ou les défis.",
                                    "Each frame unlocks with its linked title from the Roadmap, challenges, or 10s hold."
                                )
                            )
                        )
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
