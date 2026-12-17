package com.example.ui.screens

import android.view.SoundEffectConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.deviations.DeviationsManager
import com.example.data.flame.FlameManager
import com.example.data.profile.AvatarItem
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.data.profile.TitleItem
import com.example.data.profile.TitleRarity
import com.example.data.profile.TitleRegrindTarget
import com.example.data.remote.CloudSyncStatus
import com.example.data.roadmap.RoadmapManager
import com.example.data.roadmap.TaskPools
import com.example.ui.components.LuxuryGlassConfirmDialog
import com.example.ui.components.ProfileAvatarHeaderIcon
import com.example.ui.components.getAvatarVector
import com.example.ui.map.isRobolectricRuntime
import com.example.ui.theme.EditorialCapsuleButton
import com.example.ui.theme.EditorialInnerPanel
import com.example.ui.theme.EditorialOutlinedCapsuleButton
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialProfilePalette
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

private const val TITLE_RESET_HOLD_DURATION_MS = 10_000L

/**
 * Cyberpunk Glassmorphism Profile Dashboard Screen:
 * - Dynamic Profile Header & Editable Username
 * - Dynamic Title Card with Rarity-based neon glows, particle accents, and borders
 * - Strikers Metrics Panel (Flame Score / 20,000, Shadow Grip %, Total XP, Active Station)
 * - Cybernetic Potions & Skip-Keys Arsenal Status
 * - 20 Profile Avatars Selector Grid
 * - 50 Titles Master Inventory List + Milestone Peak Title
 */
