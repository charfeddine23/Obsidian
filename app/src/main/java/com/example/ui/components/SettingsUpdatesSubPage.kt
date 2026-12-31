package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.update.AppUpdateManager
import com.example.data.update.AppUpdateState
import com.example.data.update.GitHubReleaseInfo
import com.example.ui.theme.CaveatHandwriting
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.PlusJakartaSans
import com.example.ui.viewmodel.IndividualViewModel
import java.io.File

@Suppress("UNUSED_PARAMETER")
@Composable
internal fun SettingsUpdatesSubPage(
    viewModel: IndividualViewModel,
    palette: SettingsPalette,
    customGlassEnabled: Boolean,
    currentLang: String
) {
    val context = LocalContext.current
    val isAutoUpdateEnabled by viewModel.isAutoUpdateEnabled
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()

    val updateCardBg = palette.cardBg
    val updatePanelBase = palette.softSurface

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(updateCardBg)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = palette.activeCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.version_information),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = palette.titleColor
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = palette.sagePillText
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.app_version),
                fontSize = 12.sp,
                color = palette.descColor
            )
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = palette.titleColor
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.build_number),
                fontSize = 12.sp,
                color = palette.descColor
            )
            Text(
                text = "#${BuildConfig.VERSION_CODE}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.activeCyan
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(10.dp))

        // Auto-Update Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = palette.activeCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = when (currentLang) {
                            "ar" -> "التحديث التلقائي من داخل التطبيق"
                            "fr" -> "Mise à jour automatique intégrée"
                            else -> "In-App Auto-Update"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = palette.titleColor
                    )
                    Text(
                        text = when (currentLang) {
                            "ar" -> "التحقق تلقائياً من توفر إصدارات جديدة على GitHub"
                            "fr" -> "Vérifier automatiquement les mises à jour sur GitHub"
                            else -> "Automatically check for new releases on GitHub"
                        },
                        fontSize = 10.sp,
                        color = palette.descColor
                    )
                }
            }

            Switch(
                checked = isAutoUpdateEnabled,
                onCheckedChange = { enabled ->
                    viewModel.setAutoUpdateEnabled(enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.cardBg,
                    checkedTrackColor = palette.activeTurquoise
                ),
                modifier = Modifier.testTag("auto_update_switch")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        UpdateStatusCard(
            state = appUpdateState,
            currentLang = currentLang,
            palette = palette,
            updateCardBg = updateCardBg,
            updatePanelBase = updatePanelBase,
            onDownload = { viewModel.downloadAppUpdate(it) },
            onCancelDownload = { viewModel.cancelAppUpdateDownload() },
            onInstall = { viewModel.installAppUpdate(it) },
            onRetry = { viewModel.checkForAppUpdate(isAutoCheck = false) },
            onOpenExternal = { url -> AppUpdateManager.openUrlExternally(context, url) }
        )

        // Manual Update Check Button
        OutlinedButton(
            onClick = { viewModel.checkForAppUpdate(isAutoCheck = false) },
            enabled = appUpdateState !is AppUpdateState.Checking && appUpdateState !is AppUpdateState.Downloading,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("check_update_btn"),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = updatePanelBase,
                disabledContainerColor = updatePanelBase
            ),
            border = BorderStroke(1.dp, palette.cardBorder)
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                tint = palette.titleColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = when (currentLang) {
                    "ar" -> "التحقق من وجود تحديثات الآن"
                    "fr" -> "Vérifier les mises à jour"
                    else -> "Check for Updates Now"
                },
                fontSize = 12.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                color = palette.titleColor
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = when (currentLang) {
                "ar" -> "مستودع التحديثات: github.com/charfeddine23/Obsidian"
                "fr" -> "Dépôt des mises à jour : github.com/charfeddine23/Obsidian"
                else -> "Update Repository: github.com/charfeddine23/Obsidian"
            },
            fontSize = 10.sp,
            color = palette.descColor
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Developer Attribution
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.softSurface)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = palette.sagePillText,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Developed by Charfeddine Kahlessenane",
                    fontFamily = CaveatHandwriting,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = palette.titleColor
                )
            }
        }
    }
}

