package com.example.data

import android.os.Build
import android.os.ext.SdkExtensions
import android.provider.MediaStore

/**
 * Resolves a safe batch selection limit for Android's zero-permission Photo Picker
 * (`ActivityResultContracts.PickMultipleVisualMedia`), honoring platform/OEM upper bounds
 * while allowing larger batches (e.g. 100) whenever supported.
 */
fun safeMultiPhotoPickLimit(preferred: Int = DEFAULT_MULTI_PHOTO_PICK_LIMIT): Int {
    val desired = preferred.coerceAtLeast(2)
    val platformMax = runCatching {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                MediaStore.getPickImagesMaxLimit()
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                SdkExtensions.getExtensionVersion(Build.VERSION_CODES.R) >= 2 ->
                MediaStore.getPickImagesMaxLimit()
            else -> desired
        }
    }.getOrDefault(desired)
    return clampMultiPhotoPickLimit(desired = desired, platformMax = platformMax)
}

internal fun clampMultiPhotoPickLimit(desired: Int, platformMax: Int): Int {
    val safeDesired = desired.coerceAtLeast(2)
    val safePlatform = if (platformMax >= 2) platformMax else safeDesired
    return minOf(safeDesired, safePlatform)
}

const val DEFAULT_MULTI_PHOTO_PICK_LIMIT = 100