@Composable
fun ProfileScreen(
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit = {},
    onOpenInventory: () -> Unit = {},
    onOpenAccountInfo: () -> Unit = {},
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val lastCloudSyncAtMillis by viewModel.lastCloudSyncAtMillis
    var showProfileSignOutConfirm by remember { mutableStateOf(false) }
    var firebaseUser by remember {
        mutableStateOf(
            if (isRobolectricRuntime()) null else runCatching { Firebase.auth.currentUser }.getOrNull()
        )
    }
    if (!isRobolectricRuntime()) {
        DisposableEffect(Unit) {
            val authInstance = runCatching { Firebase.auth }.getOrNull()
            if (authInstance == null) {
                onDispose { }
            } else {
                val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { fa ->
                    firebaseUser = fa.currentUser
                }
                runCatching { authInstance.addAuthStateListener(listener) }
                onDispose {
                    runCatching { authInstance.removeAuthStateListener(listener) }
                }
            }
        }
    }
    val isAr = currentLang == "ar"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val accentCyan = palette.inkPrimary
    val accentAmber = palette.amberAccent
    val accentViolet = palette.sagePillText
    val accentEmerald = palette.verifiedEmerald

    // Profile state flows
    val userName by ProfileManager.userName.collectAsStateWithLifecycle()
    val equippedAvatar by ProfileManager.equippedAvatar.collectAsStateWithLifecycle()
    val equippedTitle by ProfileManager.equippedTitle.collectAsStateWithLifecycle()
    val equippedFrameTitle by ProfileManager.equippedFrameTitle.collectAsStateWithLifecycle()
    val googlePhotoUrl by ProfileManager.googlePhotoUrl.collectAsStateWithLifecycle()
    val useGoogleAccountPhoto by ProfileManager.useGoogleAccountPhoto.collectAsStateWithLifecycle()
    val unlockedAvatars by ProfileManager.unlockedAvatarIds.collectAsStateWithLifecycle()
    val unlockedTitles by ProfileManager.unlockedTitleIds.collectAsStateWithLifecycle()
    val specialTitleStrikerNames by ProfileManager.specialTitleStrikerNames.collectAsStateWithLifecycle()
    val titleRegrindTargets by viewModel.titleRegrindTargets.collectAsStateWithLifecycle()
    val resolvedGooglePhotoUrl = googlePhotoUrl ?: firebaseUser?.photoUrl?.toString()
    val isGooglePhotoActive = useGoogleAccountPhoto && !resolvedGooglePhotoUrl.isNullOrBlank()

    // Telemetry metrics
    val flameScore by viewModel.flameScore.collectAsStateWithLifecycle()
    val totalPointsGained by FlameManager.totalPointsGained.collectAsStateWithLifecycle()
    val totalXp by viewModel.totalXp.collectAsStateWithLifecycle()
    val unlockedStation = remember(totalXp) { RoadmapManager.calculateUnlockedStationId(totalXp) }
    val darkRank = remember(flameScore, currentLang) { DeviationsManager.getDarkRank(flameScore, currentLang) }
    val shadowGripPercent = (darkRank.gripProgress * 100f).coerceIn(0f, 100f)

    // Arsenal flows
    val pulseElixirCount by ProfileManager.pulseElixirCount.collectAsStateWithLifecycle()
    val shadowSerumCount by ProfileManager.shadowSerumCount.collectAsStateWithLifecycle()
    val gabrielDropletCount by ProfileManager.gabrielDropletCount.collectAsStateWithLifecycle()
    val cryoInfusionCount by ProfileManager.cryoInfusionCount.collectAsStateWithLifecycle()
    val eternalRebirthCount by ProfileManager.eternalRebirthCount.collectAsStateWithLifecycle()
    val pulseUsesLeft by ProfileManager.pulseElixirUsesLeft.collectAsStateWithLifecycle()
    val isShadowActive = ProfileManager.isShadowSerumActive()
    val isGabrielActive = ProfileManager.isGabrielDropletActive()

    val woodenKeys by ProfileManager.woodenKeysCount.collectAsStateWithLifecycle()
    val bronzeKeys by ProfileManager.bronzeKeysCount.collectAsStateWithLifecycle()
    val silverKeys by ProfileManager.silverKeysCount.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Avatars, 1 = Titles, 2 = Cyber Arsenal
    var showEditNameDialog by remember { mutableStateOf(false) }
    var tempName by remember { mutableStateOf(userName) }

    val scaffoldPadding = LocalScaffoldContentPadding.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .padding(top = scaffoldPadding.calculateTopPadding())
            .padding(horizontal = 16.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("profile_lazy_list"),
            contentPadding = PaddingValues(
                top = 10.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. EDITORIAL PROFILE HEADER CARD
            item {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = 18.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(86.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatarHeaderIcon(
                                avatar = equippedAvatar,
                                title = equippedFrameTitle,
                                googlePhotoUrl = resolvedGooglePhotoUrl,
                                useGoogleAccountPhoto = useGoogleAccountPhoto,
                                onClick = { selectedTab = 0 },
                                size = 78.dp
                            )
                        }

                        val headerFrameSpec = remember(equippedFrameTitle.id) {
                            com.example.data.profile.TitleFrameCatalog.frameForTitle(equippedFrameTitle)
                        }
                        Spacer(
                            modifier = Modifier.width(
                                if (headerFrameSpec.hasAnimatedDemonicWings ||
                                    headerFrameSpec.tier == com.example.data.profile.FrameLuxuryTier.MYTHIC_SPECIAL
                                ) 22.dp else 16.dp
                            )
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                        view.playSoundEffect(SoundEffectConstants.CLICK)
                                        tempName = userName
                                        showEditNameDialog = true
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp)
                                    .testTag("profile_username_tap"),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = userName,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = PlayfairDisplay,
                                    color = palette.inkPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            EditorialPillBadge(
                                text = if (isAr) "المستوى الحالي: محطة #$unlockedStation" else "Station #$unlockedStation",
                                palette = palette,
                                dotColor = palette.verifiedEmerald
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            EditorialCapsuleButton(
                                text = when (currentLang) {
                                    "ar" -> "تعديل معلومات الحساب"
                                    "fr" -> "Modifier le compte"
                                    else -> "Edit Account Info"
                                },
                                icon = Icons.Default.Edit,
                                showArrow = true,
                                onClick = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    onOpenAccountInfo()
                                },
                                palette = palette,
                                testTag = "profile_edit_account_info_btn",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 2. EDITORIAL EQUIPPED TITLE CARD
            item {
                val rarity = equippedTitle.rarity
                val rarityAccent = rarity.adaptiveColor(isDarkTheme)
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    contentPadding = 18.dp,
                    borderColor = if (equippedTitle.id != 0) rarityAccent.copy(alpha = 0.45f) else palette.cardBorder
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = rarityAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (equippedTitle.id == 0) {
                                    when (currentLang) {
                                        "ar" -> "لا يوجد لقب مجهّز"
                                        "fr" -> "Aucun titre équipé"
                                        else -> "No Equipped Title"
                                    }
                                } else {
                                    if (isAr) "اللقب المجهّز" else "EQUIPPED TITLE"
                                },
                                fontSize = 11.sp,
                                letterSpacing = 1.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                color = palette.inkMuted
                            )
                        }

                        if (equippedTitle.id != 0) {
                            EditorialPillBadge(
                                text = (if (isAr) rarity.labelAr else rarity.labelEn).uppercase(Locale.US),
                                palette = palette,
                                backgroundColor = rarityAccent.copy(alpha = if (isDarkTheme) 0.16f else 0.12f),
                                textColor = rarityAccent,
                                borderColor = rarityAccent.copy(alpha = 0.45f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val equippedFrameSpec = remember(equippedFrameTitle.id) {
                        com.example.data.profile.TitleFrameCatalog.frameForTitle(equippedFrameTitle)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        com.example.ui.components.TitleFramePreviewBadge(
                            title = equippedFrameTitle,
                            isUnlocked = equippedFrameTitle.id != 0,
                            size = 46.dp,
                            isDarkTheme = isDarkTheme
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            val activeStrikerName = specialTitleStrikerNames[equippedTitle.id]
                            if (!activeStrikerName.isNullOrBlank()) {
                                com.example.ui.components.DynamicStrikerNameCrest(
                                    strikerName = activeStrikerName,
                                    title = equippedTitle,
                                    isDarkTheme = isDarkTheme,
                                    compact = false,
                                    testTag = "profile_equipped_striker_crest"
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                            }
                            Text(
                                text = equippedTitle.getLocalizedTitle(currentLang),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = PlayfairDisplay,
                                color = palette.inkPrimary,
                                modifier = Modifier.testTag("profile_equipped_title_text")
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (equippedFrameTitle.id == 0) {
                                    when (currentLang) {
                                        "ar" -> "الإطار المفعّل: معطّل"
                                        "fr" -> "Cadre actif : Désactivé"
                                        else -> "Active Frame: Disabled"
                                    }
                                } else {
                                    when (currentLang) {
                                        "ar" -> "الإطار المفعّل: ${equippedFrameSpec.getLocalizedFrameName(currentLang)} (${equippedFrameSpec.tier.getLocalizedLabel(currentLang)})"
                                        "fr" -> "Cadre actif : ${equippedFrameSpec.getLocalizedFrameName(currentLang)}"
                                        else -> "Active Frame: ${equippedFrameSpec.getLocalizedFrameName(currentLang)} (${equippedFrameSpec.tier.getLocalizedLabel(currentLang)})"
                                    }
                                },
                                fontSize = 11.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                color = if (equippedFrameTitle.id == 0) {
                                    palette.inkMuted
                                } else {
                                    equippedFrameTitle.rarity.adaptiveColor(isDarkTheme)
                                },
                                modifier = Modifier.testTag("profile_active_frame_label")
                            )
                        }
                    }

                    val localizedDesc = equippedTitle.getLocalizedDescription(currentLang)
                    if (localizedDesc.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = localizedDesc,
                            fontSize = 12.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                    }
                }
            }

            // 3. STRIKERS METRICS PANEL
            item {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    contentPadding = 16.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timeline,
                            contentDescription = null,
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isAr) "مؤشرات وقياس أداء اللاعب" else "Strikers Metrics Telemetry",
                            fontSize = 16.sp,
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            color = palette.inkPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            label = if (isAr) "نقاط الشعلة" else "Flame Score",
                            value = String.format(Locale.US, "%,.0f", flameScore),
                            sub = if (flameScore > 20000.0) {
                                if (isAr) "تخطى حاجز 20k ⚡ (∞)" else "Beyond 20k ⚡ (∞)"
                            } else {
                                "${String.format(Locale.US, "%.1f", (flameScore / 20000.0) * 100)}%"
                            },
                            icon = Icons.Default.LocalFireDepartment,
                            color = accentAmber,
                            palette = palette
                        )

                        MetricTile(
                            modifier = Modifier.weight(1f),
                            label = if (isAr) "قبضة الظل" else "Shadow Grip",
                            value = "${String.format(Locale.US, "%.1f", shadowGripPercent)}%",
                            sub = darkRank.title,
                            icon = Icons.Default.Shield,
                            color = if (shadowGripPercent > 50f) palette.crimsonAccent else accentEmerald,
                            palette = palette
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val stageProg = remember(totalXp) { RoadmapManager.getStageProgress(totalXp) }
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            label = if (isAr) "XP المحطة ${stageProg.nextStationId}" else "LVL ${stageProg.nextStationId} XP",
                            value = "${stageProg.currentStageXp} / ${stageProg.nextStageRequiredXp}",
                            sub = if (isAr) "الإجمالي: $totalXp XP" else "Total: $totalXp XP",
                            icon = Icons.Default.Bolt,
                            color = palette.inkPrimary,
                            palette = palette
                        )

                        MetricTile(
                            modifier = Modifier.weight(1f),
                            label = if (isAr) "المحطة النشطة" else "Active Station",
                            value = if (isAr) "محطة #$unlockedStation" else "Station #$unlockedStation",
                            sub = if (isAr) "من ${TaskPools.TOTAL_STATIONS_COUNT} محطة" else "of ${TaskPools.TOTAL_STATIONS_COUNT} Stations",
                            icon = Icons.Default.AutoAwesome,
                            color = palette.verifiedEmerald,
                            palette = palette
                        )
                    }
                }
            }

            // 4. EDITORIAL CAPSULE TAB DOCK (Avatars / Titles / Arsenal)
            item {
                val totalAvatarsCount = ProfileMasterInventory.MASTER_AVATARS.size
                val totalTitlesCount = ProfileMasterInventory.MASTER_TITLES.size + 1 + ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES.size
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(palette.cardBackground)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        Triple(
                            0,
                            if (isAr) "الأفاتار (${unlockedAvatars.size}/$totalAvatarsCount)" else "Avatars (${unlockedAvatars.size}/$totalAvatarsCount)",
                            "profile_tab_avatars"
                        ),
                        Triple(
                            1,
                            if (isAr) "الألقاب (${unlockedTitles.size}/$totalTitlesCount)" else "Titles (${unlockedTitles.size}/$totalTitlesCount)",
                            "profile_tab_titles"
                        ),
                        Triple(
                            2,
                            if (isAr) "الجرعات والمفاتيح" else "Potions & Keys",
                            "profile_tab_arsenal"
                        )
                    )
                    tabs.forEach { (idx, label, tag) ->
                        val selected = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) palette.ctaBackground else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(horizontal = 8.dp)
                                .testTag(tag),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) palette.ctaContent else palette.inkSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // TAB 0: GOOGLE ACCOUNT PHOTO + 20 PROFILE AVATARS
            if (selectedTab == 0) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProfileGoogleAvatarCard(
                            googlePhotoUrl = resolvedGooglePhotoUrl,
                            useGoogleAccountPhoto = useGoogleAccountPhoto,
                            fallbackAvatar = equippedAvatar,
                            currentLang = currentLang,
                            isDarkTheme = isDarkTheme,
                            onToggle = { enabled ->
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                                ProfileManager.setUseGoogleAccountPhoto(context, enabled)
                            }
                        )
                        ProfileMasterInventory.MASTER_AVATARS.forEach { avatar ->
                            val isUnlocked = unlockedAvatars.contains(avatar.id)
                            val isEquipped = !isGooglePhotoActive && equippedAvatar.id == avatar.id
                            AvatarItemCard(
                                avatar = avatar,
                                currentLang = currentLang,
                                isDarkTheme = isDarkTheme,
                                isUnlocked = isUnlocked,
                                isEquipped = isEquipped,
                                onEquip = {
                                    HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                    view.playSoundEffect(SoundEffectConstants.CLICK)
                                    ProfileManager.equipAvatar(context, avatar.id)
                                }
                            )
                        }
                    }
                }
            }

            // TAB 1: 50 TITLES MASTER INVENTORY + MILESTONE (Exclusive 10s Hold-to-Reset Re-Grind)
            if (selectedTab == 1) {
                item {
                    EditorialInnerPanel(
                        palette = palette,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_titles_hold_reset_hint"),
                        cornerRadius = 14.dp,
                        contentPadding = 12.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = accentAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when (currentLang) {
                                    "ar" -> "اضغط مطولاً 10 ثوانٍ على أي لقب مفتوح لتصفيره، أو على أي إطار/لقب مقفل للمطالبة به إذا حققته سابقاً."
                                    "fr" -> "Maintenez 10s sur un titre débloqué pour le réinitialiser, ou sur un cadre verrouillé pour le réclamer."
                                    else -> "Hold 10s on an unlocked title to reset it, or on any locked title/frame to claim a past achievement."
                                },
                                fontSize = 11.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.inkSecondary
                            )
                        }
                    }
                }

                // Milestone Title
                item {
                    val peakTitle = ProfileMasterInventory.MILESTONE_PEAK_TITLE
                    val isMilestoneUnlocked = unlockedTitles.contains(peakTitle.id)
                    val isEquipped = equippedTitle.id == peakTitle.id
                    TitleItemCard(
                        title = peakTitle,
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        isUnlocked = isMilestoneUnlocked,
                        isEquipped = isEquipped,
                        regrindTarget = titleRegrindTargets[peakTitle.id],
                        currentTotalXp = totalXp,
                        currentTotalFlameGained = totalPointsGained.toLong().coerceAtLeast(0L),
                        onEquip = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            ProfileManager.equipTitle(context, peakTitle.id)
                        },
                        onResetForReGrind = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            viewModel.resetTitleForReGrind(peakTitle.id)
                        },
                        onClaimPastAchievement = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            viewModel.claimPastTitle(peakTitle.id)
                        }
                    )
                }

                items(ProfileMasterInventory.MASTER_TITLES, key = { it.id }) { title ->
                    val isUnlocked = unlockedTitles.contains(title.id)
                    val isEquipped = equippedTitle.id == title.id
                    TitleItemCard(
                        title = title,
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        isUnlocked = isUnlocked,
                        isEquipped = isEquipped,
                        strikerName = specialTitleStrikerNames[title.id],
                        regrindTarget = titleRegrindTargets[title.id],
                        currentTotalXp = totalXp,
                        currentTotalFlameGained = totalPointsGained.toLong().coerceAtLeast(0L),
                        onEquip = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            ProfileManager.equipTitle(context, title.id)
                        },
                        onResetForReGrind = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            viewModel.resetTitleForReGrind(title.id)
                        },
                        onClaimPastAchievement = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            viewModel.claimPastTitle(title.id)
                        }
                    )
                }

                // Special Challenge Titles (3/4/5 Strikes Same Day, Choked Cobra, Maidens' Tormentor)
                items(ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES, key = { "special_${it.id}" }) { title ->
                    val isUnlocked = unlockedTitles.contains(title.id)
                    val isEquipped = equippedTitle.id == title.id
                    TitleItemCard(
                        title = title,
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        isUnlocked = isUnlocked,
                        isEquipped = isEquipped,
                        strikerName = specialTitleStrikerNames[title.id],
                        regrindTarget = titleRegrindTargets[title.id],
                        currentTotalXp = totalXp,
                        currentTotalFlameGained = totalPointsGained.toLong().coerceAtLeast(0L),
                        onEquip = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            ProfileManager.equipTitle(context, title.id)
                        },
                        onResetForReGrind = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            viewModel.resetTitleForReGrind(title.id)
                        },
                        onClaimPastAchievement = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            viewModel.claimPastTitle(title.id)
                        }
                    )
                }
            }

            // TAB 2: CYBER POTIONS & KEYS ARSENAL
            if (selectedTab == 2) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (isAr) "الجرعات السيبرانية (الحد الأقصى: 3 لكل نوع)" else "Cybernetic Potions (Max Capacity: 3 each)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentAmber
                        )

                        // 1. Pulse Elixir
                        PotionCard(
                            name = com.example.data.profile.PotionType.PULSE_ELIXIR.getLocalizedName(currentLang),
                            desc = com.example.data.profile.PotionType.PULSE_ELIXIR.getLocalizedDescription(currentLang),
                            count = pulseElixirCount,
                            statusNote = if (pulseUsesLeft > 0) {
                                if (isAr) "نشط حالياً ($pulseUsesLeft استخدامات متبقية)" else "Currently active ($pulseUsesLeft uses left)"
                            } else "",
                            color = com.example.data.profile.PotionType.PULSE_ELIXIR.adaptiveColor(isDarkTheme),
                            canUse = pulseElixirCount > 0,
                            currentLang = currentLang,
                            isDarkTheme = isDarkTheme,
                            onUse = {
                                ProfileManager.usePulseElixir(context)
                            }
                        )

                        // 2. Shadow-Grip Serum
                        PotionCard(
                            name = com.example.data.profile.PotionType.SHADOW_GRIP_SERUM.getLocalizedName(currentLang),
                            desc = com.example.data.profile.PotionType.SHADOW_GRIP_SERUM.getLocalizedDescription(currentLang),
                            count = shadowSerumCount,
                            statusNote = if (isShadowActive) {
                                if (isAr) "نشط حالياً (حماية 50% لمدة 3 أيام)" else "Currently active (50% protection for 3 days)"
                            } else "",
                            color = com.example.data.profile.PotionType.SHADOW_GRIP_SERUM.adaptiveColor(isDarkTheme),
                            canUse = shadowSerumCount > 0 && !isShadowActive,
                            currentLang = currentLang,
                            isDarkTheme = isDarkTheme,
                            onUse = {
                                ProfileManager.useShadowSerum(context)
                            }
                        )

                        // 3. Gabriel's Purity Droplet
                        PotionCard(
                            name = com.example.data.profile.PotionType.GABRIEL_PURITY_DROPLET.getLocalizedName(currentLang),
                            desc = com.example.data.profile.PotionType.GABRIEL_PURITY_DROPLET.getLocalizedDescription(currentLang),
                            count = gabrielDropletCount,
                            statusNote = if (isGabrielActive) {
                                if (isAr) "نشط تلقائياً (تسارع 50% لمدة 7 أيام)" else "Auto-active (+50% growth for 7 days)"
                            } else {
                                if (isAr) "خامل" else "Inactive"
                            },
                            color = com.example.data.profile.PotionType.GABRIEL_PURITY_DROPLET.adaptiveColor(isDarkTheme),
                            canUse = false,
                            currentLang = currentLang,
                            isDarkTheme = isDarkTheme,
                            onUse = {}
                        )

                        // 4. Absolute Cryo-Infusion
                        PotionCard(
                            name = com.example.data.profile.PotionType.ABSOLUTE_CRYO_INFUSION.getLocalizedName(currentLang),
                            desc = com.example.data.profile.PotionType.ABSOLUTE_CRYO_INFUSION.getLocalizedDescription(currentLang),
                            count = cryoInfusionCount,
                            statusNote = if (ProfileManager.hasCryoBuffArmed.value) {
                                if (isAr) "جاهز ومسلّح للستريك القادم (+100)" else "Armed for next strike (+100)"
                            } else "",
                            color = com.example.data.profile.PotionType.ABSOLUTE_CRYO_INFUSION.adaptiveColor(isDarkTheme),
                            canUse = cryoInfusionCount > 0 && !ProfileManager.hasCryoBuffArmed.value,
                            currentLang = currentLang,
                            isDarkTheme = isDarkTheme,
                            onUse = {
                                ProfileManager.useCryoInfusion(context)
                            }
                        )

                        // 5. Eternal Rebirth Elixir
                        PotionCard(
                            name = com.example.data.profile.PotionType.ETERNAL_REBIRTH_ELIXIR.getLocalizedName(currentLang),
                            desc = com.example.data.profile.PotionType.ETERNAL_REBIRTH_ELIXIR.getLocalizedDescription(currentLang),
                            count = eternalRebirthCount,
                            statusNote = if (ProfileManager.hasRebirthImmunity.value) {
                                if (isAr) "مفعّل: مناعة أبدية وسيد النقوشة" else "Activated: Eternal immunity & Gary Master"
                            } else "",
                            color = com.example.data.profile.PotionType.ETERNAL_REBIRTH_ELIXIR.adaptiveColor(isDarkTheme),
                            canUse = eternalRebirthCount > 0 && !ProfileManager.hasRebirthImmunity.value,
                            currentLang = currentLang,
                            isDarkTheme = isDarkTheme,
                            onUse = {
                                ProfileManager.useEternalRebirth(context)
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (isAr) "مفاتيح تجاوز المهام (السعة القصوى: 30 مفتاحاً)" else "Skip Keys (Max Capacity: 30 Keys)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentCyan
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KeyTile(
                                modifier = Modifier.weight(1f),
                                label = com.example.data.profile.SkipKeyType.WOODEN.getLocalizedName(currentLang),
                                uses = if (isAr) "استخدام واحد" else "1 Use",
                                count = woodenKeys,
                                color = Color(0xFFB45309)
                            )
                            KeyTile(
                                modifier = Modifier.weight(1f),
                                label = com.example.data.profile.SkipKeyType.BRONZE.getLocalizedName(currentLang),
                                uses = if (isAr) "استخدامان" else "2 Uses",
                                count = bronzeKeys,
                                color = if (isDarkTheme) Color(0xFFD97706) else Color(0xFFB45309)
                            )
                            KeyTile(
                                modifier = Modifier.weight(1f),
                                label = com.example.data.profile.SkipKeyType.SILVER.getLocalizedName(currentLang),
                                uses = if (isAr) "3 استخدامات" else "3 Uses",
                                count = silverKeys,
                                color = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569)
                            )
                        }
                    }
                }
            }

            // 5. GOOGLE CLOUD ACCOUNT & SYNC CARD
            item(key = "profile_cloud_sync_section") {
                val isSyncingNow = cloudSyncStatus is CloudSyncStatus.Syncing
                val formattedLastSync = remember(lastCloudSyncAtMillis) {
                    if (lastCloudSyncAtMillis > 0L) {
                        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                            .format(Date(lastCloudSyncAtMillis))
                    } else {
                        ""
                    }
                }
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_cloud_sync_card"),
                    cornerRadius = 22.dp,
                    contentPadding = 16.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.sagePillBg)
                                    .border(1.dp, palette.cardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDone,
                                    contentDescription = stringResource(R.string.cloud_sync_nav_title),
                                    tint = palette.verifiedEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = firebaseUser?.displayName?.takeIf { it.isNotBlank() }
                                        ?: stringResource(
                                            if (firebaseUser != null) R.string.cloud_account_connected
                                            else R.string.cloud_sync_nav_title
                                        ),
                                    fontSize = 14.sp,
                                    fontFamily = PlayfairDisplay,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = buildString {
                                        val email = firebaseUser?.email?.takeIf { it.isNotBlank() }
                                        if (email != null) {
                                            append(email)
                                            if (formattedLastSync.isNotBlank()) append(" • ")
                                        }
                                        if (isSyncingNow) {
                                            append(stringResource(R.string.cloud_syncing_now))
                                        } else if (formattedLastSync.isNotBlank()) {
                                            append(stringResource(R.string.cloud_last_sync_label, formattedLastSync))
                                        } else if (email == null) {
                                            append(stringResource(R.string.cloud_never_synced))
                                        }
                                    },
                                    fontSize = 11.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkSecondary
                                )
                            }
                            if (isSyncingNow) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.inkPrimary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EditorialOutlinedCapsuleButton(
                                text = stringResource(R.string.cloud_sync_upload_now),
                                icon = Icons.Default.CloudUpload,
                                onClick = { viewModel.syncAllToCloud(silent = false) },
                                enabled = !isSyncingNow,
                                palette = palette,
                                testTag = "profile_sync_now_btn",
                                modifier = Modifier.weight(1f)
                            )

                            EditorialCapsuleButton(
                                text = stringResource(R.string.sign_out_btn),
                                icon = Icons.AutoMirrored.Filled.Logout,
                                onClick = { showProfileSignOutConfirm = true },
                                palette = palette,
                                containerColor = palette.crimsonAccent,
                                contentColor = Color.White,
                                testTag = "profile_sign_out_btn",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showProfileSignOutConfirm) {
        LuxuryGlassConfirmDialog(
            title = stringResource(R.string.sign_out_confirm_title),
            message = stringResource(R.string.sign_out_confirm_msg),
            confirmLabel = stringResource(R.string.sign_out_confirm_action),
            cancelLabel = stringResource(R.string.cancel),
            icon = Icons.AutoMirrored.Filled.Logout,
            isDestructive = true,
            isDarkTheme = isDarkTheme,
            useDialogWindow = true,
            dialogTestTag = "profile_sign_out_confirm_dialog",
            confirmTestTag = "profile_confirm_sign_out_btn",
            cancelTestTag = "profile_cancel_sign_out_btn",
            onConfirm = {
                showProfileSignOutConfirm = false
                onSignOut()
            },
            onDismiss = { showProfileSignOutConfirm = false }
        )
    }

    // Editorial Studio Username Customization Dialog
    if (showEditNameDialog) {
        val allGameTitles = remember {
            (ProfileMasterInventory.MASTER_TITLES + ProfileMasterInventory.MILESTONE_PEAK_TITLE)
        }
        Dialog(
            onDismissRequest = { showEditNameDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            EditorialSectionCard(
                palette = palette,
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .widthIn(max = 400.dp)
                    .testTag("edit_username_luxury_dialog"),
                cornerRadius = 26.dp,
                contentPadding = 22.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = { showEditNameDialog = false },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isAr) "إغلاق" else "Close",
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(listOf(palette.sageHeroTop, palette.sageHeroBottom))
                            )
                            .border(1.dp, palette.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (isAr) "تخصيص الاسم الشخصي" else "Customize Striker Name",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = PlayfairDisplay,
                        color = palette.inkPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (isAr) "اكتب اسمك المفضّل أو ولّد اسماً فخماً من ألقاب اللعبة" else "Enter your preferred name or generate one from game titles",
                        fontSize = 11.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        singleLine = true,
                        label = { Text(if (isAr) "الاسم الجديد" else "New Name", fontSize = 12.sp) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.inkPrimary,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedTextColor = palette.inkPrimary,
                            unfocusedTextColor = palette.inkPrimary,
                            focusedLabelColor = palette.inkPrimary,
                            unfocusedLabelColor = palette.inkMuted,
                            cursorColor = palette.inkPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    EditorialOutlinedCapsuleButton(
                        text = if (isAr) "توليد اسم عشوائي من الألقاب" else "Generate Random Title Name",
                        icon = Icons.Default.Casino,
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            val candidates = allGameTitles.filter { it.getLocalizedTitle(currentLang) != tempName.trim() }
                            val picked = (if (candidates.isNotEmpty()) candidates else allGameTitles).random()
                            tempName = picked.getLocalizedTitle(currentLang)
                        },
                        palette = palette,
                        testTag = "profile_random_title_btn",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    EditorialCapsuleButton(
                        text = if (isAr) "تأكيد الاسم" else "Confirm Name",
                        icon = Icons.Default.Check,
                        enabled = tempName.trim().isNotEmpty(),
                        onClick = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            ProfileManager.setUserName(context, tempName)
                            showEditNameDialog = false
                        },
                        palette = palette,
                        testTag = "profile_confirm_name_btn",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    sub: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    palette: EditorialProfilePalette = rememberEditorialProfilePalette()
) {
    EditorialInnerPanel(
        palette = palette,
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = 12.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontFamily = PlusJakartaSans,
                color = palette.inkSecondary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            fontSize = 17.sp,
            fontFamily = PlayfairDisplay,
            fontWeight = FontWeight.Bold,
            color = palette.inkPrimary
        )
        Text(
            text = sub,
            fontSize = 10.sp,
            fontFamily = PlusJakartaSans,
            color = palette.inkMuted
        )
    }
}

@Composable
private fun ProfileGoogleAvatarCard(
    googlePhotoUrl: String?,
    useGoogleAccountPhoto: Boolean,
    fallbackAvatar: AvatarItem,
    currentLang: String,
    isDarkTheme: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val hasPhoto = !googlePhotoUrl.isNullOrBlank()
    val isActive = useGoogleAccountPhoto && hasPhoto

    EditorialSectionCard(
        palette = palette,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_google_avatar_card"),
        cornerRadius = 18.dp,
        contentPadding = 14.dp,
        borderColor = if (useGoogleAccountPhoto) palette.verifiedEmerald.copy(alpha = 0.7f) else palette.cardBorder,
        onClick = { onToggle(!useGoogleAccountPhoto) }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(palette.sagePillBg)
                        .border(
                            1.2.dp,
                            if (useGoogleAccountPhoto) palette.verifiedEmerald else palette.cardBorder,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    com.example.ui.components.ObsidianAvatarMedia(
                        avatar = fallbackAvatar.copy(badgeIconName = "person"),
                        googlePhotoUrl = googlePhotoUrl,
                        useGoogleAccountPhoto = hasPhoto,
                        contentDescription = when (currentLang) {
                            "ar" -> "صورة حساب Google"
                            "fr" -> "Photo Google"
                            else -> "Google Account Photo"
                        },
                        iconTint = palette.sagePillText,
                        iconSize = 22.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = when (currentLang) {
                            "ar" -> "صورة حساب Google"
                            "fr" -> "Photo du compte Google"
                            else -> "Google Account Photo"
                        },
                        fontSize = 14.sp,
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when {
                            isActive -> when (currentLang) {
                                "ar" -> "مفعّلة كصورة الملف الشخصي"
                                "fr" -> "Active sur le profil"
                                else -> "Active as profile picture"
                            }
                            hasPhoto -> when (currentLang) {
                                "ar" -> "اضغط لتفعيل صورة حساب Google"
                                "fr" -> "Appuyez pour activer"
                                else -> "Tap to use your Google photo"
                            }
                            useGoogleAccountPhoto -> when (currentLang) {
                                "ar" -> "مفعّلة تلقائياً عند توفر الصورة"
                                "fr" -> "Activée dès qu'une photo est liée"
                                else -> "Auto-enabled when linked"
                            }
                            else -> when (currentLang) {
                                "ar" -> "معطّلة • اضغط لإعادة التفعيل"
                                "fr" -> "Désactivée • Appuyez pour activer"
                                else -> "Disabled • Tap to enable"
                            }
                        },
                        fontSize = 10.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (useGoogleAccountPhoto) {
                EditorialPillBadge(
                    text = when (currentLang) {
                        "ar" -> "مفعّل ✓"
                        "fr" -> "Actif ✓"
                        else -> "Active ✓"
                    },
                    palette = palette,
                    dotColor = palette.verifiedEmerald
                )
            } else {
                Text(
                    text = when (currentLang) {
                        "ar" -> "تفعيل"
                        "fr" -> "Activer"
                        else -> "Activate"
                    },
                    fontSize = 12.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary
                )
            }
        }
    }
}

@Composable
private fun AvatarItemCard(
    avatar: AvatarItem,
    currentLang: String,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    onEquip: () -> Unit
) {
    val isAr = currentLang == "ar"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val rarityColor = avatar.rarity.adaptiveColor(isDarkTheme)

    EditorialSectionCard(
        palette = palette,
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        contentPadding = 14.dp,
        borderColor = if (isEquipped) palette.verifiedEmerald.copy(alpha = 0.7f) else palette.cardBorder,
        onClick = if (isUnlocked && !isEquipped) onEquip else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(palette.softSurface)
                        .border(
                            1.2.dp,
                            if (isUnlocked) rarityColor else palette.cardBorder,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isUnlocked) {
                        Icon(
                            imageVector = getAvatarVector(avatar.badgeIconName),
                            contentDescription = avatar.getLocalizedName(currentLang),
                            tint = rarityColor,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = if (isAr) "مقفل" else "Locked",
                            tint = palette.inkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = avatar.getLocalizedName(currentLang),
                            fontSize = 14.sp,
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            color = if (isUnlocked) palette.inkPrimary else palette.inkMuted
                        )
                        EditorialPillBadge(
                            text = avatar.rarity.getLocalizedLabel(currentLang),
                            palette = palette,
                            backgroundColor = rarityColor.copy(alpha = 0.12f),
                            textColor = rarityColor,
                            borderColor = rarityColor.copy(alpha = 0.35f)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isUnlocked) {
                            if (isAr) "مفتوح وجاهز للتجهيز" else "Unlocked & Ready"
                        } else {
                            if (isAr) "يُفتح عند المحطة #${avatar.unlockStation}" else "Unlocks at Station #${avatar.unlockStation}"
                        },
                        fontSize = 10.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = if (isUnlocked) palette.inkSecondary else palette.inkMuted
                    )
                }
            }

            if (isEquipped) {
                EditorialPillBadge(
                    text = if (isAr) "مجهّز ✓" else "Equipped ✓",
                    palette = palette,
                    dotColor = palette.verifiedEmerald
                )
            } else if (isUnlocked) {
                Text(
                    text = if (isAr) "تجهيز" else "Equip",
                    fontSize = 12.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkPrimary
                )
            }
        }
    }
}

