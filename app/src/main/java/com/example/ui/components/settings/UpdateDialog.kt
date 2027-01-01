package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateState
import com.example.data.update.GitHubReleaseInfo
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.theme.rememberEditorialProfilePalette
import java.io.File

/**
 * Compact, floating In-App Update Card Dialog.
 * Defaults to optional mode (user can skip with "Maybe Later", close button, back press, or outside tap).
 */
@Composable
fun AppUpdateCardDialog(
    state: AppUpdateState,
    onUpdateClick: (GitHubReleaseInfo) -> Unit,
    onInstallClick: (File) -> Unit,
    onRetryClick: () -> Unit,
    onDismiss: () -> Unit,
    onCancelDownload: () -> Unit = {},
    currentLang: String = "ar",
    isMandatory: Boolean = false
) {
    val context = LocalContext.current
    val isDarkTheme = LocalAppDarkTheme.current
    val palette = rememberEditorialProfilePalette(isDarkTheme)
    val isAr = currentLang == "ar"
    val isFr = currentLang == "fr"
    val primaryRed = palette.crimsonAccent
    val subtitleRed = palette.crimsonAccent
    val cardBg = palette.cardBackground
    val cardBorderColor = palette.cardBorder
    val closeBtnBg = palette.softSurface
    val closeBtnBorder = palette.cardBorder
    val titleTextColor = palette.inkPrimary
    val mutedText = palette.inkSecondary
    val outlinedBorderColor = palette.cardBorder
    val cardCorner = RoundedCornerShape(24.dp)
    val isDownloading = state is AppUpdateState.Downloading

    val laterLabel = when {
        isAr -> "ربما لاحقاً"
        isFr -> "Plus tard"
        else -> "Maybe Later"
    }

    BackHandler(enabled = isMandatory || isDownloading) {
        if (!isMandatory && isDownloading) {
            onCancelDownload()
        }
    }

    Dialog(
        onDismissRequest = { if (!isMandatory && !isDownloading) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isMandatory && !isDownloading,
            dismissOnClickOutside = !isMandatory && !isDownloading
        )
    ) {

        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 380.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = cardCorner,
                    ambientColor = Color(0x14000000),
                    spotColor = Color(0x18000000)
                )
                .clip(cardCorner)
                .background(cardBg)
                .border(1.dp, cardBorderColor, cardCorner)
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .testTag(if (isMandatory) "mandatory_update_dialog" else "optional_update_dialog")
        ) {
            if (!isMandatory && !isDownloading) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .testTag("modal_close_update_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(closeBtnBg)
                            .border(1.dp, closeBtnBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = laterLabel,
                            tint = titleTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Circular Crimson Rocket Emblem
                RocketUpdateEmblem(
                    modifier = Modifier.size(110.dp)
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Main Title
                Text(
                    text = when (state) {
                        is AppUpdateState.Downloading -> when {
                            isAr -> "جاري تحميل التحديث"
                            isFr -> "Téléchargement de la mise à jour"
                            else -> "Downloading Update"
                        }
                        is AppUpdateState.ReadyToInstall -> when {
                            isAr -> "التحديث جاهز للتثبيت"
                            isFr -> "Mise à jour prête à installer"
                            else -> "Update Ready to Install"
                        }
                        is AppUpdateState.Error -> when {
                            isAr -> "تعذر إكمال التحديث"
                            isFr -> "Échec de la mise à jour"
                            else -> "Update Failed"
                        }
                        else -> when {
                            isMandatory && isAr -> "تحديث إجباري متاح"
                            isMandatory && isFr -> "Mise à jour obligatoire"
                            isMandatory -> "Mandatory Update Required"
                            isAr -> "تحديث جديد متاح"
                            isFr -> "Nouvelle mise à jour disponible"
                            else -> "New Update Available"
                        }
                    },
                    fontSize = 22.sp,
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    color = titleTextColor,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Version Accent Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isMandatory) primaryRed.copy(alpha = 0.12f) else palette.sagePillBg)
                        .border(
                            1.dp,
                            if (isMandatory) primaryRed.copy(alpha = 0.35f) else palette.cardBorder,
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = when (state) {
                            is AppUpdateState.UpdateAvailable -> when {
                                isAr -> "إصدار جديد • v${state.release.versionName}"
                                isFr -> "Nouvelle version • v${state.release.versionName}"
                                else -> "New Version • v${state.release.versionName}"
                            }
                            is AppUpdateState.Downloading -> when {
                                isAr -> "تحديث جديد • v${state.release.versionName}"
                                isFr -> "Téléchargement • v${state.release.versionName}"
                                else -> "Downloading • v${state.release.versionName}"
                            }
                            is AppUpdateState.ReadyToInstall -> "v${state.release.versionName}"
                            is AppUpdateState.Error -> when {
                                isMandatory && isAr -> "تحديث إجباري"
                                isMandatory && isFr -> "Mise à jour obligatoire"
                                isMandatory -> "Mandatory Update"
                                isAr -> "تعذر تنزيل التحديث"
                                isFr -> "Erreur de mise à jour"
                                else -> "Update Error"
                            }
                            else -> when {
                                isAr -> "تحديث جديد"
                                isFr -> "Nouvelle mise à jour"
                                else -> "New Update"
                            }
                        },
                        fontSize = 12.5.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        color = if (isMandatory || state is AppUpdateState.Error) subtitleRed else palette.sagePillText,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Description / Live Download Progress Area
                when (state) {
                    is AppUpdateState.UpdateAvailable -> {
                        Text(
                            text = when {
                                isMandatory && isAr -> "يجب تحديث التطبيق للاستمرار في الاستخدام"
                                isMandatory && isFr -> "Vous devez mettre à jour l'application pour continuer"
                                isMandatory -> "Please update the app to continue using it"
                                isAr -> "يتوفر تحديث اختياري جديد على GitHub؛ يمكنك التنزيل الآن أو المتابعة لاحقاً"
                                isFr -> "Une mise à jour optionnelle est disponible sur GitHub"
                                else -> "An optional update is available on GitHub. Download now or continue later."
                            },
                            fontSize = 14.sp,
                            color = mutedText,
                            textAlign = TextAlign.Center
                        )
                        if (state.release.apkSizeBytes > 0L) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when {
                                    isAr -> "الحجم: ${AppUpdateManager.formatBytes(state.release.apkSizeBytes)}"
                                    isFr -> "Taille : ${AppUpdateManager.formatBytes(state.release.apkSizeBytes)}"
                                    else -> "Size: ${AppUpdateManager.formatBytes(state.release.apkSizeBytes)}"
                                },
                                fontSize = 12.sp,
                                color = mutedText.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    is AppUpdateState.Downloading -> {
                        DownloadingProgressSection(
                            state = state,
                            titleTextColor = titleTextColor,
                            mutedText = mutedText,
                            primaryRed = primaryRed,
                            cardBg = cardBg
                        )
                    }

                    is AppUpdateState.ReadyToInstall -> {
                        Text(
                            text = when {
                                isAr -> "تم التحميل بنجاح، اضغط لتثبيت الإصدار الجديد"
                                isFr -> "Téléchargé avec succès. Appuyez pour installer la nouvelle version."
                                else -> "Downloaded successfully. Tap below to install the new version."
                            },
                            fontSize = 13.sp,
                            color = mutedText,
                            textAlign = TextAlign.Center
                        )
                    }

                    is AppUpdateState.Error -> {
                        Text(
                            text = state.getLocalizedMessage(currentLang),
                            fontSize = 13.sp,
                            color = mutedText,
                            textAlign = TextAlign.Center
                        )
                    }

                    else -> Unit
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Full-width Editorial Capsule CTA Button + Optional Later Button
                when (state) {
                    is AppUpdateState.UpdateAvailable -> {
                        Button(
                            onClick = { onUpdateClick(state.release) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ctaBackground,
                                contentColor = palette.ctaContent
                            ),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("modal_download_update_btn")
                        ) {
                            Text(
                                text = when {
                                    isAr -> "تحديث"
                                    isFr -> "Mettre à jour"
                                    else -> "Update Now"
                                },
                                fontFamily = PlusJakartaSans,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (!isMandatory) {
                            Spacer(modifier = Modifier.height(6.dp))

                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("modal_maybe_later_btn")
                            ) {
                                Text(
                                    text = laterLabel,
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = mutedText
                                )
                            }
                        }
                    }

                    is AppUpdateState.Downloading -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            colors = ButtonDefaults.buttonColors(
                                disabledContainerColor = palette.ctaBackground.copy(alpha = 0.45f),
                                disabledContentColor = palette.ctaContent
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = when {
                                    isAr -> "جاري التحميل..."
                                    isFr -> "Téléchargement..."
                                    else -> "Downloading..."
                                },
                                fontFamily = PlusJakartaSans,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (!isMandatory) {
                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = onCancelDownload,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, outlinedBorderColor),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = palette.softSurface,
                                    contentColor = titleTextColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("modal_cancel_download_btn")
                            ) {
                                Text(
                                    text = when {
                                        isAr -> "إلغاء التحميل"
                                        isFr -> "Annuler le téléchargement"
                                        else -> "Cancel Download"
                                    },
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = titleTextColor
                                )
                            }
                        }
                    }

                    is AppUpdateState.ReadyToInstall -> {
                        Button(
                            onClick = { onInstallClick(state.apkFile) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ctaBackground,
                                contentColor = palette.ctaContent
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("modal_install_update_btn")
                        ) {
                            Text(
                                text = when {
                                    isAr -> "تثبيت التحديث الآن"
                                    isFr -> "Installer maintenant"
                                    else -> "Install Update Now"
                                },
                                fontFamily = PlusJakartaSans,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (!isMandatory) {
                            Spacer(modifier = Modifier.height(6.dp))

                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("modal_maybe_later_btn")
                            ) {
                                Text(
                                    text = laterLabel,
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = mutedText
                                )
                            }
                        }
                    }

                    is AppUpdateState.Error -> {
                        Button(
                            onClick = onRetryClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ctaBackground,
                                contentColor = palette.ctaContent
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                text = when {
                                    isAr -> "إعادة المحاولة"
                                    isFr -> "Réessayer"
                                    else -> "Retry"
                                },
                                fontFamily = PlusJakartaSans,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        TextButton(
                            onClick = { AppUpdateManager.openUrlExternally(context, state.fallbackUrl) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = when {
                                    isAr -> "فتح رابط التحميل على GitHub"
                                    isFr -> "Ouvrir le lien sur GitHub"
                                    else -> "Open GitHub Download Link"
                                },
                                fontFamily = PlusJakartaSans,
                                fontSize = 12.sp,
                                color = mutedText
                            )
                        }

                        if (!isMandatory) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("modal_maybe_later_btn")
                            ) {
                                Text(
                                    text = laterLabel,
                                    fontFamily = PlusJakartaSans,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = mutedText
                                )
                            }
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}
