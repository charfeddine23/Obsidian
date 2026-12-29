package com.example.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.example.data.update.AppUpdateManager.ApkCompatibility
import java.io.File
import java.security.MessageDigest

internal object UpdateApkInstaller {

    @Suppress("DEPRECATION")
    private fun extractPackageCertSha256(info: PackageInfo?): String? {
        if (info == null) return null
        val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return null
            val sigs = if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
            if (signingInfo.hasMultipleSigners()) {
                sigs?.firstOrNull()?.toByteArray()
            } else {
                sigs?.lastOrNull()?.toByteArray()
            }
        } else {
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return null
        return runCatching {
            MessageDigest.getInstance("SHA-256")
                .digest(certBytes)
                .joinToString(":") { "%02X".format(it) }
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun extractVersionCode(info: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            info.versionCode.toLong()
        }
    }

    @Suppress("DEPRECATION")
    fun checkApkCompatibility(context: Context, apkFile: File): ApkCompatibility {
        return runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
                ?: return@runCatching ApkCompatibility.InvalidPackage
            val apkPkg = archiveInfo.packageName.orEmpty()
            if (apkPkg.isBlank() || apkPkg != context.packageName) {
                return@runCatching ApkCompatibility.PackageMismatch(context.packageName, apkPkg)
            }
            val installedInfo = pm.getPackageInfo(context.packageName, flags)
            val installedCode = extractVersionCode(installedInfo)
            val apkCode = extractVersionCode(archiveInfo)
            if (apkCode in 1 until installedCode) {
                return@runCatching ApkCompatibility.LowerVersionCode(installedCode, apkCode)
            }
            val installedSha256 = extractPackageCertSha256(installedInfo)
            val apkSha256 = extractPackageCertSha256(archiveInfo)
            if (installedSha256.isNullOrBlank() || apkSha256.isNullOrBlank()) {
                return@runCatching ApkCompatibility.InvalidPackage
            }
            if (installedSha256 != apkSha256) {
                return@runCatching ApkCompatibility.DifferentSignature(installedSha256, apkSha256)
            }
            ApkCompatibility.Compatible
        }.getOrDefault(ApkCompatibility.InvalidPackage)
    }

    /**
     * Triggers the Android PackageInstaller directly from the FileProvider URI.
     * Returns true if the installer intent was launched, false if user must first allow unknown sources.
     */
    fun installDownloadedApk(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists() || !apkFile.name.endsWith(".apk", ignoreCase = true)) return false
        val updatesRoot = File(context.cacheDir, "updates").canonicalPath
        val resolvedPath = try {
            apkFile.canonicalPath
        } catch (_: Exception) {
            return false
        }
        if (!resolvedPath.startsWith(updatesRoot + File.separator)) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canInstall = runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
            if (!canInstall) {
                return try {
                    val permIntent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(permIntent)
                    false
                } catch (e: Exception) {
                    Log.w("AppUpdateManager", "Failed to open unknown app sources settings (${e.javaClass.simpleName})")
                    false
                }
            }
        }

        return try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            true
        } catch (e: Exception) {
            Log.w("AppUpdateManager", "Failed to launch APK installer (${e.javaClass.simpleName})")
            false
        }
    }

    fun openUrlExternally(context: Context, url: String): Boolean {
        if (!UpdateReleaseParser.isTrustedGitHubUrl(url)) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url.trim())).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w("AppUpdateManager", "Failed to open external release URL (${e.javaClass.simpleName})")
            false
        }
    }
}
