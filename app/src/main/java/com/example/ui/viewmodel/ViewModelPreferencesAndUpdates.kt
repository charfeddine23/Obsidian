package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupResult
import com.example.data.update.AppUpdateManager
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LiquidGlassConfig
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun IndividualViewModel.setFingerprintLockEnabledImpl(enabled: Boolean) {
    securityPrefs.isFingerprintLockEnabled = enabled
    isFingerprintLockEnabled.value = enabled
    _isAppUnlocked.value = true
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val msg = if (enabled) {
            when (currentLanguage.value) {
                "ar" -> "تم تفعيل قفل البصمة بنجاح"
                "fr" -> "Verrouillage par empreinte activé avec succès"
                else -> "Fingerprint authentication enabled"
            }
        } else {
            when (currentLanguage.value) {
                "ar" -> "تم إلغاء قفل البصمة"
                "fr" -> "Verrouillage par empreinte désactivé"
                else -> "Fingerprint authentication disabled"
            }
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.setScreenshotBlockingEnabledImpl(enabled: Boolean) {
    securityPrefs.isScreenshotBlockingEnabled = enabled
    isScreenshotBlockingEnabled.value = enabled
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val msg = if (enabled) {
            when (currentLanguage.value) {
                "ar" -> "تم تفعيل منع لقطات الشاشة"
                "fr" -> "Blocage des captures d'écran activé"
                else -> "Screenshot blocking enabled"
            }
        } else {
            when (currentLanguage.value) {
                "ar" -> "تم تعطيل منع لقطات الشاشة"
                "fr" -> "Blocage des captures d'écran désactivé"
                else -> "Screenshot blocking disabled"
            }
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.setHapticFeedbackEnabledImpl(enabled: Boolean) {
    isHapticFeedbackEnabled.value = enabled
    securityPrefs.isHapticFeedbackEnabled = enabled
    scheduleSubsystemsCloudSync()
    val msg = if (enabled) {
        when (currentLanguage.value) {
            "ar" -> "تم تفعيل الاهتزاز اللمسي"
            "fr" -> "Retour haptique activé"
            else -> "Haptic feedback enabled"
        }
    } else {
        when (currentLanguage.value) {
            "ar" -> "تم تعطيل الاهتزاز اللمسي"
            "fr" -> "Retour haptique désactivé"
            else -> "Haptic feedback disabled"
        }
    }
    viewModelScope.launch {
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.setAutoUpdateEnabledImpl(enabled: Boolean) {
    isAutoUpdateEnabled.value = enabled
    securityPrefs.isAutoUpdateEnabled = enabled
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val msg = if (enabled) {
            when (currentLanguage.value) {
                "ar" -> "تم تفعيل التحديث التلقائي من داخل التطبيق"
                "fr" -> "Mise à jour automatique activée"
                else -> "Automatic in-app updates enabled"
            }
        } else {
            when (currentLanguage.value) {
                "ar" -> "تم تعطيل التحقق التلقائي من التحديثات"
                "fr" -> "Mise à jour automatique désactivée"
                else -> "Automatic update checks disabled"
            }
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.installAppUpdateImpl(apkFile: File) {
    val ctx = getApplication<Application>()
    viewModelScope.launch {
        val compatibility = withContext(Dispatchers.IO) {
            AppUpdateManager.checkApkCompatibility(ctx, apkFile)
        }
        if (compatibility !is AppUpdateManager.ApkCompatibility.Compatible) {
            val msg = when (compatibility) {
                is AppUpdateManager.ApkCompatibility.DifferentSignature -> when (currentLanguage.value) {
                    "ar" -> "لا يمكن التثبيت فوق النسخة القديمة لأن التحديث موقّع بمفتاح مختلف. احذف النسخة الحالية أولاً ثم ثبّت الجديدة."
                    "fr" -> "Mise à jour impossible : l'APK est signé avec une clé différente. Désinstallez d'abord l'ancienne version."
                    else -> "Cannot install over existing app: update APK is signed with a different key. Uninstall the old version first."
                }
                is AppUpdateManager.ApkCompatibility.LowerVersionCode -> when (currentLanguage.value) {
                    "ar" -> "لا يمكن التثبيت لأن رقم إصدار التحديث (${compatibility.apkCode}) أقدم من النسخة المثبّتة (${compatibility.installedCode})."
                    "fr" -> "Impossible d'installer : versionCode inférieur (${compatibility.apkCode} < ${compatibility.installedCode})."
                    else -> "Cannot downgrade: update versionCode (${compatibility.apkCode}) is lower than installed (${compatibility.installedCode})."
                }
                is AppUpdateManager.ApkCompatibility.PackageMismatch -> when (currentLanguage.value) {
                    "ar" -> "حزمة ملف التحديث (${compatibility.apkPackage}) لا تطابق التطبيق المثبّت."
                    "fr" -> "Le paquet de mise à jour (${compatibility.apkPackage}) ne correspond pas à l'application installée."
                    else -> "Update package (${compatibility.apkPackage}) does not match installed app."
                }
                is AppUpdateManager.ApkCompatibility.InvalidPackage -> when (currentLanguage.value) {
                    "ar" -> "ملف التحديث تالف أو غير صالح للتثبيت. أعد تنزيل التحديث."
                    "fr" -> "Le fichier APK de mise à jour est corrompu ou invalide. Téléchargez-le à nouveau."
                    else -> "Update APK file is corrupted or unreadable. Please download the update again."
                }
                is AppUpdateManager.ApkCompatibility.Compatible -> ""
            }
            if (msg.isNotBlank()) emitMessage(msg)
            return@launch
        }

        val launched = AppUpdateManager.installDownloadedApk(ctx, apkFile)
        if (!launched) {
            val msg = when (currentLanguage.value) {
                "ar" -> "يرجى تفعيل إذن تثبيت التطبيقات ثم الضغط على «تثبيت التحديث الآن»"
                "fr" -> "Veuillez autoriser l'installation d'applications puis réessayer"
                else -> "Please allow installing apps from this source, then tap Install again"
            }
            emitMessage(msg)
        }
    }
}

internal fun IndividualViewModel.notifyContactImportedImpl(name: String, phone: String = "") {
    viewModelScope.launch {
        val msg = if (phone.isNotBlank()) {
            when (currentLanguage.value) {
                "ar" -> "تم ربط جهة الاتصال: $name ($phone)"
                "fr" -> "Contact lié : $name ($phone)"
                else -> "Contact linked: $name ($phone)"
            }
        } else {
            when (currentLanguage.value) {
                "ar" -> "تم استيراد جهة الاتصال: $name"
                "fr" -> "Contact importé : $name"
                else -> "Contact imported: $name"
            }
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.setLanguageImpl(lang: String) {
    _currentLanguage.value = lang
    securityPrefs.selectedLanguage = lang
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val msg = when (lang) {
            "ar" -> "تم تغيير اللغة إلى العربية"
            "fr" -> "Langue changée en Français"
            else -> "Language changed to English"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.setThemeModeImpl(mode: AppThemeMode) {
    if (_themeMode.value == mode) return
    _themeMode.value = mode
    securityPrefs.themeMode = mode
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val lang = currentLanguage.value
        val msg = when (mode) {
            AppThemeMode.SYSTEM -> when (lang) {
                "ar" -> "تم ضبط المظهر على التلقائي (حسب النظام)"
                "fr" -> "Apparence définie sur Automatique"
                else -> "Theme set to System Auto"
            }
            AppThemeMode.LIGHT -> when (lang) {
                "ar" -> "تم تفعيل الوضع النهاري"
                "fr" -> "Mode Jour activé"
                else -> "Day Mode enabled"
            }
            AppThemeMode.DARK -> when (lang) {
                "ar" -> "تم تفعيل الوضع الليلي"
                "fr" -> "Mode Nuit activé"
                else -> "Night Mode enabled"
            }
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.setCustomGlassEnabledImpl(enabled: Boolean) {
    val updated = _liquidGlassConfig.value.copy(customGlassEnabled = enabled).clamped()
    if (_liquidGlassConfig.value == updated) return
    _liquidGlassConfig.value = updated
    securityPrefs.liquidGlassConfig = updated
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val lang = currentLanguage.value
        val msg = if (enabled) {
            when (lang) {
                "ar" -> "تم تفعيل وضع الزجاج السائل على الشريط السفلي للتطبيق"
                "fr" -> "Verre Liquide activé sur la barre de navigation inférieure"
                else -> "Liquid Glass enabled for bottom navigation bar"
            }
        } else {
            when (lang) {
                "ar" -> "تم تعطيل وضع الزجاج المخصص على الشريط السفلي"
                "fr" -> "Verre Liquide désactivé sur la barre inférieure"
                else -> "Bottom bar Liquid Glass disabled"
            }
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.updateLiquidGlassConfigImpl(transform: (LiquidGlassConfig) -> LiquidGlassConfig) {
    val updated = transform(_liquidGlassConfig.value).clamped()
    if (updated == _liquidGlassConfig.value) return
    _liquidGlassConfig.value = updated
    securityPrefs.liquidGlassConfig = updated
    scheduleSubsystemsCloudSync()
}

internal fun IndividualViewModel.resetLiquidGlassOpticsImpl() {
    val updated = _liquidGlassConfig.value.resetOpticsDefaults()
    _liquidGlassConfig.value = updated
    securityPrefs.liquidGlassConfig = updated
    scheduleSubsystemsCloudSync()
    viewModelScope.launch {
        val msg = when (currentLanguage.value) {
            "ar" -> "تمت إعادة ضبط كافة معاملات البصريات والـ AGSL للقيم الافتراضية"
            "fr" -> "Contrôles optiques et AGSL réinitialisés par défaut"
            else -> "Optics & Shader Controls reset to defaults"
        }
        emitMessage(msg)
    }
}

internal fun IndividualViewModel.exportBackupImpl(context: Context, destinationUri: Uri, onResult: ((BackupResult) -> Unit)? = null) {
    viewModelScope.launch {
        val lang = currentLanguage.value
        val result = backupManager.exportBackup(context, destinationUri, lang)
        emitMessage(result.message)
        onResult?.invoke(result)
    }
}

internal fun IndividualViewModel.importBackupImpl(
    context: Context,
    sourceUri: Uri,
    replaceExisting: Boolean,
    onResult: ((BackupResult) -> Unit)? = null
) {
    if (!isCloudMutationAllowed()) return
    viewModelScope.launch {
        val lang = currentLanguage.value
        val result = backupManager.importBackup(context, sourceUri, replaceExisting, lang)
        if (result.success) {
            _currentLanguage.value = securityPrefs.selectedLanguage
            _themeMode.value = securityPrefs.themeMode
            _sortOrder.value = runCatching { SortOrder.valueOf(securityPrefs.recordsSortOrderName) }
                .getOrDefault(SortOrder.SCORE_DESC)
            _liquidGlassConfig.value = securityPrefs.liquidGlassConfig
            isFingerprintLockEnabled.value = securityPrefs.isFingerprintLockEnabled
            isScreenshotBlockingEnabled.value = securityPrefs.isScreenshotBlockingEnabled
            isHapticFeedbackEnabled.value = securityPrefs.isHapticFeedbackEnabled
            isAutoUpdateEnabled.value = securityPrefs.isAutoUpdateEnabled
            _isAppUnlocked.value = true
            withContext(Dispatchers.IO) {
                syncTelemetryWithEngine(
                    recalculateExactIfDated = false,
                    triggerReasonAr = "مزامنة السجلات بعد استعادة النسخة الاحتياطية",
                    triggerReasonEn = "Sync after backup restore"
                )
            }
        }
        emitMessage(result.message)
        if (result.success && isAutoCloudSyncEnabled.value && cloudRepository?.currentUidOrNull() != null) {
            syncAllToCloud(silent = true)
        }
        onResult?.invoke(result)
    }
}