@Composable
private fun TitleItemCard(
    title: TitleItem,
    currentLang: String,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    strikerName: String? = null,
    regrindTarget: TitleRegrindTarget? = null,
    currentTotalXp: Long = 0L,
    currentTotalFlameGained: Long = 0L,
    onEquip: () -> Unit,
    onResetForReGrind: () -> Unit,
    onClaimPastAchievement: () -> Unit = {}
) {
    val isAr = currentLang == "ar"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val rarityColor = title.rarity.adaptiveColor(isDarkTheme)
    val equipColor = palette.inkPrimary
    val unlockHintColor = palette.amberAccent
    val resetAccentColor = palette.crimsonAccent
    val claimAccentColor = palette.verifiedEmerald

    val currentIsUnlocked by rememberUpdatedState(isUnlocked)
    val currentOnReset by rememberUpdatedState(onResetForReGrind)
    val currentOnClaim by rememberUpdatedState(onClaimPastAchievement)
    val holdScope = rememberCoroutineScope()
    var isHolding by remember { mutableStateOf(false) }
    var holdElapsedMs by remember { mutableLongStateOf(0L) }
    var holdTriggered by remember { mutableStateOf(false) }

    val isResetHoldVisible = isUnlocked && isHolding && holdElapsedMs > 150L
    val isClaimHoldVisible = !isUnlocked && isHolding && holdElapsedMs > 150L
    val holdProgress = (holdElapsedMs.toFloat() / TITLE_RESET_HOLD_DURATION_MS.toFloat()).coerceIn(0f, 1f)
    val remainingSeconds = ceil((TITLE_RESET_HOLD_DURATION_MS - holdElapsedMs) / 1000.0).toInt().coerceIn(1, 10)

    EditorialSectionCard(
        palette = palette,
        cornerRadius = 18.dp,
        contentPadding = 14.dp,
        backgroundColor = when {
            isResetHoldVisible -> resetAccentColor.copy(alpha = if (isDarkTheme) 0.14f else 0.08f)
            isClaimHoldVisible -> claimAccentColor.copy(alpha = if (isDarkTheme) 0.14f else 0.08f)
            else -> palette.cardBackground
        },
        borderColor = when {
            isResetHoldVisible -> resetAccentColor
            isClaimHoldVisible -> claimAccentColor
            isEquipped -> palette.verifiedEmerald.copy(alpha = 0.7f)
            else -> palette.cardBorder
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pointerInput(title.id, isUnlocked) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    isHolding = true
                    holdTriggered = false
                    holdElapsedMs = 0L
                    var activePointerId = down.id
                    val startPos = down.position
                    val holdJob = holdScope.launch {
                        var elapsed = 0L
                        val tickMs = 50L
                        while (elapsed < TITLE_RESET_HOLD_DURATION_MS) {
                            delay(tickMs)
                            elapsed += tickMs
                            holdElapsedMs = elapsed.coerceAtMost(TITLE_RESET_HOLD_DURATION_MS)
                        }
                        holdTriggered = true
                        isHolding = false
                        if (currentIsUnlocked) {
                            currentOnReset()
                        } else {
                            currentOnClaim()
                        }
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == activePointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            activePointerId = change.id
                            val movedDistance = (change.position - startPos).getDistance()
                            if (!change.pressed || movedDistance > touchSlop) {
                                if (holdTriggered && !change.pressed) {
                                    change.consume()
                                }
                                break
                            }
                            if (holdTriggered) {
                                change.consume()
                            }
                        }
                    } finally {
                        holdJob.cancel()
                        isHolding = false
                        holdElapsedMs = 0L
                    }
                }
            }
            .testTag("profile_title_card_${title.id}")
    ) {
        val frameSpec = remember(title.id) {
            com.example.data.profile.TitleFrameCatalog.frameForTitle(title)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                com.example.ui.components.TitleFramePreviewBadge(
                    title = title,
                    isUnlocked = isUnlocked,
                    size = 44.dp,
                    isDarkTheme = isDarkTheme
                )
                Column(modifier = Modifier.weight(1f)) {
                    if (isUnlocked && !strikerName.isNullOrBlank()) {
                        com.example.ui.components.DynamicStrikerNameCrest(
                            strikerName = strikerName,
                            title = title,
                            isDarkTheme = isDarkTheme,
                            compact = true,
                            testTag = "profile_title_striker_crest_${title.id}"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = title.getLocalizedTitle(currentLang),
                            fontSize = 15.sp,
                            fontFamily = PlayfairDisplay,
                            fontWeight = FontWeight.Bold,
                            color = if (isUnlocked) palette.inkPrimary else palette.inkMuted,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        EditorialPillBadge(
                            text = if (isAr) title.rarity.labelAr else title.rarity.labelEn,
                            palette = palette,
                            backgroundColor = rarityColor.copy(alpha = 0.12f),
                            textColor = rarityColor,
                            borderColor = rarityColor.copy(alpha = 0.35f)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = when (currentLang) {
                            "ar" -> "الإطار: ${frameSpec.getLocalizedFrameName(currentLang)}"
                            "fr" -> "Cadre : ${frameSpec.getLocalizedFrameName(currentLang)}"
                            else -> "Frame: ${frameSpec.getLocalizedFrameName(currentLang)}"
                        },
                        fontSize = 10.5.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isUnlocked) frameSpec.primaryColor(isDarkTheme) else palette.inkMuted
                    )
                    val titleDesc = title.getLocalizedDescription(currentLang)
                    if (titleDesc.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = titleDesc,
                            fontSize = 11.sp,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkSecondary
                        )
                    }
                    if (!isUnlocked && regrindTarget == null && title.unlockStation != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isAr) "يُفتح عند إتمام المحطة #${title.unlockStation}" else "Unlocks at Station #${title.unlockStation}",
                            fontSize = 10.sp,
                            fontFamily = PlusJakartaSans,
                            color = unlockHintColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (isEquipped) {
                EditorialPillBadge(
                    text = if (isAr) "مجهّز ✓" else "Equipped ✓",
                    palette = palette,
                    dotColor = palette.verifiedEmerald
                )
            } else if (isUnlocked) {
                EditorialPillBadge(
                    text = when (currentLang) {
                        "ar" -> "مفتوح"
                        "fr" -> "Débloqué"
                        else -> "Unlocked"
                    },
                    palette = palette,
                    backgroundColor = palette.softSurface,
                    textColor = palette.inkSecondary,
                    borderColor = palette.cardBorder
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = if (isAr) "مقفل" else "Locked",
                    tint = palette.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Live 10-second hold countdown bar for unlocked (Reset) or locked (Claim Past Achievement) titles
        if (isResetHoldVisible) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when (currentLang) {
                        "ar" -> "أبقِ الضغط $remainingSeconds ث لتصفير اللقب..."
                        "fr" -> "Maintenez ${remainingSeconds}s pour réinitialiser..."
                        else -> "Hold ${remainingSeconds}s to reset title..."
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = resetAccentColor,
                    modifier = Modifier.testTag("profile_title_reset_countdown_${title.id}")
                )
                Text(
                    text = "${(holdProgress * 100).toInt()}%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = resetAccentColor
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(resetAccentColor.copy(alpha = 0.2f))
                    .testTag("profile_title_reset_progress_${title.id}")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(holdProgress)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(unlockHintColor, resetAccentColor)))
                )
            }
        } else if (isClaimHoldVisible) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when (currentLang) {
                        "ar" -> "أبقِ الضغط $remainingSeconds ث للمطالبة بالإطار واللقب..."
                        "fr" -> "Maintenez ${remainingSeconds}s pour réclamer ce cadre..."
                        else -> "Hold ${remainingSeconds}s to claim frame & title..."
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = claimAccentColor,
                    modifier = Modifier.testTag("profile_title_claim_countdown_${title.id}")
                )
                Text(
                    text = "${(holdProgress * 100).toInt()}%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = claimAccentColor
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(claimAccentColor.copy(alpha = 0.2f))
                    .testTag("profile_title_claim_progress_${title.id}")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(holdProgress)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(claimAccentColor, unlockHintColor)))
                )
            }
        } else if (!isUnlocked && regrindTarget != null) {
            val req = regrindTarget.requiredGain.coerceAtLeast(1L)
            val earned = if (title.id == ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) {
                (currentTotalFlameGained - regrindTarget.baselineProgress).coerceIn(0L, req)
            } else {
                (currentTotalXp - regrindTarget.baselineProgress).coerceIn(0L, req)
            }
            val progressFrac = (earned.toFloat() / req.toFloat()).coerceIn(0f, 1f)
            val regrindLabel = if (title.id == ProfileMasterInventory.MILESTONE_PEAK_TITLE.id) {
                when (currentLang) {
                    "ar" -> "إعادة التعب للّقب: $earned / $req نقطة شعلة (عند 20,000+)"
                    "fr" -> "Re-progression : $earned / $req pts flamme (à 20k+)"
                    else -> "Re-Grind: $earned / $req Flame pts (at 20k+)"
                }
            } else {
                when (currentLang) {
                    "ar" -> "إعادة التعب للّقب: $earned / $req XP جديدة"
                    "fr" -> "Re-progression : $earned / $req nouveaux XP"
                    else -> "Re-Grind: $earned / $req new XP"
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_title_regrind_${title.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = regrindLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = unlockHintColor
                    )
                    Text(
                        text = "${(progressFrac * 100).toInt()}%",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = unlockHintColor
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(unlockHintColor.copy(alpha = 0.2f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFrac)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(unlockHintColor, palette.verifiedEmerald)))
                    )
                }
            }
        }
    }
}

