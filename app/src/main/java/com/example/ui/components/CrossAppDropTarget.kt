package com.example.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.view.DragEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ImageFormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Pure-JVM MIME / URI validation helpers for cross-app drag-and-drop image imports.
 */
object ExternalDropValidator {
    const val MAX_DROPPED_FILES = 30
    const val MAX_DROPPED_FILE_BYTES = 25 * 1024 * 1024

    fun isPotentiallyImageMime(mime: String?): Boolean {
        val m = mime?.trim()?.lowercase().orEmpty()
        if (m.isEmpty()) return false
        return m.startsWith("image/") ||
            m == "application/octet-stream" ||
            m == ClipDescription.MIMETYPE_TEXT_URILIST
    }

    fun isAllowedDropUriScheme(scheme: String?): Boolean =
        "content".equals(scheme?.trim(), ignoreCase = true)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Attaches an Android `OnDragListener` to the current Compose root [android.view.View] when
 * [enabled] is true so users can drag single or multiple images (including animated GIFs/WebPs)
 * from external apps (Chrome, Gallery, Files, Pinterest, etc.) directly into Wiggle.
 *
 * Returns `true` while an external image drag is actively hovering over the window.
 */
@Composable
fun rememberExternalImageDropHoverState(
    enabled: Boolean,
    onImagesDropped: (List<Uri>) -> Unit
): Boolean {
    val view = LocalView.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnDropped by rememberUpdatedState(onImagesDropped)
    var isHovering by remember { mutableStateOf(false) }

    DisposableEffect(view, context) {
        val listener = android.view.View.OnDragListener { _, event ->
            if (!latestEnabled) {
                if (isHovering) isHovering = false
                return@OnDragListener false
            }
            when (event.action) {
                DragEvent.ACTION_DRAG_STARTED -> {
                    val desc = event.clipDescription
                    val accepts = desc == null || (0 until desc.mimeTypeCount).any { idx ->
                        ExternalDropValidator.isPotentiallyImageMime(desc.getMimeType(idx))
                    }
                    accepts
                }
                DragEvent.ACTION_DRAG_ENTERED -> {
                    isHovering = true
                    true
                }
                DragEvent.ACTION_DRAG_LOCATION -> true
                DragEvent.ACTION_DRAG_EXITED -> {
                    isHovering = false
                    true
                }
                DragEvent.ACTION_DRAG_ENDED -> {
                    isHovering = false
                    true
                }
                DragEvent.ACTION_DROP -> {
                    isHovering = false
                    val clip = event.clipData ?: return@OnDragListener false
                    val rawUris = extractClipUris(clip)
                    if (rawUris.isEmpty()) return@OnDragListener false
                    val activity = context.findActivity()
                    val dropPerms = runCatching { activity?.requestDragAndDropPermissions(event) }.getOrNull()
                    val appContext = context.applicationContext
                    scope.launch {
                        val staged = try {
                            stageDroppedImages(appContext, rawUris)
                        } finally {
                            runCatching { dropPerms?.release() }
                        }
                        if (staged.isNotEmpty()) {
                            latestOnDropped(staged)
                        }
                    }
                    true
                }
                else -> false
            }
        }
        view.setOnDragListener(listener)
        onDispose {
            isHovering = false
            view.setOnDragListener(null)
        }
    }
    return enabled && isHovering
}

private fun extractClipUris(clip: ClipData): List<Uri> {
    val result = ArrayList<Uri>(clip.itemCount.coerceAtMost(ExternalDropValidator.MAX_DROPPED_FILES))
    val seen = HashSet<String>()
    for (i in 0 until clip.itemCount) {
        if (result.size >= ExternalDropValidator.MAX_DROPPED_FILES) break
        val item = clip.getItemAt(i) ?: continue
        val uri = item.uri ?: continue
        if (!ExternalDropValidator.isAllowedDropUriScheme(uri.scheme)) continue
        val key = uri.toString()
        if (seen.add(key)) {
            result.add(uri)
        }
    }
    return result
}

private suspend fun stageDroppedImages(
    appContext: Context,
    uris: List<Uri>
): List<Uri> = withContext(Dispatchers.IO) {
    val dir = File(appContext.cacheDir, "dropped_images").apply {
        if (!exists()) mkdirs()
    }
    // Prune stale staged drop files older than 1 hour so cache stays clean
    val cutoff = System.currentTimeMillis() - 60L * 60L * 1000L
    dir.listFiles()?.forEach { f ->
        if (f.lastModified() < cutoff) runCatching { f.delete() }
    }

    val cr = appContext.contentResolver
    val out = ArrayList<Uri>(uris.size)
    for (uri in uris) {
        if (out.size >= ExternalDropValidator.MAX_DROPPED_FILES) break
        val stagedFile = runCatching {
            val mime = runCatching { cr.getType(uri) }.getOrNull()?.lowercase().orEmpty()
            val tmpFile = File(dir, "drop_${UUID.randomUUID().toString().replace("-", "").take(12)}.tmp")
            var totalBytes = 0
            val copied = cr.openInputStream(uri)?.use { input ->
                tmpFile.outputStream().use { output ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        if (totalBytes + read > ExternalDropValidator.MAX_DROPPED_FILE_BYTES) {
                            return@use false
                        }
                        output.write(buf, 0, read)
                        totalBytes += read
                    }
                }
                totalBytes > 0
            } ?: false
            if (!copied || !tmpFile.exists() || tmpFile.length() == 0L) {
                tmpFile.delete()
                return@runCatching null
            }
            val header = ByteArray(24)
            val headerRead = tmpFile.inputStream().use { it.read(header) }
            val detectedExt = ImageFormatUtils.detectExtensionFromBytes(header, headerRead)
            val isImage = detectedExt != null || mime.startsWith("image/")
            if (!isImage) {
                tmpFile.delete()
                return@runCatching null
            }
            val finalExt = detectedExt ?: when {
                mime.contains("gif") -> "gif"
                mime.contains("webp") -> "webp"
                mime.contains("png") -> "png"
                mime.contains("avif") -> "avif"
                mime.contains("heic") || mime.contains("heif") -> "heic"
                mime.contains("bmp") -> "bmp"
                else -> "jpg"
            }
            val finalFile = File(dir, tmpFile.nameWithoutExtension + ".$finalExt")
            if (tmpFile.renameTo(finalFile)) finalFile else tmpFile
        }.getOrNull()
        if (stagedFile != null && stagedFile.exists()) {
            out.add(Uri.fromFile(stagedFile))
        }
    }
    out
}

@Composable
fun ExternalImageDropOverlay(
    visible: Boolean,
    label: String,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
