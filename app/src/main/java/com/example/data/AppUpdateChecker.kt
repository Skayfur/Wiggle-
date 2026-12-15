package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.util.Locale

data class GitHubReleaseInfo(
    val tagName: String,
    val normalizedVersion: String,
    val title: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val publishedAt: String,
    val isPrerelease: Boolean = false,
    val apkAssetName: String? = null,
    val apkAssetSizeBytes: Long = 0L
)

sealed class AppUpdateCheckResult {
    data class UpdateAvailable(
        val currentVersion: String,
        val release: GitHubReleaseInfo
    ) : AppUpdateCheckResult()

    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String,
        val releasePageUrl: String
    ) : AppUpdateCheckResult()

    data class NoReleasesYet(
        val currentVersion: String,
        val releasesPageUrl: String
    ) : AppUpdateCheckResult()

    data class Error(val message: String) : AppUpdateCheckResult()
}

/**
 * Pure-JVM semantic version comparison and strict GitHub URL validation for the official
 * Wiggle repository (`https://github.com/Skayfur/Wiggle-`).
 *
 * Google Play compliant: checks release metadata over HTTPS and opens the verified official
 * GitHub release page in the user's browser rather than downloading/installing APKs in-app.
 */
object GitHubReleaseValidator {
    const val REPO_OWNER = "Skayfur"
    const val REPO_NAME = "Wiggle-"
    const val REPO_URL = "https://github.com/$REPO_OWNER/$REPO_NAME"
    const val RELEASES_PAGE_URL = "$REPO_URL/releases"
    const val API_LATEST_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    const val API_LIST_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=1"

    private val versionCoreRegex = Regex("""\d+(?:\.\d+)*""")

    fun normalizeVersion(raw: String): String {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").trim()
        return versionCoreRegex.find(cleaned)?.value ?: cleaned
    }

    /**
     * Compares two version strings numerically segment-by-segment.
     * Returns `< 0` if [current] < [remote], `0` if equal, `> 0` if [current] > [remote].
     * A pre-release suffix (e.g. `1.2-beta`) is considered older than the matching final (`1.2`).
     */
    fun compareVersions(current: String, remote: String): Int {
        val cNorm = normalizeVersion(current)
        val rNorm = normalizeVersion(remote)
        val cParts = cNorm.split('.').map { it.toIntOrNull() ?: 0 }
        val rParts = rNorm.split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(cParts.size, rParts.size)
        for (i in 0 until maxLen) {
            val cv = cParts.getOrElse(i) { 0 }
            val rv = rParts.getOrElse(i) { 0 }
            if (cv != rv) return cv.compareTo(rv)
        }
        val cPre = current.contains('-')
        val rPre = remote.contains('-')
        return when {
            cPre && !rPre -> -1
            !cPre && rPre -> 1
            else -> 0
        }
    }

    fun isUpdateNewer(current: String, remote: String): Boolean {
        val rNorm = normalizeVersion(remote)
        if (rNorm.isBlank()) return false
        return compareVersions(current, remote) < 0
    }

    /**
     * Validates that a release page link points strictly to the official Wiggle repository
     * on `https://github.com/Skayfur/Wiggle-`.
     */
    fun sanitizeOfficialReleaseUrl(rawUrl: String?): String {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 512) return RELEASES_PAGE_URL
        if (trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }) {
            return RELEASES_PAGE_URL
        }
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return RELEASES_PAGE_URL
        if (!"https".equals(uri.scheme, ignoreCase = true)) return RELEASES_PAGE_URL
        if (uri.userInfo != null || uri.rawUserInfo != null) return RELEASES_PAGE_URL
        if (uri.port != -1 && uri.port != 443) return RELEASES_PAGE_URL
        val host = uri.host?.lowercase(Locale.US) ?: return RELEASES_PAGE_URL
        if (host != "github.com") return RELEASES_PAGE_URL
        val path = uri.rawPath.orEmpty()
        val expectedPrefix = "/$REPO_OWNER/$REPO_NAME".lowercase(Locale.US)
        val lowerPath = path.lowercase(Locale.US)
        if (lowerPath != expectedPrefix && !lowerPath.startsWith("$expectedPrefix/")) {
            return RELEASES_PAGE_URL
        }
        if (path.contains("..")) return RELEASES_PAGE_URL
        return uri.toASCIIString()
    }

    fun parseReleaseJson(jsonObj: JSONObject): GitHubReleaseInfo? {
        val tag = jsonObj.optString("tag_name", "").trim()
        if (tag.isBlank()) return null
        val normalized = normalizeVersion(tag)
        val name = jsonObj.optString("name", "").trim().ifBlank { tag }
        val body = jsonObj.optString("body", "").trim().take(2000)
        val htmlUrl = sanitizeOfficialReleaseUrl(jsonObj.optString("html_url", ""))
        val published = jsonObj.optString("published_at", "").trim().take(10)
        val prerelease = jsonObj.optBoolean("prerelease", false)

        var apkName: String? = null
        var apkSize = 0L
        val assets = jsonObj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "").trim()
                if (assetName.endsWith(".apk", ignoreCase = true)) {
                    apkName = assetName
                    apkSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                    break
                }
            }
        }
        return GitHubReleaseInfo(
            tagName = tag,
            normalizedVersion = normalized,
            title = name,
            releaseNotes = body,
            releasePageUrl = htmlUrl,
            publishedAt = published,
            isPrerelease = prerelease,
            apkAssetName = apkName,
            apkAssetSizeBytes = apkSize
        )
    }
}

