package com.example.data

import android.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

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
            val cssUrls = listOf(
                "https://fonts.googleapis.com/css2?family=$encoded:wght@400&display=swap",
                "https://fonts.googleapis.com/css2?family=$encoded&display=swap",
                "https://fonts.googleapis.com/css2?family=$encoded:wght@700&display=swap"
            )

            var cssContent: String? = null
            for (cssUrl in cssUrls) {
                val candidate = runCatching {
                    val conn = (URL(cssUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8000
                        readTimeout = 8000
                        // Legacy Android Dalvik UA triggers direct .ttf links in Google Fonts CSS2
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

            val css = cssContent ?: error("No se encontró '$cleanFamily' en Google Fonts.")
            val urlRegex = Regex("""url\((https://fonts\.gstatic\.com/[^)]+\.(?:ttf|otf))\)""")
            val fontUrl = urlRegex.findAll(css).lastOrNull()?.groupValues?.getOrNull(1)
                ?: Regex("""url\((https://[^)]+)\)""").findAll(css).lastOrNull()?.groupValues?.getOrNull(1)
                ?: error("No se encontró archivo .ttf compatible para '$cleanFamily'.")

            outFile.parentFile?.mkdirs()
            val conn = (URL(fontUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 12000
                setRequestProperty("User-Agent", "Dalvik/2.1.0 (Linux; U; Android 10; Pixel 4)")
            }
            if (conn.responseCode !in 200..299) {
                error("Error HTTP ${conn.responseCode} al descargar '$cleanFamily'.")
            }
            conn.inputStream.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }

            if (!outFile.exists() || outFile.length() < 256L) {
                outFile.delete()
                error("Archivo descargado inválido.")
            }

            val header = outFile.inputStream().use { ins -> ByteArray(4).also { ins.read(it) } }
            val tag = String(header, Charsets.US_ASCII)
            val isSfnt = (header[0].toInt() == 0 && header[1].toInt() == 1 && header[2].toInt() == 0 && header[3].toInt() == 0) ||
                tag == "OTTO" || tag == "true" || tag == "ttcf"
            val tf = runCatching { Typeface.createFromFile(outFile) }.getOrNull()
            if (!isSfnt || tf == null) {
                outFile.delete()
                error("La fuente descargada no es un archivo .ttf/.otf válido.")
            }

            outFile
        }
    }
}
