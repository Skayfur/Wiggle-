package com.example.data

import android.content.ContentResolver
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.ImageDecoder
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.webkit.MimeTypeMap
import coil.ImageLoader
import coil.decode.DecodeResult
import coil.decode.Decoder
import coil.decode.ImageSource
import coil.fetch.SourceResult
import coil.request.Options
import coil.size.pxOrElse
import okio.BufferedSource
import okio.ByteString.Companion.encodeUtf8
import java.io.File
import kotlin.math.roundToInt

/**
 * Zero-dependency Coil [Decoder.Factory] that enables animated GIF, animated WebP,
 * HEIF/HEIC, and AVIF rendering across every `AsyncImage` in Wiggle.
 *
 * Uses Android's native [ImageDecoder] (`AnimatedImageDrawable`) on API 28+ and falls back
 * to a lightweight looping [Movie]-backed [Drawable] for GIFs on API 24-27.
 * Sniffs raw magic bytes so even legacy files saved with a `.jpg` extension animate properly.
 */
class AnimatedImageDecoderFactory : Decoder.Factory {

    override fun create(
        result: SourceResult,
        options: Options,
        imageLoader: ImageLoader
    ): Decoder? {
        val source = result.source.source()
        val isGif = isGifHeader(source)
        val isAnimatedWebP = !isGif && isAnimatedWebPHeader(source)
        val isHeifOrAvif = !isGif && !isAnimatedWebP &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            isHeifOrAvifHeader(source)

        if (!isGif && !isAnimatedWebP && !isHeifOrAvif) return null
        val pauseAnimation = options.parameters.value<Boolean>(PARAM_PAUSE_ANIMATION) == true

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Api28ImageDecoder(result.source, options, pauseAnimation)
        } else if (isGif) {
            LegacyGifDecoder(result.source, pauseAnimation)
        } else {
            null
        }
    }

    private class Api28ImageDecoder(
        private val imageSource: ImageSource,
        private val options: Options,
        private val pauseAnimation: Boolean
    ) : Decoder {
        @androidx.annotation.RequiresApi(Build.VERSION_CODES.P)
        override suspend fun decode(): DecodeResult {
            val file = imageSource.file().toFile()
            val decoderSource = ImageDecoder.createSource(file)
            var isSampled = false
            val onHeader = ImageDecoder.OnHeaderDecodedListener { decoder, info, _ ->
                decoder.allocator = if (options.config == android.graphics.Bitmap.Config.HARDWARE) {
                    ImageDecoder.ALLOCATOR_DEFAULT
                } else {
                    ImageDecoder.ALLOCATOR_SOFTWARE
                }
                val srcW = info.size.width
                val srcH = info.size.height
                val dstW = options.size.width.pxOrElse { srcW }
                val dstH = options.size.height.pxOrElse { srcH }
                if (srcW > 0 && srcH > 0 && (dstW < srcW || dstH < srcH)) {
                    val scale = minOf(
                        dstW.toFloat() / srcW.toFloat(),
                        dstH.toFloat() / srcH.toFloat()
                    ).coerceIn(0.05f, 1f)
                    val targetW = (srcW * scale).roundToInt().coerceAtLeast(1)
                    val targetH = (srcH * scale).roundToInt().coerceAtLeast(1)
                    if (targetW < srcW || targetH < srcH) {
                        decoder.setTargetSize(targetW, targetH)
                        isSampled = true
                    }
                }
            }
            if (pauseAnimation) {
                val bitmap = ImageDecoder.decodeBitmap(decoderSource, onHeader)
                return DecodeResult(
                    drawable = BitmapDrawable(options.context.resources, bitmap),
                    isSampled = isSampled
                )
            }
            val drawable = ImageDecoder.decodeDrawable(decoderSource, onHeader)
            if (drawable is AnimatedImageDrawable) {
                drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                drawable.start()
            }
            return DecodeResult(drawable = drawable, isSampled = isSampled)
        }
    }

    @Suppress("DEPRECATION")
    private class LegacyGifDecoder(
        private val imageSource: ImageSource,
        private val pauseAnimation: Boolean
    ) : Decoder {
        override suspend fun decode(): DecodeResult {
            val bytes = imageSource.source().readByteArray()
            val movie = Movie.decodeByteArray(bytes, 0, bytes.size)
                ?: error("Unable to decode GIF image")
            val drawable = LoopingGifMovieDrawable(movie).apply {
                if (!pauseAnimation) start()
            }
            return DecodeResult(drawable = drawable, isSampled = false)
        }
    }

    @Suppress("DEPRECATION")
    private class LoopingGifMovieDrawable(
        private val movie: Movie
    ) : Drawable(), Animatable {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private var running = false
        private var startTimeMs = 0L
        private val durationMs = movie.duration().takeIf { it > 0 } ?: 1000

        override fun getIntrinsicWidth(): Int = movie.width().coerceAtLeast(1)
        override fun getIntrinsicHeight(): Int = movie.height().coerceAtLeast(1)

        override fun draw(canvas: Canvas) {
            val now = SystemClock.uptimeMillis()
            if (startTimeMs == 0L) startTimeMs = now
            val relTime = if (running) ((now - startTimeMs) % durationMs).toInt() else 0
            movie.setTime(relTime)
            val mw = intrinsicWidth.toFloat()
            val mh = intrinsicHeight.toFloat()
            val b = bounds
            canvas.save()
            if (b.width() > 0 && b.height() > 0) {
                canvas.translate(b.left.toFloat(), b.top.toFloat())
                canvas.scale(b.width() / mw, b.height() / mh)
            }
            movie.draw(canvas, 0f, 0f, paint)
            canvas.restore()
            if (running) {
                invalidateSelf()
            }
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

        override fun start() {
            if (!running) {
                running = true
                startTimeMs = SystemClock.uptimeMillis()
                invalidateSelf()
            }
        }

        override fun stop() {
            running = false
        }

        override fun isRunning(): Boolean = running
    }

    companion object {
        const val PARAM_PAUSE_ANIMATION = "wiggle_pause_animation"
        private val GIF_87A = "GIF87a".encodeUtf8()
        private val GIF_89A = "GIF89a".encodeUtf8()
        private val RIFF = "RIFF".encodeUtf8()
        private val WEBP = "WEBP".encodeUtf8()
        private val VP8X = "VP8X".encodeUtf8()
        private val FTYP = "ftyp".encodeUtf8()
        private val HEIC = "heic".encodeUtf8()
        private val HEIX = "heix".encodeUtf8()
        private val HEVC = "hevc".encodeUtf8()
        private val MIF1 = "mif1".encodeUtf8()
        private val AVIF = "avif".encodeUtf8()
        private val AVIS = "avis".encodeUtf8()

        private fun isGifHeader(source: BufferedSource): Boolean =
            source.rangeEquals(0, GIF_89A) || source.rangeEquals(0, GIF_87A)

        private fun isAnimatedWebPHeader(source: BufferedSource): Boolean {
            if (!source.rangeEquals(0, RIFF) || !source.rangeEquals(8, WEBP)) return false
            if (!source.rangeEquals(12, VP8X)) return false
            if (!source.request(21)) return false
            val flags = source.buffer[20].toInt()
            // Bit 1 (0x02) in VP8X flags byte indicates animated WebP
            return (flags and 0x02) != 0
        }

        private fun isHeifOrAvifHeader(source: BufferedSource): Boolean {
            if (!source.rangeEquals(4, FTYP)) return false
            return source.rangeEquals(8, HEIC) ||
                source.rangeEquals(8, HEIX) ||
                source.rangeEquals(8, HEVC) ||
                source.rangeEquals(8, MIF1) ||
                source.rangeEquals(8, AVIF) ||
                source.rangeEquals(8, AVIS)
        }
    }
}

