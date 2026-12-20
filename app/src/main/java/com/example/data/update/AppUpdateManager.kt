package com.example.data.update

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URLDecoder
import java.util.Locale

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseName: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long
)

sealed class AppUpdateState {
    data object Idle : AppUpdateState()
    data class Checking(val isAutoCheck: Boolean) : AppUpdateState()
    data class UpToDate(val currentVersion: String) : AppUpdateState()
    data class UpdateAvailable(val release: GitHubReleaseInfo) : AppUpdateState()
    data class Downloading(
        val release: GitHubReleaseInfo,
        val progress: Float,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val bytesPerSecond: Long = 0L
    ) : AppUpdateState()
    data class ReadyToInstall(val release: GitHubReleaseInfo, val apkFile: File) : AppUpdateState()
    data class Error(
        val messageAr: String,
        val fallbackUrl: String = AppUpdateManager.GITHUB_RELEASES_URL,
        val messageEn: String = messageAr
    ) : AppUpdateState() {
        fun getLocalizedMessage(lang: String): String = if (lang == "ar") messageAr else messageEn
    }
}

internal data class FetchResult(
    val code: Int,
    val body: String?,
    val finalUrl: String? = null
) {
    val isSuccessful: Boolean get() = code in 200..299
}

/**
 * In-App Auto-Update & GitHub APK Downloader for https://github.com/charfeddine23/Obsidian
 */
object AppUpdateManager {

    const val GITHUB_OWNER = "charfeddine23"
    const val GITHUB_REPO = "Obsidian"
    const val GITHUB_REPO_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"
    const val GITHUB_RELEASES_URL = "$GITHUB_REPO_URL/releases"
    const val GITHUB_RELEASES_ATOM_URL = "$GITHUB_REPO_URL/releases.atom"
    const val GITHUB_LATEST_RELEASE_WEB_URL = "$GITHUB_REPO_URL/releases/latest"
    const val GITHUB_LATEST_RELEASE_API = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val GITHUB_RELEASES_LIST_API = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=10"
    const val GITHUB_TAGS_API = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/tags?per_page=10"
    const val GITHUB_CONTENTS_API = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/contents"

    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    @Volatile
    private var activeDownloadJob: Job? = null

    @Volatile
    private var dismissedTagInSession: String? = null

    internal fun isTrustedGitHubUrl(rawUrl: String?): Boolean =
        UpdateReleaseParser.isTrustedGitHubUrl(rawUrl)

    fun resetToIdle() {
        dismissedTagInSession = null
        _state.value = AppUpdateState.Idle
    }

