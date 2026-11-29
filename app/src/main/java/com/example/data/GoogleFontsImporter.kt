package com.example.data

import android.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class GoogleFontCatalogEntry(
    val family: String,
    val category: String
)

object GoogleFontsImporter {
    @Volatile
    private var cachedCatalog: List<GoogleFontCatalogEntry>? = null

    private val previewCache = ConcurrentHashMap<String, Typeface>()
    private val previewSemaphore = Semaphore(4)

    fun getCachedPreviewTypeface(familyName: String): Typeface? = previewCache[familyName]

    suspend fun fetchPreviewTypeface(cacheDir: File, familyName: String): Typeface? = withContext(Dispatchers.IO) {
        val cleanFamily = familyName.trim()
        if (cleanFamily.isEmpty()) return@withContext null
        previewCache[cleanFamily]?.let { return@withContext it }

        val previewDir = File(cacheDir, "font_previews").apply { mkdirs() }
        val safeKey = cleanFamily.replace(Regex("[^A-Za-z0-9_-]"), "_").lowercase()
        val diskFile = File(previewDir, "$safeKey.ttf")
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
                // Subset preview text + common symbols keeps preview file ~3-8KB
                val subsetText = URLEncoder.encode("AaBbCcGgWwSsEeTt0123456789*&", "UTF-8")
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

    val curatedFallbackCatalog: List<GoogleFontCatalogEntry> = listOf(
        GoogleFontCatalogEntry("Abril Fatface", "Display"),
        GoogleFontCatalogEntry("Anton", "Sans Serif"),
        GoogleFontCatalogEntry("Archivo Black", "Sans Serif"),
        GoogleFontCatalogEntry("Bangers", "Display"),
        GoogleFontCatalogEntry("Bebas Neue", "Display"),
        GoogleFontCatalogEntry("Bodoni Moda", "Serif"),
        GoogleFontCatalogEntry("Bricolage Grotesque", "Sans Serif"),
        GoogleFontCatalogEntry("Caveat", "Handwriting"),
        GoogleFontCatalogEntry("Cinzel", "Serif"),
        GoogleFontCatalogEntry("Comfortaa", "Display"),
        GoogleFontCatalogEntry("Cormorant Garamond", "Serif"),
        GoogleFontCatalogEntry("Crimson Pro", "Serif"),
        GoogleFontCatalogEntry("DM Sans", "Sans Serif"),
        GoogleFontCatalogEntry("DM Serif Display", "Serif"),
        GoogleFontCatalogEntry("Dancing Script", "Handwriting"),
        GoogleFontCatalogEntry("Erica One", "Display"),
        GoogleFontCatalogEntry("Fraunces", "Serif"),
        GoogleFontCatalogEntry("Fredoka", "Display"),
        GoogleFontCatalogEntry("Gabarito", "Sans Serif"),
        GoogleFontCatalogEntry("Gloria Hallelujah", "Handwriting"),
        GoogleFontCatalogEntry("IBM Plex Mono", "Monospace"),
        GoogleFontCatalogEntry("Instrument Serif", "Serif"),
        GoogleFontCatalogEntry("Inter", "Sans Serif"),
        GoogleFontCatalogEntry("JetBrains Mono", "Monospace"),
        GoogleFontCatalogEntry("Josefin Sans", "Sans Serif"),
        GoogleFontCatalogEntry("Kalam", "Handwriting"),
        GoogleFontCatalogEntry("Kanit", "Sans Serif"),
        GoogleFontCatalogEntry("Libre Baskerville", "Serif"),
        GoogleFontCatalogEntry("Lobster", "Display"),
        GoogleFontCatalogEntry("Lora", "Serif"),
        GoogleFontCatalogEntry("Merriweather", "Serif"),
        GoogleFontCatalogEntry("Montserrat", "Sans Serif"),
        GoogleFontCatalogEntry("Nunito", "Sans Serif"),
        GoogleFontCatalogEntry("Oswald", "Sans Serif"),
        GoogleFontCatalogEntry("Outfit", "Sans Serif"),
        GoogleFontCatalogEntry("Pacifico", "Handwriting"),
        GoogleFontCatalogEntry("Permanent Marker", "Handwriting"),
        GoogleFontCatalogEntry("Playfair Display", "Serif"),
        GoogleFontCatalogEntry("Plus Jakarta Sans", "Sans Serif"),
        GoogleFontCatalogEntry("Poppins", "Sans Serif"),
        GoogleFontCatalogEntry("Press Start 2P", "Display"),
        GoogleFontCatalogEntry("Quicksand", "Sans Serif"),
        GoogleFontCatalogEntry("Raleway", "Sans Serif"),
        GoogleFontCatalogEntry("Righteous", "Display"),
        GoogleFontCatalogEntry("Roboto", "Sans Serif"),
        GoogleFontCatalogEntry("Rubik", "Sans Serif"),
        GoogleFontCatalogEntry("Satisfy", "Handwriting"),
        GoogleFontCatalogEntry("Silkscreen", "Display"),
        GoogleFontCatalogEntry("Space Grotesk", "Sans Serif"),
        GoogleFontCatalogEntry("Space Mono", "Monospace"),
        GoogleFontCatalogEntry("Syne", "Sans Serif"),
        GoogleFontCatalogEntry("Titan One", "Display"),
        GoogleFontCatalogEntry("Unbounded", "Display"),
        GoogleFontCatalogEntry("Work Sans", "Sans Serif"),
        GoogleFontCatalogEntry("Yeseva One", "Display")
    )

    suspend fun fetchCatalog(): List<GoogleFontCatalogEntry> = withContext(Dispatchers.IO) {
        cachedCatalog?.let { return@withContext it }
        val fetched = runCatching {
            val conn = (URL("https://fonts.google.com/metadata/fonts").openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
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
                        entries.add(GoogleFontCatalogEntry(family = family, category = category))
                    }
                }
                entries.takeIf { it.isNotEmpty() }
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
