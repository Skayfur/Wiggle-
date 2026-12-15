package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

@Stable
class StudioOverlayEntry(
    val key: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    var onDismiss by mutableStateOf(onDismiss)
    var content by mutableStateOf(content)
}

@Stable
class StudioOverlayHostState {
    var entries by mutableStateOf<List<StudioOverlayEntry>>(emptyList())
        private set

    val activeKey: String?
        get() = entries.lastOrNull()?.key

    val activeContent: (@Composable () -> Unit)?
        get() = entries.lastOrNull()?.content

    val activeOnDismiss: (() -> Unit)?
        get() = entries.lastOrNull()?.onDismiss

    fun update(
        key: String,
        visible: Boolean,
        onDismiss: () -> Unit,
        content: @Composable () -> Unit
    ) {
        val existingIdx = entries.indexOfFirst { it.key == key }
        if (visible) {
            if (existingIdx >= 0) {
                val entry = entries[existingIdx]
                entry.onDismiss = onDismiss
                entry.content = content
            } else {
                entries = entries + StudioOverlayEntry(
                    key = key,
                    onDismiss = onDismiss,
                    content = content
                )
            }
        } else if (existingIdx >= 0) {
            entries = entries.filterNot { it.key == key }
        }
    }

    fun clearIfKey(key: String) {
        if (entries.any { it.key == key }) {
            entries = entries.filterNot { it.key == key }
        }
    }

    fun dismissActive(): Boolean {
        val cb = entries.lastOrNull()?.onDismiss ?: return false
        cb()
        return true
    }
}

val LocalStudioOverlayHost = staticCompositionLocalOf<StudioOverlayHostState?> { null }

/**
 * Renders full-screen modals/overlays inside MainActivity's edge-to-edge root Box
 * so OEM Dialog window inset bugs (status bar push / clipped bottom bars) never occur.
 * Supports stacked overlays (e.g. Editor -> Font Picker -> Google Fonts browser).
 */
@Composable
fun StudioOverlayPortal(
    key: String,
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val host = LocalStudioOverlayHost.current
    if (host != null) {
        SideEffect {
            host.update(
                key = key,
                visible = visible,
                onDismiss = onDismiss,
                content = content
            )
        }
        DisposableEffect(key, host) {
            onDispose {
                host.clearIfKey(key)
            }
        }
    } else if (visible) {
        content()
    }
}
