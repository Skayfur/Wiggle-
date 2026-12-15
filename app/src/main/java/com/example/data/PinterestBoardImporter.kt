package com.example.data

import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Collections
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

enum class PinterestFailureReason {
    INVALID_URL,
    UNSAFE_HOST_OR_NETWORK,
    HTTP_ERROR,
    NO_IMAGES_FOUND
}

class PinterestImportException(val reason: PinterestFailureReason) : Exception(reason.name)

enum class PinterestImportPhase {
    SCANNING,
    DOWNLOADING,
    SAVING
}

data class PinterestImportProgress(
    val phase: PinterestImportPhase,
    val completed: Int = 0,
    val total: Int = 0,
    val pagesLoaded: Int = 0
) {
    val fraction: Float?
        get() = if (phase == PinterestImportPhase.DOWNLOADING && total > 0) {
            (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
}

data class PinterestBoardDownload(
    val boardTitle: String?,
    val downloadedFiles: List<File>
)

data class PinterestBoardFeedMeta(
    val boardId: String?,
    val sectionId: String?,
    val boardPath: String?,
    val initialBookmarks: List<String> = emptyList()
)

data class PinterestResourcePage(
    val imageUrls: List<String>,
    val nextBookmark: String?
)

object PinterestUrlValidator {
    const val MAX_BOARD_IMAGES_CAP = 300
    const val DEFAULT_MAX_BOARD_IMAGES = 250

    private val countrySubdomainRegex = Regex("^[a-z]{2,5}\\.pinterest\\.com$")
    private val pinimgSubdomainRegex = Regex("^[a-z0-9-]{1,24}\\.pinimg\\.com$")
    private val ipv4LiteralRegex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
    private val hexIpv4Regex = Regex("^0x[0-9a-f]+$", RegexOption.IGNORE_CASE)
    private val numericIdRegex = Regex("""^\d{5,26}$""")

    private val unescapedImgRegex = Regex(
        """https://([a-z0-9-]+\.pinimg\.com)/(originals|\d+x(?:\d+)?(?:_RS)?)/([A-Za-z0-9/_\-.]+\.(?:jpg|jpeg|png|webp|gif))""",
        RegexOption.IGNORE_CASE
    )

    private val ogTitleRegex = Regex(
        """<meta[^>]+property=["']og:title["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )
    private val ogTitleReversedRegex = Regex(
        """<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:title["']""",
        RegexOption.IGNORE_CASE
    )
    private val htmlTitleRegex = Regex(
        """<title[^>]*>([^<]+)</title>""",
        RegexOption.IGNORE_CASE
    )
    private val rssItemRegex = Regex("""<item\b[^>]*>([\s\S]*?)</item>""", RegexOption.IGNORE_CASE)
    private val rssChannelTitleRegex = Regex(
        """<channel\b[^>]*>[\s\S]*?<title>(?:<!\[CDATA\[)?([\s\S]*?)(?:\]\]>)?</title>""",
        RegexOption.IGNORE_CASE
    )
    private val pwsScriptRegex = Regex(
        """<script[^>]+(?:id=["'](?:__PWS_DATA__|__PWS_INITIAL_PROPS__)["']|type=["']application/json["'])[^>]*>([\s\S]*?)</script>""",
        RegexOption.IGNORE_CASE
    )
    private val boardIdFieldRegex = Regex(
        """"(?:board_id|boardId)"\s*:\s*"?(\d{5,26})"?""",
        RegexOption.IGNORE_CASE
    )
    private val boardObjectIdRegex = Regex(
        """"board"\s*:\s*\{[^{}]{0,320}"id"\s*:\s*"?(\d{5,26})"?""",
        RegexOption.IGNORE_CASE
    )
    private val entityIdBoardRegex = Regex(
        """"entityId"\s*:\s*"?(\d{5,26})"?""",
        RegexOption.IGNORE_CASE
    )
    private val relayBoardIdRegex = Regex(
        """"(?:v3GetBoard|BoardPage|BoardHeader)[^"]*"[^{}]{0,260}"(?:entityId|id|board_id|boardId)"\s*:\s*"?(\d{5,26})"?""",
        RegexOption.IGNORE_CASE
    )
    private val sectionIdFieldRegex = Regex(
        """"(?:section_id|sectionId)"\s*:\s*"?(\d{5,26})"?""",
        RegexOption.IGNORE_CASE
    )
    private val bookmarksArrayRegex = Regex(
        """"bookmarks"\s*:\s*\[([^\]]{1,6000})\]"""
    )
    private val singleBookmarkRegex = Regex(
        """"bookmark"\s*:\s*"([^"]{6,2500})""""
    )
    private val endCursorRegex = Regex(
        """"endCursor"\s*:\s*"([^"]{6,2500})""""
    )
    private val quotedStringRegex = Regex(""""([^"]+)"""")

    private val relatedCutoffMarkers = listOf(
        "\"BoardRelatedPinsResource\"",
        "\"RelatedModulesResource\"",
        "\"MoreIdeasResource\"",
        "\"RelatedInterestsResource\"",
        "data-test-id=\"more-ideas\"",
        "data-test-id=\"related-pins\"",
        "data-test-id=\"board-related-pins\""
    )

    private val excludedUrlKeysRegex = Regex(
        """"(?:image_small_url|image_medium_url|image_large_url|image_xlarge_url|profile_image_url|thumbnail_url|image_cover_url|cover_images|avatar|creator_avatar|user_avatar)"\s*:\s*""",
        RegexOption.IGNORE_CASE
    )

    private val hashFilenameRegex = Regex("""^[0-9a-f]{16,}$""", RegexOption.IGNORE_CASE)

    private val reservedPathRoots = setOf(
        "pin", "search", "ideas", "today", "explore", "settings", "login", "signup", "_", "resource"
    )

    fun parseValidatedPinterestPageUrl(rawUrl: String): URL? =
        parseValidatedHttpsUrl(rawUrl, maxLength = 4096) { host -> isAllowedPinterestPageHost(host) }

    fun parseValidatedPinimgUrl(rawUrl: String): URL? =
        parseValidatedHttpsUrl(rawUrl, maxLength = 1024) { host -> isAllowedPinimgHost(host) }

    fun buildPublicBoardRssUrl(boardPageUrl: URL): URL? {
        val host = normalizeHost(boardPageUrl.host ?: return null) ?: return null
        if (!isAllowedPinterestPageHost(host) || host == "pin.it") return null
        val segments = boardPageUrl.path
            ?.split('/')
            ?.filter { it.isNotBlank() }
            ?: return null
        if (segments.size < 2) return null
        val user = segments[0]
        val boardSlug = segments[1].removeSuffix(".rss").removeSuffix(".html")
        if (user.lowercase(Locale.US) in reservedPathRoots || boardSlug.isBlank()) return null
        if (segments.size > 2 && segments[2].lowercase(Locale.US) !in setOf("pins")) {
            return null
        }
        return parseValidatedPinterestPageUrl("https://$host/$user/$boardSlug.rss")
    }

    fun extractBoardFeedMeta(html: String, boardPageUrl: URL): PinterestBoardFeedMeta {
        val segments = boardPageUrl.path
            ?.split('/')
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val isBoardLikePath = segments.size >= 2 && segments[0].lowercase(Locale.US) !in reservedPathRoots
        val boardPath = if (isBoardLikePath) {
            val clean = segments.take(3).mapIndexed { idx, seg ->
                if (idx == 1) seg.removeSuffix(".rss").removeSuffix(".html") else seg
            }
            if (clean.size == 3 && clean[2].equals("pins", ignoreCase = true)) {
                "/${clean[0]}/${clean[1]}/"
            } else {
                "/${clean.joinToString("/")}/"
            }
        } else null
        val hasSectionSegment = isBoardLikePath &&
            segments.size >= 3 &&
            !segments[2].equals("pins", ignoreCase = true)

        var boardId: String? = null
        var sectionId: String? = null
        val bookmarks = LinkedHashSet<String>()

        val resourceKeys = listOf("\"BoardSectionPinsResource\"", "\"BoardFeedResource\"", "\"BoardResource\"")
        pwsScriptRegex.findAll(html).forEach { scriptMatch ->
            val json = unescapeSlashes(scriptMatch.groupValues[1])
            for (rKey in resourceKeys) {
                var from = 0
                while (true) {
                    val idx = json.indexOf(rKey, startIndex = from)
                    if (idx < 0) break
                    val slice = extractBalancedJsonContainerAfter(json, idx + rKey.length)
                    if (slice != null) {
                        if (boardId == null) {
                            boardId = boardIdFieldRegex.find(slice)?.groupValues?.getOrNull(1)
                                ?: boardObjectIdRegex.find(slice)?.groupValues?.getOrNull(1)
                                ?: if (rKey == "\"BoardResource\"") {
                                    Regex(""""type"\s*:\s*"board"[^{}]{0,280}"id"\s*:\s*"?(\d{5,26})"?""").find(slice)?.groupValues?.getOrNull(1)
                                        ?: Regex(""""id"\s*:\s*"?(\d{5,26})"?[^{}]{0,280}"type"\s*:\s*"board"""").find(slice)?.groupValues?.getOrNull(1)
                                } else null
                        }
                        if (hasSectionSegment && sectionId == null && rKey == "\"BoardSectionPinsResource\"") {
                            sectionId = sectionIdFieldRegex.find(slice)?.groupValues?.getOrNull(1)
                        }
                        if (rKey == "\"BoardFeedResource\"" || (hasSectionSegment && rKey == "\"BoardSectionPinsResource\"")) {
                            bookmarksArrayRegex.findAll(slice).forEach { bmMatch ->
                                quotedStringRegex.findAll(bmMatch.groupValues[1]).forEach { qm ->
                                    val token = qm.groupValues[1].trim()
                                    if (isValidBookmark(token)) bookmarks.add(token)
                                }
                            }
                            singleBookmarkRegex.findAll(slice).forEach { sbm ->
                                val token = sbm.groupValues[1].trim()
                                if (isValidBookmark(token)) bookmarks.add(token)
                            }
                            endCursorRegex.findAll(slice).forEach { ecm ->
                                val token = ecm.groupValues[1].trim()
                                if (isValidBookmark(token)) bookmarks.add(token)
                            }
                        }
                    }
                    from = idx + rKey.length
                }
            }
            if (boardId == null && isBoardLikePath) {
                boardId = relayBoardIdRegex.find(json)?.groupValues?.getOrNull(1)
            }
        }

        if (boardId == null) {
            val normalized = unescapeSlashes(html)
            boardId = boardIdFieldRegex.find(normalized)?.groupValues?.getOrNull(1)
                ?: boardObjectIdRegex.find(normalized)?.groupValues?.getOrNull(1)
                ?: if (isBoardLikePath) {
                    relayBoardIdRegex.find(normalized)?.groupValues?.getOrNull(1)
                        ?: run {
                            val bResIdx = normalized.indexOf("\"BoardPage\"")
                            if (bResIdx >= 0) {
                                val window = normalized.substring(bResIdx, (bResIdx + 2400).coerceAtMost(normalized.length))
                                entityIdBoardRegex.find(window)?.groupValues?.getOrNull(1)
                            } else null
                        }
                } else null
        }
        if (hasSectionSegment && sectionId == null) {
            sectionId = sectionIdFieldRegex.find(unescapeSlashes(html))?.groupValues?.getOrNull(1)
        }

        return PinterestBoardFeedMeta(
            boardId = boardId?.takeIf { numericIdRegex.matches(it) },
            sectionId = sectionId?.takeIf { numericIdRegex.matches(it) },
            boardPath = boardPath,
            initialBookmarks = bookmarks.toList()
        )
    }

    fun extractBoardUsernameAndSlug(boardPageUrl: URL): Pair<String, String>? {
        val segments = boardPageUrl.path
            ?.split('/')
            ?.filter { it.isNotBlank() }
            ?: return null
        if (segments.size < 2) return null
        val username = segments[0].trim()
        val slug = segments[1].removeSuffix(".rss").removeSuffix(".html").trim()
        if (username.isEmpty() || slug.isEmpty()) return null
        if (username.lowercase(Locale.US) in reservedPathRoots) return null
        return username to slug
    }

    fun buildBoardResourceUrl(
        boardPageUrl: URL,
        username: String,
        slug: String,
        forceWwwHost: Boolean = false
    ): URL? {
        val rawHost = normalizeHost(boardPageUrl.host ?: return null) ?: return null
        if (!isAllowedPinterestPageHost(rawHost) || rawHost == "pin.it") return null
        val host = if (forceWwwHost || rawHost == "m.pinterest.com") "www.pinterest.com" else rawHost
        val sourceUrl = "/$username/$slug/"
        val options = JSONObject()
            .put("username", username)
            .put("slug", slug)
            .put("field_set_key", "detailed")
        val payload = JSONObject()
            .put("options", options)
            .put("context", JSONObject())
            .toString()
        val encodedSource = URLEncoder.encode(sourceUrl, "UTF-8")
        val encodedData = URLEncoder.encode(payload, "UTF-8")
        return parseValidatedPinterestPageUrl(
            "https://$host/resource/BoardResource/get/?source_url=$encodedSource&data=$encodedData"
        )
    }

    fun parseBoardIdFromBoardResourceJson(jsonText: String): String? {
        if (jsonText.isBlank()) return null
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val data = root.optJSONObject("resource_response")?.optJSONObject("data") ?: return null
        if (data.isNull("id")) return null
        val id = data.optString("id", "").trim()
        return id.takeIf { numericIdRegex.matches(it) }
    }

    fun buildBoardFeedResourceUrl(
        boardPageUrl: URL,
        meta: PinterestBoardFeedMeta,
        bookmark: String? = null,
        pageSize: Int = 25,
        forceWwwHost: Boolean = false
    ): URL? {
        val rawHost = normalizeHost(boardPageUrl.host ?: return null) ?: return null
        if (!isAllowedPinterestPageHost(rawHost) || rawHost == "pin.it") return null
        val host = if (forceWwwHost || rawHost == "m.pinterest.com") "www.pinterest.com" else rawHost
        val sourceUrl = meta.boardPath ?: return null
        val safePageSize = pageSize.coerceIn(10, 100)

        val options = JSONObject()
        val endpoint = if (meta.sectionId != null) {
            options.put("section_id", meta.sectionId)
            options.put("currentFilter", -1)
            options.put("field_set_key", "react_grid_pin")
            options.put("is_own_profile_pins", false)
            options.put("page_size", safePageSize)
            options.put("redux_normalize_feed", true)
            "BoardSectionPinsResource"
        } else {
            val boardId = meta.boardId ?: return null
            options.put("board_id", boardId)
            options.put("board_url", sourceUrl)
            options.put("currentFilter", -1)
            options.put("field_set_key", "react_grid_pin")
            options.put("filter_section_pins", false)
            options.put("sort", "default")
            options.put("layout", "default")
            options.put("page_size", safePageSize)
            options.put("redux_normalize_feed", true)
            "BoardFeedResource"
        }
        if (bookmark != null && isValidBookmark(bookmark)) {
            options.put("bookmarks", JSONArray().put(bookmark))
        }
        val payload = JSONObject()
            .put("options", options)
            .put("context", JSONObject())
            .toString()

        val encodedSource = URLEncoder.encode(sourceUrl, "UTF-8")
        val encodedData = URLEncoder.encode(payload, "UTF-8")
        return parseValidatedPinterestPageUrl(
            "https://$host/resource/$endpoint/get/?source_url=$encodedSource&data=$encodedData"
        )
    }

    fun parseBoardFeedResourceJson(jsonText: String): PinterestResourcePage {
        if (jsonText.isBlank()) return PinterestResourcePage(emptyList(), null)
        val root = runCatching { JSONObject(jsonText) }.getOrNull()
            ?: return PinterestResourcePage(emptyList(), null)
        val resourceResp = root.optJSONObject("resource_response")
            ?: return PinterestResourcePage(emptyList(), null)
        val dataArr = resourceResp.optJSONArray("data")
        val bestByAsset = LinkedHashMap<String, Pair<Int, String>>()

        if (dataArr != null) {
            for (i in 0 until dataArr.length()) {
                val pin = dataArr.optJSONObject(i) ?: continue
                if (pin.optBoolean("is_promoted", false) || pin.optBoolean("is_ad", false)) continue
                val type = pin.optString("type", "").lowercase(Locale.US)
                if (type.isNotEmpty() && type != "pin") continue
                val bestUrl = extractBestImageUrlFromPinJson(pin) ?: continue
                val match = unescapedImgRegex.find(bestUrl) ?: continue
                val host = match.groupValues[1].lowercase(Locale.US)
                if (!isAllowedPinimgHost(host)) continue
                val sizeToken = match.groupValues[2]
                val assetPath = match.groupValues[3]
                if (isExcludedAssetOrSize(assetPath, sizeToken)) continue
                val rank = sizeRank(sizeToken, assetPath)
                val key = canonicalAssetKey(assetPath)
                val existing = bestByAsset[key]
                if (existing == null || rank > existing.first) {
                    bestByAsset[key] = rank to "https://$host/$sizeToken/$assetPath"
                }
            }
        }

        val respBookmark = if (resourceResp.isNull("bookmark")) "" else resourceResp.optString("bookmark", "").trim()
        val optBookmarksArr = root.optJSONObject("resource")
            ?.optJSONObject("options")
            ?.optJSONArray("bookmarks")
        val optBookmark = if (optBookmarksArr != null && optBookmarksArr.length() > 0 && !optBookmarksArr.isNull(0)) {
            optBookmarksArr.optString(0, "").trim()
        } else ""
        val nextBookmark = when {
            isValidBookmark(respBookmark) -> respBookmark
            isValidBookmark(optBookmark) -> optBookmark
            else -> null
        }

        return PinterestResourcePage(
            imageUrls = bestByAsset.values.map { it.second },
            nextBookmark = nextBookmark
        )
    }

    private fun extractBestImageUrlFromPinJson(pin: JSONObject): String? {
        val images = pin.optJSONObject("images") ?: return null
        val preferredKeys = listOf("orig", "1200x", "736x", "564x", "474x", "236x")
        // First pass: always prefer an animated .gif asset when Pinterest provides one
        for (k in preferredKeys) {
            val u = images.optJSONObject(k)?.optString("url", "")?.trim().orEmpty()
            if (u.startsWith("https://", ignoreCase = true) &&
                u.lowercase(Locale.US).endsWith(".gif") &&
                unescapedImgRegex.containsMatchIn(u)
            ) {
                return u
            }
        }
        val gifScanKeys = images.keys()
        while (gifScanKeys.hasNext()) {
            val k = gifScanKeys.next()
            val u = images.optJSONObject(k)?.optString("url", "")?.trim().orEmpty()
            val m = unescapedImgRegex.find(u) ?: continue
            if (m.groupValues[3].lowercase(Locale.US).endsWith(".gif") &&
                !isExcludedAssetOrSize(m.groupValues[3], m.groupValues[2])
            ) {
                return u
            }
        }
        for (k in preferredKeys) {
            val u = images.optJSONObject(k)?.optString("url", "")?.trim().orEmpty()
            if (u.startsWith("https://", ignoreCase = true) && unescapedImgRegex.containsMatchIn(u)) {
                return u
            }
        }
        var bestRank = -1
        var bestUrl: String? = null
        val keys = images.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val obj = images.optJSONObject(k) ?: continue
            val u = obj.optString("url", "").trim()
            val m = unescapedImgRegex.find(u) ?: continue
            val sizeTok = m.groupValues[2]
            if (isExcludedAssetOrSize(m.groupValues[3], sizeTok)) continue
            val r = sizeRank(sizeTok, m.groupValues[3])
            if (r > bestRank) {
                bestRank = r
                bestUrl = u
            }
        }
        return bestUrl
    }

    internal fun isValidBookmark(token: String?): Boolean {
        if (token.isNullOrBlank()) return false
        val t = token.trim()
        return t != "-end-" &&
            !t.equals("null", ignoreCase = true) &&
            !t.equals("undefined", ignoreCase = true) &&
            t.length in 4..2500 &&
            !t.any { it.isWhitespace() || it.code < 0x20 }
    }

    fun isAllowedPinterestPageHost(rawHost: String): Boolean {
        val host = normalizeHost(rawHost) ?: return false
        if (isIpLiteral(host)) return false
        return host == "pinterest.com" ||
            host == "www.pinterest.com" ||
            host == "m.pinterest.com" ||
            host == "pin.it" ||
            countrySubdomainRegex.matches(host)
    }

    fun isAllowedPinimgHost(rawHost: String): Boolean {
        val host = normalizeHost(rawHost) ?: return false
        if (isIpLiteral(host)) return false
        return host == "i.pinimg.com" || pinimgSubdomainRegex.matches(host)
    }

    fun isSafePublicAddress(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress ||
            addr.isLoopbackAddress ||
            addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress ||
            addr.isMulticastAddress
        ) {
            return false
        }
        val bytes = addr.address
        if (bytes.size == 4) {
            return isSafePublicIpv4Bytes(bytes)
        }
        if (bytes.size == 16) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            if (bytes.all { it.toInt() == 0 }) return false // ::
            val isLoopbackV6 = (0 until 15).all { bytes[it].toInt() == 0 } && bytes[15].toInt() == 1
            if (isLoopbackV6) return false
            if ((b0 and 0xFE) == 0xFC) return false // ULA fc00::/7
            if (b0 == 0xFE && (b1 and 0xC0) == 0x80) return false // fe80::/10
            if (b0 == 0xFF) return false // multicast ff00::/8
            // IPv4-mapped ::ffff:0:0/96
            val isV4Mapped = (0 until 10).all { bytes[it].toInt() == 0 } &&
                (bytes[10].toInt() and 0xFF) == 0xFF &&
                (bytes[11].toInt() and 0xFF) == 0xFF
            if (isV4Mapped) {
                val mapped = bytes.copyOfRange(12, 16)
                return isSafePublicIpv4Bytes(mapped)
            }
        }
        return true
    }

    private fun isSafePublicIpv4Bytes(bytes: ByteArray): Boolean {
        if (bytes.size != 4) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        return when {
            b0 == 0 -> false // 0.0.0.0/8
            b0 == 10 -> false // 10.0.0.0/8
            b0 == 100 && (b1 and 0xC0) == 64 -> false // CGNAT 100.64.0.0/10
            b0 == 127 -> false // loopback 127.0.0.0/8
            b0 == 169 && b1 == 254 -> false // link-local 169.254.0.0/16
            b0 == 172 && b1 in 16..31 -> false // 172.16.0.0/12
            b0 == 192 && b1 == 0 && b2 == 0 -> false // 192.0.0.0/24
            b0 == 192 && b1 == 0 && b2 == 2 -> false // TEST-NET-1
            b0 == 192 && b1 == 168 -> false // 192.168.0.0/16
            b0 == 198 && (b1 == 18 || b1 == 19) -> false // benchmarking 198.18.0.0/15
            b0 >= 224 -> false // multicast & reserved
            else -> true
        }
    }

    private fun parseValidatedHttpsUrl(
        rawUrl: String,
        maxLength: Int = 512,
        hostPredicate: (String) -> Boolean
    ): URL? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > maxLength) return null
        if (trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!"https".equals(uri.scheme, ignoreCase = true)) return null
        if (uri.userInfo != null || uri.rawUserInfo != null) return null
        if (uri.port != -1 && uri.port != 443) return null
        val host = uri.host ?: return null
        if (!hostPredicate(host)) return null
        return runCatching { uri.toURL() }.getOrNull()
    }

    private fun normalizeHost(rawHost: String): String? {
        val h = rawHost.trim().trimEnd('.').lowercase(Locale.US)
        if (h.isEmpty() || h.contains("..") || h.contains('@')) return null
        return h
    }

    private fun isIpLiteral(host: String): Boolean {
        if (host.contains(':') || host.startsWith('[') || host.endsWith(']')) return true
        if (ipv4LiteralRegex.matches(host)) return true
        if (hexIpv4Regex.matches(host)) return true
        val lastLabel = host.substringAfterLast('.')
        if (lastLabel.all { it.isDigit() } && lastLabel.isNotEmpty()) return true
        return false
    }

    fun extractBoardTitle(html: String): String? {
        val raw = ogTitleRegex.find(html)?.groupValues?.getOrNull(1)
            ?: ogTitleReversedRegex.find(html)?.groupValues?.getOrNull(1)
            ?: htmlTitleRegex.find(html)?.groupValues?.getOrNull(1)
            ?: rssChannelTitleRegex.find(html)?.groupValues?.getOrNull(1)
            ?: return null
        val decoded = raw
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("""\s*[-|]\s*Pinterest\s*$""", RegexOption.IGNORE_CASE), "")
            .trim()
        return decoded.take(36).ifBlank { null }
    }

    internal fun canonicalAssetKey(assetPath: String): String {
        val lower = assetPath.lowercase(Locale.US).trimStart('/')
        val stem = lower.substringAfterLast('/').substringBeforeLast('.')
        return if (hashFilenameRegex.matches(stem)) {
            stem
        } else {
            lower
        }
    }

    fun extractRssImageUrls(xml: String, maxCount: Int = DEFAULT_MAX_BOARD_IMAGES): List<String> {
        if (xml.isBlank() || !xml.contains("<item", ignoreCase = true)) return emptyList()
        val bestByAsset = LinkedHashMap<String, Pair<Int, String>>()
        rssItemRegex.findAll(xml).forEach { itemMatch ->
            val block = unescapeSlashes(itemMatch.groupValues[1])
            collectUrlsIntoMap(block, bestByAsset, checkJsonAvatarContext = false)
        }
        return bestByAsset.values
            .map { it.second }
            .take(maxCount.coerceIn(1, MAX_BOARD_IMAGES_CAP))
    }

    fun extractAllPinimgBestUrlsByKey(rawPayload: String): Map<String, Pair<Int, String>> {
        if (rawPayload.isBlank()) return emptyMap()
        val normalized = unescapeSlashes(rawPayload)
        val map = LinkedHashMap<String, Pair<Int, String>>()
        collectUrlsIntoMap(normalized, map, checkJsonAvatarContext = true)
        return map
    }

    fun extractPinterestImageUrls(html: String, maxCount: Int = DEFAULT_MAX_BOARD_IMAGES): List<String> {
        if (html.isBlank()) return emptyList()
        val cap = maxCount.coerceIn(1, MAX_BOARD_IMAGES_CAP)

        // 1. Prefer structured __PWS_DATA__ / JSON script board feed blocks (excludes More ideas / related pins)
        val pwsImages = extractBoardPwsUrls(html, cap)
        if (pwsImages.isNotEmpty()) {
            return pwsImages
        }

        // 2. Fallback to RSS XML if an RSS feed string was passed
        if (html.contains("<rss", ignoreCase = true) && html.contains("<item", ignoreCase = true)) {
            val rssUrls = extractRssImageUrls(html, cap)
            if (rssUrls.isNotEmpty()) return rssUrls
        }

        // 3. Fallback to scoped HTML (stop before "More ideas" / "Related pins" sections when present)
        val normalized = unescapeSlashes(html)
        val scoped = scopeBeforeRelatedSections(normalized)
        val bestByAsset = LinkedHashMap<String, Pair<Int, String>>()
        collectUrlsIntoMap(scoped, bestByAsset, checkJsonAvatarContext = true)
        return bestByAsset.values
            .map { it.second }
            .take(cap)
    }

    fun extractBoardPwsUrls(html: String, maxCount: Int = DEFAULT_MAX_BOARD_IMAGES): List<String> {
        val boardResourceNames = listOf(
            "\"BoardFeedResource\"",
            "\"BoardSectionPinsResource\"",
            "\"board_feed\""
        )
        val collected = LinkedHashMap<String, Pair<Int, String>>()
        pwsScriptRegex.findAll(html).forEach { scriptMatch ->
            val json = unescapeSlashes(scriptMatch.groupValues[1])
            for (resourceKey in boardResourceNames) {
                var searchFrom = 0
                while (true) {
                    val idx = json.indexOf(resourceKey, startIndex = searchFrom)
                    if (idx < 0) break
                    val slice = extractBalancedJsonContainerAfter(json, idx + resourceKey.length)
                    if (slice != null) {
                        val cleaned = stripNoiseJsonArrays(slice)
                        collectUrlsIntoMap(cleaned, collected, checkJsonAvatarContext = true)
                    }
                    searchFrom = idx + resourceKey.length
                }
            }
        }
        return collected.values
            .map { it.second }
            .take(maxCount.coerceIn(1, MAX_BOARD_IMAGES_CAP))
    }

    private fun stripNoiseJsonArrays(json: String): String {
        val noiseKeys = listOf("\"pin_thumbnail_urls\"", "\"cover_images\"")
        var current = json
        for (key in noiseKeys) {
            while (true) {
                val idx = current.indexOf(key)
                if (idx < 0) break
                val container = extractBalancedJsonContainerAfter(current, idx + key.length) ?: break
                val endIdx = current.indexOf(container, startIndex = idx + key.length) + container.length
                current = current.removeRange(idx, endIdx)
            }
        }
        return current
    }

    private fun extractBalancedJsonContainerAfter(text: String, startOffset: Int): String? {
        var pos = startOffset
        val n = text.length
        while (pos < n && (text[pos] == ' ' || text[pos] == ':' || text[pos] == '\n' || text[pos] == '\r' || text[pos] == '\t')) {
            pos++
        }
        if (pos >= n) return null
        val openCh = text[pos]
        if (openCh != '{' && openCh != '[') return null
        val closeCh = if (openCh == '{') '}' else ']'
        var depth = 0
        var inString = false
        var escaped = false
        var i = pos
        while (i < n) {
            val ch = text[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    openCh -> depth++
                    closeCh -> {
                        depth--
                        if (depth == 0) {
                            return text.substring(pos, i + 1)
                        }
                    }
                }
            }
            i++
        }
        return null
    }

    private fun scopeBeforeRelatedSections(normalizedHtml: String): String {
        var cutIdx = normalizedHtml.length
        for (marker in relatedCutoffMarkers) {
            val idx = normalizedHtml.indexOf(marker, ignoreCase = true)
            if (idx > 0 && idx < cutIdx) {
                val prefix = normalizedHtml.substring(0, idx)
                if (unescapedImgRegex.containsMatchIn(prefix)) {
                    cutIdx = idx
                }
            }
        }
        return if (cutIdx < normalizedHtml.length) normalizedHtml.substring(0, cutIdx) else normalizedHtml
    }

    private fun isExcludedAssetOrSize(assetPath: String, sizeToken: String): Boolean {
        val lowerAsset = assetPath.lowercase(Locale.US)
        return lowerAsset.contains("avatar") ||
            lowerAsset.contains("/user/") ||
            lowerAsset.contains("default_") ||
            sizeToken.endsWith("_RS", ignoreCase = true) ||
            sizeToken.equals("30x30", ignoreCase = true) ||
            sizeToken.equals("50x50", ignoreCase = true) ||
            sizeToken.equals("60x60", ignoreCase = true) ||
            sizeToken.equals("75x75", ignoreCase = true) ||
            sizeToken.equals("136x136", ignoreCase = true) ||
            sizeToken.equals("140x140", ignoreCase = true) ||
            sizeToken.equals("150x150", ignoreCase = true)
    }

    private fun collectUrlsIntoMap(
        source: String,
        bestByAsset: LinkedHashMap<String, Pair<Int, String>>,
        checkJsonAvatarContext: Boolean
    ) {
        unescapedImgRegex.findAll(source).forEach { match ->
            val host = match.groupValues[1].lowercase(Locale.US)
            if (!isAllowedPinimgHost(host)) return@forEach
            val sizeToken = match.groupValues[2]
            val assetPath = match.groupValues[3]
            if (isExcludedAssetOrSize(assetPath, sizeToken)) return@forEach

            if (checkJsonAvatarContext) {
                val contextStart = (match.range.first - 64).coerceAtLeast(0)
                val prefixSnippet = source.substring(contextStart, match.range.first)
                if (excludedUrlKeysRegex.containsMatchIn(prefixSnippet)) {
                    return@forEach
                }
            }

            val rank = sizeRank(sizeToken, assetPath)
            val candidateUrl = "https://$host/$sizeToken/$assetPath"
            val assetKey = canonicalAssetKey(assetPath)
            val existing = bestByAsset[assetKey]
            if (existing == null || rank > existing.first) {
                bestByAsset[assetKey] = rank to candidateUrl
            }
        }
    }

    private fun unescapeSlashes(raw: String): String =
        raw.replace("\\/", "/").replace("\\u002F", "/", ignoreCase = true)

    private fun sizeRank(token: String, assetPath: String = ""): Int {
        val gifBonus = if (assetPath.lowercase(Locale.US).endsWith(".gif")) 20_000 else 0
        if (token.equals("originals", ignoreCase = true)) return 10_000 + gifBonus
        val widthPart = token.substringBefore('x').substringBefore('_').toIntOrNull() ?: 0
        return widthPart + gifBonus
    }
}