    /**
     * Dismisses the current optional update prompt for this app session so background/resume
     * auto-checks do not immediately re-open it for the same release tag.
     * Explicit manual checks (`isAutoCheck = false`) clear this suppression.
     */
    fun dismissPrompt() {
        val currentTag = when (val s = _state.value) {
            is AppUpdateState.UpdateAvailable -> s.release.tagName
            is AppUpdateState.ReadyToInstall -> s.release.tagName
            is AppUpdateState.Downloading -> s.release.tagName
            else -> null
        }
        if (currentTag != null) {
            dismissedTagInSession = currentTag
        }
        _state.value = AppUpdateState.Idle
    }

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        val current = _state.value
        if (current is AppUpdateState.Downloading) {
            _state.value = AppUpdateState.UpdateAvailable(current.release)
        }
    }

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean =
        UpdateReleaseParser.isNewerVersion(remoteVersion, currentVersion)

    internal fun normalizeVersionParts(raw: String): List<Int> =
        UpdateReleaseParser.normalizeVersionParts(raw)

    internal fun extractVersionString(vararg candidates: String?): String =
        UpdateReleaseParser.extractVersionString(*candidates)

    fun parseReleaseJson(rawJson: String): GitHubReleaseInfo? =
        UpdateReleaseParser.parseReleaseJson(rawJson)

    internal fun parseReleasesAtom(atomXml: String): List<GitHubReleaseInfo> =
        UpdateReleaseParser.parseReleasesAtom(atomXml)

    internal fun parseExpandedAssetsForApk(html: String): Pair<String, String>? =
        UpdateReleaseParser.parseExpandedAssetsForApk(html)

    internal fun parseTagsJson(rawJson: String): GitHubReleaseInfo? =
        UpdateReleaseParser.parseTagsJson(rawJson)

    internal fun parseRepoContentsForApk(rawJson: String): GitHubReleaseInfo? =
        UpdateReleaseParser.parseRepoContentsForApk(rawJson)

    suspend fun checkForUpdates(
        currentVersion: String,
        isAutoCheck: Boolean = false
    ): AppUpdateState = withContext(Dispatchers.IO) {
        if (!isAutoCheck) {
            dismissedTagInSession = null
        }
        val currentState = _state.value
        if (currentState is AppUpdateState.Checking ||
            currentState is AppUpdateState.Downloading ||
            currentState is AppUpdateState.ReadyToInstall ||
            (isAutoCheck && currentState is AppUpdateState.UpdateAvailable)
        ) {
            return@withContext currentState
        }
        _state.value = AppUpdateState.Checking(isAutoCheck)
        try {
            var sawRateLimit = false
            var sawNetworkFailure = false
            var discoveredAnyEmptySource = false

            // Tier 1: GitHub Releases API (/releases/latest + /releases?per_page=10 for pre-releases/multi-releases)
            val latestRes = UpdateDownloadEngine.fetchUrlResult(
                GITHUB_LATEST_RELEASE_API,
                accept = "application/vnd.github+json"
            )
            if (latestRes == null) sawNetworkFailure = true
            else if (latestRes.code == 403 || latestRes.code == 429) sawRateLimit = true

            var bestRelease = latestRes?.takeIf { it.isSuccessful }?.body?.let { parseReleaseJson(it) }

            if ((bestRelease == null || bestRelease.apkDownloadUrl.isNullOrBlank()) && !sawRateLimit) {
                val listRes = UpdateDownloadEngine.fetchUrlResult(
                    GITHUB_RELEASES_LIST_API,
                    accept = "application/vnd.github+json"
                )
                if (listRes == null) {
                    sawNetworkFailure = true
                } else if (listRes.code == 403 || listRes.code == 429) {
                    sawRateLimit = true
                } else if (listRes.isSuccessful) {
                    val listBody = listRes.body.orEmpty().trim()
                    if (listBody == "[]") {
                        discoveredAnyEmptySource = true
                    } else {
                        val listBest = parseReleaseJson(listBody)
                        if (listBest != null) {
                            bestRelease = UpdateReleaseParser.pickBestReleaseCandidate(
                                listOfNotNull(bestRelease, listBest)
                            )
                        }
                    }
                }
            }

            // Tier 2: Unthrottled GitHub Web Releases Atom Feed & /releases/latest Redirect
            if (bestRelease == null) {
                val atomRes = UpdateDownloadEngine.fetchUrlResult(
                    GITHUB_RELEASES_ATOM_URL,
                    accept = "application/atom+xml,application/xml,text/xml,*/*"
                )
                if (atomRes == null) {
                    sawNetworkFailure = true
                } else if (atomRes.isSuccessful && !atomRes.body.isNullOrBlank()) {
                    val atomCandidates = parseReleasesAtom(atomRes.body)
                    if (atomCandidates.isEmpty()) {
                        discoveredAnyEmptySource = true
                    } else {
                        bestRelease = UpdateReleaseParser.pickBestReleaseCandidate(atomCandidates)
                    }
                }
            }

            if (bestRelease == null) {
                val webLatestRes = UpdateDownloadEngine.fetchUrlResult(
                    GITHUB_LATEST_RELEASE_WEB_URL,
                    accept = "text/html,application/xhtml+xml,*/*"
                )
                val finalUrl = webLatestRes?.finalUrl.orEmpty()
                val tagFromRedirect = finalUrl.substringAfter("/releases/tag/", "")
                    .substringBefore("?")
                    .substringBefore("#")
                    .trim()
                if (tagFromRedirect.isNotBlank()) {
                    val decodedTag = try {
                        URLDecoder.decode(tagFromRedirect, "UTF-8")
                    } catch (_: Exception) {
                        tagFromRedirect
                    }
                    val safeHtmlUrl = if (isTrustedGitHubUrl(finalUrl)) finalUrl else GITHUB_RELEASES_URL
                    bestRelease = GitHubReleaseInfo(
                        tagName = decodedTag,
                        versionName = extractVersionString(decodedTag),
                        releaseName = decodedTag,
                        releaseNotes = "",
                        htmlUrl = safeHtmlUrl,
                        apkDownloadUrl = null,
                        apkFileName = null,
                        apkSizeBytes = 0L
                    )
                }
            }

            // Tier 3: GitHub Tags API & Repo Contents APK Fallback (if repository uses tags or direct APK commits)
            if (bestRelease == null && !sawRateLimit) {
                val tagsRes = UpdateDownloadEngine.fetchUrlResult(
                    GITHUB_TAGS_API,
                    accept = "application/vnd.github+json"
                )
                if (tagsRes?.code == 403 || tagsRes?.code == 429) {
                    sawRateLimit = true
                } else if (tagsRes?.isSuccessful == true && !tagsRes.body.isNullOrBlank()) {
                    val tagBest = parseTagsJson(tagsRes.body)
                    if (tagBest != null) {
                        bestRelease = tagBest
                    } else if (tagsRes.body.trim() == "[]") {
                        discoveredAnyEmptySource = true
                    }
                }
            }

            if (bestRelease == null && !sawRateLimit) {
                val contentsRes = UpdateDownloadEngine.fetchUrlResult(
                    GITHUB_CONTENTS_API,
                    accept = "application/vnd.github+json"
                )
                if (contentsRes?.code == 403 || contentsRes?.code == 429) {
                    sawRateLimit = true
                } else if (contentsRes?.isSuccessful == true && !contentsRes.body.isNullOrBlank()) {
                    bestRelease = parseRepoContentsForApk(contentsRes.body)
                }
            }

            // Enrich release with APK download URL from expanded_assets if API skipped assets or came from Atom/Redirect/Tag
            if (bestRelease != null && bestRelease.apkDownloadUrl.isNullOrBlank()) {
                val encodedTag = UpdateReleaseParser.encodePathSegment(bestRelease.tagName)
                val expandedUrl = "$GITHUB_RELEASES_URL/expanded_assets/$encodedTag"
                val expandedRes = UpdateDownloadEngine.fetchUrlResult(expandedUrl, accept = "text/html,*/*")
                if (expandedRes?.isSuccessful == true && !expandedRes.body.isNullOrBlank()) {
                    val apkPair = parseExpandedAssetsForApk(expandedRes.body)
                    if (apkPair != null) {
                        bestRelease = bestRelease.copy(
                            apkFileName = apkPair.first,
                            apkDownloadUrl = apkPair.second
                        )
                    }
                }
            }

            val next: AppUpdateState = when {
                bestRelease != null -> {
                    if (isNewerVersion(bestRelease.versionName, currentVersion)) {
                        if (isAutoCheck && dismissedTagInSession == bestRelease.tagName) {
                            AppUpdateState.Idle
                        } else {
                            AppUpdateState.UpdateAvailable(bestRelease)
                        }
                    } else {
                        if (isAutoCheck) AppUpdateState.Idle else AppUpdateState.UpToDate(currentVersion)
                    }
                }
                discoveredAnyEmptySource && !sawNetworkFailure -> {
                    if (isAutoCheck) {
                        AppUpdateState.Idle
                    } else {
                        AppUpdateState.Error(
                            messageAr = "لا توجد إصدارات أو ملفات APK منشورة في مستودع GitHub بعد",
                            fallbackUrl = GITHUB_REPO_URL,
                            messageEn = "No releases or APK packages have been published on GitHub yet"
                        )
                    }
                }
                sawRateLimit -> {
                    if (isAutoCheck) {
                        AppUpdateState.Idle
                    } else {
                        AppUpdateState.Error(
                            messageAr = "تم تجاوز حد طلبات GitHub مؤقتاً؛ يمكنك فتح رابط التحميل مباشرة",
                            fallbackUrl = GITHUB_RELEASES_URL,
                            messageEn = "GitHub rate limit temporarily exceeded; open the download link directly"
                        )
                    }
                }
                else -> {
                    if (isAutoCheck) {
                        AppUpdateState.Idle
                    } else {
                        AppUpdateState.Error(
                            messageAr = "تعذر العثور على نسخة في GitHub؛ تأكد من اتصال الإنترنت أو أن المستودع عام",
                            fallbackUrl = GITHUB_REPO_URL,
                            messageEn = "Could not find a release on GitHub; check your connection or verify the repository is public"
                        )
                    }
                }
            }

            _state.value = next
            next
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("AppUpdateManager", "Update check failed (${e.javaClass.simpleName})")
            val err = if (isAutoCheck) {
                AppUpdateState.Idle
            } else {
                AppUpdateState.Error(
                    messageAr = "تعذر التحقق من التحديثات: تحقق من اتصال الإنترنت",
                    fallbackUrl = GITHUB_REPO_URL,
                    messageEn = "Unable to check for updates: please verify your internet connection"
                )
            }
            _state.value = err
            err
        }
    }

    internal sealed class DownloadOutcome {
        data object Success : DownloadOutcome()
        data class HttpError(val code: Int) : DownloadOutcome()
        data object EmptyBody : DownloadOutcome()
        data object ExceedsMaxSize : DownloadOutcome()
    }

    suspend fun downloadUpdateInApp(
        context: Context,
        release: GitHubReleaseInfo
    ): AppUpdateState = withContext(Dispatchers.IO) {
        val downloadUrl = release.apkDownloadUrl
        val safeFallbackUrl = if (isTrustedGitHubUrl(release.htmlUrl)) release.htmlUrl else GITHUB_RELEASES_URL
        if (downloadUrl.isNullOrBlank() || !isTrustedGitHubUrl(downloadUrl)) {
            val err = AppUpdateState.Error(
                messageAr = if (downloadUrl.isNullOrBlank()) {
                    "لا يوجد ملف APK مرفق في هذا الإصدار؛ يمكنك الفتح من GitHub"
                } else {
                    "تم رفض رابط التحميل لأنه خارج نطاق GitHub الموثوق"
                },
                fallbackUrl = safeFallbackUrl,
                messageEn = if (downloadUrl.isNullOrBlank()) {
                    "No APK asset attached to this release; you can open GitHub instead"
                } else {
                    "Download URL rejected because it is outside the trusted GitHub host allowlist"
                }
            )
            _state.value = err
            return@withContext err
        }

        val job = currentCoroutineContext()[Job]
        activeDownloadJob = job

        try {
            val updatesDir = File(context.cacheDir, "updates").apply {
                if (!exists()) mkdirs()
                // Clean old cached APKs before downloading
                listFiles()?.forEach { old -> old.delete() }
            }

            val safeName = (release.apkFileName ?: "Obsidian-v${release.versionName}.apk")
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val partFile = File(updatesDir, "$safeName.part")
            val finalFile = File(updatesDir, safeName)

            val outcome = downloadVerifiedUrlToFile(
                downloadUrl = downloadUrl,
                partFile = partFile,
                release = release,
                urlValidator = ::isTrustedGitHubUrl,
                onProgress = { state -> _state.value = state }
            )

            when (outcome) {
                is DownloadOutcome.HttpError -> {
                    partFile.delete()
                    val err = AppUpdateState.Error(
                        messageAr = "فشل تحميل التحديث من الخادم (HTTP ${outcome.code})",
                        fallbackUrl = safeFallbackUrl,
                        messageEn = "Failed to download update from server (HTTP ${outcome.code})"
                    )
                    _state.value = err
                    return@withContext err
                }
                DownloadOutcome.EmptyBody -> {
                    partFile.delete()
                    val err = AppUpdateState.Error(
                        messageAr = "ملف التحديث فارغ أو غير صالح",
                        fallbackUrl = safeFallbackUrl,
                        messageEn = "Update package is empty or invalid"
                    )
                    _state.value = err
                    return@withContext err
                }
                DownloadOutcome.ExceedsMaxSize -> {
                    partFile.delete()
                    val err = AppUpdateState.Error(
                        messageAr = "حجم ملف التحديث يتجاوز الحد الأقصى المسموح به",
                        fallbackUrl = safeFallbackUrl,
                        messageEn = "Update package exceeds the maximum allowed size"
                    )
                    _state.value = err
                    return@withContext err
                }
                DownloadOutcome.Success -> Unit
            }

            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            val ready = AppUpdateState.ReadyToInstall(release, finalFile)
            _state.value = ready
            ready
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("AppUpdateManager", "Update download failed (${e.javaClass.simpleName})")
            val err = AppUpdateState.Error(
                messageAr = "انقطع التحميل: تحقق من الاتصال وحاول مجدداً",
                fallbackUrl = safeFallbackUrl,
                messageEn = "Download interrupted: check your connection and try again"
            )
            _state.value = err
            err
        } finally {
            activeDownloadJob = null
        }
    }

    internal suspend fun downloadVerifiedUrlToFile(
        downloadUrl: String,
        partFile: File,
        release: GitHubReleaseInfo,
        urlValidator: (String) -> Boolean = ::isTrustedGitHubUrl,
        onProgress: (AppUpdateState.Downloading) -> Unit
    ): DownloadOutcome = UpdateDownloadEngine.downloadVerifiedUrlToFile(
        downloadUrl = downloadUrl,
        partFile = partFile,
        release = release,
        urlValidator = urlValidator,
        onProgress = onProgress
    )

    sealed class ApkCompatibility {
        data object Compatible : ApkCompatibility()
        data class DifferentSignature(val installedSha1: String, val apkSha1: String) : ApkCompatibility()
        data class LowerVersionCode(val installedCode: Long, val apkCode: Long) : ApkCompatibility()
        data class PackageMismatch(val expectedPackage: String, val apkPackage: String) : ApkCompatibility()
        data object InvalidPackage : ApkCompatibility()
    }

    fun checkApkCompatibility(context: Context, apkFile: File): ApkCompatibility =
        UpdateApkInstaller.checkApkCompatibility(context, apkFile)

    fun installDownloadedApk(context: Context, apkFile: File): Boolean =
        UpdateApkInstaller.installDownloadedApk(context, apkFile)

    fun openUrlExternally(context: Context, url: String): Boolean =
        UpdateApkInstaller.openUrlExternally(context, url)

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            String.format(Locale.US, "%.0f KB", kb)
        }
    }

    fun formatSpeed(bytesPerSecond: Long): String {
        if (bytesPerSecond <= 0L) return ""
        val kb = bytesPerSecond / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB/s", mb)
        } else {
            String.format(Locale.US, "%.0f KB/s", kb.coerceAtLeast(1.0))
        }
    }
}
