package com.example.data

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri

object ClipboardImageHelper {

    fun extractImageUris(context: Context): List<Uri> {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return emptyList()
        val clip = cm.primaryClip ?: return emptyList()
        val cr = context.contentResolver
        val result = ArrayList<Uri>(clip.itemCount)

        for (i in 0 until clip.itemCount) {
            val item = clip.getItemAt(i) ?: continue
            val candidateUri = item.uri ?: continue
            val scheme = candidateUri.scheme?.lowercase().orEmpty()
            if (scheme != "content" && scheme != "file") continue
            val mime = runCatching { cr.getType(candidateUri) }.getOrNull().orEmpty().lowercase()
            val clipHasImageMime = clip.description.hasMimeType("image/*")
            val isImage = mime.startsWith("image/") ||
                clipHasImageMime ||
                candidateUri.toString().substringBefore('?').lowercase().let { lower ->
                    lower.endsWith(".png") ||
                        lower.endsWith(".jpg") ||
                        lower.endsWith(".jpeg") ||
                        lower.endsWith(".webp") ||
                        lower.endsWith(".gif") ||
                        lower.endsWith(".bmp") ||
                        lower.endsWith(".heic")
                }
            if (isImage) {
                result.add(candidateUri)
            }
        }
        return result.distinct()
    }
}