object PinterestBoardImporter {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 12_000
    private const val MAX_REDIRECT_HOPS = 4
    private const val MAX_HTML_BYTES = 5_000_000
    private const val MAX_IMAGE_BYTES = 20 * 1024 * 1024
    private const val MAX_FEED_PAGES = 16
    private const val FEED_PAGE_SIZE = 25
    private const val DOWNLOAD_CONCURRENCY = 5
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    private data class FetchedPage(
        val finalUrl: URL,
        val body: String
    )

    suspend fun fetchAndDownloadBoard(
        rawUrl: String,
        targetDir: File,
        maxImages: Int = PinterestUrlValidator.DEFAULT_MAX_BOARD_IMAGES,
        onProgress: (PinterestImportProgress) -> Unit = {}
    ): Result<PinterestBoardDownload> = withContext(Dispatchers.IO) {
        runCatching {
            val safeMax = maxImages.coerceIn(1, PinterestUrlValidator.MAX_BOARD_IMAGES_CAP)
            targetDir.mkdirs()
            val startUrl = PinterestUrlValidator.parseValidatedPinterestPageUrl(rawUrl)
                ?: throw PinterestImportException(PinterestFailureReason.INVALID_URL)

            onProgress(PinterestImportProgress(phase = PinterestImportPhase.SCANNING, completed = 0, total = 0, pagesLoaded = 0))
            val cookies = LinkedHashMap<String, String>()
            val initialPage = fetchTextWithSafeRedirects(startUrl, cookies)
            val finalUrl = initialPage.finalUrl
            val html = initialPage.body
            var boardTitle = PinterestUrlValidator.extractBoardTitle(html)

            val seenKeys = LinkedHashSet<String>()
            val mergedUrls = ArrayList<String>(safeMax.coerceAtMost(256))
            fun appendUnique(urls: List<String>) {
                for (u in urls) {
                    if (mergedUrls.size >= safeMax) break
                    val assetPath = u.substringAfter("pinimg.com/", "").substringAfter('/', "")
                    val key = if (assetPath.isNotEmpty()) {
                        PinterestUrlValidator.canonicalAssetKey(assetPath)
                    } else {
                        u
                    }
                    if (seenKeys.add(key)) {
                        mergedUrls.add(u)
                    }
                }
            }

            // 1. Seed with strict initial board pins embedded in __PWS_DATA__ / JSON hydration scripts
            val pwsBoardUrls = PinterestUrlValidator.extractBoardPwsUrls(html, maxCount = safeMax)
            appendUnique(pwsBoardUrls)
            if (mergedUrls.isNotEmpty()) {
                onProgress(
                    PinterestImportProgress(
                        phase = PinterestImportPhase.SCANNING,
                        completed = 0,
                        total = mergedUrls.size,
                        pagesLoaded = 1
                    )
                )
            }

            // 2. Paginate Pinterest's public BoardFeedResource / BoardSectionPinsResource endpoint so
            // boards with more than 25 pins load all remaining pages strictly from this board.
            var feedMeta = PinterestUrlValidator.extractBoardFeedMeta(html, finalUrl)
            if (feedMeta.boardId == null && feedMeta.sectionId == null && feedMeta.boardPath != null) {
                val userAndSlug = PinterestUrlValidator.extractBoardUsernameAndSlug(finalUrl)
                if (userAndSlug != null) {
                    val (username, slug) = userAndSlug
                    val lookupJson = fetchResourceJsonWithFallback(
                        primaryUrl = PinterestUrlValidator.buildBoardResourceUrl(finalUrl, username, slug, forceWwwHost = false),
                        fallbackUrl = if (finalUrl.host.equals("www.pinterest.com", ignoreCase = true)) {
                            null
                        } else {
                            PinterestUrlValidator.buildBoardResourceUrl(finalUrl, username, slug, forceWwwHost = true)
                        },
                        refererUrl = finalUrl.toString(),
                        sourcePath = feedMeta.boardPath ?: "/$username/$slug/",
                        isSection = false,
                        cookies = cookies
                    )
                    val resolvedBoardId = lookupJson?.let { PinterestUrlValidator.parseBoardIdFromBoardResourceJson(it) }
                    if (resolvedBoardId != null) {
                        feedMeta = feedMeta.copy(boardId = resolvedBoardId)
                    }
                }
            }

            if ((feedMeta.boardId != null || feedMeta.sectionId != null) &&
                feedMeta.boardPath != null &&
                mergedUrls.size < safeMax
            ) {
                val isSection = feedMeta.sectionId != null
                val visitedBookmarks = HashSet<String>()
                var nextBookmark: String? = if (pwsBoardUrls.isNotEmpty()) {
                    feedMeta.initialBookmarks.firstOrNull()
                } else {
                    null
                }
                var startedFromInitialBookmark = pwsBoardUrls.isNotEmpty() && nextBookmark != null
                var retriedFromFreshPageOne = false
                var preferWwwHost = false
                var pageIndex = 0
                var shouldFetchFirstPage = !startedFromInitialBookmark

                while (pageIndex < MAX_FEED_PAGES && mergedUrls.size < safeMax) {
                    val activeBookmark = if (shouldFetchFirstPage) {
                        shouldFetchFirstPage = false
                        null
                    } else {
                        val bm = nextBookmark ?: break
                        if (!visitedBookmarks.add(bm)) break
                        bm
                    }
                    val primaryUrl = PinterestUrlValidator.buildBoardFeedResourceUrl(
                        boardPageUrl = finalUrl,
                        meta = feedMeta,
                        bookmark = activeBookmark,
                        pageSize = FEED_PAGE_SIZE,
                        forceWwwHost = preferWwwHost
                    )
                    val canUseWwwFallback = !preferWwwHost && !finalUrl.host.equals("www.pinterest.com", ignoreCase = true)
                    val fallbackUrl = if (canUseWwwFallback) {
                        PinterestUrlValidator.buildBoardFeedResourceUrl(
                            boardPageUrl = finalUrl,
                            meta = feedMeta,
                            bookmark = activeBookmark,
                            pageSize = FEED_PAGE_SIZE,
                            forceWwwHost = true
                        )
                    } else null

                    var usedWww = false
                    val pageJson = if (primaryUrl != null) {
                        runCatching {
                            fetchBoardResourceJson(
                                url = primaryUrl,
                                refererUrl = finalUrl.toString(),
                                sourcePath = feedMeta.boardPath!!,
                                isSection = isSection,
                                cookies = cookies
                            )
                        }.getOrNull()
                    } else {
                        null
                    } ?: if (fallbackUrl != null) {
                        usedWww = true
                        runCatching {
                            fetchBoardResourceJson(
                                url = fallbackUrl,
                                refererUrl = finalUrl.toString(),
                                sourcePath = feedMeta.boardPath!!,
                                isSection = isSection,
                                cookies = cookies
                            )
                        }.getOrNull()
                    } else {
                        null
                    }

                    if (pageJson == null) {
                        if (startedFromInitialBookmark && !retriedFromFreshPageOne && mergedUrls.size <= 30) {
                            retriedFromFreshPageOne = true
                            startedFromInitialBookmark = false
                            shouldFetchFirstPage = true
                            nextBookmark = null
                            continue
                        }
                        break
                    }
                    if (usedWww) preferWwwHost = true

                    val parsed = PinterestUrlValidator.parseBoardFeedResourceJson(pageJson)
                    val sizeBefore = mergedUrls.size
                    appendUnique(parsed.imageUrls)
                    val newBookmark = parsed.nextBookmark
                    pageIndex++
                    onProgress(
                        PinterestImportProgress(
                            phase = PinterestImportPhase.SCANNING,
                            completed = 0,
                            total = mergedUrls.size,
                            pagesLoaded = pageIndex + if (pwsBoardUrls.isNotEmpty()) 1 else 0
                        )
                    )

                    // If an HTML-scraped initial bookmark was stale/wrong resource, restart from fresh page 1 once.
                    if (startedFromInitialBookmark &&
                        !retriedFromFreshPageOne &&
                        parsed.imageUrls.isEmpty() &&
                        mergedUrls.size <= 30
                    ) {
                        retriedFromFreshPageOne = true
                        startedFromInitialBookmark = false
                        shouldFetchFirstPage = true
                        nextBookmark = null
                        continue
                    }
                    startedFromInitialBookmark = false

                    nextBookmark = newBookmark
                    if (nextBookmark == null) break
                    if (activeBookmark != null && parsed.imageUrls.isEmpty() && mergedUrls.size == sizeBefore) {
                        break
                    }
                }
            }

            // 3. Fallback / fill from public RSS feed (capped at 25 by Pinterest server-side)
            if (mergedUrls.size < 25) {
                val rssUrl = PinterestUrlValidator.buildPublicBoardRssUrl(finalUrl)
                val rssXml = if (rssUrl != null) {
                    runCatching { fetchTextWithSafeRedirects(rssUrl, cookies).body }.getOrNull()
                } else null
                if (!rssXml.isNullOrBlank()) {
                    if (boardTitle == null) {
                        boardTitle = PinterestUrlValidator.extractBoardTitle(rssXml)
                    }
                    val allHtmlByKey = PinterestUrlValidator.extractAllPinimgBestUrlsByKey(html)
                    val upgradedRss = PinterestUrlValidator.extractRssImageUrls(rssXml, maxCount = safeMax)
                        .map { rssImgUrl ->
                            val assetPath = rssImgUrl.substringAfter("pinimg.com/").substringAfter('/')
                            val key = PinterestUrlValidator.canonicalAssetKey(assetPath)
                            allHtmlByKey[key]?.second ?: rssImgUrl
                        }
                    appendUnique(upgradedRss)
                }
            }

            // 4. Last-resort scoped HTML extraction (cuts off before "More ideas" / related pins)
            if (mergedUrls.isEmpty()) {
                appendUnique(PinterestUrlValidator.extractPinterestImageUrls(html, maxCount = safeMax))
            }

            if (mergedUrls.isEmpty()) {
                throw PinterestImportException(PinterestFailureReason.NO_IMAGES_FOUND)
            }

            val urlsToDownload = mergedUrls.take(safeMax)
            val totalCount = urlsToDownload.size
            val completedCounter = AtomicInteger(0)
            onProgress(
                PinterestImportProgress(
                    phase = PinterestImportPhase.DOWNLOADING,
                    completed = 0,
                    total = totalCount
                )
            )
            val seenContentHashes = Collections.synchronizedSet(HashSet<String>())
            val sem = Semaphore(DOWNLOAD_CONCURRENCY)
            val downloaded = coroutineScope {
                urlsToDownload.mapIndexed { index, imgUrlStr ->
                    async(Dispatchers.IO) {
                        sem.withPermit {
                            val file = downloadSingleImage(imgUrlStr, targetDir, seenContentHashes)
                            val done = completedCounter.incrementAndGet()
                            onProgress(
                                PinterestImportProgress(
                                    phase = PinterestImportPhase.DOWNLOADING,
                                    completed = done,
                                    total = totalCount
                                )
                            )
                            index to file
                        }
                    }
                }.awaitAll()
            }
                .sortedBy { it.first }
                .mapNotNull { it.second }
                .take(safeMax)

            if (downloaded.isEmpty()) {
                throw PinterestImportException(PinterestFailureReason.NO_IMAGES_FOUND)
            }
            PinterestBoardDownload(boardTitle = boardTitle, downloadedFiles = downloaded)
        }
    }

