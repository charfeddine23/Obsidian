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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.profile.ProfileManager
import com.example.ui.theme.EditorialPillBadge
import com.example.ui.theme.EditorialSectionCard
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalScaffoldContentPadding
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import com.example.ui.viewmodel.IndividualViewModel
import com.example.util.HapticHelper

@Composable
fun AccountInfoScreen(
    viewModel: IndividualViewModel,
    onNavigateBack: () -> Unit,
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
                .fillMaxSize(),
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
                            viewModel.updateSourceGProfile(updated)
                            if (updated.name.isNotBlank()) {
                                ProfileManager.setUserName(context, updated.name)
                            }
                            onNavigateBack()
                        }
                    )
                }
            }
        }
    }
}
