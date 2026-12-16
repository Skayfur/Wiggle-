package com.example.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.example.WiggleApplication
import com.example.data.safeMultiPhotoPickLimit
import kotlinx.coroutines.launch

/**
 * Lightweight translucent Activity that opens the zero-permission Android Photo Picker
 * when the user taps "Add Image" inside the floating Board overlay window, then imports
 * the selected images (including GIF/WebP/PNG/JPEG) straight into the shared [BoardRepository]
 * at the active floating viewport center and finishes immediately.
 */
@SuppressLint("InvalidFragmentVersionForActivityResult")
class OverlayImagePickerActivity : ComponentActivity() {

    private var launched = false

    private val pickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = safeMultiPhotoPickLimit(24))
    ) { uris ->
        if (uris.isEmpty()) {
            finish()
            return@registerForActivityResult
        }
        val mode = intent?.getStringExtra(EXTRA_MODE) ?: MODE_BOARD
        if (mode == MODE_FLOATING_IMAGES) {
            FloatingImagesService.startWithUris(this, uris)
            finish()
            return@registerForActivityResult
        }
        val hasCenter = intent?.getBooleanExtra(EXTRA_HAS_CENTER, false) == true
        val cx = if (hasCenter) intent.getFloatExtra(EXTRA_CENTER_X, 0f) else null
        val cy = if (hasCenter) intent.getFloatExtra(EXTRA_CENTER_Y, 0f) else null
        val repo = WiggleApplication.sharedBoardRepository(this)
        lifecycleScope.launch {
            runCatching {
                repo.importImages(
                    uris = uris,
                    lockNewImages = false,
                    centerX = cx,
                    centerY = cy
                )
            }
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            launched = savedInstanceState.getBoolean(KEY_LAUNCHED, false)
        }
        if (!launched) {
            launched = true
            runCatching {
                pickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }.onFailure {
                finish()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_LAUNCHED, launched)
    }

    companion object {
        private const val KEY_LAUNCHED = "overlay_picker_launched"
        private const val EXTRA_HAS_CENTER = "extra_has_center"
        private const val EXTRA_CENTER_X = "extra_center_x"
        private const val EXTRA_CENTER_Y = "extra_center_y"
        private const val EXTRA_MODE = "extra_picker_mode"
        private const val MODE_BOARD = "board"
        private const val MODE_FLOATING_IMAGES = "floating_images"

        fun launch(context: Context, centerX: Float?, centerY: Float?) {
            val intent = Intent(context.applicationContext, OverlayImagePickerActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
                putExtra(EXTRA_MODE, MODE_BOARD)
                if (centerX != null && centerY != null) {
                    putExtra(EXTRA_HAS_CENTER, true)
                    putExtra(EXTRA_CENTER_X, centerX)
                    putExtra(EXTRA_CENTER_Y, centerY)
                }
            }
            runCatching { context.applicationContext.startActivity(intent) }
        }

        fun launchFloatingImages(context: Context) {
            val intent = Intent(context.applicationContext, OverlayImagePickerActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
                putExtra(EXTRA_MODE, MODE_FLOATING_IMAGES)
            }
            runCatching { context.applicationContext.startActivity(intent) }
        }
    }
}
