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
class StudioOverlayHostState {
    var activeKey by mutableStateOf<String?>(null)
        private set
    var activeContent by mutableStateOf<(@Composable () -> Unit)?>(null)
        private set
    var activeOnDismiss by mutableStateOf<(() -> Unit)?>(null)
        private set

    fun update(
        key: String,
        visible: Boolean,
        onDismiss: () -> Unit,
        content: @Composable () -> Unit
    ) {
        if (visible) {
            activeKey = key
            activeOnDismiss = onDismiss
            activeContent = content
        } else if (activeKey == key) {
            activeKey = null
            activeOnDismiss = null
            activeContent = null
        }
    }

    fun clearIfKey(key: String) {
        if (activeKey == key) {
            activeKey = null
            activeOnDismiss = null
            activeContent = null
        }
    }

    fun dismissActive(): Boolean {
        val cb = activeOnDismiss ?: return false
        cb()
        return true
    }
}

val LocalStudioOverlayHost = staticCompositionLocalOf<StudioOverlayHostState?> { null }

/**
 * Renders full-screen modals/overlays inside MainActivity's edge-to-edge root Box
 * so OEM Dialog window inset bugs (status bar push / clipped bottom bars) never occur.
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
