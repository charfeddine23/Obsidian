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
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URI
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.coroutineContext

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

    private val dottedVersionRegex = Regex("""\d+(?:\.\d+)+""")
    private val singleVersionRegex = Regex("""\d+""")

    private const val MAX_METADATA_BYTES = 5L * 1024L * 1024L
    private const val MAX_APK_DOWNLOAD_BYTES = 250L * 1024L * 1024L
    private const val DOWNLOAD_BUFFER_BYTES = 128 * 1024
    private const val FILE_WRITE_BUFFER_BYTES = 256 * 1024
    private const val PROGRESS_EMIT_INTERVAL_MS = 200L
    private const val MIN_PARALLEL_DOWNLOAD_BYTES = 1536L * 1024L
    private const val PARALLEL_SEGMENTS = 4
    private val CONTENT_RANGE_TOTAL_REGEX = Regex("""bytes\s+\d+-\d+/(\d+)""", RegexOption.IGNORE_CASE)

    private val TRUSTED_GITHUB_HOSTS = setOf(
        "github.com",
        "api.github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com",
        "github-releases.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "codeload.github.com"
    )

    internal fun isTrustedGitHubUrl(rawUrl: String?): Boolean {
        val candidate = rawUrl?.trim().orEmpty()
        if (candidate.isEmpty()) return false
        return try {
            val uri = URI(candidate)
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            if (uri.userInfo != null) return false
            val host = uri.host?.lowercase(Locale.US) ?: return false
            host in TRUSTED_GITHUB_HOSTS
        } catch (e: Exception) {
            Log.w("AppUpdateManager", "Rejected malformed URL (${e.javaClass.simpleName})")
            false
        }
    }

    /**
     * Prefers IPv4 addresses first so broken/stalled mobile IPv6 routes never delay
     * TLS handshakes to GitHub or its CDN, while retaining IPv6 fallback for IPv6-only networks.
     */
    private val ipv4FirstDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val all = Dns.SYSTEM.lookup(hostname)
            if (all.size <= 1) return all
            val v4 = ArrayList<InetAddress>(all.size)
            val others = ArrayList<InetAddress>(all.size)
            for (addr in all) {
                if (addr is Inet4Address) v4.add(addr) else others.add(addr)
            }
            return if (v4.isEmpty()) all else v4 + others
        }
    }

    private val metadataClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ipv4FirstDns)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val downloadClient: OkHttpClient by lazy {
        val dispatcher = Dispatcher().apply {
            maxRequests = 16
            maxRequestsPerHost = 8
        }
        OkHttpClient.Builder()
            .dns(ipv4FirstDns)
            .dispatcher(dispatcher)
            .connectionPool(ConnectionPool(8, 2, TimeUnit.MINUTES))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    @Volatile
    private var activeDownloadJob: Job? = null

    @Volatile
    private var dismissedTagInSession: String? = null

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

    /**
     * Compares semantic version strings (e.g. "v1.0.25", "release-1.0.2", "Strike_v2.0" vs "1.0.0").
     * Returns true iff [remoteVersion] is strictly newer than [currentVersion].
     */
    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = normalizeVersionParts(remoteVersion)
        val currentParts = normalizeVersionParts(currentVersion)
        if (remoteParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    internal fun normalizeVersionParts(raw: String): List<Int> {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return emptyList()

        // Prefer multi-segment semantic version anywhere in the string (e.g., "release-1.0.2", "Strike-v2.1.0-rc1")
        val dottedMatch = dottedVersionRegex.find(trimmed)?.value
        if (dottedMatch != null) {
            return dottedMatch.split(".").mapNotNull { it.toIntOrNull() }
        }

        // Fallback to single integer version (e.g., "v2", "build-5")
        val singleMatch = singleVersionRegex.find(trimmed)?.value
        if (singleMatch != null) {
            return listOfNotNull(singleMatch.toIntOrNull())
        }

        return emptyList()
    }

    internal fun extractVersionString(vararg candidates: String?): String {
        for (candidate in candidates) {
            val text = candidate?.trim().orEmpty()
            if (text.isEmpty()) continue
            dottedVersionRegex.find(text)?.value?.let { return it }
        }
        for (candidate in candidates) {
            val text = candidate?.trim().orEmpty()
            if (text.isEmpty()) continue
            singleVersionRegex.find(text)?.value?.let { return it }
        }
        return candidates.firstOrNull { !it.isNullOrBlank() }
            ?.trim()
            ?.removePrefix("v")
            ?.removePrefix("V")
            .orEmpty()
    }

    /**
     * Parses a GitHub Release JSON object (from /releases/latest) or JSON array (from /releases).
     * When given an array, skips drafts and selects the highest semantic version (breaking ties by APK asset presence).
     */
    fun parseReleaseJson(rawJson: String): GitHubReleaseInfo? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return null
        return when {
            trimmed.startsWith("[") -> {
                val arr = JSONArray(trimmed)
                val candidates = mutableListOf<GitHubReleaseInfo>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optBoolean("draft", false)) continue
                    parseReleaseObject(obj)?.let { candidates.add(it) }
                }
                pickBestReleaseCandidate(candidates)
            }
            trimmed.startsWith("{") -> {
                val obj = JSONObject(trimmed)
                if (obj.optBoolean("draft", false)) return null
                parseReleaseObject(obj)
            }
            else -> null
        }
    }

    private fun parseReleaseObject(obj: JSONObject): GitHubReleaseInfo? {
        val tagName = obj.optString("tag_name", "").trim()
        if (tagName.isBlank()) return null

        val releaseName = obj.optString("name", tagName).ifBlank { tagName }
        val releaseNotes = obj.optString("body", "").trim()
        val rawHtmlUrl = obj.optString("html_url", GITHUB_RELEASES_URL).ifBlank { GITHUB_RELEASES_URL }
        val htmlUrl = if (isTrustedGitHubUrl(rawHtmlUrl)) rawHtmlUrl else GITHUB_RELEASES_URL

        var apkUrl: String? = null
        var apkFileName: String? = null
        var apkSize = 0L

        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            val apkAssets = mutableListOf<Triple<String, String, Long>>()
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val contentType = asset.optString("content_type", "")
                val dlUrl = asset.optString("browser_download_url", "").trim()
                val isApk = name.endsWith(".apk", ignoreCase = true) ||
                    contentType.equals("application/vnd.android.package-archive", ignoreCase = true) ||
                    dlUrl.substringBefore("?").endsWith(".apk", ignoreCase = true)
                if (isApk && isTrustedGitHubUrl(dlUrl)) {
                    val resolvedName = name.ifBlank { dlUrl.substringAfterLast("/").substringBefore("?") }
                    apkAssets.add(Triple(resolvedName, dlUrl, asset.optLong("size", 0L).coerceAtLeast(0L)))
                }
            }
            // Prefer non-debug release APK when multiple APKs exist
            val bestAsset = apkAssets.firstOrNull { !it.first.contains("debug", ignoreCase = true) }
                ?: apkAssets.firstOrNull()
            if (bestAsset != null) {
                apkFileName = bestAsset.first
                apkUrl = bestAsset.second
                apkSize = bestAsset.third
            }
        }

        val versionName = extractVersionString(tagName, releaseName, apkFileName)

        return GitHubReleaseInfo(
            tagName = tagName,
            versionName = versionName,
            releaseName = releaseName,
            releaseNotes = releaseNotes,
            htmlUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            apkFileName = apkFileName,
            apkSizeBytes = apkSize
        )
    }

    /**
     * Parses GitHub's Atom XML feed (`https://github.com/<owner>/<repo>/releases.atom`)
     * which does not share api.github.com's unauthenticated IP rate limit.
     */
    internal fun parseReleasesAtom(atomXml: String): List<GitHubReleaseInfo> {
        if (atomXml.isBlank() || !atomXml.contains("<entry")) return emptyList()
        val entryRegex = Regex("""<entry>([\s\S]*?)</entry>""")
        val linkRegex = Regex("""<link[^>]*href=["']([^"']+)["']""")
        val titleRegex = Regex("""<title[^>]*>([\s\S]*?)</title>""")
        val results = mutableListOf<GitHubReleaseInfo>()

        for (match in entryRegex.findAll(atomXml)) {
            val entryBlock = match.groupValues[1]
            val href = linkRegex.find(entryBlock)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val tagFromHref = href.substringAfter("/releases/tag/", "").substringBefore("?").substringBefore("#").trim()
            val decodedTag = try {
                java.net.URLDecoder.decode(tagFromHref, "UTF-8")
            } catch (_: Exception) {
                tagFromHref
            }
            if (decodedTag.isBlank()) continue

            val rawTitle = titleRegex.find(entryBlock)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val releaseName = decodeBasicXmlEntities(rawTitle).ifBlank { decodedTag }
            val versionName = extractVersionString(decodedTag, releaseName)
            val fallbackTagUrl = "$GITHUB_RELEASES_URL/tag/${encodePathSegment(decodedTag)}"
            val htmlUrl = if (isTrustedGitHubUrl(href)) href else fallbackTagUrl

            results.add(
                GitHubReleaseInfo(
                    tagName = decodedTag,
                    versionName = versionName,
                    releaseName = releaseName,
                    releaseNotes = "",
                    htmlUrl = htmlUrl,
                    apkDownloadUrl = null,
                    apkFileName = null,
                    apkSizeBytes = 0L
                )
            )
        }
        return results
    }

    /**
     * Parses APK download links from `https://github.com/<owner>/<repo>/releases/expanded_assets/<tag>`.
     */
    internal fun parseExpandedAssetsForApk(html: String): Pair<String, String>? {
        if (html.isBlank()) return null
        val hrefRegex = Regex(
            """href\s*=\s*["']([^"']*?/releases/download/[^"']+\.apk(?:\?[^"']*)?)["']""",
            RegexOption.IGNORE_CASE
        )
        val candidates = hrefRegex.findAll(html)
            .map { it.groupValues[1].trim() }
            .distinct()
            .mapNotNull { rawHref ->
                val fullUrl = when {
                    rawHref.startsWith("https://", ignoreCase = true) -> rawHref
                    rawHref.startsWith("/") -> "https://github.com$rawHref"
                    else -> return@mapNotNull null
                }
                if (!isTrustedGitHubUrl(fullUrl)) return@mapNotNull null
                val fileName = fullUrl.substringBefore("?").substringAfterLast("/")
                fileName to fullUrl
            }
            .toList()
        if (candidates.isEmpty()) return null
        return candidates.firstOrNull { !it.first.contains("debug", ignoreCase = true) }
            ?: candidates.first()
    }

    /**
     * Parses GitHub Tags JSON (`https://api.github.com/repos/<owner>/<repo>/tags`).
     */
    internal fun parseTagsJson(rawJson: String): GitHubReleaseInfo? {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) return null
        val arr = JSONArray(trimmed)
        val candidates = mutableListOf<GitHubReleaseInfo>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val tagName = obj.optString("name", "").trim()
            if (tagName.isBlank()) continue
            val versionName = extractVersionString(tagName)
            if (normalizeVersionParts(versionName).isEmpty()) continue
            val encodedTag = encodePathSegment(tagName)
            candidates.add(
                GitHubReleaseInfo(
                    tagName = tagName,
                    versionName = versionName,
                    releaseName = tagName,
                    releaseNotes = "",
                    htmlUrl = "$GITHUB_RELEASES_URL/tag/$encodedTag",
                    apkDownloadUrl = null,
                    apkFileName = null,
                    apkSizeBytes = 0L
                )
            )
        }
        return pickBestReleaseCandidate(candidates)
    }

    /**
     * Parses repository root contents JSON (`https://api.github.com/repos/<owner>/<repo>/contents`)
     * in case an APK file was committed directly to the repository branch.
     */
    internal fun parseRepoContentsForApk(rawJson: String): GitHubReleaseInfo? {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) return null
        val arr = JSONArray(trimmed)
        val candidates = mutableListOf<GitHubReleaseInfo>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val type = obj.optString("type", "")
            val name = obj.optString("name", "").trim()
            if (type == "file" && name.endsWith(".apk", ignoreCase = true)) {
                val dlUrl = obj.optString("download_url", "").trim()
                if (!isTrustedGitHubUrl(dlUrl)) continue
                val rawHtmlUrl = obj.optString("html_url", GITHUB_REPO_URL).ifBlank { GITHUB_REPO_URL }
                val htmlUrl = if (isTrustedGitHubUrl(rawHtmlUrl)) rawHtmlUrl else GITHUB_REPO_URL
                val size = obj.optLong("size", 0L).coerceAtLeast(0L)
                val versionName = extractVersionString(name)
                if (normalizeVersionParts(versionName).isEmpty()) continue
                candidates.add(
                    GitHubReleaseInfo(
                        tagName = "v$versionName",
                        versionName = versionName,
                        releaseName = name,
                        releaseNotes = "",
                        htmlUrl = htmlUrl,
                        apkDownloadUrl = dlUrl,
                        apkFileName = name,
                        apkSizeBytes = size
                    )
                )
            }
        }
        return pickBestReleaseCandidate(candidates)
    }

    private fun pickBestReleaseCandidate(candidates: List<GitHubReleaseInfo>): GitHubReleaseInfo? {
        if (candidates.isEmpty()) return null
        var best = candidates.first()
        for (candidate in candidates.drop(1)) {
            if (isNewerVersion(candidate.versionName, best.versionName)) {
                best = candidate
            } else if (!isNewerVersion(best.versionName, candidate.versionName)) {
                // Equal version: prefer candidate that includes an APK download URL
                if (best.apkDownloadUrl.isNullOrBlank() && !candidate.apkDownloadUrl.isNullOrBlank()) {
                    best = candidate
                }
            }
        }
        return best
    }

    private fun decodeBasicXmlEntities(text: String): String =
        text.replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")

    private fun encodePathSegment(segment: String): String =
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")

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
            val latestRes = fetchUrlResult(GITHUB_LATEST_RELEASE_API, accept = "application/vnd.github+json")
            if (latestRes == null) sawNetworkFailure = true
            else if (latestRes.code == 403 || latestRes.code == 429) sawRateLimit = true

            var bestRelease = latestRes?.takeIf { it.isSuccessful }?.body?.let { parseReleaseJson(it) }

            if ((bestRelease == null || bestRelease.apkDownloadUrl.isNullOrBlank()) && !sawRateLimit) {
                val listRes = fetchUrlResult(GITHUB_RELEASES_LIST_API, accept = "application/vnd.github+json")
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
                            bestRelease = pickBestReleaseCandidate(listOfNotNull(bestRelease, listBest))
                        }
                    }
                }
            }

            // Tier 2: Unthrottled GitHub Web Releases Atom Feed & /releases/latest Redirect
            if (bestRelease == null) {
                val atomRes = fetchUrlResult(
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
                        bestRelease = pickBestReleaseCandidate(atomCandidates)
                    }
                }
            }

            if (bestRelease == null) {
                val webLatestRes = fetchUrlResult(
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
                        java.net.URLDecoder.decode(tagFromRedirect, "UTF-8")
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
                val tagsRes = fetchUrlResult(GITHUB_TAGS_API, accept = "application/vnd.github+json")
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
                val contentsRes = fetchUrlResult(GITHUB_CONTENTS_API, accept = "application/vnd.github+json")
                if (contentsRes?.code == 403 || contentsRes?.code == 429) {
                    sawRateLimit = true
                } else if (contentsRes?.isSuccessful == true && !contentsRes.body.isNullOrBlank()) {
                    bestRelease = parseRepoContentsForApk(contentsRes.body)
                }
            }

            // Enrich release with APK download URL from expanded_assets if API skipped assets or came from Atom/Redirect/Tag
            if (bestRelease != null && bestRelease.apkDownloadUrl.isNullOrBlank()) {
                val encodedTag = encodePathSegment(bestRelease.tagName)
                val expandedUrl = "$GITHUB_RELEASES_URL/expanded_assets/$encodedTag"
                val expandedRes = fetchUrlResult(expandedUrl, accept = "text/html,*/*")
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

    private class DownloadProgressTracker(
        private val release: GitHubReleaseInfo,
        initialTotalBytes: Long,
        private val onEmit: (AppUpdateState.Downloading) -> Unit
    ) {
        private val downloadedBytes = AtomicLong(0L)
        private val emitLock = Any()
        @Volatile
        private var totalBytes: Long = initialTotalBytes
        private var lastEmitTimeMs: Long = 0L
        private var lastSampleTimeMs: Long = System.currentTimeMillis()
        private var lastSampleBytes: Long = 0L
        private var smoothedBps: Double = 0.0

        fun updateTotalBytes(total: Long) {
            if (total > 0L) totalBytes = total
        }

        fun emitInitial() {
            synchronized(emitLock) {
                val now = System.currentTimeMillis()
                lastEmitTimeMs = now
                lastSampleTimeMs = now
                val total = totalBytes
                onEmit(
                    AppUpdateState.Downloading(
                        release = release,
                        progress = if (total > 0L) 0f else -1f,
                        bytesDownloaded = 0L,
                        totalBytes = total,
                        bytesPerSecond = 0L
                    )
                )
            }
        }

        fun addBytesAndMaybeEmit(delta: Long, force: Boolean = false): Long {
            val totalDownloaded = if (delta > 0L) downloadedBytes.addAndGet(delta) else downloadedBytes.get()
            if (totalDownloaded > MAX_APK_DOWNLOAD_BYTES) {
                throw SecurityException("Downloaded APK exceeds maximum permitted size")
            }
            val now = System.currentTimeMillis()
            val total = totalBytes
            val isComplete = total > 0L && totalDownloaded >= total
            if (!force && !isComplete && now - lastEmitTimeMs < PROGRESS_EMIT_INTERVAL_MS) {
                return totalDownloaded
            }
            synchronized(emitLock) {
                val checkNow = System.currentTimeMillis()
                val latestTotal = totalBytes
                val completed = latestTotal > 0L && totalDownloaded >= latestTotal
                if (!force && !completed && checkNow - lastEmitTimeMs < PROGRESS_EMIT_INTERVAL_MS) {
                    return totalDownloaded
                }
                val dtMs = (checkNow - lastSampleTimeMs).coerceAtLeast(1L)
                if (dtMs >= 150L) {
                    val dBytes = (totalDownloaded - lastSampleBytes).coerceAtLeast(0L)
                    val instantBps = (dBytes * 1000.0) / dtMs.toDouble()
                    smoothedBps = if (smoothedBps <= 0.0) {
                        instantBps
                    } else {
                        smoothedBps * 0.55 + instantBps * 0.45
                    }
                    lastSampleTimeMs = checkNow
                    lastSampleBytes = totalDownloaded
                }
                lastEmitTimeMs = checkNow
                val progress = if (latestTotal > 0L) {
                    (totalDownloaded.toFloat() / latestTotal.toFloat()).coerceIn(0f, 1f)
                } else {
                    -1f
                }
                onEmit(
                    AppUpdateState.Downloading(
                        release = release,
                        progress = progress,
                        bytesDownloaded = totalDownloaded,
                        totalBytes = latestTotal,
                        bytesPerSecond = smoothedBps.toLong().coerceAtLeast(0L)
                    )
                )
            }
            return totalDownloaded
        }

        fun resetForFallback(newTotalBytes: Long) {
            synchronized(emitLock) {
                downloadedBytes.set(0L)
                totalBytes = newTotalBytes
                val now = System.currentTimeMillis()
                lastEmitTimeMs = now
                lastSampleTimeMs = now
                lastSampleBytes = 0L
                smoothedBps = 0.0
            }
        }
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
    ): DownloadOutcome {
        val tracker = DownloadProgressTracker(
            release = release,
            initialTotalBytes = release.apkSizeBytes,
            onEmit = onProgress
        )

        // Probe with 1-byte Range request so we simultaneously resolve CDN redirects,
        // verify Accept-Ranges / exact Content-Length, and avoid an extra round-trip
        // if the server answers 200 OK directly.
        val probeRequest = Request.Builder()
            .url(downloadUrl)
            .header("Range", "bytes=0-0")
            .header("Accept", "application/octet-stream")
            .header("Accept-Encoding", "identity")
            .header("User-Agent", "Obsidian-Android/1.0")
            .build()

        downloadClient.newCall(probeRequest).execute().use { response ->
            val resolvedUrl = response.request.url.toString()
            if (!urlValidator(resolvedUrl)) {
                return DownloadOutcome.HttpError(403)
            }

            if (response.code == 416) {
                // Range unsupported or empty range; close probe and perform single full GET below.
            } else if (!response.isSuccessful) {
                return DownloadOutcome.HttpError(response.code)
            } else if (response.code == 200) {
                val body = response.body ?: return DownloadOutcome.EmptyBody
                val totalBytes = body.contentLength().let { len ->
                    if (len > 0L) len else release.apkSizeBytes
                }
                if (totalBytes > MAX_APK_DOWNLOAD_BYTES) return DownloadOutcome.ExceedsMaxSize
                tracker.updateTotalBytes(totalBytes)
                tracker.emitInitial()
                streamResponseBodyToFile(body, partFile, tracker)
                return DownloadOutcome.Success
            } else if (response.code == 206) {
                val body = response.body ?: return DownloadOutcome.EmptyBody
                val contentRange = response.header("Content-Range").orEmpty()
                val totalFromRange = CONTENT_RANGE_TOTAL_REGEX.find(contentRange)
                    ?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                val totalBytes = if (totalFromRange > 0L) totalFromRange else release.apkSizeBytes
                if (totalBytes > MAX_APK_DOWNLOAD_BYTES) return DownloadOutcome.ExceedsMaxSize

                val probeBytes = body.bytes()
                if (probeBytes.size.toLong() > MAX_APK_DOWNLOAD_BYTES) {
                    return DownloadOutcome.ExceedsMaxSize
                }

                if (totalBytes >= MIN_PARALLEL_DOWNLOAD_BYTES && probeBytes.size == 1) {
                    tracker.updateTotalBytes(totalBytes)
                    tracker.emitInitial()
                    val parallelSucceeded = try {
                        downloadParallelSegments(
                            resolvedUrl = resolvedUrl,
                            partFile = partFile,
                            firstByte = probeBytes[0],
                            totalBytes = totalBytes,
                            urlValidator = urlValidator,
                            tracker = tracker
                        )
                        true
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        Log.w("AppUpdateManager", "Parallel range download fallback (${e.javaClass.simpleName})")
                        partFile.delete()
                        tracker.resetForFallback(totalBytes)
                        false
                    }
                    if (parallelSucceeded) {
                        return DownloadOutcome.Success
                    }
                } else if (totalBytes > 0L && probeBytes.size.toLong() == totalBytes) {
                    tracker.updateTotalBytes(totalBytes)
                    tracker.emitInitial()
                    FileOutputStream(partFile).use { out -> out.write(probeBytes) }
                    tracker.addBytesAndMaybeEmit(probeBytes.size.toLong(), force = true)
                    return DownloadOutcome.Success
                }
            }
        }

        // Single-stream buffered fallback (for 416 or if parallel range fallback triggered)
        return downloadSingleStream(
            downloadUrl = downloadUrl,
            partFile = partFile,
            release = release,
            urlValidator = urlValidator,
            tracker = tracker
        )
    }

    private suspend fun downloadParallelSegments(
        resolvedUrl: String,
        partFile: File,
        firstByte: Byte,
        totalBytes: Long,
        urlValidator: (String) -> Boolean,
        tracker: DownloadProgressTracker
    ) {
        RandomAccessFile(partFile, "rw").use { raf ->
            raf.setLength(totalBytes)
            raf.seek(0L)
            raf.write(byteArrayOf(firstByte))
        }
        tracker.addBytesAndMaybeEmit(1L, force = false)

        val remainingStart = 1L
        val remainingBytes = totalBytes - remainingStart
        val segmentSize = (remainingBytes + PARALLEL_SEGMENTS - 1L) / PARALLEL_SEGMENTS
        val ranges = ArrayList<Pair<Long, Long>>(PARALLEL_SEGMENTS)
        var cursor = remainingStart
        while (cursor < totalBytes) {
            val end = (cursor + segmentSize - 1L).coerceAtMost(totalBytes - 1L)
            ranges.add(cursor to end)
            cursor = end + 1L
        }

        coroutineScope {
            ranges.map { (segStart, segEnd) ->
                async(Dispatchers.IO) {
                    downloadSingleRangeWithRetry(
                        resolvedUrl = resolvedUrl,
                        partFile = partFile,
                        start = segStart,
                        end = segEnd,
                        urlValidator = urlValidator,
                        tracker = tracker
                    )
                }
            }.awaitAll()
        }
        tracker.addBytesAndMaybeEmit(0L, force = true)
    }

    private suspend fun downloadSingleRangeWithRetry(
        resolvedUrl: String,
        partFile: File,
        start: Long,
        end: Long,
        urlValidator: (String) -> Boolean,
        tracker: DownloadProgressTracker
    ) {
        var attemptStart = start
        var lastError: Exception? = null
        for (attempt in 0..2) {
            coroutineContext.ensureActive()
            if (attemptStart > end) return
            try {
                val request = Request.Builder()
                    .url(resolvedUrl)
                    .header("Range", "bytes=$attemptStart-$end")
                    .header("Accept", "application/octet-stream")
                    .header("Accept-Encoding", "identity")
                    .header("User-Agent", "Obsidian-Android/1.0")
                    .build()

                downloadClient.newCall(request).execute().use { response ->
                    val targetUrl = response.request.url.toString()
                    if (!urlValidator(targetUrl)) {
                        throw SecurityException("Untrusted redirect URL during segment download")
                    }
                    if (response.code != 206) {
                        throw IllegalStateException("Expected 206 Partial Content but got ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty range body")
                    val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                    var writeOffset = attemptStart
                    val expectedEndExclusive = end + 1L

                    body.byteStream().use { input ->
                        RandomAccessFile(partFile, "rw").use { raf ->
                            val channel = raf.channel
                            while (writeOffset < expectedEndExclusive) {
                                coroutineContext.ensureActive()
                                val maxToRead = (expectedEndExclusive - writeOffset)
                                    .coerceAtMost(buffer.size.toLong()).toInt()
                                val read = input.read(buffer, 0, maxToRead)
                                if (read == -1) break
                                val byteBuf = ByteBuffer.wrap(buffer, 0, read)
                                var writtenTotal = 0
                                while (byteBuf.hasRemaining()) {
                                    val w = channel.write(byteBuf, writeOffset + writtenTotal)
                                    writtenTotal += w
                                }
                                writeOffset += read
                                attemptStart = writeOffset
                                tracker.addBytesAndMaybeEmit(read.toLong(), force = false)
                            }
                        }
                    }

                    if (writeOffset < expectedEndExclusive) {
                        throw IllegalStateException("Truncated range segment ($writeOffset < $expectedEndExclusive)")
                    }
                }
                return
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Failed range segment $start-$end")
    }

    private suspend fun downloadSingleStream(
        downloadUrl: String,
        partFile: File,
        release: GitHubReleaseInfo,
        urlValidator: (String) -> Boolean,
        tracker: DownloadProgressTracker
    ): DownloadOutcome {
        val request = Request.Builder()
            .url(downloadUrl)
            .header("Accept", "application/octet-stream")
            .header("Accept-Encoding", "identity")
            .header("User-Agent", "Obsidian-Android/1.0")
            .build()

        downloadClient.newCall(request).execute().use { response ->
            val resolvedUrl = response.request.url.toString()
            if (!response.isSuccessful || !urlValidator(resolvedUrl)) {
                return DownloadOutcome.HttpError(if (!response.isSuccessful) response.code else 403)
            }
            val body = response.body ?: return DownloadOutcome.EmptyBody
            val totalBytes = body.contentLength().let { len ->
                if (len > 0L) len else release.apkSizeBytes
            }
            if (totalBytes > MAX_APK_DOWNLOAD_BYTES) {
                return DownloadOutcome.ExceedsMaxSize
            }
            tracker.updateTotalBytes(totalBytes)
            tracker.emitInitial()
            streamResponseBodyToFile(body, partFile, tracker)
        }
        return DownloadOutcome.Success
    }

    private suspend fun streamResponseBodyToFile(
        body: okhttp3.ResponseBody,
        partFile: File,
        tracker: DownloadProgressTracker
    ) {
        val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
        body.byteStream().use { input ->
            BufferedOutputStream(FileOutputStream(partFile), FILE_WRITE_BUFFER_BYTES).use { output ->
                while (true) {
                    coroutineContext.ensureActive()
                    val read = input.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    tracker.addBytesAndMaybeEmit(read.toLong(), force = false)
                }
                output.flush()
            }
        }
        tracker.addBytesAndMaybeEmit(0L, force = true)
    }

    sealed class ApkCompatibility {
        data object Compatible : ApkCompatibility()
        data class DifferentSignature(val installedSha1: String, val apkSha1: String) : ApkCompatibility()
        data class LowerVersionCode(val installedCode: Long, val apkCode: Long) : ApkCompatibility()
        data class PackageMismatch(val expectedPackage: String, val apkPackage: String) : ApkCompatibility()
        data object InvalidPackage : ApkCompatibility()
    }

    @Suppress("DEPRECATION")
    private fun extractPackageCertSha1(info: PackageInfo?): String? {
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
            MessageDigest.getInstance("SHA-1")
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
            if (apkPkg.isNotBlank() && apkPkg != context.packageName) {
                return@runCatching ApkCompatibility.PackageMismatch(context.packageName, apkPkg)
            }
            val installedInfo = pm.getPackageInfo(context.packageName, flags)
            val installedCode = extractVersionCode(installedInfo)
            val apkCode = extractVersionCode(archiveInfo)
            if (apkCode in 1 until installedCode) {
                return@runCatching ApkCompatibility.LowerVersionCode(installedCode, apkCode)
            }
            val installedSha1 = extractPackageCertSha1(installedInfo)
            val apkSha1 = extractPackageCertSha1(archiveInfo)
            if (!installedSha1.isNullOrBlank() && !apkSha1.isNullOrBlank() && installedSha1 != apkSha1) {
                return@runCatching ApkCompatibility.DifferentSignature(installedSha1, apkSha1)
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
        if (!isTrustedGitHubUrl(url)) return false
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

    private fun fetchUrlResult(
        url: String,
        accept: String = "application/vnd.github+json"
    ): FetchResult? {
        if (!isTrustedGitHubUrl(url)) return null
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", accept)
                .header("User-Agent", "Obsidian-Android/1.0")
                .build()
            metadataClient.newCall(request).execute().use { response ->
                val resolvedUrl = response.request.url.toString()
                if (!isTrustedGitHubUrl(resolvedUrl)) return null
                val bodyString = if (response.isSuccessful) {
                    val body = response.body
                    val contentLen = body?.contentLength() ?: -1L
                    if (contentLen > MAX_METADATA_BYTES) return null
                    body?.byteStream()?.use { stream ->
                        val limited = ByteArray(8192)
                        val out = java.io.ByteArrayOutputStream()
                        var total = 0L
                        while (true) {
                            val n = stream.read(limited)
                            if (n == -1) break
                            total += n
                            if (total > MAX_METADATA_BYTES) return null
                            out.write(limited, 0, n)
                        }
                        out.toString(Charsets.UTF_8.name())
                    }
                } else {
                    null
                }
                FetchResult(
                    code = response.code,
                    body = bodyString,
                    finalUrl = resolvedUrl
                )
            }
        } catch (e: Exception) {
            Log.w("AppUpdateManager", "Network fetch failed (${e.javaClass.simpleName})")
            null
        }
    }
}
