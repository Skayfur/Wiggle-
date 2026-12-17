package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.example.ui.components.StudioIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.LocalStudioStrings
import com.example.model.YouTubeUrlParser

private val ALLOWED_EMBED_HOSTS = setOf(
    "www.youtube-nocookie.com",
    "youtube-nocookie.com",
    "www.youtube.com",
    "youtube.com",
    "m.youtube.com",
    "accounts.google.com",
    "consent.youtube.com",
    "consent.google.com"
)

/**
 * Stackable reference card renderer for YouTube videos.
 * Renders a crisp lightweight thumbnail + Play pill when paused/stacked (60fps swiping),
 * and loads a compliant `youtube-nocookie.com/embed/<id>` inline WebView player when active.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeCardPlayer(
    videoId: String,
    label: String,
    isPlaying: Boolean,
    isInteractive: Boolean,
    onPlayRequest: () -> Unit,
    onStopRequest: () -> Unit,
    showControlsOverlay: Boolean = true,
    colorFilter: ColorFilter? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalStudioStrings.current

    fun openInYouTube() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(YouTubeUrlParser.watchUrl(videoId))).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0D0E12)),
        contentAlignment = Alignment.Center
    ) {
        if (isPlaying && isInteractive && YouTubeUrlParser.isValidVideoId(videoId)) {
            var webViewRef by remember(videoId) { mutableStateOf<WebView?>(null) }
            val embedUrl = remember(videoId) { YouTubeUrlParser.embedUrl(videoId, autoplay = true) }

            DisposableEffect(videoId) {
                onDispose {
                    webViewRef?.let { wv ->
                        runCatching {
                            wv.onPause()
                            wv.pauseTimers()
                            wv.loadUrl("about:blank")
                            wv.stopLoading()
                            wv.removeAllViews()
                            wv.destroy()
                        }
                    }
                    webViewRef = null
                }
            }

            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("youtube_card_webview"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(AndroidColor.BLACK)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            allowFileAccess = false
                            allowContentAccess = false
                            databaseEnabled = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        }
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val uri = request?.url ?: return true
                                val scheme = uri.scheme?.lowercase()
                                if (scheme != "https") return true
                                val host = uri.host?.lowercase() ?: return true
                                if (host in ALLOWED_EMBED_HOSTS &&
                                    (uri.path.orEmpty().startsWith("/embed/") || host.startsWith("consent."))
                                ) {
                                    return false
                                }
                                runCatching {
                                    ctx.startActivity(
                                        Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                                return true
                            }
                        }
                        resumeTimers()
                        onResume()
                        loadUrl(embedUrl, mapOf("Referer" to "https://www.youtube-nocookie.com/"))
                        webViewRef = this
                    }
                }
            )

            if (showControlsOverlay) {
                // Compact top-right Stop (back to swipeable card) + Open in YouTube fallback
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = ::openInYouTube,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("youtube_card_open_external_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = strings.youtubeOpenExternalDesc,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onStopRequest,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.78f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("youtube_card_stop_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.closeBtn,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        } else {
            val thumbRequest = remember(videoId) {
                ImageRequest.Builder(context)
                    .data(YouTubeUrlParser.thumbnailUrl(videoId))
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = thumbRequest,
                contentDescription = label.ifBlank { "YouTube" },
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle dark vignette for crisp Play button legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.28f),
                                Color.Black.copy(alpha = 0.14f),
                                Color.Black.copy(alpha = 0.56f)
                            )
                        )
                    )
            )
            if (showControlsOverlay) {
                // YouTube badge top-left
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCCFF0000),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SmartDisplay,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "YouTube",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            // Centered Play button
            Surface(
                shape = CircleShape,
                color = Color(0xE6FF0000),
                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .then(
                        if (isInteractive) {
                            Modifier
                                .clickable(onClick = onPlayRequest)
                                .testTag("youtube_card_play_btn")
                        } else {
                            Modifier
                        }
                    )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = strings.youtubePlayDesc,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            if (showControlsOverlay && ((label.isNotBlank() && label != "YouTube") || isInteractive)) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label.ifBlank { "YouTube" },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isInteractive) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            onClick = ::openInYouTube,
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.56f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = strings.youtubeOpenExternalDesc,
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddYouTubeCardDialog(
    onDismiss: () -> Unit,
    onAddVideo: (videoId: String, title: String?) -> Unit
) {
    val strings = LocalStudioStrings.current
    var urlInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    val extractedId = remember(urlInput) { YouTubeUrlParser.extractVideoId(urlInput) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SmartDisplay,
                contentDescription = null,
                tint = Color(0xFFFF1A1A)
            )
        },
        title = {
            Text(
                text = strings.youtubeAddDialogTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = {
                        urlInput = it
                        showError = false
                    },
                    label = { Text(strings.youtubeUrlHint) },
                    placeholder = { Text("https://youtu.be/...") },
                    isError = showError && extractedId == null,
                    supportingText = if (showError && extractedId == null) {
                        { Text(strings.youtubeInvalidUrlMsg) }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("youtube_url_input")
                )
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { if (it.length <= 60) titleInput = it },
                    label = { Text(strings.youtubeTitleOptionalHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("youtube_title_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val id = YouTubeUrlParser.extractVideoId(urlInput)
                    if (id != null) {
                        onAddVideo(id, titleInput.trim().takeIf { it.isNotEmpty() })
                        onDismiss()
                    } else {
                        showError = true
                    }
                },
                modifier = Modifier.testTag("youtube_add_confirm_btn")
            ) {
                Text(strings.saveBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}