/**
 * Pure helper utilities for preserving original image extensions & detecting animated files
 * (GIF, WebP, PNG, AVIF, HEIF, BMP, JPEG) when importing user media into internal storage.
 */
object ImageFormatUtils {
    private val ALLOWED_EXTENSIONS = setOf(
        "gif", "webp", "png", "jpg", "jpeg", "heic", "heif", "avif", "bmp", "fbx"
    )

    fun isFbxFilePath(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val clean = path.substringBefore('?').substringBefore('#').trim().lowercase()
        return clean.endsWith(".fbx")
    }

    fun detectExtensionFromBytes(header: ByteArray, length: Int = header.size): String? {
        if (length >= 18) {
            val magic = String(header, 0, 18, Charsets.US_ASCII)
            if (magic == "Kaydara FBX Binary") return "fbx"
        }
        if (length >= 6) {
            val h6 = String(header, 0, 6, Charsets.US_ASCII)
            if (h6 == "GIF87a" || h6 == "GIF89a") return "gif"
        }
        if (length >= 8 &&
            header[0] == 0x89.toByte() &&
            header[1] == 0x50.toByte() &&
            header[2] == 0x4E.toByte() &&
            header[3] == 0x47.toByte()
        ) {
            return "png"
        }
        if (length >= 12) {
            val riff = String(header, 0, 4, Charsets.US_ASCII)
            val webp = String(header, 8, 4, Charsets.US_ASCII)
            if (riff == "RIFF" && webp == "WEBP") return "webp"
            val ftyp = String(header, 4, 4, Charsets.US_ASCII)
            if (ftyp == "ftyp") {
                val brand = String(header, 8, 4, Charsets.US_ASCII)
                if (brand == "avif" || brand == "avis") return "avif"
                if (brand == "heic" || brand == "heix" || brand == "hevc" || brand == "mif1") return "heic"
            }
        }
        if (length >= 2 && header[0] == 0x42.toByte() && header[1] == 0x4D.toByte()) {
            return "bmp"
        }
        if (length >= 3 &&
            header[0] == 0xFF.toByte() &&
            header[1] == 0xD8.toByte() &&
            header[2] == 0xFF.toByte()
        ) {
            return "jpg"
        }
        if (length >= 16) {
            val headText = String(header, 0, minOf(length, 256), Charsets.US_ASCII)
            if (headText.contains("FBXHeaderExtension", ignoreCase = true) ||
                headText.trimStart().startsWith("; FBX", ignoreCase = true)
            ) {
                return "fbx"
            }
        }
        return null
    }