@Composable
private fun UpdateStatusCard(
    state: AppUpdateState,
    currentLang: String,
    palette: SettingsPalette,
    updateCardBg: Color,
    updatePanelBase: Color,
    onDownload: (GitHubReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (File) -> Unit,
    onRetry: () -> Unit,
    onOpenExternal: (String) -> Unit
) {
    when (state) {
        is AppUpdateState.Checking -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(lerp(updatePanelBase, palette.activeCyan, 0.14f))
                    .border(1.dp, lerp(updatePanelBase, palette.activeCyan, 0.45f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = palette.activeCyan
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (currentLang) {
                        "ar" -> "جاري التحقق من وجود تحديثات..."
                        "fr" -> "Recherche de mises à jour..."
                        else -> "Checking for updates..."
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.titleColor
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        is AppUpdateState.UpToDate -> {
            val upToDateColor = palette.activeTurquoise
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = when (currentLang) {
                        "ar" -> "تطبيقك محدث لأحدث إصدار (v${state.currentVersion})"
                        "fr" -> "Votre application est à jour (v${state.currentVersion})"
                        else -> "Your app is up to date (v${state.currentVersion})"
                    },
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = upToDateColor
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        is AppUpdateState.UpdateAvailable -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(updatePanelBase)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = when (currentLang) {
                        "ar" -> "يتوفر إصدار جديد: v${state.release.versionName}"
                        "fr" -> "Nouvelle version disponible : v${state.release.versionName}"
                        else -> "New version available: v${state.release.versionName}"
                    },
                    fontSize = 14.sp,
                    fontFamily = PlayfairDisplay,
                    fontWeight = FontWeight.Bold,
                    color = palette.titleColor
                )
                if (state.release.apkSizeBytes > 0L) {
                    Text(
                        text = when (currentLang) {
                            "ar" -> "الحجم: ${AppUpdateManager.formatBytes(state.release.apkSizeBytes)}"
                            "fr" -> "Taille : ${AppUpdateManager.formatBytes(state.release.apkSizeBytes)}"
                            else -> "Size: ${AppUpdateManager.formatBytes(state.release.apkSizeBytes)}"
                        },
                        fontSize = 11.sp,
                        color = palette.descColor
                    )
                }
                if (state.release.releaseNotes.isNotBlank()) {
                    Text(
                        text = state.release.releaseNotes.take(180),
                        fontSize = 10.sp,
                        color = palette.descColor,
                        maxLines = 3
                    )
                }
                Button(
                    onClick = { onDownload(state.release) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_download_update_btn"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryActionTeal,
                        contentColor = palette.primaryActionContent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (currentLang) {
                            "ar" -> "تحميل التحديث داخل التطبيق"
                            "fr" -> "Télécharger la mise à jour"
                            else -> "Download Update In-App"
                        },
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        is AppUpdateState.Downloading -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(lerp(updatePanelBase, palette.activeCyan, 0.14f))
                    .border(1.dp, lerp(updatePanelBase, palette.activeCyan, 0.55f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val pctText = if (state.progress >= 0f) {
                    "${(state.progress * 100).toInt()}%"
                } else {
                    "..."
                }
                val speedText = AppUpdateManager.formatSpeed(state.bytesPerSecond)
                val tabularStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (currentLang) {
                            "ar" -> "جاري التحميل داخل التطبيق"
                            "fr" -> "Téléchargement"
                            else -> "Downloading In-App"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.activeCyan,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = pctText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.activeCyan,
                            maxLines = 1,
                            softWrap = false,
                            style = tabularStyle
                        )
                    }
                }
                if (state.progress >= 0f) {
                    val smoothProgress by animateFloatAsState(
                        targetValue = state.progress.coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = 190, easing = LinearEasing),
                        label = "settings_download_progress"
                    )
                    LinearProgressIndicator(
                        progress = { smoothProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = palette.activeCyan,
                        trackColor = lerp(updatePanelBase, palette.activeCyan, 0.25f)
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = palette.activeCyan,
                        trackColor = lerp(updatePanelBase, palette.activeCyan, 0.25f)
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${AppUpdateManager.formatBytes(state.bytesDownloaded)} / ${AppUpdateManager.formatBytes(state.totalBytes)}",
                            fontSize = 10.sp,
                            color = palette.descColor,
                            maxLines = 1,
                            softWrap = false,
                            style = tabularStyle
                        )
                        if (speedText.isNotEmpty()) {
                            Text(
                                text = speedText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.activeCyan,
                                maxLines = 1,
                                softWrap = false,
                                style = tabularStyle
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onCancelDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = updateCardBg
                    ),
                    border = BorderStroke(1.dp, lerp(updateCardBg, palette.sensitiveRed, 0.65f))
                ) {
                    Text(
                        text = when (currentLang) {
                            "ar" -> "إلغاء التحميل"
                            "fr" -> "Annuler le téléchargement"
                            else -> "Cancel Download"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.sensitiveRed
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        is AppUpdateState.ReadyToInstall -> {
            val readyColor = palette.activeTurquoise
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.sagePillBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = when (currentLang) {
                        "ar" -> "تم تحميل الإصدار v${state.release.versionName} بنجاح داخل التطبيق"
                        "fr" -> "Version v${state.release.versionName} téléchargée avec succès"
                        else -> "Version v${state.release.versionName} downloaded successfully"
                    },
                    fontSize = 11.sp,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    color = readyColor
                )
                Button(
                    onClick = { onInstall(state.apkFile) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_install_update_btn"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryActionTeal,
                        contentColor = palette.primaryActionContent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.InstallMobile,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (currentLang) {
                            "ar" -> "تثبيت التحديث الآن"
                            "fr" -> "Installer maintenant"
                            else -> "Install Update Now"
                        },
                        fontSize = 12.sp,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        is AppUpdateState.Error -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(lerp(updatePanelBase, palette.sensitiveRed, 0.14f))
                    .border(1.dp, lerp(updatePanelBase, palette.sensitiveRed, 0.5f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = state.getLocalizedMessage(currentLang),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.sensitiveRed
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = updateCardBg
                        ),
                        border = BorderStroke(1.dp, lerp(updateCardBg, palette.titleColor, 0.35f))
                    ) {
                        Text(
                            text = when (currentLang) {
                                "ar" -> "إعادة المحاولة"
                                "fr" -> "Réessayer"
                                else -> "Retry"
                            },
                            fontSize = 11.sp,
                            color = palette.titleColor
                        )
                    }
                    OutlinedButton(
                        onClick = { onOpenExternal(state.fallbackUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = updateCardBg
                        ),
                        border = BorderStroke(1.dp, lerp(updateCardBg, palette.activeCyan, 0.55f))
                    ) {
                        Text(
                            text = when (currentLang) {
                                "ar" -> "فتح GitHub"
                                "fr" -> "Ouvrir GitHub"
                                else -> "Open GitHub"
                            },
                            fontSize = 11.sp,
                            color = palette.activeCyan
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        AppUpdateState.Idle -> Unit
    }
}