@Composable
private fun PotionCard(
    name: String,
    desc: String,
    count: Int,
    statusNote: String,
    color: Color,
    canUse: Boolean,
    currentLang: String,
    isDarkTheme: Boolean = LocalAppDarkTheme.current,
    onUse: () -> Unit
) {
    val isAr = currentLang == "ar"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    EditorialSectionCard(
        palette = palette,
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.softSurface)
                        .border(1.dp, palette.cardBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Science, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = name,
                        fontSize = 14.sp,
                        fontFamily = PlayfairDisplay,
                        fontWeight = FontWeight.Bold,
                        color = palette.inkPrimary
                    )
                    Text(
                        text = if (isAr) "المخزون: $count / 3" else "Stock: $count / 3",
                        fontSize = 10.5.sp,
                        fontFamily = PlusJakartaSans,
                        color = palette.inkSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (canUse) {
                EditorialCapsuleButton(
                    text = if (isAr) "تفعيل" else "Activate",
                    onClick = onUse,
                    palette = palette
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(text = desc, fontSize = 11.5.sp, fontFamily = PlusJakartaSans, color = palette.inkSecondary)

        if (statusNote.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = statusNote, fontSize = 10.5.sp, fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, color = palette.verifiedEmerald)
        }
    }
}

@Composable
private fun KeyTile(
    modifier: Modifier = Modifier,
    label: String,
    uses: String,
    count: Int,
    color: Color
) {
    val palette = rememberEditorialProfilePalette()
    EditorialSectionCard(
        palette = palette,
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = 10.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = Icons.Default.VpnKey, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = label, fontSize = 11.sp, fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, color = palette.inkSecondary)
            Text(text = "$count / 30", fontSize = 14.sp, fontFamily = PlayfairDisplay, fontWeight = FontWeight.Bold, color = palette.inkPrimary)
            Text(text = uses, fontSize = 9.sp, fontFamily = PlusJakartaSans, color = palette.inkMuted)
        }
    }
}