    private fun resolveAndVerifySafeHost(url: URL) {
        val addrs = runCatching { InetAddress.getAllByName(url.host) }.getOrNull()
        if (addrs.isNullOrEmpty() || addrs.any { !PinterestUrlValidator.isSafePublicAddress(it) }) {
            throw PinterestImportException(PinterestFailureReason.UNSAFE_HOST_OR_NETWORK)
        }
    }

    private fun absorbSetCookies(conn: HttpURLConnection, cookies: MutableMap<String, String>) {
        val headerFields = conn.headerFields ?: return
        for ((k, values) in headerFields) {
            if (!"set-cookie".equals(k, ignoreCase = true) || values == null) continue
            for (raw in values) {
                val pair = raw.substringBefore(';').trim()
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    val name = pair.substring(0, eq).trim()
                    val value = pair.substring(eq + 1).trim()
                    if (name.isNotEmpty()) {
                        cookies[name] = value
                    }
                }
            }
        }
    }

    private fun formatCookieHeader(cookies: Map<String, String>): String =
        cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }

    private fun fetchResourceJsonWithFallback(
        primaryUrl: URL?,
        fallbackUrl: URL?,
        refererUrl: String,
        sourcePath: String,
        isSection: Boolean,
        cookies: MutableMap<String, String>
    ): String? {
        if (primaryUrl != null) {
            val primary = runCatching {
                fetchBoardResourceJson(primaryUrl, refererUrl, sourcePath, isSection, cookies)
            }.getOrNull()
            if (primary != null) return primary
        }
        if (fallbackUrl != null) {
            return runCatching {
                fetchBoardResourceJson(fallbackUrl, refererUrl, sourcePath, isSection, cookies)
            }.getOrNull()
        }
        return null
    }

    private fun fetchBoardResourceJson(
        url: URL,
        refererUrl: String,
        sourcePath: String,
        isSection: Boolean,
        cookies: MutableMap<String, String>
    ): String {
        val pwsHandler = if (isSection) {
            "www/[username]/[slug]/[section].js"
        } else {
            "www/[username]/[slug].js"
        }
        var lastError: Throwable? = null
        for (attempt in 0..1) {
            try {
                var current = url
                for (hop in 0..3) {
                    resolveAndVerifySafeHost(current)
                    val conn = (current.openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = CONNECT_TIMEOUT_MS
                        readTimeout = READ_TIMEOUT_MS
                        requestMethod = "GET"
                        setRequestProperty("User-Agent", USER_AGENT)
                        setRequestProperty("Accept", "application/json, text/javascript, */*; q=0.01")
                        setRequestProperty("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
                        setRequestProperty("X-Requested-With", "XMLHttpRequest")
                        setRequestProperty("X-Pinterest-AppState", "active")
                        setRequestProperty("X-Pinterest-Source-Url", sourcePath)
                        setRequestProperty("X-Pinterest-PWS-Handler", pwsHandler)
                        setRequestProperty("Referer", refererUrl)
                        val cookieStr = formatCookieHeader(cookies)
                        if (cookieStr.isNotBlank()) {
                            setRequestProperty("Cookie", cookieStr)
                        }
                        val csrf = cookies["csrftoken"]
                        if (!csrf.isNullOrBlank()) {
                            setRequestProperty("X-CSRFToken", csrf)
                        }
                    }
                    try {
                        absorbSetCookies(conn, cookies)
                        val code = conn.responseCode
                        if (code in 300..399) {
                            val location = conn.getHeaderField("Location")?.trim().orEmpty()
                            val resolved = runCatching { current.toURI().resolve(location).toString() }.getOrNull().orEmpty()
                            current = PinterestUrlValidator.parseValidatedPinterestPageUrl(resolved)
                                ?: throw PinterestImportException(PinterestFailureReason.UNSAFE_HOST_OR_NETWORK)
                            continue
                        }
                        if (code !in 200..299) {
                            throw PinterestImportException(PinterestFailureReason.HTTP_ERROR)
                        }
                        val bytes = readBoundedBytes(conn.inputStream, MAX_HTML_BYTES)
                        return bytes.toString(Charsets.UTF_8)
                    } finally {
                        conn.disconnect()
                    }
                }
                throw PinterestImportException(PinterestFailureReason.HTTP_ERROR)
            } catch (e: Throwable) {
                lastError = e
                if (e is PinterestImportException && e.reason == PinterestFailureReason.UNSAFE_HOST_OR_NETWORK) {
                    throw e
                }
                if (attempt == 0) {
                    runCatching { Thread.sleep(220L) }
                }
            }
        }
        throw lastError ?: PinterestImportException(PinterestFailureReason.HTTP_ERROR)
    }

    private fun fetchTextWithSafeRedirects(
        startUrl: URL,
        cookies: MutableMap<String, String>
    ): FetchedPage {
        var current = startUrl
        for (hop in 0..MAX_REDIRECT_HOPS) {
            resolveAndVerifySafeHost(current)
            val conn = (current.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                setRequestProperty("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
                val cookieStr = formatCookieHeader(cookies)
                if (cookieStr.isNotBlank()) {
                    setRequestProperty("Cookie", cookieStr)
                }
            }
            try {
                absorbSetCookies(conn, cookies)
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    val resolved = runCatching { current.toURI().resolve(location).toString() }.getOrNull().orEmpty()
                    current = PinterestUrlValidator.parseValidatedPinterestPageUrl(resolved)
                        ?: throw PinterestImportException(PinterestFailureReason.UNSAFE_HOST_OR_NETWORK)
                    continue
                }
                if (code !in 200..299) {
                    throw PinterestImportException(PinterestFailureReason.HTTP_ERROR)
                }
                val bytes = readBoundedBytes(conn.inputStream, MAX_HTML_BYTES)
                return FetchedPage(finalUrl = current, body = bytes.toString(Charsets.UTF_8))
            } finally {
                conn.disconnect()
            }
        }
        throw PinterestImportException(PinterestFailureReason.HTTP_ERROR)
    }

    private fun downloadSingleImage(
        rawUrl: String,
        targetDir: File,
        seenContentHashes: MutableSet<String>
    ): File? {
        var current = PinterestUrlValidator.parseValidatedPinimgUrl(rawUrl) ?: return null
        for (hop in 0..2) {
            val resolvedOk = runCatching { resolveAndVerifySafeHost(current) }.isSuccess
            if (!resolvedOk) return null
            val conn = (current.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "image/*")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    val nextStr = runCatching { current.toURI().resolve(location).toString() }.getOrNull().orEmpty()
                    current = PinterestUrlValidator.parseValidatedPinimgUrl(nextStr) ?: return null
                    continue
                }
                if (code !in 200..299) return null
                val contentType = conn.contentType.orEmpty().lowercase(Locale.US)
                if (contentType.isNotBlank() && !contentType.startsWith("image/")) return null

                val bytes = readBoundedBytes(conn.inputStream, MAX_IMAGE_BYTES)
                if (bytes.isEmpty()) return null

                val sha256 = sha256Hex(bytes)
                if (!seenContentHashes.add(sha256)) {
                    return null
                }

                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                if (opts.outWidth < 60 || opts.outHeight < 60) {
                    return null
                }

                val detectedExt = ImageFormatUtils.detectExtensionFromBytes(bytes)
                val ext = detectedExt ?: when {
                    contentType.contains("gif") -> "gif"
                    contentType.contains("png") -> "png"
                    contentType.contains("webp") -> "webp"
                    contentType.contains("avif") -> "avif"
                    contentType.contains("heic") || contentType.contains("heif") -> "heic"
                    contentType.contains("bmp") -> "bmp"
                    else -> "jpg"
                }
                val outFile = File(targetDir, "pin_${UUID.randomUUID().toString().replace("-", "").take(12)}.$ext")
                outFile.writeBytes(bytes)
                return outFile
            } catch (_: Exception) {
                return null
            } finally {
                conn.disconnect()
            }
        }
        return null
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            if (v < 16) sb.append('0')
            sb.append(v.toString(16))
        }
        return sb.toString()
    }

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        input.use { stream ->
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                if (total + read > maxBytes) {
                    val remaining = maxBytes - total
                    if (remaining > 0) out.write(buf, 0, remaining)
                    break
                }
                out.write(buf, 0, read)
                total += read
            }
        }
        return out.toByteArray()
    }
}