object AppUpdateChecker {
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val MAX_RESPONSE_BYTES = 256 * 1024

    suspend fun checkLatestRelease(currentVersionName: String): AppUpdateCheckResult =
        withContext(Dispatchers.IO) {
            try {
                val (latestCode, latestBody) = fetchGitHubApiJson(GitHubReleaseValidator.API_LATEST_URL)
                val releaseObj: JSONObject? = when {
                    latestCode in 200..299 && latestBody != null -> {
                        runCatching { JSONObject(latestBody) }.getOrNull()
                    }
                    latestCode == 404 -> {
                        // Repository may only have pre-releases or no published releases yet
                        val (listCode, listBody) = fetchGitHubApiJson(GitHubReleaseValidator.API_LIST_URL)
                        if (listCode in 200..299 && listBody != null) {
                            val arr = runCatching { JSONArray(listBody) }.getOrNull()
                            if (arr != null && arr.length() > 0) arr.optJSONObject(0) else null
                        } else if (listCode == 404) {
                            null
                        } else {
                            return@withContext AppUpdateCheckResult.Error("HTTP $listCode")
                        }
                    }
                    else -> {
                        return@withContext AppUpdateCheckResult.Error("HTTP $latestCode")
                    }
                }

                if (releaseObj == null) {
                    return@withContext AppUpdateCheckResult.NoReleasesYet(
                        currentVersion = currentVersionName,
                        releasesPageUrl = GitHubReleaseValidator.RELEASES_PAGE_URL
                    )
                }

                val release = GitHubReleaseValidator.parseReleaseJson(releaseObj)
                    ?: return@withContext AppUpdateCheckResult.NoReleasesYet(
                        currentVersion = currentVersionName,
                        releasesPageUrl = GitHubReleaseValidator.RELEASES_PAGE_URL
                    )

                if (GitHubReleaseValidator.isUpdateNewer(currentVersionName, release.tagName)) {
                    AppUpdateCheckResult.UpdateAvailable(
                        currentVersion = currentVersionName,
                        release = release
                    )
                } else {
                    AppUpdateCheckResult.UpToDate(
                        currentVersion = currentVersionName,
                        latestVersion = release.normalizedVersion.ifBlank { release.tagName },
                        releasePageUrl = release.releasePageUrl
                    )
                }
            } catch (e: Exception) {
                AppUpdateCheckResult.Error(e.localizedMessage ?: "Network error")
            }
        }

    private fun fetchGitHubApiJson(urlString: String): Pair<Int, String?> {
        val url = URL(urlString)
        if (!"https".equals(url.protocol, ignoreCase = true) ||
            !url.host.equals("api.github.com", ignoreCase = true)
        ) {
            throw SecurityException("Blocked non-GitHub API host")
        }
        val addrs = InetAddress.getAllByName(url.host)
        if (addrs.isEmpty() || addrs.any { !PinterestUrlValidator.isSafePublicAddress(it) }) {
            throw SecurityException("Blocked unsafe network address")
        }
        val conn = (url.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "Wiggle-Android-App")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                code to null
            } else {
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                var total = 0
                conn.inputStream.use { input ->
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        val allowed = (MAX_RESPONSE_BYTES - total).coerceAtMost(read)
                        if (allowed > 0) {
                            out.write(buf, 0, allowed)
                            total += allowed
                        }
                        if (total >= MAX_RESPONSE_BYTES) break
                    }
                }
                code to out.toString(Charsets.UTF_8.name())
            }
        } finally {
            conn.disconnect()
        }
    }
}
