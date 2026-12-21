package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.profile.ProfileManager
import com.example.data.profile.ProfileMasterInventory
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper

@Composable
fun AccountInfoScreen(
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
    onOpenTitlesManager: () -> Unit = {},
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalAppDarkTheme.current
) {
    BackHandler {
        onNavigateBack()
    }

    val context = LocalContext.current
    val currentLang by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val isHapticEnabled by viewModel.isHapticFeedbackEnabled
    val graphState by viewModel.knowledgeGraphState.collectAsStateWithLifecycle()
    val allIndividuals by viewModel.allIndividuals.collectAsStateWithLifecycle()
    val userName by ProfileManager.userName.collectAsStateWithLifecycle()
    val unlockedTitleIds by ProfileManager.unlockedTitleIds.collectAsStateWithLifecycle()
    val equippedTitle by ProfileManager.equippedTitle.collectAsStateWithLifecycle()
    val equippedFrameTitle by ProfileManager.equippedFrameTitle.collectAsStateWithLifecycle()

    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val scaffoldPadding = LocalScaffoldContentPadding.current

    val initialProfile = remember(graphState.sourceG, userName) {
        val sg = graphState.sourceG
        if (sg.name.isBlank() && userName.isNotBlank() && userName != "Cyber Striker") {
            sg.copy(name = userName)
        } else {
            sg
        }
    }

    val allGameTitles = remember {
        ProfileMasterInventory.MASTER_TITLES +
            ProfileMasterInventory.MILESTONE_PEAK_TITLE +
            ProfileMasterInventory.SPECIAL_CHALLENGE_TITLES
    }
    val unlockedCount = remember(unlockedTitleIds, allGameTitles) {
        unlockedTitleIds.count { id -> allGameTitles.any { it.id == id } }
    }
    val activeRarityColor = if (equippedTitle.id != 0) {
        equippedTitle.rarity.adaptiveColor(isDarkTheme)
    } else {
        palette.inkSecondary
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.pageBackground)
            .padding(
                top = scaffoldPadding.calculateTopPadding() + 4.dp,
                bottom = scaffoldPadding.calculateBottomPadding()
            )
            .testTag("account_info_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("account_info_lazy_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "account_info_nav") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.cardBackground)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                            .clickable {
                                HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                                onNavigateBack()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("account_info_back_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = when {
                                isAr -> "رجوع"
                                isFr -> "Retour"
                                else -> "Back"
                            },
                            tint = palette.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                isAr -> "الملف الشخصي"
                                isFr -> "Profil"
                                else -> "Profile"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = PlusJakartaSans,
                            color = palette.inkPrimary
                        )
                    }

                    EditorialPillBadge(
                        text = when {
                            isAr -> "Knowledge Graph • G المصدر"
                            isFr -> "Knowledge Graph • G Source"
                            else -> "Knowledge Graph • Source G"
                        },
                        palette = palette,
                        dotColor = palette.amberAccent
                    )
                }
            }

            item(key = "account_info_form") {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    contentPadding = 18.dp
                ) {
                    SourceGProfileFormContent(
                        initialProfile = initialProfile,
                        totalIndividualsCount = allIndividuals.size,
                        currentLang = currentLang,
                        isDarkTheme = isDarkTheme,
                        titleOverride = when {
                            isAr -> "معلومات الحساب (G المصدر)"
                            isFr -> "Infos du compte (G Source)"
                            else -> "Account Info (Source G)"
                        },
                        subtitleOverride = when {
                            isAr -> "مرتبط بمعلومات G الأكبر في Knowledge Graph (${allIndividuals.size})"
                            isFr -> "Synchronisé avec le profil G Source du graphe (${allIndividuals.size})"
                            else -> "Linked to Big G Hub Profile in Knowledge Graph (${allIndividuals.size})"
                        },
                        showCloseButton = false,
                        nameInputTestTag = "account_info_name_input",
                        phoneInputTestTag = "account_info_phone_input",
                        notesInputTestTag = "account_info_notes_input",
                        cancelBtnTestTag = "account_info_cancel_btn",
                        saveBtnTestTag = "account_info_save_btn",
                        onCancel = {
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            onNavigateBack()
                        },
                        onSave = { updated ->
                            HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                            if (viewModel.isCloudMutationAllowed()) {
                                viewModel.updateSourceGProfile(updated)
                                if (updated.name.isNotBlank()) {
                                    ProfileManager.setUserName(context, updated.name)
                                }
                                onNavigateBack()
                            }
                        }
                    )
                }
            }

            // Dedicated Button Opening the Full-Screen Titles Manager Page
            item(key = "account_info_open_titles_card") {
                EditorialSectionCard(
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 72.dp)
                        .testTag("account_info_open_titles_btn"),
                    cornerRadius = 24.dp,
                    contentPadding = 18.dp,
                    onClick = {
                        HapticHelper.triggerActionHaptic(context, isHapticEnabled)
                        onOpenTitlesManager()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(palette.softSurface)
                                .border(
                                    1.2.dp,
                                    if (equippedTitle.id != 0) activeRarityColor else palette.amberAccent,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MilitaryTech,
                                contentDescription = null,
                                tint = if (equippedTitle.id != 0) activeRarityColor else palette.amberAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = when {
                                        isAr -> "اختيار وتفعيل اللقب"
                                        isFr -> "Choix et activation du titre"
                                        else -> "Choose & Activate Title"
                                    },
                                    fontSize = 16.5.sp,
                                    fontFamily = PlayfairDisplay,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                EditorialPillBadge(
                                    text = "$unlockedCount / ${allGameTitles.size}",
                                    palette = palette,
                                    dotColor = palette.verifiedEmerald
                                )
                            }

                            Text(
                                text = when {
                                    equippedTitle.id != 0 -> when {
                                        isAr -> "النشط: ${equippedTitle.getLocalizedTitle(currentLang)}"
                                        isFr -> "Actif : ${equippedTitle.getLocalizedTitle(currentLang)}"
                                        else -> "Active: ${equippedTitle.getLocalizedTitle(currentLang)}"
                                    }
                                    isAr -> "اضغط لفتح صفحة إدارة وتفعيل جميع الألقاب"
                                    isFr -> "Appuyez pour ouvrir la page complète des titres"
                                    else -> "Tap to open the full titles page"
                                },
                                fontSize = 12.sp,
                                fontFamily = PlusJakartaSans,
                                fontWeight = if (equippedTitle.id != 0) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (equippedTitle.id != 0) activeRarityColor else palette.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (equippedFrameTitle.id == 0) {
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = when {
                                        isAr -> "الإطار معطّل • يظهر اللقب وحده في الرئيسية"
                                        isFr -> "Cadre désactivé • Titre affiché seul"
                                        else -> "Frame disabled • Title displays alone"
                                    },
                                    fontSize = 10.5.sp,
                                    fontFamily = PlusJakartaSans,
                                    color = palette.inkMuted
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.softSurface)
                                .border(1.dp, palette.cardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = when {
                                    isAr -> "فتح صفحة الألقاب"
                                    isFr -> "Ouvrir la page des titres"
                                    else -> "Open titles page"
                                },
                                tint = palette.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
