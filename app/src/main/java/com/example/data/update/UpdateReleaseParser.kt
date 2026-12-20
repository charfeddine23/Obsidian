package com.example.data.update

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

internal object UpdateReleaseParser {

    private val dottedVersionRegex = Regex("""\d+(?:\.\d+)+""")
    private val singleVersionRegex = Regex("""\d+""")

    private val TRUSTED_GITHUB_HOSTS = setOf(
        "github.com",
        "api.github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com",
        "github-releases.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "codeload.github.com"
    )

    fun isTrustedGitHubUrl(rawUrl: String?): Boolean {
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

    fun normalizeVersionParts(raw: String): List<Int> {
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

    fun extractVersionString(vararg candidates: String?): String {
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
        val rawHtmlUrl = obj.optString("html_url", AppUpdateManager.GITHUB_RELEASES_URL)
            .ifBlank { AppUpdateManager.GITHUB_RELEASES_URL }
        val htmlUrl = if (isTrustedGitHubUrl(rawHtmlUrl)) rawHtmlUrl else AppUpdateManager.GITHUB_RELEASES_URL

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
    fun parseReleasesAtom(atomXml: String): List<GitHubReleaseInfo> {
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
                URLDecoder.decode(tagFromHref, "UTF-8")
            } catch (_: Exception) {
                tagFromHref
            }
            if (decodedTag.isBlank()) continue

            val rawTitle = titleRegex.find(entryBlock)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val releaseName = decodeBasicXmlEntities(rawTitle).ifBlank { decodedTag }
            val versionName = extractVersionString(decodedTag, releaseName)
            val fallbackTagUrl = "${AppUpdateManager.GITHUB_RELEASES_URL}/tag/${encodePathSegment(decodedTag)}"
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
    fun parseExpandedAssetsForApk(html: String): Pair<String, String>? {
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
    fun parseTagsJson(rawJson: String): GitHubReleaseInfo? {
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
                    htmlUrl = "${AppUpdateManager.GITHUB_RELEASES_URL}/tag/$encodedTag",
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
    fun parseRepoContentsForApk(rawJson: String): GitHubReleaseInfo? {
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
                val rawHtmlUrl = obj.optString("html_url", AppUpdateManager.GITHUB_REPO_URL)
                    .ifBlank { AppUpdateManager.GITHUB_REPO_URL }
                val htmlUrl = if (isTrustedGitHubUrl(rawHtmlUrl)) rawHtmlUrl else AppUpdateManager.GITHUB_REPO_URL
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

    fun pickBestReleaseCandidate(candidates: List<GitHubReleaseInfo>): GitHubReleaseInfo? {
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

    fun encodePathSegment(segment: String): String =
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")

    private fun decodeBasicXmlEntities(text: String): String =
        text.replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
}
