package com.example

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.AnimatedImageDecoderFactory
import com.example.data.BoardRepository
import com.example.data.CommissionsRepository
import com.example.data.StudioSettingsStore
import com.example.model.ImportedFontItem
import com.example.ui.theme.AdaptiveCardPalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class WiggleApplication : Application(), ImageLoaderFactory {
    val boardRepository: BoardRepository by lazy { BoardRepository(this) }
    val settingsStore: StudioSettingsStore by lazy { StudioSettingsStore(this) }
    val commissionsRepository: CommissionsRepository by lazy { CommissionsRepository(this) }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .bitmapFactoryMaxParallelism(2)
            .components {
                add(AnimatedImageDecoderFactory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.24)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "coil_image_cache"))
                    .maxSizeBytes(120L * 1024 * 1024)
                    .build()
            }
            .crossfade(false)
            .build()

    companion object {
        private val _openBoardTabSeq = MutableStateFlow(0L)
        val openBoardTabSeq: StateFlow<Long> = _openBoardTabSeq.asStateFlow()

        private val _pendingShareImages = MutableStateFlow<Pair<Long, List<android.net.Uri>>>(0L to emptyList())
        val pendingShareImages: StateFlow<Pair<Long, List<android.net.Uri>>> = _pendingShareImages.asStateFlow()

        private val _liveAdaptivePalette = MutableStateFlow<AdaptiveCardPalette?>(null)
        val liveAdaptivePalette: StateFlow<AdaptiveCardPalette?> = _liveAdaptivePalette.asStateFlow()

        private val _liveImportedFonts = MutableStateFlow<List<ImportedFontItem>>(emptyList())
        val liveImportedFonts: StateFlow<List<ImportedFontItem>> = _liveImportedFonts.asStateFlow()

        fun requestOpenBoardTab() {
            _openBoardTabSeq.value = _openBoardTabSeq.value + 1L
        }

        fun requestPendingShareImages(uris: List<android.net.Uri>) {
            val clean = uris.distinct()
            if (clean.isEmpty()) return
            _pendingShareImages.value = (_pendingShareImages.value.first + 1L) to clean
        }

        fun consumePendingShareImages(seq: Long) {
            if (_pendingShareImages.value.first == seq) {
                _pendingShareImages.value = seq to emptyList()
            }
        }

        fun updateLiveAdaptivePalette(palette: AdaptiveCardPalette?) {
            if (_liveAdaptivePalette.value != palette) {
                _liveAdaptivePalette.value = palette
            }
        }

        fun updateLiveImportedFonts(fonts: List<ImportedFontItem>) {
            if (_liveImportedFonts.value != fonts) {
                _liveImportedFonts.value = fonts
            }
        }

        fun sharedBoardRepository(context: Context): BoardRepository =
            (context.applicationContext as? WiggleApplication)?.boardRepository
                ?: BoardRepository(context.applicationContext)

        fun sharedSettingsStore(context: Context): StudioSettingsStore =
            (context.applicationContext as? WiggleApplication)?.settingsStore
                ?: StudioSettingsStore(context.applicationContext)
    }
}