    fun isAnimatedBytes(header: ByteArray, length: Int = header.size): Boolean {
        if (length >= 6) {
            val h6 = String(header, 0, 6, Charsets.US_ASCII)
            if (h6 == "GIF87a" || h6 == "GIF89a") return true
        }
        if (length >= 21) {
            val riff = String(header, 0, 4, Charsets.US_ASCII)
            val webp = String(header, 8, 4, Charsets.US_ASCII)
            val vp8x = String(header, 12, 4, Charsets.US_ASCII)
            if (riff == "RIFF" && webp == "WEBP" && vp8x == "VP8X") {
                return (header[20].toInt() and 0x02) != 0
            }
        }
        return false
    }

    fun resolveExtensionForUri(contentResolver: ContentResolver, uri: Uri, fallback: String = "jpg"): String {
        val header = ByteArray(256)
        val read = runCatching {
            contentResolver.openInputStream(uri)?.use { it.read(header) } ?: 0
        }.getOrDefault(0)
        detectExtensionFromBytes(header, read)?.let { return it }

        val uriPathExt = uri.lastPathSegment
            ?.substringBefore('?')
            ?.substringAfterLast('.', "")
            ?.lowercase()
        if (uriPathExt == "fbx") return "fbx"

        val displayName = runCatching {
            contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { c ->
                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
            }
        }.getOrNull()
        if (displayName?.trim()?.lowercase()?.endsWith(".fbx") == true) {
            return "fbx"
        }

        val mime = runCatching { contentResolver.getType(uri) }.getOrNull()?.lowercase()
        when (mime) {
            "image/gif" -> return "gif"
            "image/webp" -> return "webp"
            "image/png" -> return "png"
            "image/avif" -> return "avif"
            "image/heic" -> return "heic"
            "image/heif" -> return "heif"
            "image/bmp", "image/x-ms-bmp" -> return "bmp"
            "image/jpeg", "image/jpg" -> return "jpg"
            "model/fbx", "application/x-fbx" -> return "fbx"
        }
        val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }?.lowercase()
        if (fromMime in ALLOWED_EXTENSIONS) return fromMime!!
        if (!uriPathExt.isNullOrBlank() && uriPathExt in ALLOWED_EXTENSIONS) return uriPathExt
        return fallback
    }

    fun resolveExtensionForPath(path: String, fallback: String = "jpg"): String {
        val file = File(path)
        if (file.exists() && file.length() >= 6L) {
            val header = ByteArray(256)
            val read = runCatching { file.inputStream().use { it.read(header) } }.getOrDefault(0)
            detectExtensionFromBytes(header, read)?.let { return it }
        }
        val ext = file.extension.lowercase()
        return if (ext in ALLOWED_EXTENSIONS) ext else fallback
    }

    fun isAnimatedUri(contentResolver: ContentResolver, uri: Uri): Boolean {
        val mime = runCatching { contentResolver.getType(uri) }.getOrNull()?.lowercase()
        if (mime == "image/gif") return true
        val header = ByteArray(24)
        val read = runCatching {
            contentResolver.openInputStream(uri)?.use { it.read(header) } ?: 0
        }.getOrDefault(0)
        return isAnimatedBytes(header, read)
    }

    fun isAnimatedFile(path: String): Boolean {
        if (path.lowercase().endsWith(".gif")) return true
        val file = File(path)
        if (!file.exists() || file.length() < 6L) return false
        val header = ByteArray(24)
        val read = runCatching { file.inputStream().use { it.read(header) } }.getOrDefault(0)
        return isAnimatedBytes(header, read)
    }
}
