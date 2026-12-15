package com.example.data

import android.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipInputStream

data class GoogleFontCatalogEntry(
    val family: String,
    val category: String,
    val popularity: Int = 9999,
    val vibes: Set<String> = emptySet()
)

object GoogleFontsImporter {
    const val GOOGLE_FONTS_HOME_URL = "https://fonts.google.com"

    private val ALLOWED_WEBVIEW_HOSTS = setOf(
        "fonts.google.com",
        "fonts.gstatic.com",
        "fonts.googleapis.com",
        "consent.google.com"
    )

    private val SAFE_FAMILY_REGEX = Regex("^[\\p{L}\\p{N} ._+&'()-]{1,80}$")

    private fun parseNormalizedUri(rawUrl: String?): URI? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 2048) return null
        val normalized = trimmed.replace("|", "%7C")
        return runCatching { URI(normalized) }.getOrNull()
    }

    fun isAllowedWebViewUrl(rawUrl: String?): Boolean {
        val uri = parseNormalizedUri(rawUrl) ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        if (host in ALLOWED_WEBVIEW_HOSTS) return true
        if (host == "www.google.com") {
            val path = uri.path.orEmpty()
            return path.startsWith("/fonts") || path.startsWith("/sorry")
        }
        return false
    }

    fun isDirectDownloadUrl(rawUrl: String?): Boolean {
        val uri = parseNormalizedUri(rawUrl) ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        val path = uri.path.orEmpty().lowercase()
        return host == "fonts.google.com" && (path == "/download" || path.startsWith("/download/"))
    }

    fun extractFamilyFromGoogleFontsUrl(rawUrl: String?): String? {
        val uri = parseNormalizedUri(rawUrl) ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase() ?: return null
        if (host != "fonts.google.com" && host != "fonts.googleapis.com") return null

        val rawPath = uri.rawPath.orEmpty()
        val segments = rawPath.split('/').filter { it.isNotEmpty() }
        val specimenIdx = segments.indexOfFirst { it.equals("specimen", ignoreCase = true) }
        if (specimenIdx >= 0 && specimenIdx + 1 < segments.size) {
            sanitizeFamilyCandidate(segments[specimenIdx + 1])?.let { return it }
        }

        val rawQuery = uri.rawQuery.orEmpty()
        if (rawQuery.isNotEmpty()) {
            for (pair in rawQuery.split('&')) {
                val eq = pair.indexOf('=')
                if (eq <= 0) continue
                val key = pair.substring(0, eq).lowercase()
                val rawValue = pair.substring(eq + 1)
                if (key == "family" || key == "selection.family") {
                    // May contain multiple pipe-separated families or :wght@400 suffix
                    val firstEntry = rawValue.substringBefore('|').substringBefore("%7C").substringBefore("%7c")
                    sanitizeFamilyCandidate(firstEntry)?.let { return it }
                }
            }
        }
        return null
    }

    private val NON_FONT_PAGE_TITLES = setOf(
        "google fonts",
        "browse fonts",
        "fonts",
        "icons",
        "material symbols",
        "material symbols and icons",
        "material icons",
        "knowledge",
        "faq",
        "about",
        "featured",
        "specimen",
        "selection",
        "embed",
        "get font",
        "noto",
        "home"
    )

    private val ALLOWED_FONT_DOWNLOAD_HOSTS = setOf(
        "fonts.google.com",
        "fonts.googleapis.com",
        "fonts.gstatic.com"
    )

    private val LEGACY_TTF_USER_AGENTS = listOf(
        "Dalvik/2.1.0 (Linux; U; Android 10; Pixel 4)",
        "Mozilla/5.0 (Linux; U; Android 2.2; en-us; Nexus One Build/FRF91) AppleWebKit/533.1 (KHTML, like Gecko) Version/4.0 Mobile Safari/533.1"
    )

    private val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private const val MAX_CSS_BYTES = 1_000_000
    private const val MAX_FONT_BYTES = 12 * 1024 * 1024
    private const val MAX_ZIP_BYTES = 24 * 1024 * 1024

    fun extractFamilyFromPageTitle(title: String?): String? {
        val raw = title?.trim().orEmpty()
        if (raw.isEmpty() || raw.length > 140) return null
        val cleaned = raw
            .replace(Regex("""\s*[-–—|]\s*Google\s+Fonts\s*$""", RegexOption.IGNORE_CASE), "")
            .trim()
        if (cleaned.isEmpty() || cleaned.equals(raw, ignoreCase = true) && !raw.contains("google fonts", ignoreCase = true)) {
            return null
        }
        val lower = cleaned.lowercase(Locale.US)
        if (lower in NON_FONT_PAGE_TITLES) return null
        if (lower.startsWith("browse fonts") || lower.startsWith("search")) return null
        return sanitizeFamilyCandidate(cleaned)
    }

    fun isValidSfntHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        val isTrueType = bytes[0].toInt() == 0 && bytes[1].toInt() == 1 && bytes[2].toInt() == 0 && bytes[3].toInt() == 0
        if (isTrueType) return true
        val tag = String(bytes, 0, 4, Charsets.US_ASCII)
        return tag == "OTTO" || tag == "true" || tag == "ttcf"
    }

    fun parseFontUrlsFromCss(css: String): List<String> {
        if (css.isBlank()) return emptyList()
        val rawRegex = Regex("""url\(\s*['"]?(https://fonts\.gstatic\.com/[^'")\s]+)['"]?\s*\)""", RegexOption.IGNORE_CASE)
        val candidates = LinkedHashSet<String>()
        rawRegex.findAll(css).forEach { m ->
            val u = m.groupValues[1].trim()
            val pathLower = u.substringBefore('?').substringBefore('#').lowercase(Locale.US)
            if (pathLower.endsWith(".woff2") || pathLower.endsWith(".woff") || pathLower.endsWith(".eot")) {
                return@forEach
            }
            if (pathLower.endsWith(".ttf") || pathLower.endsWith(".otf")) {
                candidates.add(u)
            }
        }
        // In Google Fonts CSS2, the last @font-face block for a range is typically Latin.
        return candidates.toList().reversed()
    }

    fun parseDownloadListManifestUrls(rawJson: String): List<String> {
        if (rawJson.isBlank()) return emptyList()
        val body = rawJson.substringAfter(")]}'", rawJson).trimStart()
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val manifest = root.optJSONObject("manifest") ?: return emptyList()
        val fileRefs = manifest.optJSONArray("fileRefs") ?: return emptyList()
        val scored = ArrayList<Pair<Int, String>>()
        for (i in 0 until fileRefs.length()) {
            val ref = fileRefs.optJSONObject(i) ?: continue
            val filename = ref.optString("filename", "").trim()
            val url = ref.optString("url", "").trim()
            val uri = parseNormalizedUri(url) ?: continue
            if (!uri.scheme.equals("https", ignoreCase = true)) continue
            val host = uri.host?.lowercase(Locale.US) ?: continue
            if (host != "fonts.gstatic.com") continue
            val lowerName = filename.ifEmpty { uri.path.orEmpty() }.lowercase(Locale.US)
            if (!lowerName.endsWith(".ttf") && !lowerName.endsWith(".otf")) continue
            scored.add(scoreFontFilename(lowerName) to url)
        }
        return scored
            .sortedByDescending { it.first }
            .map { it.second }
            .distinct()
    }

    fun extractBestFontFromZipBytes(zipBytes: ByteArray): ByteArray? {
        if (zipBytes.size < 32) return null
        var bestScore = Int.MIN_VALUE
        var bestBytes: ByteArray? = null
        runCatching {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                var entriesSeen = 0
                while (entriesSeen < 128) {
                    val entry = zis.nextEntry ?: break
                    entriesSeen++
                    val rawName = entry.name.orEmpty().replace('\\', '/')
                    if (entry.isDirectory || rawName.contains("..") || rawName.startsWith("/")) {
                        zis.closeEntry()
                        continue
                    }
                    val base = rawName.substringAfterLast('/')
                    val lowerPath = rawName.lowercase(Locale.US)
                    if (lowerPath.contains("__macosx/") || base.startsWith(".")) {
                        zis.closeEntry()
                        continue
                    }
                    if (!lowerPath.endsWith(".ttf") && !lowerPath.endsWith(".otf")) {
                        zis.closeEntry()
                        continue
                    }
                    val bytes = readBoundedStream(zis, MAX_FONT_BYTES, closeStream = false)
                    zis.closeEntry()
                    if (bytes.size >= 256 && isValidSfntHeader(bytes)) {
                        val score = scoreFontFilename(lowerPath)
                        if (score > bestScore) {
                            bestScore = score
                            bestBytes = bytes
                        }
                    }
                }
            }
        }
        return bestBytes
    }

    private fun scoreFontFilename(lowerPath: String): Int {
        val base = lowerPath.substringAfterLast('/')
        val isStatic = lowerPath.contains("static/")
        val isVariable = base.contains("[") || base.contains("variablefont")
        val isItalic = base.contains("italic") || base.contains("-oblique")
        val isTtf = base.endsWith(".ttf")
        var score = 0
        if (isTtf) score += 20
        if (!isItalic) score += 200
        if (isStatic) score += 40
        if (!isVariable) score += 30
        when {
            base.contains("-regular.") || base.contains("_regular.") || base == "regular.ttf" || base == "regular.otf" -> score += 150
            base.contains("400") -> score += 110
            base.contains("-medium.") || base.contains("-book.") -> score += 90
            base.contains("-semibold.") || base.contains("-bold.") -> score += 60
            base.contains("-light.") -> score += 50
            base.contains("-thin.") || base.contains("-extralight.") || base.contains("-hairline.") -> score += 10
            base.contains("-black.") || base.contains("-extrabold.") -> score += 25
            !isVariable -> score += 80
            else -> score += 70
        }
        return score
    }

    private fun fetchAllowedBytes(
        startUrl: String,
        userAgent: String,
        accept: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        maxBytes: Int
    ): ByteArray? {
        var current = startUrl
        for (hop in 0..4) {
            val uri = parseNormalizedUri(current) ?: return null
            if (!uri.scheme.equals("https", ignoreCase = true)) return null
            val host = uri.host?.lowercase(Locale.US) ?: return null
            if (host !in ALLOWED_FONT_DOWNLOAD_HOSTS) return null
            val conn = (uri.toURL().openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                requestMethod = "GET"
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", accept)
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    if (location.isEmpty()) return null
                    current = runCatching { uri.resolve(location).toString() }.getOrNull() ?: return null
                    continue
                }
                if (code !in 200..299) return null
                return readBoundedStream(conn.inputStream, maxBytes, closeStream = true)
            } catch (_: Exception) {
                return null
            } finally {
                conn.disconnect()
            }
        }
        return null
    }

    private fun readBoundedStream(input: InputStream, maxBytes: Int, closeStream: Boolean): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        try {
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                val remaining = maxBytes - total
                if (remaining <= 0) break
                val toWrite = read.coerceAtMost(remaining)
                out.write(buf, 0, toWrite)
                total += toWrite
            }
        } finally {
            if (closeStream) runCatching { input.close() }
        }
        return out.toByteArray()
    }

    private fun sanitizeFamilyCandidate(raw: String): String? {
        val decoded = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrNull() ?: return null
        val withoutAxes = decoded.substringBefore(':').substringBefore('@')
        val collapsed = withoutAxes.replace(Regex("\\s+"), " ").trim()
        if (collapsed.isEmpty() || collapsed.length > 80) return null
        return if (SAFE_FAMILY_REGEX.matches(collapsed)) collapsed else null
    }

    @Volatile
    private var cachedCatalog: List<GoogleFontCatalogEntry>? = null

    private val previewCache = ConcurrentHashMap<String, Typeface>()
    private val previewSemaphore = Semaphore(4)

    fun getCachedPreviewTypeface(familyName: String): Typeface? = previewCache[familyName]

    suspend fun fetchPreviewTypeface(cacheDir: File, familyName: String): Typeface? = withContext(Dispatchers.IO) {
        val cleanFamily = familyName.trim()
        if (cleanFamily.isEmpty()) return@withContext null
        previewCache[cleanFamily]?.let { return@withContext it }

        val previewDir = File(cacheDir, "font_previews_v2").apply { mkdirs() }
        val safeKey = cleanFamily.replace(Regex("[^A-Za-z0-9_-]"), "_").lowercase()
        val diskFile = File(previewDir, "${safeKey}_v2.ttf")
        if (diskFile.exists() && diskFile.length() > 128L) {
            runCatching { Typeface.createFromFile(diskFile) }.getOrNull()?.let { tf ->
                previewCache[cleanFamily] = tf
                return@withContext tf
            }
        }

        previewSemaphore.withPermit {
            previewCache[cleanFamily]?.let { return@withPermit it }
            runCatching {
                val encoded = URLEncoder.encode(cleanFamily, "UTF-8")
                // Full printable Latin + accents + digits + punctuation so font family names never render partial fallback glyphs
                val subsetText = URLEncoder.encode(
                    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789áéíóúüñÁÉÍÓÚÜÑ*&.,!?-+/:()' ",
                    "UTF-8"
                )
                val cssUrls = listOf(
                    "https://fonts.googleapis.com/css2?family=$encoded&text=$subsetText&display=swap",
                    "https://fonts.googleapis.com/css2?family=$encoded:wght@400&text=$subsetText&display=swap",
                    "https://fonts.googleapis.com/css2?family=$encoded:wght@700&text=$subsetText&display=swap"
                )
                var cssContent: String? = null
                for (cssUrl in cssUrls) {
                    val candidate = runCatching {
                        val conn = (URL(cssUrl).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 5000
                            readTimeout = 6000
                            setRequestProperty("User-Agent", "Dalvik/2.1.0 (Linux; U; Android 10; Pixel 4)")
                        }
                        if (conn.responseCode in 200..299) {
                            conn.inputStream.bufferedReader().use { it.readText() }
                        } else {
                            null
                        }
                    }.getOrNull()
                    if (!candidate.isNullOrBlank() && candidate.contains("http")) {
                        cssContent = candidate
                        break
                    }
                }
                val css = cssContent ?: return@withPermit null
                val fontUrl = Regex("""url\((https://fonts\.gstatic\.com/[^)]+\.(?:ttf|otf))\)""")
                    .findAll(css).lastOrNull()?.groupValues?.getOrNull(1)
                    ?: Regex("""url\((https://[^)]+)\)""").findAll(css).lastOrNull()?.groupValues?.getOrNull(1)
                    ?: return@withPermit null

                val conn = (URL(fontUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("User-Agent", "Dalvik/2.1.0 (Linux; U; Android 10; Pixel 4)")
                }
                if (conn.responseCode !in 200..299) return@withPermit null
                conn.inputStream.use { input ->
                    diskFile.outputStream().use { output -> input.copyTo(output) }
                }
                if (!diskFile.exists() || diskFile.length() < 128L) {
                    diskFile.delete()
                    return@withPermit null
                }
                val tf = runCatching { Typeface.createFromFile(diskFile) }.getOrNull()
                if (tf != null) {
                    previewCache[cleanFamily] = tf
                    tf
                } else {
                    diskFile.delete()
                    null
                }
            }.getOrNull()
        }
    }

    private fun deriveVibes(
        family: String,
        category: String,
        classifications: List<String>,
        stroke: String,
        popularity: Int
    ): Set<String> = buildSet {
        if (popularity <= 120) add("Popular")
        val lower = family.lowercase()
        val classText = classifications.joinToString(" ").lowercase()
        val strokeText = stroke.lowercase()
        val catLower = category.lowercase()
        if (catLower.contains("serif") && !catLower.contains("sans") ||
            "editorial" in classText || "didone" in classText || "transitional" in classText ||
            "humanist" in classText || "garalde" in classText || "playfair" in lower ||
            "cormorant" in lower || "fraunces" in lower || "bodoni" in lower || "cinzel" in lower
        ) {
            add("Editorial")
        }
        if ("sans" in catLower && ("grotesk" in lower || "inter" in lower || "roboto" in lower ||
                "jakarta" in lower || "dm sans" in lower || "work sans" in lower || "nunito" in lower ||
                "grotesque" in classText || "neo" in classText)
        ) {
            add("Minimal")
        }
        if ("geometric" in classText || "space" in lower || "outfit" in lower ||
            "gabarito" in lower || "unbounded" in lower || "syne" in lower || "poppins" in lower ||
            "montserrat" in lower || "josefin" in lower || "comfortaa" in lower || "righteous" in lower
        ) {
            add("Geometric")
        }
        if ("handwriting" in catLower || "brush" in classText || "script" in classText ||
            "pacifico" in lower || "caveat" in lower || "marker" in lower || "dancing" in lower ||
            "satisfy" in lower || "gloria" in lower || "kalam" in lower || "lobster" in lower
        ) {
            add("Brush")
        }
        if ("display" in catLower && ("bangers" in lower || "fredoka" in lower || "erica" in lower ||
                "titan" in lower || "bubble" in lower || "fun" in lower || "comic" in classText || "playful" in classText) ||
            "quicksand" in lower || "rubik" in lower
        ) {
            add("Playful")
        }
        if ("slab" in strokeText || "slab" in classText || "retro" in lower || "abril" in lower ||
            "yeseva" in lower || "bebas" in lower || "anton" in lower || "archivo" in lower ||
            "oswald" in lower || "press start" in lower || "silkscreen" in lower
        ) {
            add("Retro")
        }
        if ("monospace" in catLower || "mono" in lower || "pixel" in classText ||
            "silkscreen" in lower || "press start" in lower || "syne" in lower || "space" in lower
        ) {
            add("Tech")
        }
    }

    val curatedFallbackCatalog: List<GoogleFontCatalogEntry> = listOf(
        GoogleFontCatalogEntry("Roboto", "Sans Serif", 1, setOf("Popular", "Minimal")),
        GoogleFontCatalogEntry("Inter", "Sans Serif", 2, setOf("Popular", "Minimal")),
        GoogleFontCatalogEntry("Montserrat", "Sans Serif", 3, setOf("Popular", "Geometric")),
        GoogleFontCatalogEntry("Poppins", "Sans Serif", 4, setOf("Popular", "Geometric")),
        GoogleFontCatalogEntry("Playfair Display", "Serif", 5, setOf("Popular", "Editorial")),
        GoogleFontCatalogEntry("Oswald", "Sans Serif", 6, setOf("Popular", "Retro")),
        GoogleFontCatalogEntry("Lora", "Serif", 7, setOf("Popular", "Editorial")),
        GoogleFontCatalogEntry("Merriweather", "Serif", 8, setOf("Popular", "Editorial")),
        GoogleFontCatalogEntry("Nunito", "Sans Serif", 9, setOf("Popular", "Minimal", "Playful")),
        GoogleFontCatalogEntry("Raleway", "Sans Serif", 10, setOf("Popular", "Minimal")),
        GoogleFontCatalogEntry("DM Sans", "Sans Serif", 11, setOf("Popular", "Minimal")),
        GoogleFontCatalogEntry("Bebas Neue", "Display", 12, setOf("Popular", "Retro")),
        GoogleFontCatalogEntry("Rubik", "Sans Serif", 13, setOf("Popular", "Playful")),
        GoogleFontCatalogEntry("Work Sans", "Sans Serif", 14, setOf("Popular", "Minimal")),
        GoogleFontCatalogEntry("Quicksand", "Sans Serif", 15, setOf("Popular", "Playful", "Geometric")),
        GoogleFontCatalogEntry("Anton", "Sans Serif", 16, setOf("Popular", "Retro")),
        GoogleFontCatalogEntry("Dancing Script", "Handwriting", 17, setOf("Popular", "Brush")),
        GoogleFontCatalogEntry("Pacifico", "Handwriting", 18, setOf("Popular", "Brush")),
        GoogleFontCatalogEntry("Plus Jakarta Sans", "Sans Serif", 19, setOf("Popular", "Minimal")),
        GoogleFontCatalogEntry("Space Grotesk", "Sans Serif", 20, setOf("Popular", "Geometric", "Tech")),
        GoogleFontCatalogEntry("Caveat", "Handwriting", 21, setOf("Popular", "Brush")),
        GoogleFontCatalogEntry("Outfit", "Sans Serif", 22, setOf("Popular", "Geometric")),
        GoogleFontCatalogEntry("Josefin Sans", "Sans Serif", 23, setOf("Popular", "Geometric")),
        GoogleFontCatalogEntry("Cinzel", "Serif", 24, setOf("Popular", "Editorial")),
        GoogleFontCatalogEntry("Libre Baskerville", "Serif", 25, setOf("Popular", "Editorial")),
        GoogleFontCatalogEntry("Lobster", "Display", 26, setOf("Popular", "Brush", "Retro")),
        GoogleFontCatalogEntry("JetBrains Mono", "Monospace", 27, setOf("Popular", "Tech")),
        GoogleFontCatalogEntry("Comfortaa", "Display", 28, setOf("Popular", "Geometric", "Playful")),
        GoogleFontCatalogEntry("Fredoka", "Display", 29, setOf("Popular", "Playful")),
        GoogleFontCatalogEntry("Cormorant Garamond", "Serif", 30, setOf("Popular", "Editorial")),
        GoogleFontCatalogEntry("Archivo Black", "Sans Serif", 31, setOf("Popular", "Retro")),
        GoogleFontCatalogEntry("Abril Fatface", "Display", 32, setOf("Popular", "Editorial", "Retro")),
        GoogleFontCatalogEntry("Bricolage Grotesque", "Sans Serif", 33, setOf("Popular", "Editorial")),
        GoogleFontCatalogEntry("Syne", "Sans Serif", 34, setOf("Popular", "Geometric", "Tech")),
        GoogleFontCatalogEntry("Fraunces", "Serif", 35, setOf("Popular", "Editorial")),
        GoogleFontCatalogEntry("Space Mono", "Monospace", 36, setOf("Popular", "Tech")),
        GoogleFontCatalogEntry("IBM Plex Mono", "Monospace", 37, setOf("Popular", "Tech")),
        GoogleFontCatalogEntry("Permanent Marker", "Handwriting", 38, setOf("Popular", "Brush")),
        GoogleFontCatalogEntry("Satisfy", "Handwriting", 39, setOf("Popular", "Brush")),
        GoogleFontCatalogEntry("Righteous", "Display", 40, setOf("Popular", "Geometric", "Retro")),
        GoogleFontCatalogEntry("Bangers", "Display", 41, setOf("Popular", "Playful")),
        GoogleFontCatalogEntry("DM Serif Display", "Serif", 42, setOf("Popular", "Editorial")),
        GoogleFontCatalogEntry("Instrument Serif", "Serif", 43, setOf("Popular", "Editorial")),
        GoogleFontCatalogEntry("Bodoni Moda", "Serif", 44, setOf("Popular", "Editorial")),
        GoogleFontCatalogEntry("Crimson Pro", "Serif", 45, setOf("Popular", "Editorial")),
        GoogleFontCatalogEntry("Gabarito", "Sans Serif", 46, setOf("Popular", "Geometric")),
        GoogleFontCatalogEntry("Kanit", "Sans Serif", 47, setOf("Popular", "Minimal")),
        GoogleFontCatalogEntry("Unbounded", "Display", 48, setOf("Popular", "Geometric", "Tech")),
        GoogleFontCatalogEntry("Yeseva One", "Display", 49, setOf("Popular", "Editorial", "Retro")),
        GoogleFontCatalogEntry("Titan One", "Display", 50, setOf("Popular", "Playful")),
        GoogleFontCatalogEntry("Press Start 2P", "Display", 51, setOf("Popular", "Retro", "Tech")),
        GoogleFontCatalogEntry("Silkscreen", "Display", 52, setOf("Popular", "Retro", "Tech")),
        GoogleFontCatalogEntry("Gloria Hallelujah", "Handwriting", 53, setOf("Popular", "Brush")),
        GoogleFontCatalogEntry("Kalam", "Handwriting", 54, setOf("Popular", "Brush")),
        GoogleFontCatalogEntry("Erica One", "Display", 55, setOf("Popular", "Playful"))
    )

    suspend fun fetchCatalog(): List<GoogleFontCatalogEntry> = withContext(Dispatchers.IO) {
        cachedCatalog?.let { return@withContext it }
        val fetched = runCatching {
            val conn = (URL("https://fonts.google.com/metadata/fonts").openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 9000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android 13; Mobile) AppleWebKit/537.36")
            }
            conn.inputStream.bufferedReader().use { reader ->
                val raw = reader.readText()
                val jsonBody = raw.substringAfter(")]}'", raw).trimStart()
                val root = JSONObject(jsonBody)
                val list = root.optJSONArray("familyMetadataList") ?: return@runCatching null
                val entries = ArrayList<GoogleFontCatalogEntry>(list.length())
                for (i in 0 until list.length()) {
                    val obj = list.optJSONObject(i) ?: continue
                    val family = obj.optString("family").trim()
                    if (family.isNotEmpty()) {
                        val category = obj.optString("category", "Sans Serif")
                            .replace("_", " ")
                            .lowercase()
                            .replaceFirstChar { it.uppercase() }
                        val popularity = obj.optInt("popularity", i + 1)
                        val stroke = obj.optString("stroke", "")
                        val classArr = obj.optJSONArray("classifications")
                        val classifications = if (classArr != null) {
                            List(classArr.length()) { idx -> classArr.optString(idx) }
                        } else {
                            emptyList()
                        }
                        entries.add(
                            GoogleFontCatalogEntry(
                                family = family,
                                category = category,
                                popularity = popularity,
                                vibes = deriveVibes(family, category, classifications, stroke, popularity)
                            )
                        )
                    }
                }
                entries
                    .sortedWith(compareBy<GoogleFontCatalogEntry> { it.popularity }.thenBy { it.family })
                    .takeIf { it.isNotEmpty() }
            }
        }.getOrNull()

        if (fetched != null) {
            cachedCatalog = fetched
            fetched
        } else {
            curatedFallbackCatalog
        }
    }

    suspend fun downloadFontTtf(familyName: String, outFile: File): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanFamily = familyName.trim()
            require(cleanFamily.isNotEmpty()) { "Empty font family" }

            val encoded = URLEncoder.encode(cleanFamily, "UTF-8")
            outFile.parentFile?.mkdirs()

            fun tryCommitBytes(bytes: ByteArray?): File? {
                if (bytes == null || bytes.size < 256 || !isValidSfntHeader(bytes)) return null
                return runCatching {
                    outFile.writeBytes(bytes)
                    val tf = Typeface.createFromFile(outFile)
                    if (tf != null) {
                        outFile
                    } else {
                        outFile.delete()
                        null
                    }
                }.getOrElse {
                    outFile.delete()
                    null
                }
            }

            // Tier 1: Google Fonts CSS2 & CSS1 using legacy Android UAs (returns direct .ttf/.otf links)
            val cssUrls = listOf(
                "https://fonts.googleapis.com/css2?family=$encoded&display=swap",
                "https://fonts.googleapis.com/css2?family=$encoded:wght@400&display=swap",
                "https://fonts.googleapis.com/css2?family=$encoded:wght@500&display=swap",
                "https://fonts.googleapis.com/css2?family=$encoded:wght@700&display=swap",
                "https://fonts.googleapis.com/css2?family=$encoded:wght@300&display=swap",
                "https://fonts.googleapis.com/css2?family=$encoded:wght@600&display=swap",
                "https://fonts.googleapis.com/css2?family=$encoded:ital,wght@0,400&display=swap",
                "https://fonts.googleapis.com/css?family=$encoded"
            )
            val seenFontUrls = HashSet<String>()
            for (ua in LEGACY_TTF_USER_AGENTS) {
                for (cssUrl in cssUrls) {
                    val cssBytes = fetchAllowedBytes(
                        startUrl = cssUrl,
                        userAgent = ua,
                        accept = "text/css,*/*;q=0.1",
                        connectTimeoutMs = 7000,
                        readTimeoutMs = 8000,
                        maxBytes = MAX_CSS_BYTES
                    ) ?: continue
                    val css = cssBytes.toString(Charsets.UTF_8)
                    val urls = parseFontUrlsFromCss(css)
                    for (fontUrl in urls) {
                        if (!seenFontUrls.add(fontUrl)) continue
                        val fontBytes = fetchAllowedBytes(
                            startUrl = fontUrl,
                            userAgent = ua,
                            accept = "*/*",
                            connectTimeoutMs = 9000,
                            readTimeoutMs = 12000,
                            maxBytes = MAX_FONT_BYTES
                        )
                        tryCommitBytes(fontBytes)?.let { return@runCatching it }
                    }
                    if (urls.isNotEmpty()) break
                }
            }

            // Tier 2: Official Google Fonts download manifest JSON (supports variable, opsz, wdth, exotic weights)
            val manifestBytes = fetchAllowedBytes(
                startUrl = "https://fonts.google.com/download/list?family=$encoded",
                userAgent = BROWSER_USER_AGENT,
                accept = "application/json,*/*;q=0.1",
                connectTimeoutMs = 8000,
                readTimeoutMs = 10000,
                maxBytes = MAX_CSS_BYTES
            )
            if (manifestBytes != null) {
                val manifestUrls = parseDownloadListManifestUrls(manifestBytes.toString(Charsets.UTF_8))
                for (fontUrl in manifestUrls.take(5)) {
                    if (!seenFontUrls.add(fontUrl)) continue
                    val fontBytes = fetchAllowedBytes(
                        startUrl = fontUrl,
                        userAgent = BROWSER_USER_AGENT,
                        accept = "*/*",
                        connectTimeoutMs = 10000,
                        readTimeoutMs = 14000,
                        maxBytes = MAX_FONT_BYTES
                    )
                    tryCommitBytes(fontBytes)?.let { return@runCatching it }
                }
            }

            // Tier 3: Official Google Fonts ZIP package fallback
            val zipBytes = fetchAllowedBytes(
                startUrl = "https://fonts.google.com/download?family=$encoded",
                userAgent = BROWSER_USER_AGENT,
                accept = "application/zip,*/*;q=0.1",
                connectTimeoutMs = 10000,
                readTimeoutMs = 18000,
                maxBytes = MAX_ZIP_BYTES
            )
            if (zipBytes != null) {
                val extracted = extractBestFontFromZipBytes(zipBytes)
                tryCommitBytes(extracted)?.let { return@runCatching it }
            }

            outFile.delete()
            error("No se pudo importar '$cleanFamily' desde Google Fonts.")
        }
    }
}
